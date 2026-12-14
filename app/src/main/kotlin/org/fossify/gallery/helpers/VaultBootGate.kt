package org.fossify.gallery.helpers

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.vault.VaultContainer.GCM_IV_LENGTH
import org.fossify.gallery.helpers.vault.VaultContainer.GCM_TAG_BITS
import org.fossify.gallery.helpers.vault.VaultKeyDerivation
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val PREF_REQUIRE_PASSWORD_AFTER_REBOOT = "vault_biometric_require_password_after_reboot"
private const val PREF_BIO_SEALED_SBIO = "vault_biometric_sealed_sbio"
private const val PREF_BOOT_WRAPPED_VMK = "vault_biometric_boot_vmk_blob"
private const val PREF_BIOMETRIC_ENVELOPE_VERSION = "vault_biometric_envelope_version"
private const val PREF_LAST_MANUAL_BOOT_COUNT = "vault_biometric_last_manual_boot_count"

private const val DE_PREFS_NAME = "calypso_vault_boot_policy_de"
private const val DE_KEY_REQUIRE_PASSWORD_AFTER_REBOOT = "require_password_after_reboot"
private const val BOOT_KEYSTORE_ALIAS = "CalypsoGalleryVaultBootKey"
private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"

private const val AES_KEY_BITS = 256
private const val VMK_BYTES = 32
private const val BOOT_COUNT_UNSET = -1

var Config.requireVaultPasswordAfterReboot: Boolean
    get() = context.getSharedPrefs().getBoolean(PREF_REQUIRE_PASSWORD_AFTER_REBOOT, true)
    set(value) = context.getSharedPrefs().edit { putBoolean(PREF_REQUIRE_PASSWORD_AFTER_REBOOT, value) }

internal var Config.vaultBioSealedSbio: String
    get() = context.getSharedPrefs().getString(PREF_BIO_SEALED_SBIO, "").orEmpty()
    set(value) = context.getSharedPrefs().edit { putString(PREF_BIO_SEALED_SBIO, value) }

internal var Config.vaultBootWrappedVmk: String
    get() = context.getSharedPrefs().getString(PREF_BOOT_WRAPPED_VMK, "").orEmpty()
    set(value) = context.getSharedPrefs().edit { putString(PREF_BOOT_WRAPPED_VMK, value) }

internal var Config.vaultBiometricEnvelopeVersion: Int
    get() = context.getSharedPrefs().getInt(PREF_BIOMETRIC_ENVELOPE_VERSION, VaultBootGate.ENVELOPE_VERSION_LEGACY)
    set(value) = context.getSharedPrefs().edit { putInt(PREF_BIOMETRIC_ENVELOPE_VERSION, value) }

internal var Config.vaultLastManualUnlockBootCount: Int
    get() = context.getSharedPrefs().getInt(PREF_LAST_MANUAL_BOOT_COUNT, BOOT_COUNT_UNSET)
    set(value) = context.getSharedPrefs().edit { putInt(PREF_LAST_MANUAL_BOOT_COUNT, value) }

internal interface BootKeyProvider {
    fun wrapWithBootKey(context: Context, plaintext: ByteArray): ByteArray?
    fun unwrapWithBootKey(context: Context, blob: ByteArray): ByteArray?
    fun deleteBootKey()
    fun hasBootKey(): Boolean
}

internal object AndroidKeystoreBootKeyProvider : BootKeyProvider {
    private fun getOrCreateKey(context: Context): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(CryptoManager.ANDROID_KEYSTORE)
            keyStore.load(null)
            if (!keyStore.containsAlias(BOOT_KEYSTORE_ALIAS)) {
                generateKey(context)
            }
            verifyBootKeyHardware(context, keyStore)
        } catch (_: Throwable) {
            null
        }
    }

    private fun loadVerifiedBootKey(context: Context): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(CryptoManager.ANDROID_KEYSTORE)
            keyStore.load(null)
            verifyBootKeyHardware(context, keyStore)
        } catch (_: Throwable) {
            null
        }
    }

    private fun verifyBootKeyHardware(context: Context, keyStore: KeyStore): SecretKey? {
        val key = keyStore.getKey(BOOT_KEYSTORE_ALIAS, null) as? SecretKey ?: return null
        return when (KeystoreHardwarePolicy.checkKeyHardwareBacking(context, key)) {
            BiometricHardwareBacking.HARDWARE_BACKED -> key
            BiometricHardwareBacking.SOFTWARE_ONLY -> {
                if (!CryptoManager.isDeviceLocked(context)) {
                    runCatching { keyStore.deleteEntry(BOOT_KEYSTORE_ALIAS) }
                }
                null
            }
            BiometricHardwareBacking.TRANSIENT_ERROR -> null
        }
    }

    private fun generateKey(context: Context) {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, CryptoManager.ANDROID_KEYSTORE)
        fun buildSpec(strongBox: Boolean): KeyGenParameterSpec {
            val builder = KeyGenParameterSpec.Builder(
                BOOT_KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(AES_KEY_BITS)
                .setUserAuthenticationRequired(false)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                builder.setUnlockedDeviceRequired(true)
                if (strongBox) {
                    builder.setIsStrongBoxBacked(true)
                }
            }
            return builder.build()
        }

        // Strict StrongBox policy: devices advertising FEATURE_STRONGBOX_KEYSTORE must never
        // silently fall back to TEE on transient StrongBox failures.
        val useStrongBox = KeystoreHardwarePolicy.hasStrongBoxHardware(context)
        keyGenerator.init(buildSpec(strongBox = useStrongBox))
        keyGenerator.generateKey()
    }

    override fun wrapWithBootKey(context: Context, plaintext: ByteArray): ByteArray? {
        val key = getOrCreateKey(context) ?: return null
        var iv: ByteArray? = null
        var encrypted: ByteArray? = null
        return try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            iv = cipher.iv
            encrypted = cipher.doFinal(plaintext)
            combineIvAndCiphertext(iv, encrypted)
        } catch (_: Throwable) {
            null
        } finally {
            iv?.fill(0)
            encrypted?.fill(0)
        }
    }

    override fun unwrapWithBootKey(context: Context, blob: ByteArray): ByteArray? {
        if (blob.size <= GCM_IV_LENGTH) return null
        val key = loadVerifiedBootKey(context) ?: return null
        val iv = blob.copyOfRange(0, GCM_IV_LENGTH)
        val encrypted = blob.copyOfRange(GCM_IV_LENGTH, blob.size)
        return try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(encrypted)
        } catch (_: Throwable) {
            null
        } finally {
            iv.fill(0)
            encrypted.fill(0)
        }
    }

    override fun deleteBootKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(CryptoManager.ANDROID_KEYSTORE)
            keyStore.load(null)
            if (keyStore.containsAlias(BOOT_KEYSTORE_ALIAS)) {
                keyStore.deleteEntry(BOOT_KEYSTORE_ALIAS)
            }
        }
    }

    override fun hasBootKey(): Boolean {
        return runCatching {
            val keyStore = KeyStore.getInstance(CryptoManager.ANDROID_KEYSTORE)
            keyStore.load(null)
            keyStore.containsAlias(BOOT_KEYSTORE_ALIAS)
        }.getOrDefault(false)
    }
}

private fun combineIvAndCiphertext(iv: ByteArray?, encrypted: ByteArray): ByteArray? {
    if (iv == null || iv.size != GCM_IV_LENGTH) return null
    return ByteArray(GCM_IV_LENGTH + encrypted.size).apply {
        System.arraycopy(iv, 0, this, 0, GCM_IV_LENGTH)
        System.arraycopy(encrypted, 0, this, GCM_IV_LENGTH, encrypted.size)
    }
}

private fun sealBootVmk(context: Context, vmk: ByteArray, sBio: ByteArray, bootCount: Int): Boolean {
    val bootWrapKey = VaultKeyDerivation.deriveBootWrapKey(sBio, bootCount)
    var innerBlob: ByteArray? = null
    var outerBlob: ByteArray? = null
    return try {
        innerBlob = encryptAesGcm(
            keyBytes = bootWrapKey,
            aad = VaultKeyDerivation.bootWrapInfo(bootCount),
            plaintext = vmk
        ) ?: return false
        outerBlob = VaultBootGate.bootKeyProvider.wrapWithBootKey(context, innerBlob) ?: return false
        context.config.vaultBootWrappedVmk = Base64.getEncoder().encodeToString(outerBlob)
        true
    } finally {
        bootWrapKey.fill(0)
        innerBlob?.fill(0)
        outerBlob?.fill(0)
    }
}

private fun encryptAesGcm(keyBytes: ByteArray, aad: ByteArray, plaintext: ByteArray): ByteArray? {
    val iv = ByteArray(GCM_IV_LENGTH)
    SecureRandom().nextBytes(iv)
    var encrypted: ByteArray? = null
    return try {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        encrypted = cipher.doFinal(plaintext)
        combineIvAndCiphertext(iv, encrypted)
    } catch (_: Throwable) {
        null
    } finally {
        iv.fill(0)
        encrypted?.fill(0)
    }
}

private fun decryptAesGcm(keyBytes: ByteArray, aad: ByteArray, blob: ByteArray): ByteArray? {
    if (blob.size <= GCM_IV_LENGTH) return null
    val iv = blob.copyOfRange(0, GCM_IV_LENGTH)
    val encrypted = blob.copyOfRange(GCM_IV_LENGTH, blob.size)
    return try {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        cipher.doFinal(encrypted)
    } catch (_: Throwable) {
        null
    } finally {
        iv.fill(0)
        encrypted.fill(0)
    }
}

@VisibleForTesting
internal fun resetVaultBootGateTestHooks() {
    VaultBootGate.bootKeyProvider = AndroidKeystoreBootKeyProvider
    VaultBootGate.bootCountProvider = { ctx ->
        runCatching {
            Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, BOOT_COUNT_UNSET)
        }.getOrDefault(BOOT_COUNT_UNSET)
    }
    VaultBootGate.dePrefsProvider = { ctx ->
        runCatching {
            ctx.createDeviceProtectedStorageContext().getSharedPreferences(DE_PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }
}

/**
 * Enforces ADR 0012 D4 / O1-C post-reboot biometric gating using a StrongBox/TEE AES-256-GCM
 * double-envelope and per-boot `K_boot` hardware kill-switch.
 */
object VaultBootGate {
    const val ENVELOPE_VERSION_LEGACY = 0
    const val ENVELOPE_VERSION_DOUBLE = 2

    @VisibleForTesting
    internal var bootKeyProvider: BootKeyProvider = AndroidKeystoreBootKeyProvider

    @VisibleForTesting
    internal var bootCountProvider: (Context) -> Int = { ctx ->
        runCatching {
            Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, BOOT_COUNT_UNSET)
        }.getOrDefault(BOOT_COUNT_UNSET)
    }

    @VisibleForTesting
    internal var dePrefsProvider: (Context) -> SharedPreferences? = { ctx ->
        runCatching {
            ctx.createDeviceProtectedStorageContext().getSharedPreferences(DE_PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }

    fun syncDeviceEncryptedPolicyFlag(context: Context) {
        val enabled = context.config.requireVaultPasswordAfterReboot
        runCatching {
            dePrefsProvider(context)?.edit {
                putBoolean(DE_KEY_REQUIRE_PASSWORD_AFTER_REBOOT, enabled)
            }
        }
    }

    fun isRequirePasswordAfterRebootDeviceEncrypted(context: Context): Boolean {
        return runCatching {
            dePrefsProvider(context)?.getBoolean(DE_KEY_REQUIRE_PASSWORD_AFTER_REBOOT, true) ?: true
        }.getOrDefault(true)
    }

    fun createDoubleEnvelope(context: Context, vmk: ByteArray, sBio: ByteArray): Boolean {
        if (vmk.size != VMK_BYTES || sBio.size != VMK_BYTES) return false
        val currentBootCount = bootCountProvider(context)
        val bioSealKey = VaultKeyDerivation.deriveBioSealKey(vmk)
        val sealedSbio = try {
            encryptAesGcm(
                keyBytes = bioSealKey,
                aad = VaultKeyDerivation.DOMAIN_BIO_SEAL.toByteArray(Charsets.UTF_8),
                plaintext = sBio
            )
        } finally {
            bioSealKey.fill(0)
        }
        if (sealedSbio == null) return false

        context.config.vaultBioSealedSbio = Base64.getEncoder().encodeToString(sealedSbio)
        sealedSbio.fill(0)

        if (!sealBootVmk(context, vmk, sBio, currentBootCount)) {
            context.config.vaultBioSealedSbio = ""
            return false
        }
        context.config.vaultBiometricEnvelopeVersion = ENVELOPE_VERSION_DOUBLE
        context.config.vaultLastManualUnlockBootCount = currentBootCount
        syncDeviceEncryptedPolicyFlag(context)
        return true
    }

    fun rebindBootEnvelopeOnManualUnlock(context: Context, vmk: ByteArray) {
        val currentBootCount = bootCountProvider(context)
        context.config.vaultLastManualUnlockBootCount = currentBootCount
        syncDeviceEncryptedPolicyFlag(context)

        if (!context.config.isVaultBiometricEnabled ||
            context.config.vaultBiometricEnvelopeVersion != ENVELOPE_VERSION_DOUBLE
        ) {
            return
        }
        val sealedB64 = context.config.vaultBioSealedSbio
        if (sealedB64.isEmpty()) return
        val sealedBytes = runCatching { Base64.getMimeDecoder().decode(sealedB64) }.getOrNull() ?: return
        val bioSealKey = VaultKeyDerivation.deriveBioSealKey(vmk)
        var sBio: ByteArray? = null
        try {
            sBio = decryptAesGcm(
                keyBytes = bioSealKey,
                aad = VaultKeyDerivation.DOMAIN_BIO_SEAL.toByteArray(Charsets.UTF_8),
                blob = sealedBytes
            )
            if (sBio != null && sBio.size == VMK_BYTES) {
                sealBootVmk(context, vmk, sBio, currentBootCount)
            }
        } finally {
            sealedBytes.fill(0)
            bioSealKey.fill(0)
            sBio?.fill(0)
        }
    }

    fun unwrapBootVmk(context: Context, sBio: ByteArray): ByteArray? {
        if (sBio.size != VMK_BYTES || isBiometricBlockedAfterReboot(context)) return null
        val wrappedB64 = context.config.vaultBootWrappedVmk
        if (wrappedB64.isEmpty()) return null
        val outerBlob = runCatching { Base64.getMimeDecoder().decode(wrappedB64) }.getOrNull() ?: return null
        val expectedBootCount = if (context.config.requireVaultPasswordAfterReboot) {
            bootCountProvider(context)
        } else {
            context.config.vaultLastManualUnlockBootCount
        }
        val bootWrapKey = VaultKeyDerivation.deriveBootWrapKey(sBio, expectedBootCount)
        var innerBlob: ByteArray? = null
        return try {
            innerBlob = bootKeyProvider.unwrapWithBootKey(context, outerBlob) ?: return null
            val vmk = decryptAesGcm(
                keyBytes = bootWrapKey,
                aad = VaultKeyDerivation.bootWrapInfo(expectedBootCount),
                blob = innerBlob
            )
            if (vmk == null || vmk.size != VMK_BYTES) {
                vmk?.fill(0)
                null
            } else {
                vmk
            }
        } finally {
            outerBlob.fill(0)
            bootWrapKey.fill(0)
            innerBlob?.fill(0)
        }
    }

    fun purgeBootKey(context: Context? = null) {
        runCatching { bootKeyProvider.deleteBootKey() }
        if (context != null) {
            context.config.vaultBootWrappedVmk = ""
        }
    }

    fun enforceBootPolicyIfNeeded(context: Context) {
        syncDeviceEncryptedPolicyFlag(context)
        if (!context.config.requireVaultPasswordAfterReboot) return
        val currentBootCount = bootCountProvider(context)
        val lastBoot = context.config.vaultLastManualUnlockBootCount
        if (currentBootCount >= 0 && lastBoot != currentBootCount) {
            purgeBootKey(context)
        }
    }

    fun isBiometricBlockedAfterReboot(context: Context): Boolean {
        enforceBootPolicyIfNeeded(context)
        val requireAfterReboot = context.config.requireVaultPasswordAfterReboot
        val isDoubleEnvelope = context.config.vaultBiometricEnvelopeVersion == ENVELOPE_VERSION_DOUBLE
        if (requireAfterReboot) {
            val currentBootCount = bootCountProvider(context)
            val lastBoot = context.config.vaultLastManualUnlockBootCount
            val bootMismatch = currentBootCount >= 0 && lastBoot != currentBootCount
            val missingDoubleEnvelope = isDoubleEnvelope &&
                (context.config.vaultBootWrappedVmk.isEmpty() || !bootKeyProvider.hasBootKey())
            return bootMismatch || missingDoubleEnvelope
        }
        return isDoubleEnvelope &&
            (context.config.vaultBootWrappedVmk.isEmpty() || !bootKeyProvider.hasBootKey())
    }

    fun clearBootEnvelope(context: Context) {
        purgeBootKey(context)
        context.config.vaultBioSealedSbio = ""
        context.config.vaultBiometricEnvelopeVersion = ENVELOPE_VERSION_LEGACY
        context.config.vaultLastManualUnlockBootCount = BOOT_COUNT_UNSET
    }

    fun onRequirePasswordAfterRebootToggled(context: Context, enabled: Boolean) {
        context.config.requireVaultPasswordAfterReboot = enabled
        if (enabled && context.config.vaultLastManualUnlockBootCount < 0) {
            val bootCount = bootCountProvider(context)
            if (bootCount >= 0) {
                context.config.vaultLastManualUnlockBootCount = bootCount
            }
        }
        syncDeviceEncryptedPolicyFlag(context)
    }
}
