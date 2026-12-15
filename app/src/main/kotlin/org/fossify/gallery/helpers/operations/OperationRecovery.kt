package org.fossify.gallery.helpers.operations

import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.io.File
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.views.MyTextView
import org.fossify.gallery.App
import org.fossify.gallery.R
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.dialogs.CryptoProgressDialog
import org.fossify.gallery.dialogs.deleteSkippedCryptoSourcesBlocking
import org.fossify.gallery.dialogs.getSkippedEncryptFilesMode
import org.fossify.gallery.dialogs.resolveSkippedCryptoFiles
import org.fossify.gallery.extensions.TransferPairSpec
import org.fossify.gallery.extensions.ensureVaultUnlocked
import org.fossify.gallery.extensions.resolveCryptoTransferConflicts
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_DELETE
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_KEEP
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.OperationNotificationCategory
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.ensureNotificationPermissionThenRun
import org.fossify.gallery.models.PendingOperation

/**
 * ADR 0003 §7/§9 — process-death recovery.
 *
 * Called at app start (and after vault unlock for encrypted operations). It removes orphan staging
 * files, resets interrupted items to PENDING so they are rewritten from their intact source, and
 * offers one dialog to continue every interrupted operation.
 */
object OperationRecovery {

    private val promptedOperationIds = java.util.Collections.synchronizedSet(HashSet<String>())

    private val promptCheckInFlight = AtomicBoolean(false)
    private val pendingPromptRecheck = AtomicBoolean(false)
    private val idleRetryRegistered = AtomicBoolean(false)
    private val pendingResumeObservers = WeakHashMap<Lifecycle, LifecycleEventObserver>()

    @Volatile
    private var pendingActivityRef: WeakReference<BaseSimpleActivity>? = null

    @Volatile
    private var activeResumeDialogRef: WeakReference<AlertDialog>? = null

    private val registryIdleListener: () -> Unit = {
        val target = pendingActivityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
        target?.runOnUiThread {
            val resumed = pendingActivityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
            if (resumed != null && !ForegroundOperationRegistry.isActive) {
                maybePromptResume(resumed)
            }
        }
    }

    internal enum class PromptMode { NONE, STANDARD }

    internal enum class PromptEntryAction { PROCEED, DEFER_UNTIL_RESUMED, SKIP }

    internal data class PromptSelection(
        val operationIds: Set<String>,
        val items: List<PendingOperation>,
        val mode: PromptMode,
        val distinctKinds: List<String>,
        /** True when any selected item needs the vault (crypto kind or an encrypted `.bin` side). */
        val requiresVaultUnlock: Boolean = false
    )

    internal data class PendingSkippedDialog(
        val operationId: String,
        val isEncrypt: Boolean,
        val skippedFiles: List<File>,
        val identicalTargetMap: Map<String, File>,
        val forceCleanupEmptyAlbum: Boolean,
        val deleteEmptyAlbumOverride: Boolean? = null
    )

    internal data class ResumeConflictOverride(
        val resolutionsBySourcePath: Map<String, Int> = emptyMap(),
        val identicalSourcePaths: Set<String> = emptySet(),
        val identicalTargetsBySourcePath: Map<String, File> = emptyMap(),
        val nonIdenticalSourcePaths: Set<String> = emptySet(),
        val ignoreRecordedConflictResolutions: Boolean = false
    )

    /** Test/debug only: allow a fresh reconciliation pass in the same process. */
    fun resetForTests() {
        OperationReconciler.reconciled = false
        promptedOperationIds.clear()
        promptCheckInFlight.set(false)
        pendingPromptRecheck.set(false)
        pendingActivityRef = null
        activeResumeDialogRef = null
        synchronized(pendingResumeObservers) {
            pendingResumeObservers.clear()
        }
    }

    internal fun shouldDeferPromptForUiState(
        isFinishing: Boolean,
        isDestroyed: Boolean,
        isActivityResumed: Boolean,
        isAppLockGateOpen: Boolean,
        isVaultReauthPending: Boolean,
    ): Boolean = isFinishing || isDestroyed || !isActivityResumed || isAppLockGateOpen || isVaultReauthPending

    internal fun resolvePromptEntryAction(
        isFinishing: Boolean,
        isDestroyed: Boolean,
        lifecycleState: Lifecycle.State,
        isAppLockGateOpen: Boolean,
        isVaultReauthPending: Boolean,
    ): PromptEntryAction = when {
        isFinishing || isDestroyed || lifecycleState == Lifecycle.State.DESTROYED -> PromptEntryAction.SKIP
        isAppLockGateOpen || isVaultReauthPending -> PromptEntryAction.SKIP
        !lifecycleState.isAtLeast(Lifecycle.State.RESUMED) -> PromptEntryAction.DEFER_UNTIL_RESUMED
        else -> PromptEntryAction.PROCEED
    }

    private fun resolvePromptEntryAction(activity: BaseSimpleActivity): PromptEntryAction =
        resolvePromptEntryAction(
            isFinishing = activity.isFinishing,
            isDestroyed = activity.isDestroyed,
            lifecycleState = activity.lifecycle.currentState,
            isAppLockGateOpen = App.shouldSuppressAppUnlockLaunch(),
            isVaultReauthPending = VaultSessionManager.isReauthPending(),
        )

    private fun detachOnResumeObserver(lifecycle: Lifecycle, observer: LifecycleEventObserver) {
        synchronized(pendingResumeObservers) {
            if (pendingResumeObservers[lifecycle] === observer) pendingResumeObservers.remove(lifecycle)
        }
        lifecycle.removeObserver(observer)
    }

    internal fun registerOneShotOnResumeObserver(lifecycle: Lifecycle, onResume: () -> Unit): Boolean {
        val state = lifecycle.currentState
        if (state == Lifecycle.State.DESTROYED) return false
        if (state.isAtLeast(Lifecycle.State.RESUMED)) {
            onResume()
            return false
        }
        val observer = synchronized(pendingResumeObservers) {
            if (pendingResumeObservers.containsKey(lifecycle)) {
                null
            } else {
                lateinit var created: LifecycleEventObserver
                created = LifecycleEventObserver { source, event ->
                    if (event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_DESTROY) {
                        detachOnResumeObserver(source.lifecycle, created)
                        if (event == Lifecycle.Event.ON_RESUME) onResume()
                    }
                }
                pendingResumeObservers[lifecycle] = created
                created
            }
        }
        observer?.let { lifecycle.addObserver(it) }
        return observer != null
    }

    private fun scheduleOnResumeRetry(activity: BaseSimpleActivity) {
        val targetRef = WeakReference(activity)
        activity.runOnUiThread {
            val target = targetRef.get()?.takeUnless { it.isFinishing || it.isDestroyed } ?: return@runOnUiThread
            registerOneShotOnResumeObserver(target.lifecycle) {
                targetRef.get()?.takeUnless { it.isFinishing || it.isDestroyed }?.let(::maybePromptResume)
            }
        }
    }

    private fun canStartPromptCheck(activity: BaseSimpleActivity): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        pendingActivityRef = WeakReference(activity)
        val entryAction = resolvePromptEntryAction(activity)
        return when {
            ForegroundOperationRegistry.isActive -> { scheduleIdleRetry(activity); false }
            entryAction == PromptEntryAction.DEFER_UNTIL_RESUMED -> { scheduleOnResumeRetry(activity); false }
            entryAction == PromptEntryAction.SKIP -> false
            activeResumeDialogRef?.get()?.isShowing == true -> false
            !promptCheckInFlight.compareAndSet(false, true) -> { pendingPromptRecheck.set(true); false }
            else -> true
        }
    }


    /** Number of interrupted operations still needing a user decision. */
    fun reconcile(context: Context): Int = OperationReconciler.reconcile(context)

    fun cleanupOrphanStaging(context: Context) = OperationReconciler.cleanupOrphanStaging(context)

    internal fun reconcileSilentCopyMoveAfterCrash(context: Context, isVaultUnlocked: Boolean): Int =
        OperationReconciler.reconcileSilentCopyMoveAfterCrash(context, isVaultUnlocked)

    /** Continue every interrupted operation, one item at a time. */
    fun resume(context: Context, onDone: (Boolean) -> Unit) =
        OperationResumeExecutor.resume(
            context = context,
            operationIds = null,
            conflictOverride = null,
            skippedEncryptCollector = null,
            skippedIdenticalMap = null,
            onProgress = null,
            onDone = onDone
        )

    internal fun resume(
        context: Context,
        operationIds: Set<String>? = null,
        conflictOverride: ResumeConflictOverride? = null,
        skippedEncryptCollector: MutableList<File>? = null,
        skippedIdenticalMap: MutableMap<String, File>? = null,
        onProgress: ((current: Int, total: Int) -> Unit)? = null,
        onDone: (Boolean) -> Unit
    ) = OperationResumeExecutor.resume(
        context = context,
        operationIds = operationIds,
        conflictOverride = conflictOverride,
        skippedEncryptCollector = skippedEncryptCollector,
        skippedIdenticalMap = skippedIdenticalMap,
        onProgress = onProgress,
        onDone = onDone
    )

    internal fun resumeSilentPhase2EncryptWipes(context: Context): Int =
        OperationResumeExecutor.resumeSilentPhase2EncryptWipes(context)

    /**
     * Handles persisted post-transfer skipped crypto file decisions:
     * - decrypt batches are cleared silently: skipped files are left in place, never wiped or asked about;
     * - approved deletes or setting == DELETE run silently in background without prompting;
     * - setting == KEEP clears silently;
     * - unanswered ASK batches are returned so UI can re-show [resolveSkippedCryptoFiles].
     */
    internal fun processPendingSkippedCryptoWork(context: Context): List<PendingSkippedDialog> {
        val deferred = OperationJournal.allItems().filter { OperationJournal.hasDeferredSkippedWork(it) }
        if (deferred.isEmpty()) return emptyList()

        val dialogsToReopen = ArrayList<PendingSkippedDialog>()
        deferred.groupBy { it.operationId }.forEach { (opId, rows) ->
            val first = rows.first()
            val isEncrypt = first.kind == OperationJournal.KIND_ENCRYPT
            val batch = OperationJournal.decodeBatch(first.batchPayload)
            val deleteEmptyAlbumOverride = batch?.deleteEmptySourceFolder
            val forceCleanupEmptyAlbum = if (deleteEmptyAlbumOverride == null) {
                batch?.wipeSource == true
            } else {
                false
            }

            val skippedFiles = rows.map { File(it.sourcePath) }.filter { it.exists() && it.isFile }
            if (skippedFiles.isEmpty()) {
                OperationJournal.clear(opId)
                return@forEach
            }
            val identicalTargetMap = LinkedHashMap<String, File>()
            rows.forEach { row ->
                if (row.destPath.isNotBlank()) {
                    identicalTargetMap[File(row.sourcePath).absolutePath] = File(row.destPath)
                }
            }

            val allApproved = rows.all { it.state == OperationJournal.STATE_DELETE_SKIPPED_APPROVED }
            val mode = if (isEncrypt) {
                runCatching { context.getSkippedEncryptFilesMode() }.getOrDefault(-1)
            } else {
                -1
            }
            when {
                !isEncrypt -> OperationJournal.clear(opId)
                allApproved || mode == CRYPTO_SKIPPED_FILES_DELETE -> {
                    ForegroundOperationRegistry.withOperation(context, "skipped-crypto-wipe") {
                        deleteSkippedCryptoSourcesBlocking(
                            context = context,
                            skippedFiles = skippedFiles,
                            identicalTargetMap = identicalTargetMap,
                            forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
                            deleteEmptyAlbumOverride = deleteEmptyAlbumOverride
                        )
                    }
                    OperationJournal.clear(opId)
                }
                mode == CRYPTO_SKIPPED_FILES_KEEP -> {
                    OperationJournal.clear(opId)
                }
                else -> {
                    dialogsToReopen.add(
                        PendingSkippedDialog(
                            operationId = opId,
                            isEncrypt = isEncrypt,
                            skippedFiles = skippedFiles,
                            identicalTargetMap = identicalTargetMap,
                            forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
                            deleteEmptyAlbumOverride = deleteEmptyAlbumOverride
                        )
                    )
                }
            }
        }
        return dialogsToReopen
    }

    internal fun selectPromptBatch(@Suppress("UNUSED_PARAMETER") isVaultUnlocked: Boolean): PromptSelection {
        val resumable = OperationJournal.resumableItems()
        if (resumable.isEmpty()) {
            return PromptSelection(emptySet(), emptyList(), PromptMode.NONE, emptyList())
        }
        val batchCache = HashMap<String, BatchOperationInfo?>()
        val promptableItems = resumable.filter { item ->
            when (item.kind) {
                OperationJournal.KIND_ENCRYPT, OperationJournal.KIND_DECRYPT -> {
                    val batch = batchCache.getOrPut(item.operationId) {
                        OperationJournal.decodeBatch(item.batchPayload)
                    }
                    !(isVaultUnlocked && OperationJournal.isEncryptPhase2Wipe(item, batch))
                }
                // Plain COPY/MOVE/DELETE prompt on any app launch (no vault password needed to
                // resume); encrypted `.bin` items prompt too — answering Yes requests the unlock.
                OperationJournal.KIND_COPY, OperationJournal.KIND_MOVE,
                OperationJournal.KIND_DELETE -> true
                else -> false
            }
        }
        if (promptableItems.isEmpty()) {
            return PromptSelection(emptySet(), emptyList(), PromptMode.NONE, emptyList())
        }
        val byOp = promptableItems.groupBy { it.operationId }
        val eligibleEntries = byOp.filter { (opId, _) ->
            opId !in promptedOperationIds
        }
        if (eligibleEntries.isEmpty()) {
            return PromptSelection(emptySet(), emptyList(), PromptMode.NONE, emptyList())
        }
        val selectedItems = eligibleEntries.values.flatten()
        val distinctKinds = selectedItems.map { it.kind }.distinct()
        val requiresVaultUnlock = selectedItems.any { item ->
            item.kind == OperationJournal.KIND_ENCRYPT ||
                item.kind == OperationJournal.KIND_DECRYPT ||
                item.sourcePath.endsWith(".bin") ||
                item.destPath.endsWith(".bin")
        }
        return PromptSelection(
            operationIds = eligibleEntries.keys.toSet(),
            items = selectedItems,
            mode = PromptMode.STANDARD,
            distinctKinds = distinctKinds,
            requiresVaultUnlock = requiresVaultUnlock
        )
    }

    internal fun selectLockedPendingSkipBatch(): PromptSelection {
        val awaiting = OperationJournal.allItems().filter { item ->
            item.state == OperationJournal.STATE_AWAITING_SKIP_CONFIRM &&
                item.kind == OperationJournal.KIND_ENCRYPT &&
                item.operationId !in promptedOperationIds
        }
        if (awaiting.isEmpty()) {
            return PromptSelection(emptySet(), emptyList(), PromptMode.NONE, emptyList())
        }
        val byOp = awaiting.groupBy { it.operationId }
        return PromptSelection(
            operationIds = byOp.keys.toSet(),
            items = awaiting,
            mode = PromptMode.STANDARD,
            distinctKinds = listOf(OperationJournal.KIND_ENCRYPT),
            requiresVaultUnlock = true
        )
    }

    private fun scheduleIdleRetry(activity: BaseSimpleActivity) {
        pendingActivityRef = WeakReference(activity)
        if (idleRetryRegistered.compareAndSet(false, true)) {
            ForegroundOperationRegistry.addIdleListener(registryIdleListener)
        }
    }

    internal fun discardOperations(operationIds: Set<String>) {
        operationIds.forEach { OperationJournal.clearAfterCompletionOrCancel(it) }
    }

    private fun formatOperationKindsLabel(context: Context, kinds: List<String>): String {
        val labels = kinds.mapNotNull { kind ->
            when (kind) {
                OperationJournal.KIND_COPY -> context.getString(R.string.resume_op_copy)
                OperationJournal.KIND_MOVE -> context.getString(R.string.resume_op_move)
                OperationJournal.KIND_ENCRYPT -> context.getString(R.string.resume_op_encrypt)
                OperationJournal.KIND_DECRYPT -> context.getString(R.string.resume_op_decrypt)
                OperationJournal.KIND_DELETE -> context.getString(org.fossify.commons.R.string.delete)
                else -> null
            }
        }.distinct()
        return if (labels.isNotEmpty()) labels.joinToString(", ") else context.getString(R.string.resume_op_copy)
    }

    private fun showPendingSkippedDialogIfReady(
        activity: BaseSimpleActivity,
        pendingSkipDialogs: List<PendingSkippedDialog>,
        onAllDone: () -> Unit = {}
    ) {
        val next = pendingSkipDialogs.firstOrNull { it.operationId !in promptedOperationIds }
        if (next == null) {
            onAllDone()
            return
        }
        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                onAllDone()
                return@runOnUiThread
            }
            if (!CryptoManager.isVaultUnlocked) {
                onAllDone()
                return@runOnUiThread
            }
            if (!promptedOperationIds.add(next.operationId)) {
                showPendingSkippedDialogIfReady(activity, pendingSkipDialogs.drop(1), onAllDone)
                return@runOnUiThread
            }

            activity.resolveSkippedCryptoFiles(
                isEncrypt = next.isEncrypt,
                skippedFiles = next.skippedFiles,
                identicalTargetMap = next.identicalTargetMap,
                forceCleanupEmptyAlbum = next.forceCleanupEmptyAlbum,
                deleteEmptyAlbumOverride = next.deleteEmptyAlbumOverride,
                existingSkipOpId = next.operationId
            ) { _ ->
                if (pendingSkipDialogs.size > 1) {
                    showPendingSkippedDialogIfReady(activity, pendingSkipDialogs.drop(1), onAllDone)
                } else {
                    onAllDone()
                }
            }
        }
    }

    /**
     * Recovers interrupted operations cleanly by layer:
     * 1. Orphan `.stage_*` / `.tmp_*` / plain recycle-bin temp files are cleaned silently;
     *    already-verified COPY/MOVE source deletes settle silently, while unfinished COPY/MOVE
     *    rows are kept for the resume prompt below.
     * 2. Upon vault unlock, already-encrypted Phase-2 secure wipes run silently in background.
     * 3. Approved/policy-delete skipped crypto files run silently in background; unanswered ASK
     *    batches re-open [resolveSkippedCryptoFiles] on unlock.
     * 4. Incomplete transfers prompt Yes/No on app launch. Plain COPY/MOVE resumes immediately on
     *    Yes (no vault password, no fresh conflict scan); crypto or encrypted `.bin` transfers
     *    request the vault password via [ensureVaultUnlocked] and freshly re-ask every conflict.
     */
    fun maybePromptResume(activity: BaseSimpleActivity) {
        if (!canStartPromptCheck(activity)) return

        val appContext = activity.applicationContext
        ensureBackgroundThread {
            try {
                reconcile(appContext)
                val vaultUnlocked = CryptoManager.isVaultUnlocked
                val initialSkipDialogs = if (vaultUnlocked) {
                    OperationReconciler.reconcileVaultRecycleBinAfterCrash(appContext)
                    reconcileSilentCopyMoveAfterCrash(appContext, isVaultUnlocked = true)
                    resumeSilentPhase2EncryptWipes(appContext)
                    processPendingSkippedCryptoWork(appContext)
                } else {
                    emptyList()
                }

                val primarySelection = selectPromptBatch(vaultUnlocked)
                val selection = if (primarySelection.mode == PromptMode.NONE && !vaultUnlocked) {
                    selectLockedPendingSkipBatch()
                } else {
                    primarySelection
                }
                if (selection.mode == PromptMode.NONE || selection.items.isEmpty()) {
                    if (vaultUnlocked && initialSkipDialogs.isNotEmpty()) {
                        showPendingSkippedDialogIfReady(activity, initialSkipDialogs)
                    }
                    return@ensureBackgroundThread
                }

                val targetOpIds = selection.operationIds
                val totalItems = selection.items.size
                val opLabel = formatOperationKindsLabel(appContext, selection.distinctKinds)
                val promptMessage = appContext.getString(R.string.resume_operation_interrupted_message, opLabel, totalItems)
                val abortedMessage = appContext.getString(R.string.resume_operation_aborted_message, opLabel)

                activity.runOnUiThread {
                    val uiAction = resolvePromptEntryAction(activity)
                    if (uiAction != PromptEntryAction.PROCEED) {
                        pendingActivityRef = WeakReference(activity)
                        if (uiAction == PromptEntryAction.DEFER_UNTIL_RESUMED) {
                            scheduleOnResumeRetry(activity)
                        }
                        return@runOnUiThread
                    }
                    if (ForegroundOperationRegistry.isActive) {
                        scheduleIdleRetry(activity)
                        return@runOnUiThread
                    }
                    if (activeResumeDialogRef?.get()?.isShowing == true) return@runOnUiThread
                    if (targetOpIds.any { it in promptedOperationIds }) return@runOnUiThread
                    promptedOperationIds.addAll(targetOpIds)
                    var userAnswered = false

                    val padding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
                    val promptView = MyTextView(activity).apply {
                        setPadding(padding, padding, padding, 0)
                        text = promptMessage
                    }

                    activity.getAlertDialogBuilder()
                        .setCancelable(false)
                        .setPositiveButton(org.fossify.commons.R.string.yes) { _, _ ->
                            userAnswered = true
                            if (!selection.requiresVaultUnlock) {
                                activity.startPlainJournalResume(targetOpIds)
                                return@setPositiveButton
                            }
                            activity.ensureVaultUnlocked(
                                onCancelled = {
                                    promptedOperationIds.removeAll(targetOpIds)
                                }
                            ) {
                                ensureBackgroundThread {
                                    OperationReconciler.reconcileVaultRecycleBinAfterCrash(appContext)
                                    reconcileSilentCopyMoveAfterCrash(appContext, isVaultUnlocked = true)
                                    val wipedCount = resumeSilentPhase2EncryptWipes(appContext)
                                    val unlockedSkipDialogs = processPendingSkippedCryptoWork(appContext)
                                    val combinedSkipDialogs = (initialSkipDialogs + unlockedSkipDialogs)
                                        .distinctBy { it.operationId }
                                    combinedSkipDialogs.forEach { dialogInfo ->
                                        if (dialogInfo.operationId in targetOpIds) {
                                            promptedOperationIds.remove(dialogInfo.operationId)
                                        }
                                    }

                                    val remainingItems = OperationJournal.resumableItems()
                                        .filter { it.operationId in targetOpIds }
                                    val resumeDeleteEmptyOverride = remainingItems.firstNotNullOfOrNull {
                                        OperationJournal.decodeBatch(it.batchPayload)?.deleteEmptySourceFolder
                                    }
                                    val transferItems = remainingItems.filter {
                                        it.state != OperationJournal.STATE_VERIFIED && File(it.sourcePath).isFile
                                    }

                                    val finishSession: () -> Unit = {
                                        if (combinedSkipDialogs.isNotEmpty()) {
                                            showPendingSkippedDialogIfReady(activity, combinedSkipDialogs) {
                                                VaultSessionManager.lockVaultIfOutsideSession(activity)
                                            }
                                        } else {
                                            VaultSessionManager.lockVaultIfOutsideSession(activity)
                                        }
                                    }

                                    activity.runOnUiThread {
                                        if (activity.isFinishing || activity.isDestroyed) {
                                            VaultSessionManager.lockVaultIfOutsideSession(activity)
                                            return@runOnUiThread
                                        }
                                        if (remainingItems.isEmpty()) {
                                            if (wipedCount > 0) {
                                                activity.toast(R.string.resume_done)
                                            }
                                            finishSession()
                                            return@runOnUiThread
                                        }

                                        activity.resolveCryptoTransferConflicts(
                                            allowFastLargeCheck = true,
                                            buildPairs = {
                                                transferItems.mapNotNull { item ->
                                                    val srcFile = File(item.sourcePath)
                                                    val targetDir = File(item.destPath).parentFile ?: return@mapNotNull null
                                                    val isTargetEncrypted = (item.kind == OperationJournal.KIND_ENCRYPT) ||
                                                        item.destPath.endsWith(".bin")
                                                    TransferPairSpec(
                                                        sourceFile = srcFile,
                                                        targetDir = targetDir,
                                                        isTargetEncrypted = isTargetEncrypted,
                                                        desiredPlainName = if (!isTargetEncrypted && CryptoManager.isEncryptedFile(srcFile.name)) {
                                                            null
                                                        } else {
                                                            srcFile.name
                                                        }
                                                    )
                                                }
                                            }
                                        ) { scan, _ ->
                                            if (activity.isFinishing || activity.isDestroyed) {
                                                VaultSessionManager.lockVaultIfOutsideSession(activity)
                                                return@resolveCryptoTransferConflicts
                                            }
                                            activity.ensureNotificationPermissionThenRun {
                                                if (activity.isFinishing || activity.isDestroyed) {
                                                    VaultSessionManager.lockVaultIfOutsideSession(activity)
                                                    return@ensureNotificationPermissionThenRun
                                                }
                                                val progressDialog = CryptoProgressDialog(
                                                    activity = activity,
                                                    max = remainingItems.size,
                                                    titleId = R.string.resume_operations_title,
                                                    notificationChannelId = OperationNotificationCategory.CHANNEL_CRYPTO,
                                                    enableNotification = true
                                                )
                                                val skippedEncryptFiles = ArrayList<File>()
                                                val skippedIdenticalMap = LinkedHashMap<String, File>()
                                                var lastUiProgressMs = 0L
                                                val conflictOverride = ResumeConflictOverride(
                                                    resolutionsBySourcePath = scan.resolutions,
                                                    identicalSourcePaths = scan.identicalPaths,
                                                    identicalTargetsBySourcePath = scan.identicalTargets,
                                                    nonIdenticalSourcePaths = scan.nonIdenticalPaths,
                                                    ignoreRecordedConflictResolutions = true
                                                )
                                                ensureBackgroundThread {
                                                    resume(
                                                        context = activity,
                                                        operationIds = targetOpIds,
                                                        conflictOverride = conflictOverride,
                                                        skippedEncryptCollector = skippedEncryptFiles,
                                                        skippedIdenticalMap = skippedIdenticalMap,
                                                        onProgress = { current, total ->
                                                            val now = System.currentTimeMillis()
                                                            if (current == 0 || current >= total || now - lastUiProgressMs >= 80L) {
                                                                lastUiProgressMs = now
                                                                activity.runOnUiThread {
                                                                    progressDialog.updateProgress(current, total)
                                                                }
                                                            }
                                                        }
                                                    ) { success ->
                                                        activity.runOnUiThread {
                                                            try {
                                                                progressDialog.dismiss()
                                                            } catch (_: Exception) {}
                                                            activity.toast(
                                                                if (success) R.string.resume_done else R.string.resume_failed
                                                            )
                                                            if (skippedEncryptFiles.isNotEmpty() &&
                                                                !activity.isFinishing && !activity.isDestroyed
                                                            ) {
                                                                activity.resolveSkippedCryptoFiles(
                                                                    isEncrypt = true,
                                                                    skippedFiles = skippedEncryptFiles,
                                                                    identicalTargetMap = skippedIdenticalMap,
                                                                    forceCleanupEmptyAlbum = false,
                                                                    deleteEmptyAlbumOverride = resumeDeleteEmptyOverride
                                                                ) { _ ->
                                                                    finishSession()
                                                                }
                                                            } else {
                                                                finishSession()
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .setNegativeButton(org.fossify.commons.R.string.no) { _, _ ->
                            userAnswered = true
                            ensureBackgroundThread {
                                discardOperations(targetOpIds)
                            }
                            if (!activity.isFinishing && !activity.isDestroyed) {
                                val abortedView = MyTextView(activity).apply {
                                    setPadding(padding, padding, padding, 0)
                                    text = abortedMessage
                                }
                                activity.getAlertDialogBuilder()
                                    .setCancelable(false)
                                    .setPositiveButton(org.fossify.commons.R.string.ok, null)
                                    .apply {
                                        activity.setupDialogStuff(
                                            abortedView,
                                            this,
                                            titleId = R.string.resume_operations_title,
                                            cancelOnTouchOutside = false
                                        ) { alertDialog ->
                                            alertDialog.applyScreenCapturePolicy()
                                        }
                                    }
                            }
                        }
                        .apply {
                            val shown = runCatching {
                                activity.setupDialogStuff(
                                    promptView,
                                    this,
                                    titleId = R.string.resume_operations_title,
                                    cancelOnTouchOutside = false
                                ) { alertDialog ->
                                    alertDialog.applyScreenCapturePolicy()
                                    activeResumeDialogRef = WeakReference(alertDialog)
                                    alertDialog.setOnDismissListener {
                                        if (activeResumeDialogRef?.get() === alertDialog) {
                                            activeResumeDialogRef = null
                                        }
                                        if (!userAnswered) {
                                            promptedOperationIds.removeAll(targetOpIds)
                                        }
                                    }
                                }
                            }.isSuccess
                            if (!shown) {
                                promptedOperationIds.removeAll(targetOpIds)
                            }
                        }
                }
            } finally {
                promptCheckInFlight.set(false)
                if (pendingPromptRecheck.compareAndSet(true, false)) {
                    val target = pendingActivityRef?.get() ?: activity
                    target.runOnUiThread {
                        if (!target.isFinishing && !target.isDestroyed) {
                            maybePromptResume(target)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Plain COPY/MOVE/DELETE resume after process death: no vault unlock and no fresh conflict
 * scan — recorded resolutions and the already-landed destination reuse in the executor apply,
 * so thousands of remaining files continue directly past the already-moved prefix.
 */
private fun BaseSimpleActivity.startPlainJournalResume(targetOpIds: Set<String>) {
    ensureBackgroundThread {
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
