package org.fossify.gallery.helpers

import android.os.ParcelFileDescriptor
import androidx.exifinterface.media.ExifInterface
import org.fossify.gallery.extensions.AllNonDimensionExifAttributes
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Canonical metadata removal scope shared by outgoing sharing and in-place Properties sanitization. */
enum class MetadataRemovalScope {
    /** Removes GPS location tags (EXIF GPS + XMP blocks containing GPS markers). */
    LOCATION_ONLY,

    /** Removes all non-dimension EXIF, container metadata segments/chunks, and video container metadata. */
    ALL_METADATA
}

/**
 * Storage-agnostic metadata sanitization engine shared by [ShareMetadataSanitizer] and
 * [InPlaceMetadataSanitizer]. Preserves pixel data, color profiles, and display orientation.
 */
object MediaMetadataSanitizer {

    val SUPPORTED_IMAGE_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp")
    val SUPPORTED_VIDEO_EXTENSIONS: Set<String> = setOf("mp4", "mov")
    private val ALL_METADATA_SINGLE_PASS_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "webp")

    fun isSupportedImage(path: String): Boolean {
        if (path.startsWith("content://") || path.startsWith("file://")) return false
        return mediaExtensionOf(path) in SUPPORTED_IMAGE_EXTENSIONS
    }

    fun isSupportedVideo(path: String): Boolean {
        if (path.startsWith("content://") || path.startsWith("file://")) return false
        return mediaExtensionOf(path) in SUPPORTED_VIDEO_EXTENSIONS
    }

    fun isSupportedMedia(path: String): Boolean = isSupportedImage(path) || isSupportedVideo(path)

    fun exifAttributesFor(scope: MetadataRemovalScope): List<String> = when (scope) {
        MetadataRemovalScope.LOCATION_ONLY -> AllNonDimensionExifAttributes.filter { it.startsWith("GPS") }
        MetadataRemovalScope.ALL_METADATA -> AllNonDimensionExifAttributes
    }

    fun containerStripModeFor(scope: MetadataRemovalScope): ContainerStripMode = when (scope) {
        MetadataRemovalScope.LOCATION_ONLY -> ContainerStripMode.LOCATION_ONLY_XMP
        MetadataRemovalScope.ALL_METADATA -> ContainerStripMode.ALL_METADATA
    }

    /**
     * WebP and JPEG in [MetadataRemovalScope.ALL_METADATA] already strip EXIF in Pass 1 (dropping
     * WebP `EXIF` chunks and replacing JPEG `APP1` EXIF with a minimal orientation-only segment),
     * making a second `ExifInterface` pass redundant.
     */
    fun needsExifPass(extension: String, scope: MetadataRemovalScope): Boolean {
        val ext = extension.lowercase()
        if (ext !in SUPPORTED_IMAGE_EXTENSIONS) return false
        if (scope == MetadataRemovalScope.ALL_METADATA && ext in ALL_METADATA_SINGLE_PASS_EXTENSIONS) {
            return false
        }
        return true
    }

    fun copyImageContainer(
        source: File,
        output: OutputStream,
        extension: String,
        scope: MetadataRemovalScope
    ) {
        ImageContainerMetadataStripper.copyStrippedFile(
            source = source,
            output = output,
            extension = extension,
            mode = containerStripModeFor(scope)
        )
    }

    fun stripExif(file: File, scope: MetadataRemovalScope) {
        applyExifStrip(ExifInterface(file.absolutePath), exifAttributesFor(scope))
    }

    fun stripExif(pfd: ParcelFileDescriptor, scope: MetadataRemovalScope) {
        applyExifStrip(ExifInterface(pfd.fileDescriptor), exifAttributesFor(scope))
    }

    /**
     * Runs the complete image or video sanitization pipeline into [destination] and verifies
     * that a non-empty output file was produced. Never modifies [source].
     */
    fun sanitizeToFile(source: File, destination: File, scope: MetadataRemovalScope) {
        val extension = mediaExtensionOf(source.name)
        when {
            extension in SUPPORTED_IMAGE_EXTENSIONS -> {
                destination.outputStream().use { output ->
                    copyImageContainer(source, output, extension, scope)
                }
                if (needsExifPass(extension, scope)) {
                    stripExif(destination, scope)
                }
            }
            extension in SUPPORTED_VIDEO_EXTENSIONS -> {
                ParcelFileDescriptor.open(
                    destination,
                    ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_TRUNCATE or
                        ParcelFileDescriptor.MODE_READ_WRITE
                ).use { pfd ->
                    VideoMetadataSanitizer.remuxWithoutMetadata(source, pfd)
                }
            }
            else -> throw IOException("Unsupported media extension: $extension")
        }
        if (!destination.isFile || destination.length() <= 0L) {
            throw IOException("Sanitized output file is missing or empty")
        }
    }
}

internal fun mediaExtensionOf(path: String): String {
    val clean = path.substringAfterLast('/').substringAfterLast('\\')
    return if (clean.contains('.')) clean.substringAfterLast('.').lowercase() else ""
}

private fun applyExifStrip(exif: ExifInterface, attributes: List<String>) {
    attributes.forEach { tag -> runCatching { exif.setAttribute(tag, null) } }
    exif.saveAttributes()
}
