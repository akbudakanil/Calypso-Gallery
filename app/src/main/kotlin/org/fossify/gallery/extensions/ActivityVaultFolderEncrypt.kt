package org.fossify.gallery.extensions

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.dialogs.CryptoProgressDialog
import org.fossify.gallery.dialogs.VaultSecurityDialog
import org.fossify.gallery.dialogs.resolveAlbumCryptoOptions
import org.fossify.gallery.dialogs.resolveSkippedCryptoFiles
import org.fossify.gallery.helpers.CONFLICT_HANDLING_STANDARD_DIALOG
import org.fossify.gallery.helpers.CryptoDualProgressTracker
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.PROTECTION_PASSWORD
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.encryptFolder
import org.fossify.gallery.helpers.ensureNotificationPermissionThenRun
import org.fossify.gallery.helpers.findMergeTargetForEncryptFolder
import org.fossify.gallery.helpers.getVaultProtectionType
import org.fossify.gallery.helpers.isEncryptableMediaFile
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.operations.OperationFaults
import org.fossify.gallery.helpers.previewEncryptAlbumConflict
import org.fossify.gallery.helpers.showSkippedIdenticalToast
import java.io.File
import java.util.Collections

/** Encrypts selected albums into the vault with per-batch empty-folder deletion control. */
internal fun BaseSimpleActivity.encryptVaultFolders(
    paths: List<String>,
    deleteEmptyFolder: Boolean = config.deleteEmptyFolders,
    onFinished: () -> Unit
) {
    if (ForegroundOperationRegistry.warnIfOperationActive(this)) return
    if (!hasVaultCreated()) {
        promptCreateVault(onCreated = { encryptVaultFolders(paths, deleteEmptyFolder, onFinished) })
        return
    }
    if (!CryptoManager.isVaultUnlocked) {
        promptUnlockForFolderEncrypt { encryptVaultFolders(paths, deleteEmptyFolder, onFinished) }
        return
    }
    val conflicts = paths.mapNotNull { CryptoManager.previewEncryptAlbumConflict(this, it) }
    resolveAlbumCryptoOptions(
        activity = this,
        conflicts = conflicts,
        onCancel = { VaultSessionManager.lockVaultIfOutsideSession(this) }
    ) { albumOptions ->
        startFolderEncryptConflictFlow(paths, albumOptions, deleteEmptyFolder, onFinished)
    }
}

private fun BaseSimpleActivity.promptUnlockForFolderEncrypt(onUnlocked: () -> Unit) {
    val initialType = CryptoManager.getVaultProtectionType(this)
        ?: if (config.hiddenProtectionType == PROTECTION_PASSWORD) PROTECTION_PASSWORD else PROTECTION_PIN
    VaultSecurityDialog(
        activity = this,
        requiredHash = config.hiddenPasswordHash,
        showTabIndex = initialType,
        minimalist = true
    ) { _, type, success ->
        if (success) {
            config.hiddenProtectionType = type
            onUnlocked()
        }
    }
}

private fun BaseSimpleActivity.startFolderEncryptConflictFlow(
    paths: List<String>,
    albumOptions: CryptoManager.AlbumCryptoOptions,
    deleteEmptyFolder: Boolean,
    onFinished: () -> Unit
) {
    val isMerge = albumOptions.resolution == CryptoManager.AlbumConflictResolution.MERGE
    val initialProgress = CryptoProgressDialog(
        activity = this,
        max = 0,
        titleId = R.string.encrypting_folder,
        enableNotification = false,
        cleanupTitleId = R.string.wiping_source_files
    )
    resolveCryptoTransferConflicts(
        progressDialog = initialProgress,
        buildPairs = { if (isMerge) buildEncryptMergePairs(paths) else emptyList() }
    ) { scan, activeProgressDialog ->
        val progressDialog = activeProgressDialog ?: CryptoProgressDialog(
            activity = this,
            max = 0,
            titleId = R.string.encrypting_folder,
            enableNotification = false,
            cleanupTitleId = R.string.wiping_source_files
        )
        ensureNotificationPermissionThenRun { notificationsAllowed ->
            progressDialog.ensureNotificationStarted(notificationsAllowed)
            ensureBackgroundThread {
                executeFolderEncryptBatch(
                    paths = paths,
                    albumOptions = albumOptions,
                    scan = scan,
                    progressDialog = progressDialog,
                    deleteEmptyFolder = deleteEmptyFolder,
                    onFinished = onFinished
                )
            }
        }
    }
}

private fun BaseSimpleActivity.buildEncryptMergePairs(paths: List<String>): List<TransferPairSpec> {
    val pairs = ArrayList<TransferPairSpec>()
    for (path in paths) {
        val (existingVaultAlbum, mediaFiles) = CryptoManager.findMergeTargetForEncryptFolder(this, path) ?: continue
        for (mediaFile in mediaFiles) {
            pairs.add(TransferPairSpec(mediaFile, existingVaultAlbum, isTargetEncrypted = true))
        }
    }
    return pairs
}

private fun BaseSimpleActivity.executeFolderEncryptBatch(
    paths: List<String>,
    albumOptions: CryptoManager.AlbumCryptoOptions,
    scan: TransferConflictScanResult,
    progressDialog: CryptoProgressDialog,
    deleteEmptyFolder: Boolean,
    onFinished: () -> Unit
) {
    if (!ForegroundOperationRegistry.acquire(this, "album-encrypt")) {
        runOnUiThread {
            runCatching { progressDialog.dismiss() }
            ForegroundOperationRegistry.showOperationInProgressWarning(this)
            VaultSessionManager.lockVaultIfOutsideSession(this)
        }
        return
    }
    try {
        runFolderEncryptLoop(paths, albumOptions, scan, progressDialog, deleteEmptyFolder, onFinished)
    } finally {
        ForegroundOperationRegistry.release(this, "album-encrypt")
    }
}

private fun BaseSimpleActivity.runFolderEncryptLoop(
    paths: List<String>,
    albumOptions: CryptoManager.AlbumCryptoOptions,
    scan: TransferConflictScanResult,
    progressDialog: CryptoProgressDialog,
    deleteEmptyFolder: Boolean,
    onFinished: () -> Unit
) {
    val encryptableFiles = paths.flatMap { path ->
        File(path).listFiles()?.filter { CryptoManager.isEncryptableMediaFile(it) }.orEmpty()
    }
    val totalFilesCount = encryptableFiles.size
    val tracker = CryptoDualProgressTracker(
        totalFilesCount,
        encryptableFiles.sumOf { it.length() },
        isEncrypt = true
    )
    progressDialog.publishDualProgress(tracker, force = true)

    var allSuccess = true
    val deferredSkipped = Collections.synchronizedList(ArrayList<File>())
    val deferredIdentical = Collections.synchronizedMap(LinkedHashMap<String, File>())
    val batchCtx = FolderEncryptBatchContext(
        baseOptions = albumOptions,
        scan = scan,
        tracker = tracker,
        progressDialog = progressDialog,
        deferredSkipped = deferredSkipped,
        deferredIdentical = deferredIdentical,
        deleteEmptyFolder = deleteEmptyFolder
    )
    for (path in paths) {
        if (!encryptSingleBatchFolder(path, batchCtx)) {
            allSuccess = false
            if (ForegroundOperationRegistry.isCancelled) break
        }
    }
    finishFolderEncryptBatch(
        progressDialog = progressDialog,
        allSuccess = allSuccess,
        totalFilesCount = totalFilesCount,
        skippedSnapshot = deferredSkipped.toList(),
        identicalMapSnapshot = HashMap(deferredIdentical),
        deleteEmptyFolder = deleteEmptyFolder,
        onFinished = onFinished
    )
}

private class FolderEncryptBatchContext(
    val baseOptions: CryptoManager.AlbumCryptoOptions,
    val scan: TransferConflictScanResult,
    val tracker: CryptoDualProgressTracker,
    val progressDialog: CryptoProgressDialog,
    val deferredSkipped: MutableList<File>,
    val deferredIdentical: MutableMap<String, File>,
    val deleteEmptyFolder: Boolean
) {
    val isMerge = baseOptions.resolution == CryptoManager.AlbumConflictResolution.MERGE
}

private fun BaseSimpleActivity.encryptSingleBatchFolder(
    path: String,
    batch: FolderEncryptBatchContext
): Boolean {
    if (ForegroundOperationRegistry.isCancelled) return false
    val isStandardMode = config.conflictHandlingMode == CONFLICT_HANDLING_STANDARD_DIALOG
    val folderOptions = batch.baseOptions.copy(
        deleteIdenticalSource = false,
        conflictResolutions = batch.scan.resolutions,
        skipDuplicateCheck = isStandardMode,
        precheckedNonIdenticalPaths = batch.scan.nonIdenticalPaths,
        deferredSkippedSourceCollector = if (batch.isMerge) batch.deferredSkipped else null,
        deferredIdenticalTargetMap = if (batch.isMerge) batch.deferredIdentical else null,
        progressTracker = batch.tracker,
        onDualProgress = { snap -> batch.progressDialog.publishDualProgress(batch.tracker, snap) },
        deleteEmptySourceFolder = batch.deleteEmptyFolder
    )
    val result = runCatching { CryptoManager.encryptFolder(this, path, options = folderOptions) }
        .onFailure { if (OperationFaults.isSimulatedAbort(it)) throw it }
        .getOrNull()
    return result != null
}

private fun BaseSimpleActivity.finishFolderEncryptBatch(
    progressDialog: CryptoProgressDialog,
    allSuccess: Boolean,
    totalFilesCount: Int,
    skippedSnapshot: List<File>,
    identicalMapSnapshot: Map<String, File>,
    deleteEmptyFolder: Boolean,
    onFinished: () -> Unit
) {
    runOnUiThread {
        runCatching { progressDialog.dismiss() }
        when {
            !allSuccess -> toast(org.fossify.commons.R.string.unknown_error_occurred)
            totalFilesCount > skippedSnapshot.size || skippedSnapshot.isEmpty() ->
                toast(R.string.folder_encrypted_successfully)
        }
        showSkippedIdenticalToast(identicalMapSnapshot.size)
        resolveSkippedCryptoFiles(
            isEncrypt = true,
            skippedFiles = skippedSnapshot,
            identicalTargetMap = identicalMapSnapshot,
            forceCleanupEmptyAlbum = false,
            deleteEmptyAlbumOverride = deleteEmptyFolder
        ) {
            VaultSessionManager.lockVaultIfOutsideSession(this)
            onFinished()
        }
    }
}
