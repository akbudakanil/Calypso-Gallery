package org.fossify.gallery.helpers.operations

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.commons.views.MyTextView
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.helpers.OperationNotificationCategory
import java.util.concurrent.CopyOnWriteArraySet

/**
 * ADR 0003 §7: a single owner token for long-running file operations. Two concurrent operations
 * on different threads are serialized so wipe/key decisions cannot race, while same-thread nested
 * calls (e.g. a batch loop calling `encryptFolder`) share the outer token cleanly.
 */
@Suppress("TooManyFunctions")
object ForegroundOperationRegistry {

    /** Anonymous progress of the active operation, kept so a recreated Activity can re-seed its dialog. */
    data class ProgressSnapshot(
        val category: String,
        val current: Int,
        val max: Int,
        val text: String?
    )

    /** Generic presentation (title/category) of the currently shown progress dialog, for re-attach. */
    data class LivePresentation(
        val titleId: Int,
        val category: String,
        val max: Int,
        val cleanupTitleId: Int? = null
    )

    @Volatile
    private var currentOwner: String? = null

    @Volatile
    private var ownerThread: Thread? = null

    private var depth = 0

    @Volatile
    private var cancelRequested = false

    private val defaultElapsedRealtimeProvider: () -> Long = {
        runCatching { SystemClock.elapsedRealtime() }.getOrElse { System.currentTimeMillis() }
    }

    @Volatile
    internal var elapsedRealtimeProvider: () -> Long = defaultElapsedRealtimeProvider

    @Volatile
    private var lastHeartbeatElapsedMs: Long = 0L

    internal fun resetElapsedRealtimeProvider() {
        elapsedRealtimeProvider = defaultElapsedRealtimeProvider
    }

    @Volatile
    var onStateChanged: ((isActive: Boolean) -> Unit)? = null

    private val idleListeners = CopyOnWriteArraySet<() -> Unit>()

    private val progressListeners = CopyOnWriteArraySet<(ProgressSnapshot) -> Unit>()

    @Volatile
    var currentProgress: ProgressSnapshot? = null
        private set

    @Volatile
    var livePresentation: LivePresentation? = null
        private set

    fun addIdleListener(listener: () -> Unit) {
        idleListeners.add(listener)
    }

    fun removeIdleListener(listener: () -> Unit) {
        idleListeners.remove(listener)
    }

    fun addProgressListener(listener: (ProgressSnapshot) -> Unit) {
        progressListeners.add(listener)
    }

    fun removeProgressListener(listener: (ProgressSnapshot) -> Unit) {
        progressListeners.remove(listener)
    }

    /** Called by the progress dialog so a recreated Activity can rebuild an equivalent dialog. */
    fun registerLivePresentation(presentation: LivePresentation) {
        livePresentation = presentation
    }

    val isActive: Boolean get() = currentOwner != null
    val isCancelled: Boolean get() = cancelRequested

    @Synchronized
    fun isActiveOnThread(thread: Thread?): Boolean =
        currentOwner != null && thread != null && ownerThread === thread

    /**
     * True when a foreground operation owns the registry on a thread other than the caller's.
     * Same-thread nested holders (e.g. startup maintenance running reconciliation under its own
     * token) are serialized by construction and must not make the reconciler bail out.
     */
    @Synchronized
    fun isActiveOnOtherThread(): Boolean =
        currentOwner != null && ownerThread !== Thread.currentThread()

    @Synchronized
    fun isActiveWithOwner(owner: String): Boolean = currentOwner == owner

    @Synchronized
    fun acquire(context: Context, owner: String): Boolean {
        val thread = Thread.currentThread()
        if (currentOwner != null && ownerThread !== thread && ownerThread?.isAlive == false) {
            // The owning thread died without releasing (killed mid-operation, thread
            // interrupted past its finally): reclaim the token instead of wedging the
            // whole session behind a phantom owner until process death.
            clearOwnerLocked(context)
        }
        if (currentOwner != null) {
            if (ownerThread === thread) {
                depth++
                lastHeartbeatElapsedMs = elapsedRealtimeProvider()
                return true
            }
            return false
        }
        currentOwner = owner
        ownerThread = thread
        depth = 1
        cancelRequested = false
        currentProgress = null
        lastHeartbeatElapsedMs = elapsedRealtimeProvider()
        val category = OperationNotificationCategory.fromOwner(owner)
        FileOperationService.start(context, owner, context.config.shouldShowOperationProgress(category))
        runCatching { onStateChanged?.invoke(true) }
        return true
    }

    fun requestCancel() {
        cancelRequested = true
    }

    /**
     * User-facing explanation shown instead of a generic failure when a second file operation
     * is rejected because one is already running. Shows a detailed dialog on Activity hosts
     * and falls back to a toast for non-Activity contexts.
     */
    fun showOperationInProgressWarning(context: Context) {
        val activity = context as? Activity
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            showOperationInProgressToast(context)
            return
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post { showOperationInProgressWarning(context) }
            return
        }
        val shown = runCatching {
            val padding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
            val messageView = MyTextView(activity).apply {
                setPadding(padding, padding, padding, 0)
                text = activity.getString(R.string.operation_in_progress_warning)
            }
            activity.getAlertDialogBuilder()
                .setCancelable(true)
                .setPositiveButton(org.fossify.commons.R.string.ok, null)
                .apply {
                    activity.setupTrackedDialogStuff(
                        messageView,
                        this,
                        titleId = R.string.file_operation_generic,
                        cancelOnTouchOutside = true
                    ) { dialog: AlertDialog -> dialog.applyScreenCapturePolicy() }
                }
        }.isSuccess
        if (!shown) {
            showOperationInProgressToast(context)
        }
    }

    private fun showOperationInProgressToast(context: Context) {
        runCatching {
            Toast.makeText(context.applicationContext, R.string.operation_in_progress_warning, Toast.LENGTH_LONG)
                .show()
        }
    }

    /**
     * Entry-point guard: returns true (after showing the in-progress warning) when another
     * foreground operation already owns the registry, so callers can bail out before showing
     * confirmation dialogs or writing anything.
     */
    fun warnIfOperationActive(context: Context): Boolean {
        if (!isActive) return false
        showOperationInProgressWarning(context)
        return true
    }

    /** Records forward I/O progress so the stalled-operation watchdog knows the transfer is alive. */
    fun touchHeartbeat() {
        if (isActive) {
            lastHeartbeatElapsedMs = elapsedRealtimeProvider()
            FileOperationService.refreshWakeLockIfNeeded()
        }
    }

    /**
     * Returns true when an active operation has recorded no heartbeat for at least [thresholdMs].
     */
    fun isStalled(thresholdMs: Long): Boolean {
        if (!isActive || thresholdMs <= 0L) return false
        val last = lastHeartbeatElapsedMs
        return last > 0L && elapsedRealtimeProvider() - last >= thresholdMs
    }

    /**
     * Cancels a stalled foreground operation and interrupts its owner thread so blocked I/O can unwind.
     */
    @Synchronized
    fun cancelStalledOperation(): Boolean {
        if (!isActive) return false
        cancelRequested = true
        runCatching { ownerThread?.interrupt() }
        return true
    }

    fun updateStatus(context: Context, label: String) {
        if (isActive) {
            lastHeartbeatElapsedMs = elapsedRealtimeProvider()
            FileOperationService.refreshWakeLockIfNeeded()
            FileOperationService.updateStatus(context, label)
        }
    }

    /** Called by App on foreground/background transitions to refresh notification detail level. */
    fun onAppVisibilityChanged(context: Context) {
        if (isActive) {
            FileOperationService.refreshVisibility(context)
        }
    }

    /** Publishes progress using the category of the currently registered operation. */
    fun updateProgress(context: Context, current: Int, max: Int, text: String?) {
        val owner = currentOwner ?: return
        updateProgress(context, OperationNotificationCategory.fromOwner(owner), current, max, text)
    }

    /** Publishes progress for an explicit category (used by the pre-flight check dialog). */
    fun updateProgress(context: Context, category: String, current: Int, max: Int, text: String?) {
        if (!isActive) return
        lastHeartbeatElapsedMs = elapsedRealtimeProvider()
        FileOperationService.refreshWakeLockIfNeeded()
        // Snapshot first: dialog re-attach must work even when notification display is disabled.
        val snapshot = ProgressSnapshot(category = category, current = current, max = max, text = text)
        currentProgress = snapshot
        progressListeners.forEach { listener -> runCatching { listener(snapshot) } }
        if (!context.config.shouldShowOperationProgress(category)) return
        FileOperationService.updateProgress(context, current, max, text)
    }

    @Synchronized
    fun release(context: Context, owner: String) {
        val thread = Thread.currentThread()
        if (currentOwner != null && ownerThread !== thread) {
            // A release from a non-owner thread at depth 1 means the operation's own
            // finally block is running on a different thread than its acquire was (or the
            // owner thread died and a watchdog is cleaning up). Force-clearing a depth-1
            // hold here prevents a permanently stuck registry; deeper holds still belong
            // to a running nested operation on the owner thread and are left alone.
            if (depth == 1) {
                clearOwnerLocked(context)
            }
            return
        }
        if (currentOwner != null && ownerThread === thread) {
            if (depth > 1) {
                depth--
                return
            }
            clearOwnerLocked(context)
        }
    }

    /** Clears the current hold and notifies listeners. Caller must hold the registry lock. */
    private fun clearOwnerLocked(context: Context) {
        currentOwner = null
        ownerThread = null
        depth = 0
        cancelRequested = false
        currentProgress = null
        livePresentation = null
        lastHeartbeatElapsedMs = 0L
        FileOperationService.stop(context)
        runCatching { onStateChanged?.invoke(false) }
        idleListeners.forEach { listener -> runCatching { listener.invoke() } }
        org.fossify.gallery.helpers.VaultSessionManager.onForegroundOperationEnded(context)
    }

    /** Runs [block] under the registry token, releasing it in every exit path. */
    inline fun <T> withOperation(context: Context, owner: String, block: () -> T): T? {
        if (!acquire(context, owner)) return null
        return try {
            block()
        } finally {
            release(context, owner)
        }
    }
}
