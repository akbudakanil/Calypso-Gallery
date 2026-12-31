package org.fossify.gallery.extensions

import android.app.Activity
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.dialogs.FileConflictDialog
import org.fossify.gallery.helpers.trackAsInAppWindow
import org.fossify.commons.extensions.internalStoragePath
import org.fossify.commons.extensions.toFileDirItem
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.NOMEDIA
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.FileDirItem
import org.fossify.gallery.dialogs.CryptoProgressDialog
import org.fossify.gallery.dialogs.SmartConflictItem
import org.fossify.gallery.dialogs.SmartFileConflictDialog
import org.fossify.gallery.helpers.CONFLICT_HANDLING_AUTO
import org.fossify.gallery.helpers.CONFLICT_HANDLING_SMART_DIALOG
import org.fossify.gallery.helpers.CONFLICT_HANDLING_STANDARD_DIALOG
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.deletePlainFileDirectlySync
import org.fossify.gallery.helpers.getCipherRootDirectory
import org.fossify.gallery.helpers.inspectStandardFilenameConflict
import org.fossify.gallery.helpers.inspectTransferConflict
import org.fossify.gallery.helpers.isProtectedPlaintextAlbumFolder
import org.fossify.gallery.helpers.isEncryptedFolder
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import java.io.File

data class StandardConflictItem(
    val resolutionKey: String,
    val fileDirItem: FileDirItem
)

data class TransferPairSpec(
    val sourceFile: File,
    val targetDir: File,
    val isTargetEncrypted: Boolean,
    val desiredPlainName: String? = null
)

data class TransferConflictScanResult(
    val resolutions: LinkedHashMap<String, Int>,
    val identicalPaths: HashSet<String>,
    val nonIdenticalPaths: HashSet<String>,
    val plainIndexes: HashMap<String, CryptoManager.TargetPlainIndex>,
    val encIndexes: HashMap<String, CryptoManager.TargetEncryptedIndex>,
    val identicalTargets: HashMap<String, File> = HashMap()
)

fun Activity.findIdenticalTransferTarget(
    sourceFile: File,
    targetDir: File,
    isTargetEncrypted: Boolean,
    plainIndex: CryptoManager.TargetPlainIndex? = null,
    encryptedIndex: CryptoManager.TargetEncryptedIndex? = null,
    desiredPlainName: String? = null,
    precheckedIdenticalTargets: Map<String, File> = emptyMap(),
    precheckedIdenticalPaths: Set<String> = emptySet(),
    precheckedNonIdenticalPaths: Set<String> = emptySet(),
    allowFastSampling: Boolean = false
): File? {
    if (config.conflictHandlingMode == CONFLICT_HANDLING_STANDARD_DIALOG) return null
    val srcPath = sourceFile.absolutePath
    precheckedIdenticalTargets[srcPath]?.let { return it }
    if (srcPath in precheckedNonIdenticalPaths) return null

    val useFastSampling = allowFastSampling &&
        (CryptoManager.isEncryptedFile(sourceFile.name) == isTargetEncrypted) &&
        config.fastLargeDuplicateCheck
    val check = CryptoManager.inspectTransferConflict(
        sourceFile = sourceFile,
        targetDir = targetDir,
        isTargetEncrypted = isTargetEncrypted,
        plainIndex = plainIndex,
        encryptedIndex = encryptedIndex,
        desiredPlainName = desiredPlainName,
        fastSampling = useFastSampling,
        context = this
    )
    if (check.status == CryptoManager.TransferConflictStatus.IDENTICAL_SKIP) {
        return check.existingFile
    }
    if (srcPath in precheckedIdenticalPaths) {
        return check.existingFile ?: File(targetDir, desiredPlainName ?: sourceFile.name)
    }
    return null
}

data class SmartConflictScanResult(
    val conflicts: ArrayList<SmartConflictItem>,
    val identicalPaths: HashSet<String>,
    val nonIdenticalPaths: HashSet<String>,
    val plainIndex: CryptoManager.TargetPlainIndex?,
    val encIndex: CryptoManager.TargetEncryptedIndex?
)

fun BaseSimpleActivity.resolveStandardFilenameConflicts(
    conflicts: List<StandardConflictItem>,
    callback: (LinkedHashMap<String, Int>) -> Unit
) {
    val resolutions = LinkedHashMap<String, Int>()
    if (conflicts.isEmpty()) {
        runOnUiThread {
            callback(resolutions)
        }
        return
    }

    fun askNext(index: Int) {
        if (index >= conflicts.size || isFinishing || isDestroyed) {
            callback(resolutions)
            return
        }
        val conflict = conflicts[index]
        val conflictDialog = FileConflictDialog(
            activity = this,
            fileDirItem = conflict.fileDirItem,
            showApplyToAllCheckbox = conflicts.size > 1
        ) { resolution, applyToAll ->
            resolutions[conflict.resolutionKey] = resolution
            if (applyToAll) {
                for (i in (index + 1) until conflicts.size) {
                    resolutions[conflicts[i].resolutionKey] = resolution
                }
                callback(resolutions)
            } else {
                askNext(index + 1)
            }
        }
        conflictDialog.view.root.trackAsInAppWindow()
    }

    runOnUiThread {
        askNext(0)
    }
}

private sealed class CryptoConflictScanOutcome {
    data class Empty(val result: TransferConflictScanResult) : CryptoConflictScanOutcome()
    data class StandardConflicts(
        val conflicts: ArrayList<StandardConflictItem>,
        val plainIndexes: HashMap<String, CryptoManager.TargetPlainIndex>,
        val encIndexes: HashMap<String, CryptoManager.TargetEncryptedIndex>
    ) : CryptoConflictScanOutcome()
    data class SmartConflicts(
        val conflicts: ArrayList<SmartConflictItem>,
        val scan: TransferConflictScanResult
    ) : CryptoConflictScanOutcome()
    data object Cancelled : CryptoConflictScanOutcome()
}

private class CryptoTargetIndexCache {
    val plainIndexes = HashMap<String, CryptoManager.TargetPlainIndex>()
    val encIndexes = HashMap<String, CryptoManager.TargetEncryptedIndex>()

    fun plainFor(pair: TransferPairSpec): CryptoManager.TargetPlainIndex? {
        if (pair.isTargetEncrypted) return null
        return plainIndexes.getOrPut(pair.targetDir.absolutePath) {
            CryptoManager.TargetPlainIndex(pair.targetDir)
        }
    }

    fun encryptedFor(pair: TransferPairSpec): CryptoManager.TargetEncryptedIndex? {
        if (!pair.isTargetEncrypted) return null
        return encIndexes.getOrPut(pair.targetDir.absolutePath) {
            CryptoManager.TargetEncryptedIndex(pair.targetDir)
        }
    }
}

private fun scanStandardCryptoConflicts(
    pairs: List<TransferPairSpec>,
    indexes: CryptoTargetIndexCache
): CryptoConflictScanOutcome {
    val standardConflicts = ArrayList<StandardConflictItem>()
    for (pair in pairs) {
        if (ForegroundOperationRegistry.isCancelled) {
            return CryptoConflictScanOutcome.Cancelled
        }
        ForegroundOperationRegistry.touchHeartbeat()
        val conflictName = CryptoManager.inspectStandardFilenameConflict(
            sourceFile = pair.sourceFile,
            targetDir = pair.targetDir,
            isTargetEncrypted = pair.isTargetEncrypted,
            plainIndex = indexes.plainFor(pair),
            encryptedIndex = indexes.encryptedFor(pair),
            desiredPlainName = pair.desiredPlainName
        ) ?: continue
        standardConflicts.add(
            StandardConflictItem(
                resolutionKey = pair.sourceFile.absolutePath,
                fileDirItem = FileDirItem(
                    path = pair.sourceFile.absolutePath,
                    name = conflictName,
                    isDirectory = false,
                    modified = pair.sourceFile.lastModified(),
                    size = pair.sourceFile.length()
                )
            )
        )
    }
    return if (standardConflicts.isNotEmpty()) {
        CryptoConflictScanOutcome.StandardConflicts(standardConflicts, indexes.plainIndexes, indexes.encIndexes)
    } else {
        CryptoConflictScanOutcome.Empty(
            TransferConflictScanResult(LinkedHashMap(), HashSet(), HashSet(), indexes.plainIndexes, indexes.encIndexes)
        )
    }
}

private fun BaseSimpleActivity.scanSmartCryptoConflicts(
    pairs: List<TransferPairSpec>,
    indexes: CryptoTargetIndexCache,
    allowFastLargeCheck: Boolean
): CryptoConflictScanOutcome {
    val smartConflicts = ArrayList<SmartConflictItem>()
    val identicalPaths = HashSet<String>()
    val nonIdenticalPaths = HashSet<String>()
    val identicalTargets = HashMap<String, File>()
    val fastLargeEnabled = allowFastLargeCheck && config.fastLargeDuplicateCheck

    for (pair in pairs) {
        if (ForegroundOperationRegistry.isCancelled) {
            return CryptoConflictScanOutcome.Cancelled
        }
        ForegroundOperationRegistry.touchHeartbeat()
        val useFastSampling = fastLargeEnabled &&
            (CryptoManager.isEncryptedFile(pair.sourceFile.name) == pair.isTargetEncrypted)
        val check = CryptoManager.inspectTransferConflict(
            sourceFile = pair.sourceFile,
            targetDir = pair.targetDir,
            isTargetEncrypted = pair.isTargetEncrypted,
            plainIndex = indexes.plainFor(pair),
            encryptedIndex = indexes.encryptedFor(pair),
            desiredPlainName = pair.desiredPlainName,
            fastSampling = useFastSampling,
            context = this
        )
        when (check.status) {
            CryptoManager.TransferConflictStatus.IDENTICAL_SKIP -> {
                identicalPaths.add(pair.sourceFile.absolutePath)
                check.existingFile?.let { identicalTargets[pair.sourceFile.absolutePath] = it }
            }
            CryptoManager.TransferConflictStatus.NAME_CONFLICT -> {
                nonIdenticalPaths.add(pair.sourceFile.absolutePath)
                val displayName = check.displayName ?: pair.sourceFile.name
                val existingPath = check.existingFile?.absolutePath
                    ?: File(pair.targetDir, displayName).absolutePath
                smartConflicts.add(
                    SmartConflictItem(
                        resolutionKey = pair.sourceFile.absolutePath,
                        displayName = displayName,
                        sourcePath = pair.sourceFile.absolutePath,
                        existingPath = existingPath,
                        useFastLargeDuplicateCheck = useFastSampling
                    )
                )
            }
            CryptoManager.TransferConflictStatus.NO_CONFLICT -> Unit
        }
    }

    val scanResult = TransferConflictScanResult(
        LinkedHashMap(),
        identicalPaths,
        nonIdenticalPaths,
        indexes.plainIndexes,
        indexes.encIndexes,
        identicalTargets
    )
    return if (smartConflicts.isNotEmpty()) {
        CryptoConflictScanOutcome.SmartConflicts(smartConflicts, scanResult)
    } else {
        CryptoConflictScanOutcome.Empty(scanResult)
    }
}

private fun BaseSimpleActivity.deliverCryptoConflictOutcome(
    outcome: CryptoConflictScanOutcome?,
    progressDialog: CryptoProgressDialog?,
    onResolved: (TransferConflictScanResult, CryptoProgressDialog?) -> Unit
) {
    when (outcome) {
        null -> {
            // Safety net only (the scan retries on idle before reaching this): another
            // operation owns the registry, which is exactly what the busy warning describes.
            progressDialog?.dismiss()
            if (!isFinishing && !isDestroyed) {
                ForegroundOperationRegistry.showOperationInProgressWarning(this)
            }
        }
        CryptoConflictScanOutcome.Cancelled -> progressDialog?.dismiss()
        is CryptoConflictScanOutcome.Empty -> onResolved(outcome.result, progressDialog)
        is CryptoConflictScanOutcome.StandardConflicts -> {
            progressDialog?.dismiss()
            resolveStandardFilenameConflicts(outcome.conflicts) { resolutions ->
                onResolved(
                    TransferConflictScanResult(
                        resolutions,
                        HashSet(),
                        HashSet(),
                        outcome.plainIndexes,
                        outcome.encIndexes
                    ),
                    null
                )
            }
        }
        is CryptoConflictScanOutcome.SmartConflicts -> {
            progressDialog?.dismiss()
            resolveSmartContentConflicts(outcome.conflicts) { resolutions ->
                onResolved(outcome.scan.copy(resolutions = resolutions), null)
            }
        }
    }
}

fun BaseSimpleActivity.resolveCryptoTransferConflicts(
    allowFastLargeCheck: Boolean = false,
    progressDialog: CryptoProgressDialog? = null,
    operationOwner: String = "crypto-preflight",
    buildPairs: () -> List<TransferPairSpec>,
    onResolved: (TransferConflictScanResult, CryptoProgressDialog?) -> Unit
) {
    val mode = config.conflictHandlingMode
    if (mode == CONFLICT_HANDLING_AUTO) {
        onResolved(TransferConflictScanResult(LinkedHashMap(), HashSet(), HashSet(), HashMap(), HashMap()), progressDialog)
        return
    }

    ensureBackgroundThread {
        // Hold the foreground-operation token only during the background scan so screen-off /
        // timeout cannot wipe vault keys mid-check, then release before any user prompt opens.
        val outcome = ForegroundOperationRegistry.withOperation(this, operationOwner) {
            val pairs = buildPairs()
            if (pairs.isEmpty()) {
                return@withOperation CryptoConflictScanOutcome.Empty(
                    TransferConflictScanResult(LinkedHashMap(), HashSet(), HashSet(), HashMap(), HashMap())
                )
            }
            val indexes = CryptoTargetIndexCache()
            if (mode == CONFLICT_HANDLING_STANDARD_DIALOG) {
                scanStandardCryptoConflicts(pairs, indexes)
            } else {
                scanSmartCryptoConflicts(pairs, indexes, allowFastLargeCheck)
            }
        }

        if (outcome == null) {
            // Registry was busy at scan time (e.g. startup recovery maintenance right after a
            // cold start). Keep the progress dialog up and retry the scan once idle instead
            // of failing the whole transfer with a generic error.
            scheduleCryptoConflictScanRetry {
                if (!isFinishing && !isDestroyed) {
                    resolveCryptoTransferConflicts(
                        allowFastLargeCheck = allowFastLargeCheck,
                        progressDialog = progressDialog,
                        operationOwner = operationOwner,
                        buildPairs = buildPairs,
                        onResolved = onResolved
                    )
                } else {
                    progressDialog?.dismiss()
                }
            }
            return@ensureBackgroundThread
        }

        runOnUiThread {
            deliverCryptoConflictOutcome(outcome, progressDialog, onResolved)
        }
    }
}

fun BaseSimpleActivity.scanSmartTransferConflicts(
    sourceFiles: List<File>,
    targetDir: File,
    isTargetEncrypted: Boolean,
    useFastSampling: Boolean = false,
    resolveDesiredName: ((File) -> String?)? = null
): SmartConflictScanResult {
    val plainIndex = if (!isTargetEncrypted) CryptoManager.TargetPlainIndex(targetDir) else null
    val encIndex = if (isTargetEncrypted) CryptoManager.TargetEncryptedIndex(targetDir) else null
    val conflicts = ArrayList<SmartConflictItem>()
    val identicalPaths = HashSet<String>()
    val nonIdenticalPaths = HashSet<String>()

    for (srcFile in sourceFiles) {
        val check = CryptoManager.inspectTransferConflict(
            sourceFile = srcFile,
            targetDir = targetDir,
            isTargetEncrypted = isTargetEncrypted,
            plainIndex = plainIndex,
            encryptedIndex = encIndex,
            desiredPlainName = resolveDesiredName?.invoke(srcFile),
            fastSampling = useFastSampling,
            context = this
        )
        when (check.status) {
            CryptoManager.TransferConflictStatus.IDENTICAL_SKIP -> {
                identicalPaths.add(srcFile.absolutePath)
            }
            CryptoManager.TransferConflictStatus.NAME_CONFLICT -> {
                nonIdenticalPaths.add(srcFile.absolutePath)
                val displayName = check.displayName ?: srcFile.name
                val existingPath = check.existingFile?.absolutePath ?: File(targetDir, displayName).absolutePath
                conflicts.add(
                    SmartConflictItem(
                        resolutionKey = srcFile.absolutePath,
                        displayName = displayName,
                        sourcePath = srcFile.absolutePath,
                        existingPath = existingPath,
                        useFastLargeDuplicateCheck = useFastSampling
                    )
                )
            }
            CryptoManager.TransferConflictStatus.NO_CONFLICT -> Unit
        }
    }
    return SmartConflictScanResult(conflicts, identicalPaths, nonIdenticalPaths, plainIndex, encIndex)
}

fun BaseSimpleActivity.resolveSmartContentConflicts(
    conflicts: List<SmartConflictItem>,
    callback: (LinkedHashMap<String, Int>) -> Unit
) {
    val resolutions = LinkedHashMap<String, Int>()
    if (config.conflictHandlingMode != CONFLICT_HANDLING_SMART_DIALOG || conflicts.isEmpty()) {
        runOnUiThread {
            callback(resolutions)
        }
        return
    }

    fun askNext(index: Int) {
        if (index >= conflicts.size || isFinishing || isDestroyed) {
            callback(resolutions)
            return
        }
        val conflict = conflicts[index]
        SmartFileConflictDialog(
            activity = this,
            conflict = conflict,
            currentIndex = index,
            totalCount = conflicts.size
        ) { resolution, applyToAll ->
            resolutions[conflict.resolutionKey] = resolution
            if (applyToAll) {
                for (i in (index + 1) until conflicts.size) {
                    resolutions[conflicts[i].resolutionKey] = resolution
                }
                callback(resolutions)
            } else {
                askNext(index + 1)
            }
        }
    }

    runOnUiThread {
        askNext(0)
    }
}

private fun BaseSimpleActivity.isProtectedEmptyPlaintextRoot(folder: File): Boolean {
    return CryptoManager.isProtectedPlaintextAlbumFolder(this, folder)
}

fun BaseSimpleActivity.cleanupEmptyPlaintextAlbumIfNeeded(
    folder: File,
    forceIfEmpty: Boolean = false,
    deleteEmptyOverride: Boolean? = null
): Boolean {
    val shouldDelete = deleteEmptyOverride ?: (forceIfEmpty || config.deleteEmptyFolders)
    val canInspect = shouldDelete && folder.isDirectory && !isProtectedEmptyPlaintextRoot(folder)
    val children = if (canInspect) folder.listFiles() else null
    if (children == null || children.any { it.isDirectory || it.name != NOMEDIA }) return false

    val noMedia = File(folder, NOMEDIA)
    if (noMedia.exists() && !deletePlainFileDirectlySync(noMedia.toFileDirItem(this), allowDeleteFolder = false)) {
        return false
    }
    if (!deletePlainFileDirectlySync(folder.toFileDirItem(this), allowDeleteFolder = false) && folder.exists()) {
        return false
    }
    runCatching { directoryDB.deleteDirPath(folder.absolutePath) }
    return true
}
