package org.fossify.gallery.helpers

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Point
import android.net.Uri
import androidx.core.graphics.scale
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getCompressionFormat
import org.fossify.commons.extensions.getFileOutputStreamSync
import org.fossify.commons.extensions.getMimeType
import org.fossify.commons.extensions.isAccessibleWithSAFSdk30
import org.fossify.commons.extensions.isJpg
import org.fossify.commons.extensions.isPathOnOTG
import org.fossify.commons.extensions.isRestrictedSAFOnlyRoot
import org.fossify.commons.extensions.saveExifRotation
import org.fossify.gallery.extensions.copyNonDimensionAttributesTo
import org.fossify.gallery.helpers.media.IsolatedDecodeRequest
import org.fossify.gallery.helpers.media.IsolatedDecoderClient
import org.fossify.gallery.helpers.media.IsolatedFormatSniffer
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * Fail-closed atomic image write helpers for in-place photo edits, resize, and rotation.
 *
 * Encodes and applies EXIF metadata to a staging file (`fd.sync()`) before replacing the target
 * via [Files.move], so an `OutOfMemoryError`, crash, disk-full condition, or SD-card disconnect
 * never truncates or corrupts an existing user image in place.
 */
internal object SafeImageWriteHelper {

    private const val DEFAULT_JPEG_QUALITY = 90
    private const val STREAM_COPY_BUFFER_BYTES = 64 * 1024
    private const val FULL_ROTATION_DEGREES = 360
    private const val TEMP_DIR_NAME = "safe_image_write_tmp"

    fun saveEditedBitmapAtomically(
        activity: BaseSimpleActivity,
        bitmap: Bitmap,
        path: String,
        resizeWidth: Int = 0,
        resizeHeight: Int = 0,
        oldExif: ExifInterface? = null,
        quality: Int = DEFAULT_JPEG_QUALITY
    ): Boolean {
        val bitmapToWrite = if (resizeWidth > 0 && resizeHeight > 0) {
            bitmap.scale(resizeWidth, resizeHeight, false)
        } else {
            bitmap
        }
        val targetFile = File(path)
        return writeStagedAndCommit(activity, targetFile) { stagingFile ->
            FileOutputStream(stagingFile).use { fos ->
                val ok = bitmapToWrite.compress(path.getCompressionFormat(), quality, fos)
                if (!ok) {
                    throw IOException("Bitmap compression returned false for ${targetFile.name}")
                }
                fos.flush()
                fos.fd.sync()
            }
            if (oldExif != null) {
                applyExifAndSync(stagingFile, oldExif)
            }
        }
    }

    fun resizeImageAtomically(
        activity: BaseSimpleActivity,
        oldPath: String,
        newPath: String,
        size: Point
    ): Boolean {
        val oldExif = readExifClosingStream(activity, oldPath)
        val sensitive = CryptoManager.isEncryptedFile(oldPath) || CryptoManager.isVaultUnlocked
        val resizedBitmap = Glide.with(activity.applicationContext)
            .asBitmap()
            .load(oldPath)
            .apply(RequestOptions().applyEncryptedCachePolicy(sensitive))
            .submit(size.x, size.y)
            .get()
        return saveEditedBitmapAtomically(
            activity = activity,
            bitmap = resizedBitmap,
            path = newPath,
            oldExif = oldExif,
            quality = DEFAULT_JPEG_QUALITY
        )
    }

    fun rotateImageAtomically(
        activity: BaseSimpleActivity,
        oldPath: String,
        newPath: String,
        degrees: Int
    ): Boolean {
        val normalizedDegrees = ((degrees % FULL_ROTATION_DEGREES) + FULL_ROTATION_DEGREES) % FULL_ROTATION_DEGREES
        val targetFile = File(newPath)
        val isSensitive = CryptoManager.isVaultUnlocked || CryptoManager.isEncryptedFile(oldPath)
        return writeStagedAndCommit(activity, targetFile, wipeStagingOnCleanup = isSensitive) { stagingFile ->
            if (oldPath.isJpg()) {
                copySourceToStagingAndSync(activity, oldPath, stagingFile)
                activity.saveExifRotation(ExifInterface(stagingFile.absolutePath), normalizedDegrees)
                syncFileDescriptor(stagingFile)
            } else {
                val decoded = decodeForRotation(activity, oldPath)
                    ?: throw IOException("Failed to decode image for rotation: $oldPath")
                val matrix = Matrix().apply { postRotate(normalizedDegrees.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    matrix,
                    true
                )
                FileOutputStream(stagingFile).use { fos ->
                    if (!rotated.compress(newPath.getCompressionFormat(), DEFAULT_JPEG_QUALITY, fos)) {
                        throw IOException("Bitmap compression failed during rotation")
                    }
                    fos.flush()
                    fos.fd.sync()
                }
            }
        }
    }

    internal fun replaceTargetAtomically(staging: File, target: File) {
        try {
            Files.move(
                staging.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(
                staging.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
        CryptoManager.syncDir(target.parentFile)
    }

    private fun writeStagedAndCommit(
        activity: BaseSimpleActivity,
        targetFile: File,
        wipeStagingOnCleanup: Boolean = CryptoManager.isVaultUnlocked,
        writer: (stagingFile: File) -> Unit
    ): Boolean {
        val path = targetFile.absolutePath
        val parent = targetFile.parentFile
        val useDirectSibling = parent != null &&
            (parent.exists() || parent.mkdirs()) &&
            parent.canWrite() &&
            !activity.isRestrictedSAFOnlyRoot(path) &&
            !activity.isPathOnOTG(path) &&
            !activity.isAccessibleWithSAFSdk30(path)

        val tempDir = if (useDirectSibling) {
            parent
        } else {
            File(activity.cacheDir, TEMP_DIR_NAME).apply { mkdirs() }
        }
        val ext = targetFile.extension.takeIf { it.isNotEmpty() }?.let { ".$it" }.orEmpty()
        val staging = File(tempDir, ".stage_img_${UUID.randomUUID()}$ext.tmp")
        return try {
            writer(staging)
            val stagedLen = staging.length()
            if (!staging.isFile || stagedLen <= 0L) {
                throw IOException("Staged image output is empty")
            }
            if (useDirectSibling) {
                replaceTargetAtomically(staging, targetFile)
                targetFile.isFile && targetFile.length() == stagedLen
            } else {
                commitStagedViaScopedStream(activity, staging, path, stagedLen)
            }
        } finally {
            cleanupTempFile(activity, staging, wipeStagingOnCleanup)
        }
    }

    private fun commitStagedViaScopedStream(
        activity: BaseSimpleActivity,
        staging: File,
        targetPath: String,
        expectedLength: Long
    ): Boolean {
        val out = activity.getFileOutputStreamSync(targetPath, targetPath.getMimeType())
            ?: return false
        val copied = out.use { output ->
            FileInputStream(staging).use { input ->
                val bytes = input.copyTo(output, STREAM_COPY_BUFFER_BYTES)
                output.flush()
                (output as? FileOutputStream)?.let { runCatching { it.fd.sync() } }
                bytes
            }
        }
        return copied == expectedLength
    }

    private fun copySourceToStagingAndSync(
        activity: BaseSimpleActivity,
        sourcePath: String,
        stagingFile: File
    ) {
        val input = if (sourcePath.startsWith("content://")) {
            activity.contentResolver.openInputStream(sourcePath.toUri())
        } else {
            File(sourcePath).takeIf { it.isFile }?.let { FileInputStream(it) }
                ?: activity.contentResolver.openInputStream(Uri.fromFile(File(sourcePath)))
        } ?: throw IOException("Unable to open source image: $sourcePath")

        input.use { src ->
            FileOutputStream(stagingFile).use { dst ->
                src.copyTo(dst, STREAM_COPY_BUFFER_BYTES)
                dst.flush()
                dst.fd.sync()
            }
        }
    }

    private fun decodeForRotation(activity: BaseSimpleActivity, oldPath: String): Bitmap? {
        return if (oldPath.startsWith("content://") || activity.isPathOnOTG(oldPath)) {
            IsolatedDecoderClient.decodeUri(
                context = activity,
                uri = oldPath.toUri(),
                maxWidth = IsolatedFormatSniffer.MAX_OUTPUT_DIMENSION,
                maxHeight = IsolatedFormatSniffer.MAX_OUTPUT_DIMENSION,
                flags = IsolatedDecodeRequest.FLAG_NONE,
            )
        } else {
            IsolatedDecoderClient.decodeFile(
                context = activity,
                file = File(oldPath),
                maxWidth = IsolatedFormatSniffer.MAX_OUTPUT_DIMENSION,
                maxHeight = IsolatedFormatSniffer.MAX_OUTPUT_DIMENSION,
                flags = IsolatedDecodeRequest.FLAG_NONE,
            )
        }
    }

    private fun readExifClosingStream(activity: BaseSimpleActivity, path: String): ExifInterface? {
        return runCatching {
            val file = File(path)
            if (file.isFile && file.canRead()) {
                FileInputStream(file).use { ExifInterface(it) }
            } else {
                activity.contentResolver.openInputStream(Uri.fromFile(file))?.use { ExifInterface(it) }
            }
        }.getOrNull()
    }
}

private fun applyExifAndSync(stagingFile: File, oldExif: ExifInterface) {
    runCatching {
        val destExif = ExifInterface(stagingFile.absolutePath)
        oldExif.copyNonDimensionAttributesTo(destExif)
    }
    syncFileDescriptor(stagingFile)
}

private fun syncFileDescriptor(file: File) {
    runCatching {
        java.io.RandomAccessFile(file, "rw").use { it.fd.sync() }
    }
}

private fun cleanupTempFile(
    activity: BaseSimpleActivity,
    staging: File,
    secureWipe: Boolean
) {
    if (!staging.exists()) return
    if (secureWipe) {
        CryptoManager.secureWipeAndDeleteFile(
            file = staging,
            context = activity.applicationContext,
            syncParentDir = false,
            purgeTraces = false
        )
    } else {
        runCatching { staging.delete() }
    }
}
