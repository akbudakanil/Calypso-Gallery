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
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/** Outcome summary for an in-place Properties metadata sanitization batch. */
data class BatchSanitizeResult(
    val succeeded: Int,
    val skipped: Int,
    val failed: Int
)

private const val STREAM_BUFFER_SIZE = 8192

/**
 * Orchestrates safe, fail-closed in-place metadata sanitization for plaintext media files from
 * Properties. Never anonymizes filenames, stages sanitized output in an app-private temp folder
 * before touching the original, preserves filesystem `lastModified` in both scopes, and refreshes
 * MediaStore, `dateTakensDB`, and [IsolatedMetadataCache].
 */
object InPlaceMetadataSanitizer {

    internal const val STAGING_DIR_NAME = "metadata_sanitize_tmp"

    fun clearTemp(context: Context) {
        val cacheRoot = runCatching { context.cacheDir }.getOrNull() ?: return
        val stagingDir = File(cacheRoot, STAGING_DIR_NAME)
        if (stagingDir.exists()) {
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

        val stagingDir = File(activity.cacheDir, STAGING_DIR_NAME).apply { mkdirs() }
        var succeeded = 0
        var failed = 0
        val updatedPaths = ArrayList<String>()

        eligible.forEachIndexed { index, source ->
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
        return BatchSanitizeResult(succeeded = succeeded, skipped = skipped, failed = failed)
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
            siblingTemp.length() > 0L && siblingTemp.renameTo(source)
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
        val backupFile = File(stagingDir, ".calypso_meta_bak_${UUID.randomUUID()}")
        return try {
            copyFileBytesVerified(source, backupFile)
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
