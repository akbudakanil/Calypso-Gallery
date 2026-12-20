@file:androidx.annotation.OptIn(markerClass = [UnstableApi::class])

package org.fossify.gallery.activities

import android.graphics.SurfaceTexture
import android.net.Uri
import android.view.Surface
import android.view.View
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import org.fossify.commons.extensions.getFilenameFromUri
import org.fossify.gallery.helpers.CryptoManager
import java.io.File
import org.fossify.gallery.helpers.EncryptedMediaDataSource
import org.fossify.gallery.helpers.SeekIndexCacheKey
import org.fossify.gallery.helpers.SeekableExtractorsFactory
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.vault.VaultExoLoadControlFactory
import org.fossify.gallery.helpers.vault.VaultLockAwarePlayer
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry

internal fun VideoPlayerActivity.createPlayerMediaSource(
    uri: Uri,
    rawPath: String,
    cachePath: String,
): Pair<MediaSource, Boolean> {
    val extractorsFactory = SeekableExtractorsFactory(SeekIndexCacheKey.fromPath(cachePath))
    val isEncrypted = CryptoManager.isEncryptedFile(rawPath)
    mEncryptedDataSourceFactory?.release()
    mEncryptedDataSourceFactory = null

    val mediaSource: MediaSource = if (isEncrypted) {
        val factory = EncryptedMediaDataSource.Factory()
        mEncryptedDataSourceFactory = factory
        ProgressiveMediaSource.Factory(factory, extractorsFactory)
            .createMediaSource(MediaItem.fromUri(uri))
    } else {
        val factory = DefaultDataSource.Factory(applicationContext)
        ProgressiveMediaSource.Factory(factory, extractorsFactory)
            .createMediaSource(MediaItem.fromUri(uri))
    }
    return mediaSource to isEncrypted
}

internal fun buildStandaloneVideoLoadControl(isEncrypted: Boolean): LoadControl {
    return VaultExoLoadControlFactory.createLoadControl(
        isEncrypted = isEncrypted,
        fastStart = false,
    )
}

internal fun VideoPlayerActivity.registerVaultPlaybackLockHook(isEncrypted: Boolean) {
    unregisterVaultPlaybackLockHook()
    if (!isEncrypted) {
        return
    }
    val listener = object : VaultLockAwarePlayer {
        override fun onVaultLockedTeardown() {
            handleVaultLockedTeardown()
        }
    }
    mVaultLockListener = listener
    VaultPlaybackSessionRegistry.registerPlayer(listener)
}

internal fun VideoPlayerActivity.unregisterVaultPlaybackLockHook() {
    mVaultLockListener?.let { VaultPlaybackSessionRegistry.unregisterPlayer(it) }
    mVaultLockListener = null
}

internal fun VideoPlayerActivity.handleVaultLockedTeardown() {
    if (isFinishing || isDestroyed) {
        return
    }
    val rawPath = mUri?.path ?: ""
    if (!CryptoManager.isEncryptedFile(rawPath)) {
        return
    }
    val playerPos = mExoPlayer?.currentPosition?.takeIf { it > 0L }
    if (playerPos != null) {
        mCurrTime = playerPos
    }
    mNeedsVaultReload = true
    mIsPlaying = false
    stopProgressTimer()
    mTimerHandler.removeCallbacksAndMessages(null)
    mPlayWhenReadyHandler.removeCallbacksAndMessages(null)
    releaseExoPlayer()
    binding.videoSurface.visibility = View.INVISIBLE
    binding.videoToolbar.title = ""
    updatePlayPauseIconForLockedTeardown()
}

internal fun VideoPlayerActivity.maybeReloadEncryptedPlayerOnResume() {
    if (!mNeedsVaultReload || mExoPlayer != null) {
        return
    }
    if (VaultSessionManager.isReauthPending() || !CryptoManager.isVaultUnlocked) {
        return
    }
    mNeedsVaultReload = false
    val rawPath = mUri?.path.orEmpty()
    if (CryptoManager.isEncryptedFile(rawPath)) {
        binding.videoToolbar.title = CryptoManager.readMetadata(File(rawPath))?.originalName
            ?: mUri?.let { getFilenameFromUri(it) }.orEmpty()
    }
    binding.videoSurface.visibility = View.VISIBLE
    initExoPlayer()
    val surfaceTexture: SurfaceTexture? = if (binding.videoSurface.isAvailable) {
        binding.videoSurface.surfaceTexture
    } else {
        null
    }
    if (surfaceTexture != null) {
        mExoPlayer?.setVideoSurface(Surface(surfaceTexture))
    }
}
