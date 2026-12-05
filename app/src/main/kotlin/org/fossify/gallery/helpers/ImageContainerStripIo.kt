package org.fossify.gallery.helpers

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

internal const val CONTAINER_STREAM_BUFFER_SIZE = 8192
internal const val CONTAINER_BYTE_MASK = 0xFF
internal const val CONTAINER_SHIFT_8 = 8
private const val SHIFT_16 = 16
private const val SHIFT_24 = 24
internal const val CONTAINER_OFFSET_1 = 1
private const val OFFSET_2 = 2
private const val OFFSET_3 = 3

internal fun readUInt16BE(input: InputStream): Int {
    val high = input.read()
    val low = input.read()
    if (high == -1 || low == -1) throw IOException("Unexpected EOF reading 16-bit integer")
    return (high shl CONTAINER_SHIFT_8) or low
}

internal fun readInt32BE(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and CONTAINER_BYTE_MASK) shl SHIFT_24) or
        ((bytes[offset + CONTAINER_OFFSET_1].toInt() and CONTAINER_BYTE_MASK) shl SHIFT_16) or
        ((bytes[offset + OFFSET_2].toInt() and CONTAINER_BYTE_MASK) shl CONTAINER_SHIFT_8) or
        (bytes[offset + OFFSET_3].toInt() and CONTAINER_BYTE_MASK)

internal fun readInt32LE(bytes: ByteArray, offset: Int): Int =
    (bytes[offset].toInt() and CONTAINER_BYTE_MASK) or
        ((bytes[offset + CONTAINER_OFFSET_1].toInt() and CONTAINER_BYTE_MASK) shl CONTAINER_SHIFT_8) or
        ((bytes[offset + OFFSET_2].toInt() and CONTAINER_BYTE_MASK) shl SHIFT_16) or
        ((bytes[offset + OFFSET_3].toInt() and CONTAINER_BYTE_MASK) shl SHIFT_24)

internal fun writeInt32LE(bytes: ByteArray, offset: Int, value: Int) {
    bytes[offset] = (value and CONTAINER_BYTE_MASK).toByte()
    bytes[offset + CONTAINER_OFFSET_1] = ((value ushr CONTAINER_SHIFT_8) and CONTAINER_BYTE_MASK).toByte()
    bytes[offset + OFFSET_2] = ((value ushr SHIFT_16) and CONTAINER_BYTE_MASK).toByte()
    bytes[offset + OFFSET_3] = ((value ushr SHIFT_24) and CONTAINER_BYTE_MASK).toByte()
}

internal fun readExact(
    input: InputStream,
    dest: ByteArray,
    offset: Int = 0,
    length: Int = dest.size
) {
    var remaining = length
    var pos = offset
    while (remaining > 0) {
        val read = input.read(dest, pos, remaining)
        if (read == -1) throw IOException("Unexpected EOF")
        pos += read
        remaining -= read
    }
}

internal fun skipExact(input: InputStream, count: Long) {
    var remaining = count
    val discard = ByteArray(CONTAINER_STREAM_BUFFER_SIZE)
    while (remaining > 0L) {
        val toRead = minOf(remaining, discard.size.toLong()).toInt()
        val read = input.read(discard, 0, toRead)
        if (read == -1) throw IOException("Unexpected EOF while skipping bytes")
        remaining -= read
    }
}

internal fun copyExact(input: InputStream, output: OutputStream, count: Long) {
    var remaining = count
    val buffer = ByteArray(CONTAINER_STREAM_BUFFER_SIZE)
    while (remaining > 0L) {
        val toRead = minOf(remaining, buffer.size.toLong()).toInt()
        val read = input.read(buffer, 0, toRead)
        if (read == -1) throw IOException("Unexpected EOF while copying bytes")
        output.write(buffer, 0, read)
        remaining -= read
    }
}
