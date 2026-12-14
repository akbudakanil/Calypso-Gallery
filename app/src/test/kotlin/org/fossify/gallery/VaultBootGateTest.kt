package org.fossify.gallery

import android.content.Context
import android.content.Intent
import android.os.Build
import android.security.keystore.KeyProperties
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.BiometricHardwareBacking
import org.fossify.gallery.helpers.BootKeyProvider
import org.fossify.gallery.helpers.KeystoreHardwarePolicy
import org.fossify.gallery.helpers.VaultBootGate
import org.fossify.gallery.helpers.requireVaultPasswordAfterReboot
import org.fossify.gallery.helpers.resetVaultBootGateTestHooks
import org.fossify.gallery.helpers.vaultBioSealedSbio
import org.fossify.gallery.helpers.vaultBiometricEnvelopeVersion
import org.fossify.gallery.helpers.vaultBootWrappedVmk
import org.fossify.gallery.helpers.vaultLastManualUnlockBootCount
import org.fossify.gallery.receivers.VaultBootReceiver
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val GCM_IV_LEN = 12
private const val GCM_TAG_BITS = 128
private const val AES_KEY_LEN = 32
private const val INITIAL_BOOT_COUNT = 10
private const val NEXT_BOOT_COUNT = 11

class VaultBootGateTest : VaultLockPolicyTestBase() {

    private lateinit var fakeBootKeyProvider: InMemoryBootKeyProvider
    private lateinit var dePrefs: InMemoryPrefs
    private var simulatedBootCount = INITIAL_BOOT_COUNT

    @Before
    fun setUpBootGate() {
        fakeBootKeyProvider = InMemoryBootKeyProvider()
        dePrefs = InMemoryPrefs()
        simulatedBootCount = INITIAL_BOOT_COUNT
        VaultBootGate.bootKeyProvider = fakeBootKeyProvider
        VaultBootGate.bootCountProvider = { simulatedBootCount }
        VaultBootGate.dePrefsProvider = { dePrefs }
    }

    @After
    fun tearDownBootGate() {
        resetVaultBootGateTestHooks()
    }

    @Test
    fun requirePasswordAfterRebootDefaultsToTrueAndMirrorsToDePrefs() {
        assertTrue(testContext.config.requireVaultPasswordAfterReboot)
        assertTrue(VaultBootGate.isRequirePasswordAfterRebootDeviceEncrypted(testContext))

        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, false)
        assertFalse(testContext.config.requireVaultPasswordAfterReboot)
        assertFalse(VaultBootGate.isRequirePasswordAfterRebootDeviceEncrypted(testContext))

        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, true)
        assertTrue(testContext.config.requireVaultPasswordAfterReboot)
        assertTrue(VaultBootGate.isRequirePasswordAfterRebootDeviceEncrypted(testContext))
    }

    @Test
    fun doubleEnvelopeRoundTripAndHardwareBootKeyPurgeBehavior() {
        val vmk = ByteArray(AES_KEY_LEN) { (it * 3 + 7).toByte() }
        val sBio = ByteArray(AES_KEY_LEN) { (it * 5 + 11).toByte() }

        assertTrue(VaultBootGate.createDoubleEnvelope(testContext, vmk, sBio))
        assertEquals(VaultBootGate.ENVELOPE_VERSION_DOUBLE, testContext.config.vaultBiometricEnvelopeVersion)
        assertEquals(INITIAL_BOOT_COUNT, testContext.config.vaultLastManualUnlockBootCount)
        assertTrue(testContext.config.vaultBioSealedSbio.isNotEmpty())
        assertTrue(testContext.config.vaultBootWrappedVmk.isNotEmpty())
        assertTrue(fakeBootKeyProvider.hasBootKey())
        assertFalse(VaultBootGate.isBiometricBlockedAfterReboot(testContext))

        val unwrapped = VaultBootGate.unwrapBootVmk(testContext, sBio)
        assertNotNull(unwrapped)
        assertArrayEquals(vmk, unwrapped)

        // Wrong sBio must fail AEAD authentication.
        val wrongSbio = sBio.copyOf().apply { this[0] = (this[0].toInt() xor 0x01).toByte() }
        assertNull(VaultBootGate.unwrapBootVmk(testContext, wrongSbio))

        // Hardware deletion of K_boot blocks biometric unlock until manual rebind.
        fakeBootKeyProvider.deleteBootKey()
        assertTrue(VaultBootGate.isBiometricBlockedAfterReboot(testContext))
        assertNull(VaultBootGate.unwrapBootVmk(testContext, sBio))
    }

    @Test
    fun rebootBlocksBiometricsWhenEnabledAndSilentRebindRestoresAfterManualUnlock() {
        val vmk = ByteArray(AES_KEY_LEN) { (it + 1).toByte() }
        val sBio = ByteArray(AES_KEY_LEN) { (it + 65).toByte() }
        testContext.config.isVaultBiometricEnabled = true
        assertTrue(VaultBootGate.createDoubleEnvelope(testContext, vmk, sBio))

        // Simulate reboot: BOOT_COUNT increments.
        simulatedBootCount = NEXT_BOOT_COUNT
        assertTrue(VaultBootGate.isBiometricBlockedAfterReboot(testContext))
        assertFalse(fakeBootKeyProvider.hasBootKey())
        assertEquals("", testContext.config.vaultBootWrappedVmk)
        assertNull(VaultBootGate.unwrapBootVmk(testContext, sBio))

        // Manual unlock recovers sBio silently from vmkSealedSbio and rebinds K_boot + bootVmkBlob.
        VaultBootGate.rebindBootEnvelopeOnManualUnlock(testContext, vmk)
        assertFalse(VaultBootGate.isBiometricBlockedAfterReboot(testContext))
        assertTrue(fakeBootKeyProvider.hasBootKey())
        assertEquals(NEXT_BOOT_COUNT, testContext.config.vaultLastManualUnlockBootCount)

        val unwrappedAfterRebind = VaultBootGate.unwrapBootVmk(testContext, sBio)
        assertNotNull(unwrappedAfterRebind)
        assertArrayEquals(vmk, unwrappedAfterRebind)
    }

    @Test
    fun rebootDoesNotBlockOrPurgeWhenPolicyIsDisabled() {
        val vmk = ByteArray(AES_KEY_LEN) { (it * 7 + 2).toByte() }
        val sBio = ByteArray(AES_KEY_LEN) { (it * 9 + 4).toByte() }
        testContext.config.isVaultBiometricEnabled = true
        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, false)
        assertTrue(VaultBootGate.createDoubleEnvelope(testContext, vmk, sBio))

        // Simulate reboot while policy is OFF.
        simulatedBootCount = NEXT_BOOT_COUNT
        VaultBootGate.enforceBootPolicyIfNeeded(testContext)
        assertFalse(VaultBootGate.isBiometricBlockedAfterReboot(testContext))
        assertTrue(fakeBootKeyProvider.hasBootKey())
        assertTrue(testContext.config.vaultBootWrappedVmk.isNotEmpty())

        val unwrapped = VaultBootGate.unwrapBootVmk(testContext, sBio)
        assertNotNull(unwrapped)
        assertArrayEquals(vmk, unwrapped)
    }

    @Test
    fun legacySingleLayerEnrollmentUsesBootCountGateFallback() {
        testContext.config.isVaultBiometricEnabled = true
        testContext.config.vaultBiometricEnvelopeVersion = VaultBootGate.ENVELOPE_VERSION_LEGACY
        testContext.config.vaultLastManualUnlockBootCount = INITIAL_BOOT_COUNT

        assertFalse(VaultBootGate.isBiometricBlockedAfterReboot(testContext))

        simulatedBootCount = NEXT_BOOT_COUNT
        assertTrue(VaultBootGate.isBiometricBlockedAfterReboot(testContext))

        // Disabling D4 unblocks legacy enrollment immediately.
        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, false)
        assertFalse(VaultBootGate.isBiometricBlockedAfterReboot(testContext))

        // Re-enabling D4 still blocks until manual unlock updates boot count.
        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, true)
        assertTrue(VaultBootGate.isBiometricBlockedAfterReboot(testContext))

        VaultBootGate.rebindBootEnvelopeOnManualUnlock(testContext, ByteArray(AES_KEY_LEN))
        assertFalse(VaultBootGate.isBiometricBlockedAfterReboot(testContext))
        assertEquals(NEXT_BOOT_COUNT, testContext.config.vaultLastManualUnlockBootCount)
    }

    @Test
    fun bootReceiverRespectsDeviceEncryptedFlagOnLockedBootAndPurgesOnBootCompleted() {
        val vmk = ByteArray(AES_KEY_LEN) { 0x33 }
        val sBio = ByteArray(AES_KEY_LEN) { 0x55 }
        val receiver = VaultBootReceiver()

        // When DE flag is false, LOCKED_BOOT_COMPLETED must leave K_boot intact.
        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, false)
        assertTrue(VaultBootGate.createDoubleEnvelope(testContext, vmk, sBio))
        receiver.handleAction(testContext, Intent.ACTION_LOCKED_BOOT_COMPLETED)
        assertTrue(fakeBootKeyProvider.hasBootKey())
        assertTrue(testContext.config.vaultBootWrappedVmk.isNotEmpty())

        // When DE flag is true, LOCKED_BOOT_COMPLETED purges K_boot hardware key immediately.
        VaultBootGate.onRequirePasswordAfterRebootToggled(testContext, true)
        receiver.handleAction(testContext, Intent.ACTION_LOCKED_BOOT_COMPLETED)
        assertFalse(fakeBootKeyProvider.hasBootKey())
        assertTrue(testContext.config.vaultBootWrappedVmk.isNotEmpty())

        // BOOT_COMPLETED clears bootVmkBlob as well.
        assertTrue(VaultBootGate.createDoubleEnvelope(testContext, vmk, sBio))
        receiver.handleAction(testContext, Intent.ACTION_BOOT_COMPLETED)
        assertFalse(fakeBootKeyProvider.hasBootKey())
        assertEquals("", testContext.config.vaultBootWrappedVmk)
    }

    @Test
    fun keystoreHardwarePolicyRejectsTeeDowngradeOnStrongBoxDevicesAndSoftwareEverywhere() {
        // API 31+ on a StrongBox-capable device: only SECURITY_LEVEL_STRONGBOX is accepted.
        assertEquals(
            BiometricHardwareBacking.HARDWARE_BACKED,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.S,
                strongBoxRequired = true,
                securityLevel = KeyProperties.SECURITY_LEVEL_STRONGBOX,
                insideSecureHardware = true
            )
        )
        assertEquals(
            BiometricHardwareBacking.SOFTWARE_ONLY,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.S,
                strongBoxRequired = true,
                securityLevel = KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT,
                insideSecureHardware = true
            )
        )
        assertEquals(
            BiometricHardwareBacking.SOFTWARE_ONLY,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.S,
                strongBoxRequired = true,
                securityLevel = KeyProperties.SECURITY_LEVEL_SOFTWARE,
                insideSecureHardware = false
            )
        )

        // API 31+ on a device without StrongBox hardware: TEE and StrongBox pass; software fails.
        assertEquals(
            BiometricHardwareBacking.HARDWARE_BACKED,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.S,
                strongBoxRequired = false,
                securityLevel = KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT,
                insideSecureHardware = true
            )
        )
        assertEquals(
            BiometricHardwareBacking.SOFTWARE_ONLY,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.S,
                strongBoxRequired = false,
                securityLevel = KeyProperties.SECURITY_LEVEL_SOFTWARE,
                insideSecureHardware = false
            )
        )

        // API 28-30: falls back to isInsideSecureHardware.
        assertEquals(
            BiometricHardwareBacking.HARDWARE_BACKED,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.R,
                strongBoxRequired = true,
                securityLevel = null,
                insideSecureHardware = true
            )
        )
        assertEquals(
            BiometricHardwareBacking.SOFTWARE_ONLY,
            KeystoreHardwarePolicy.evaluateSecurityLevel(
                sdkInt = Build.VERSION_CODES.R,
                strongBoxRequired = false,
                securityLevel = null,
                insideSecureHardware = false
            )
        )
    }

    @Test
    fun biometricAndBootKeyGeneratorsNeverSilentlyFallbackFromStrongBoxToTee() {
        val biometricsText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerBiometrics.kt"
        ).readText()
        val bootGateText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultBootGate.kt"
        ).readText()

        assertTrue(
            "K_bio must query KeystoreHardwarePolicy.hasStrongBoxHardware without silent TEE fallback",
            biometricsText.contains("KeystoreHardwarePolicy.hasStrongBoxHardware(context)") &&
                !biometricsText.contains("buildSpec(strongBox = false)")
        )
        assertTrue(
            "K_boot must query KeystoreHardwarePolicy.hasStrongBoxHardware and verify KeyInfo",
            bootGateText.contains("KeystoreHardwarePolicy.hasStrongBoxHardware(context)") &&
                bootGateText.contains("KeystoreHardwarePolicy.checkKeyHardwareBacking(context, key)") &&
                !bootGateText.contains("buildSpec(strongBox = false)")
        )
    }

    private class InMemoryBootKeyProvider : BootKeyProvider {
        private var keyBytes: ByteArray? = null

        override fun wrapWithBootKey(context: Context, plaintext: ByteArray): ByteArray? {
            if (keyBytes == null) {
                keyBytes = ByteArray(AES_KEY_LEN).also { SecureRandom().nextBytes(it) }
            }
            val key = keyBytes ?: return null
            val iv = ByteArray(GCM_IV_LEN).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plaintext)
            return ByteArray(GCM_IV_LEN + encrypted.size).apply {
                System.arraycopy(iv, 0, this, 0, GCM_IV_LEN)
                System.arraycopy(encrypted, 0, this, GCM_IV_LEN, encrypted.size)
            }
        }

        override fun unwrapWithBootKey(context: Context, blob: ByteArray): ByteArray? {
            val key = keyBytes ?: return null
            if (blob.size <= GCM_IV_LEN) return null
            val iv = blob.copyOfRange(0, GCM_IV_LEN)
            val encrypted = blob.copyOfRange(GCM_IV_LEN, blob.size)
            return runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.doFinal(encrypted)
            }.getOrNull()
        }

        override fun deleteBootKey() {
            keyBytes?.fill(0)
            keyBytes = null
        }

        override fun hasBootKey(): Boolean = keyBytes != null
    }
}
