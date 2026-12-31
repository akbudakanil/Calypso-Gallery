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
import org.fossify.gallery.extensions.ensureVaultUnlocked
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_DELETE
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_KEEP
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.OperationNotificationCategory
import org.fossify.gallery.helpers.SkippedCryptoCleanupHelper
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

    /** Registry owner of the startup secure-wipe pass in `CryptoManagerWipe`. */
    private const val PENDING_WIPE_OWNER = "pending-wipe"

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
        idleRetryRegistered.set(false)
        ForegroundOperationRegistry.removeIdleListener(registryIdleListener)
        OperationRecoveryMaintenance.resetForTests()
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

    /**
     * True while a user-started operation owns the registry, so showing the prompt (or starting
     * its check) must wait for idle. Startup maintenance and the startup `pending-wipe` do not
     * block: the prompt may render while they run because every answer awaits the maintenance
     * handle, which itself waits for the registry before reconciling or mutating anything.
     */
    private fun isRegistryBlockingPrompt(): Boolean =
        ForegroundOperationRegistry.isActive &&
            !OperationRecoveryMaintenance.isRegistryOwnedByMaintenance() &&
            !ForegroundOperationRegistry.isActiveWithOwner(PENDING_WIPE_OWNER)

    private fun canStartPromptCheck(activity: BaseSimpleActivity): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        pendingActivityRef = WeakReference(activity)
        val entryAction = resolvePromptEntryAction(activity)
        return when {
            isRegistryBlockingPrompt() -> {
                scheduleIdleRetry(activity)
                false
            }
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
            processSkippedCryptoBatch(context, opId, rows)?.let { dialogsToReopen.add(it) }
        }
        return dialogsToReopen
    }

    /** Returns the dialog to re-open for one deferred batch, or null when it was settled silently. */
    private fun processSkippedCryptoBatch(
        context: Context,
        opId: String,
        rows: List<PendingOperation>
    ): PendingSkippedDialog? {
        val first = rows.first()
        val isEncrypt = first.kind == OperationJournal.KIND_ENCRYPT
        val batch = OperationJournal.decodeBatch(first.batchPayload)
        val deleteEmptyAlbumOverride = batch?.deleteEmptySourceFolder
        val forceCleanupEmptyAlbum = deleteEmptyAlbumOverride == null && batch?.wipeSource == true

        val skippedFiles = rows.map { File(it.sourcePath) }.filter { it.exists() && it.isFile }
        if (skippedFiles.isEmpty()) {
            OperationJournal.clear(opId)
            return null
        }
        val identicalTargetMap = rows.mapNotNull { row ->
            row.destPath.takeIf { it.isNotBlank() }?.let { File(row.sourcePath).absolutePath to File(it) }
        }.toMap(LinkedHashMap())

        val allApproved = rows.all { it.state == OperationJournal.STATE_DELETE_SKIPPED_APPROVED }
        val mode = if (isEncrypt) runCatching { context.getSkippedEncryptFilesMode() }.getOrDefault(-1) else -1
        return when {
            !isEncrypt || mode == CRYPTO_SKIPPED_FILES_KEEP -> {
                OperationJournal.clear(opId)
                null
            }
            allApproved || mode == CRYPTO_SKIPPED_FILES_DELETE -> settleAutoDeleteSkippedBatch(
                context = context,
                opId = opId,
                skippedFiles = skippedFiles,
                identicalTargetMap = identicalTargetMap,
                allApproved = allApproved,
                forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
                deleteEmptyAlbumOverride = deleteEmptyAlbumOverride
            )
            else -> PendingSkippedDialog(
                opId, isEncrypt, skippedFiles, identicalTargetMap,
                forceCleanupEmptyAlbum, deleteEmptyAlbumOverride
            )
        }
    }

    private fun settleAutoDeleteSkippedBatch(
        context: Context,
        opId: String,
        skippedFiles: List<File>,
        identicalTargetMap: Map<String, File>,
        allApproved: Boolean,
        forceCleanupEmptyAlbum: Boolean,
        deleteEmptyAlbumOverride: Boolean?
    ): PendingSkippedDialog? {
        val (identicalFiles, nonIdenticalFiles) = SkippedCryptoCleanupHelper.partitionSkippedFiles(
            skippedFiles,
            identicalTargetMap
        )
        val targetFiles = if (allApproved) skippedFiles else identicalFiles
        // Clear journal only when wipe runs; if busy, keep rows for a later pass.
        val wipeRan = targetFiles.isEmpty() || ForegroundOperationRegistry.withOperation(
            context,
            "skipped-crypto-wipe"
        ) {
            deleteSkippedCryptoSourcesBlocking(
                context, targetFiles, identicalTargetMap,
                forceCleanupEmptyAlbum, deleteEmptyAlbumOverride, allApproved
            )
        } != null
        if (!allApproved && nonIdenticalFiles.isNotEmpty()) {
            return PendingSkippedDialog(
                opId, true, nonIdenticalFiles, emptyMap(),
                forceCleanupEmptyAlbum, deleteEmptyAlbumOverride
            )
        }
        if (wipeRan) OperationJournal.clear(opId)
        return null
    }

    private fun promptedOperationIdsSnapshot(): Set<String> =
        synchronized(promptedOperationIds) { HashSet(promptedOperationIds) }

    internal fun selectPromptBatch(isVaultUnlocked: Boolean): PromptSelection =
        OperationRecoverySelection.selectPromptBatch(isVaultUnlocked, promptedOperationIdsSnapshot())

    internal fun selectLockedPendingSkipBatch(): PromptSelection =
        OperationRecoverySelection.selectLockedPendingSkipBatch(promptedOperationIdsSnapshot())

    private fun selectPromptSelection(isVaultUnlocked: Boolean): PromptSelection =
        OperationRecoverySelection.selectPromptSelection(isVaultUnlocked, promptedOperationIdsSnapshot())

    /**
     * Pending/active rows can be offered immediately from the journal. Copy/move/restore rows that
     * are already `VERIFIED` and only need their source settled are handled silently by startup
     * reconciliation, so only wait for that pass when there is no other actionable work.
     */
    internal fun shouldPromptBeforeMaintenance(selection: PromptSelection): Boolean =
        OperationRecoverySelection.shouldPromptBeforeMaintenance(selection)

    private fun scheduleIdleRetry(activity: BaseSimpleActivity) {
        pendingActivityRef = WeakReference(activity)
        if (idleRetryRegistered.compareAndSet(false, true)) {
            ForegroundOperationRegistry.addIdleListener(registryIdleListener)
        }
    }

    /**
     * The user explicitly aborted the whole interrupted operation at the resume prompt, so
     * every journal row goes away for good — including `VERIFIED` rows whose source deletion
     * is still pending. Sources stay exactly where they are (already-committed destinations
     * stay too), and the prompt must never repeat for this operation on a later launch.
     * This deliberately differs from live-operation cancellation, which preserves verified
     * rows so their pending source cleanup can finish silently.
     */
    internal fun discardOperations(operationIds: Set<String>) {
        operationIds.forEach { OperationJournal.clear(it) }
    }

    private fun formatOperationKindsLabel(context: Context, kinds: List<String>): String {
        val labels = kinds.mapNotNull { kind ->
            when (kind) {
                OperationJournal.KIND_COPY -> context.getString(R.string.resume_op_copy)
                OperationJournal.KIND_MOVE -> context.getString(R.string.resume_op_move)
                OperationJournal.KIND_ENCRYPT -> context.getString(R.string.resume_op_encrypt)
                OperationJournal.KIND_DECRYPT -> context.getString(R.string.resume_op_decrypt)
                OperationJournal.KIND_DELETE -> context.getString(R.string.resume_op_delete)
                OperationJournal.KIND_RESTORE -> context.getString(R.string.resume_op_restore)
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
     * 4. Incomplete transfers prompt Yes/No on app launch. Plain COPY/MOVE/DELETE resumes immediately
     *    on Yes (no vault password); crypto or encrypted `.bin` transfers first request the vault
     *    password via [ensureVaultUnlocked]. Neither path re-asks conflicts: the resolutions
     *    recorded in the journal before the first byte was written are authoritative on resume.
     */
    fun maybePromptResume(activity: BaseSimpleActivity) {
        if (!canStartPromptCheck(activity)) return

        val appContext = activity.applicationContext
        ensureBackgroundThread {
            try {
                val vaultUnlocked = CryptoManager.isVaultUnlocked
                val fastSelection = selectPromptSelection(vaultUnlocked)
                val maintenanceHandle = OperationRecoveryMaintenance.start(appContext)
                val selection: PromptSelection
                val initialSkipDialogs: List<PendingSkippedDialog>
                if (shouldPromptBeforeMaintenance(fastSelection)) {
                    selection = fastSelection
                    initialSkipDialogs = emptyList()
                } else {
                    initialSkipDialogs = maintenanceHandle.await()
                    selection = selectPromptSelection(CryptoManager.isVaultUnlocked)
                }
                if (selection.mode == PromptMode.NONE || selection.items.isEmpty()) {
                    if (CryptoManager.isVaultUnlocked && initialSkipDialogs.isNotEmpty()) {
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
                    if (isRegistryBlockingPrompt()) {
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
                                activity.startPlainJournalResume(targetOpIds, maintenanceHandle)
                                return@setPositiveButton
                            }
                            activity.ensureVaultUnlocked(
                                onCancelled = {
                                    promptedOperationIds.removeAll(targetOpIds)
                                }
                            ) {
                                ensureBackgroundThread {
                                    val awaitedSkipDialogs = maintenanceHandle.await()
                                    OperationReconciler.reconcileVaultRecycleBinAfterCrash(appContext)
                                    reconcileSilentCopyMoveAfterCrash(appContext, isVaultUnlocked = true)
                                    val wipedCount = resumeSilentPhase2EncryptWipes(appContext)
                                    val unlockedSkipDialogs = processPendingSkippedCryptoWork(appContext)
                                    val combinedSkipDialogs = (awaitedSkipDialogs + unlockedSkipDialogs)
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

                                        // Resume never re-asks conflicts: the resolutions recorded in the
                                        // journal before the first byte was written are authoritative.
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
                                            ensureBackgroundThread {
                                                resume(
                                                    context = activity,
                                                    operationIds = targetOpIds,
                                                    conflictOverride = null,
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
                        .setNegativeButton(org.fossify.commons.R.string.no) { _, _ ->
                            userAnswered = true
                            // Journal rows must not be discarded underneath running startup
                            // reconciliation, so wait for maintenance first and only then show
                            // the aborted notice.
                            ensureBackgroundThread {
                                maintenanceHandle.awaitCompletion()
                                discardOperations(targetOpIds)
                                activity.runOnUiThread {
                                    if (activity.isFinishing || activity.isDestroyed) {
                                        return@runOnUiThread
                                    }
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
