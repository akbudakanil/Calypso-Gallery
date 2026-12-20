package org.fossify.gallery.helpers

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.util.concurrent.CancellationException

/**
 * Publishes losslessly remuxed video share copies to `Movies/Calypso/Shared` via MediaStore
 * (API 29+ pending entry or legacy direct write). Never modifies the original source file.
 */
internal object ShareVideoPublisher {

    private const val TAG = "CalypsoShareSanitize"

    internal fun publish(
        context: Context,
        source: File,
        extension: String,
        displayName: String,
        relativePath: String,
        isCancelled: () -> Boolean,
        onProgress: ((Int) -> Unit)?
    ): Pair<String, Uri>? {
        val videoDir = ShareMetadataSanitizer.getPublicVideoShareDirectory()
        ShareMetadataSanitizer.ensureNoMediaMarker(context, videoDir, relativePath)
        val mimeType = if (extension == "mov") "video/quicktime" else "video/mp4"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishModern(context, source, videoDir, displayName, mimeType, relativePath, isCancelled, onProgress)
        } else {
            publishLegacy(context, source, videoDir, displayName, mimeType, isCancelled, onProgress)
        }
    }

    @Suppress("TooGenericExceptionCaught", "LongParameterList")
    private fun publishModern(
        context: Context,
        source: File,
        videoDir: File,
        displayName: String,
        mimeType: String,
        relativePath: String,
        isCancelled: () -> Boolean,
        onProgress: ((Int) -> Unit)?
    ): Pair<String, Uri>? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, mimeType)
            put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return try {
            resolver.openFileDescriptor(uri, "rw")?.use { pfd ->
                VideoMetadataSanitizer.remuxWithoutMetadata(
                    openSource = { ShareMetadataSanitizer.shareSourcePfd(context, source) },
                    destinationPfd = pfd,
                    isCancelled = isCancelled,
                    onProgress = onProgress
                )
            } ?: error("MediaStore returned no file descriptor")
            if (!File(videoDir, ".nomedia").exists()) {
                ShareMetadataSanitizer.ensureNoMediaMarker(context, videoDir, relativePath)
            }
            @Suppress("DEPRECATION")
            val publicPath = File(
                Environment.getExternalStorageDirectory(),
                "$relativePath/$displayName"
            ).absolutePath
            publicPath to uri
        } catch (e: CancellationException) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to publish sanitized video copy (.${mediaExtensionOf(source.name)})", e)
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    @Suppress("DEPRECATION", "LongParameterList")
    private fun publishLegacy(
        context: Context,
        source: File,
        videoDir: File,
        displayName: String,
        mimeType: String,
        isCancelled: () -> Boolean,
        onProgress: ((Int) -> Unit)?
    ): Pair<String, Uri>? {
        if ((!videoDir.exists() && !videoDir.mkdirs()) || !videoDir.canWrite()) return null
        val publicFile = File(videoDir, displayName)
        val remuxResult = runCatching {
            ParcelFileDescriptor.open(
                publicFile,
                ParcelFileDescriptor.MODE_CREATE or
                    ParcelFileDescriptor.MODE_TRUNCATE or
                    ParcelFileDescriptor.MODE_READ_WRITE
            ).use { pfd ->
                VideoMetadataSanitizer.remuxWithoutMetadata(
                    openSource = { ShareMetadataSanitizer.shareSourcePfd(context, source) },
                    destinationPfd = pfd,
                    isCancelled = isCancelled,
                    onProgress = onProgress
                )
            }
        }
        val failure = remuxResult.exceptionOrNull()
        if (failure != null) {
            publicFile.delete()
            if (failure is CancellationException) throw failure
            Log.e(TAG, "Failed to publish sanitized video copy (.${mediaExtensionOf(source.name)})", failure)
            return null
        }

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DATA, publicFile.absolutePath)
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, mimeType)
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            publicFile.delete()
            return null
        }
        return publicFile.absolutePath to uri
    }
}
