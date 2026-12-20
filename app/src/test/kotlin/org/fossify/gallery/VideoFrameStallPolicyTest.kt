package org.fossify.gallery

import androidx.media3.common.Player
import org.fossify.gallery.helpers.VideoPlaybackUtils
import org.fossify.gallery.helpers.VideoPlaybackUtils.VideoFrameSample
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VideoFrameStallPolicyTest {

    private fun readMain(relativePath: String): String {
        val candidates = listOf(File(relativePath), File("app/$relativePath"), File("../$relativePath"))
        return candidates.first { it.exists() }.readText()
    }

    private val frozen = VideoFrameSample(
        positionMs = 5_000L,
        baselinePositionMs = 4_000L,
        frameCount = 10,
        baselineFrameCount = 10,
    )

    private fun stalled(
        isAdded: Boolean = true,
        isResumed: Boolean = true,
        isViewDestroyed: Boolean = false,
        isFragmentVisible: Boolean = true,
        isPlaying: Boolean = true,
        playWhenReady: Boolean = true,
        playbackState: Int? = Player.STATE_READY,
        hasVideoTrack: Boolean = true,
        sample: VideoFrameSample = frozen,
    ) = VideoPlaybackUtils.isVideoFrameOutputStalled(
        isAdded, isResumed, isViewDestroyed, isFragmentVisible, isPlaying, playWhenReady, playbackState,
        hasVideoTrack, sample,
    )

    @Test
    fun stalledWhenPositionAdvancesWithoutNewFrames() {
        assertTrue(stalled())
    }

    @Test
    fun notStalledWhenNotPlayingReadyOrHidden() {
        assertFalse(stalled(isPlaying = false))
        assertFalse(stalled(playWhenReady = false))
        assertFalse(stalled(playbackState = Player.STATE_BUFFERING))
        assertFalse(stalled(playbackState = null))
        assertFalse(stalled(isResumed = false))
        assertFalse(stalled(isFragmentVisible = false))
        assertFalse(stalled(isAdded = false))
        assertFalse(stalled(isViewDestroyed = true))
    }

    @Test
    fun notStalledForAudioOnlyOrAdvancingFramesOrShortAdvance() {
        assertFalse(stalled(hasVideoTrack = false))
        assertFalse(stalled(sample = frozen.copy(frameCount = 11)))
        assertFalse(stalled(sample = frozen.copy(positionMs = 4_999L)))
    }

    @Test
    fun fullReinitIsBoundedAndRespectsVaultState() {
        fun can(attempts: Int = 0, encrypted: Boolean = false, vaultReady: Boolean = true, visible: Boolean = true) =
            VideoPlaybackUtils.canEscalateToFullPlayerReinit(
                isFragmentVisible = visible,
                isResumed = true,
                isViewDestroyed = false,
                fullReinitAttempts = attempts,
                isEncrypted = encrypted,
                isVaultReady = vaultReady,
            )
        assertTrue(can())
        assertFalse(can(attempts = VideoPlaybackUtils.MAX_FULL_RENDER_REINITS))
        assertFalse(can(visible = false))
        assertFalse(can(encrypted = true, vaultReady = false))
        assertTrue(can(encrypted = true, vaultReady = true))
    }

    @Test
    fun seeksAndLoopsAreDiscontinuitiesButNormalPlaybackIsNot() {
        assertFalse(VideoPlaybackUtils.isPositionDiscontinuity(1_500L, 1_000L, 500L, 1f))
        assertTrue(VideoPlaybackUtils.isPositionDiscontinuity(9_000L, 1_000L, 500L, 1f))
        assertTrue(VideoPlaybackUtils.isPositionDiscontinuity(0L, 9_000L, 500L, 1f))
        assertFalse(VideoPlaybackUtils.isPositionDiscontinuity(2_000L, 1_000L, 500L, 2f))
    }

    @Test
    fun sourceContractsForRecoveryWiring() {
        val dir = "src/main/kotlin/org/fossify/gallery/fragments/"
        val recovery = readMain(dir + "VideoFragmentSurfaceRecovery.kt") +
            readMain(dir + "VideoFragmentPlayerReplacement.kt")
        val fragment = readMain("src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt")
        assertTrue(recovery.contains("destroySharedExoPlayerIfOwnedBy(this)"))
        assertTrue(recovery.contains("replaceTextureViewForRecovery()"))
        assertTrue(recovery.contains("VaultSessionManager.isReauthPending()"))
        val destroyed = recovery.substringAfter("fun VideoFragment.handleDestroyedSurfaceDuringCapture")
        assertTrue(destroyed.contains("mExoPlayer?.setVideoSurface(null)"))
        assertTrue(fragment.contains("handleDestroyedSurfaceDuringCapture(surface, isActiveSurface)"))
        assertTrue(fragment.contains("startFrameProgressMonitor()"))
        assertFalse(fragment.contains("mVideoSurface?.isValid == true,"))
        val startPlayback = fragment.substringAfter("val textureView = ensureTextureViewAttached()")
        assertTrue(startPlayback.contains("!isRenderSurfaceCurrent()"))
        assertTrue(startPlayback.contains("startFrameProgressMonitor()"))
        assertTrue(fragment.contains("stopAllRenderWatchdogs()"))
        assertTrue(fragment.contains("handleDestroyedNonSharedSurface(surface, isActiveSurface)"))
        assertTrue(fragment.contains("handleSurfaceTextureAvailable(surface)"))

        val monitor = readMain(dir + "VideoFragmentFrameMonitor.kt")
        assertTrue(monitor.contains("surface === mVideoSurfaceTexture && surface === mTextureView?.surfaceTexture"))
        assertFalse(monitor.contains("player.videoDecoderCounters"))
        assertFalse(monitor.contains("counters.renderedOutputBufferCount"))

        val nonShared = recovery.substringAfter("fun VideoFragment.handleDestroyedNonSharedSurface")
            .substringBefore("fun VideoFragment.handleSurfaceTextureAvailable")
        assertTrue(nonShared.contains("mExoPlayer?.setVideoSurface(null)"))
        assertTrue(nonShared.contains("mVideoSurface?.release()"))
        val available = recovery.substringAfter("fun VideoFragment.handleSurfaceTextureAvailable")
        assertTrue(available.contains("surface !== mTextureView?.surfaceTexture"))

        val stopAll = monitor.substringAfter("fun VideoFragment.stopAllRenderWatchdogs")
        assertTrue(stopAll.contains("stopFrameProgressMonitor()"))
        assertTrue(fragment.lines().size <= 2516)
    }
}
