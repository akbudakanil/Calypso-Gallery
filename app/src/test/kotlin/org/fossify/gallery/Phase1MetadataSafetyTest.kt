package org.fossify.gallery

import android.content.Context
import android.content.ContextWrapper
import org.fossify.gallery.helpers.ContainerStripMode
import org.fossify.gallery.helpers.ImageContainerMetadataStripper
import org.fossify.gallery.helpers.InPlaceMetadataSanitizer
import org.fossify.gallery.helpers.MediaMetadataSanitizer
import org.fossify.gallery.helpers.MetadataRemovalScope
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.util.zip.Deflater

/**
 * Safety & adversarial edge-case tests for ADR 0013 Phase 1 metadata sanitization.
 * Exercises compressed/corrupt PNG iTXt XMP, animated WebP flag integrity, multi-APP1 JPEG
 * segments (EXIF + XMP + Extended XMP + APP14), and fail-closed rejection of truncated inputs.
 */
class Phase1MetadataSafetyTest {

    @Test
    fun pngCompressedItxtXmpWithGpsIsDroppedAndWithoutGpsIsPreserved() {
        val gpsXmp = "<x:xmpmeta><rdf:Description exif:GPSLatitude=\"37,46.5N\"/></x:xmpmeta>"
        val benignXmp = "<x:xmpmeta><rdf:Description xmp:Rating=\"5\"/></x:xmpmeta>"

        val inputWithGps = buildPng(
            pngItxtChunk("XML:com.adobe.xmp", compressed = true, payload = deflate(gpsXmp.toByteArray()))
        )
        val outGps = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(inputWithGps),
            outGps,
            "png",
            ContainerStripMode.LOCATION_ONLY_XMP
        )
        assertFalse(
            "Compressed PNG iTXt XMP containing GPS must be dropped",
            String(outGps.toByteArray(), Charsets.ISO_8859_1).contains("XML:com.adobe.xmp")
        )

        val inputBenign = buildPng(
            pngItxtChunk("XML:com.adobe.xmp", compressed = true, payload = deflate(benignXmp.toByteArray()))
        )
        val outBenign = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(inputBenign),
            outBenign,
            "png",
            ContainerStripMode.LOCATION_ONLY_XMP
        )
        assertTrue(
            "Compressed PNG iTXt XMP without GPS must be preserved in LOCATION_ONLY_XMP",
            String(outBenign.toByteArray(), Charsets.ISO_8859_1).contains("XML:com.adobe.xmp")
        )
    }

    @Test
    fun pngCorruptCompressedItxtXmpFailsClosedByDroppingChunk() {
        val corruptDeflate = byteArrayOf(0x78, 0x01, 0xFF.toByte(), 0xFE.toByte(), 0x00)
        val input = buildPng(
            pngItxtChunk("XML:com.adobe.xmp", compressed = true, payload = corruptDeflate)
        )
        val out = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(input),
            out,
            "png",
            ContainerStripMode.LOCATION_ONLY_XMP
        )
        assertFalse(
            "Unreadable compressed PNG iTXt XMP must be dropped (fail-closed)",
            String(out.toByteArray(), Charsets.ISO_8859_1).contains("XML:com.adobe.xmp")
        )
    }

    @Test
    fun animatedWebpPreservesAnimAnmfIccpAndUpdatesOnlyIntendedVp8xFlags() {
        // VP8X flags: ICCP(0x20) | ALPHA(0x10) | EXIF(0x08) | XMP(0x04) | ANIM(0x02) = 0x3E
        val vp8xPayload = ByteArray(10).apply { this[0] = 0x3E }
        val input = buildWebp(
            riffChunk("VP8X", vp8xPayload),
            riffChunk("ICCP", "ICC_BYTES".toByteArray()),
            riffChunk("ANIM", byteArrayOf(0, 0, 0, 0, 0, 0)),
            riffChunk("ANMF", byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)),
            riffChunk("EXIF", "EXIF_DATA".toByteArray()),
            riffChunk("XMP ", "<xmp>exif:GPSLongitude=\"122,25W\"</xmp>".toByteArray())
        )

        val locOut = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(input),
            locOut,
            "webp",
            ContainerStripMode.LOCATION_ONLY_XMP
        )
        val locBytes = locOut.toByteArray()
        val locStr = String(locBytes, Charsets.ISO_8859_1)
        assertTrue(locStr.contains("ANIM"))
        assertTrue(locStr.contains("ANMF"))
        assertTrue(locStr.contains("ICCP"))
        assertTrue(locStr.contains("EXIF_DATA"))
        assertFalse(locStr.contains("GPSLongitude"))
        // 0x3E minus XMP(0x04) = 0x3A
        assertEquals(0x3A, locBytes[20].toInt() and 0xFF)
        assertEquals(locBytes.size - 8, readInt32LE(locBytes, 4))

        val allOut = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(input),
            allOut,
            "webp",
            ContainerStripMode.ALL_METADATA
        )
        val allBytes = allOut.toByteArray()
        val allStr = String(allBytes, Charsets.ISO_8859_1)
        assertTrue(allStr.contains("ANIM"))
        assertTrue(allStr.contains("ANMF"))
        assertTrue(allStr.contains("ICCP"))
        assertFalse(allStr.contains("EXIF_DATA"))
        assertFalse(allStr.contains("GPSLongitude"))
        // 0x3E minus EXIF(0x08) and XMP(0x04) = 0x32
        assertEquals(0x32, allBytes[20].toInt() and 0xFF)
        assertEquals(allBytes.size - 8, readInt32LE(allBytes, 4))
    }

    @Test
    fun jpegMultiApp1PreservesExifAndApp14WhileDroppingOnlyGpsXmpInLocationMode() {
        val exifApp1 = jpegSegment(0xE1, "Exif\u0000\u0000TIFF_BODY".toByteArray())
        val benignXmp = jpegSegment(
            0xE1,
            "http://ns.adobe.com/xap/1.0/\u0000<xmp>Rating=4</xmp>".toByteArray()
        )
        val gpsExtXmp = jpegSegment(
            0xE1,
            "http://ns.adobe.com/xmp/extension/\u0000<xmp>GPSCoordinates=1,2</xmp>".toByteArray()
        )
        val app12Ducky = jpegSegment(0xEC, "Ducky_SECRET".toByteArray())
        val app14Adobe = jpegSegment(0xEE, "Adobe_CMYK_TRANSFORM".toByteArray())
        val scanAndEoi = byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x00, 0x06, 9, 8, 0xFF.toByte(), 0xD9.toByte())

        val input = ByteArrayOutputStream().apply {
            write(0xFF)
            write(0xD8)
            write(exifApp1)
            write(benignXmp)
            write(gpsExtXmp)
            write(app12Ducky)
            write(app14Adobe)
            write(scanAndEoi)
        }.toByteArray()

        val locOut = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(input),
            locOut,
            "jpeg",
            ContainerStripMode.LOCATION_ONLY_XMP
        )
        val locStr = String(locOut.toByteArray(), Charsets.ISO_8859_1)
        assertTrue(locStr.contains("TIFF_BODY"))
        assertTrue(locStr.contains("Rating=4"))
        assertFalse(locStr.contains("GPSCoordinates=1,2"))
        assertTrue(locStr.contains("Ducky_SECRET"))
        assertTrue(locStr.contains("Adobe_CMYK_TRANSFORM"))

        val allOut = ByteArrayOutputStream()
        ImageContainerMetadataStripper.copyStripped(
            ByteArrayInputStream(input),
            allOut,
            "jpeg",
            ContainerStripMode.ALL_METADATA
        )
        val allStr = String(allOut.toByteArray(), Charsets.ISO_8859_1)
        assertFalse(allStr.contains("TIFF_BODY"))
        assertFalse(allStr.contains("Rating=4"))
        assertFalse(allStr.contains("GPSCoordinates=1,2"))
        assertFalse(allStr.contains("Ducky_SECRET"))
        assertTrue(allStr.contains("Adobe_CMYK_TRANSFORM"))
    }

    @Test
    fun malformedOrTruncatedContainersFailClosedWithIOException() {
        val truncatedJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE1.toByte(), 0x00, 0x20, 1, 2)
        assertThrowsIOException {
            ImageContainerMetadataStripper.copyStripped(
                ByteArrayInputStream(truncatedJpeg),
                ByteArrayOutputStream(),
                "jpg",
                ContainerStripMode.ALL_METADATA
            )
        }

        val badPng = byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07)
        assertThrowsIOException {
            ImageContainerMetadataStripper.copyStripped(
                ByteArrayInputStream(badPng),
                ByteArrayOutputStream(),
                "png",
                ContainerStripMode.LOCATION_ONLY_XMP
            )
        }

        val truncatedWebp =
            "RIFF\u0020\u0000\u0000\u0000WEBPVP8 \u0010\u0000\u0000\u0000abc"
                .toByteArray(Charsets.ISO_8859_1)
        assertThrowsIOException {
            ImageContainerMetadataStripper.copyStripped(
                ByteArrayInputStream(truncatedWebp),
                ByteArrayOutputStream(),
                "webp",
                ContainerStripMode.ALL_METADATA
            )
        }
    }

    @Test
    fun sanitizeToFileRejectsUnsupportedExtensionWithoutModifyingSource() {
        val src = File.createTempFile("calypso_unsup_", ".gif")
        val dst = File.createTempFile("calypso_unsup_out_", ".gif")
        try {
            val original = "GIF89a_original".toByteArray()
            src.writeBytes(original)
            dst.delete()

            assertThrowsIOException {
                MediaMetadataSanitizer.sanitizeToFile(src, dst, MetadataRemovalScope.ALL_METADATA)
            }
            assertEquals(String(original), String(src.readBytes()))
            assertFalse(dst.exists())
        } finally {
            src.delete()
            dst.delete()
        }
    }

    @Test
    fun directFilesystemAtomicReplaceSwapsContentAndCleansSiblingTemp() {
        val workDir = Files.createTempDirectory("calypso_r1_atomic_").toFile()
        val stagingDir = File(workDir, "staging").apply { mkdirs() }
        try {
            val originalBytes = "ORIGINAL_JPEG_CONTENT_0123456789".toByteArray()
            val sanitizedBytes = "SANITIZED_JPEG_CONTENT".toByteArray()
            val source = File(workDir, "photo.jpg").apply { writeBytes(originalBytes) }
            val staged = File(stagingDir, "staged.jpg").apply { writeBytes(sanitizedBytes) }

            val replaced = InPlaceMetadataSanitizer.replaceDirectFilesystem(source, staged, stagingDir)
            assertTrue("Atomic direct-FS replace should succeed", replaced)
            assertArrayEquals(sanitizedBytes, source.readBytes())
            val leftovers = workDir.listFiles()?.filter { it.name.startsWith(".calypso_meta_tmp_") }.orEmpty()
            assertTrue("No sibling temp files should remain", leftovers.isEmpty())
        } finally {
            workDir.deleteRecursively()
        }
    }

    @Test
    fun directFilesystemFallbackSucceedsAndRestoresOriginalOnWriteFailure() {
        val workDir = Files.createTempDirectory("calypso_r1_fallback_").toFile()
        val stagingDir = File(workDir, "staging").apply { mkdirs() }
        try {
            val originalBytes = ByteArray(16 * 1024) { index -> (index and 0xFF).toByte() }
            val sanitizedBytes = "CLEAN_OUTPUT_BYTES_XYZ".toByteArray()
            val source = File(workDir, "photo.jpg").apply { writeBytes(originalBytes) }
            val staged = File(stagingDir, "staged.jpg").apply { writeBytes(sanitizedBytes) }

            val failedResult = InPlaceMetadataSanitizer.replaceDirectFilesystem(
                source = source,
                stagedFile = staged,
                stagingDir = stagingDir,
                allowAtomicRename = false,
                overwriteAction = { _, dst ->
                    FileOutputStream(dst, false).use { out ->
                        out.write("PARTIAL_CORRUPT".toByteArray())
                    }
                    throw IOException("Simulated mid-write I/O error")
                }
            )
            assertFalse("Failed fallback overwrite must return false", failedResult)
            assertArrayEquals(
                "Original file must be restored byte-for-byte from backup on write failure",
                originalBytes,
                source.readBytes()
            )
            val leftoverBackups = stagingDir.listFiles()
                ?.filter { it.name.startsWith(".calypso_meta_bak_") }
                .orEmpty()
            assertTrue("Backup file must be deleted in finally", leftoverBackups.isEmpty())

            val okResult = InPlaceMetadataSanitizer.replaceDirectFilesystem(
                source = source,
                stagedFile = staged,
                stagingDir = stagingDir,
                allowAtomicRename = false
            )
            assertTrue("Fallback overwrite should succeed when I/O succeeds", okResult)
            assertArrayEquals(sanitizedBytes, source.readBytes())
            val backupsAfterOk = stagingDir.listFiles()
                ?.filter { it.name.startsWith(".calypso_meta_bak_") }
                .orEmpty()
            assertTrue("Backup file must be deleted after successful fallback", backupsAfterOk.isEmpty())
        } finally {
            workDir.deleteRecursively()
        }
    }

    @Test
    fun webpCopyStrippedFileMatchesCopyStrippedByteForByteOnStaticAndAnimatedWebp() {
        val staticWithGps = buildWebp(
            riffChunk("VP8X", ByteArray(10).apply { this[0] = 0x0C }),
            riffChunk("VP8 ", ByteArray(32 * 1024) { (it and 0xFF).toByte() }),
            riffChunk("EXIF", "EXIF_STATIC".toByteArray()),
            riffChunk("XMP ", "<xmp>exif:GPSLatitude=\"10,20N\"</xmp>".toByteArray())
        )
        val staticBenignXmp = buildWebp(
            riffChunk("VP8X", ByteArray(10).apply { this[0] = 0x0C }),
            riffChunk("VP8 ", byteArrayOf(10, 20, 30, 40, 50)),
            riffChunk("EXIF", "EXIF_STATIC".toByteArray()),
            riffChunk("XMP ", "<xmp>xmp:Rating=\"5\"</xmp>".toByteArray())
        )
        val animated = buildWebp(
            riffChunk("VP8X", ByteArray(10).apply { this[0] = 0x3E }),
            riffChunk("ICCP", "ICC_PROFILE_BYTES".toByteArray()),
            riffChunk("ANIM", byteArrayOf(0, 0, 0, 0, 0, 0)),
            riffChunk("ANMF", ByteArray(24 * 1024) { ((it * 7) and 0xFF).toByte() }),
            riffChunk("EXIF", "EXIF_ANIM".toByteArray()),
            riffChunk("XMP ", "<xmp>exif:GPSLongitude=\"122,25W\"</xmp>".toByteArray())
        )

        val cases = listOf(staticWithGps, staticBenignXmp, animated)
        val modes = listOf(ContainerStripMode.ALL_METADATA, ContainerStripMode.LOCATION_ONLY_XMP)
        val tmpFile = File.createTempFile("calypso_r2_webp_", ".webp")
        try {
            for (input in cases) {
                tmpFile.writeBytes(input)
                for (mode in modes) {
                    val streamOut = ByteArrayOutputStream()
                    ImageContainerMetadataStripper.copyStripped(
                        ByteArrayInputStream(input),
                        streamOut,
                        "webp",
                        mode
                    )
                    val fileOut = ByteArrayOutputStream()
                    ImageContainerMetadataStripper.copyStrippedFile(
                        tmpFile,
                        fileOut,
                        "webp",
                        mode
                    )
                    assertArrayEquals(
                        "Two-pass copyStrippedFile must match copyStripped byte-for-byte ($mode)",
                        streamOut.toByteArray(),
                        fileOut.toByteArray()
                    )
                }
            }
        } finally {
            tmpFile.delete()
        }
    }

    @Test
    fun utf16XmpWithGpsIsDroppedAndBenignPreservedAcrossJpegPngAndWebp() {
        val gpsXml = "<x:xmpmeta><rdf:Description exif:GPSLatitude=\"37,46.5N\"/></x:xmpmeta>"
        val benignXml = "<x:xmpmeta><rdf:Description xmp:Rating=\"5\"/></x:xmpmeta>"
        val bomBe = byteArrayOf(0xFE.toByte(), 0xFF.toByte())
        val bomLe = byteArrayOf(0xFF.toByte(), 0xFE.toByte())
        val encodings = listOf(
            "UTF-16BE+BOM" to { s: String -> bomBe + s.toByteArray(Charsets.UTF_16BE) },
            "UTF-16BE" to { s: String -> s.toByteArray(Charsets.UTF_16BE) },
            "UTF-16LE+BOM" to { s: String -> bomLe + s.toByteArray(Charsets.UTF_16LE) },
            "UTF-16LE" to { s: String -> s.toByteArray(Charsets.UTF_16LE) }
        )

        val tmpWebp = File.createTempFile("calypso_r3_utf16_", ".webp")
        try {
            for ((label, encode) in encodings) {
                val gpsBytes = encode(gpsXml)
                val benignBytes = encode(benignXml)

                // JPEG APP1 XMP
                val jpegWithGps = buildJpegWithApp1Xmp(gpsBytes)
                val jpegGpsOut = ByteArrayOutputStream()
                ImageContainerMetadataStripper.copyStripped(
                    ByteArrayInputStream(jpegWithGps),
                    jpegGpsOut,
                    "jpg",
                    ContainerStripMode.LOCATION_ONLY_XMP
                )
                assertFalse(
                    "JPEG $label GPS XMP must be dropped",
                    String(jpegGpsOut.toByteArray(), Charsets.ISO_8859_1).contains("http://ns.adobe.com/xap/1.0/")
                )

                val jpegBenign = buildJpegWithApp1Xmp(benignBytes)
                val jpegBenignOut = ByteArrayOutputStream()
                ImageContainerMetadataStripper.copyStripped(
                    ByteArrayInputStream(jpegBenign),
                    jpegBenignOut,
                    "jpg",
                    ContainerStripMode.LOCATION_ONLY_XMP
                )
                assertTrue(
                    "JPEG $label benign XMP must be preserved",
                    String(jpegBenignOut.toByteArray(), Charsets.ISO_8859_1).contains("http://ns.adobe.com/xap/1.0/")
                )

                // PNG iTXt XMP
                val pngWithGps = buildPng(pngItxtChunk("XML:com.adobe.xmp", compressed = false, payload = gpsBytes))
                val pngGpsOut = ByteArrayOutputStream()
                ImageContainerMetadataStripper.copyStripped(
                    ByteArrayInputStream(pngWithGps),
                    pngGpsOut,
                    "png",
                    ContainerStripMode.LOCATION_ONLY_XMP
                )
                assertFalse(
                    "PNG $label GPS XMP must be dropped",
                    String(pngGpsOut.toByteArray(), Charsets.ISO_8859_1).contains("XML:com.adobe.xmp")
                )

                val pngBenign = buildPng(pngItxtChunk("XML:com.adobe.xmp", compressed = false, payload = benignBytes))
                val pngBenignOut = ByteArrayOutputStream()
                ImageContainerMetadataStripper.copyStripped(
                    ByteArrayInputStream(pngBenign),
                    pngBenignOut,
                    "png",
                    ContainerStripMode.LOCATION_ONLY_XMP
                )
                assertTrue(
                    "PNG $label benign XMP must be preserved",
                    String(pngBenignOut.toByteArray(), Charsets.ISO_8859_1).contains("XML:com.adobe.xmp")
                )

                // WebP XMP (both stream and two-pass file)
                val webpWithGps = buildWebp(
                    riffChunk("VP8X", ByteArray(10).apply { this[0] = 0x04 }),
                    riffChunk("VP8 ", byteArrayOf(1, 2, 3, 4)),
                    riffChunk("XMP ", gpsBytes)
                )
                tmpWebp.writeBytes(webpWithGps)
                val webpGpsOut = ByteArrayOutputStream()
                ImageContainerMetadataStripper.copyStrippedFile(
                    tmpWebp,
                    webpGpsOut,
                    "webp",
                    ContainerStripMode.LOCATION_ONLY_XMP
                )
                val webpGpsBytes = webpGpsOut.toByteArray()
                assertFalse(
                    "WebP $label GPS XMP must be dropped",
                    String(webpGpsBytes, Charsets.ISO_8859_1).contains("XMP ")
                )
                assertEquals("WebP $label VP8X XMP flag must be cleared", 0x00, webpGpsBytes[20].toInt() and 0xFF)

                val webpBenign = buildWebp(
                    riffChunk("VP8X", ByteArray(10).apply { this[0] = 0x04 }),
                    riffChunk("VP8 ", byteArrayOf(1, 2, 3, 4)),
                    riffChunk("XMP ", benignBytes)
                )
                tmpWebp.writeBytes(webpBenign)
                val webpBenignOut = ByteArrayOutputStream()
                ImageContainerMetadataStripper.copyStrippedFile(
                    tmpWebp,
                    webpBenignOut,
                    "webp",
                    ContainerStripMode.LOCATION_ONLY_XMP
                )
                val webpBenignBytes = webpBenignOut.toByteArray()
                assertTrue(
                    "WebP $label benign XMP must be preserved",
                    String(webpBenignBytes, Charsets.ISO_8859_1).contains("XMP ")
                )
                assertEquals("WebP $label VP8X XMP flag must stay set", 0x04, webpBenignBytes[20].toInt() and 0xFF)
            }
        } finally {
            tmpWebp.delete()
        }
    }

    @Test
    fun inPlaceSanitizerClearTempRemovesLeftoverStagingFiles() {
        val cacheRoot = Files.createTempDirectory("calypso_r5_cache_").toFile()
        try {
            val stagingDir = File(cacheRoot, "metadata_sanitize_tmp").apply { mkdirs() }
            val leftoverStaged = File(stagingDir, "orphaned.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val leftoverBackup = File(stagingDir, ".calypso_meta_bak_123").apply { writeBytes(byteArrayOf(4, 5)) }
            val unrelatedFile = File(cacheRoot, "keep_me.txt").apply { writeBytes("ok".toByteArray()) }

            val fakeContext: Context = object : ContextWrapper(null) {
                override fun getCacheDir(): File = cacheRoot
            }

            InPlaceMetadataSanitizer.clearTemp(fakeContext)

            assertFalse("Leftover staged file must be removed", leftoverStaged.exists())
            assertFalse("Leftover backup file must be removed", leftoverBackup.exists())
            assertFalse("Staging directory must be removed", stagingDir.exists())
            assertTrue("Unrelated cache files must not be touched", unrelatedFile.exists())
        } finally {
            cacheRoot.deleteRecursively()
        }
    }

    private fun buildJpegWithApp1Xmp(xmpPacket: ByteArray): ByteArray {
        val xmpPrefix = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.US_ASCII)
        val app1 = jpegSegment(0xE1, xmpPrefix + xmpPacket)
        val scanAndEoi = byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x00, 0x06, 9, 8, 0xFF.toByte(), 0xD9.toByte())
        return ByteArrayOutputStream().apply {
            write(0xFF)
            write(0xD8)
            write(app1)
            write(scanAndEoi)
        }.toByteArray()
    }

    private fun assertThrowsIOException(block: () -> Unit) {
        try {
            block()
            fail("Expected IOException")
        } catch (_: IOException) {
            // Expected fail-closed behavior
        }
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            out.write(buf, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun buildPng(extraChunk: ByteArray): ByteArray {
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val ihdr = pngChunk("IHDR", byteArrayOf(0, 0, 0, 1, 0, 0, 0, 1, 8, 2, 0, 0, 0))
        val idat = pngChunk("IDAT", byteArrayOf(1, 2, 3, 4))
        val iend = pngChunk("IEND", byteArrayOf())
        return ByteArrayOutputStream().apply {
            write(signature)
            write(ihdr)
            write(extraChunk)
            write(idat)
            write(iend)
        }.toByteArray()
    }

    private fun pngItxtChunk(keyword: String, compressed: Boolean, payload: ByteArray): ByteArray {
        val data = ByteArrayOutputStream().apply {
            write(keyword.toByteArray(Charsets.US_ASCII))
            write(0) // null terminator after keyword
            write(if (compressed) 1 else 0) // compression flag
            write(0) // compression method (zlib)
            write(0) // empty language tag + null
            write(0) // empty translated keyword + null
            write(payload)
        }.toByteArray()
        return pngChunk("iTXt", data)
    }

    private fun pngChunk(type: String, payload: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        write((payload.size ushr 24) and 0xFF)
        write((payload.size ushr 16) and 0xFF)
        write((payload.size ushr 8) and 0xFF)
        write(payload.size and 0xFF)
        write(type.toByteArray(Charsets.US_ASCII))
        write(payload)
        write(byteArrayOf(0, 0, 0, 0)) // dummy CRC
    }.toByteArray()

    private fun buildWebp(vararg chunks: ByteArray): ByteArray {
        val body = ByteArrayOutputStream().apply {
            chunks.forEach { write(it) }
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write("RIFF".toByteArray(Charsets.US_ASCII))
            write(int32LE(4 + body.size))
            write("WEBP".toByteArray(Charsets.US_ASCII))
            write(body)
        }.toByteArray()
    }

    private fun riffChunk(fourCc: String, payload: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        write(fourCc.toByteArray(Charsets.US_ASCII))
        write(int32LE(payload.size))
        write(payload)
        if ((payload.size and 1) == 1) write(0)
    }.toByteArray()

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

    private fun int32LE(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value ushr 8) and 0xFF).toByte(),
        ((value ushr 16) and 0xFF).toByte(),
        ((value ushr 24) and 0xFF).toByte()
    )

    private fun readInt32LE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
}
