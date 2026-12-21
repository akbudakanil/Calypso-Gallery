package org.fossify.gallery.helpers

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.util.Collections
import java.util.WeakHashMap

/**
 * Coordinates Android 15+ live Recents privacy curtain grace windows and debounced
 * vault locking so Recents behaves consistently with Android 13 when `onStop()` is deferred.
 */
internal class AppRecentsLockController {
    private val topResumedActivities = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
    private val recentsLockHandler = Handler(Looper.getMainLooper())
    private var pendingRecentsLockRunnable: Runnable? = null
    private var internalTransitionUntilElapsedMs = 0L

    fun markInternalTransition() {
        internalTransitionUntilElapsedMs = SystemClock.elapsedRealtime() + INTERNAL_TRANSITION_GRACE_MS
    }

    fun isWithinInternalTransition(): Boolean =
        SystemClock.elapsedRealtime() < internalTransitionUntilElapsedMs

    fun onActivityTopResumed(activity: Activity) {
        topResumedActivities.add(activity)
        internalTransitionUntilElapsedMs = 0L
        cancelPendingRecentsLock()
    }

    fun onActivityLostTopResumed(activity: Activity) {
        topResumedActivities.remove(activity)
    }

    fun onActivityDestroyed(activity: Activity) {
        topResumedActivities.remove(activity)
    }

    fun cancelPendingRecentsLock() {
        pendingRecentsLockRunnable?.let { recentsLockHandler.removeCallbacks(it) }
        pendingRecentsLockRunnable = null
    }

    fun scheduleRecentsLockIfNeeded(onLock: () -> Unit) {
        cancelPendingRecentsLock()
        val runnable = Runnable {
            pendingRecentsLockRunnable = null
            if (topResumedActivities.isNotEmpty()) return@Runnable
            if (VaultSessionManager.isExternalSafPickerActive()) return@Runnable
            if (!CryptoManager.isVaultUnlocked) return@Runnable
            onLock()
        }
        pendingRecentsLockRunnable = runnable
        recentsLockHandler.postDelayed(runnable, RECENTS_LOCK_DELAY_MS)
    }

    companion object {
        private const val RECENTS_LOCK_DELAY_MS = 2000L
        private const val INTERNAL_TRANSITION_GRACE_MS = 350L
    }
}
