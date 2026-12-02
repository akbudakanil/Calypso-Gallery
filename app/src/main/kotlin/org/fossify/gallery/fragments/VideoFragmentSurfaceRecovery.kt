@file:androidx.annotation.OptIn(markerClass = [UnstableApi::class])

package org.fossify.gallery.fragments

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.SeekParameters
import org.fossify.commons.extensions.isVisible
import org.fossify.gallery.helpers.VideoPlaybackUtils

private fun VideoFragment.isWatchdogPreconditionsMet(): Boolean {
    return isAdded && !mIsViewDestroyed && mIsFragmentVisible && mExoPlayer != null
}

internal fun VideoFragment.scheduleRenderStallWatchdogIfNeeded() {
    cancelRenderStallWatchdog()
    if (!isWatchdogPreconditionsMet() || !mIsPlaying) {
        return
    }
    if (mHasRenderedFirstFrame && (!isBindingReady() || !binding.videoPreview.isVisible())) {
        return
    }
    if (mRenderStallRecoveryAttempts >= VideoPlaybackUtils.MAX_RENDER_STALL_RECOVERIES) {
        return
    }
    val runnable = Runnable {
        mRenderStallWatchdogRunnable = null
        recoverStalledVideoSurface()
    }
    mRenderStallWatchdogRunnable = runnable
    mTimerHandler.postDelayed(runnable, VideoPlaybackUtils.VIDEO_RENDER_STALL_WATCHDOG_MS)
}

internal fun VideoFragment.cancelRenderStallWatchdog() {
    mRenderStallWatchdogRunnable?.let { mTimerHandler.removeCallbacks(it) }
    mRenderStallWatchdogRunnable = null
}

internal fun VideoFragment.resetRenderStallRecoveryState() {
    cancelRenderStallWatchdog()
    if (mRenderStallRecoveryAttempts > 0) {
        mRenderStallRecoveryAttempts = 0
        mExoPlayer?.setSeekParameters(SeekParameters.EXACT)
    }
}

internal fun VideoFragment.recoverStalledVideoSurface() {
    val player = mExoPlayer ?: return
    val isPreviewVisible = isBindingReady() && binding.videoPreview.isVisible()
    val shouldRecover = VideoPlaybackUtils.shouldTriggerRenderStallRecovery(
        isAdded = isAdded,
        isResumed = isResumed,
        isViewDestroyed = mIsViewDestroyed,
        isFragmentVisible = mIsFragmentVisible,
        hasPlayer = true,
        isPlaying = mIsPlaying && player.playWhenReady,
        hasRenderedFirstFrame = mHasRenderedFirstFrame,
        isPreviewVisible = isPreviewVisible,
        recoveryAttempts = mRenderStallRecoveryAttempts,
    )
    if (!shouldRecover) {
        return
    }
    mRenderStallRecoveryAttempts++
    val textureView = mTextureView
    val surfaceTexture = textureView?.surfaceTexture
    if (textureView == null || !textureView.isAvailable || surfaceTexture == null) {
        if (textureView != null && isBindingReady()) {
            textureView.surfaceTextureListener = null
            binding.videoSurfaceFrame.removeView(textureView)
            mTextureView = null
        }
        ensureTextureViewAttached()?.surfaceTexture?.let { freshTexture ->
            attachSurface(player, freshTexture)
        }
        if (isBindingReady()) {
            binding.videoSurfaceFrame.invalidate()
        }
    } else {
        attachSurface(player, surfaceTexture)
    }

    val pos = player.currentPosition.coerceAtLeast(0L)
    player.setSeekParameters(VideoFragment.RESUME_SEEK_PARAMETERS)
    player.seekTo(pos)
    scheduleRenderStallWatchdogIfNeeded()
}
