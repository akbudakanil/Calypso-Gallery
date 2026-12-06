package org.fossify.gallery.helpers

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.zip.Inflater

internal const val MAX_XMP_INSPECT_BYTES = 8 * 1024 * 1024

private const val PNG_ITXT_COMPRESSION_NONE = 0
private const val PNG_ITXT_COMPRESSION_ZLIB = 1
private const val PNG_ITXT_FLAGS_BYTES = 2
private const val UTF16_BOM_SIZE = 2
private const val UTF16_BOM_FE = 0xFE
private const val UTF16_BOM_FF = 0xFF

internal const val VP8X_EXIF_FLAG = 0x08
internal const val VP8X_XMP_FLAG = 0x04

private val XMP_GPS_MARKERS = listOf(
    "gpslatitude",
    "gpslongitude",
    "gpsaltitude",
    "gpsposition",
    "gpscoordinates",
    "exif:gps"
)

internal fun startsWithBytes(data: ByteArray, prefix: ByteArray): Boolean {
    if (data.size < prefix.size) return false
    for (i in prefix.indices) {
        if (data[i] != prefix[i]) return false
    }
    return true
}

internal fun containsXmpGpsMarkers(bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return false
    val bomCharset = detectUtf16Bom(bytes)
    return when {
        bomCharset != null -> {
            val decoded = String(bytes, UTF16_BOM_SIZE, bytes.size - UTF16_BOM_SIZE, bomCharset)
            matchesGpsMarker(decoded)
        }
        matchesGpsMarker(String(bytes, Charsets.ISO_8859_1)) -> true
        bytes.any { it == 0.toByte() } -> matchesUtf16WithoutBom(bytes)
        else -> false
    }
}

private fun detectUtf16Bom(bytes: ByteArray): Charset? {
    if (bytes.size < UTF16_BOM_SIZE) return null
    val b0 = bytes[0].toInt() and CONTAINER_BYTE_MASK
    val b1 = bytes[CONTAINER_OFFSET_1].toInt() and CONTAINER_BYTE_MASK
    return when {
        b0 == UTF16_BOM_FE && b1 == UTF16_BOM_FF -> Charsets.UTF_16BE
        b0 == UTF16_BOM_FF && b1 == UTF16_BOM_FE -> Charsets.UTF_16LE
        else -> null
    }
}

private fun matchesUtf16WithoutBom(bytes: ByteArray): Boolean {
    for (offset in 0..CONTAINER_OFFSET_1) {
        val evenLength = (bytes.size - offset) and CONTAINER_OFFSET_1.inv()
        if (evenLength < UTF16_BOM_SIZE) continue
        if (matchesGpsMarker(String(bytes, offset, evenLength, Charsets.UTF_16BE)) ||
            matchesGpsMarker(String(bytes, offset, evenLength, Charsets.UTF_16LE))
        ) {
            return true
        }
    }
    return false
}

private fun matchesGpsMarker(text: String): Boolean {
    val lower = text.lowercase()
    return XMP_GPS_MARKERS.any { marker -> lower.contains(marker) }
}

internal fun pngItxtXmpContainsGpsOrUnreadable(tailAndCrc: ByteArray, tailLength: Int): Boolean {
    if (tailLength < PNG_ITXT_FLAGS_BYTES) return true
    val compressionFlag = tailAndCrc[0].toInt() and CONTAINER_BYTE_MASK
    val textOffset = findPngItxtTextOffset(tailAndCrc, tailLength)
    if (textOffset < 0) return true

    val textLength = tailLength - textOffset
    val textBytes = when (compressionFlag) {
        PNG_ITXT_COMPRESSION_NONE -> tailAndCrc.copyOfRange(textOffset, textOffset + textLength)
        PNG_ITXT_COMPRESSION_ZLIB -> inflateBoundedOrNull(tailAndCrc, textOffset, textLength)
        else -> null
    }
    return textBytes == null || containsXmpGpsMarkers(textBytes)
}

private fun findPngItxtTextOffset(tailAndCrc: ByteArray, tailLength: Int): Int {
    var idx = PNG_ITXT_FLAGS_BYTES
    repeat(PNG_ITXT_FLAGS_BYTES) {
        while (idx < tailLength && tailAndCrc[idx] != 0.toByte()) {
            idx++
        }
        if (idx >= tailLength) return -1
        idx++
    }
    return idx
}

private fun inflateBoundedOrNull(source: ByteArray, offset: Int, length: Int): ByteArray? {
    val inflater = Inflater()
    return try {
        inflater.setInput(source, offset, length)
        drainInflaterBounded(inflater)
    } catch (_: Throwable) {
        null
    } finally {
        inflater.end()
    }
}

private fun drainInflaterBounded(inflater: Inflater): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(CONTAINER_STREAM_BUFFER_SIZE)
    while (!inflater.finished()) {
        val count = inflater.inflate(buffer)
        val stalled = count == 0 && (inflater.needsInput() || inflater.needsDictionary())
        if (stalled || out.size() + count > MAX_XMP_INSPECT_BYTES) return null
        if (count > 0) {
            out.write(buffer, 0, count)
        }
    }
    return out.toByteArray()
}

internal fun applyVp8xFlagUpdate(
    bodyBytes: ByteArray,
    vp8xFlagsOffset: Int,
    mode: ContainerStripMode,
    droppedXmp: Boolean
) {
    if (vp8xFlagsOffset < 0 || vp8xFlagsOffset >= bodyBytes.size) return
    val flagsToClear = when (mode) {
        ContainerStripMode.ALL_METADATA -> VP8X_EXIF_FLAG or VP8X_XMP_FLAG
        ContainerStripMode.LOCATION_ONLY_XMP -> if (droppedXmp) VP8X_XMP_FLAG else 0
    }
    if (flagsToClear != 0) {
        bodyBytes[vp8xFlagsOffset] = (bodyBytes[vp8xFlagsOffset].toInt() and flagsToClear.inv()).toByte()
    }
}
