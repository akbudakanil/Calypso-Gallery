package org.fossify.gallery

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.ViewGroup
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.gallery.activities.AppUnlockActivity
import org.fossify.gallery.activities.SettingsActivity
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.activities.SplashActivity
import org.fossify.gallery.activities.VaultLockActivity
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.RandomOrderManager
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.media.IsolatedDecoderClient

private const val ANDROID_17_API_LEVEL = 37

internal fun Activity.shouldSkipPrivacyCurtain(): Boolean =
    isFinishing ||
        isDestroyed ||
        this is VaultLockActivity ||
        this is AppUnlockActivity ||
        this is SplashActivity ||
        isExternalContentIntent()

internal fun Activity.applyPrivacyCurtain(
    decorView: ViewGroup,
    contentView: View?,
    existingCurtain: View?,
) {
    if (contentView != null && contentView.visibility != View.INVISIBLE) {
        contentView.visibility = View.INVISIBLE
    }
    if (existingCurtain == null) {
        val curtain = View(this).apply {
            tag = App.PRIVACY_CURTAIN_TAG
            setBackgroundColor(getProperBackgroundColor())
            isClickable = true
            isFocusable = true
        }
        decorView.addView(
            curtain,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }
}

/**
 * Draws an opaque visual curtain when a vault surface loses top-resumed status
 * (e.g. Android 15 Pixel Launcher live Recents keeps the Activity at mResumed=true
 * without calling onStop()), skipping the visual curtain only during explicit
 * internal-package Activity transitions (~350 ms) so album/media open animations
 * remain smooth. Schedules a debounced background lock regardless of the transition
 * grace flag so Android 15 Recents matches Android 13.
 */
internal fun App.onActivityTopResumedChanged(activity: Activity, isTopResumed: Boolean) {
    if (activity.shouldSkipPrivacyCurtain()) return
    if (isTopResumed) {
        recentsLockController.onActivityTopResumed(activity)
        syncPrivacyCurtain(activity)
        maybeLaunchVaultLockScreen(activity)
        return
    }
    recentsLockController.onActivityLostTopResumed(activity)
    if (activity.isChangingConfigurations || VaultSessionManager.isExternalSafPickerActive()) return
    val isVaultSurface = (activity as? SimpleActivity)?.isVaultSessionSurface() == true
    if (!isVaultSurface || !CryptoManager.isVaultUnlocked) return
    if (!recentsLockController.isWithinInternalTransition()) {
        val decorView = activity.window?.decorView as? ViewGroup ?: return
        val contentView = activity.findViewById<View>(android.R.id.content)
        val existingCurtain = decorView.findViewWithTag<View>(App.PRIVACY_CURTAIN_TAG)
        activity.applyPrivacyCurtain(decorView, contentView, existingCurtain)
    }
    if (activity !is SettingsActivity) {
        recentsLockController.scheduleRecentsLockIfNeeded {
            // Matches onActivityStopped() so Android 15 live Recents locks consistently with Android 13.
            VaultSessionManager.onAppBackgrounded(this)
            IsolatedDecoderClient.onAppBackgrounded(this)
            RandomOrderManager.onAppBackgrounded()
            syncPrivacyCurtainForTrackedActivities()
        }
    }
}

/**
 * Android 17 (API 37+) fallback visual curtain: under live Recents the Activity may stay
 * mResumed=true with mHasWindowFocus=false without firing onTopResumedActivityChanged(false).
 * Intentionally visual-only (no 2 s lock timer) so reading an in-app AlertDialog never locks
 * the vault; HOME / app switch / screen-off still wipe VMK/KEK via onStop() / ACTION_SCREEN_OFF.
 */
internal fun App.onActivityWindowFocusChanged(activity: Activity, hasFocus: Boolean) {
    if (Build.VERSION.SDK_INT < ANDROID_17_API_LEVEL) return
    if (activity.shouldSkipPrivacyCurtain() || activity is SettingsActivity) return
    if (hasFocus) {
        syncPrivacyCurtain(activity)
        return
    }
    if (activity.isChangingConfigurations || VaultSessionManager.isExternalSafPickerActive()) return
    val isVaultSurface = (activity as? SimpleActivity)?.isVaultSessionSurface() == true
    if (!isVaultSurface || !CryptoManager.isVaultUnlocked || recentsLockController.isWithinInternalTransition()) return
    val decorView = activity.window?.decorView as? ViewGroup ?: return
    val contentView = activity.findViewById<View>(android.R.id.content)
    val existingCurtain = decorView.findViewWithTag<View>(App.PRIVACY_CURTAIN_TAG)
    activity.applyPrivacyCurtain(decorView, contentView, existingCurtain)
}
