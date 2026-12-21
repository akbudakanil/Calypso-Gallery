package org.fossify.gallery.activities

import android.graphics.Color
import android.text.Html
import android.view.View
import androidx.fragment.app.FragmentStatePagerAdapter
import androidx.viewpager.widget.PagerAdapter
import org.fossify.commons.extensions.toHex
import org.fossify.gallery.adapters.MyPagerAdapter
import org.fossify.gallery.fragments.PhotoFragment
import org.fossify.gallery.fragments.VideoFragment
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.MEDIUM
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.getDisplayName

internal fun MyPagerAdapter.scrubForVaultLock() {
    media.clear()
    preservedFragment = null
    preservedNewPosition = PagerAdapter.POSITION_NONE
    for (fragment in fragments.values.toList()) {
        fragment.arguments?.remove(MEDIUM)
        fragment.arguments?.clear()
        fragment.listener = null
        when (fragment) {
            is PhotoFragment -> if (fragment.isMediumInitialized()) {
                fragment.mMedium.name = ""
            }
            is VideoFragment -> {
                fragment.mFrameStallState.reset()
                if (fragment.isBindingReady()) {
                    fragment.mMedium.name = ""
                }
            }
        }
    }
    fragments.clear()
    runCatching {
        val mFragmentsField = FragmentStatePagerAdapter::class.java.getDeclaredField("mFragments").apply {
            isAccessible = true
        }
        (mFragmentsField.get(this) as? ArrayList<*>)?.clear()
    }
    runCatching {
        val mSavedStateField = FragmentStatePagerAdapter::class.java.getDeclaredField("mSavedState").apply {
            isAccessible = true
        }
        (mSavedStateField.get(this) as? ArrayList<*>)?.clear()
    }
}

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
    mMedium?.name = ""
    scrubSupportFragmentsForVaultLock(this, removeFromManager = false)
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
        mMedium?.name = displayName
        binding.fragmentViewerToolbar.title = Html.fromHtml("<font color='${Color.WHITE.toHex()}'>$displayName</font>")
    }
}
