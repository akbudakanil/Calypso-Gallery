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

internal fun VideoFragment.releaseWedgedPlayerForRecovery() {
    val fragmentListener = listener
    if (mUsingSharedPlayer && fragmentListener != null) {
        fragmentListener.destroySharedExoPlayerIfOwnedBy(this)
    }
    if (mExoPlayer != null) {
        releaseExoPlayer(allowDefer = false)
    }
}

/** Drops the TextureView together with its SurfaceTexture and attaches a brand-new one. */
internal fun VideoFragment.replaceTextureViewForRecovery() {
    val oldView = mTextureView
    if (oldView != null) {
        oldView.surfaceTextureListener = null
        if (isBindingReady()) {
            binding.videoSurfaceFrame.removeView(oldView)
        }
    }
    mTextureView = null
    mVideoSurface?.release()
    mVideoSurface = null
    mVideoSurfaceTexture = null
    mHasRenderedFirstFrame = false
    ensureTextureViewAttached()
}

/**
 * The TextureView destroyed its SurfaceTexture while a PixelCopy readback is in flight. The player must
 * never stay bound to a Surface backed by that texture, but the texture itself is kept until the readback
 * finishes ([VideoFragment.mCapturePendingTexture]). The Surface object is only dropped, not released, so
 * the in-flight copy can still complete.
 */
internal fun VideoFragment.handleDestroyedSurfaceDuringCapture(surface: SurfaceTexture, isActiveSurface: Boolean) {
    if (isActiveSurface) {
        mExoPlayer?.setVideoSurface(null)
        mVideoSurface = null
        mVideoSurfaceTexture = null
    }
    mCapturePendingTexture = surface
}

/**
 * When a non-shared player's active TextureView is destroyed, detach the player from the dying
 * SurfaceTexture immediately so the decoder cannot keep rendering into an orphaned buffer while
 * still deferring SurfaceTexture release until the player releases or attaches a fresh surface.
 */
internal fun VideoFragment.handleDestroyedNonSharedSurface(surface: SurfaceTexture, isActiveSurface: Boolean) {
    if (isActiveSurface) {
        mExoPlayer?.setVideoSurface(null)
        mVideoSurface?.release()
        mVideoSurface = null
        mVideoSurfaceTexture = null
    }
    mDeferredSurfaceTexture = surface
}

/** Ignores stale surface callbacks from a TextureView that has already been replaced or detached. */
internal fun VideoFragment.handleSurfaceTextureAvailable(surface: SurfaceTexture) {
    if (surface !== mTextureView?.surfaceTexture) {
        return
    }
    mExoPlayer?.let { player ->
        attachSurface(player, surface)
        scheduleWatchdogAfterSurfaceAttach(player)
    }
}
