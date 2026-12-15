package org.fossify.gallery.helpers.operations

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.dialogs.CryptoProgressDialog
import org.fossify.gallery.helpers.OperationNotificationCategory

/**
 * Plain COPY/MOVE/DELETE resume after process death: no vault unlock and no fresh conflict
 * scan — recorded resolutions and the already-landed destination reuse in the executor apply,
 * so thousands of remaining files continue directly past the already-moved prefix.
 *
 * Waits for startup maintenance/reconciliation before reading rows or running the executor so
 * `IN_FLIGHT`/`COPIED_UNVERIFIED` rows are reset and orphan staging is cleaned first.
 */
internal fun BaseSimpleActivity.startPlainJournalResume(
    targetOpIds: Set<String>,
    maintenance: OperationRecoveryMaintenance.Handle
) {
    ensureBackgroundThread {
        maintenance.awaitCompletion()
        val remainingItems = OperationJournal.resumableItems()
            .filter { it.operationId in targetOpIds }
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            if (remainingItems.isEmpty()) {
                toast(R.string.resume_done)
                return@runOnUiThread
            }
            val progressDialog = CryptoProgressDialog(
                activity = this@startPlainJournalResume,
                max = remainingItems.size,
                titleId = R.string.resume_operations_title,
                notificationChannelId = OperationNotificationCategory.CHANNEL_COPY_MOVE,
                enableNotification = true
            )
            var lastUiProgressMs = 0L
            ensureBackgroundThread {
                OperationRecovery.resume(
                    context = this@startPlainJournalResume,
                    operationIds = targetOpIds,
                    conflictOverride = null,
                    onProgress = { current, total ->
                        val now = System.currentTimeMillis()
                        if (current == 0 || current >= total || now - lastUiProgressMs >= 80L) {
                            lastUiProgressMs = now
                            runOnUiThread { progressDialog.updateProgress(current, total) }
                        }
                    }
                ) { success ->
                    runOnUiThread {
                        try {
                            progressDialog.dismiss()
                        } catch (_: Exception) {}
                        if (!isFinishing && !isDestroyed) {
                            toast(if (success) R.string.resume_done else R.string.resume_failed)
                        }
                    }
                }
            }
        }
    }
}
