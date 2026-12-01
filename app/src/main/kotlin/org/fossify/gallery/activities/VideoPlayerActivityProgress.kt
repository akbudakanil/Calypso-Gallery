package org.fossify.gallery.activities

import org.fossify.gallery.extensions.getFormattedDuration
import org.fossify.gallery.helpers.VideoPlaybackUtils

private const val VIDEO_PROGRESS_UPDATE_INTERVAL_MS = 250L

internal fun VideoPlayerActivity.updateDisplayedCurrTime(positionMs: Long, force: Boolean = false) {
    if (force || VideoPlaybackUtils.shouldUpdateDisplayedSecond(positionMs, mLastDisplayedSecond)) {
        mLastDisplayedSecond = VideoPlaybackUtils.displayedSecond(positionMs)
        binding.bottomVideoTimeHolder.videoCurrTime.text = positionMs.getFormattedDuration()
    }
}

internal fun VideoPlayerActivity.syncVisibleProgressUi(forceText: Boolean = true) {
    val player = mExoPlayer ?: return
    mCurrTime = player.currentPosition.coerceAtLeast(0L)
    val seekbar = binding.bottomVideoTimeHolder.videoSeekbar
    seekbar.progress = VideoPlaybackUtils.toSeekBarProgress(mCurrTime, seekbar.max)
    updateDisplayedCurrTime(mCurrTime, force = forceText)
}

internal fun VideoPlayerActivity.startProgressTimer() {
    stopProgressTimer()
    if (mExoPlayer != null && VideoPlaybackUtils.shouldRunProgressTimer(mIsPlaying, mIsFullscreen)) {
        mTimerHandler.post(mTimerRunnable)
    }
}

internal fun VideoPlayerActivity.stopProgressTimer() {
    mTimerHandler.removeCallbacks(mTimerRunnable)
}

internal fun VideoPlayerActivity.createProgressTimerRunnable(): Runnable {
    return object : Runnable {
        override fun run() {
            val canRun = VideoPlaybackUtils.shouldRunProgressTimer(mIsPlaying, mIsFullscreen)
            if (mExoPlayer != null && !mIsDragged && canRun) {
                syncVisibleProgressUi(forceText = false)
                mTimerHandler.postDelayed(this, VIDEO_PROGRESS_UPDATE_INTERVAL_MS)
            }
        }
    }
}
