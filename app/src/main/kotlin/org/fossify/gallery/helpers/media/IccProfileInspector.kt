package org.fossify.gallery.helpers.media

import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import java.nio.charset.StandardCharsets
import java.util.zip.Inflater

private const val MAX_HEADER_BYTES = 256 * 1024
private const val ICC_VERSION_OFFSET = 8
private const val ICC_V4_MAJOR = 4
private const val BYTE_MASK = 0xFF
private const val SHIFT_8 = 8
private const val SHIFT_16 = 16
private const val SHIFT_24 = 24
private const val UINT32_BYTE_3 = 3
private const val SHORT_SIZE = 2
private const val WORD_SIZE = 4
private const val ICC_ID_SIZE = 12
private const val PNG_CHUNK_OVERHEAD = 12
private const val JPEG_HEADER_START = 2
private const val JPEG_SOI = 0xD8
private const val JPEG_EOI = 0xD9
private const val JPEG_SOS = 0xDA
private const val JPEG_TEM = 0x01
private const val JPEG_RST0 = 0xD0
private const val JPEG_RST7 = 0xD7
private const val JPEG_APP2 = 0xE2

private val PNG_SIGNATURE = "\u0089PNG\r\n\u001A\n".toByteArray(StandardCharsets.ISO_8859_1)
private val JPEG_ICC_ID = "ICC_PROFILE\u0000".toByteArray(StandardCharsets.US_ASCII)

/**
 * Detects embedded ICC v4 profiles from JPEG APP2 and PNG iCCP headers.
 *
 * Android can canonicalize `BitmapFactory.Options.outColorSpace` to a named space even when the
 * file carries an ICC v4 profile. Region decoding on some devices then interprets the profile
 * differently from the full-image decode, which is not visible from the reported color space.
 */
internal object IccProfileInspector {
    fun hasIccV4Profile(bytes: ByteArray): Boolean {
        val isJpeg = bytes.size >= SHORT_SIZE &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == JPEG_SOI.toByte()
        if (isJpeg) return hasJpegIccV4(bytes)

        val isPng = bytes.size >= PNG_SIGNATURE.size &&
            PNG_SIGNATURE.indices.all { bytes[it] == PNG_SIGNATURE[it] }
        if (isPng) return hasPngIccV4(bytes)
        return false
    }

    fun hasIccV4Profile(pfd: ParcelFileDescriptor): Boolean {
        return runCatching {
            Os.lseek(pfd.fileDescriptor, 0L, OsConstants.SEEK_SET)
            val buffer = ByteArray(MAX_HEADER_BYTES)
            var total = 0
            while (total < buffer.size) {
                val read = Os.read(pfd.fileDescriptor, buffer, total, buffer.size - total)
                if (read <= 0) break
                total += read
            }
            Os.lseek(pfd.fileDescriptor, 0L, OsConstants.SEEK_SET)
            hasIccV4Profile(buffer.copyOf(total))
        }.getOrDefault(false)
    }
}

private fun hasJpegIccV4(bytes: ByteArray): Boolean {
    var offset = JPEG_HEADER_START
    while (offset + WORD_SIZE <= bytes.size) {
        if (bytes[offset] != 0xFF.toByte()) {
            offset++
            continue
        }
        val end = jpegSegmentEndOrNull(bytes, offset)
        if (end < 0) return false
        if (isIccApp2Segment(bytes, offset, end)) return true
        offset = end
    }
    return false
}

private fun jpegSegmentEndOrNull(bytes: ByteArray, offset: Int): Int {
    val marker = bytes[offset + 1].toInt() and BYTE_MASK
    val earlyEnd = when (marker) {
        JPEG_SOS -> -1
        JPEG_TEM, JPEG_SOI, JPEG_EOI -> offset + SHORT_SIZE
        in JPEG_RST0..JPEG_RST7 -> offset + SHORT_SIZE
        else -> null
    }
    if (earlyEnd != null) return earlyEnd
    if (offset + WORD_SIZE > bytes.size) return -1
    val length = ((bytes[offset + SHORT_SIZE].toInt() and BYTE_MASK) shl SHIFT_8) or
        (bytes[offset + SHORT_SIZE + 1].toInt() and BYTE_MASK)
    if (length < SHORT_SIZE || offset + SHORT_SIZE + length > bytes.size) return -1
    return offset + SHORT_SIZE + length
}

private fun isIccApp2Segment(bytes: ByteArray, offset: Int, end: Int): Boolean {
    if ((bytes[offset + 1].toInt() and BYTE_MASK) != JPEG_APP2) return false
    val payloadStart = offset + WORD_SIZE
    if (end - payloadStart < ICC_ID_SIZE) return false
    if (!JPEG_ICC_ID.indices.all { bytes[payloadStart + it] == JPEG_ICC_ID[it] }) return false
    val profileStart = payloadStart + ICC_ID_SIZE + SHORT_SIZE
    if (end - profileStart <= ICC_VERSION_OFFSET) return false
    return (bytes[profileStart + ICC_VERSION_OFFSET].toInt() and BYTE_MASK) >= ICC_V4_MAJOR
}

private fun hasPngIccV4(bytes: ByteArray): Boolean {
    var offset = PNG_SIGNATURE.size
    while (offset + PNG_CHUNK_OVERHEAD <= bytes.size) {
        val length = readUInt32(bytes, offset)
        if (length > bytes.size - offset - PNG_CHUNK_OVERHEAD) return false
        val type = String(bytes, offset + WORD_SIZE, WORD_SIZE, StandardCharsets.US_ASCII)
        if (type == "iCCP") return inflatedIccIsV4(bytes, offset + WORD_SIZE * 2, length)
        offset += PNG_CHUNK_OVERHEAD + length
    }
    return false
}

private fun inflatedIccIsV4(bytes: ByteArray, start: Int, length: Int): Boolean {
    val chunkEnd = start + length
    val nameEnd = (start until chunkEnd).firstOrNull { bytes[it] == 0.toByte() } ?: return false
    if (nameEnd + SHORT_SIZE >= chunkEnd) return false
    val inflater = Inflater()
    return try {
        inflater.setInput(bytes, nameEnd + SHORT_SIZE, chunkEnd - nameEnd - SHORT_SIZE)
        val header = ByteArray(ICC_VERSION_OFFSET * SHORT_SIZE)
        val inflated = inflater.inflate(header)
        inflated > ICC_VERSION_OFFSET &&
            (header[ICC_VERSION_OFFSET].toInt() and BYTE_MASK) >= ICC_V4_MAJOR
    } finally {
        inflater.end()
    }
}

private fun readUInt32(bytes: ByteArray, offset: Int): Int {
    return ((bytes[offset].toInt() and BYTE_MASK) shl SHIFT_24) or
        ((bytes[offset + 1].toInt() and BYTE_MASK) shl SHIFT_16) or
        ((bytes[offset + 2].toInt() and BYTE_MASK) shl SHIFT_8) or
        (bytes[offset + UINT32_BYTE_3].toInt() and BYTE_MASK)
}
