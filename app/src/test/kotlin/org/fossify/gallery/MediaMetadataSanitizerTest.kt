package org.fossify.gallery

import org.fossify.gallery.extensions.AllNonDimensionExifAttributes
import org.fossify.gallery.helpers.ContainerStripMode
import org.fossify.gallery.helpers.InPlaceMetadataSanitizer
import org.fossify.gallery.helpers.MediaMetadataSanitizer
import org.fossify.gallery.helpers.MetadataRemovalScope
import org.fossify.gallery.helpers.media.IsolatedMetadataCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MediaMetadataSanitizerTest {

    @Test
    fun formatAllowlistsMatchCanonicalSixExtensions() {
        listOf("/a/photo.jpg", "/a/photo.JPEG", "/a/img.png", "/a/anim.WebP").forEach { path ->
            assertTrue("Expected supported image: $path", MediaMetadataSanitizer.isSupportedImage(path))
            assertFalse(MediaMetadataSanitizer.isSupportedVideo(path))
            assertTrue(MediaMetadataSanitizer.isSupportedMedia(path))
        }
        listOf("/a/clip.mp4", "/a/clip.MOV").forEach { path ->
            assertTrue("Expected supported video: $path", MediaMetadataSanitizer.isSupportedVideo(path))
            assertFalse(MediaMetadataSanitizer.isSupportedImage(path))
            assertTrue(MediaMetadataSanitizer.isSupportedMedia(path))
        }
        listOf(
            "/a/photo.heic",
            "/a/photo.gif",
            "/a/photo.dng",
            "/a/video.mkv",
            "content://media/external/images/media/42",
            "file:///sdcard/photo.jpg",
            "/a/no_extension"
        ).forEach { path ->
            assertFalse("Expected unsupported: $path", MediaMetadataSanitizer.isSupportedMedia(path))
        }
    }

    @Test
    fun needsExifPassSkipsWebpInAllMetadataModeOnly() {
        assertFalse(MediaMetadataSanitizer.needsExifPass("webp", MetadataRemovalScope.ALL_METADATA))
        assertFalse(MediaMetadataSanitizer.needsExifPass("WEBP", MetadataRemovalScope.ALL_METADATA))
        assertTrue(MediaMetadataSanitizer.needsExifPass("webp", MetadataRemovalScope.LOCATION_ONLY))

        listOf("jpg", "jpeg", "png").forEach { ext ->
            assertTrue(MediaMetadataSanitizer.needsExifPass(ext, MetadataRemovalScope.LOCATION_ONLY))
            assertTrue(MediaMetadataSanitizer.needsExifPass(ext, MetadataRemovalScope.ALL_METADATA))
        }
        listOf("mp4", "mov", "gif", "heic").forEach { ext ->
            assertFalse(MediaMetadataSanitizer.needsExifPass(ext, MetadataRemovalScope.LOCATION_ONLY))
            assertFalse(MediaMetadataSanitizer.needsExifPass(ext, MetadataRemovalScope.ALL_METADATA))
        }
    }

    @Test
    fun exifAttributesAndContainerStripModesMatchScopes() {
        val gpsAttrs = MediaMetadataSanitizer.exifAttributesFor(MetadataRemovalScope.LOCATION_ONLY)
        assertTrue(gpsAttrs.isNotEmpty())
        assertTrue(gpsAttrs.all { it.startsWith("GPS") })
        assertEquals(
            AllNonDimensionExifAttributes,
            MediaMetadataSanitizer.exifAttributesFor(MetadataRemovalScope.ALL_METADATA)
        )
        assertEquals(
            ContainerStripMode.LOCATION_ONLY_XMP,
            MediaMetadataSanitizer.containerStripModeFor(MetadataRemovalScope.LOCATION_ONLY)
        )
        assertEquals(
            ContainerStripMode.ALL_METADATA,
            MediaMetadataSanitizer.containerStripModeFor(MetadataRemovalScope.ALL_METADATA)
        )
    }

    @Test
    fun inPlaceScopeEligibilitySkipsVideosInLocationOnlyMode() {
        assertTrue(InPlaceMetadataSanitizer.isEligibleForScope("/a/p.jpg", MetadataRemovalScope.LOCATION_ONLY))
        assertFalse(InPlaceMetadataSanitizer.isEligibleForScope("/a/v.mp4", MetadataRemovalScope.LOCATION_ONLY))
        assertTrue(InPlaceMetadataSanitizer.isEligibleForScope("/a/v.mp4", MetadataRemovalScope.ALL_METADATA))
        assertFalse(InPlaceMetadataSanitizer.isEligibleForScope("/a/g.gif", MetadataRemovalScope.ALL_METADATA))
    }

    @Test
    fun isolatedMetadataCacheInvalidateRemovesOnlyMatchingFile() {
        val fileA = File.createTempFile("calypso_meta_a_", ".jpg")
        val fileB = File.createTempFile("calypso_meta_b_", ".jpg")
        try {
            IsolatedMetadataCache.putBounds(fileA, isVault = false, width = 100, height = 200, rotationDegrees = 90)
            IsolatedMetadataCache.putBounds(fileB, isVault = false, width = 300, height = 400, rotationDegrees = 0)
            IsolatedMetadataCache.putBounds(fileA, isVault = true, width = 100, height = 200, rotationDegrees = 90)

            assertNotNull(IsolatedMetadataCache.get(fileA, isVault = false))
            IsolatedMetadataCache.invalidate(fileA, isVault = false)

            assertNull(IsolatedMetadataCache.get(fileA, isVault = false))
            assertNotNull(IsolatedMetadataCache.get(fileB, isVault = false))
            assertNotNull(IsolatedMetadataCache.get(fileA, isVault = true))
        } finally {
            IsolatedMetadataCache.invalidate(fileB, isVault = false)
            IsolatedMetadataCache.clearVault()
            fileA.delete()
            fileB.delete()
        }
    }
}
