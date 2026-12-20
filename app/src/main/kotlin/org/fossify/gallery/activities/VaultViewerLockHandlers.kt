package org.fossify.gallery.activities

import android.graphics.Color
import android.text.Html
import android.view.View
import org.fossify.commons.extensions.toHex
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.getDisplayName

internal fun ViewPagerActivity.scrubVaultPagerOnLock() {
    if (mNeedsVaultReloadAfterLock || !isVaultSessionSurface()) {
        return
    }
    if (isDestroyed || isFinishing) {
        return
    }
    mMediaPrefetcher.clear(this)
    detachVaultPagerMetadata()
    mNeedsVaultReloadAfterLock = true
}

internal fun ViewPagerActivity.maybeReloadVaultPagerOnResume() {
    if (!mNeedsVaultReloadAfterLock) {
        return
    }
    if (VaultSessionManager.isReauthPending() || !isVaultSessionUnlocked()) {
        return
    }
    mNeedsVaultReloadAfterLock = false
    binding.viewPager.visibility = View.VISIBLE
    refreshViewPager(refetchPosition = true)
}

internal fun PhotoVideoActivity.scrubVaultSingleViewerOnLock() {
    if (mNeedsVaultTitleRestore || !isVaultSessionSurface()) {
        return
    }
    if (isDestroyed || isFinishing) {
        return
    }
    binding.fragmentViewerToolbar.title = ""
    mNeedsVaultTitleRestore = true
}

internal fun PhotoVideoActivity.maybeRestoreVaultSingleViewerTitleOnResume() {
    if (!mNeedsVaultTitleRestore || !isVaultSessionSurface()) {
        return
    }
    if (VaultSessionManager.isReauthPending() || !CryptoManager.isVaultUnlocked) {
        return
    }
    mNeedsVaultTitleRestore = false
    val path = mUri?.path.orEmpty()
    if (path.isNotEmpty()) {
        val displayName = CryptoManager.getDisplayName(path)
        binding.fragmentViewerToolbar.title = Html.fromHtml("<font color='${Color.WHITE.toHex()}'>$displayName</font>")
    }
}
