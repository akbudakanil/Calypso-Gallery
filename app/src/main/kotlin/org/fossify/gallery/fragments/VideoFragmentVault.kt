@file:androidx.annotation.OptIn(markerClass = [UnstableApi::class])

package org.fossify.gallery.fragments

import androidx.media3.common.util.UnstableApi
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.vault.VaultLockAwarePlayer
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry

internal fun VideoFragment.isEncryptedVideoFile(): Boolean =
    CryptoManager.isEncryptedFile(mMedium.path)

internal fun VideoFragment.releaseVaultDataSourceFactory() {
    mEncryptedDataSourceFactory?.release()
    mEncryptedDataSourceFactory = null
}

internal fun VideoFragment.registerVaultPlaybackLockHook() {
    unregisterVaultPlaybackLockHook()
    val lockListener = object : VaultLockAwarePlayer {
        override fun onVaultLockedTeardown() {
            handleVaultLockedTeardown()
        }
    }
    mVaultLockListener = lockListener
    VaultPlaybackSessionRegistry.registerPlayer(lockListener)
}

internal fun VideoFragment.unregisterVaultPlaybackLockHook() {
    mVaultLockListener?.let { VaultPlaybackSessionRegistry.unregisterPlayer(it) }
    mVaultLockListener = null
}

internal fun VideoFragment.handleVaultLockedTeardown() {
    if (!isEncryptedVideoFile() || mIsViewDestroyed) {
        return
    }
    mExoPlayer?.let { player ->
        val pos = if (videoEnded()) 0L else player.currentPosition.coerceAtLeast(0L)
        mPositionAtPause = pos
        mCurrTime = pos
        listener?.saveVideoPlaybackPosition(mMedium.path, pos)
    }
    mReloadAfterVaultLock = true
    mPendingFrameCaptureOnIdle = false
    releaseVaultDataSourceFactory()
    if (mUsingSharedPlayer) {
        detachFromSharedPlayer()
        listener?.releaseSharedExoPlayerOwnership(this)
    } else {
        releaseExoPlayer(allowDefer = false)
    }
}
