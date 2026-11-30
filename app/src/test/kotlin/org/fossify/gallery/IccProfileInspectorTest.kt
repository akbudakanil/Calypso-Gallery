package org.fossify.gallery

import org.fossify.gallery.helpers.media.IccProfileInspector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.DeflaterOutputStream

class IccProfileInspectorTest {

    @Test
    fun detectsIccV4InJpegApp2Segment() {
        assertTrue(IccProfileInspector.hasIccV4Profile(jpegWithIccVersion(4)))
        assertFalse(IccProfileInspector.hasIccV4Profile(jpegWithIccVersion(2)))
        assertFalse(IccProfileInspector.hasIccV4Profile(byteArrayOf(0xFF.toByte(), 0xD9.toByte())))
    }

    @Test
    fun detectsIccV4InPngICCPChunk() {
        assertTrue(IccProfileInspector.hasIccV4Profile(pngWithIccVersion(4)))
        assertFalse(IccProfileInspector.hasIccV4Profile(pngWithIccVersion(2)))
    }

    private fun iccHeader(version: Int): ByteArray {
        val header = ByteArray(16)
        header[8] = version.toByte()
        return header
    }

    private fun jpegWithIccVersion(version: Int): ByteArray {
        val id = "ICC_PROFILE\u0000".toByteArray(StandardCharsets.US_ASCII)
        val profile = iccHeader(version)
        val payloadLength = 2 + id.size + 2 + profile.size
        val segment = ByteArray(2 + payloadLength)
        segment[0] = 0xFF.toByte()
        segment[1] = 0xE2.toByte()
        segment[2] = (payloadLength shr 8).toByte()
        segment[3] = payloadLength.toByte()
        id.copyInto(segment, 4)
        segment[4 + id.size] = 1
        segment[5 + id.size] = 1
        profile.copyInto(segment, 6 + id.size)
        return byteArrayOf(0xFF.toByte(), 0xD8.toByte()) + segment + byteArrayOf(0xFF.toByte(), 0xD9.toByte())
    }

    private fun pngWithIccVersion(version: Int): ByteArray {
        val buffer = ByteArrayOutputStream()
        DeflaterOutputStream(buffer).use { it.write(iccHeader(version)) }
        val compressed = buffer.toByteArray()

        val name = byteArrayOf(0x69, 0x43, 0x43, 0x00) // "iCC\0"
        val data = name + byteArrayOf(0) + compressed
        val chunk = ByteArray(12 + data.size)
        chunk[0] = (data.size shr 24).toByte()
        chunk[1] = (data.size shr 16).toByte()
        chunk[2] = (data.size shr 8).toByte()
        chunk[3] = data.size.toByte()
        "iCCP".toByteArray(StandardCharsets.US_ASCII).copyInto(chunk, 4)
        data.copyInto(chunk, 8)
        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        return signature + chunk
    }

}
