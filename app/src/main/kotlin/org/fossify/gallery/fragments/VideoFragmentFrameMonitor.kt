@file:androidx.annotation.OptIn(markerClass = [UnstableApi::class])

package org.fossify.gallery.fragments

import android.graphics.SurfaceTexture
import android.os.SystemClock
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import org.fossify.commons.extensions.isVisible
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.VideoPlaybackUtils

internal fun VideoFragment.recordTextureFrameUpdated(surface: SurfaceTexture) {
    if (surface === mVideoSurfaceTexture && surface === mTextureView?.surfaceTexture) {
        mFrameStallState.textureFrameCount++
    }
}

internal fun VideoFragment.startFrameProgressMonitor() {
    stopFrameProgressMonitor()
    val runnable = Runnable { runFrameProgressCheck() }
    mFrameStallState.runnable = runnable
    mTimerHandler.postDelayed(runnable, VideoPlaybackUtils.VIDEO_FRAME_PROGRESS_CHECK_INTERVAL_MS)
}

internal fun VideoFragment.stopFrameProgressMonitor() {
    mFrameStallState.runnable?.let { mTimerHandler.removeCallbacks(it) }
    mFrameStallState.runnable = null
}

internal fun VideoFragment.stopAllRenderWatchdogs() {
    cancelRenderStallWatchdog()
    stopFrameProgressMonitor()
    mFrameStallState.reset()
}

/**
 * Counts frames actually delivered to the visible TextureView rather than decoder
 * [androidx.media3.exoplayer.DecoderCounters.renderedOutputBufferCount], which keeps advancing
 * even when MediaCodec renders into an orphaned or detached SurfaceTexture.
 */
private fun VideoFragment.currentRenderedFrameCount(): Long = mFrameStallState.textureFrameCount

private fun VideoFragment.runFrameProgressCheck() {
    mFrameStallState.runnable = null
    val player = mExoPlayer
    val isMonitorable = isAdded && !mIsViewDestroyed && mIsFragmentVisible && mIsPlaying
    if (player == null || !isMonitorable) {
        mFrameStallState.setBaseline(null, null, 0L, 0L)
        return
    }
    evaluateFrameProgress(player)
    startFrameProgressMonitor()
}

private fun VideoFragment.evaluateFrameProgress(player: ExoPlayer) {
    val state = mFrameStallState
    val positionMs = player.currentPosition.coerceAtLeast(0L)
    val frameCount = currentRenderedFrameCount()
    val jumped = state.markTick(positionMs, SystemClock.uptimeMillis(), player.playbackParameters.speed)
    val isRendering = player.isPlaying && player.playbackState == Player.STATE_READY
    val needsRebaseline = jumped || !state.isBaselineFor(player, mVideoSurface) ||
        state.frameCountBelowBaseline(frameCount)
    if (!isRendering || needsRebaseline) {
        state.setBaseline(player, mVideoSurface, positionMs, frameCount)
        return
    }
    if (state.frameCountAdvanced(frameCount)) {
        if (isRenderSurfaceCurrent()) {
            // Confirmed live frame progress on the current surface: allow a future full re-init again.
            state.fullReinitAttempts = 0
        }
        state.setBaseline(player, mVideoSurface, positionMs, frameCount)
        return
    }
    val stalled = VideoPlaybackUtils.isVideoFrameOutputStalled(
        isAdded = isAdded,
        isResumed = isResumed,
        isViewDestroyed = mIsViewDestroyed,
        isFragmentVisible = mIsFragmentVisible,
        isPlaying = player.isPlaying,
        playWhenReady = player.playWhenReady,
        playbackState = player.playbackState,
        hasVideoTrack = player.currentTracks.containsType(C.TRACK_TYPE_VIDEO),
        sample = state.sample(positionMs, frameCount),
    )
    if (stalled) {
        state.setBaseline(player, mVideoSurface, positionMs, frameCount)
        recoverFrozenVideoFrame(player)
    }
}

/** Mid-playback freeze: seek-based surface re-attach first, then a full player + TextureView re-init. */
private fun VideoFragment.recoverFrozenVideoFrame(player: ExoPlayer) {
    if (mRenderStallRecoveryAttempts >= VideoPlaybackUtils.MAX_RENDER_STALL_RECOVERIES) {
        reinitializeExoPlayerAtCurrentPosition()
    } else {
        performSurfaceReattachRecovery(player)
    }
}
