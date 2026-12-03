package org.fossify.gallery

import org.fossify.gallery.helpers.ROUNDED_CORNERS_BIG
import org.fossify.gallery.helpers.ROUNDED_CORNERS_NONE
import org.fossify.gallery.helpers.ROUNDED_CORNERS_SMALL
import org.fossify.gallery.helpers.media.GridThumbnailCacheSpec
import org.fossify.gallery.helpers.media.ViewerGridCacheThumbnail
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Cropped or rounded grid thumbnails must never cover the fullscreen viewer: fitted to the screen
 * they appear as a small cropped rectangle with empty sides until the full image loads.
 */
class ViewerCoverCompatibilityTest {

    private fun spec(crop: Boolean, round: Int) =
        GridThumbnailCacheSpec(width = 300, height = 300, cropThumbnails = crop, roundCorners = round)

    @Test
    fun onlyAspectPreservingGridThumbnailsCoverTheViewer() {
        assertTrue(ViewerGridCacheThumbnail.isViewerCoverCompatible(spec(false, ROUNDED_CORNERS_NONE)))
        assertFalse(ViewerGridCacheThumbnail.isViewerCoverCompatible(spec(true, ROUNDED_CORNERS_NONE)))
        assertFalse(ViewerGridCacheThumbnail.isViewerCoverCompatible(spec(false, ROUNDED_CORNERS_SMALL)))
        assertFalse(ViewerGridCacheThumbnail.isViewerCoverCompatible(spec(true, ROUNDED_CORNERS_BIG)))
    }

    @Test
    fun cacheOnlyRequestBuilderChecksCompatibilityBeforeBuildingOptions() {
        val direct = File("src/main/kotlin/org/fossify/gallery/helpers/media/ViewerGridCacheThumbnail.kt")
        val file = if (direct.exists()) direct else File("app", direct.path)
        val body = file.readText()
            .substringAfter("fun buildCacheOnlyRequest(")
            .substringBefore("fun drawableReadyListener")
        val checkIndex = body.indexOf("isViewerCoverCompatible(spec)")
        val optionsIndex = body.indexOf("buildGridMatchingOptions(")
        assertTrue(checkIndex in 0 until optionsIndex)
    }
}
