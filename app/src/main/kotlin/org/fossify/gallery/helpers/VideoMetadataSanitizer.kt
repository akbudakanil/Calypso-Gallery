package org.fossify.gallery.helpers

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.CancellationException

/**
 * Remuxes `.mp4` and `.mov` videos without re-encoding video/audio frames so that container
 * metadata (`©xyz` GPS location, device model, creation date, and vendor `udta`/`meta` atoms)
 * is stripped while keeping visual quality and orientation intact.
 */
object VideoMetadataSanitizer {

    private const val DEFAULT_BUFFER_SIZE = 1024 * 1024
    private const val KEY_FRAME_FLAG = 1
    private const val PERCENT_MAX = 100

    fun remuxWithoutMetadata(
        source: File,
        destinationPfd: ParcelFileDescriptor,
        isCancelled: () -> Boolean = { false },
        onProgress: ((percent: Int) -> Unit)? = null
    ) {
        remuxWithoutMetadata(
            openSource = { ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY) },
            destinationPfd = destinationPfd,
            sourceName = source.name,
            isCancelled = isCancelled,
            onProgress = onProgress
        )
    }

    /**
     * Descriptor-backed variant for sources that cannot be opened through a direct filesystem
     * path on scoped storage (e.g. WhatsApp videos under `Android/media/com.whatsapp/...`).
     * [openSource] is invoked once and the returned descriptor is closed by this function.
     */
    fun remuxWithoutMetadata(
        openSource: () -> ParcelFileDescriptor,
        destinationPfd: ParcelFileDescriptor,
        sourceName: String = "video",
        isCancelled: () -> Boolean = { false },
        onProgress: ((percent: Int) -> Unit)? = null
    ) {
        val sourcePfd = openSource()
        try {
            remux(sourcePfd, destinationPfd, sourceName, isCancelled, onProgress)
        } finally {
            runCatching { sourcePfd.close() }
        }
    }

    private fun remux(
        sourcePfd: ParcelFileDescriptor,
        destinationPfd: ParcelFileDescriptor,
        sourceName: String,
        isCancelled: () -> Boolean,
        onProgress: ((percent: Int) -> Unit)?
    ) {
        val extractor = MediaExtractor()
        val extractorPfd = sourcePfd.dup()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var completed = false

        try {
            extractor.setDataSource(extractorPfd.fileDescriptor)
            muxer = MediaMuxer(
                destinationPfd.fileDescriptor,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            )
            readOrientationHint(sourcePfd)?.let { muxer.setOrientationHint(it) }

            val config = configureTracks(extractor, muxer)
            if (config.trackMap.isEmpty()) {
                throw IOException("No audio or video tracks found in $sourceName")
            }

            muxer.start()
            muxerStarted = true
            copySamples(extractor, muxer, config, isCancelled, onProgress)
            completed = true
        } finally {
            if (muxerStarted && completed) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
            runCatching { extractorPfd.close() }
        }
    }

    private class TrackConfig(
        val trackMap: Map<Int, Int>,
        val maxBufferSize: Int,
        val durationUs: Long
    )

    private fun configureTracks(
        extractor: MediaExtractor,
        muxer: MediaMuxer
    ): TrackConfig {
        val trackMap = HashMap<Int, Int>()
        var maxBufferSize = DEFAULT_BUFFER_SIZE
        var durationUs = 0L

        for (trackIndex in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (!mime.startsWith("video/") && !mime.startsWith("audio/")) {
                continue
            }
            trackMap[trackIndex] = muxer.addTrack(format)
            extractor.selectTrack(trackIndex)
            if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
            }
            if (format.containsKey(MediaFormat.KEY_DURATION)) {
                durationUs = maxOf(durationUs, format.getLong(MediaFormat.KEY_DURATION))
            }
        }
        return TrackConfig(trackMap, maxBufferSize, durationUs)
    }

    private fun copySamples(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        config: TrackConfig,
        isCancelled: () -> Boolean,
        onProgress: ((percent: Int) -> Unit)?
    ) {
        val buffer = ByteBuffer.allocate(config.maxBufferSize)
        val bufferInfo = MediaCodec.BufferInfo()
        var lastReportedPercent = -1

        var trackIndex = extractor.sampleTrackIndex
        var sampleSize = if (trackIndex >= 0) extractor.readSampleData(buffer, 0) else -1
        while (trackIndex >= 0 && sampleSize >= 0) {
            if (isCancelled()) {
                throw CancellationException("Video metadata remux cancelled")
            }
            val muxerTrack = config.trackMap[trackIndex]
            val sampleTimeUs = extractor.sampleTime
            if (muxerTrack != null) {
                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = sampleTimeUs
                bufferInfo.flags = mapSampleFlags(extractor.sampleFlags)
                muxer.writeSampleData(muxerTrack, buffer, bufferInfo)
            }
            if (onProgress != null && config.durationUs > 0L && sampleTimeUs >= 0L) {
                val percent = ((sampleTimeUs * PERCENT_MAX) / config.durationUs).toInt()
                    .coerceIn(0, PERCENT_MAX)
                if (percent != lastReportedPercent) {
                    lastReportedPercent = percent
                    onProgress(percent)
                }
            }
            extractor.advance()
            trackIndex = extractor.sampleTrackIndex
            sampleSize = if (trackIndex >= 0) extractor.readSampleData(buffer, 0) else -1
        }
        if (onProgress != null && config.durationUs > 0L && lastReportedPercent < PERCENT_MAX) {
            onProgress(PERCENT_MAX)
        }
    }

    private fun readOrientationHint(sourcePfd: ParcelFileDescriptor): Int? {
        val retriever = MediaMetadataRetriever()
        val retrieverPfd = runCatching { sourcePfd.dup() }.getOrNull() ?: return null
        return try {
            retriever.setDataSource(retrieverPfd.fileDescriptor)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull()
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
            runCatching { retrieverPfd.close() }
        }
    }

    private fun mapSampleFlags(extractorFlags: Int): Int {
        var flags = 0
        if ((extractorFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            flags = flags or KEY_FRAME_FLAG
        }
        return flags
    }
}
