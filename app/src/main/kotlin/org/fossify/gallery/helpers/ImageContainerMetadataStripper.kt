package org.fossify.gallery.helpers

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

private const val JPEG_MARKER_PREFIX = 0xFF
private const val JPEG_SOI = 0xD8
private const val JPEG_EOI = 0xD9
private const val JPEG_SOS = 0xDA
private const val JPEG_RST0 = 0xD0
private const val JPEG_RST7 = 0xD7
private const val JPEG_TEM = 0x01
private const val JPEG_APP1 = 0xE1
private const val JPEG_APP12 = 0xEC
private const val JPEG_APP13 = 0xED
private const val JPEG_COM = 0xFE
private const val JPEG_MIN_SEGMENT_LENGTH = 2

private val JPEG_XMP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.US_ASCII)
private val JPEG_EXTENDED_XMP_HEADER = "http://ns.adobe.com/xmp/extension/\u0000".toByteArray(Charsets.US_ASCII)

private const val PNG_SIGNATURE_SIZE = 8
private const val PNG_CHUNK_HEADER_SIZE = 8
private const val PNG_CRC_SIZE = 4
private const val PNG_TYPE_OFFSET = 4
private const val PNG_SIG_0 = 0x89.toByte()
private const val PNG_SIG_1 = 0x50.toByte()
private const val PNG_SIG_2 = 0x4E.toByte()
private const val PNG_SIG_3 = 0x47.toByte()
private const val PNG_SIG_4 = 0x0D.toByte()
private const val PNG_SIG_5 = 0x0A.toByte()
private const val PNG_SIG_6 = 0x1A.toByte()
private const val PNG_SIG_7 = 0x0A.toByte()

private val PNG_SIGNATURE = byteArrayOf(
    PNG_SIG_0, PNG_SIG_1, PNG_SIG_2, PNG_SIG_3,
    PNG_SIG_4, PNG_SIG_5, PNG_SIG_6, PNG_SIG_7
)
private val PNG_STRIPPED_CHUNKS = setOf("tEXt", "iTXt", "zTXt", "tIME")
private val PNG_XMP_KEYWORD = "XML:com.adobe.xmp\u0000".toByteArray(Charsets.US_ASCII)

/** Controls which container-level metadata segments are removed by [ImageContainerMetadataStripper]. */
enum class ContainerStripMode {
    /** Removes all non-essential container metadata (XMP, IPTC, comments, PNG text/tIME, WebP EXIF/XMP). */
    ALL_METADATA,

    /** Removes only XMP blocks that contain GPS location markers; preserves all other container segments. */
    LOCATION_ONLY_XMP
}

/**
 * Strips container-level metadata segments from images without re-encoding pixel data:
 * - JPEG: in [ContainerStripMode.ALL_METADATA], drops the original `APP1` EXIF segment (eliminating
 *   MakerNotes and embedded EXIF thumbnails) and emits a minimal orientation-only `APP1` EXIF segment
 *   when orientation is `2..8`, while removing `APP1` XMP, `APP12`, `APP13` (IPTC), and `COM` and
 *   keeping `APP0`, `APP2` (ICC), and `APP14` (Adobe). In [ContainerStripMode.LOCATION_ONLY_XMP],
 *   preserves `APP1` EXIF and drops `APP1` XMP only when it contains GPS markers.
 * - PNG: in [ContainerStripMode.ALL_METADATA], removes `tEXt`, `iTXt`, `zTXt`, and `tIME` while keeping
 *   `iCCP`/`sRGB`/`gAMA`. In [ContainerStripMode.LOCATION_ONLY_XMP], drops `iTXt` XMP only when it contains GPS.
 * - WebP: in [ContainerStripMode.ALL_METADATA], removes `EXIF` and `XMP ` RIFF chunks and clears both `VP8X` bits.
 *   In [ContainerStripMode.LOCATION_ONLY_XMP], drops `XMP ` only when it contains GPS and clears only `VP8X_XMP_FLAG`.
 */
object ImageContainerMetadataStripper {

    fun copyStrippedFile(
        source: File,
        output: OutputStream,
        extension: String,
        mode: ContainerStripMode = ContainerStripMode.ALL_METADATA
    ) {
        copyStrippedFile({ source.inputStream() }, output, extension, mode)
    }

    /**
     * Same as the file-backed overload, but the source bytes come from [openInput], which may be
     * invoked more than once (the two-pass WebP stripper reopens the source). Callers use this to
     * read media that is not reachable through a direct filesystem path on scoped storage - e.g.
     * WhatsApp media under `Android/media/com.whatsapp/...`, which only opens through a MediaStore
     * or SAF stream when the app has no All Files Access.
     */
    fun copyStrippedFile(
        openInput: () -> InputStream,
        output: OutputStream,
        extension: String,
        mode: ContainerStripMode = ContainerStripMode.ALL_METADATA
    ) {
        if (extension.equals("webp", ignoreCase = true)) {
            stripWebpFile(openInput, output, mode)
        } else {
            openInput().use { input ->
                copyStripped(input, output, extension, mode)
            }
        }
    }

    fun copyStripped(
        input: InputStream,
        output: OutputStream,
        extension: String,
        mode: ContainerStripMode = ContainerStripMode.ALL_METADATA
    ) {
        when (extension.lowercase()) {
            "jpg", "jpeg" -> stripJpeg(input, output, mode)
            "png" -> stripPng(input, output, mode)
            "webp" -> stripWebpStream(input, output, mode)
            else -> input.copyTo(output)
        }
    }

    private fun stripJpeg(input: InputStream, output: OutputStream, mode: ContainerStripMode) {
        val soiFirst = input.read()
        val soiSecond = input.read()
        if (soiFirst != JPEG_MARKER_PREFIX || soiSecond != JPEG_SOI) {
            throw IOException("Invalid JPEG header")
        }
        output.write(JPEG_MARKER_PREFIX)
        output.write(JPEG_SOI)

        var marker = readNextJpegMarker(input)
        while (marker != -1) {
            if (marker == JPEG_EOI || marker == JPEG_SOS) {
                output.write(JPEG_MARKER_PREFIX)
                output.write(marker)
                input.copyTo(output, CONTAINER_STREAM_BUFFER_SIZE)
                return
            }
            processJpegSegment(input, output, marker, mode)
            marker = readNextJpegMarker(input)
        }
    }

    private fun readNextJpegMarker(input: InputStream): Int {
        var byte = input.read()
        while (byte != -1 && byte != JPEG_MARKER_PREFIX) {
            byte = input.read()
        }
        if (byte == -1) return -1

        var marker = input.read()
        while (marker == JPEG_MARKER_PREFIX) {
            marker = input.read()
        }
        return marker
    }

    private fun processJpegSegment(
        input: InputStream,
        output: OutputStream,
        marker: Int,
        mode: ContainerStripMode
    ) {
        if (marker == 0 || marker == JPEG_TEM || marker in JPEG_RST0..JPEG_RST7) {
            output.write(JPEG_MARKER_PREFIX)
            output.write(marker)
            return
        }
        val length = readUInt16BE(input)
        if (length < JPEG_MIN_SEGMENT_LENGTH) {
            throw IOException("Invalid JPEG segment length: $length")
        }
        val payloadLength = length - JPEG_MIN_SEGMENT_LENGTH
        val dropAllNonExif = mode == ContainerStripMode.ALL_METADATA &&
            (marker == JPEG_APP13 || marker == JPEG_COM || marker == JPEG_APP12)

        when {
            dropAllNonExif -> skipExact(input, payloadLength.toLong())
            marker == JPEG_APP1 -> processJpegApp1(input, output, length, payloadLength, mode)
            else -> {
                output.write(JPEG_MARKER_PREFIX)
                output.write(marker)
                output.write((length ushr CONTAINER_SHIFT_8) and CONTAINER_BYTE_MASK)
                output.write(length and CONTAINER_BYTE_MASK)
                copyExact(input, output, payloadLength.toLong())
            }
        }
    }

    private fun processJpegApp1(
        input: InputStream,
        output: OutputStream,
        length: Int,
        payloadLength: Int,
        mode: ContainerStripMode
    ) {
        val payload = ByteArray(payloadLength)
        readExact(input, payload)
        if (mode == ContainerStripMode.ALL_METADATA && isJpegExifPayload(payload)) {
            val orientation = parseJpegExifOrientation(payload)
            if (orientation != null) {
                val minimalPayload = buildMinimalExifApp1Payload(orientation)
                val minimalLength = minimalPayload.size + JPEG_MIN_SEGMENT_LENGTH
                output.write(JPEG_MARKER_PREFIX)
                output.write(JPEG_APP1)
                output.write((minimalLength ushr CONTAINER_SHIFT_8) and CONTAINER_BYTE_MASK)
                output.write(minimalLength and CONTAINER_BYTE_MASK)
                output.write(minimalPayload)
            }
            return
        }
        val xmpOffset = when {
            startsWithBytes(payload, JPEG_XMP_HEADER) -> JPEG_XMP_HEADER.size
            startsWithBytes(payload, JPEG_EXTENDED_XMP_HEADER) -> JPEG_EXTENDED_XMP_HEADER.size
            else -> -1
        }
        val shouldDrop = when {
            xmpOffset < 0 -> false
            mode == ContainerStripMode.ALL_METADATA -> true
            else -> containsXmpGpsMarkers(payload.copyOfRange(xmpOffset, payload.size))
        }
        if (!shouldDrop) {
            output.write(JPEG_MARKER_PREFIX)
            output.write(JPEG_APP1)
            output.write((length ushr CONTAINER_SHIFT_8) and CONTAINER_BYTE_MASK)
            output.write(length and CONTAINER_BYTE_MASK)
            output.write(payload)
        }
    }

    private fun stripPng(input: InputStream, output: OutputStream, mode: ContainerStripMode) {
        val signature = ByteArray(PNG_SIGNATURE_SIZE)
        readExact(input, signature)
        if (!signature.contentEquals(PNG_SIGNATURE)) {
            throw IOException("Invalid PNG signature")
        }
        output.write(signature)

        val header = ByteArray(PNG_CHUNK_HEADER_SIZE)
        var firstByte = input.read()
        var reachedEnd = false
        while (firstByte != -1 && !reachedEnd) {
            header[0] = firstByte.toByte()
            readExact(input, header, offset = CONTAINER_OFFSET_1, length = PNG_CHUNK_HEADER_SIZE - CONTAINER_OFFSET_1)

            val length = readInt32BE(header, 0)
            if (length < 0) {
                throw IOException("Invalid PNG chunk length: $length")
            }
            val type = String(header, PNG_TYPE_OFFSET, PNG_TYPE_OFFSET, Charsets.US_ASCII)
            processPngChunk(input, output, header, type, length, mode)

            reachedEnd = type == "IEND"
            if (!reachedEnd) {
                firstByte = input.read()
            }
        }
    }

    private fun processPngChunk(
        input: InputStream,
        output: OutputStream,
        header: ByteArray,
        type: String,
        length: Int,
        mode: ContainerStripMode
    ) {
        val totalPayloadAndCrc = length.toLong() + PNG_CRC_SIZE
        when {
            mode == ContainerStripMode.ALL_METADATA && type in PNG_STRIPPED_CHUNKS -> {
                skipExact(input, totalPayloadAndCrc)
            }
            mode == ContainerStripMode.LOCATION_ONLY_XMP &&
                type == "iTXt" &&
                length >= PNG_XMP_KEYWORD.size -> {
                processPngItxtLocationOnly(input, output, header, length)
            }
            else -> {
                output.write(header)
                copyExact(input, output, totalPayloadAndCrc)
            }
        }
    }

    private fun processPngItxtLocationOnly(
        input: InputStream,
        output: OutputStream,
        header: ByteArray,
        length: Int
    ) {
        val keywordPrefix = ByteArray(PNG_XMP_KEYWORD.size)
        readExact(input, keywordPrefix)
        val remainingPayload = length - PNG_XMP_KEYWORD.size
        if (!keywordPrefix.contentEquals(PNG_XMP_KEYWORD)) {
            output.write(header)
            output.write(keywordPrefix)
            copyExact(input, output, remainingPayload.toLong() + PNG_CRC_SIZE)
            return
        }
        if (length > MAX_XMP_INSPECT_BYTES) {
            // Fail closed: oversized XMP block cannot be safely inspected in RAM.
            skipExact(input, remainingPayload.toLong() + PNG_CRC_SIZE)
            return
        }
        val tailAndCrc = ByteArray(remainingPayload + PNG_CRC_SIZE)
        readExact(input, tailAndCrc)
        val shouldDrop = pngItxtXmpContainsGpsOrUnreadable(tailAndCrc, remainingPayload)
        if (!shouldDrop) {
            output.write(header)
            output.write(keywordPrefix)
            output.write(tailAndCrc)
        }
    }
}
