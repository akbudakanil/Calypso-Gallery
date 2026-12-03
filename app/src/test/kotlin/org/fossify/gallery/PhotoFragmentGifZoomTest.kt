package org.fossify.gallery

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source-text contract: the isolated GIF path must re-derive the baseline zoom used by the
 * swipe-down-to-close gate, exactly like the Glide bitmap path does. Otherwise the baseline stays
 * pinned to the grid preview's intrinsic size and the close gesture is silently ignored for GIFs.
 */
class PhotoFragmentGifZoomTest {

    private fun locate(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    private val source: String
        get() = locate("src/main/kotlin/org/fossify/gallery/fragments/PhotoFragment.kt").readText()

    @Test
    fun loadGifResetsInitialZoomBeforeAttachingDrawable() {
        val body = source.substringAfter("private fun loadGif(").substringBefore("private fun loadSVG(")
        val resetIndex = body.indexOf("mHasInitialZoom = false")
        val attachIndex = body.indexOf("binding.gesturesView.setImageDrawable(drawable)")
        assertTrue("loadGif must reset mHasInitialZoom", resetIndex >= 0)
        assertTrue("loadGif must attach the GIF drawable", attachIndex >= 0)
        assertTrue("Reset must happen before the drawable is attached", resetIndex < attachIndex)
    }

    @Test
    fun loadGifResetsGestureStateAfterAttachingDrawable() {
        val body = source.substringAfter("private fun loadGif(").substringBefore("private fun loadSVG(")
        val attachIndex = body.indexOf("binding.gesturesView.setImageDrawable(drawable)")
        val resetStateIndex = body.indexOf("binding.gesturesView.controller.resetState()")
        assertTrue("loadGif must reset gesture state", resetStateIndex >= 0)
        assertTrue("resetState must follow the drawable attach", resetStateIndex > attachIndex)
    }

    @Test
    fun swipeDownGateStillComparesCurrentZoomToInitialZoom() {
        assertTrue(
            source.contains("abs(mCurrentGestureViewZoom - mInitialZoom) < MAX_ZOOM_EQUALITY_TOLERANCE")
        )
    }
}
