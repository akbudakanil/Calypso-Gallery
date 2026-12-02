package org.fossify.gallery.helpers

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.*
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.deleteDBPaths
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.isThisOrParentIncluded
import org.fossify.gallery.extensions.markReferencesOnEncrypt
import org.fossify.gallery.extensions.mediaDB
import org.fossify.gallery.extensions.updateVirtualAlbumItemPath
import java.io.*
import android.media.MediaScannerConnection
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.helpers.operations.BatchOperationInfo
import org.fossify.gallery.helpers.operations.EncryptedSizeInput
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.operations.JournalItem
import org.fossify.gallery.helpers.operations.OperationContext
import org.fossify.gallery.helpers.operations.OperationFaults
import org.fossify.gallery.helpers.operations.OperationJournal
import org.fossify.gallery.helpers.operations.SpaceEstimator
import org.fossify.gallery.helpers.operations.SpaceConfirmation
import org.fossify.gallery.helpers.CryptoManager.TargetPlainIndex
import org.fossify.gallery.helpers.CryptoManager.TargetEncryptedIndex
import org.fossify.gallery.helpers.CryptoManager.AlbumConflictResolution
import org.fossify.gallery.helpers.CryptoManager.AlbumCryptoOptions

/**
 * Extracted from [CryptoManager]. Feature group: CryptoManagerFolderCrypto.
 */

fun CryptoManager.encryptFolder(
    context: Context,
    folderPath: String,
    options: AlbumCryptoOptions = AlbumCryptoOptions(),
    operation: OperationContext = OperationContext.NONE,
    onProgress: ((current: Int, total: Int) -> Unit)? = null
): String? {
    val folder = File(folderPath)
    if (!folder.exists() || !folder.isDirectory) return folderPath

    if (!isVaultUnlocked) {
        return null
    }

    return ForegroundOperationRegistry.withOperation(context, "album-encrypt") {
        encryptFolderRegistered(context, folder, folderPath, options, operation, onProgress)
    }
}

private fun CryptoManager.encryptFolderRegistered(
    context: Context,
    folder: File,
    folderPath: String,
    options: AlbumCryptoOptions,
    operation: OperationContext,
    onProgress: ((current: Int, total: Int) -> Unit)?
): String? {

    val rawFolderName = getDecryptedFolderName(folder) ?: folder.name
    val vaultRoot = findVaultRoot(context) ?: return null
    val vaultNoMedia = File(vaultRoot, NOMEDIA)
    if (!vaultNoMedia.exists()) {
        try { vaultNoMedia.createNewFile() } catch (_: Exception) {}
    }

    val isExplicitlyIncluded = folder.absolutePath.isThisOrParentIncluded(context.config.includedFolders)
    val isHiddenParent = !isExplicitlyIncluded && (
        folder.absolutePath.contains("/.") ||
            folder.absolutePath.doesThisOrParentHaveNoMedia(HashMap(), null)
        )
    val shouldAddNoMedia = ExcludedMenuPolicy.shouldAddNoMediaOnEncrypt(
        folderName = folder.name,
        decryptedName = rawFolderName,
        hasNoMediaFile = File(folder, NOMEDIA).exists(),
        isPathOrParentHidden = isHiddenParent
    )

    val existingAlbum = resolveExistingEncryptTargetAlbum(vaultRoot, rawFolderName)
    val shouldMergeIntoExisting = existingAlbum != null && options.resolution == AlbumConflictResolution.MERGE
    val targetAlbumExistedBefore = shouldMergeIntoExisting
    val originalFolderName = if (shouldMergeIntoExisting) {
        existingAlbum?.let { getDecryptedFolderName(it, context) } ?: rawFolderName
    } else if (existingAlbum != null) {
        resolveUniqueEncryptedAlbumName(vaultRoot, rawFolderName)
    } else {
        rawFolderName
    }

    // Only formats supported by the gallery are encrypted; other files (pdf, md, ...) are left untouched.
    // Process pre-numbered (n) variants before base names so colliding base files cannot steal "(1)" slots.
    val filesToEncrypt = getSortedEncryptableMediaFiles(folder)

    val subfolder = if (shouldMergeIntoExisting) {
        existingAlbum!!
    } else {
        var candidate = File(vaultRoot, randomHex(6))
        while (candidate.exists()) {
            candidate = File(vaultRoot, randomHex(6))
        }
        candidate
    }
    if (!subfolder.exists() && !subfolder.mkdirs()) return null

    // Item-by-item encrypt wipes each source immediately after verification, so peak is max single file.
    val estimate = SpaceEstimator.forSequentialEncrypted(
        filesToEncrypt.map { EncryptedSizeInput(it.length(), it.name) }
    )
    val probe = SpaceEstimator.probe(subfolder.absolutePath)
    if (!probe.verifiable && !SpaceConfirmation.confirmBlocking(context, probe, estimate)) return null
    if (probe.verifiable && !SpaceEstimator.hasEnough(probe.availableBytes, estimate.peakBytes)) {
        context.toast(
            String.format(
                context.getString(org.fossify.commons.R.string.no_space),
                estimate.peakBytes.formatSize(),
                probe.availableBytes.formatSize()
            )
        )
        return null
    }

    val batchOperation = if (operation.isJournalled) operation else OperationContext(
        operationId = OperationJournal.newOperationId(),
        kind = OperationJournal.KIND_ENCRYPT,
        batch = BatchOperationInfo(
            sourceRoot = folderPath,
            destRoot = subfolder.absolutePath,
            albumConflictResolution = options.resolution.name,
            estimatedRequiredBytes = estimate.requiredBytes,
            peakBytes = estimate.peakBytes,
            isMove = true,
            wipeSource = true,
            deleteSource = true,
            mergeTargetRoot = if (shouldMergeIntoExisting) subfolder.absolutePath else ""
        )
    )
    OperationJournal.beginBatch(
        batchOperation,
        filesToEncrypt.map {
            JournalItem(
                sourcePath = it.absolutePath,
                destPath = File(subfolder, it.name).absolutePath,
                sourceSize = it.length(),
                resolvedDestName = it.name,
                kind = OperationJournal.KIND_ENCRYPT,
                conflictResolution = (options.conflictResolutions[it.absolutePath] ?: CONFLICT_KEEP_BOTH).toString()
            )
        }
    )

    if (shouldAddNoMedia) {
        val noMedia = File(subfolder, NOMEDIA)
        if (!noMedia.exists()) {
            try { noMedia.createNewFile() } catch (_: Exception) {}
        }
    }

    if (!File(subfolder, VAULT_SUBFOLDER_META_FILE).exists()) {
        writeEncryptedFolderMeta(context, subfolder, originalFolderName)
    }
    if (!targetAlbumExistedBefore &&
        !isDefaultAlbumRawName(originalFolderName) &&
        originalFolderName != VAULT_RECYCLE_BIN_NAME
    ) {
        buildEncryptedFolderOrigin(context, folder)?.let { origin ->
            writeEncryptedFolderOrigin(context, subfolder, origin)
        }
    }

    val total = filesToEncrypt.size
    onProgress?.invoke(0, total)
    val tracker = options.progressTracker ?: CryptoDualProgressTracker(
        totalItems = total,
        totalBytes = filesToEncrypt.sumOf { it.length() },
        isEncrypt = true
    )
    val byteCallbacks = createFolderByteCallbacks(tracker, options.onDualProgress)

    val preExistingBinPaths = subfolder.listFiles()?.mapTo(HashSet()) { it.absolutePath } ?: emptySet()
    val subfolderIndex = if (isVaultUnlocked) TargetEncryptedIndex(subfolder, preExistingBinPaths) else null
    val newlyCreatedBins = ArrayList<File>()
    val skippedConflictFiles = ArrayList<File>()
    val wipedPaths = ArrayList<String>(filesToEncrypt.size)
    val wipedFileNames = HashSet<String>(filesToEncrypt.size)
    val touchedAlbumIds = LinkedHashSet<Long>()
    var favoritesChanged = false
    var failed = false

    CryptoByteProgressScope.withCallbacks(byteCallbacks) {
        for ((index, file) in filesToEncrypt.withIndex()) {
            if (ForegroundOperationRegistry.isCancelled) {
                failed = true
                break
            }
            val fileBytes = file.length()
            val fileResolution = options.conflictResolutions[file.absolutePath] ?: CONFLICT_KEEP_BOTH
            val itemOperation = OperationContext(
                operationId = batchOperation.operationId,
                itemIndex = index,
                kind = OperationJournal.KIND_ENCRYPT,
                batch = batchOperation.batch
            )
            if (fileResolution == CONFLICT_SKIP) {
                skippedConflictFiles.add(file)
                options.deferredSkippedSourceCollector?.add(file)
                OperationJournal.markSkipped(itemOperation)
                val snap = tracker.completeSkippedItem(fileBytes)
                options.onDualProgress?.invoke(snap)
                onProgress?.invoke(index + 1, total)
                continue
            }
            val skipDup = options.skipDuplicateCheck ||
                (file.absolutePath in options.precheckedNonIdenticalPaths)
            val enc = encryptFileToDirectory(
                context = context,
                sourceFile = file,
                targetDir = subfolder,
                wipeSource = false,
                clearCachesNow = false,
                conflictResolution = fileResolution,
                targetIndex = subfolderIndex,
                skipDuplicateCheck = skipDup,
                deleteSourceOnIdentical = options.deleteIdenticalSource,
                operation = itemOperation
            )
            if (enc != null && enc.exists()) {
                val isOverwritten = (fileResolution == CONFLICT_OVERWRITE)
                if (enc.absolutePath !in preExistingBinPaths || isOverwritten) {
                    newlyCreatedBins.add(enc)
                }
                val isIdenticalPreExisting = !isOverwritten && (enc.absolutePath in preExistingBinPaths)
                if (!isIdenticalPreExisting || options.deleteIdenticalSource) {
                    val sourcePath = file.absolutePath
                    val plainIdentity = runCatching {
                        MediaIdentity.ofWithFolder(context, file)
                    }.getOrNull()
                    runCatching {
                        val res = context.markReferencesOnEncrypt(
                            sourcePath = sourcePath,
                            encPath = enc.absolutePath,
                            plaintextIdentity = plainIdentity,
                            markPlaintextDormant = true,
                            saveBackups = false
                        )
                        touchedAlbumIds.addAll(res.affectedAlbumIds)
                        if (res.favoritesChanged) favoritesChanged = true
                    }
                    if (secureWipeAndDeleteFile(file, context, syncParentDir = false, purgeTraces = false)) {
                        wipedPaths.add(sourcePath)
                        wipedFileNames.add(file.name)
                        OperationJournal.markSourceDeleted(itemOperation)
                    }
                    val snap = tracker.completeCleanupItem(fileBytes)
                    options.onDualProgress?.invoke(snap)
                } else {
                    options.deferredSkippedSourceCollector?.add(file)
                    options.deferredIdenticalTargetMap?.put(file.absolutePath, enc)
                    OperationJournal.markSkipped(itemOperation)
                    val snap = tracker.completeCleanupItem(fileBytes)
                    options.onDualProgress?.invoke(snap)
                }
                onProgress?.invoke(index + 1, total)
            } else {
                failed = true
                if (ForegroundOperationRegistry.isCancelled) {
                    break
                }
            }
            if (OperationFaults.abortAfterItem(batchOperation, index)) {
                throw java.io.IOException("Fault injection: simulated process death after album item $index")
            }
        }
    }
    runCatching { syncDir(folder) }

    for (albumId in touchedAlbumIds) {
        runCatching { VirtualAlbumSyncManager.saveAlbumToFile(context, albumId) }
    }
    if (favoritesChanged) {
        runCatching { ReferenceBackupManager.saveFavorites(context) }
    }

    val anyEncryptedAdded = newlyCreatedBins.isNotEmpty() || wipedPaths.isNotEmpty()
    if (!targetAlbumExistedBefore && !anyEncryptedAdded &&
        subfolder.listFiles()?.none { isEncryptedFile(it.name) } == true
    ) {
        runCatching { subfolder.deleteRecursively() }
        if (!operation.isJournalled) {
            batchOperation.operationId?.let { OperationJournal.clearAfterCompletionOrCancel(it) }
        }
        return null
    }

    val allSourceMediaGone = !failed && skippedConflictFiles.isEmpty() &&
        folder.listFiles()?.none { isEncryptableMediaFile(it) } == true
    if (wipedPaths.isNotEmpty()) {
        purgeWipedSourcesForFolder(context, folder, wipedPaths, wipedFileNames, allSourceMediaGone)
    }

    // Preserve any existing .bin files that were already encrypted in this folder
    if (!failed) {
        val existingEncryptedFiles = folder.listFiles()?.filter { file ->
            file.isFile && isEncryptedFile(file.name)
        } ?: emptyList()
        for ((existingIndex, encFile) in existingEncryptedFiles.withIndex()) {
            val itemOperation = OperationContext(
                operationId = batchOperation.operationId,
                itemIndex = filesToEncrypt.size + existingIndex,
                kind = OperationJournal.KIND_MOVE,
                batch = batchOperation.batch
            )
            if (isVaultUnlocked) {
                copyOrMoveEncryptedFileToDirectory(
                    context = context,
                    sourceBin = encFile,
                    targetDir = subfolder,
                    isMove = true,
                    targetIndex = subfolderIndex,
                    operation = itemOperation
                )
            } else {
                var dest = File(subfolder, encFile.name)
                while (dest.exists()) {
                    dest = File(subfolder, "${randomHex(8)}$ENCRYPTED_BIN_EXT")
                }
                val oldEncPath = encFile.absolutePath
                if (encFile.renameTo(dest)) {
                    runCatching { context.updateVirtualAlbumItemPath(oldEncPath, dest.absolutePath) }
                    metadataCache.remove(oldEncPath)?.let { meta ->
                        metadataCache[dest.absolutePath] = meta
                    }
                }
            }
        }

        // Move subfolders directly to internal storage (if any)
        val internalStorageRoot = File(context.internalStoragePath)
        val movedSubfolderPaths = ArrayList<String>()

        val childFiles = folder.listFiles() ?: emptyArray()
        for (child in childFiles) {
            if (child.isDirectory) {
                val cleanName = child.name.trimStart('.')
                var targetSubfolder = File(internalStorageRoot, if (cleanName.isEmpty()) "Subfolder" else cleanName)
                var collisionIndex = 1
                while (targetSubfolder.exists()) {
                    targetSubfolder = File(internalStorageRoot, "${if (cleanName.isEmpty()) "Subfolder" else cleanName}_$collisionIndex")
                    collisionIndex++
                }
                val moved = if (child.renameTo(targetSubfolder)) {
                    true
                } else {
                    try {
                        child.copyRecursively(targetSubfolder, overwrite = false) && child.deleteRecursively()
                    } catch (_: Exception) {
                        false
                    }
                }
                if (moved) {
                    val noMediaInSub = File(targetSubfolder, NOMEDIA)
                    if (noMediaInSub.exists()) {
                        try { noMediaInSub.delete() } catch (_: Exception) {}
                        try {
                            context.contentResolver.delete(
                                MediaStore.Files.getContentUri("external"),
                                "${MediaStore.Files.FileColumns.DATA} = ?",
                                arrayOf(noMediaInSub.absolutePath)
                            )
                        } catch (_: Exception) {}
                    }
                    runCatching { context.directoryDB.deleteDirPath(child.absolutePath) }
                    movedSubfolderPaths.add(targetSubfolder.absolutePath)
                }
            }
        }

        if (movedSubfolderPaths.isNotEmpty()) {
            val pathsToRescan = ArrayList<String>()
            for (path in movedSubfolderPaths) {
                pathsToRescan.add(path)
                File(path).walkTopDown().filter { it.isFile }.forEach {
                    pathsToRescan.add(it.absolutePath)
                }
            }
            runCatching { context.rescanPaths(pathsToRescan) }
        }

        // Delete original plaintext folder - but only if nothing besides leftovers of ours remains in it.
        // Files the gallery can't display (pdf, md, ...) were intentionally NOT encrypted and must survive.
        runCatching {
            val leftoverUnsupportedFiles = folder.listFiles()?.any { child ->
                child.name != NOMEDIA && (child.isFile || child.isDirectory)
            } == true

            if (!leftoverUnsupportedFiles) {
                val oldNoMedia = File(folder, NOMEDIA)
                if (!oldNoMedia.exists()) {
                    try { oldNoMedia.createNewFile() } catch (_: Exception) {}
                }

                runCatching {
                    val contentResolver = context.contentResolver
                    val filesUri = MediaStore.Files.getContentUri("external")
                    contentResolver.delete(
                        filesUri,
                        "${MediaStore.MediaColumns.DATA} LIKE ?",
                        arrayOf("${folder.absolutePath}%")
                    )
                }

                folder.listFiles()?.forEach { child ->
                    try { child.delete() } catch (_: Exception) {}
                }

                var deletedDir = folder.delete()
                if (!deletedDir) {
                    deletedDir = folder.deleteRecursively()
                }
                if (!deletedDir) {
                    deletedDir = runCatching { context.tryFastDocumentDelete(folder.absolutePath, true) }.getOrDefault(false)
                }
            }
        }
    }

    if (anyEncryptedAdded || !failed) {
        runCatching { context.config.addEncryptedFolder(subfolder.absolutePath) }
        folderNameCache[subfolder.absolutePath] = originalFolderName
        encryptedFolderCache[subfolder.absolutePath] = true
    }
    if (!folder.exists()) {
        runCatching { context.config.removeEncryptedFolder(folder.absolutePath) }
        runCatching { context.config.replaceExactExcludedFolder(folder.absolutePath, subfolder.absolutePath) }
        runCatching { context.directoryDB.deleteDirPath(folder.absolutePath) }
        encryptedFolderCache[folder.absolutePath] = false
    }
    runCatching { clearAppImageCaches(context) }
    if (!operation.isJournalled) {
        batchOperation.operationId?.let { opId ->
            if (failed) OperationJournal.clearAfterCompletionOrCancel(opId) else OperationJournal.clear(opId)
        }
    } else if (shouldMergeIntoExisting && !failed) {
        batchOperation.operationId?.let { OperationJournal.markSourceAlbumFolded(it, folderPath) }
    }
    MediaIndexCoordinator.markFoldersDirty(listOf(folder.absolutePath, subfolder.absolutePath))

    return if (failed) null else subfolder.absolutePath
}

internal fun createFolderByteCallbacks(
    tracker: CryptoDualProgressTracker,
    onDualProgress: ((CryptoDualProgressSnapshot) -> Unit)?
): CryptoByteProgressCallbacks? {
    if (onDualProgress == null) return null
    return object : CryptoByteProgressCallbacks {
        override fun onTransferBytes(bytesDone: Long, totalBytes: Long) {
            onDualProgress(tracker.updateTransferBytes(bytesDone, totalBytes))
        }

        override fun onTransferItemCompleted(itemBytes: Long) {
            onDualProgress(tracker.completeTransferItem(itemBytes))
        }

        override fun onCleanupBytes(bytesDone: Long, totalBytes: Long) {
            onDualProgress(tracker.updateCleanupBytes(bytesDone, totalBytes))
        }
    }
}

private fun CryptoManager.purgeWipedSourcesForFolder(
    context: Context,
    folder: File,
    wipedPaths: List<String>,
    wipedFileNames: Set<String>,
    allSourceMediaGone: Boolean
) {
    val cleanFolderPath = folder.absolutePath.trimEnd('/')
    runCatching {
        if (allSourceMediaGone) {
            context.contentResolver.delete(
                MediaStore.Files.getContentUri("external"),
                "${MediaStore.MediaColumns.DATA} LIKE ?",
                arrayOf("$cleanFolderPath/%")
            )
            context.mediaDB.deleteMediaFromPath(cleanFolderPath)
            GalleryDatabase.getInstance(context.applicationContext)
                .DateTakensDao().deleteDateTakensFromPath(cleanFolderPath)
        } else {
            context.deleteDBPaths(wipedPaths, emptyList())
        }
        MediaScannerConnection.scanFile(context, wipedPaths.toTypedArray(), null, null)
    }

    runCatching {
        val dcimDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
        val picDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val thumbDirs = listOf(
            File(dcimDir, ".thumbnails"),
            File(picDir, ".thumbnails"),
            File(folder, ".thumbnails")
        )
        thumbDirs.forEach { tDir ->
            if (tDir.exists() && tDir.isDirectory) {
                tDir.listFiles()?.forEach { thumbFile ->
                    if (wipedFileNames.any { name -> thumbFile.name.contains(name) }) {
                        secureWipeAndDeleteFile(thumbFile, null, syncParentDir = false, purgeTraces = false)
                    }
                }
            }
        }
    }
}
