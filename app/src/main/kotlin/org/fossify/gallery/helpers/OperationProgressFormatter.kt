package org.fossify.gallery.helpers

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.helpers.PERMISSION_POST_NOTIFICATIONS
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.operations.FileOperationService

enum class FolderCryptoPhase {
    TRANSFER,
    CLEANUP,
}

data class FolderCryptoProgress(
    val phase: FolderCryptoPhase,
    val current: Int,
    val total: Int,
    val barCurrent: Int,
    val barMax: Int,
)

internal class FolderCryptoProgressTracker(private val totalItems: Int) {
    private var folderTransferBase = 0
    private var lastFolderTransfer = 0
    private var folderCleanupBase = 0
    private var lastFolderCleanup = 0
    private var lastPublishedPhase: FolderCryptoPhase? = null
    private var lastPublishedMs = 0L

    fun beginFolder() {
        folderTransferBase += lastFolderTransfer
        lastFolderTransfer = 0
        folderCleanupBase += lastFolderCleanup
        lastFolderCleanup = 0
    }

    fun shouldPublishUiUpdate(progress: FolderCryptoProgress, nowMs: Long, minIntervalMs: Long): Boolean {
        val phaseChanged = progress.phase != lastPublishedPhase
        val atBoundary = progress.current <= 0 || progress.current >= progress.total
        val intervalElapsed = nowMs - lastPublishedMs >= minIntervalMs
        if (phaseChanged || atBoundary || intervalElapsed) {
            lastPublishedPhase = progress.phase
            lastPublishedMs = nowMs
            return true
        }
        return false
    }

    fun onProgress(progress: FolderCryptoProgress): FolderCryptoProgress {
        return when (progress.phase) {
            FolderCryptoPhase.TRANSFER -> {
                lastFolderTransfer = progress.current.coerceAtLeast(0)
                val done = folderTransferBase + lastFolderTransfer
                val safeTotal = maxOf(totalItems, done, 1)
                val clampedDone = done.coerceIn(0, safeTotal)
                val bar = (clampedDone * TRANSFER_BAR_WEIGHT) / safeTotal
                FolderCryptoProgress(
                    phase = FolderCryptoPhase.TRANSFER,
                    current = clampedDone,
                    total = safeTotal,
                    barCurrent = bar,
                    barMax = BAR_MAX,
                )
            }
            FolderCryptoPhase.CLEANUP -> {
                lastFolderCleanup = progress.current.coerceAtLeast(0)
                val done = folderCleanupBase + lastFolderCleanup
                val cleanupTotal = if (totalItems > progress.total) {
                    maxOf(totalItems, done, 1)
                } else {
                    maxOf(progress.total, done, 1)
                }
                val clampedDone = done.coerceIn(0, cleanupTotal)
                val bar = TRANSFER_BAR_WEIGHT + (clampedDone * CLEANUP_BAR_WEIGHT) / cleanupTotal
                FolderCryptoProgress(
                    phase = FolderCryptoPhase.CLEANUP,
                    current = clampedDone,
                    total = cleanupTotal,
                    barCurrent = bar.coerceIn(TRANSFER_BAR_WEIGHT, BAR_MAX),
                    barMax = BAR_MAX,
                )
            }
        }
    }

    companion object {
        const val TRANSFER_BAR_WEIGHT = 70
        const val CLEANUP_BAR_WEIGHT = 30
        const val BAR_MAX = 100
    }
}

internal fun emitFolderPhaseProgress(
    onPhaseProgress: ((FolderCryptoProgress) -> Unit)?,
    onProgress: ((Int, Int) -> Unit)?,
    phase: FolderCryptoPhase,
    completed: Int,
    total: Int,
) {
    val barMax = FolderCryptoProgressTracker.BAR_MAX
    val barCurrent = if (total <= 0) {
        if (phase == FolderCryptoPhase.CLEANUP) barMax else 0
    } else if (phase == FolderCryptoPhase.TRANSFER) {
        (completed.coerceIn(0, total) * FolderCryptoProgressTracker.TRANSFER_BAR_WEIGHT) / total
    } else {
        FolderCryptoProgressTracker.TRANSFER_BAR_WEIGHT +
            (completed.coerceIn(0, total) * FolderCryptoProgressTracker.CLEANUP_BAR_WEIGHT) / total
    }
    onPhaseProgress?.invoke(
        FolderCryptoProgress(
            phase = phase,
            current = completed,
            total = total,
            barCurrent = barCurrent,
            barMax = barMax,
        ),
    )
    onProgress?.invoke(completed, total)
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
