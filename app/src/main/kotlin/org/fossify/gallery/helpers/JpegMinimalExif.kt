package org.fossify.gallery.helpers

private val JPEG_EXIF_HEADER = "Exif\u0000\u0000".toByteArray(Charsets.US_ASCII)
private const val TIFF_HEADER_SIZE = 8
private const val TIFF_IFD_COUNT_SIZE = 2
private const val TIFF_IFD_ENTRY_SIZE = 12
private const val TIFF_IFD_ENTRY_TYPE_OFFSET = 2
private const val TIFF_IFD_ENTRY_COUNT_OFFSET = 4
private const val TIFF_IFD_ENTRY_VALUE_OFFSET = 8
private const val TIFF_BYTE_ORDER_LE = 0x49 // 'I'
private const val TIFF_BYTE_ORDER_BE = 0x4D // 'M'
private const val TIFF_MAGIC = 0x002A
private const val TIFF_TAG_ORIENTATION = 0x0112
private const val TIFF_TAG_ORIENTATION_HI = 0x01
private const val TIFF_TAG_ORIENTATION_LO = 0x12
private const val TIFF_TYPE_SHORT = 3
private const val ORIENTATION_MIN_ROTATED = 2
private const val ORIENTATION_MAX = 8
private const val MINIMAL_EXIF_PAYLOAD_SIZE = 32
private const val MINIMAL_EXIF_ORIENTATION_BYTE_OFFSET = 25

internal fun isJpegExifPayload(payload: ByteArray): Boolean =
    startsWithBytes(payload, JPEG_EXIF_HEADER)

/**
 * Extracts a rotated EXIF orientation (`2..8`) from a JPEG `APP1` `Exif\0\0` payload by parsing
 * only IFD0's `0x0112` (Orientation) tag in pure Kotlin. Returns `null` if orientation is normal
 * (`1`), absent, or if the TIFF structure is malformed/truncated.
 */
internal fun parseJpegExifOrientation(payload: ByteArray): Int? {
    val tiffStart = JPEG_EXIF_HEADER.size
    if (!isJpegExifPayload(payload) || payload.size < tiffStart + TIFF_HEADER_SIZE) return null

    val littleEndian = parseTiffByteOrder(payload, tiffStart) ?: return null
    val magic = readUInt16(payload, tiffStart + TIFF_IFD_ENTRY_TYPE_OFFSET, littleEndian)
    if (magic != TIFF_MAGIC) return null

    val ifd0Offset = readInt32(payload, tiffStart + TIFF_IFD_ENTRY_COUNT_OFFSET, littleEndian)
    return findOrientationInIfd0(payload, tiffStart, ifd0Offset, littleEndian)
}

/**
 * Builds a canonical 32-byte `APP1` `Exif\0\0` payload containing ONLY a big-endian TIFF header
 * and a single IFD0 Orientation (`0x0112`) entry with `nextIFD = 0` (zero MakerNotes, zero
 * embedded thumbnail, zero camera/GPS tags).
 */
internal fun buildMinimalExifApp1Payload(orientation: Int): ByteArray {
    require(orientation in ORIENTATION_MIN_ROTATED..ORIENTATION_MAX) {
        "Invalid rotated EXIF orientation: $orientation"
    }
    return (JPEG_EXIF_HEADER + byteArrayOf(
        // Big-endian TIFF header: "MM", magic 0x002A, IFD0 offset 8
        TIFF_BYTE_ORDER_BE.toByte(), TIFF_BYTE_ORDER_BE.toByte(),
        0x00, TIFF_MAGIC.toByte(),
        0x00, 0x00, 0x00, TIFF_HEADER_SIZE.toByte(),
        // IFD0 entry count = 1
        0x00, 0x01,
        // Entry 0: tag 0x0112 (Orientation), type 3 (SHORT), count 1, value = orientation
        TIFF_TAG_ORIENTATION_HI.toByte(), TIFF_TAG_ORIENTATION_LO.toByte(),
        0x00, TIFF_TYPE_SHORT.toByte(),
        0x00, 0x00, 0x00, 0x01,
        0x00, orientation.toByte(), 0x00, 0x00,
        // Next IFD offset = 0 (no IFD1 / no embedded thumbnail)
        0x00, 0x00, 0x00, 0x00
    )).also { bytes ->
        check(
            bytes.size == MINIMAL_EXIF_PAYLOAD_SIZE &&
                bytes[MINIMAL_EXIF_ORIENTATION_BYTE_OFFSET] == orientation.toByte()
        )
    }
}

private fun parseTiffByteOrder(payload: ByteArray, tiffStart: Int): Boolean? {
    val b0 = payload[tiffStart].toInt() and CONTAINER_BYTE_MASK
    val b1 = payload[tiffStart + CONTAINER_OFFSET_1].toInt() and CONTAINER_BYTE_MASK
    return when {
        b0 == TIFF_BYTE_ORDER_LE && b1 == TIFF_BYTE_ORDER_LE -> true
        b0 == TIFF_BYTE_ORDER_BE && b1 == TIFF_BYTE_ORDER_BE -> false
        else -> null
    }
}

private fun findOrientationInIfd0(
    payload: ByteArray,
    tiffStart: Int,
    ifd0Offset: Int,
    littleEndian: Boolean
): Int? {
    if (ifd0Offset < TIFF_HEADER_SIZE) return null
    val ifd0Pos = tiffStart.toLong() + ifd0Offset.toLong()
    if (ifd0Pos + TIFF_IFD_COUNT_SIZE > payload.size) return null

    val entryCount = readUInt16(payload, ifd0Pos.toInt(), littleEndian)
    var entryPos = ifd0Pos + TIFF_IFD_COUNT_SIZE
    repeat(entryCount) {
        if (entryPos + TIFF_IFD_ENTRY_SIZE > payload.size) return null
        val pos = entryPos.toInt()
        val tag = readUInt16(payload, pos, littleEndian)
        if (tag == TIFF_TAG_ORIENTATION) {
            val type = readUInt16(payload, pos + TIFF_IFD_ENTRY_TYPE_OFFSET, littleEndian)
            val count = readInt32(payload, pos + TIFF_IFD_ENTRY_COUNT_OFFSET, littleEndian)
            if (type == TIFF_TYPE_SHORT && count == 1) {
                val value = readUInt16(payload, pos + TIFF_IFD_ENTRY_VALUE_OFFSET, littleEndian)
                return value.takeIf { it in ORIENTATION_MIN_ROTATED..ORIENTATION_MAX }
            }
        }
        entryPos += TIFF_IFD_ENTRY_SIZE
    }
    return null
}

private fun readUInt16(bytes: ByteArray, offset: Int, littleEndian: Boolean): Int {
    val b0 = bytes[offset].toInt() and CONTAINER_BYTE_MASK
    val b1 = bytes[offset + CONTAINER_OFFSET_1].toInt() and CONTAINER_BYTE_MASK
    return if (littleEndian) {
        b0 or (b1 shl CONTAINER_SHIFT_8)
    } else {
        (b0 shl CONTAINER_SHIFT_8) or b1
    }
}

private fun readInt32(bytes: ByteArray, offset: Int, littleEndian: Boolean): Int =
    if (littleEndian) readInt32LE(bytes, offset) else readInt32BE(bytes, offset)
