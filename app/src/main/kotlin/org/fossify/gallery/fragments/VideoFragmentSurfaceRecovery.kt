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

private fun VideoFragment.isWatchdogPreconditionsMet(): Boolean {
    return isAdded && !mIsViewDestroyed && mIsFragmentVisible && mExoPlayer != null
}

/** True when the player's surface is the live, valid surface of the current TextureView (or none is used). */
internal fun VideoFragment.isRenderSurfaceCurrent(): Boolean {
    val textureView = mTextureView ?: return true
    return mVideoSurface?.isValid == true && mVideoSurfaceTexture === textureView.surfaceTexture
}

internal fun VideoFragment.scheduleRenderStallWatchdogIfNeeded() {
    cancelRenderStallWatchdog()
    if (!isWatchdogPreconditionsMet() || !mIsPlaying) {
        return
    }
    if (mHasRenderedFirstFrame && (!isBindingReady() || !binding.videoPreview.isVisible())) {
        return
    }
    // No attempts gate here: once the seek-based recovery budget is exhausted the
    // watchdog must still run so recoverStalledVideoSurface can escalate to a full
    // player re-init instead of leaving the last frame frozen forever.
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

/**
 * A surface (re-)attach mid-stream can leave the video decoder stalled waiting for a
 * reconfiguration the seek-based watchdog recovery then has to force.
 */
internal fun VideoFragment.scheduleWatchdogAfterSurfaceAttach(player: ExoPlayer) {
    if (mIsPlayerPrepared && (mIsPlaying || player.playWhenReady)) {
        scheduleRenderStallWatchdogIfNeeded()
    }
}

/**
 * Last-resort stall escalation: release the (possibly wedged) player and replace the TextureView so a
 * broken SurfaceTexture/BufferQueue is never reused, then re-init at the preserved position.
 */
internal fun VideoFragment.reinitializeExoPlayerAtCurrentPosition() {
    val isEncrypted = isEncryptedVideoFile()
    if (isEncrypted && (!CryptoManager.isVaultUnlocked || VaultSessionManager.isReauthPending())) {
        // Vault lock teardown / reload is owned by onResume(); never re-open a locked vault here.
        return
    }
    val state = mFrameStallState
    val canEscalate = VideoPlaybackUtils.canEscalateToFullPlayerReinit(
        isFragmentVisible = mIsFragmentVisible,
        isResumed = isResumed,
        isViewDestroyed = mIsViewDestroyed,
        fullReinitAttempts = state.fullReinitAttempts,
        isEncrypted = isEncrypted,
        isVaultReady = CryptoManager.isVaultUnlocked && !VaultSessionManager.isReauthPending(),
    )
    if (!canEscalate) {
        return
    }
    state.fullReinitAttempts++
    val pos = mExoPlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
    mPositionWhenInit = pos
    mPositionAtPause = pos
    stopFrameProgressMonitor()
    releaseWedgedPlayerForRecovery()
    resetRenderStallRecoveryState()
    replaceTextureViewForRecovery()
    state.reset()
    initExoPlayerFromRecovery(playOnInit = true)
}

private fun VideoFragment.isStallRecoveryExhausted(player: ExoPlayer): Boolean {
    val budgetExhausted = mRenderStallRecoveryAttempts >= VideoPlaybackUtils.MAX_RENDER_STALL_RECOVERIES
    val stillStalled = mIsPlaying && player.playWhenReady && !mHasRenderedFirstFrame
    val canEscalate = mIsFragmentVisible && isResumed && !mIsViewDestroyed
    return budgetExhausted && stillStalled && canEscalate
}

internal fun VideoFragment.recoverStalledVideoSurface() {
    val player = mExoPlayer ?: return
    if (isStallRecoveryExhausted(player)) {
        // Seek-based recovery already failed repeatedly (e.g. the decoder never produces
        // frames again after a surface change): escalate to a full player re-init at the
        // preserved position instead of leaving the frozen frame up indefinitely.
        reinitializeExoPlayerAtCurrentPosition()
        return
    }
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
    performSurfaceReattachRecovery(player)
}

internal fun VideoFragment.performSurfaceReattachRecovery(player: ExoPlayer) {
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
