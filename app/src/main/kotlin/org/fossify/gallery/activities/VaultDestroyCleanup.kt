package org.fossify.gallery.activities

import org.fossify.gallery.helpers.CryptoManager

internal fun ViewPagerActivity.scrubVaultPagerOnDestroy() {
    val hasEncryptedItems = mMediaFiles.any { CryptoManager.isEncryptedFile(it.path) }
    if (!isVaultSessionSurface() && !hasEncryptedItems) {
        return
    }
    binding.viewPager.removeOnPageChangeListener(this)
    binding.viewPager.adapter = null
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
    scrubRecyclerViewImageBitmaps(this, binding.mediaGrid)
    binding.mediaGrid.adapter = null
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
    scrubRecyclerViewImageBitmaps(this, binding.directoriesGrid)
    mDirs.clear()
    mDirsIgnoringSearch.clear()
    binding.directoriesGrid.adapter = null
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
    scrubRecyclerViewImageBitmaps(this, binding.searchGrid)
    mAllMedia.clear()
    binding.searchGrid.adapter = null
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
    mMedium = null
    mNeedsVaultTitleRestore = false
}
