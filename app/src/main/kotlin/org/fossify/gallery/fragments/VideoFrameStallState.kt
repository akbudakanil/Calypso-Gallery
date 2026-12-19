package org.fossify.gallery.fragments

import android.view.Surface
import androidx.media3.exoplayer.ExoPlayer
import org.fossify.gallery.helpers.VideoPlaybackUtils

/** Frame-progress bookkeeping for the mid-playback frozen-frame monitor. */
internal class VideoFrameStallState {
    var fullReinitAttempts = 0
    var textureFrameCount = 0L
    var runnable: Runnable? = null
    private var player: ExoPlayer? = null
    private var surface: Surface? = null
    private var hasBaseline = false
    private var baselinePositionMs = 0L
    private var baselineFrameCount = 0L
    private var lastTickPositionMs = 0L
    private var lastTickUptimeMs = 0L

    fun reset() {
        textureFrameCount = 0L
        hasBaseline = false
        player = null
        surface = null
    }

    fun setBaseline(player: ExoPlayer?, surface: Surface?, positionMs: Long, frameCount: Long) {
        this.player = player
        this.surface = surface
        hasBaseline = true
        baselinePositionMs = positionMs
        baselineFrameCount = frameCount
    }

    fun isBaselineFor(player: ExoPlayer, surface: Surface?): Boolean =
        hasBaseline && this.player === player && this.surface === surface

    fun sample(positionMs: Long, frameCount: Long) = VideoPlaybackUtils.VideoFrameSample(
        positionMs = positionMs,
        baselinePositionMs = baselinePositionMs,
        frameCount = frameCount,
        baselineFrameCount = baselineFrameCount,
    )

    /** Records this tick and returns true when the position jumped (seek / loop) since the previous one. */
    fun markTick(positionMs: Long, uptimeMs: Long, speed: Float): Boolean {
        val jumped = hasBaseline && VideoPlaybackUtils.isPositionDiscontinuity(
            positionMs = positionMs,
            lastPositionMs = lastTickPositionMs,
            elapsedWallMs = uptimeMs - lastTickUptimeMs,
            playbackSpeed = speed,
        )
        lastTickPositionMs = positionMs
        lastTickUptimeMs = uptimeMs
        return jumped
    }

    fun frameCountBelowBaseline(frameCount: Long) = frameCount < baselineFrameCount

    fun frameCountAdvanced(frameCount: Long) = frameCount > baselineFrameCount
}
