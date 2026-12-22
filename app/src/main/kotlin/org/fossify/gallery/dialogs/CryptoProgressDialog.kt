package org.fossify.gallery.dialogs

import org.fossify.gallery.helpers.applyScreenCapturePolicy

import android.app.Activity
import android.content.res.ColorStateList
import android.view.KeyEvent
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogCryptoProgressBinding
import org.fossify.gallery.helpers.CryptoDualProgressSnapshot
import org.fossify.gallery.helpers.CryptoDualProgressTracker
import org.fossify.gallery.helpers.DELETE_UI_PROGRESS_INTERVAL_MS
import org.fossify.gallery.helpers.OperationNotificationCategory
import org.fossify.gallery.helpers.OperationProgressFormatter
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry

/**
 * Progress dialog for file operations. Progress is mirrored into the single foreground-service
 * notification through [ForegroundOperationRegistry]; the old independent progress notification
 * has been removed so users no longer see two competing notifications for one operation.
 */
@Suppress("TooManyFunctions")
class CryptoProgressDialog(
    private val activity: Activity,
    private val max: Int,
    private val titleId: Int = R.string.encrypting_folder,
    internal val notificationChannelId: String = OperationNotificationCategory.CHANNEL_CRYPTO,
    private val notificationIconRes: Int = defaultNotificationIcon(titleId),
    @Suppress("UNUSED_PARAMETER") enableNotification: Boolean = true,
    private val cleanupTitleId: Int? = null
) {
    private val category: String = OperationNotificationCategory.fromChannel(notificationChannelId)
    private var dialog: AlertDialog? = null

    internal val dialogTitleId: Int = titleId
    internal val dialogCleanupTitleId: Int? = cleanupTitleId
    internal val initialMax: Int = max

    @Volatile
    private var isDismissed = false

    @Volatile
    private var lastCurrent = 0

    @Volatile
    private var lastTotal = 0

    @Volatile
    private var lastBarCurrent = 0

    @Volatile
    private var lastBarMax = 0

    @Volatile
    private var lastMessageText: String? = null

    @Volatile
    private var lastDualSnapshot: CryptoDualProgressSnapshot? = null

    @Volatile
    private var isReattached = false

    private var reattachedFrom: CryptoProgressDialog? = null

    private val liveProgressListener = object : LiveProgressReattacher.LiveProgressListener {
        override fun onLiveProgress(
            source: CryptoProgressDialog,
            current: Int,
            total: Int,
            barCurrent: Int,
            barMax: Int,
            messageText: String?
        ) {
            if (source === this@CryptoProgressDialog || isDismissed) return
            reattachedFrom = source
            applyProgress(current, total, barCurrent, barMax, messageText)
        }

        override fun onLiveDualProgress(source: CryptoProgressDialog, snapshot: CryptoDualProgressSnapshot) {
            if (source === this@CryptoProgressDialog || isDismissed) return
            reattachedFrom = source
            applyDualProgress(snapshot)
        }

        override fun onLiveDialogChanged(source: CryptoProgressDialog?) {
            if (source === this@CryptoProgressDialog || isDismissed) return
            if (source != null) {
                reattachedFrom = source
                applyPresentationFrom(source)
                seedFrom(source)
            } else if (!ForegroundOperationRegistry.isActive) {
                // Source dialog ended and no registry operation is running: nothing left to show.
                dismiss()
            }
            // While an operation is still active, the registry idle listener dismisses us at the end
            // (a follow-up dialog may also register as the new live source in the meantime).
        }
    }

    private val registryIdleListener: () -> Unit = {
        if (isReattached) {
            activity.runOnUiThread { dismiss() }
        }
    }

    private val binding = DialogCryptoProgressBinding.inflate(activity.layoutInflater)

    init {
        val primaryColor = activity.getProperPrimaryColor()
        val primaryTint = ColorStateList.valueOf(primaryColor)
        val trackTint = ColorStateList.valueOf(ColorUtils.setAlphaComponent(primaryColor, 64))
        binding.cryptoProgressMessage.setText(titleId)
        binding.cryptoProgressBar.apply {
            progressTintList = primaryTint
            indeterminateTintList = primaryTint
            progressBackgroundTintList = trackTint
            this.max = maxOf(this@CryptoProgressDialog.max, 1)
            progress = 0
            isIndeterminate = this@CryptoProgressDialog.max <= 0
        }
        val initialSummary = OperationProgressFormatter.formatCountSummary(current = 0, total = max)
        binding.cryptoProgressCount.text = initialSummary

        if (cleanupTitleId != null) {
            binding.cryptoCleanupContainer.visibility = View.VISIBLE
            binding.cryptoCleanupMessage.setText(cleanupTitleId)
            binding.cryptoCleanupBar.apply {
                progressTintList = primaryTint
                indeterminateTintList = primaryTint
                progressBackgroundTintList = trackTint
                this.max = CryptoDualProgressTracker.BAR_MAX
                progress = 0
                isIndeterminate = this@CryptoProgressDialog.max <= 0
            }
            binding.cryptoCleanupCount.text = OperationProgressFormatter.formatCountSummary(
                current = 0,
                total = max,
                barCurrent = 0,
                barMax = CryptoDualProgressTracker.BAR_MAX
            )
        }

        activity.getAlertDialogBuilder().apply {
            setCancelable(false)
            activity.setupTrackedDialogStuff(
                view = binding.root,
                dialog = this,
                titleId = titleId,
                cancelOnTouchOutside = false
            ) { alertDialog -> alertDialog.applyScreenCapturePolicy()
                if (isDismissed || activity.isFinishing || activity.isDestroyed) {
                    try {
                        alertDialog.dismiss()
                    } catch (_: Exception) {
                    }
                } else {
                    dialog = alertDialog
                    alertDialog.setCanceledOnTouchOutside(false)
                    alertDialog.setCancelable(false)
                    alertDialog.setOnKeyListener { _, keyCode, _ ->
                        keyCode == KeyEvent.KEYCODE_BACK
                    }
                }
            }
        }

        ForegroundOperationRegistry.registerLivePresentation(
            ForegroundOperationRegistry.LivePresentation(
                titleId = dialogTitleId,
                category = category,
                max = initialMax,
                cleanupTitleId = dialogCleanupTitleId
            )
        )
        LiveProgressReattacher.onLiveDialogCreated(this)
    }

    internal fun hostActivity(): Activity = activity

    /**
     * True only while the dialog is actually visible to the user: a paused host underneath a
     * newly opened external/shortcut screen still reports `isShowing`, but its window is not
     * seen. The current-host case is handled by the caller's host-identity check, and during
     * the host's own `onResume` dispatch the lifecycle is still STARTED, hence RESUMED here.
     */
    internal fun isShowingOnHost(): Boolean {
        if (dialog?.isShowing != true || activity.isFinishing || activity.isDestroyed) return false
        val state = (activity as? androidx.lifecycle.LifecycleOwner)?.lifecycle?.currentState ?: return true
        return state.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
    }

    private fun applyProgress(
        current: Int,
        total: Int,
        barCurrent: Int,
        barMax: Int,
        messageText: String?
    ) {
        val isIndeterminate = barMax <= 0 && total <= 0
        val safeBarMax = maxOf(barMax, 1)
        val clampedBarCurrent = barCurrent.coerceIn(0, safeBarMax)
        val countSummary = OperationProgressFormatter.formatCountSummary(
            current = current,
            total = total,
            barCurrent = clampedBarCurrent,
            barMax = barMax
        )
        activity.runOnUiThread {
            if (isDismissed) return@runOnUiThread
            if (!messageText.isNullOrEmpty() && binding.cryptoProgressMessage.text != messageText) {
                binding.cryptoProgressMessage.text = messageText
            }
            binding.cryptoProgressBar.isIndeterminate = isIndeterminate
            binding.cryptoProgressBar.max = safeBarMax
            binding.cryptoProgressBar.progress = clampedBarCurrent
            binding.cryptoProgressCount.text = countSummary
        }
    }

    private fun applyDualProgress(snapshot: CryptoDualProgressSnapshot) {
        val transferSummary = OperationProgressFormatter.formatCountSummary(
            current = snapshot.transferCurrent,
            total = snapshot.transferTotal,
            barCurrent = snapshot.transferBarCurrent,
            barMax = snapshot.transferBarMax
        )
        val cleanupSummary = OperationProgressFormatter.formatCountSummary(
            current = snapshot.cleanupCurrent,
            total = snapshot.cleanupTotal,
            barCurrent = snapshot.cleanupBarCurrent,
            barMax = snapshot.cleanupBarMax
        )
        val isIndeterminate = snapshot.transferTotal <= 0 && snapshot.transferBarMax <= 0
        activity.runOnUiThread {
            if (isDismissed) return@runOnUiThread
            val transferMax = maxOf(snapshot.transferBarMax, 1)
            binding.cryptoProgressBar.isIndeterminate = isIndeterminate
            binding.cryptoProgressBar.max = transferMax
            binding.cryptoProgressBar.progress = snapshot.transferBarCurrent.coerceIn(0, transferMax)
            binding.cryptoProgressCount.text = transferSummary

            if (binding.cryptoCleanupContainer.visibility != View.VISIBLE) {
                binding.cryptoCleanupContainer.visibility = View.VISIBLE
            }
            binding.cryptoCleanupBar.isIndeterminate = isIndeterminate
            binding.cryptoCleanupBar.max = maxOf(snapshot.cleanupBarMax, 1)
            binding.cryptoCleanupBar.progress = snapshot.cleanupBarCurrent.coerceIn(0, maxOf(snapshot.cleanupBarMax, 1))
            binding.cryptoCleanupCount.text = cleanupSummary
        }
    }

    private fun applyPresentationFrom(source: CryptoProgressDialog) {
        activity.runOnUiThread {
            if (isDismissed) return@runOnUiThread
            binding.cryptoProgressMessage.setText(source.dialogTitleId)
            val cleanupTitleId = source.dialogCleanupTitleId
            if (cleanupTitleId != null) {
                binding.cryptoCleanupContainer.visibility = View.VISIBLE
                binding.cryptoCleanupMessage.setText(cleanupTitleId)
            } else {
                binding.cryptoCleanupContainer.visibility = View.GONE
            }
        }
    }

    private fun seedFrom(source: CryptoProgressDialog) {
        val dual = source.lastDualSnapshot
        if (dual != null) {
            applyDualProgress(dual)
        } else {
            applyProgress(
                current = source.lastCurrent,
                total = source.lastTotal,
                barCurrent = source.lastBarCurrent,
                barMax = source.lastBarMax,
                messageText = source.lastMessageText
            )
        }
    }

    private fun seedFromRegistrySnapshot() {
        val snapshot = ForegroundOperationRegistry.currentProgress ?: return
        activity.runOnUiThread {
            if (isDismissed) return@runOnUiThread
            val safeMax = maxOf(snapshot.max, 1)
            binding.cryptoProgressBar.isIndeterminate = snapshot.max <= 0
            binding.cryptoProgressBar.max = safeMax
            binding.cryptoProgressBar.progress = snapshot.current.coerceIn(0, safeMax)
            if (!snapshot.text.isNullOrEmpty()) {
                binding.cryptoProgressCount.text = snapshot.text
            }
        }
    }

    internal fun markReattached(source: CryptoProgressDialog?) {
        isReattached = true
        reattachedFrom = source
        LiveProgressReattacher.addListener(liveProgressListener)
        ForegroundOperationRegistry.addIdleListener(registryIdleListener)
        if (source != null) {
            applyPresentationFrom(source)
            seedFrom(source)
        } else {
            seedFromRegistrySnapshot()
        }
    }

    /** Kept for call-site compatibility; progress is always published to the foreground service. */
    fun ensureNotificationStarted(enable: Boolean) = Unit

    fun updateProgress(
        current: Int,
        total: Int,
        barCurrent: Int = current,
        barMax: Int = total,
        notificationText: String? = null,
        messageText: String? = null
    ) {
        if (isDismissed) {
            return
        }
        val isIndeterminate = barMax <= 0 && total <= 0
        val safeBarMax = maxOf(barMax, 1)
        val clampedBarCurrent = barCurrent.coerceIn(0, safeBarMax)

        val countSummary = OperationProgressFormatter.formatCountSummary(
            current = current,
            total = total,
            barCurrent = clampedBarCurrent,
            barMax = barMax
        )
        // Privacy: only an anonymous count is ever sent to the notification. File names, paths,
        // album names and vault contents stay inside the on-screen dialog.
        val text = countSummary

        // Callers may publish progress from a background thread (e.g. delete loops).
        // Views must only ever be touched on the main thread; the notification is safe
        // to post directly and gives immediate feedback even before the UI catches up.
        ForegroundOperationRegistry.updateProgress(
            context = activity.applicationContext,
            category = category,
            current = clampedBarCurrent,
            max = if (isIndeterminate) 0 else safeBarMax,
            text = text
        )
        lastCurrent = current
        lastTotal = total
        lastBarCurrent = clampedBarCurrent
        lastBarMax = barMax
        if (!messageText.isNullOrEmpty()) lastMessageText = messageText
        lastDualSnapshot = null
        LiveProgressReattacher.notifyLiveProgress(this, current, total, clampedBarCurrent, barMax, messageText)
        applyProgress(current, total, clampedBarCurrent, barMax, messageText)
    }

    fun updateDualProgress(snapshot: CryptoDualProgressSnapshot) {
        if (isDismissed) {
            return
        }
        val notificationSummary = OperationProgressFormatter.formatCountSummary(
            current = snapshot.cleanupCurrent,
            total = snapshot.cleanupTotal,
            barCurrent = snapshot.notificationCurrent,
            barMax = snapshot.notificationMax
        )
        val isIndeterminate = snapshot.transferTotal <= 0 && snapshot.transferBarMax <= 0

        ForegroundOperationRegistry.updateProgress(
            context = activity.applicationContext,
            category = category,
            current = snapshot.notificationCurrent.coerceIn(0, maxOf(snapshot.notificationMax, 1)),
            max = if (isIndeterminate) 0 else maxOf(snapshot.notificationMax, 1),
            text = notificationSummary
        )
        lastCurrent = snapshot.transferCurrent
        lastTotal = snapshot.transferTotal
        lastBarCurrent = snapshot.transferBarCurrent
        lastBarMax = snapshot.transferBarMax
        lastDualSnapshot = snapshot
        LiveProgressReattacher.notifyLiveDualProgress(this, snapshot)
        applyDualProgress(snapshot)
    }

    internal fun publishDualProgress(
        tracker: CryptoDualProgressTracker,
        snapshot: CryptoDualProgressSnapshot = tracker.snapshot(),
        force: Boolean = false,
        minIntervalMs: Long = DELETE_UI_PROGRESS_INTERVAL_MS
    ) {
        val now = System.currentTimeMillis()
        if (force || tracker.shouldPublishUiUpdate(snapshot, now, minIntervalMs)) {
            updateDualProgress(snapshot)
        }
    }

    fun updateNotifierOnly(
        current: Int,
        max: Int,
        @Suppress("UNUSED_PARAMETER") contentText: String,
        summaryText: String? = null
    ) {
        // contentText is a file name in practice — never expose it on the lock screen / shade.
        ForegroundOperationRegistry.updateProgress(
            context = activity.applicationContext,
            category = category,
            current = current,
            max = max,
            text = summaryText
        )
        lastCurrent = current
        lastTotal = max
        lastBarCurrent = current
        lastBarMax = max
        lastDualSnapshot = null
        LiveProgressReattacher.notifyLiveProgress(this, current, max, current, max, null)
    }

    fun dismiss() {
        val wasReattached = isReattached
        isDismissed = true
        if (wasReattached) {
            LiveProgressReattacher.removeListener(liveProgressListener)
            ForegroundOperationRegistry.removeIdleListener(registryIdleListener)
        }
        val wasLive = LiveProgressReattacher.clearLiveDialogIfCurrent(this)
        try {
            dialog?.dismiss()
        } catch (_: Exception) {
        }
        dialog = null
        if (wasLive) {
            LiveProgressReattacher.notifyLiveDialogChanged(LiveProgressReattacher.liveDialog())
        }
    }

    companion object {
        private fun defaultNotificationIcon(titleId: Int): Int {
            return when (titleId) {
                R.string.decrypting_files,
                R.string.decrypting_folder -> org.fossify.commons.R.drawable.ic_unhide_vector
                R.string.encrypting_files,
                R.string.encrypting_folder -> org.fossify.commons.R.drawable.ic_hide_vector
                else -> org.fossify.commons.R.drawable.ic_copy_vector
            }
        }
    }
}
