package org.fossify.gallery.helpers.media

import androidx.fragment.app.FragmentActivity
import org.fossify.gallery.models.Medium

/**
 * Coordinates deferred shuffle prefetching and skips speculative offscreen video decodes
 * while the visible video is actively playing to prevent MediaMetadataRetriever contention.
 */
internal object ViewerMediaPrefetchScheduler {
    fun shouldPrefetchVideoPreview(isVideoPlaying: Boolean): Boolean = !isVideoPlaying
}

internal fun ViewerMediaPrefetcher.scheduleAfterShuffle(
    activity: FragmentActivity,
    media: List<Medium>,
    position: Int,
    savedVideoPositionProvider: (String) -> Long?,
    isVideoPlayingProvider: () -> Boolean,
) {
    pendingPrefetchRunnable?.let { mainHandler.removeCallbacks(it) }
    val delayMs = ShufflePreloadPolicy.OFFSCREEN_SHUFFLE_PRELOAD_DELAY_MS
    val runnable = Runnable {
        pendingPrefetchRunnable = null
        if (!activity.isDestroyed && !activity.isFinishing) {
            onPageSelected(
                activity = activity,
                media = media,
                position = position,
                savedVideoPositionProvider = savedVideoPositionProvider,
                isVideoPlaying = isVideoPlayingProvider(),
            )
        }
    }
    pendingPrefetchRunnable = runnable
    mainHandler.postDelayed(runnable, delayMs)
}
