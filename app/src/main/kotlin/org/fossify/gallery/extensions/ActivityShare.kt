package org.fossify.gallery.extensions

import android.app.Activity
import android.os.Handler
import android.os.Looper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.dialogs.ShareProgressDialogHandle
import org.fossify.gallery.dialogs.showShareProgressDialog
import org.fossify.gallery.helpers.ShareMetadataSanitizer
import org.fossify.gallery.helpers.ShareProgressPolicy
import org.fossify.gallery.helpers.ShareSanitizeProgress
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private const val DIALOG_DEBOUNCE_MS = 250L
private val activeShares = WeakHashMap<Activity, AtomicBoolean>()

/**
 * Coordinates background share sanitization with an optional cancelable progress dialog:
 * - No UI when nothing needs sanitizing (or all files hit the verified in-memory cache).
 * - Universal 250 ms debounced dialog for uncached supported files so fast shares never flash UI.
 *
 * A per-Activity single-flight flag prevents duplicate concurrent remux jobs from double taps.
 */
internal fun Activity.launchShareWithProgress(
    paths: List<String>,
    sanitize: (List<String>, () -> Boolean, (ShareSanitizeProgress) -> Unit) -> List<String>?,
    onReady: (List<String>) -> Unit
) {
    val activeFlag = acquireShareSlot(this) ?: return
    val controller = ShareProgressController(this, paths.size)

    ensureBackgroundThread {
        try {
            controller.schedule(ShareMetadataSanitizer.classifyProgressPolicy(this, paths))
            val shared = sanitize(paths, controller::isCancelled, controller::onProgress)
            controller.finish()
            if (shared != null && !controller.isCancelled() && isActivityAlive()) {
                onReady(shared)
            }
        } finally {
            controller.finish()
            releaseShareSlot(this, activeFlag)
        }
    }
}

private class ShareProgressController(
    private val activity: Activity,
    totalCount: Int
) {
    private val cancelled = AtomicBoolean(false)
    private val finished = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val latestProgress = AtomicReference(ShareSanitizeProgress(currentIndex = 1, totalCount = totalCount))
    private var dialogHandle: ShareProgressDialogHandle? = null
    private val showRunnable = Runnable { showDialogIfNeeded() }

    fun isCancelled(): Boolean = cancelled.get()

    fun schedule(policy: ShareProgressPolicy) {
        if (policy == ShareProgressPolicy.DEBOUNCED) {
            mainHandler.postDelayed(showRunnable, DIALOG_DEBOUNCE_MS)
        }
    }

    fun onProgress(progress: ShareSanitizeProgress) {
        latestProgress.set(progress)
        mainHandler.post {
            if (!finished.get() && !cancelled.get()) {
                dialogHandle?.update(activity.formatShareProgressMessage(progress), progress.filePercent)
            }
        }
    }

    fun finish() {
        finished.set(true)
        mainHandler.removeCallbacks(showRunnable)
        mainHandler.post { dialogHandle?.dismiss() }
    }

    private fun showDialogIfNeeded() {
        if (finished.get() || cancelled.get() || !activity.isActivityAlive()) return
        val progress = latestProgress.get()
        val existing = dialogHandle
        if (existing != null) {
            existing.update(activity.formatShareProgressMessage(progress), progress.filePercent)
            return
        }
        dialogHandle = showShareProgressDialog(
            activity = activity,
            initialMessage = activity.formatShareProgressMessage(progress),
            initialPercent = progress.filePercent,
            onCancel = { cancelled.set(true) }
        )
    }
}

private fun Activity.isActivityAlive(): Boolean = !isFinishing && !isDestroyed

private fun Activity.formatShareProgressMessage(progress: ShareSanitizeProgress): String {
    val pct = progress.filePercent
    return when {
        progress.totalCount > 1 && pct != null ->
            "${getString(R.string.share_preparing_progress, progress.currentIndex, progress.totalCount)} $pct%"
        progress.totalCount > 1 ->
            getString(R.string.share_preparing_progress, progress.currentIndex, progress.totalCount)
        pct != null -> "${getString(R.string.share_preparing_single)} $pct%"
        else -> getString(R.string.share_preparing_single)
    }
}

private fun acquireShareSlot(activity: Activity): AtomicBoolean? = synchronized(activeShares) {
    if (activeShares[activity]?.get() == true) return null
    AtomicBoolean(true).also { activeShares[activity] = it }
}

private fun releaseShareSlot(activity: Activity, flag: AtomicBoolean) {
    flag.set(false)
    synchronized(activeShares) {
        if (activeShares[activity] === flag) {
            activeShares.remove(activity)
        }
    }
}
