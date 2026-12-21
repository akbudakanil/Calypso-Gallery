package org.fossify.gallery.helpers

import android.content.Context
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getFileOutputStreamSync
import org.fossify.commons.extensions.getMimeType
import org.fossify.commons.extensions.isAccessibleWithSAFSdk30
import org.fossify.commons.extensions.isPathOnOTG
import org.fossify.commons.extensions.isRestrictedSAFOnlyRoot
import org.fossify.commons.extensions.rescanPaths
import org.fossify.commons.extensions.updateLastModified
import org.fossify.gallery.extensions.dateTakensDB
import org.fossify.gallery.helpers.media.IsolatedMetadataCache
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/** Outcome summary for an in-place Properties metadata sanitization batch. */
data class BatchSanitizeResult(
    val succeeded: Int,
    val skipped: Int,
    val failed: Int
)

private const val STREAM_BUFFER_SIZE = 8192
private const val BACKUP_PREFIX = ".calypso_meta_bak_"
private const val TARGET_SIDECAR_EXT = ".target"

/**
 * Orchestrates safe, fail-closed in-place metadata sanitization for plaintext media files from
 * Properties. Never anonymizes filenames, stages sanitized output in an app-private temp folder
 * before touching the original, preserves filesystem `lastModified` in both scopes, and refreshes
 * MediaStore, `dateTakensDB`, and [IsolatedMetadataCache].
 */
object InPlaceMetadataSanitizer {

    internal const val STAGING_DIR_NAME = "metadata_sanitize_tmp"
    internal const val OPERATION_OWNER = "metadata-sanitize"

    fun clearTemp(context: Context) {
        if (ForegroundOperationRegistry.isActiveWithOwner(OPERATION_OWNER)) return
        val cacheRoot = runCatching { context.cacheDir }.getOrNull() ?: return
        val stagingDir = File(cacheRoot, STAGING_DIR_NAME)
        if (stagingDir.exists()) {
            recoverInterruptedBackups(stagingDir)
            CryptoManager.secureWipeDirectoryContents(stagingDir, deleteRoot = true)
            runCatching { stagingDir.deleteRecursively() }
        }
    }

    fun isEligibleForScope(path: String, scope: MetadataRemovalScope): Boolean = when (scope) {
        MetadataRemovalScope.LOCATION_ONLY -> MediaMetadataSanitizer.isSupportedImage(path)
        MetadataRemovalScope.ALL_METADATA -> MediaMetadataSanitizer.isSupportedMedia(path)
    }

    fun sanitizeInPlace(
        activity: BaseSimpleActivity,
        paths: List<String>,
        scope: MetadataRemovalScope,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): BatchSanitizeResult {
        val eligible = ArrayList<File>()
        var skipped = 0
        paths.forEach { path ->
            val file = File(path)
            if (isEligibleForScope(path, scope) && file.isFile) {
                eligible.add(file)
            } else {
                skipped++
            }
        }
        if (eligible.isEmpty()) {
            return BatchSanitizeResult(succeeded = 0, skipped = skipped, failed = 0)
        }

        return ForegroundOperationRegistry.withOperation(activity, OPERATION_OWNER) {
            val stagingDir = File(activity.cacheDir, STAGING_DIR_NAME).apply { mkdirs() }
            var succeeded = 0
            var failed = 0
            val updatedPaths = ArrayList<String>()

            for ((index, source) in eligible.withIndex()) {
                if (ForegroundOperationRegistry.isCancelled) {
                    failed += eligible.size - index
                    break
                }
                ForegroundOperationRegistry.touchHeartbeat()
                val ok = sanitizeSingleFile(activity, source, scope, stagingDir)
                if (ok) {
                    succeeded++
                    updatedPaths.add(source.absolutePath)
                } else {
                    failed++
                }
                onProgress(index + 1, eligible.size)
            }

            if (updatedPaths.isNotEmpty()) {
                runCatching { activity.rescanPaths(updatedPaths) }
            }
            if (stagingDir.listFiles().isNullOrEmpty()) {
                runCatching { stagingDir.delete() }
            }
            BatchSanitizeResult(succeeded = succeeded, skipped = skipped, failed = failed)
        } ?: BatchSanitizeResult(succeeded = 0, skipped = skipped, failed = eligible.size)
    }

    private fun sanitizeSingleFile(
        activity: BaseSimpleActivity,
        source: File,
        scope: MetadataRemovalScope,
        stagingDir: File
    ): Boolean {
        val originalLastModified = source.lastModified()
        val extension = mediaExtensionOf(source.name)
        val stagedFile = File(stagingDir, "${UUID.randomUUID()}.$extension")
        return try {
            MediaMetadataSanitizer.sanitizeToFile(source, stagedFile, scope)
            replaceOriginal(activity, source, stagedFile, stagingDir)
            restoreTimestampAndInvalidate(activity, source, originalLastModified, scope)
            true
        } catch (_: Throwable) {
            false
        } finally {
            if (stagedFile.exists()) {
                CryptoManager.secureWipeFileInternal(stagedFile)
            }
            runCatching { stagedFile.delete() }
        }
    }

    private fun replaceOriginal(
        activity: BaseSimpleActivity,
        source: File,
        stagedFile: File,
        stagingDir: File
    ) {
        val path = source.absolutePath
        val canUseDirectFs = source.canWrite() &&
            !activity.isRestrictedSAFOnlyRoot(path) &&
            !activity.isPathOnOTG(path) &&
            !activity.isAccessibleWithSAFSdk30(path)

        if (canUseDirectFs && replaceDirectFilesystem(source, stagedFile, stagingDir)) {
            return
        }
        writeViaScopedOutputStream(activity, source, stagedFile)
    }

    internal fun replaceDirectFilesystem(
        source: File,
        stagedFile: File,
        stagingDir: File,
        allowAtomicRename: Boolean = true,
        overwriteAction: (src: File, dst: File) -> Unit = ::copyFileBytesVerified
    ): Boolean {
        if (allowAtomicRename && tryAtomicSiblingReplace(source, stagedFile)) {
            return true
        }
        return overwriteWithBackup(source, stagedFile, stagingDir, overwriteAction)
    }

    private fun tryAtomicSiblingReplace(source: File, stagedFile: File): Boolean {
        val parent = source.parentFile ?: return false
        if (!parent.canWrite()) return false
        val siblingTemp = File(parent, ".calypso_meta_tmp_${UUID.randomUUID()}")
        return try {
            copyFileBytesVerified(stagedFile, siblingTemp)
            if (siblingTemp.length() <= 0L) return false
            try {
                Files.move(
                    siblingTemp.toPath(),
                    source.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(siblingTemp.toPath(), source.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            CryptoManager.syncDir(parent)
            true
        } catch (_: Throwable) {
            false
        } finally {
            if (siblingTemp.exists()) {
                runCatching { siblingTemp.delete() }
            }
        }
    }

    private fun overwriteWithBackup(
        source: File,
        stagedFile: File,
        stagingDir: File,
        overwriteAction: (src: File, dst: File) -> Unit
    ): Boolean {
        stagingDir.mkdirs()
        val id = UUID.randomUUID().toString()
        val backupFile = File(stagingDir, "$BACKUP_PREFIX$id")
        val sidecarFile = File(stagingDir, "$BACKUP_PREFIX$id$TARGET_SIDECAR_EXT")
        return try {
            copyFileBytesVerified(source, backupFile)
            val expectedOutLen = stagedFile.length()
            writeTargetSidecar(sidecarFile, source.absolutePath, expectedOutLen)
            try {
                overwriteAction(stagedFile, source)
                true
            } catch (_: Throwable) {
                runCatching { copyFileBytesVerified(backupFile, source) }
                false
            }
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { sidecarFile.delete() }
            runCatching { backupFile.delete() }
        }
    }

    private fun writeViaScopedOutputStream(
        activity: BaseSimpleActivity,
        source: File,
        stagedFile: File
    ) {
        val expectedLength = stagedFile.length()
        val mimeType = source.absolutePath.getMimeType()
        val output = activity.getFileOutputStreamSync(source.absolutePath, mimeType)
            ?: throw IOException("Unable to open output stream for ${source.name}")
        val bytesCopied = output.use { out ->
            stagedFile.inputStream().use { input ->
                input.copyTo(out, STREAM_BUFFER_SIZE)
            }.also {
                out.flush()
                (out as? FileOutputStream)?.let { runCatching { it.fd.sync() } }
            }
        }
        if (bytesCopied != expectedLength) {
            throw IOException(
                "Incomplete scoped write for ${source.name}: copied=$bytesCopied expected=$expectedLength"
            )
        }
    }

    private fun restoreTimestampAndInvalidate(
        activity: BaseSimpleActivity,
        source: File,
        originalLastModified: Long,
        scope: MetadataRemovalScope
    ) {
        if (originalLastModified > 0L) {
            runCatching { source.setLastModified(originalLastModified) }
            runCatching { activity.updateLastModified(source.absolutePath, originalLastModified) }
        }
        IsolatedMetadataCache.invalidate(source, isVault = false)
        if (scope == MetadataRemovalScope.ALL_METADATA) {
            runCatching { activity.dateTakensDB.deleteDateTaken(source.absolutePath) }
        }
    }
}

internal fun recoverInterruptedBackups(stagingDir: File) {
    val sidecars = stagingDir.listFiles { f ->
        f.isFile && f.name.startsWith(BACKUP_PREFIX) && f.name.endsWith(TARGET_SIDECAR_EXT)
    } ?: return
    for (sidecar in sidecars) {
        runCatching {
            val lines = sidecar.readLines(Charsets.UTF_8)
            val targetPath = lines.getOrNull(0)?.trim().orEmpty()
            val expectedSanitizedLen = lines.getOrNull(1)?.trim()?.toLongOrNull() ?: -1L
            val backupName = sidecar.name.removeSuffix(TARGET_SIDECAR_EXT)
            val backupFile = File(stagingDir, backupName)
            if (targetPath.isNotEmpty() && backupFile.isFile && backupFile.length() > 0L) {
                val target = File(targetPath)
                val targetLooksIntact = target.isFile &&
                    (target.length() == expectedSanitizedLen || target.length() == backupFile.length())
                if (!targetLooksIntact) {
                    copyFileBytesVerified(backupFile, target)
                }
            }
            sidecar.delete()
        }
    }
}

private fun writeTargetSidecar(sidecarFile: File, targetPath: String, expectedLen: Long) {
    FileOutputStream(sidecarFile, false).use { fos ->
        fos.write("$targetPath\n$expectedLen\n".toByteArray(Charsets.UTF_8))
        fos.flush()
        fos.fd.sync()
    }
}

private fun copyFileBytesVerified(src: File, dst: File) {
    val expectedLength = src.length()
    val bytesCopied = FileOutputStream(dst, false).use { out ->
        src.inputStream().use { input ->
            input.copyTo(out, STREAM_BUFFER_SIZE)
        }.also {
            out.fd.sync()
        }
    }
    if (bytesCopied != expectedLength || dst.length() != expectedLength) {
        throw IOException(
            "Incomplete copy to ${dst.name}: copied=$bytesCopied expected=$expectedLength"
        )
    }
}
