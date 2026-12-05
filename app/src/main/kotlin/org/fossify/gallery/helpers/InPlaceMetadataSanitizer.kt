package org.fossify.gallery.helpers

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

/**
 * Orchestrates safe, fail-closed in-place metadata sanitization for plaintext media files from
 * Properties. Never anonymizes filenames, stages sanitized output in an app-private temp folder
 * before touching the original, preserves filesystem `lastModified` in both scopes, and refreshes
 * MediaStore, `dateTakensDB`, and [IsolatedMetadataCache].
 */
object InPlaceMetadataSanitizer {

    private const val STAGING_DIR_NAME = "metadata_sanitize_tmp"
    private const val STREAM_BUFFER_SIZE = 8192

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
            replaceOriginal(activity, source, stagedFile)
            restoreTimestampAndInvalidate(activity, source, originalLastModified, scope)
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { stagedFile.delete() }
        }
    }

    private fun replaceOriginal(
        activity: BaseSimpleActivity,
        source: File,
        stagedFile: File
    ) {
        val path = source.absolutePath
        val canUseDirectFs = source.canWrite() &&
            !activity.isRestrictedSAFOnlyRoot(path) &&
            !activity.isPathOnOTG(path) &&
            !activity.isAccessibleWithSAFSdk30(path)

        if (canUseDirectFs && replaceDirectFilesystem(source, stagedFile)) {
            return
        }
        writeViaScopedOutputStream(activity, source, stagedFile)
    }

    private fun replaceDirectFilesystem(source: File, stagedFile: File): Boolean {
        val parent = source.parentFile
        if (parent != null && parent.canWrite()) {
            val siblingTemp = File(parent, ".calypso_meta_tmp_${UUID.randomUUID()}")
            try {
                copyFileBytes(stagedFile, siblingTemp)
                if (siblingTemp.length() > 0L && siblingTemp.renameTo(source)) {
                    return true
                }
            } catch (_: Throwable) {
                // Fall through to stream overwrite below.
            } finally {
                if (siblingTemp.exists()) {
                    runCatching { siblingTemp.delete() }
                }
            }
        }
        return runCatching {
            FileOutputStream(source, false).use { out ->
                stagedFile.inputStream().use { input ->
                    input.copyTo(out, STREAM_BUFFER_SIZE)
                }
                out.fd.sync()
            }
            true
        }.getOrDefault(false)
    }

    private fun writeViaScopedOutputStream(
        activity: BaseSimpleActivity,
        source: File,
        stagedFile: File
    ) {
        val mimeType = source.absolutePath.getMimeType()
        val output = activity.getFileOutputStreamSync(source.absolutePath, mimeType)
            ?: throw IOException("Unable to open output stream for ${source.name}")
        output.use { out ->
            stagedFile.inputStream().use { input ->
                input.copyTo(out, STREAM_BUFFER_SIZE)
            }
        }
    }

    private fun copyFileBytes(src: File, dst: File) {
        FileOutputStream(dst, false).use { out ->
            src.inputStream().use { input ->
                input.copyTo(out, STREAM_BUFFER_SIZE)
            }
            out.fd.sync()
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
