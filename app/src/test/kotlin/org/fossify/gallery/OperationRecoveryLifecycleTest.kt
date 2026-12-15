package org.fossify.gallery

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.fossify.gallery.interfaces.PendingOperationsDao
import org.fossify.gallery.helpers.operations.BatchOperationInfo
import org.fossify.gallery.helpers.operations.JournalItem
import org.fossify.gallery.helpers.operations.OperationContext
import org.fossify.gallery.helpers.operations.OperationJournal
import org.fossify.gallery.helpers.operations.OperationRecovery
import org.fossify.gallery.helpers.operations.OperationRecovery.PromptEntryAction
import org.fossify.gallery.helpers.operations.OperationRecovery.PromptMode
import org.fossify.gallery.helpers.operations.OperationRecovery.PromptSelection
import org.fossify.gallery.models.PendingOperation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Verifies lifecycle deferral behavior when crash-recovery checks run during `Activity.onResume()`.
 */
class OperationRecoveryLifecycleTest {

    private val fakeDao = InMemoryPendingOperationsDao()

    @Before
    fun setUp() {
        OperationJournal.initForTest(fakeDao)
        OperationRecovery.resetForTests()
    }

    @After
    fun tearDown() {
        OperationJournal.initForTest(null)
        OperationRecovery.resetForTests()
    }

    @Test
    fun resolvePromptEntryActionDefersWhenStartedOrCreatedWithoutLocks() {
        assertEquals(
            PromptEntryAction.DEFER_UNTIL_RESUMED,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.STARTED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.DEFER_UNTIL_RESUMED,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.CREATED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
    }

    @Test
    fun resolvePromptEntryActionProceedsOnlyWhenResumedWithoutLocks() {
        assertEquals(
            PromptEntryAction.PROCEED,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
    }

    @Test
    fun resolvePromptEntryActionSkipsWhenFinishingDestroyedOrLocked() {
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = true,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = true,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.DESTROYED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.STARTED,
                isAppLockGateOpen = true,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = true,
            ),
        )
    }

    @Test
    fun registerOneShotOnResumeObserverFiresOnceAndDeduplicates() {
        val registry = createTestLifecycleRegistry()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)

        var triggerCount = 0
        assertTrue(OperationRecovery.registerOneShotOnResumeObserver(registry) { triggerCount++ })
        assertFalse(OperationRecovery.registerOneShotOnResumeObserver(registry) { triggerCount++ })
        assertEquals(0, triggerCount)

        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertEquals(1, triggerCount)

        registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertEquals(1, triggerCount)
    }

    @Test
    fun registerOneShotOnResumeObserverDetachesOnDestroyAndHandlesImmediateStates() {
        val destroyedFlow = createTestLifecycleRegistry()
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_START)

        var destroyedFlowCount = 0
        assertTrue(OperationRecovery.registerOneShotOnResumeObserver(destroyedFlow) { destroyedFlowCount++ })
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        assertEquals(0, destroyedFlowCount)
        assertFalse(OperationRecovery.registerOneShotOnResumeObserver(destroyedFlow) { destroyedFlowCount++ })
        assertEquals(0, destroyedFlowCount)

        val alreadyResumed = createTestLifecycleRegistry()
        alreadyResumed.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        alreadyResumed.handleLifecycleEvent(Lifecycle.Event.ON_START)
        alreadyResumed.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        var immediateCount = 0
        assertFalse(OperationRecovery.registerOneShotOnResumeObserver(alreadyResumed) { immediateCount++ })
        assertEquals(1, immediateCount)
    }

    @Test
    fun shouldPromptBeforeMaintenanceOnlyForActionableStates() {
        fun selectionOf(kind: String, state: String): PromptSelection {
            val item = PendingOperation(
                operationId = "op_$kind",
                itemIndex = 0,
                kind = kind,
                state = state
            )
            return PromptSelection(
                operationIds = setOf(item.operationId),
                items = listOf(item),
                mode = PromptMode.STANDARD,
                distinctKinds = listOf(kind)
            )
        }

        assertTrue(
            OperationRecovery.shouldPromptBeforeMaintenance(
                selectionOf(OperationJournal.KIND_COPY, OperationJournal.STATE_PENDING)
            )
        )
        assertTrue(
            OperationRecovery.shouldPromptBeforeMaintenance(
                selectionOf(OperationJournal.KIND_ENCRYPT, OperationJournal.STATE_AWAITING_SKIP_CONFIRM)
            )
        )
        assertTrue(
            OperationRecovery.shouldPromptBeforeMaintenance(
                selectionOf(OperationJournal.KIND_ENCRYPT, OperationJournal.STATE_VERIFIED)
            )
        )
        assertFalse(
            "Verified plain rows settle silently in reconciliation and never prompt early",
            OperationRecovery.shouldPromptBeforeMaintenance(
                selectionOf(OperationJournal.KIND_MOVE, OperationJournal.STATE_VERIFIED)
            )
        )
        assertFalse(
            OperationRecovery.shouldPromptBeforeMaintenance(
                PromptSelection(emptySet(), emptyList(), PromptMode.NONE, emptyList())
            )
        )
    }

    @Test
    fun verifiedPlainMoveOnlySelectionIsSilentButPendingCopyPrompts() {
        fakeDao.upsert(
            PendingOperation(
                operationId = "move_verified",
                itemIndex = 0,
                kind = OperationJournal.KIND_MOVE,
                state = OperationJournal.STATE_VERIFIED,
                sourcePath = "/src/a.jpg",
                destPath = "/dst/a.jpg",
                sourceSize = 1L
            )
        )
        assertEquals(
            PromptMode.NONE,
            OperationRecovery.selectPromptBatch(isVaultUnlocked = false).mode
        )

        fakeDao.upsert(
            PendingOperation(
                operationId = "copy_pending",
                itemIndex = 0,
                kind = OperationJournal.KIND_COPY,
                state = OperationJournal.STATE_PENDING,
                sourcePath = "/src/b.jpg",
                destPath = "/dst/b.jpg",
                sourceSize = 1L
            )
        )
        val selection = OperationRecovery.selectPromptBatch(isVaultUnlocked = false)
        assertEquals(PromptMode.STANDARD, selection.mode)
        assertEquals(setOf("copy_pending"), selection.operationIds)
        assertFalse(selection.requiresVaultUnlock)
    }

    @Test
    fun verifiedEncryptPhase2IsPromptableOnlyWhileVaultLocked() {
        val batch = BatchOperationInfo(isMove = true, wipeSource = true, deleteSource = true)
        val ctx = OperationContext("enc_phase2", kind = OperationJournal.KIND_ENCRYPT, batch = batch)
        OperationJournal.beginBatch(
            ctx,
            listOf(
                JournalItem(
                    sourcePath = "/src/a.jpg",
                    destPath = "/vault/a.jpg.bin",
                    sourceSize = 1L,
                    kind = OperationJournal.KIND_ENCRYPT
                )
            )
        )
        OperationJournal.markVerified(ctx.copy(itemIndex = 0), "fp", "/vault/a.jpg.bin")

        assertEquals(
            PromptMode.STANDARD,
            OperationRecovery.selectPromptBatch(isVaultUnlocked = false).mode
        )
        assertEquals(
            PromptMode.NONE,
            OperationRecovery.selectPromptBatch(isVaultUnlocked = true).mode
        )
    }

    @Test
    fun discardOperationsClearsVerifiedRowsSoPromptNeverRepeats() {
        val batch = BatchOperationInfo(isMove = true, wipeSource = true, deleteSource = true)
        val ctx = OperationContext("enc_aborted", kind = OperationJournal.KIND_ENCRYPT, batch = batch)
        OperationJournal.beginBatch(
            ctx,
            listOf(
                JournalItem("/src/done.jpg", "/vault/done.jpg.bin", 1L, kind = OperationJournal.KIND_ENCRYPT),
                JournalItem("/src/left.jpg", "/vault/left.jpg.bin", 1L, kind = OperationJournal.KIND_ENCRYPT)
            )
        )
        OperationJournal.markVerified(ctx.copy(itemIndex = 0), "fp", "/vault/done.jpg.bin")

        assertEquals(
            PromptMode.STANDARD,
            OperationRecovery.selectPromptBatch(isVaultUnlocked = false).mode
        )

        OperationRecovery.discardOperations(setOf("enc_aborted"))

        assertTrue(OperationJournal.allItems().isEmpty())
        assertEquals(
            PromptMode.NONE,
            OperationRecovery.selectPromptBatch(isVaultUnlocked = false).mode
        )
        assertEquals(
            PromptMode.NONE,
            OperationRecovery.selectPromptBatch(isVaultUnlocked = true).mode
        )
    }

    @Test
    fun promptIsTriggeredCentrallyFromSimpleActivityOnResume() {
        val simpleActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SimpleActivity.kt"
        ).readText()
        val onResumeBody = simpleActivity.substringAfter("override fun onResume()")
            .substringBefore("override fun onStop()")
        assertTrue(
            "Every SimpleActivity screen must surface the recovery prompt on resume",
            onResumeBody.contains("OperationRecovery.maybePromptResume(this)")
        )

        val mainActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt"
        ).readText()
        val mainOnResume = mainActivity.substringAfter("override fun onResume()")
            .substringBefore("private fun hasDisplayedVaultDirs()")
        assertFalse(
            "MainActivity must not double-trigger the prompt next to SimpleActivity",
            mainOnResume.contains("OperationRecovery.maybePromptResume(this)")
        )
        assertTrue(
            "Explicit vault-entry re-trigger must stay",
            mainActivity.substringAfter("private fun enterSecretVault(alreadyUnlocked: Boolean)")
                .substringBefore("private fun tryToggleTemporarilyShowHidden()")
                .contains("OperationRecovery.maybePromptResume(this)")
        )

        val mediaActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt"
        ).readText()
        val mediaOnResume = mediaActivity.substringAfter("override fun onResume()")
            .substringBefore("override fun onPause()")
        assertFalse(
            "MediaActivity must not double-trigger the prompt next to SimpleActivity",
            mediaOnResume.contains("OperationRecovery.maybePromptResume(this)")
        )
    }

    @Test
    fun everyPromptAnswerAwaitsStartupMaintenanceBeforeMutating() {
        val recovery = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationRecovery.kt"
        ).readText()
        val negativeBody = recovery.substringAfter(".setNegativeButton(org.fossify.commons.R.string.no)")
            .substringBefore(".apply {", missingDelimiterValue = "")
        assertTrue(
            "No must await maintenance before discarding journal rows",
            negativeBody.indexOf("maintenanceHandle.awaitCompletion()") in
                0 until negativeBody.indexOf("discardOperations(targetOpIds)")
        )
        assertTrue(
            "Crypto Yes must await maintenance before re-running silent passes",
            recovery.contains("val awaitedSkipDialogs = maintenanceHandle.await()")
        )

        val plainResume = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationRecoveryPlainResume.kt"
        ).readText()
        assertTrue(
            "Plain Yes must await maintenance before reading rows or resuming",
            plainResume.indexOf("maintenance.awaitCompletion()") in
                0 until plainResume.indexOf("OperationJournal.resumableItems()")
        )

        val maintenance = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationRecoveryMaintenance.kt"
        ).readText()
        assertTrue(
            "Maintenance must serialize on the foreground registry instead of racing live ops",
            maintenance.contains("ForegroundOperationRegistry.acquire(appContext, OWNER)")
        )
        assertTrue(
            "Prompt checks must proceed while maintenance owns the registry",
            recovery.contains("OperationRecoveryMaintenance.isRegistryOwnedByMaintenance()")
        )
    }

    @Test
    fun promptDoesNotWaitForStartupPendingWipeAndWipeRetriesWhenBusy() {
        val recovery = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationRecovery.kt"
        ).readText()
        assertTrue(
            "Startup pending-wipe must not delay the prompt; answers still await maintenance",
            recovery.contains("isActiveWithOwner(PENDING_WIPE_OWNER)")
        )

        val wipe = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerWipe.kt"
        ).readText()
        assertTrue(
            "Pending wipe must retry on idle when another operation won the registry race",
            wipe.contains("schedulePendingWipeRetry(context)") &&
                wipe.contains("ForegroundOperationRegistry.addIdleListener(retry)")
        )

        val app = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/App.kt"
        ).readText()
        assertTrue(
            "External content intents must skip the vault lock gate and its privacy curtain",
            app.contains("activity.isExternalContentIntent()") &&
                app.contains("intent?.getBooleanExtra(IS_FROM_GALLERY, false) != true")
        )
    }

    private fun locateAppFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../app/$relativePath")
        )
        return candidates.first { it.exists() }
    }

    private class InMemoryPendingOperationsDao : PendingOperationsDao {
        private val rows = ArrayList<PendingOperation>()
        private var nextId = 1L

        @Synchronized
        override fun all(): List<PendingOperation> = rows.map { it.copy() }

        @Synchronized
        override fun forOperation(operationId: String): List<PendingOperation> =
            rows.filter { it.operationId == operationId }.map { it.copy() }

        @Synchronized
        override fun findItem(operationId: String, itemIndex: Int): PendingOperation? =
            rows.firstOrNull { it.operationId == operationId && it.itemIndex == itemIndex }?.copy()

        @Synchronized
        override fun operationIds(): List<String> = rows.map { it.operationId }.distinct()

        @Synchronized
        override fun activeItems(): List<PendingOperation> =
            rows.filter {
                it.state in setOf(
                    OperationJournal.STATE_PENDING,
                    OperationJournal.STATE_IN_FLIGHT,
                    OperationJournal.STATE_COPIED_UNVERIFIED,
                    OperationJournal.STATE_WAITING_FOR_SPACE
                )
            }.map { it.copy() }

        @Synchronized
        override fun resumableItems(): List<PendingOperation> =
            rows.filter {
                it.state !in setOf(
                    OperationJournal.STATE_SOURCE_DELETED,
                    OperationJournal.STATE_SKIPPED_CONFLICT,
                    OperationJournal.STATE_FAILED,
                    OperationJournal.STATE_SPACE_CHECK_FAILED
                )
            }.map { it.copy() }

        @Synchronized
        override fun upsert(item: PendingOperation) {
            val idx = rows.indexOfFirst { it.operationId == item.operationId && it.itemIndex == item.itemIndex }
            val copy = item.copy(id = if (item.id == 0L) nextId++ else item.id)
            if (idx >= 0) rows[idx] = copy else rows.add(copy)
        }

        @Synchronized
        override fun upsertAll(items: List<PendingOperation>) {
            items.forEach { upsert(it) }
        }

        @Synchronized
        override fun updateState(
            operationId: String,
            itemIndex: Int,
            state: String,
            updatedAt: Long,
            stagingPath: String,
            sourceFingerprint: String,
            destFingerprint: String,
            message: String
        ) {
            val idx = rows.indexOfFirst { it.operationId == operationId && it.itemIndex == itemIndex }
            if (idx >= 0) {
                rows[idx] = rows[idx].copy(
                    state = state,
                    updatedAt = updatedAt,
                    stagingPath = stagingPath,
                    sourceFingerprint = sourceFingerprint,
                    destFingerprint = destFingerprint,
                    message = message
                )
            }
        }

        @Synchronized
        override fun deleteOperation(operationId: String) {
            rows.removeAll { it.operationId == operationId }
        }

        @Synchronized
        override fun clear() {
            rows.clear()
        }
    }

    private fun createTestLifecycleRegistry(): LifecycleRegistry {
        lateinit var registry: LifecycleRegistry
        val owner = object : LifecycleOwner {
            override val lifecycle: Lifecycle get() = registry
        }
        registry = LifecycleRegistry.createUnsafe(owner)
        return registry
    }
}
