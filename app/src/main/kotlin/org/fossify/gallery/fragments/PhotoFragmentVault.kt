package org.fossify.gallery.fragments

import android.graphics.drawable.BitmapDrawable
import com.bumptech.glide.Glide
import org.fossify.commons.extensions.beGone
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.MEDIUM
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.vault.VaultLockAwareSurface
import org.fossify.gallery.helpers.vault.VaultSurfaceLockRegistry

internal fun PhotoFragment.isEncryptedPhotoFile(): Boolean =
    isMediumInitialized() && CryptoManager.isEncryptedFile(mMedium.path)

internal fun PhotoFragment.registerVaultPhotoLockHook() {
    unregisterVaultPhotoLockHook()
    if (!isEncryptedPhotoFile()) {
        return
    }
    val surface = object : VaultLockAwareSurface {
        override fun onVaultLockedScrub() {
            handleVaultLockedPhotoScrub()
        }
    }
    mVaultLockSurface = surface
    VaultSurfaceLockRegistry.register(surface)
}

internal fun PhotoFragment.unregisterVaultPhotoLockHook() {
    mVaultLockSurface?.let { VaultSurfaceLockRegistry.unregister(it) }
    mVaultLockSurface = null
}

internal fun PhotoFragment.handleVaultLockedPhotoScrub() {
    if (mNeedsVaultReload || !isEncryptedPhotoFile()) {
        return
    }
    if (view == null || !isBindingReady()) {
        return
    }
    mLoadZoomableViewHandler.removeCallbacksAndMessages(null)
    mPendingDeferredLoadRunnable = null
    mZoomableViewRunnable = null
    mGifLoadGeneration++
    mIsLoadingGif = false
    mHasStartedImageLoad = false
    mHasFullImageLoaded = false
    mIsSubsamplingVisible = false
    mNeedsVaultReload = true

    clearIsolatedGifDrawable()
    scrubGestureImageBitmap()
    runCatching { binding.subsamplingView.recycle() }
    binding.subsamplingView.beGone()
    binding.photoDetails.text = ""
    binding.photoDetails.beGone()
    arguments?.remove(MEDIUM)
    mMedium.name = ""
}

internal fun PhotoFragment.maybeReloadEncryptedPhotoOnResume() {
    if (!mNeedsVaultReload || !isEncryptedPhotoFile() || !isBindingReady()) {
        return
    }
    if (VaultSessionManager.isReauthPending() || !CryptoManager.isVaultUnlocked) {
        return
    }
    mNeedsVaultReload = false
    loadImage()
    initExtendedDetails()
}

private fun PhotoFragment.scrubGestureImageBitmap() {
    val imageView = binding.gesturesView
    val bitmap = (imageView.drawable as? BitmapDrawable)?.bitmap
    if (isAdded && context != null) {
        runCatching { Glide.with(requireContext()).clear(imageView) }
    }
    imageView.setImageDrawable(null)
    if (bitmap != null && !bitmap.isRecycled && bitmap.isMutable) {
        runCatching { bitmap.eraseColor(0) }
    }
}
