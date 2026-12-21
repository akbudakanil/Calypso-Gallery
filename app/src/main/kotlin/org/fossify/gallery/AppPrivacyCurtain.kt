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
import org.fossify.gallery.helpers.InAppDialogTracker
import org.fossify.gallery.helpers.RandomOrderManager
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.media.IsolatedDecoderClient
import java.lang.ref.WeakReference

private const val ANDROID_17_API_LEVEL = 37

internal fun App.triggerLiveRecentsLock() {
    // Matches onActivityStopped() so Android 15/17 live Recents lock consistently with Android 13.
    VaultSessionManager.onAppBackgrounded(this)
    IsolatedDecoderClient.onAppBackgrounded(this)
    RandomOrderManager.onAppBackgrounded()
    syncPrivacyCurtainForTrackedActivities()
}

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
        recentsLockController.scheduleRecentsLockIfNeeded(requireNoTopResumed = true) {
            triggerLiveRecentsLock()
        }
    }
}

private fun App.canApplyWindowFocusFallback(activity: Activity): Boolean {
    val isVaultSurface = (activity as? SimpleActivity)?.isVaultSessionSurface() == true
    return isVaultSurface &&
        CryptoManager.isVaultUnlocked &&
        !activity.isChangingConfigurations &&
        !VaultSessionManager.isExternalSafPickerActive() &&
        !recentsLockController.isWithinInternalTransition() &&
        !InAppDialogTracker.hasActiveWindow()
}

private fun App.registerPendingWindowTrackedHook(activity: Activity) {
    val activityRef = WeakReference(activity)
    InAppDialogTracker.onWindowTracked = {
        recentsLockController.cancelPendingRecentsLock()
        activityRef.get()?.takeIf { !it.isFinishing && !it.isDestroyed }?.let { tracked ->
            tracked.runOnUiThread {
                if (!tracked.isFinishing && !tracked.isDestroyed) {
                    syncPrivacyCurtain(tracked)
                }
            }
        }
    }
}

/**
 * Android 17 (API 37+) live-Recents fallback: when entering Recents the Activity may stay
 * mResumed=true with mHasWindowFocus=false without firing onTopResumedActivityChanged(false).
 * Active in-app dialogs/popups/bottom sheets and in-flight system delete prompts are tracked
 * via [InAppDialogTracker] so opening them neither paints the curtain behind the overlay nor
 * triggers the 2000 ms vault lock.
 */
internal fun App.onActivityWindowFocusChanged(activity: Activity, hasFocus: Boolean) {
    if (Build.VERSION.SDK_INT < ANDROID_17_API_LEVEL) return
    if (activity.shouldSkipPrivacyCurtain() || activity is SettingsActivity) return
    recentsLockController.onActivityWindowFocusChanged(activity, hasFocus)
    if (hasFocus) {
        syncPrivacyCurtain(activity)
        maybeLaunchVaultLockScreen(activity)
        return
    }
    if (!canApplyWindowFocusFallback(activity)) return

    registerPendingWindowTrackedHook(activity)
    val decorView = activity.window?.decorView as? ViewGroup ?: return
    val contentView = activity.findViewById<View>(android.R.id.content)
    val existingCurtain = decorView.findViewWithTag<View>(App.PRIVACY_CURTAIN_TAG)
    activity.applyPrivacyCurtain(decorView, contentView, existingCurtain)
    recentsLockController.scheduleRecentsLockIfNeeded(requireNoTopResumed = false) {
        triggerLiveRecentsLock()
    }
}
