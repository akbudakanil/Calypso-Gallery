package org.fossify.gallery.helpers

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.helpers.PERMISSION_POST_NOTIFICATIONS
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.gallery.dialogs.CryptoProgressDialog
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.operations.FileOperationService

enum class CryptoProgressPhase {
    TRANSFER,
    CLEANUP,
}

data class CryptoDualProgressSnapshot(
    val transferCurrent: Int,
    val transferTotal: Int,
    val transferBarCurrent: Int,
    val transferBarMax: Int,
    val cleanupCurrent: Int,
    val cleanupTotal: Int,
    val cleanupBarCurrent: Int,
    val cleanupBarMax: Int,
    val notificationCurrent: Int,
    val notificationMax: Int,
)

/**
 * Tracks independent transfer (encrypt/decrypt) and source-cleanup (wipe/delete) progress
 * across single-file, multi-file, and folder operations using item counts plus byte-level
 * granularity so large individual files update smoothly.
 */
class CryptoDualProgressTracker(
    private val totalItems: Int,
    @Suppress("UNUSED_PARAMETER") totalBytes: Long = 0L,
    private val isEncrypt: Boolean = true,
) {
    private val safeTotalItems = maxOf(totalItems, 0)

    private var completedTransferItems = 0
    private var currentTransferBytes = 0L
    private var currentTransferItemTotalBytes = 0L

    private var completedCleanupItems = 0
    private var currentCleanupBytes = 0L
    private var currentCleanupItemTotalBytes = 0L

    private var lastPublishedTransferItems = -1
    private var lastPublishedCleanupItems = -1
    private var lastPublishedMs = 0L

    fun updateTransferBytes(bytesDone: Long, itemTotalBytes: Long): CryptoDualProgressSnapshot {
        val safeItemTotal = itemTotalBytes.coerceAtLeast(0L)
        currentTransferBytes = bytesDone.coerceIn(0L, safeItemTotal)
        currentTransferItemTotalBytes = safeItemTotal
        return snapshot()
    }

    fun completeTransferItem(@Suppress("UNUSED_PARAMETER") itemBytes: Long): CryptoDualProgressSnapshot {
        completedTransferItems += 1
        currentTransferBytes = 0L
        currentTransferItemTotalBytes = 0L
        return snapshot()
    }

    fun updateCleanupBytes(bytesDone: Long, itemTotalBytes: Long): CryptoDualProgressSnapshot {
        val safeItemTotal = itemTotalBytes.coerceAtLeast(0L)
        currentCleanupBytes = bytesDone.coerceIn(0L, safeItemTotal)
        currentCleanupItemTotalBytes = safeItemTotal
        return snapshot()
    }

    fun completeCleanupItem(@Suppress("UNUSED_PARAMETER") itemBytes: Long): CryptoDualProgressSnapshot {
        completedCleanupItems += 1
        currentCleanupBytes = 0L
        currentCleanupItemTotalBytes = 0L
        return snapshot()
    }

    fun completeSkippedItem(itemBytes: Long): CryptoDualProgressSnapshot {
        completeTransferItem(itemBytes)
        return completeCleanupItem(itemBytes)
    }

    fun snapshot(): CryptoDualProgressSnapshot {
        val effectiveTotalItems = maxOf(safeTotalItems, completedTransferItems, completedCleanupItems, 1)
        val transferBar = computeBarPermille(
            completedItems = completedTransferItems,
            totalItems = safeTotalItems,
            currentBytes = currentTransferBytes,
            currentItemTotalBytes = currentTransferItemTotalBytes
        )
        val cleanupBar = computeBarPermille(
            completedItems = completedCleanupItems,
            totalItems = safeTotalItems,
            currentBytes = currentCleanupBytes,
            currentItemTotalBytes = currentCleanupItemTotalBytes
        )
        val transferWeight = if (isEncrypt) ENCRYPT_TRANSFER_WEIGHT else DECRYPT_TRANSFER_WEIGHT
        val cleanupWeight = WEIGHT_TOTAL - transferWeight
        val notificationBar = ((transferBar * transferWeight + cleanupBar * cleanupWeight) / WEIGHT_TOTAL)
            .coerceIn(0, BAR_MAX)
        return CryptoDualProgressSnapshot(
            transferCurrent = completedTransferItems.coerceIn(0, effectiveTotalItems),
            transferTotal = safeTotalItems,
            transferBarCurrent = transferBar,
            transferBarMax = BAR_MAX,
            cleanupCurrent = completedCleanupItems.coerceIn(0, effectiveTotalItems),
            cleanupTotal = safeTotalItems,
            cleanupBarCurrent = cleanupBar,
            cleanupBarMax = BAR_MAX,
            notificationCurrent = notificationBar,
            notificationMax = BAR_MAX,
        )
    }

    fun shouldPublishUiUpdate(
        snapshot: CryptoDualProgressSnapshot,
        nowMs: Long,
        minIntervalMs: Long,
    ): Boolean {
        val itemCountChanged = snapshot.transferCurrent != lastPublishedTransferItems ||
            snapshot.cleanupCurrent != lastPublishedCleanupItems
        val atBoundary = (snapshot.transferTotal > 0 && snapshot.transferCurrent >= snapshot.transferTotal &&
            snapshot.transferBarCurrent >= BAR_MAX) ||
            (snapshot.cleanupTotal > 0 && snapshot.cleanupCurrent >= snapshot.cleanupTotal &&
                snapshot.cleanupBarCurrent >= BAR_MAX)
        val intervalElapsed = nowMs - lastPublishedMs >= minIntervalMs
        if (itemCountChanged || atBoundary || intervalElapsed) {
            lastPublishedTransferItems = snapshot.transferCurrent
            lastPublishedCleanupItems = snapshot.cleanupCurrent
            lastPublishedMs = nowMs
            return true
        }
        return false
    }

    /**
     * Per-item fraction model: completed items plus the current item's byte fraction, divided
     * by the fixed item total. The denominator never grows mid-operation, so the bar cannot
     * lag behind the estimate and snap to the maximum when the last item completes.
     */
    private fun computeBarPermille(
        completedItems: Int,
        totalItems: Int,
        currentBytes: Long,
        currentItemTotalBytes: Long,
    ): Int {
        if (totalItems > 0 && completedItems >= totalItems) {
            return BAR_MAX
        }
        val safeItems = maxOf(totalItems, 1)
        val fraction = if (currentItemTotalBytes > 0L) {
            (currentBytes.toDouble() / currentItemTotalBytes.toDouble()).coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        val effectiveCompleted = completedItems.coerceIn(0, safeItems)
        return (((effectiveCompleted + fraction) / safeItems) * BAR_MAX).toInt().coerceIn(0, BAR_MAX)
    }

    companion object {
        const val BAR_MAX = 1000
        private const val WEIGHT_TOTAL = 100
        private const val ENCRYPT_TRANSFER_WEIGHT = 70
        private const val DECRYPT_TRANSFER_WEIGHT = 95
    }
}

interface CryptoByteProgressCallbacks {
    fun onTransferBytes(bytesDone: Long, totalBytes: Long) = Unit
    fun onTransferItemCompleted(itemBytes: Long) = Unit
    fun onCleanupBytes(bytesDone: Long, totalBytes: Long) = Unit
    fun onCleanupItemCompleted(itemBytes: Long) = Unit
}

object CryptoByteProgressScope {
    private val current = ThreadLocal<CryptoByteProgressCallbacks?>()

    fun <T> withCallbacks(callbacks: CryptoByteProgressCallbacks?, block: () -> T): T {
        val previous = current.get()
        current.set(callbacks)
        return try {
            block()
        } finally {
            if (previous != null) current.set(previous) else current.remove()
        }
    }

    fun reportTransferBytes(bytesDone: Long, totalBytes: Long) {
        current.get()?.onTransferBytes(bytesDone, totalBytes)
    }

    fun reportTransferItemCompleted(itemBytes: Long) {
        current.get()?.onTransferItemCompleted(itemBytes)
    }

    fun reportCleanupBytes(bytesDone: Long, totalBytes: Long) {
        current.get()?.onCleanupBytes(bytesDone, totalBytes)
    }

    fun reportCleanupItemCompleted(itemBytes: Long) {
        current.get()?.onCleanupItemCompleted(itemBytes)
    }
}

internal fun CryptoProgressDialog.bindDualTracker(
    tracker: CryptoDualProgressTracker,
    minIntervalMs: Long = DELETE_UI_PROGRESS_INTERVAL_MS
): CryptoByteProgressCallbacks {
    val dialog = this
    return object : CryptoByteProgressCallbacks {
        override fun onTransferBytes(bytesDone: Long, totalBytes: Long) {
            dialog.publishDualProgress(
                tracker = tracker,
                snapshot = tracker.updateTransferBytes(bytesDone, totalBytes),
                minIntervalMs = minIntervalMs
            )
        }

        override fun onTransferItemCompleted(itemBytes: Long) {
            dialog.publishDualProgress(
                tracker = tracker,
                snapshot = tracker.completeTransferItem(itemBytes),
                force = true,
                minIntervalMs = minIntervalMs
            )
        }

        override fun onCleanupBytes(bytesDone: Long, totalBytes: Long) {
            dialog.publishDualProgress(
                tracker = tracker,
                snapshot = tracker.updateCleanupBytes(bytesDone, totalBytes),
                minIntervalMs = minIntervalMs
            )
        }

        override fun onCleanupItemCompleted(itemBytes: Long) {
            dialog.publishDualProgress(
                tracker = tracker,
                snapshot = tracker.completeCleanupItem(itemBytes),
                force = true,
                minIntervalMs = minIntervalMs
            )
        }
    }
}

/**
 * Pure formatting helpers shared by the progress dialog and the foreground-service notification.
 */
object OperationProgressFormatter {
    private const val PERCENT_MAX = 100

    fun computePercent(current: Int, max: Int): Int {
        if (max <= 0) {
            return 0
        }
        val clamped = current.coerceIn(0, max)
        return ((clamped.toFloat() / max) * PERCENT_MAX).toInt().coerceIn(0, PERCENT_MAX)
    }

    fun formatCountSummary(
        current: Int,
        total: Int,
        barCurrent: Int = current,
        barMax: Int = total
    ): String {
        val percent = when {
            barMax > 0 -> computePercent(barCurrent, barMax)
            total > 0 -> computePercent(current, total)
            else -> 0
        }
        return "$current / $total ($percent%)"
    }

    fun resolveNotificationContentText(
        current: Int,
        max: Int,
        indeterminate: Boolean,
        explicitText: String
    ): String {
        if (explicitText.isNotEmpty()) {
            return explicitText
        }
        if (indeterminate) {
            return ""
        }
        return formatCountSummary(current = current, total = max, barCurrent = current, barMax = max)
    }
}

/**
 * Ensures Android 13+ notification permission has been requested once before starting a foreground
 * file operation so the two-tier [org.fossify.gallery.helpers.operations.FileOperationService]
 * notification is actually visible when the user backgrounds the app.
 */
fun BaseSimpleActivity.ensureNotificationPermissionThenRun(onReady: (notificationsAllowed: Boolean) -> Unit) {
    if (FileOperationService.ANDROID_NOTIFICATIONS_SUSPENDED) {
        onReady(false)
        return
    }
    if (!isTiramisuPlus() || hasPermission(PERMISSION_POST_NOTIFICATIONS)) {
        onReady(true)
        return
    }
    if (!config.notificationsEnabled || config.wasNotificationPermissionAsked) {
        onReady(false)
        return
    }
    config.wasNotificationPermissionAsked = true
    handleNotificationPermission { granted ->
        onReady(granted)
    }
}
