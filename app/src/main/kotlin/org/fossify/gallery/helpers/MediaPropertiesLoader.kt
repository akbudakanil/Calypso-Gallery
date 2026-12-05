package org.fossify.gallery.helpers

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.annotation.StringRes
import androidx.exifinterface.media.ExifInterface
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.formatSize
import org.fossify.commons.extensions.getDuration
import org.fossify.commons.extensions.getExifCameraModel
import org.fossify.commons.extensions.getExifDateTaken
import org.fossify.commons.extensions.getExifProperties
import org.fossify.commons.extensions.getFormattedDuration
import org.fossify.commons.extensions.getVideoResolution
import org.fossify.commons.extensions.isVideoFast
import org.fossify.gallery.helpers.media.probeIsolatedImageResolution
import java.io.File
import java.util.Locale

internal data class MediaPropertyRow(
    @StringRes val labelRes: Int,
    val value: String,
    val gpsCoordinates: String? = null
)

internal data class MediaPropertiesSnapshot(
    val rows: List<MediaPropertyRow>,
    val supportedImageCount: Int,
    val supportedVideoCount: Int,
    val unsupportedCount: Int
) {
    val hasSupportedMedia: Boolean
        get() = supportedImageCount > 0 || supportedVideoCount > 0

    val isVideoOnly: Boolean
        get() = supportedImageCount == 0 && supportedVideoCount > 0

    val isMixedWithSkippedForGps: Boolean
        get() = supportedImageCount > 0 && (supportedVideoCount > 0 || unsupportedCount > 0)
}

/**
 * Loads structured Properties rows and format-classification counts for plaintext media files
 * on a background thread, keeping [org.fossify.gallery.dialogs.MediaPropertiesDialog] focused
 * on dialog orchestration.
 */
internal object MediaPropertiesLoader {

    private const val ISO6709_GROUPS = 2
    private val ISO6709_REGEX = Regex("([+-]\\d+(?:\\.\\d+)?)([+-]\\d+(?:\\.\\d+)?)")

    fun load(context: Context, paths: List<String>): MediaPropertiesSnapshot {
        var imageCount = 0
        var videoCount = 0
        var unsupportedCount = 0

        paths.forEach { path ->
            when {
                MediaMetadataSanitizer.isSupportedImage(path) -> imageCount++
                MediaMetadataSanitizer.isSupportedVideo(path) -> videoCount++
                else -> unsupportedCount++
            }
        }

        val rows = if (paths.size == 1) {
            loadSingleFileRows(context, paths.first())
        } else {
            loadMultiFileRows(paths)
        }

        return MediaPropertiesSnapshot(
            rows = rows,
            supportedImageCount = imageCount,
            supportedVideoCount = videoCount,
            unsupportedCount = unsupportedCount
        )
    }

    private fun loadSingleFileRows(context: Context, path: String): List<MediaPropertyRow> {
        val file = File(path)
        val rows = ArrayList<MediaPropertyRow>()
        rows.add(MediaPropertyRow(org.fossify.commons.R.string.filename, file.name))
        file.parent?.let { parent ->
            rows.add(MediaPropertyRow(org.fossify.commons.R.string.path, parent))
        }
        if (file.isFile) {
            rows.add(MediaPropertyRow(org.fossify.commons.R.string.size, file.length().formatSize()))
            val lastModified = file.lastModified()
            if (lastModified > 0L) {
                rows.add(
                    MediaPropertyRow(
                        org.fossify.commons.R.string.last_modified,
                        lastModified.formatDate(context)
                    )
                )
            }
        }

        val isVideo = path.isVideoFast() || MediaMetadataSanitizer.isSupportedVideo(path)
        if (isVideo) {
            appendVideoRows(context, path, rows)
        } else {
            appendImageRows(context, path, rows)
        }
        return rows
    }

    private fun appendImageRows(context: Context, path: String, rows: MutableList<MediaPropertyRow>) {
        runCatching { context.probeIsolatedImageResolution(path) }.getOrNull()?.let { pt ->
            if (pt.x > 0 && pt.y > 0) {
                rows.add(MediaPropertyRow(org.fossify.commons.R.string.resolution, "${pt.x} x ${pt.y}"))
            }
        }

        val exif = runCatching { ExifInterface(path) }.getOrNull() ?: return
        val dateTaken = runCatching { exif.getExifDateTaken(context) }.getOrNull().orEmpty().trim()
        if (dateTaken.isNotEmpty()) {
            rows.add(MediaPropertyRow(org.fossify.commons.R.string.date_taken, dateTaken))
        }

        val exifParts = listOf(
            runCatching { exif.getExifCameraModel() }.getOrNull().orEmpty().trim(),
            runCatching { exif.getExifProperties() }.getOrNull().orEmpty().trim()
        ).filter { it.isNotEmpty() }
        if (exifParts.isNotEmpty()) {
            rows.add(MediaPropertyRow(org.fossify.commons.R.string.exif, exifParts.joinToString("\n")))
        }

        val latLong = runCatching { exif.latLong }.getOrNull()
        if (latLong != null) {
            val coords = String.format(Locale.US, "%.6f, %.6f", latLong[0], latLong[1])
            rows.add(
                MediaPropertyRow(
                    labelRes = org.fossify.commons.R.string.gps_coordinates,
                    value = coords,
                    gpsCoordinates = coords
                )
            )
        }
    }

    private fun appendVideoRows(context: Context, path: String, rows: MutableList<MediaPropertyRow>) {
        runCatching { context.getVideoResolution(path) }.getOrNull()?.let { pt ->
            if (pt.x > 0 && pt.y > 0) {
                rows.add(MediaPropertyRow(org.fossify.commons.R.string.resolution, "${pt.x} x ${pt.y}"))
            }
        }
        val duration = runCatching { context.getDuration(path) }.getOrNull() ?: 0
        if (duration > 0) {
            rows.add(
                MediaPropertyRow(
                    org.fossify.commons.R.string.duration,
                    duration.getFormattedDuration()
                )
            )
        }
        readVideoLocation(path)?.let { coords ->
            rows.add(
                MediaPropertyRow(
                    labelRes = org.fossify.commons.R.string.gps_coordinates,
                    value = coords,
                    gpsCoordinates = coords
                )
            )
        }
    }

    private fun readVideoLocation(path: String): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION)
                ?.trim()
                .orEmpty()
            parseIso6709Location(raw)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun parseIso6709Location(raw: String): String? {
        val match = ISO6709_REGEX.find(raw)
        val lat = match?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val lon = match?.groupValues?.getOrNull(ISO6709_GROUPS)?.toDoubleOrNull()
        return if (lat != null && lon != null) {
            String.format(Locale.US, "%.6f, %.6f", lat, lon)
        } else {
            null
        }
    }

    private fun loadMultiFileRows(paths: List<String>): List<MediaPropertyRow> {
        val rows = ArrayList<MediaPropertyRow>()
        rows.add(MediaPropertyRow(org.fossify.commons.R.string.files_count, paths.size.toString()))

        var totalSize = 0L
        val parents = HashSet<String>()
        paths.forEach { path ->
            val file = File(path)
            if (file.isFile) {
                totalSize += file.length()
            }
            file.parent?.let { parents.add(it) }
        }
        rows.add(MediaPropertyRow(org.fossify.commons.R.string.size, totalSize.formatSize()))
        if (parents.size == 1) {
            rows.add(MediaPropertyRow(org.fossify.commons.R.string.path, parents.first()))
        }
        return rows
    }
}
