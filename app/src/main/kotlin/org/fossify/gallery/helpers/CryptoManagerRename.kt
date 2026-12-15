package org.fossify.gallery.helpers

import org.fossify.commons.extensions.isGif
import org.fossify.commons.extensions.isImageFast
import org.fossify.commons.extensions.isRawFast
import org.fossify.commons.extensions.isSvg
import org.fossify.commons.extensions.isVideoFast
import org.fossify.gallery.helpers.CryptoManager.TargetEncryptedIndex
import org.fossify.gallery.helpers.vault.VaultContainerWriter
import java.io.File

/**
 * Validates a rename and returns the current metadata, or null when the rename must not
 * proceed. Invariant: an encrypted album never holds two files with the same original
 * name. Manual renames and internal renames alike must not create such a pair; callers
 * that need an automatic alternative name compute one via TargetEncryptedIndex beforehand.
 * The single exception is an explicit OVERWRITE transfer ([allowNameCollision]), whose
 * colliding entries are deleted right after this rename commits.
 */
internal fun CryptoManager.validatedMetaForRename(
    encryptedFile: File,
    trimmedName: String,
    skipIntegrityCheck: Boolean,
    allowNameCollision: Boolean
): EncryptedFileMetadata? {
    if (!encryptedFile.exists() || !encryptedFile.isFile || !isEncryptedFile(encryptedFile.name)) return null
    if (trimmedName.isEmpty() || !isVaultUnlocked) return null
    val meta = readMetadata(encryptedFile, includeThumbnail = false) ?: return null
    if (meta.originalName == trimmedName) return meta

    val parentDir = encryptedFile.parentFile ?: return null
    val nameTaken = !allowNameCollision &&
        TargetEncryptedIndex(parentDir).findExactEntries(trimmedName)
            .any { it.first.absolutePath != encryptedFile.absolutePath }
    val integrityFailed = !skipIntegrityCheck && meta.isMacAuthenticated &&
        !verifyFileIntegrity(encryptedFile)
    if (nameTaken || integrityFailed) return null
    return meta
}

internal fun CryptoManager.rewriteRenamedContainer(
    encryptedFile: File,
    tempFile: File,
    meta: EncryptedFileMetadata,
    trimmedName: String,
    thumbBytes: ByteArray,
    syncParentDir: Boolean
): Long? {
    val fileId = meta.fileId ?: return null
    val updatedMediaType = updatedMediaTypeForRename(meta, trimmedName)
    return VaultContainerWriter.rewriteContainer(
        source = encryptedFile,
        target = tempFile,
        keyId = meta.keyId,
        fileId = fileId,
        version = meta.version,
        sourcePayloadOffset = meta.payloadOffset,
        ciphertextLength = meta.ciphertextLength,
        segmentSize = meta.segmentSize,
        metadata = VaultContainerWriter.ContainerMetadataFields(
            originalName = trimmedName,
            lastModified = meta.lastModified,
            dateTaken = meta.dateTaken,
            originalSize = meta.originalSize,
            mediaType = updatedMediaType,
            videoDuration = meta.videoDuration,
            thumbnail = if (thumbBytes.isNotEmpty()) thumbBytes else null
        ),
        syncFile = syncParentDir
    )
}

