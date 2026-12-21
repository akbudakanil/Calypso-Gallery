package org.fossify.gallery.activities

import org.fossify.gallery.adapters.MyPagerAdapter
import org.fossify.gallery.helpers.CryptoManager

internal fun ViewPagerActivity.scrubVaultPagerOnDestroy() {
    val hasEncryptedItems = mMediaFiles.any { CryptoManager.isEncryptedFile(it.path) }
    if (!isVaultSessionSurface() && !hasEncryptedItems) {
        return
    }
    mCurrMediaTask?.stopFetching()
    mCurrMediaTask = null
    mSlideshowHandler.removeCallbacksAndMessages(null)
    mOrientationCallbacks.clear()
    mOngoingOrientationRequests.clear()
    mDeferredPlayerReleases.clear()
    binding.viewPager.removeOnPageChangeListener(this)
    val previousAdapter = binding.viewPager.adapter as? MyPagerAdapter
    binding.viewPager.adapter = null
    previousAdapter?.scrubForVaultLock()
    scrubSupportFragmentsForVaultLock(this, removeFromManager = true)
    binding.mediumViewerToolbar.title = ""
    mMediaFiles.clear()
    mSlideshowMedia.clear()
    mVideoPlaybackPositions.clear()
    mHasCachedAlbumMedia = false
    mNeedsVaultReloadAfterLock = false
}

internal fun MediaActivity.scrubVaultMediaGridOnDestroy() {
    if (!isVaultSessionSurface()) {
        return
    }
    mCurrAsyncTask?.stopFetching()
    mCurrAsyncTask = null
    scrubRecyclerViewVaultState(this, binding.mediaGrid)
    mCurrentAlbumDisplayName = ""
    mLastSearchedText = ""
    mEncryptedVaultSearchQuery = null
    mPendingVaultScrollOffset = null
    mNeedsVaultReloadAfterLock = false
    if (!isChangingConfigurations && isFinishing) {
        purgeEncryptedStaticMediaCache()
    }
}

internal fun MainActivity.scrubVaultDirectoriesOnDestroy() {
    if (!isVaultSessionSurface()) {
        return
    }
    scrubRecyclerViewVaultState(this, binding.directoriesGrid)
    mDirs.clear()
    mDirsIgnoringSearch.clear()
    mEncryptedVaultSearchQuery = null
    mPendingVaultSearchQueryToRestore = null
    mPendingVaultScrollOffset = null
    mNeedsVaultReloadAfterLock = false
}

internal fun SearchActivity.scrubVaultSearchOnDestroy() {
    if (!mIsVaultFilesView) {
        return
    }
    mCurrAsyncTask?.stopFetching()
    mCurrAsyncTask = null
    scrubRecyclerViewVaultState(this, binding.searchGrid)
    mAllMedia.clear()
    mLastSearchedText = ""
    mEncryptedVaultSearchQuery = null
    mPendingVaultScrollOffset = null
    mNeedsVaultReloadAfterLock = false
}

internal fun PhotoVideoActivity.scrubVaultSingleViewerOnDestroy() {
    if (!isVaultSessionSurface()) {
        return
    }
    binding.fragmentViewerToolbar.title = ""
    mMedium?.name = ""
    mMedium = null
    scrubSupportFragmentsForVaultLock(this, removeFromManager = false)
    mNeedsVaultTitleRestore = false
}
