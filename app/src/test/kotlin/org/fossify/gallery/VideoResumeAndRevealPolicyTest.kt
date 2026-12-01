package org.fossify.gallery

import org.fossify.gallery.helpers.VideoPlaybackUtils
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VideoResumeAndRevealPolicyTest {

    private fun locateRepoFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../$relativePath"),
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun surfaceRevealCheckSkipsPassiveFramesOnceRenderedAndCoverHidden() {
        assertFalse(
            VideoPlaybackUtils.needsSurfaceRevealCheck(
                hasRenderedFirstFrame = true,
                isShowingDefaultPreview = false,
                isPreviewVisible = false,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.needsSurfaceRevealCheck(
                hasRenderedFirstFrame = false,
                isShowingDefaultPreview = false,
                isPreviewVisible = false,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.needsSurfaceRevealCheck(
                hasRenderedFirstFrame = true,
                isShowingDefaultPreview = true,
                isPreviewVisible = false,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.needsSurfaceRevealCheck(
                hasRenderedFirstFrame = true,
                isShowingDefaultPreview = false,
                isPreviewVisible = true,
            ),
        )
    }

    @Test
    fun scrollPrewarmRunsOnlyWhenDetachedAndAutoplayOrSavedPositionExists() {
        assertTrue(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = false,
                autoplayVideos = true,
                positionAtPauseMs = 0L,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = false,
                autoplayVideos = false,
                positionAtPauseMs = 4_500L,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = true,
                autoplayVideos = true,
                positionAtPauseMs = 4_500L,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = false,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = false,
                autoplayVideos = true,
                positionAtPauseMs = 4_500L,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = true,
                isPanorama = false,
                hasPlayer = false,
                autoplayVideos = true,
                positionAtPauseMs = 4_500L,
            ),
        )
    }

    @Test
    fun encryptedVideoPreviewRequestsFullContentInsteadOfThumbnail() {
        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        val loadPreviewBlock = videoFragmentText.substringAfter("private fun loadVideoPreview()")
            .substringBefore("fun shouldKeepScreenOn()")
        assertTrue(loadPreviewBlock.contains("EncryptedGlideOptions.PREFER_FULL_DECRYPTED_CONTENT"))
    }
}
