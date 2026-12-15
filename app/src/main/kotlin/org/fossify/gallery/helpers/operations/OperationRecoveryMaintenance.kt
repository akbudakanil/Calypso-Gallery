package org.fossify.gallery.helpers.operations

import android.content.Context
import java.util.concurrent.CountDownLatch
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.helpers.CryptoManager

/**
 * Runs the heavy startup reconciliation (orphan staging cleanup, metadata reconciliation,
 * verified-move source cleanup, Phase-2 wipes, skipped-crypto cleanup) off the prompt's critical
 * path. The resume prompt only needs the journal rows, so it can be shown as soon as they are
 * readable while this pass continues under the foreground operation registry.
 *
 * Holding the registry serializes maintenance with user-started operations and defers key wipes
 * until the cleanup completes; the prompt still renders while maintenance owns the token. Every
 * prompt action (Yes/No) awaits the active handle before mutating journal rows or files so
 * reconciliation can never race resume.
 */
internal object OperationRecoveryMaintenance {

    private const val OWNER = "recovery-maintenance"

    internal class Handle {
        private val done = CountDownLatch(1)

        @Volatile
        var initialSkipDialogs: List<OperationRecovery.PendingSkippedDialog> = emptyList()
            internal set

        @Volatile
        internal var ownerThread: Thread? = null

        @Volatile
        internal var completed = false
            private set

        internal fun complete() {
            completed = true
            done.countDown()
        }

        internal fun awaitCompletion() {
            try {
                done.await()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }

        internal fun await(): List<OperationRecovery.PendingSkippedDialog> {
            awaitCompletion()
            return initialSkipDialogs
        }
    }

    private val lock = Any()

    @Volatile
    private var activeHandle: Handle? = null

    fun start(context: Context): Handle {
        synchronized(lock) {
            val current = activeHandle
            if (current != null && !current.completed) return current
            val handle = Handle()
            activeHandle = handle
            runWithRegistry(context.applicationContext, handle)
            return handle
        }
    }

    private fun runWithRegistry(appContext: Context, handle: Handle) {
        ensureBackgroundThread {
            if (!awaitRegistryOwnership(appContext, handle)) {
                finish(handle)
                return@ensureBackgroundThread
            }
            try {
                ForegroundOperationRegistry.touchHeartbeat()
                OperationRecovery.reconcile(appContext)
                if (CryptoManager.isVaultUnlocked) {
                    ForegroundOperationRegistry.touchHeartbeat()
                    OperationReconciler.reconcileVaultRecycleBinAfterCrash(appContext)
                    ForegroundOperationRegistry.touchHeartbeat()
                    OperationRecovery.reconcileSilentCopyMoveAfterCrash(appContext, isVaultUnlocked = true)
                    ForegroundOperationRegistry.touchHeartbeat()
                    OperationRecovery.resumeSilentPhase2EncryptWipes(appContext)
                    ForegroundOperationRegistry.touchHeartbeat()
                    handle.initialSkipDialogs =
                        OperationRecovery.processPendingSkippedCryptoWork(appContext)
                }
            } catch (_: Throwable) {
                // Best-effort maintenance; reconciliation is idempotent and retried next launch.
            } finally {
                releaseAndFinish(appContext, handle)
            }
        }
    }

    /**
     * Waits for any startup pending-wipe or user operation to release the registry, then acquires
     * it for the maintenance pass. Failing to acquire does not drop the pass: the handle stays
     * pending until a token is obtained so prompt answers that await it always happen after
     * reconciliation.
     */
    private fun awaitRegistryOwnership(appContext: Context, handle: Handle): Boolean {
        val thread = Thread.currentThread()
        while (!handle.completed) {
            handle.ownerThread = thread
            if (ForegroundOperationRegistry.acquire(appContext, OWNER)) return true
            handle.ownerThread = null

            val idle = CountDownLatch(1)
            val listener: () -> Unit = { idle.countDown() }
            ForegroundOperationRegistry.addIdleListener(listener)
            try {
                if (!ForegroundOperationRegistry.isActive) idle.countDown()
                idle.await()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return false
            } finally {
                ForegroundOperationRegistry.removeIdleListener(listener)
            }
        }
        return false
    }

    private fun releaseAndFinish(appContext: Context, handle: Handle) {
        try {
            ForegroundOperationRegistry.release(appContext, OWNER)
        } finally {
            handle.ownerThread = null
            finish(handle)
        }
    }

    private fun finish(handle: Handle) {
        handle.complete()
        synchronized(lock) {
            if (activeHandle === handle) activeHandle = null
        }
    }

    /** Test/debug only: drops the active handle so a fresh pass can start in the same process. */
    fun resetForTests() {
        synchronized(lock) {
            activeHandle?.ownerThread = null
            activeHandle?.complete()
            activeHandle = null
        }
    }

    fun isRegistryOwnedByMaintenance(): Boolean {
        val handle = activeHandle ?: return false
        if (handle.completed) return false
        val thread = handle.ownerThread ?: return false
        return ForegroundOperationRegistry.isActiveOnThread(thread)
    }
}
