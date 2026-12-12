package org.fossify.gallery.helpers

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

private const val RIFF_HEADER_SIZE = 12
private const val RIFF_CHUNK_HEADER_SIZE = 8
private const val RIFF_SIZE_OFFSET = 4
private val WEBP_STRIPPED_CHUNKS = setOf("EXIF", "XMP ")

private data class WebpScanResult(
    val bodySize: Long,
    val droppedXmp: Boolean,
    val keepChunkDecisions: List<Boolean>
)

internal fun stripWebpStream(input: InputStream, output: OutputStream, mode: ContainerStripMode) {
    val riffHeader = readAndValidateWebpHeader(input)
    val chunksBuffer = ByteArrayOutputStream()
    val chunkHeader = ByteArray(RIFF_CHUNK_HEADER_SIZE)
    var vp8xFlagsOffset = -1
    var droppedXmp = false
    var firstByte = input.read()
    while (firstByte != -1) {
        val (fourCc, paddedSize) = readWebpChunkHeader(input, chunkHeader, firstByte)
        if (fourCc == "VP8X" && paddedSize >= 1L) {
            vp8xFlagsOffset = chunksBuffer.size() + RIFF_CHUNK_HEADER_SIZE
        }
        if (writeWebpChunk(input, chunksBuffer, chunkHeader, fourCc, paddedSize, mode)) {
            droppedXmp = true
        }
        firstByte = input.read()
    }

    val bodyBytes = chunksBuffer.toByteArray()
    applyVp8xFlagUpdate(bodyBytes, vp8xFlagsOffset, mode, droppedXmp)
    val totalRiffSize = RIFF_SIZE_OFFSET + bodyBytes.size
    writeInt32LE(riffHeader, RIFF_SIZE_OFFSET, totalRiffSize)
    output.write(riffHeader)
    output.write(bodyBytes)
}

/**
 * Two-pass file-backed WebP stripper that never buffers pixel, `ANIM`, or `ANMF` payloads in RAM:
 * Pass 1 scans chunk headers (bounded XMP inspection only) to compute final RIFF size and `VP8X`
 * flags; Pass 2 streams kept chunks directly to [output] with an 8 KiB buffer.
 */
internal fun stripWebpFile(openInput: () -> InputStream, output: OutputStream, mode: ContainerStripMode) {
    val scan = scanWebpFile(openInput, mode)
    if (RIFF_SIZE_OFFSET + scan.bodySize > Int.MAX_VALUE) {
        throw IOException("WebP output exceeds RIFF size limit")
    }
    streamWebpFile(openInput, output, mode, scan)
}

/** Returns true if an `XMP ` chunk was dropped. */
private fun writeWebpChunk(
    input: InputStream,
    chunksBuffer: ByteArrayOutputStream,
    chunkHeader: ByteArray,
    fourCc: String,
    paddedSize: Long,
    mode: ContainerStripMode
): Boolean {
    if (mode == ContainerStripMode.ALL_METADATA && fourCc in WEBP_STRIPPED_CHUNKS) {
        skipExact(input, paddedSize)
        return fourCc == "XMP "
    }
    if (mode == ContainerStripMode.LOCATION_ONLY_XMP && fourCc == "XMP ") {
        if (paddedSize > MAX_XMP_INSPECT_BYTES) {
            skipExact(input, paddedSize)
            return true
        }
        val payload = ByteArray(paddedSize.toInt())
        readExact(input, payload)
        if (containsXmpGpsMarkers(payload)) {
            return true
        }
        chunksBuffer.write(chunkHeader)
        chunksBuffer.write(payload)
        return false
    }
    chunksBuffer.write(chunkHeader)
    copyExact(input, chunksBuffer, paddedSize)
    return false
}

private fun scanWebpFile(openInput: () -> InputStream, mode: ContainerStripMode): WebpScanResult {
    return openInput().use { input ->
        readAndValidateWebpHeader(input)
        val chunkHeader = ByteArray(RIFF_CHUNK_HEADER_SIZE)
        val keepDecisions = ArrayList<Boolean>()
        var bodySize = 0L
        var droppedXmp = false
        var firstByte = input.read()
        while (firstByte != -1) {
            val (fourCc, paddedSize) = readWebpChunkHeader(input, chunkHeader, firstByte)
            val keep = decideWebpChunkKeep(input, fourCc, paddedSize, mode)
            keepDecisions.add(keep)
            if (keep) {
                bodySize += RIFF_CHUNK_HEADER_SIZE + paddedSize
            } else if (fourCc == "XMP ") {
                droppedXmp = true
            }
            firstByte = input.read()
        }
        WebpScanResult(bodySize, droppedXmp, keepDecisions)
    }
}

private fun decideWebpChunkKeep(
    input: InputStream,
    fourCc: String,
    paddedSize: Long,
    mode: ContainerStripMode
): Boolean {
    if (mode == ContainerStripMode.ALL_METADATA && fourCc in WEBP_STRIPPED_CHUNKS) {
        skipExact(input, paddedSize)
        return false
    }
    if (mode == ContainerStripMode.LOCATION_ONLY_XMP && fourCc == "XMP ") {
        if (paddedSize > MAX_XMP_INSPECT_BYTES) {
            skipExact(input, paddedSize)
            return false
        }
        val payload = ByteArray(paddedSize.toInt())
        readExact(input, payload)
        return !containsXmpGpsMarkers(payload)
    }
    skipExact(input, paddedSize)
    return true
}

private fun streamWebpFile(
    openInput: () -> InputStream,
    output: OutputStream,
    mode: ContainerStripMode,
    scan: WebpScanResult
) {
    val vp8xFlagsToClear = when (mode) {
        ContainerStripMode.ALL_METADATA -> VP8X_EXIF_FLAG or VP8X_XMP_FLAG
        ContainerStripMode.LOCATION_ONLY_XMP -> if (scan.droppedXmp) VP8X_XMP_FLAG else 0
    }
    openInput().use { input ->
        val riffHeader = readAndValidateWebpHeader(input)
        writeInt32LE(riffHeader, RIFF_SIZE_OFFSET, (RIFF_SIZE_OFFSET + scan.bodySize).toInt())
        output.write(riffHeader)

        val chunkHeader = ByteArray(RIFF_CHUNK_HEADER_SIZE)
        var chunkIndex = 0
        var firstByte = input.read()
        while (firstByte != -1) {
            val (fourCc, paddedSize) = readWebpChunkHeader(input, chunkHeader, firstByte)
            val keep = scan.keepChunkDecisions.getOrElse(chunkIndex) {
                throw IOException("WebP structure changed during copy")
            }
            chunkIndex++
            if (!keep) {
                skipExact(input, paddedSize)
            } else {
                streamKeptWebpChunk(input, output, chunkHeader, fourCc, paddedSize, vp8xFlagsToClear)
            }
            firstByte = input.read()
        }
        if (chunkIndex != scan.keepChunkDecisions.size) {
            throw IOException("WebP structure changed during copy")
        }
    }
}

private fun streamKeptWebpChunk(
    input: InputStream,
    output: OutputStream,
    chunkHeader: ByteArray,
    fourCc: String,
    paddedSize: Long,
    vp8xFlagsToClear: Int
) {
    output.write(chunkHeader)
    if (fourCc == "VP8X" && paddedSize >= 1L && vp8xFlagsToClear != 0) {
        val flagsByte = input.read()
        if (flagsByte == -1) throw IOException("Unexpected EOF reading VP8X flags")
        output.write(flagsByte and vp8xFlagsToClear.inv())
        if (paddedSize > 1L) {
            copyExact(input, output, paddedSize - 1L)
        }
    } else {
        copyExact(input, output, paddedSize)
    }
}

private fun readAndValidateWebpHeader(input: InputStream): ByteArray {
    val riffHeader = ByteArray(RIFF_HEADER_SIZE)
    readExact(input, riffHeader)
    val riffTag = String(riffHeader, 0, RIFF_SIZE_OFFSET, Charsets.US_ASCII)
    val webpTag = String(riffHeader, RIFF_CHUNK_HEADER_SIZE, RIFF_SIZE_OFFSET, Charsets.US_ASCII)
    if (riffTag != "RIFF" || webpTag != "WEBP") {
        throw IOException("Invalid WebP header")
    }
    return riffHeader
}

private fun readWebpChunkHeader(
    input: InputStream,
    chunkHeader: ByteArray,
    firstByte: Int
): Pair<String, Long> {
    chunkHeader[0] = firstByte.toByte()
    readExact(
        input,
        chunkHeader,
        offset = CONTAINER_OFFSET_1,
        length = RIFF_CHUNK_HEADER_SIZE - CONTAINER_OFFSET_1
    )
    val fourCc = String(chunkHeader, 0, RIFF_SIZE_OFFSET, Charsets.US_ASCII)
    val chunkSize = readInt32LE(chunkHeader, RIFF_SIZE_OFFSET)
    if (chunkSize < 0) {
        throw IOException("Invalid WebP chunk size: $chunkSize")
    }
    val paddedSize = chunkSize.toLong() + (chunkSize and 1)
    return fourCc to paddedSize
}
