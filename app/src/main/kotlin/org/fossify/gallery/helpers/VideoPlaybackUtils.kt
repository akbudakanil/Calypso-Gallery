package org.fossify.gallery.helpers

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.SeekParameters
import kotlin.math.abs

internal data class VideoSkipResult(
    val targetPositionMs: Long,
    val reachedEnd: Boolean,
)

internal object VideoPlaybackUtils {
    private const val MICROSECONDS_PER_MILLISECOND = 1000L
    private const val MILLIS_PER_SECOND = 1000L
    private const val PREVIEW_MAX_EDGE_PX = 1080
    const val ENCRYPTED_VIDEO_THUMB_SIZE_PX = 320
    const val VIDEO_RENDER_STALL_WATCHDOG_MS = 450L
    const val MAX_RENDER_STALL_RECOVERIES = 2
    const val VIDEO_FRAME_PROGRESS_CHECK_INTERVAL_MS = 500L
    const val VIDEO_FRAME_STALL_ADVANCE_MS = 1_000L
    const val MAX_FULL_RENDER_REINITS = 1

    /**
     * Returns true when the periodic 250 ms playback progress UI timer should run.
     * Paused videos and hidden fullscreen controls suspend timer wakeups completely.
     */
    fun shouldRunProgressTimer(isPlaying: Boolean, isFullscreen: Boolean): Boolean {
        return isPlaying && !isFullscreen
    }

    /**
     * Converts a playback position in milliseconds into whole elapsed seconds for display caching.
     */
    fun displayedSecond(positionMs: Long): Long {
        return positionMs.coerceAtLeast(0L) / MILLIS_PER_SECOND
    }

    /**
     * Returns true only when [positionMs] represents a different displayed second than [lastDisplayedSecond].
     */
    fun shouldUpdateDisplayedSecond(positionMs: Long, lastDisplayedSecond: Long): Boolean {
        return displayedSecond(positionMs) != lastDisplayedSecond
    }

    /**
     * Converts a player or metadata duration in milliseconds into a safe non-negative duration.
     * Treats [C.TIME_UNSET] and any non-positive value as unknown (`0L`).
     */
    fun sanitizeDurationMs(durationMs: Long): Long {
        return if (durationMs == C.TIME_UNSET || durationMs <= 0L) 0L else durationMs
    }

    /**
     * Resolves the best known duration from the player and a cached/metadata fallback.
     */
    fun effectiveDurationMs(playerDurationMs: Long, fallbackDurationMs: Long): Long {
        val fromPlayer = sanitizeDurationMs(playerDurationMs)
        if (fromPlayer > 0L) {
            return fromPlayer
        }
        return sanitizeDurationMs(fallbackDurationMs)
    }

    /**
     * Converts a duration in milliseconds into a safe [android.widget.SeekBar] max value.
     */
    fun toSeekBarMax(durationMs: Long): Int {
        return sanitizeDurationMs(durationMs).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Converts a playback position in milliseconds into a safe [android.widget.SeekBar] progress value.
     */
    fun toSeekBarProgress(positionMs: Long, seekBarMax: Int): Int {
        if (positionMs <= 0L || seekBarMax <= 0) {
            return 0
        }
        return positionMs.coerceAtMost(seekBarMax.toLong()).toInt()
    }

    /**
     * Computes the target position for a forward or backward skip without collapsing to `0L`
     * when the container duration is unknown (`C.TIME_UNSET` or `0L`).
     */
    fun computeSkipResult(
        currentPosMs: Long,
        skipMs: Long,
        durationMs: Long,
        forward: Boolean,
    ): VideoSkipResult {
        val safeCurr = currentPosMs.coerceAtLeast(0L)
        val safeSkip = skipMs.coerceAtLeast(0L)
        val safeDuration = sanitizeDurationMs(durationMs)

        if (forward && safeDuration > 0L && safeCurr + safeSkip >= safeDuration) {
            return VideoSkipResult(targetPositionMs = safeDuration, reachedEnd = true)
        }

        val rawTarget = if (forward) safeCurr + safeSkip else safeCurr - safeSkip
        val clampedTarget = if (safeDuration > 0L) {
            rawTarget.coerceIn(0L, safeDuration)
        } else {
            rawTarget.coerceAtLeast(0L)
        }
        return VideoSkipResult(targetPositionMs = clampedTarget, reachedEnd = false)
    }

    /**
     * Computes whether playback has ended without treating [C.TIME_UNSET] (negative) as elapsed.
     */
    fun isVideoEnded(
        skippedToEnd: Boolean,
        playbackState: Int?,
        currentPosMs: Long,
        durationMs: Long,
    ): Boolean {
        if (skippedToEnd || playbackState == Player.STATE_ENDED) {
            return true
        }
        val safeDuration = sanitizeDurationMs(durationMs)
        return safeDuration > 0L && currentPosMs > 0L && currentPosMs >= safeDuration
    }

    /**
     * Returns true when a preview cover should be shown during visibility changes because the
     * video surface has not yet rendered a live frame or no TextureView is currently attached.
     */
    fun shouldShowPreviewCoverOnVisibilityChange(
        hasRenderedFirstFrame: Boolean,
        hasAttachedTextureView: Boolean,
    ): Boolean {
        return !hasRenderedFirstFrame || !hasAttachedTextureView
    }

    /**
     * Returns true when resuming playback on an already-rendered valid surface should reveal the
     * video surface immediately without waiting for a new [Player.Listener.onRenderedFirstFrame].
     */
    fun shouldRevealOnPlaybackResume(
        isFragmentVisible: Boolean,
        hasRenderedFirstFrame: Boolean,
        hasValidSurface: Boolean,
    ): Boolean {
        return isFragmentVisible && hasRenderedFirstFrame && hasValidSurface
    }

    /**
     * Returns true when an active, resumed, visible video page lost its surface while playing or
     * preparing to play and needs a fresh TextureView surface attached.
     */
    fun shouldRecoverLostSurface(
        isAdded: Boolean,
        isResumed: Boolean,
        isViewDestroyed: Boolean,
        isFragmentVisible: Boolean,
        isGesturePlayer: Boolean,
        isPanorama: Boolean,
        hasPlayer: Boolean,
        isPlayingOrPending: Boolean,
        hasValidSurface: Boolean,
    ): Boolean {
        return isAdded &&
            isResumed &&
            !isViewDestroyed &&
            isFragmentVisible &&
            !isGesturePlayer &&
            !isPanorama &&
            hasPlayer &&
            isPlayingOrPending &&
            !hasValidSurface
    }

    /**
     * Returns true when `onSurfaceTextureUpdated` still needs to check/reveal the live video
     * surface because the first frame has not rendered yet or the preview cover is still active.
     */
    fun needsSurfaceRevealCheck(
        hasRenderedFirstFrame: Boolean,
        isShowingDefaultPreview: Boolean,
        isPreviewVisible: Boolean,
    ): Boolean = !hasRenderedFirstFrame || isShowingDefaultPreview || isPreviewVisible

    /**
     * Returns true when swiping back onto a [org.fossify.gallery.fragments.VideoFragment] whose
     * player was detached should pre-warm `ExoPlayer` while the pager settles (only when returning
     * to a paused position so rapid flings across fresh autoplay videos do not churn codecs).
     */
    fun shouldPrewarmPlayerDuringScroll(
        isFragmentInitialized: Boolean,
        isGesturePlayer: Boolean,
        isPanorama: Boolean,
        hasPlayer: Boolean,
        positionAtPauseMs: Long,
    ): Boolean {
        return isFragmentInitialized &&
            !isGesturePlayer &&
            !isPanorama &&
            !hasPlayer &&
            positionAtPauseMs > 0L
    }

    /**
     * Safety-net check for [android.view.TextureView.SurfaceTextureListener.onSurfaceTextureUpdated]
     * to reveal the surface if a frame was delivered to the active texture while the preview cover
     * remained visible.
     */
    fun shouldRevealOnSurfaceTextureUpdated(
        isFragmentVisible: Boolean,
        isViewDestroyed: Boolean,
        hasPlayer: Boolean,
        isPlaying: Boolean,
        isPlayerPrepared: Boolean,
        playWhenReady: Boolean,
        hasValidSurface: Boolean,
        isMatchingTexture: Boolean,
    ): Boolean {
        return isFragmentVisible &&
            !isViewDestroyed &&
            hasPlayer &&
            (isPlaying || (isPlayerPrepared && playWhenReady)) &&
            hasValidSurface &&
            isMatchingTexture
    }

    /**
     * Returns true once a cached video frame snapshot is missing or older than [ttlMs].
     */
    fun isFrameCacheEntryExpired(
        capturedAtElapsedMs: Long?,
        nowElapsedMs: Long,
        ttlMs: Long = VIDEO_FRAME_CACHE_TTL_MS,
    ): Boolean {
        if (capturedAtElapsedMs == null || ttlMs <= 0L) {
            return true
        }
        val ageMs = nowElapsedMs - capturedAtElapsedMs
        return ageMs < 0L || ageMs >= ttlMs
    }

    /**
     * Returns true only when [cachedPositionMs] matches [capturePositionMs] within [toleranceMs].
     */
    fun isCachedFramePositionFresh(
        cachedPositionMs: Long?,
        capturePositionMs: Long,
        toleranceMs: Long = VIDEO_FRAME_POSITION_TOLERANCE_MS,
    ): Boolean {
        if (cachedPositionMs == null || toleranceMs < 0L) {
            return false
        }
        return abs(cachedPositionMs - capturePositionMs) <= toleranceMs
    }

    /**
     * Resolves the active non-negative playback position from init, pause, and current progress state.
     */
    fun resolvePlaybackPositionMs(
        positionWhenInitMs: Long,
        positionAtPauseMs: Long,
        currentTimeMs: Long,
    ): Long {
        return when {
            positionWhenInitMs > 0L -> positionWhenInitMs
            positionAtPauseMs > 0L -> positionAtPauseMs
            currentTimeMs > 0L -> currentTimeMs
            else -> 0L
        }
    }

    /**
     * Returns the frame timestamp in microseconds for Glide's `RequestOptions.frameOf(...)` when
     * resuming an unencrypted video from a positive restored position, or `null` when the default
     * frame should be used (position <= 0 or encrypted vault loaders that ignore `frameOf`).
     */
    fun resolvePreviewFrameTimeMicros(
        positionMs: Long,
        isEncrypted: Boolean,
    ): Long? {
        if (isEncrypted || positionMs <= 0L) {
            return null
        }
        return positionMs * MICROSECONDS_PER_MILLISECOND
    }

    /**
     * Returns true when [org.fossify.gallery.fragments.VideoFragment] is in a valid pre-render state
     * to start a Glide preview decode.
     */
    fun canLoadDefaultVideoPreview(
        isAdded: Boolean,
        isViewDestroyed: Boolean,
        isBindingInitialized: Boolean,
        hasRenderedFirstFrame: Boolean,
        isPlaying: Boolean,
    ): Boolean {
        if (!isAdded || isViewDestroyed || !isBindingInitialized) {
            return false
        }
        return !hasRenderedFirstFrame && !isPlaying
    }

    /**
     * Decides whether a preview thumbnail should be loaded when no cached snapshot exists and the
     * item is not a panorama. A thumbnail always beats a black screen.
     */
    fun shouldLoadDefaultVideoPreview(
        hasCachedFrame: Boolean,
        isPanorama: Boolean,
    ): Boolean {
        return !hasCachedFrame && !isPanorama
    }

    /**
     * Returns true when an asynchronously decoded preview drawable arrived after playback already
     * rendered a frame, started playing, obtained a cached snapshot, or the view was destroyed.
     */
    fun isDefaultVideoPreviewObsolete(
        isViewDestroyed: Boolean,
        isBindingInitialized: Boolean,
        hasRenderedFirstFrame: Boolean,
        isPlaying: Boolean,
        hasCachedFrame: Boolean,
    ): Boolean {
        if (isViewDestroyed || !isBindingInitialized) {
            return true
        }
        return hasRenderedFirstFrame || isPlaying || hasCachedFrame
    }

    /**
     * Keeps an existing preview drawable visible while no cached snapshot exists so the cover never
     * collapses to a black screen before playback renders.
     */
    fun shouldKeepExistingPreviewDrawable(
        hasCachedFrame: Boolean,
    ): Boolean {
        return !hasCachedFrame
    }

    /**
     * Clears the preview view before player init only when no drawable is shown and no default
     * preview Glide request is currently in flight.
     */
    fun shouldClearInFlightPreviewOnPlayerInit(
        hasPreviewDrawable: Boolean,
        isShowingDefaultPreview: Boolean,
    ): Boolean {
        return !hasPreviewDrawable && !isShowingDefaultPreview
    }

    /**
     * Returns true when becoming visible should drain a pending safety-net preview request or load
     * a missing cover when no frame has rendered yet.
     */
    fun shouldEnsureDefaultPreviewOnMenuVisible(
        isPendingPreview: Boolean,
        hasRenderedFirstFrame: Boolean,
        isBindingInitialized: Boolean,
        hasPreviewDrawable: Boolean,
        isShowingDefaultPreview: Boolean,
    ): Boolean {
        if (isPendingPreview) {
            return true
        }
        if (!isBindingInitialized || hasRenderedFirstFrame) {
            return false
        }
        return !hasPreviewDrawable && !isShowingDefaultPreview
    }

    /**
     * Returns [SeekParameters.CLOSEST_SYNC] while scrubbing so dragging jumps cleanly to keyframes
     * without decoding full GOPs, and [SeekParameters.EXACT] once released or during fixed skips.
     */
    @OptIn(UnstableApi::class)
    fun seekParametersForScrubState(isScrubbing: Boolean): SeekParameters {
        return if (isScrubbing) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT
    }

    /**
     * Bounds offscreen/onscreen video cover decode dimensions to at most 1080px on the longer edge
     * so Glide never stalls waiting for layout measurement during fast ViewPager swipes.
     */
    fun resolvePreviewTargetDimensions(screenWidth: Int, screenHeight: Int): Pair<Int, Int>? {
        if (screenWidth <= 0 || screenHeight <= 0) return null
        val maxEdge = maxOf(screenWidth, screenHeight)
        if (maxEdge <= PREVIEW_MAX_EDGE_PX) return screenWidth to screenHeight
        val scale = PREVIEW_MAX_EDGE_PX.toFloat() / maxEdge.toFloat()
        val w = (screenWidth * scale).toInt().coerceAtLeast(1)
        val h = (screenHeight * scale).toInt().coerceAtLeast(1)
        return w to h
    }

    /**
     * Keeps the paused TextureView and Surface attached on the single offscreen fragment that still
     * owns the shared ExoPlayer so returning to it never forces a MediaCodec output-surface swap.
     */
    fun shouldDetachOffscreenSurface(
        hasPlayer: Boolean,
        isUsingSharedPlayer: Boolean,
    ): Boolean = !hasPlayer || !isUsingSharedPlayer

    /**
     * Releases the shared player's surface on TextureView destruction only when the destroyed
     * SurfaceTexture is the fragment's active texture (or no active texture exists).
     */
    fun shouldReleaseSharedSurfaceForDestroyedTexture(
        destroyedMatchesActiveTexture: Boolean,
        hasActiveTexture: Boolean,
    ): Boolean = destroyedMatchesActiveTexture || !hasActiveTexture

    /**
     * Returns true when a visible, playing video still has its preview cover up or has not yet
     * rendered a frame and can attempt a surface/decoder resync.
     */
    @Suppress("LongParameterList")
    fun shouldTriggerRenderStallRecovery(
        isAdded: Boolean,
        isResumed: Boolean,
        isViewDestroyed: Boolean,
        isFragmentVisible: Boolean,
        hasPlayer: Boolean,
        isPlaying: Boolean,
        hasRenderedFirstFrame: Boolean,
        isPreviewVisible: Boolean,
        recoveryAttempts: Int,
    ): Boolean {
        return isAdded &&
            isResumed &&
            !isViewDestroyed &&
            isFragmentVisible &&
            hasPlayer &&
            isPlaying &&
            (!hasRenderedFirstFrame || isPreviewVisible) &&
            recoveryAttempts < MAX_RENDER_STALL_RECOVERIES
    }

    /**
     * Allows WebP disk caching only for default (frame 0) covers of unencrypted public videos.
     * Encrypted vault videos and mid-playback resume frames must never write to disk cache.
     */
    fun shouldDiskCacheVideoPreview(isEncrypted: Boolean, frameTimeMicros: Long?): Boolean {
        return !isEncrypted && frameTimeMicros == null
    }

    /** Playback position and rendered-frame counter now vs. the last frame-progress baseline. */
    data class VideoFrameSample(
        val positionMs: Long,
        val baselinePositionMs: Long,
        val frameCount: Long,
        val baselineFrameCount: Long,
    )

    /**
     * True when playback time keeps advancing while no new video frame is rendered (frozen image with
     * continuing audio). [playbackState] is `null` when there is no player.
     */
    fun isVideoFrameOutputStalled(
        isAdded: Boolean,
        isResumed: Boolean,
        isViewDestroyed: Boolean,
        isFragmentVisible: Boolean,
        isPlaying: Boolean,
        playWhenReady: Boolean,
        playbackState: Int?,
        hasVideoTrack: Boolean,
        sample: VideoFrameSample,
    ): Boolean {
        val isHostActive = isAdded && isResumed && !isViewDestroyed && isFragmentVisible
        val isPlayerActive = isPlaying && playWhenReady && playbackState == Player.STATE_READY
        val positionAdvanced = sample.positionMs - sample.baselinePositionMs >= VIDEO_FRAME_STALL_ADVANCE_MS
        val framesFrozen = sample.frameCount <= sample.baselineFrameCount
        return isHostActive && isPlayerActive && hasVideoTrack && positionAdvanced && framesFrozen
    }

    /**
     * Gates the destructive player + TextureView replacement so a failing decoder can never cause an
     * endless re-init loop and a locked/pending-reauth vault session is never re-opened by recovery.
     */
    fun canEscalateToFullPlayerReinit(
        isFragmentVisible: Boolean,
        isResumed: Boolean,
        isViewDestroyed: Boolean,
        fullReinitAttempts: Int,
        isEncrypted: Boolean,
        isVaultReady: Boolean,
    ): Boolean {
        return isFragmentVisible &&
            isResumed &&
            !isViewDestroyed &&
            fullReinitAttempts < MAX_FULL_RENDER_REINITS &&
            (!isEncrypted || isVaultReady)
    }

    /** True when the position delta since the last tick is a seek/loop rather than natural playback. */
    fun isPositionDiscontinuity(
        positionMs: Long,
        lastPositionMs: Long,
        elapsedWallMs: Long,
        playbackSpeed: Float,
    ): Boolean {
        val expectedAdvance = (elapsedWallMs * playbackSpeed.coerceAtLeast(1f)).toLong()
        return positionMs < lastPositionMs || positionMs - lastPositionMs > expectedAdvance + MILLIS_PER_SECOND / 2
    }
}
