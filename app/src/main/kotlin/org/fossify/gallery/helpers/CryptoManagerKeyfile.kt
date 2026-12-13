package org.fossify.gallery.helpers

import android.content.Context
import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.virtualAlbumsDB
import java.io.File
import java.io.IOException

internal fun CryptoManager.validateSetupTarget(context: Context, customTargetDir: File?) {
    if (customTargetDir != null) {
        check(resolveExistingVaultInDirectory(customTargetDir) == null) {
            "Vault already exists at target location! Unlock instead of overwriting."
        }
        prepareVaultLocationSwitch(context, null)
    } else {
        check(!hasExistingVault(context) || isVaultUnlocked) {
            "Vault is locked! Cannot update credentials without unlocking first."
        }
    }
}

internal fun CryptoManager.createVaultHeaderNativeWithRetry(
    context: Context,
    secretBytes: ByteArray,
    keyfileMaterial: ByteArray?,
    protectionType: Int,
    isNewVault: Boolean
): ByteArray {
    val (argon2MemoryKb, argon2Iterations, argon2Parallelism) = resolveArgon2Params(context)
    fun invokeNative(): ByteArray = if (keyfileMaterial != null) {
        NativeVaultSession.createOrUpdateVaultHeaderWithKeyfileNative(
            secretBytes, keyfileMaterial, argon2MemoryKb, argon2Iterations, argon2Parallelism,
            protectionType, isNewVault
        )
    } else {
        NativeVaultSession.createOrUpdateVaultHeaderNative(
            secretBytes, argon2MemoryKb, argon2Iterations, argon2Parallelism, protectionType, isNewVault
        )
    }
    return try {
        invokeNative()
    } catch (_: OutOfMemoryError) {
        trimGlideMemoryCache(context)
        invokeNative()
    }
}

/**
 * Header-only `.vault` v1 re-wrap when adding, rotating, or removing a keyfile (ADR 0012 O6-A).
 * Preserves existing VMK/KEK and media containers while clearing biometric bindings (just like
 * password changes) and never copying any keyfile into CLI Bridge staging directories.
 */
internal fun CryptoManager.rewrapVaultHeaderForKeyfileChange(
    context: Context,
    verifiedSecret: CharArray,
    newKeyfileMaterial: ByteArray?
): Boolean {
    if (!isVaultUnlocked) return false
    val vaultRoot = locateVaultRootOnDisk(context) ?: return false
    val headerFile = File(vaultRoot, VAULT_HEADER_FILE)
    if (!isValidVaultHeader(headerFile)) return false

    val existingParsed = readParsedVaultHeader(headerFile) ?: return false
    val storedProtectionType = existingParsed.storedProtectionType
    existingParsed.wipe()

    val previousHeaderBytes = runCatching { headerFile.readBytes() }.getOrNull() ?: return false
    val secretBytes = NativeVaultSession.secretCharsToUtf8Bytes(verifiedSecret)
    return try {
        val (argon2MemoryKb, argon2Iterations, argon2Parallelism) = resolveArgon2Params(context)
        val protectionType = getVaultProtectionType(context) ?: storedProtectionType
        val newHeaderBytes = try {
            NativeVaultSession.createOrUpdateVaultHeaderWithKeyfileNative(
                secretBytes,
                newKeyfileMaterial,
                argon2MemoryKb,
                argon2Iterations,
                argon2Parallelism,
                protectionType,
                false
            )
        } catch (_: OutOfMemoryError) {
            trimGlideMemoryCache(context)
            NativeVaultSession.createOrUpdateVaultHeaderWithKeyfileNative(
                secretBytes,
                newKeyfileMaterial,
                argon2MemoryKb,
                argon2Iterations,
                argon2Parallelism,
                protectionType,
                false
            )
        }
        val persisted = persistRewrappedVaultHeader(context, vaultRoot, headerFile, newHeaderBytes)
        if (persisted) {
            clearBiometricKey(context)
            runCatching { CliBridgeManager.syncRewrappedHeader(context, vaultRoot, previousHeaderBytes) }
        }
        persisted
    } catch (_: OutOfMemoryError) {
        trimGlideMemoryCache(context)
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IllegalStateException) {
        false
    } catch (_: IOException) {
        false
    } finally {
        secretBytes.fill(0)
    }
}

internal fun CryptoManager.applyCredentialSetupConfig(
    context: Context,
    secretLength: Int,
    protectionType: Int,
    isNewVault: Boolean
): String {
    val marker = "argon2id_aes256_gcm"
    context.config.hiddenPasswordHash = marker
    context.config.hiddenProtectionType = protectionType
    VaultAuthInputHelper.pinDotsHiddenForLongPinInProcess =
        protectionType == PROTECTION_PIN && secretLength > VAULT_PIN_DOTS_MAX_LENGTH
    // Credential (re)setup is a hard reset for the optional PIN-dot display: the previous
    // secret's opt-in and persisted length belonged to the old credential and must not carry
    // over. The user re-enables it explicitly (which re-authenticates the new PIN length).
    context.config.showVaultPinDots = false
    context.config.vaultPinLength = 0
    context.config.isHiddenPasswordProtectionOn = true

    if (isNewVault) {
        runCatching { VirtualAlbumSyncManager.evictHiddenVirtualAlbumsFromDbCache(context) }
    }

    runCatching { getOrCreateDefaultHiddenAlbum(context) }

    ensureBackgroundThread {
        runCatching {
            getOrCreateDefaultHiddenAlbum(context)
            context.virtualAlbumsDB.getAllAlbums()
                .filter { it.isHidden && !isEncryptedVaultString(it.name) }
                .forEach { album ->
                    val albumId = album.id ?: return@forEach
                    val encName = encryptStringForVault(context, album.name, "album")
                    context.virtualAlbumsDB.updateAlbumVisibilityAndName(albumId, true, encName)
                }
        }
    }

    return marker
}
