package org.fossify.gallery.extensions

import java.util.concurrent.atomic.AtomicBoolean
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry

private val cryptoConflictScanRetryScheduled = AtomicBoolean(false)

/**
 * One-shot idle retry for a conflict scan that lost the registry race (e.g. startup
 * recovery maintenance right after a cold start). See `resolveCryptoTransferConflicts`.
 */
internal fun scheduleCryptoConflictScanRetry(retry: () -> Unit) {
    if (!cryptoConflictScanRetryScheduled.compareAndSet(false, true)) return
    lateinit var listener: () -> Unit
    listener = {
        ForegroundOperationRegistry.removeIdleListener(listener)
        cryptoConflictScanRetryScheduled.set(false)
        retry.invoke()
    }
    ForegroundOperationRegistry.addIdleListener(listener)
    if (!ForegroundOperationRegistry.isActive) {
        listener.invoke()
    }
}
