package org.fossify.gallery.helpers

import android.os.ParcelFileDescriptor
import androidx.exifinterface.media.ExifInterface
import org.fossify.gallery.extensions.AllNonDimensionExifAttributes
import java.io.File
import java.io.IOException
import java.io.InputStream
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

    /**
     * Copies the source through the container stripper. The input provider lets callers read
     * sources that cannot be opened through a direct filesystem path (see
     * `ImageContainerMetadataStripper.copyStrippedFile`), and may be invoked more than once.
     */
    fun copyImageContainer(
        openInput: () -> InputStream,
        output: OutputStream,
        extension: String,
        scope: MetadataRemovalScope
    ) {
        ImageContainerMetadataStripper.copyStrippedFile(
            openInput = openInput,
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
                // Trust the container bytes over a possibly mislabeled filename extension.
                val effectiveExtension = sniffImageExtensionOf { source.inputStream() } ?: extension
                destination.outputStream().use { output ->
                    copyImageContainer({ source.inputStream() }, output, effectiveExtension, scope)
                }
                if (needsExifPass(effectiveExtension, scope)) {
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

private const val IMAGE_SNIFF_HEADER_BYTES = 12
private const val RIFF_TAG_SIZE = 4
private const val WEBP_TAG_OFFSET = 8

private const val PNG_SIG_1 = 0x50.toByte()
private const val PNG_SIG_2 = 0x4E.toByte()
private const val PNG_SIG_3 = 0x47.toByte()
private const val PNG_SIG_4 = 0x0D.toByte()
private const val PNG_SIG_5 = 0x0A.toByte()
private const val PNG_SIG_6 = 0x1A.toByte()
private const val PNG_SIG_7 = 0x0A.toByte()

private val JPEG_MAGIC = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
private val PNG_MAGIC = byteArrayOf(
    0x89.toByte(),
    PNG_SIG_1,
    PNG_SIG_2,
    PNG_SIG_3,
    PNG_SIG_4,
    PNG_SIG_5,
    PNG_SIG_6,
    PNG_SIG_7
)

/**
 * Detects the actual image format from the leading magic bytes of [openInput], independent of
 * the filename extension. Some senders (notably WhatsApp) store JPEG/PNG photos with a `.webp`
 * filename (or the reverse); trusting the extension then makes the container stripper reject a
 * perfectly valid image as an "Invalid WebP header". Returns null for unreadable, truncated, or
 * unrecognized input - callers keep their extension-based (fail-closed) behavior in that case.
 */
internal fun sniffImageExtensionOf(openInput: () -> InputStream): String? {
    val header = ByteArray(IMAGE_SNIFF_HEADER_BYTES)
    val readCount = runCatching {
        openInput().use { input ->
            var total = 0
            while (total < header.size) {
                val read = input.read(header, total, header.size - total)
                if (read == -1) break
                total += read
            }
            total
        }
    }.getOrNull() ?: return null
    return imageExtensionForHeader(header, readCount)
}

private fun imageExtensionForHeader(header: ByteArray, count: Int): String? = when {
    count >= JPEG_MAGIC.size && header.copyOfRange(0, JPEG_MAGIC.size).contentEquals(JPEG_MAGIC) -> "jpg"
    count >= PNG_MAGIC.size && header.copyOfRange(0, PNG_MAGIC.size).contentEquals(PNG_MAGIC) -> "png"
    count >= IMAGE_SNIFF_HEADER_BYTES &&
        String(header, 0, RIFF_TAG_SIZE, Charsets.US_ASCII) == "RIFF" &&
        String(header, WEBP_TAG_OFFSET, RIFF_TAG_SIZE, Charsets.US_ASCII) == "WEBP" -> "webp"
    else -> null
}

private fun applyExifStrip(exif: ExifInterface, attributes: List<String>) {
    attributes.forEach { tag -> runCatching { exif.setAttribute(tag, null) } }
    exif.saveAttributes()
}
