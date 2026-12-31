package org.fossify.gallery.helpers

import android.content.Context
import org.fossify.gallery.extensions.markReferencesOnDecrypt
import org.fossify.gallery.extensions.markReferencesOnEncrypt
import org.fossify.gallery.extensions.updateDBMediaPath
import org.fossify.gallery.extensions.updateVirtualAlbumItemPath
import java.io.File

internal object SkippedCryptoCleanupHelper {

    fun partitionSkippedFiles(
        skippedFiles: List<File>,
        identicalTargetMap: Map<String, File>
    ): Pair<List<File>, List<File>> = skippedFiles.partition { it.absolutePath in identicalTargetMap }

    fun canDeleteSource(
        context: Context,
        file: File,
        isEnc: Boolean,
        identicalTarget: File?,
        allowUnverifiedNonIdentical: Boolean
    ): Boolean {
        if (identicalTarget == null) return allowUnverifiedNonIdentical
        if (!isVerifiedIdenticalTarget(file, isEnc, identicalTarget)) return false
        updateSkippedIdenticalReferences(context, file, file.absolutePath, isEnc, identicalTarget)
        return true
    }

    fun deleteSourceFile(context: Context, file: File, isEnc: Boolean): Boolean {
        val deleted = if (isEnc) {
            CryptoManager.deleteEncryptedFile(context, file)
        } else {
            CryptoManager.secureWipeAndDeleteFile(context, file)
        }
        return deleted || !file.exists()
    }

    private fun isVerifiedIdenticalTarget(file: File, isEnc: Boolean, identicalTarget: File): Boolean {
        if (!file.isFile || !identicalTarget.isFile) return false
        val isTargetEnc = CryptoManager.isEncryptedFile(identicalTarget.name)
        return when {
            !isEnc && isTargetEnc -> CryptoManager.arePlainAndEncryptedIdentical(
                plainFile = file,
                encryptedFile = identicalTarget,
                verifyIntegrity = true,
                fastSampling = false
            )
            isEnc && !isTargetEnc -> CryptoManager.arePlainAndEncryptedIdentical(
                plainFile = identicalTarget,
                encryptedFile = file,
                verifyIntegrity = true,
                fastSampling = false
            )
            isEnc && isTargetEnc -> verifyBothEncryptedIdentical(file, identicalTarget)
            else -> CryptoManager.arePlainFilesIdentical(file, identicalTarget, fastSampling = false)
        }
    }

    private fun verifyBothEncryptedIdentical(file: File, identicalTarget: File): Boolean {
        val metaA = CryptoManager.readMetadata(file, includeThumbnail = false, cacheResult = false) ?: return false
        val metaB = CryptoManager.readMetadata(identicalTarget, includeThumbnail = false, cacheResult = false)
            ?: return false
        return CryptoManager.verifyFileIntegrity(file, metaA) &&
            CryptoManager.verifyFileIntegrity(identicalTarget, metaB) &&
            CryptoManager.areEncryptedFilesIdenticalContent(
                fileA = file,
                metaA = metaA,
                fileB = identicalTarget,
                metaB = metaB,
                fastSampling = false
            )
    }

    private fun updateSkippedIdenticalReferences(
        context: Context,
        file: File,
        sourcePath: String,
        isEnc: Boolean,
        identicalTarget: File
    ) {
        val isTargetEnc = CryptoManager.isEncryptedFile(identicalTarget.name)
        when {
            !isEnc && isTargetEnc -> {
                val plainIdentity = runCatching { MediaIdentity.ofWithFolder(context, file) }.getOrNull()
                runCatching {
                    context.markReferencesOnEncrypt(
                        sourcePath = sourcePath,
                        encPath = identicalTarget.absolutePath,
                        plaintextIdentity = plainIdentity,
                        markPlaintextDormant = true
                    )
                }
            }
            isEnc && !isTargetEnc -> runCatching {
                context.markReferencesOnDecrypt(
                    encPath = sourcePath,
                    decryptedFile = identicalTarget,
                    hideStealthReferences = true
                )
            }
            isEnc && isTargetEnc -> runCatching {
                context.updateVirtualAlbumItemPath(sourcePath, identicalTarget.absolutePath)
            }
            else -> runCatching { context.updateDBMediaPath(sourcePath, identicalTarget.absolutePath) }
        }
    }
}
