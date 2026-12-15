package org.fossify.gallery.dialogs

import android.app.Activity
import org.fossify.gallery.App
import org.fossify.gallery.R
import org.fossify.gallery.helpers.CryptoDualProgressSnapshot
import org.fossify.gallery.helpers.OperationNotificationCategory
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Process-wide tracking of the currently visible [CryptoProgressDialog].
 *
 * The dialog belongs to the Activity that started the operation, but the operation thread
 * outlives that Activity when it is recreated while the process stays alive (Recents
 * swipe-away, uiMode / split-screen recreation, CLEAR_TASK shortcut relaunch). The most recent
 * dialog registers itself here, keeps publishing progress to re-attached listeners, and
 * [reattachLiveProgressIfNeeded] rebuilds an equivalent non-cancelable dialog on the newly
 * resumed Activity so a running operation never becomes invisible.
 */
@Suppress("TooManyFunctions")
internal object LiveProgressReattacher {

    internal interface LiveProgressListener {
        fun onLiveProgress(
            source: CryptoProgressDialog,
            current: Int,
            total: Int,
            barCurrent: Int,
            barMax: Int,
            messageText: String?
        )

        fun onLiveDualProgress(source: CryptoProgressDialog, snapshot: CryptoDualProgressSnapshot)
        fun onLiveDialogChanged(source: CryptoProgressDialog?)
    }

    private val liveListeners = CopyOnWriteArraySet<LiveProgressListener>()

    @Volatile
    private var liveDialogRef: WeakReference<CryptoProgressDialog>? = null

    fun liveDialog(): CryptoProgressDialog? = liveDialogRef?.get()

    fun addListener(listener: LiveProgressListener) {
        liveListeners.add(listener)
    }

    fun removeListener(listener: LiveProgressListener) {
        liveListeners.remove(listener)
    }

    fun onLiveDialogCreated(dialog: CryptoProgressDialog) {
        liveDialogRef = WeakReference(dialog)
        notifyLiveDialogChanged(dialog)
    }

    /** Clears the live reference when [dialog] is dismissed; returns true if it was the live one. */
    fun clearLiveDialogIfCurrent(dialog: CryptoProgressDialog): Boolean {
        val wasLive = liveDialogRef?.get() === dialog
        if (wasLive) {
            liveDialogRef = null
        }
        return wasLive
    }

    fun notifyLiveProgress(
        source: CryptoProgressDialog,
        current: Int,
        total: Int,
        barCurrent: Int,
        barMax: Int,
        messageText: String?
    ) {
        liveListeners.forEach { listener ->
            runCatching { listener.onLiveProgress(source, current, total, barCurrent, barMax, messageText) }
        }
    }

    fun notifyLiveDualProgress(source: CryptoProgressDialog, snapshot: CryptoDualProgressSnapshot) {
        liveListeners.forEach { listener ->
            runCatching { listener.onLiveDualProgress(source, snapshot) }
        }
    }

    fun notifyLiveDialogChanged(source: CryptoProgressDialog?) {
        liveListeners.forEach { listener ->
            runCatching { listener.onLiveDialogChanged(source) }
        }
    }

    internal fun resetForTests() {
        liveDialogRef = null
        liveListeners.clear()
    }

    /**
     * Pure re-attach decision: show a dialog on the resumed Activity only when an operation is
     * still alive in this process but its dialog is not already visible on a live host.
     */
    internal fun shouldReattachLiveProgress(
        hasLiveDialog: Boolean,
        liveDialogShowing: Boolean,
        liveHostIsCurrentActivity: Boolean,
        hasLivePresentation: Boolean,
        isRegistryActive: Boolean,
        isCurrentFinishing: Boolean,
        isCurrentDestroyed: Boolean,
        isCurrentResumed: Boolean,
        isLockGateOpen: Boolean
    ): Boolean {
        val blockedByHostState = isCurrentFinishing || isCurrentDestroyed
        val blockedByUiState = !isCurrentResumed || isLockGateOpen
        if (blockedByHostState || blockedByUiState) return false
        if (liveHostIsCurrentActivity) return false
        if (hasLiveDialog && liveDialogShowing) return false
        return hasLiveDialog || (isRegistryActive && hasLivePresentation)
    }

    internal fun fallbackTitleIdForCategory(category: String): Int = when (category) {
        OperationNotificationCategory.COPY_MOVE -> R.string.file_operation_copy_move
        OperationNotificationCategory.DELETE -> R.string.file_operation_delete
        OperationNotificationCategory.VIRTUAL_ALBUM -> R.string.file_operation_virtual_album
        else -> R.string.file_operation_crypto
    }

    internal fun channelIdForCategory(category: String): String = when (category) {
        OperationNotificationCategory.COPY_MOVE -> OperationNotificationCategory.CHANNEL_COPY_MOVE
        OperationNotificationCategory.DELETE -> OperationNotificationCategory.CHANNEL_DELETE
        OperationNotificationCategory.VIRTUAL_ALBUM -> OperationNotificationCategory.CHANNEL_VIRTUAL_ALBUM
        else -> OperationNotificationCategory.CHANNEL_CRYPTO
    }

    /**
     * Re-attaches the still-running operation's non-cancelable progress dialog to a freshly
     * resumed Activity. No-op while the original dialog is visible on a live host.
     */
    fun reattachLiveProgressIfNeeded(
        activity: Activity,
        isLockScreenActivity: Boolean = false,
        isExternalContentActivity: Boolean = false
    ) {
        val live = liveDialogRef?.get()
        val presentation = ForegroundOperationRegistry.livePresentation
        val snapshot = ForegroundOperationRegistry.currentProgress
        val shouldReattach = shouldReattachLiveProgress(
            hasLiveDialog = live != null,
            liveDialogShowing = live?.isShowingOnHost() == true,
            liveHostIsCurrentActivity = live?.hostActivity() === activity,
            hasLivePresentation = presentation != null,
            isRegistryActive = ForegroundOperationRegistry.isActive,
            isCurrentFinishing = activity.isFinishing,
            isCurrentDestroyed = activity.isDestroyed,
            isCurrentResumed = isActivityResumed(activity),
            isLockGateOpen = isLockGateOpen(isLockScreenActivity, isExternalContentActivity)
        )
        if (!shouldReattach) return

        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
            val spec = buildReattachSpec(live, presentation, snapshot)
            val dialog = CryptoProgressDialog(
                activity = activity,
                max = spec.max,
                titleId = spec.titleId,
                notificationChannelId = spec.channelId,
                cleanupTitleId = spec.cleanupTitleId
            )
            dialog.markReattached(live)
        }
    }

    private data class ReattachSpec(
        val titleId: Int,
        val channelId: String,
        val max: Int,
        val cleanupTitleId: Int?
    )

    private fun buildReattachSpec(
        live: CryptoProgressDialog?,
        presentation: ForegroundOperationRegistry.LivePresentation?,
        snapshot: ForegroundOperationRegistry.ProgressSnapshot?
    ): ReattachSpec {
        val category = snapshot?.category ?: presentation?.category
            ?: OperationNotificationCategory.CRYPTO
        return ReattachSpec(
            titleId = live?.dialogTitleId ?: presentation?.titleId ?: fallbackTitleIdForCategory(category),
            channelId = live?.notificationChannelId ?: channelIdForCategory(category),
            max = live?.initialMax ?: presentation?.max ?: snapshot?.max ?: 0,
            cleanupTitleId = live?.dialogCleanupTitleId ?: presentation?.cleanupTitleId
        )
    }

    private fun isLockGateOpen(isLockScreenActivity: Boolean, isExternalContentActivity: Boolean): Boolean {
        if (isLockScreenActivity) return true
        val appLockGate = runCatching { App.shouldSuppressAppUnlockLaunch() }.getOrDefault(false)
        if (appLockGate) return true
        // External content screens skip the vault lock gate by design, so a still-armed
        // re-auth must not hide the running operation's progress there either. The vault
        // lock screen itself (isLockScreenActivity) never shows progress.
        if (isExternalContentActivity) return false
        val vaultReauth = runCatching { VaultSessionManager.isReauthPending() }.getOrDefault(false)
        return vaultReauth
    }

    /**
     * This is only called from `onResume`, where the lifecycle is still reported as STARTED
     * (the RESUMED event is dispatched after the `onResume` callback begins). Accepting only
     * RESUMED here made re-attach silently never happen on the resume that mattered, e.g.
     * when the vault lock screen exits to the plain gallery home during a decrypt.
     */
    private fun isActivityResumed(activity: Activity): Boolean =
        (activity as? androidx.lifecycle.LifecycleOwner)
            ?.lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) ?: true
}
