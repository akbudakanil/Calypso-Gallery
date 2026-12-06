package org.fossify.gallery

import org.fossify.gallery.helpers.ContainerStripMode
import org.fossify.gallery.helpers.ImageContainerMetadataStripper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Verifies minimal orientation-only JPEG `APP1` EXIF rebuilding in [ContainerStripMode.ALL_METADATA]:
 * eliminates 100% of MakerNotes and embedded EXIF thumbnails while preserving rotated orientation
 * (`2..8`) from both big-endian (`MM`) and little-endian (`II`) TIFF headers.
 */
class JpegMinimalExifHardeningTest {

    @Test
    fun jpegAllMetadataWipesMakerNotesAndThumbnailWhilePreservingRotatedOrientation() {
        val scanAndEoi = byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x00, 0x06, 9, 8, 0xFF.toByte(), 0xD9.toByte())
        val app2Icc = jpegSegment(0xE2, "ICC_PROFILE_KEEP".toByteArray())
        val app14Adobe = jpegSegment(0xEE, "Adobe_KEEP".toByteArray())

        for (littleEndian in listOf(false, true)) {
            val exifWithSecrets = buildExifPayload(
                littleEndian = littleEndian,
                orientation = 6,
                makerNotes = "SECRET_CAMERA_MAKERNOTE_SERIAL_999".toByteArray(),
                embeddedThumbnail = "EMBEDDED_EXIF_THUMBNAIL_BYTES".toByteArray()
            )
            val input = ByteArrayOutputStream().apply {
                write(0xFF)
                write(0xD8)
                write(jpegSegment(0xE1, exifWithSecrets))
                write(app2Icc)
                write(app14Adobe)
                write(scanAndEoi)
            }.toByteArray()

            // ALL_METADATA: MakerNotes & thumbnail 100% gone; Orientation=6 preserved in minimal APP1 EXIF
            val allOut = ByteArrayOutputStream()
            ImageContainerMetadataStripper.copyStripped(
                ByteArrayInputStream(input),
                allOut,
                "jpg",
                ContainerStripMode.ALL_METADATA
            )
            val allBytes = allOut.toByteArray()
            val allStr = String(allBytes, Charsets.ISO_8859_1)
            assertFalse("MakerNotes must be wiped (LE=$littleEndian)", allStr.contains("SECRET_CAMERA_MAKERNOTE"))
            assertFalse("Thumbnail must be wiped (LE=$littleEndian)", allStr.contains("EMBEDDED_EXIF_THUMBNAIL"))
            assertTrue("ICC must be preserved", allStr.contains("ICC_PROFILE_KEEP"))
            assertTrue("Adobe APP14 must be preserved", allStr.contains("Adobe_KEEP"))

            val minimalExif = extractFirstApp1ExifPayload(allBytes)
            assertTrue("Minimal APP1 EXIF must be emitted for Orientation=6", minimalExif != null)
            assertEquals(32, minimalExif!!.size)
            assertEquals(6, minimalExif[25].toInt() and 0xFF)

            // LOCATION_ONLY_XMP: APP1 EXIF preserved untouched for Pass 2 ExifInterface GPS-only stripping
            val locOut = ByteArrayOutputStream()
            ImageContainerMetadataStripper.copyStripped(
                ByteArrayInputStream(input),
                locOut,
                "jpg",
                ContainerStripMode.LOCATION_ONLY_XMP
            )
            val locStr = String(locOut.toByteArray(), Charsets.ISO_8859_1)
            assertTrue(
                "LOCATION_ONLY_XMP must keep APP1 EXIF intact for Pass 2 (LE=$littleEndian)",
                locStr.contains("SECRET_CAMERA_MAKERNOTE")
            )
        }
    }

    @Test
    fun jpegAllMetadataOmitsApp1ExifCompletelyWhenOrientationIsNormal() {
        val exifNormal = buildExifPayload(
            littleEndian = true,
            orientation = 1,
            makerNotes = "MAKERNOTE_NORMAL_ORIENT".toByteArray(),
            embeddedThumbnail = "THUMB_NORMAL_ORIENT".toByteArray()
        )
        val scanAndEoi = byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x00, 0x06, 9, 8, 0xFF.toByte(), 0xD9.toByte())
        val input = ByteArrayOutputStream().apply {
            write(0xFF)
            write(0xD8)
            write(jpegSegment(0xE1, exifNormal))
            write(scanAndEoi)
        }.toByteArray()

        val out = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(input),
            out,
            "jpg",
            ContainerStripMode.ALL_METADATA
        )
        val bytes = out.toByteArray()
        val str = String(bytes, Charsets.ISO_8859_1)
        assertFalse(str.contains("Exif\u0000\u0000"))
        assertFalse(str.contains("MAKERNOTE_NORMAL_ORIENT"))
        assertFalse(str.contains("THUMB_NORMAL_ORIENT"))
        assertEquals(null, extractFirstApp1ExifPayload(bytes))
    }

    private fun buildExifPayload(
        littleEndian: Boolean,
        orientation: Int,
        makerNotes: ByteArray,
        embeddedThumbnail: ByteArray
    ): ByteArray {
        fun u16(v: Int): ByteArray = if (littleEndian) {
            byteArrayOf((v and 0xFF).toByte(), ((v ushr 8) and 0xFF).toByte())
        } else {
            byteArrayOf(((v ushr 8) and 0xFF).toByte(), (v and 0xFF).toByte())
        }

        fun u32(v: Int): ByteArray = if (littleEndian) {
            byteArrayOf(
                (v and 0xFF).toByte(),
                ((v ushr 8) and 0xFF).toByte(),
                ((v ushr 16) and 0xFF).toByte(),
                ((v ushr 24) and 0xFF).toByte()
            )
        } else {
            byteArrayOf(
                ((v ushr 24) and 0xFF).toByte(),
                ((v ushr 16) and 0xFF).toByte(),
                ((v ushr 8) and 0xFF).toByte(),
                (v and 0xFF).toByte()
            )
        }

        return ByteArrayOutputStream().apply {
            write("Exif\u0000\u0000".toByteArray(Charsets.US_ASCII))
            write(if (littleEndian) byteArrayOf(0x49, 0x49) else byteArrayOf(0x4D, 0x4D))
            write(u16(0x002A))
            write(u32(8)) // IFD0 offset
            write(u16(2)) // 2 IFD0 entries: Make (0x010F) + Orientation (0x0112)
            write(u16(0x010F))
            write(u16(2)) // ASCII
            write(u32(4))
            write("CAM\u0000".toByteArray(Charsets.US_ASCII))
            write(u16(0x0112))
            write(u16(3)) // SHORT
            write(u32(1))
            write(u16(orientation))
            write(byteArrayOf(0, 0))
            write(u32(0)) // next IFD offset
            write(makerNotes)
            write(embeddedThumbnail)
        }.toByteArray()
    }

    private fun extractFirstApp1ExifPayload(jpeg: ByteArray): ByteArray? {
        var pos = 2 // skip SOI
        while (pos + 4 <= jpeg.size) {
            if ((jpeg[pos].toInt() and 0xFF) != 0xFF) return null
            val marker = jpeg[pos + 1].toInt() and 0xFF
            if (marker == 0xDA || marker == 0xD9) return null
            val segLen = ((jpeg[pos + 2].toInt() and 0xFF) shl 8) or (jpeg[pos + 3].toInt() and 0xFF)
            val payloadStart = pos + 4
            val payloadEnd = pos + 2 + segLen
            if (marker == 0xE1 && payloadEnd <= jpeg.size) {
                val payload = jpeg.copyOfRange(payloadStart, payloadEnd)
                if (String(payload, 0, minOf(6, payload.size), Charsets.ISO_8859_1) == "Exif\u0000\u0000") {
                    return payload
                }
            }
            pos = payloadEnd
        }
        return null
    }

    private fun jpegSegment(marker: Int, payload: ByteArray): ByteArray {
        val length = payload.size + 2
        return ByteArrayOutputStream().apply {
            write(0xFF)
            write(marker)
            write((length ushr 8) and 0xFF)
            write(length and 0xFF)
            write(payload)
        }.toByteArray()
    }
}
