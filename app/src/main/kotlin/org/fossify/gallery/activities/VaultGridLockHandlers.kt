package org.fossify.gallery.activities

import org.fossify.commons.extensions.beGone
import org.fossify.gallery.extensions.captureScrollOffset
import org.fossify.gallery.extensions.restoreScrollOffset
import org.fossify.gallery.helpers.VaultSessionManager

internal fun MainActivity.scrubVaultDirectoriesOnLock() {
    if (mNeedsVaultReloadAfterLock || !isVaultSessionSurface()) {
        return
    }
    if (isDestroyed || isFinishing) {
        return
    }
    mPendingVaultScrollOffset = binding.directoriesGrid.captureScrollOffset()
    if (binding.mainMenu.isSearchOpen) {
        val currentQuery = binding.mainMenu.getCurrentQuery()
        mEncryptedVaultSearchQuery = encryptVaultSearchQueryForLock(this, currentQuery)
    } else {
        mEncryptedVaultSearchQuery = null
    }
    mFetchGeneration.incrementAndGet()
    synchronized(mFetcherLock) {
        mLastMediaFetcher?.shouldStop = true
    }
    scrubRecyclerViewImageBitmaps(this, binding.directoriesGrid)
    mDirs.clear()
    mDirsIgnoringSearch.clear()
    mLoadedInitialPhotos = false
    if (binding.mainMenu.isSearchOpen) {
        clearToolbarSearchFieldText()
        binding.directoriesSwitchSearching.beGone()
    }
    binding.directoriesGrid.adapter = null
    mNeedsVaultReloadAfterLock = true
}

internal fun MainActivity.consumeVaultReloadAfterLockOnResume(): Boolean {
    if (!mNeedsVaultReloadAfterLock) {
        return false
    }
    if (VaultSessionManager.isReauthPending() || !isVaultSessionUnlocked()) {
        return false
    }
    mNeedsVaultReloadAfterLock = false
    val decryptedQuery = decryptVaultSearchQueryAfterUnlock(mEncryptedVaultSearchQuery)
    mEncryptedVaultSearchQuery = null
    if (!decryptedQuery.isNullOrEmpty()) {
        mPendingVaultSearchQueryToRestore = decryptedQuery
    }
    return true
}

internal fun MainActivity.applyPendingVaultRestoreAfterAdapterCreated() {
    val pendingOffset = mPendingVaultScrollOffset
    if (pendingOffset != null && mDirs.isNotEmpty()) {
        mPendingVaultScrollOffset = null
        binding.directoriesGrid.restoreScrollOffset(pendingOffset.first, pendingOffset.second)
    }
    val pendingQuery = mPendingVaultSearchQueryToRestore
    if (!pendingQuery.isNullOrEmpty() && mDirsIgnoringSearch.isNotEmpty()) {
        mPendingVaultSearchQueryToRestore = null
        restoreToolbarSearchFieldText(pendingQuery)
    }
}

internal fun MediaActivity.scrubVaultMediaGridOnLock() {
    if (mNeedsVaultReloadAfterLock || !isVaultSessionSurface()) {
        return
    }
    if (isDestroyed || isFinishing) {
        return
    }
    mPendingVaultScrollOffset = binding.mediaGrid.captureScrollOffset()
    if (mLastSearchedText.isNotEmpty()) {
        mEncryptedVaultSearchQuery = encryptVaultSearchQueryForLock(this, mLastSearchedText)
        mLastSearchedText = ""
        clearToolbarSearchFieldText()
    } else {
        mEncryptedVaultSearchQuery = null
    }
    mCurrAsyncTask?.stopFetching()
    scrubRecyclerViewImageBitmaps(this, binding.mediaGrid)
    clearVaultGridMetadata()
    mNeedsVaultReloadAfterLock = true
}

internal fun MediaActivity.consumeVaultReloadAfterLockOnResume() {
    if (!mNeedsVaultReloadAfterLock) {
        return
    }
    if (VaultSessionManager.isReauthPending() || !isVaultSessionUnlocked()) {
        return
    }
    mNeedsVaultReloadAfterLock = false
    val decryptedQuery = decryptVaultSearchQueryAfterUnlock(mEncryptedVaultSearchQuery)
    mEncryptedVaultSearchQuery = null
    if (!decryptedQuery.isNullOrEmpty()) {
        mLastSearchedText = decryptedQuery
        restoreToolbarSearchFieldText(decryptedQuery)
    }
}

internal fun MediaActivity.applyPendingVaultGridRestoreAfterAdapterCreated() {
    val pendingOffset = mPendingVaultScrollOffset
    if (pendingOffset != null && MediaActivity.mMedia.isNotEmpty()) {
        mPendingVaultScrollOffset = null
        binding.mediaGrid.restoreScrollOffset(pendingOffset.first, pendingOffset.second)
    }
    if (mLastSearchedText.isNotEmpty() && MediaActivity.mMedia.isNotEmpty()) {
        searchQueryChanged(mLastSearchedText)
    }
}

internal fun SearchActivity.scrubVaultSearchOnLock() {
    if (mNeedsVaultReloadAfterLock || !mIsVaultFilesView) {
        return
    }
    if (isDestroyed || isFinishing) {
        return
    }
    mPendingVaultScrollOffset = binding.searchGrid.captureScrollOffset()
    if (mLastSearchedText.isNotEmpty()) {
        mEncryptedVaultSearchQuery = encryptVaultSearchQueryForLock(this, mLastSearchedText)
        mLastSearchedText = ""
        clearToolbarSearchFieldText()
    } else {
        mEncryptedVaultSearchQuery = null
    }
    mCurrAsyncTask?.stopFetching()
    scrubRecyclerViewImageBitmaps(this, binding.searchGrid)
    mAllMedia = ArrayList()
    binding.searchGrid.adapter = null
    mNeedsVaultReloadAfterLock = true
}

internal fun SearchActivity.maybeReloadVaultSearchOnResume() {
    if (!mNeedsVaultReloadAfterLock || !mIsVaultFilesView) {
        return
    }
    if (VaultSessionManager.isReauthPending() || !isVaultSessionUnlocked()) {
        return
    }
    mNeedsVaultReloadAfterLock = false
    val decryptedQuery = decryptVaultSearchQueryAfterUnlock(mEncryptedVaultSearchQuery)
    mEncryptedVaultSearchQuery = null
    if (!decryptedQuery.isNullOrEmpty()) {
        mLastSearchedText = decryptedQuery
        restoreToolbarSearchFieldText(decryptedQuery)
    }
    getAllMedia()
}
