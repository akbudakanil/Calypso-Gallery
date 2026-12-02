package org.fossify.gallery

import org.fossify.gallery.helpers.VideoPlaybackUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun scrollPrewarmRunsOnlyWhenDetachedAndPausedPositionExists() {
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = false,
                positionAtPauseMs = 0L,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = false,
                positionAtPauseMs = 4_500L,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = true,
                positionAtPauseMs = 4_500L,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = false,
                isGesturePlayer = false,
                isPanorama = false,
                hasPlayer = false,
                positionAtPauseMs = 4_500L,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll(
                isFragmentInitialized = true,
                isGesturePlayer = true,
                isPanorama = false,
                hasPlayer = false,
                positionAtPauseMs = 4_500L,
            ),
        )

        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        assertTrue(videoFragmentText.contains("getOffscreenPreloadDelayMs()"))
    }

    @Test
    fun encryptedVideoPreviewRequestsFullContentInsteadOfThumbnail() {
        assertNull(VideoPlaybackUtils.resolvePreviewTargetDimensions(0, 1080))
        assertNull(VideoPlaybackUtils.resolvePreviewTargetDimensions(1080, -1))
        assertEquals(720 to 1080, VideoPlaybackUtils.resolvePreviewTargetDimensions(720, 1080))
        assertEquals(486 to 1080, VideoPlaybackUtils.resolvePreviewTargetDimensions(1080, 2400))

        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        val loadPreviewBlock = videoFragmentText.substringAfter("private fun loadVideoPreview()")
            .substringBefore("fun shouldKeepScreenOn()")
        assertTrue(loadPreviewBlock.contains("EncryptedGlideOptions.PREFER_FULL_DECRYPTED_CONTENT"))
        assertTrue(loadPreviewBlock.contains("EncryptedGlideOptions.PREFER_EMBEDDED_THUMBNAIL"))
        assertTrue(loadPreviewBlock.contains("resolvePreviewTargetDimensions"))
        assertTrue(loadPreviewBlock.contains("Priority.IMMEDIATE"))
        assertTrue(loadPreviewBlock.contains("OPTION_CLOSEST_SYNC"))
    }

    @Test
    fun offscreenSharedSurfaceRetentionAndRenderStallWatchdogContractsHold() {
        assertFalse(VideoPlaybackUtils.shouldDetachOffscreenSurface(hasPlayer = true, isUsingSharedPlayer = true))
        assertTrue(VideoPlaybackUtils.shouldDetachOffscreenSurface(hasPlayer = false, isUsingSharedPlayer = true))
        assertTrue(VideoPlaybackUtils.shouldDetachOffscreenSurface(hasPlayer = true, isUsingSharedPlayer = false))
        assertTrue(VideoPlaybackUtils.shouldDetachOffscreenSurface(hasPlayer = false, isUsingSharedPlayer = false))

        assertTrue(
            VideoPlaybackUtils.shouldReleaseSharedSurfaceForDestroyedTexture(
                destroyedMatchesActiveTexture = true,
                hasActiveTexture = true,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldReleaseSharedSurfaceForDestroyedTexture(
                destroyedMatchesActiveTexture = false,
                hasActiveTexture = true,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.shouldReleaseSharedSurfaceForDestroyedTexture(
                destroyedMatchesActiveTexture = false,
                hasActiveTexture = false,
            ),
        )

        assertTrue(
            VideoPlaybackUtils.shouldTriggerRenderStallRecovery(
                isAdded = true,
                isResumed = true,
                isViewDestroyed = false,
                isFragmentVisible = true,
                hasPlayer = true,
                isPlaying = true,
                hasRenderedFirstFrame = false,
                isPreviewVisible = true,
                recoveryAttempts = 0,
            ),
        )
        assertTrue(
            VideoPlaybackUtils.shouldTriggerRenderStallRecovery(
                isAdded = true,
                isResumed = true,
                isViewDestroyed = false,
                isFragmentVisible = true,
                hasPlayer = true,
                isPlaying = true,
                hasRenderedFirstFrame = true,
                isPreviewVisible = true,
                recoveryAttempts = 1,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldTriggerRenderStallRecovery(
                isAdded = true,
                isResumed = true,
                isViewDestroyed = false,
                isFragmentVisible = true,
                hasPlayer = true,
                isPlaying = true,
                hasRenderedFirstFrame = true,
                isPreviewVisible = false,
                recoveryAttempts = 0,
            ),
        )
        assertFalse(
            VideoPlaybackUtils.shouldTriggerRenderStallRecovery(
                isAdded = true,
                isResumed = true,
                isViewDestroyed = false,
                isFragmentVisible = true,
                hasPlayer = true,
                isPlaying = true,
                hasRenderedFirstFrame = false,
                isPreviewVisible = true,
                recoveryAttempts = VideoPlaybackUtils.MAX_RENDER_STALL_RECOVERIES,
            ),
        )

        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        assertTrue(videoFragmentText.contains("shouldDetachOffscreenSurface"))
        assertTrue(videoFragmentText.contains("shouldReleaseSharedSurfaceForDestroyedTexture"))
        assertTrue(videoFragmentText.contains("scheduleRenderStallWatchdogIfNeeded"))

        val recoveryText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragmentSurfaceRecovery.kt",
        ).readText()
        assertTrue(recoveryText.contains("shouldTriggerRenderStallRecovery"))
    }

    @Test
    fun publicVideoPreviewDiskCachePolicyExcludesVaultAndSeekFrames() {
        assertTrue(VideoPlaybackUtils.shouldDiskCacheVideoPreview(isEncrypted = false, frameTimeMicros = null))
        assertFalse(VideoPlaybackUtils.shouldDiskCacheVideoPreview(isEncrypted = false, frameTimeMicros = 1_000_000L))
        assertFalse(VideoPlaybackUtils.shouldDiskCacheVideoPreview(isEncrypted = true, frameTimeMicros = null))
        assertFalse(VideoPlaybackUtils.shouldDiskCacheVideoPreview(isEncrypted = true, frameTimeMicros = 1_000_000L))

        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        val loadPreviewBlock = videoFragmentText.substringAfter("private fun loadVideoPreview()")
            .substringBefore("fun shouldKeepScreenOn()")
        assertTrue(loadPreviewBlock.contains("DiskCacheStrategy.NONE"))
        assertTrue(loadPreviewBlock.contains(".skipMemoryCache(isEncrypted)"))
        assertTrue(loadPreviewBlock.contains("applyPublicVideoPreviewCacheOptions"))

        val prefetcherText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/ViewerMediaPrefetcher.kt",
        ).readText()
        assertTrue(prefetcherText.contains("shouldDiskCacheVideoPreview"))
        assertTrue(prefetcherText.contains("Bitmap.CompressFormat.WEBP"))
        assertTrue(prefetcherText.contains("VIDEO_PREVIEW_CACHE_QUALITY"))
        assertTrue(prefetcherText.contains("applyPublicVideoPreviewCacheOptions"))
    }
}
