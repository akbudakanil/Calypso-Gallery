package org.fossify.gallery.helpers

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import org.fossify.commons.extensions.formatSize
import org.fossify.commons.extensions.rescanPaths
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.tryFastDocumentDelete
import org.fossify.commons.helpers.CONFLICT_KEEP_BOTH
import org.fossify.commons.helpers.CONFLICT_OVERWRITE
import org.fossify.commons.helpers.CONFLICT_SKIP
import org.fossify.commons.helpers.NOMEDIA
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.markReferencesOnDecrypt
import org.fossify.gallery.extensions.mediaDB
import org.fossify.gallery.helpers.CryptoManager.AlbumConflictResolution
import org.fossify.gallery.helpers.CryptoManager.AlbumCryptoOptions
import org.fossify.gallery.helpers.CryptoManager.TargetPlainIndex
import org.fossify.gallery.helpers.operations.BatchOperationInfo
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.operations.JournalItem
import org.fossify.gallery.helpers.operations.OperationContext
import org.fossify.gallery.helpers.operations.OperationFaults
import org.fossify.gallery.helpers.operations.OperationJournal
import org.fossify.gallery.helpers.operations.SpaceConfirmation
import org.fossify.gallery.helpers.operations.SpaceEstimator
import java.io.File

private data class FolderDecryptRunState(
    val newlyCreatedPlainFiles: ArrayList<File> = ArrayList(),
    val touchedAlbumIds: LinkedHashSet<Long> = LinkedHashSet(),
    val deletedEncPaths: ArrayList<String> = ArrayList(),
    var favoritesChanged: Boolean = false,
    var failed: Boolean = false
)

private data class FolderDecryptRunContext(
    val total: Int,
    val targetFolder: File,
    val preExistingPlainPaths: Set<String>,
    val targetPlainIndex: TargetPlainIndex,
    val options: AlbumCryptoOptions,
    val batchOperation: OperationContext,
    val tracker: CryptoDualProgressTracker,
    val onProgress: ((current: Int, total: Int) -> Unit)?
)

/**
 * Decrypts an encrypted subfolder back to plaintext into its recorded original parent directory,
 * or into [targetFolderOverride] when specified by the user. Returns null if no valid target
 * location is available or cannot be created.
 */
fun CryptoManager.decryptFolder(
    context: Context,
    folderPath: String,
    targetFolderOverride: File? = null,
    options: AlbumCryptoOptions = AlbumCryptoOptions(),
    operation: OperationContext = OperationContext.NONE,
    onProgress: ((current: Int, total: Int) -> Unit)? = null
): String? {
    val folder = File(folderPath)
    if (!folder.exists() || !folder.isDirectory) return folderPath
    if (!isVaultUnlocked) return folderPath

    return ForegroundOperationRegistry.withOperation(context, "album-decrypt") {
        decryptFolderRegistered(context, folder, folderPath, targetFolderOverride, options, operation, onProgress)
    }
}

private fun CryptoManager.prepareDecryptTargetFolder(
    context: Context,
    folder: File,
    targetFolderOverride: File?,
    resolution: AlbumConflictResolution
): Pair<File, Boolean>? {
    val initialTarget = resolveDecryptTargetFolder(context, folder, targetFolderOverride) ?: return null
    val targetFolder = if (
        initialTarget.exists() &&
        initialTarget.isDirectory &&
        resolution == AlbumConflictResolution.RENAME
    ) {
        val parent = initialTarget.parentFile ?: initialTarget
        resolveUniquePlainFolder(parent, initialTarget.name)
    } else {
        initialTarget
    }
    val targetExistedBefore = targetFolder.exists()
    val ready = targetExistedBefore || targetFolder.mkdirs()
    return if (ready) targetFolder to targetExistedBefore else null
}

private fun CryptoManager.decryptFolderRegistered(
    context: Context,
    folder: File,
    folderPath: String,
    targetFolderOverride: File?,
    options: AlbumCryptoOptions,
    operation: OperationContext,
    onProgress: ((current: Int, total: Int) -> Unit)?
): String? {
    val hadNoMedia = File(folder, NOMEDIA).exists()
    val (targetFolder, targetExistedBefore) = prepareDecryptTargetFolder(
        context, folder, targetFolderOverride, options.resolution
    ) ?: return null

    val filesToDecrypt = getSortedEncryptedFilesForDecrypt(folder)
    onProgress?.invoke(0, filesToDecrypt.size)
    if (!ensureSequentialDecryptSpace(context, targetFolder, filesToDecrypt)) return null

    val batchOperation = createFolderDecryptBatchOp(
        folderPath, targetFolder, targetExistedBefore, filesToDecrypt, options, operation
    )
    val state = runFolderDecryptItems(
        context, targetFolder, filesToDecrypt, options, batchOperation, onProgress
    )
    if (!targetExistedBefore && state.newlyCreatedPlainFiles.isEmpty() &&
        targetFolder.listFiles()?.isEmpty() == true
    ) {
        runCatching { targetFolder.delete() }
        if (!operation.isJournalled) {
            batchOperation.operationId?.let { OperationJournal.clearAfterCompletionOrCancel(it) }
        }
        return null
    }

    finalizeDecryptedTargetAndSource(
        context = context,
        folder = folder,
        targetFolder = targetFolder,
        hadNoMedia = hadNoMedia,
        targetExistedBefore = targetExistedBefore,
        state = state,
        options = options
    )
    finishDecryptJournal(operation, batchOperation, options, targetExistedBefore, folderPath, state.failed)
    MediaIndexCoordinator.markFoldersDirty(listOf(folder.absolutePath, targetFolder.absolutePath))
    return if (state.failed) null else targetFolder.absolutePath
}

private fun ensureSequentialDecryptSpace(
    context: Context,
    targetFolder: File,
    filesToDecrypt: List<File>
): Boolean {
    val estimate = SpaceEstimator.forSequentialPlain(filesToDecrypt.map { it.length() })
    val probe = SpaceEstimator.probe(targetFolder.absolutePath)
    if (!probe.verifiable && !SpaceConfirmation.confirmBlocking(context, probe, estimate)) {
        return false
    }
    if (probe.verifiable && !SpaceEstimator.hasEnough(probe.availableBytes, estimate.peakBytes)) {
        context.toast(
            String.format(
                context.getString(org.fossify.commons.R.string.no_space),
                estimate.peakBytes.formatSize(),
                probe.availableBytes.formatSize()
            )
        )
        return false
    }
    return true
}

private fun createFolderDecryptBatchOp(
    folderPath: String,
    targetFolder: File,
    targetExistedBefore: Boolean,
    filesToDecrypt: List<File>,
    options: AlbumCryptoOptions,
    operation: OperationContext
): OperationContext {
    val estimate = SpaceEstimator.forSequentialPlain(filesToDecrypt.map { it.length() })
    val mergeRoot = if (options.resolution == AlbumConflictResolution.MERGE && targetExistedBefore) {
        targetFolder.absolutePath
    } else {
        ""
    }
    val batchOperation = if (operation.isJournalled) {
        operation
    } else {
        OperationContext(
            operationId = OperationJournal.newOperationId(),
            kind = OperationJournal.KIND_DECRYPT,
            batch = BatchOperationInfo(
                sourceRoot = folderPath,
                destRoot = targetFolder.absolutePath,
                albumConflictResolution = options.resolution.name,
                estimatedRequiredBytes = estimate.requiredBytes,
                peakBytes = estimate.peakBytes,
                isMove = true,
                wipeSource = false,
                deleteSource = true,
                mergeTargetRoot = mergeRoot
            )
        )
    }
    OperationJournal.beginBatch(
        batchOperation,
        filesToDecrypt.map {
            JournalItem(
                sourcePath = it.absolutePath,
                destPath = File(targetFolder, it.name).absolutePath,
                sourceSize = it.length(),
                resolvedDestName = it.name,
                kind = OperationJournal.KIND_DECRYPT,
                conflictResolution = (options.conflictResolutions[it.absolutePath] ?: CONFLICT_KEEP_BOTH).toString()
            )
        }
    )
    return batchOperation
}

private fun CryptoManager.runFolderDecryptItems(
    context: Context,
    targetFolder: File,
    filesToDecrypt: List<File>,
    options: AlbumCryptoOptions,
    batchOperation: OperationContext,
    onProgress: ((current: Int, total: Int) -> Unit)?
): FolderDecryptRunState {
    val total = filesToDecrypt.size
    val tracker = options.progressTracker ?: CryptoDualProgressTracker(
        totalItems = total,
        totalBytes = filesToDecrypt.sumOf { it.length() },
        isEncrypt = false
    )
    val byteCallbacks = createFolderByteCallbacks(tracker, options.onDualProgress)
    val preExistingPlainPaths = targetFolder.listFiles()?.mapTo(HashSet()) { it.absolutePath } ?: emptySet()
    val runContext = FolderDecryptRunContext(
        total = total,
        targetFolder = targetFolder,
        preExistingPlainPaths = preExistingPlainPaths,
        targetPlainIndex = TargetPlainIndex(targetFolder, preExistingPlainPaths),
        options = options,
        batchOperation = batchOperation,
        tracker = tracker,
        onProgress = onProgress
    )
    val state = FolderDecryptRunState()

    CryptoByteProgressScope.withCallbacks(byteCallbacks) {
        var index = 0
        var shouldStop = false
        while (index < filesToDecrypt.size && !shouldStop) {
            if (ForegroundOperationRegistry.isCancelled) {
                state.failed = true
                shouldStop = true
            } else {
                shouldStop = processSingleDecryptFolderItem(context, index, filesToDecrypt[index], runContext, state)
                OperationFaults.throwIfAbortedAfterAlbumItem(batchOperation, index)
                index++
            }
        }
    }
    return state
}

private fun CryptoManager.processSingleDecryptFolderItem(
    context: Context,
    index: Int,
    file: File,
    runContext: FolderDecryptRunContext,
    state: FolderDecryptRunState
): Boolean {
    val fileBytes = file.length()
    val options = runContext.options
    val fileResolution = options.conflictResolutions[file.absolutePath] ?: CONFLICT_KEEP_BOTH
    val itemOperation = OperationContext(
        operationId = runContext.batchOperation.operationId,
        itemIndex = index,
        kind = OperationJournal.KIND_DECRYPT,
        batch = runContext.batchOperation.batch
    )
    if (fileResolution == CONFLICT_SKIP) {
        options.deferredSkippedSourceCollector?.add(file)
        OperationJournal.markSkipped(itemOperation)
        options.onDualProgress?.invoke(runContext.tracker.completeSkippedItem(fileBytes))
        runContext.onProgress?.invoke(index + 1, runContext.total)
        return false
    }
    val skipDup = options.skipDuplicateCheck ||
        (file.absolutePath in options.precheckedNonIdenticalPaths)
    val decrypted = decryptFileToDirectory(
        context = context,
        encryptedFile = file,
        targetDir = runContext.targetFolder,
        deleteEncryptedSource = false,
        conflictResolution = fileResolution,
        targetIndex = runContext.targetPlainIndex,
        skipDuplicateCheck = skipDup,
        operation = itemOperation
    )
    if (decrypted == null || !decrypted.exists()) {
        state.failed = true
        return ForegroundOperationRegistry.isCancelled
    }
    val isOverwritten = (fileResolution == CONFLICT_OVERWRITE)
    if (decrypted.absolutePath !in runContext.preExistingPlainPaths) {
        state.newlyCreatedPlainFiles.add(decrypted)
    }
    val isIdenticalPreExisting = !isOverwritten && (decrypted.absolutePath in runContext.preExistingPlainPaths)
    if (isIdenticalPreExisting && !options.deleteIdenticalSource) {
        options.deferredSkippedSourceCollector?.add(file)
        options.deferredIdenticalTargetMap?.put(file.absolutePath, decrypted)
        OperationJournal.markSkipped(itemOperation)
    } else {
        cleanupDecryptedSourceBin(context, file, decrypted, itemOperation, state)
    }
    options.onDualProgress?.invoke(runContext.tracker.completeCleanupItem(fileBytes))
    runContext.onProgress?.invoke(index + 1, runContext.total)
    return false
}

private fun CryptoManager.cleanupDecryptedSourceBin(
    context: Context,
    file: File,
    decrypted: File,
    itemOperation: OperationContext,
    state: FolderDecryptRunState
) {
    val encPath = file.absolutePath
    runCatching {
        val res = context.markReferencesOnDecrypt(
            encPath = encPath,
            decryptedFile = decrypted,
            hideStealthReferences = true,
            saveBackups = false
        )
        state.touchedAlbumIds.addAll(res.affectedAlbumIds)
        if (res.favoritesChanged) state.favoritesChanged = true
    }
    metadataCache.remove(encPath)
    if (file.delete()) {
        state.deletedEncPaths.add(encPath)
        OperationJournal.markSourceDeleted(itemOperation)
    }
}

private object VaultFolderDecryptCleanup {
    private val metaNames = setOf(
        VAULT_SUBFOLDER_META_FILE,
        VAULT_SUBFOLDER_ORIGIN_FILE,
        NOMEDIA,
        CryptoManager.VAULT_RESTORE_INFO_FILE
    )

    private fun isProtectedVaultAlbum(context: Context, folder: File): Boolean {
        val vaultRoot = CryptoManager.findVaultRoot(context)
        if (vaultRoot != null) {
            val rootCanon = runCatching { vaultRoot.canonicalPath }.getOrDefault(vaultRoot.absolutePath)
            val dirCanon = runCatching { folder.canonicalPath }.getOrDefault(folder.absolutePath)
            if (rootCanon == dirCanon) return true
        }
        return CryptoManager.isVaultRecycleBin(folder) || CryptoManager.isDefaultHiddenAlbum(folder)
    }

    private fun shouldKeepFolder(
        context: Context,
        folder: File,
        shouldDelete: Boolean,
        folderChildren: Array<File>?
    ): Boolean {
        return !shouldDelete || isProtectedVaultAlbum(context, folder) || folderChildren == null ||
            folderChildren.any { it.isDirectory || it.name !in metaNames }
    }

    fun cleanupSourceFolder(
        context: Context,
        folder: File,
        targetFolder: File,
        deletedEncPaths: List<String>,
        deleteEmptyOverride: Boolean? = null
    ) {
        val shouldDelete = deleteEmptyOverride ?:
            runCatching { context.config.deleteEmptyFolders }.getOrDefault(false)
        val folderChildren = folder.listFiles()
        if (shouldKeepFolder(context, folder, shouldDelete, folderChildren)) {
            runCatching { deletedEncPaths.forEach { context.mediaDB.deleteMediumPath(it) } }
            return
        }
        val children = folderChildren ?: return
        val exactVaultFolderPaths = listOf(folder.absolutePath.trimEnd('/', '\\')) +
            children.map { it.absolutePath }
        runCatching { context.mediaDB.deleteMediaFromPath(folder.absolutePath.trimEnd('/')) }
        val deleted = runCatching {
            for (child in children) {
                val ok = runCatching { child.delete() }.getOrDefault(false) ||
                    runCatching { context.tryFastDocumentDelete(child.absolutePath, false) }.getOrDefault(false)
                if (!ok && child.exists()) return@runCatching false
            }
            folder.delete() ||
                runCatching { context.tryFastDocumentDelete(folder.absolutePath, false) }.getOrDefault(false)
        }.getOrDefault(false)
        if (!deleted && folder.exists()) {
            return
        }
        MediaStoreTracePurge.deleteExactPaths(context, exactVaultFolderPaths)
        CryptoManager.folderNameCache.remove(folder.absolutePath)
        runCatching { context.config.removeEncryptedFolder(folder.absolutePath) }
        runCatching { context.config.replaceExactExcludedFolder(folder.absolutePath, targetFolder.absolutePath) }
        runCatching { context.directoryDB.deleteDirPath(folder.absolutePath) }
        CryptoManager.encryptedFolderCache[folder.absolutePath] = false
    }
}

private fun CryptoManager.finalizeDecryptedTargetAndSource(
    context: Context,
    folder: File,
    targetFolder: File,
    hadNoMedia: Boolean,
    targetExistedBefore: Boolean,
    state: FolderDecryptRunState,
    options: AlbumCryptoOptions
) {
    state.touchedAlbumIds.forEach { albumId ->
        runCatching { VirtualAlbumSyncManager.saveAlbumToFile(context, albumId) }
    }
    if (state.favoritesChanged) {
        runCatching { ReferenceBackupManager.saveFavorites(context) }
    }

    VaultFolderDecryptCleanup.cleanupSourceFolder(
        context,
        folder,
        targetFolder,
        state.deletedEncPaths,
        options.deleteEmptySourceFolder
    )
    encryptedFolderCache[targetFolder.absolutePath] = false

    val shouldCreateNoMedia = hadNoMedia && !targetExistedBefore
    if (shouldCreateNoMedia) {
        val targetNoMedia = File(targetFolder, NOMEDIA)
        runCatching {
            targetNoMedia.createNewFile()
            val content = ContentValues().apply {
                put(MediaStore.Files.FileColumns.TITLE, NOMEDIA)
                put(MediaStore.Files.FileColumns.DATA, targetNoMedia.absolutePath)
                put(MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.MEDIA_TYPE_NONE)
            }
            context.contentResolver.insert(MediaStore.Files.getContentUri("external"), content)
        }
        if (targetNoMedia.exists()) runCatching { context.rescanPaths(arrayListOf(targetNoMedia.absolutePath)) }
    } else if (!targetFolder.name.startsWith('.')) {
        val restoredPaths = targetFolder.listFiles().orEmpty().filter { it.isFile }.map { it.absolutePath }
        if (restoredPaths.isNotEmpty()) runCatching { context.rescanPaths(ArrayList(restoredPaths)) }
    }
}

private fun finishDecryptJournal(
    operation: OperationContext,
    batchOperation: OperationContext,
    options: AlbumCryptoOptions,
    targetExistedBefore: Boolean,
    folderPath: String,
    failed: Boolean
) {
    if (!operation.isJournalled) {
        batchOperation.operationId?.let { opId ->
            if (failed) OperationJournal.clearAfterCompletionOrCancel(opId) else OperationJournal.clear(opId)
        }
    } else if (options.resolution == AlbumConflictResolution.MERGE && targetExistedBefore && !failed) {
        batchOperation.operationId?.let { OperationJournal.markSourceAlbumFolded(it, folderPath) }
    }
}
