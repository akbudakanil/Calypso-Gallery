package org.fossify.gallery.helpers

import android.content.Context
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.*
import org.fossify.gallery.extensions.deleteVirtualAlbumItemFromAllAlbums
import org.fossify.gallery.extensions.updateVirtualAlbumItemPath
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.*
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Extracted from [CryptoManager]. Feature group: CryptoManagerRecycleBin.
 */



// ==================== VAULT RECYCLE BIN (MODE 2) ====================

/**
 * Separator inside a restore-map value: `parentPath <US> albumDisplayName`. The name is
 * captured while the album folder still exists; recycling a whole album deletes the empty
 * folder (including its `.meta`), so restore must recreate it from this record instead of
 * falling back to whichever album happens to exist first. Legacy entries have no separator.
 */
private const val RESTORE_TARGET_SEPARATOR = "\u0001"

fun CryptoManager.isVaultRecycleBin(folder: File): Boolean {
    if (vaultRecycleBinFolder != null && folder.absolutePath == vaultRecycleBinFolder?.absolutePath) {
        return true
    }
    val raw = getDecryptedRawFolderName(folder)
    if (raw == VAULT_RECYCLE_BIN_NAME) {
        vaultRecycleBinFolder = folder
        vaultRecycleBinResolved = true
        return true
    }
    return false
}


fun CryptoManager.getVaultRecycleBin(context: Context): File? {
    vaultRecycleBinFolder?.let {
        if (it.exists() && it.isDirectory) return it
        vaultRecycleBinFolder = null
        vaultRecycleBinResolved = false
    }
    if (vaultRecycleBinResolved) {
        return null
    }
    val vaultRoot = findVaultRoot(context) ?: return null
    val subfolders = vaultRoot.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: return null
    for (folder in subfolders) {
        if (isVaultRecycleBin(folder)) {
            vaultRecycleBinFolder = folder
            vaultRecycleBinResolved = true
            return folder
        }
    }
    if (isVaultUnlocked) {
        vaultRecycleBinResolved = true
    }
    return null
}


fun CryptoManager.getOrCreateVaultRecycleBin(context: Context): File? {
    getVaultRecycleBin(context)?.let { return it }
    val vaultRoot = findVaultRoot(context) ?: return null
    var binFolder: File
    do {
        binFolder = File(vaultRoot, randomHex(6))
    } while (binFolder.exists())
    binFolder.mkdirs()
    try {
        File(binFolder, NOMEDIA).createNewFile()
    } catch (_: Exception) {}
    writeEncryptedFolderMeta(context, binFolder, VAULT_RECYCLE_BIN_NAME)
    vaultRecycleBinFolder = binFolder
    vaultRecycleBinResolved = true
    return binFolder
}


fun CryptoManager.isVaultRecycleBinPath(context: Context, path: String): Boolean {
    if (path.isEmpty()) return false
    val cleanPath = path.trimEnd('/')
    val binFolder = getVaultRecycleBin(context)
    if (binFolder != null) {
        val binPath = binFolder.absolutePath
        if (cleanPath == binPath || cleanPath.startsWith("$binPath/")) return true
    }
    return false
}


fun CryptoManager.isVaultRecycleBinPath(path: String): Boolean {
    if (path.isEmpty()) return false
    val clean = path.trimEnd('/')
    vaultRecycleBinFolder?.let { binFolder ->
        val binPath = binFolder.absolutePath
        if (clean == binPath || clean.startsWith("$binPath/")) return true
    }
    val file = File(clean)
    val folder = if (file.isDirectory) file else file.parentFile
    if (folder != null && folder.exists()) {
        return isVaultRecycleBin(folder)
    }
    return false
}


fun CryptoManager.getVaultRecycleBinCount(context: Context): Int {
    val binFolder = getVaultRecycleBin(context) ?: return 0
    return binFolder.listFiles()?.count { isEncryptedFile(it.name) } ?: 0
}


fun CryptoManager.getVaultRecycleBinSize(context: Context): Long {
    val binFolder = getVaultRecycleBin(context) ?: return 0L
    return binFolder.listFiles()?.filter { isEncryptedFile(it.name) }?.sumOf { it.length() } ?: 0L
}


fun CryptoManager.getVaultRecycleBinRestoreMap(context: Context): HashMap<String, String> {
    val binFolder = getVaultRecycleBin(context) ?: return HashMap()
    val restoreFile = File(binFolder, VAULT_RESTORE_INFO_FILE)
    if (!restoreFile.exists()) return HashMap()
    return try {
        val encryptedContent = restoreFile.readText(Charsets.UTF_8).trim()
        if (encryptedContent.isEmpty()) return HashMap()
        val json = decryptStringFromVault(encryptedContent, "restore_info") ?: return HashMap()
        val type = object : TypeToken<HashMap<String, String>>() {}.type
        Gson().fromJson(json, type) ?: HashMap()
    } catch (_: Exception) {
        HashMap()
    }
}


fun CryptoManager.saveVaultRecycleBinRestoreMap(context: Context, map: HashMap<String, String>) {
    val binFolder = getOrCreateVaultRecycleBin(context) ?: return
    val restoreFile = File(binFolder, VAULT_RESTORE_INFO_FILE)
    if (map.isEmpty()) {
        if (restoreFile.exists()) {
            restoreFile.delete()
        }
        return
    }
    val tmpFile = File(binFolder, "$VAULT_RESTORE_INFO_FILE.tmp")
    try {
        val json = Gson().toJson(map)
        val encryptedContent = encryptStringForVault(context, json, "restore_info")
        val bytes = encryptedContent.toByteArray(Charsets.UTF_8)
        FileOutputStream(tmpFile).use { fos ->
            fos.write(bytes)
            fos.flush()
            fos.fd.sync()
        }
        val movedAtomically = runCatching {
            Files.move(
                tmpFile.toPath(),
                restoreFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
            true
        }.getOrDefault(false)
        if (!movedAtomically && !tmpFile.renameTo(restoreFile)) {
            restoreFile.writeBytes(bytes)
        }
        syncDir(binFolder)
    } catch (_: Exception) {
    } finally {
        if (tmpFile.exists()) {
            runCatching { tmpFile.delete() }
        }
    }
}


fun CryptoManager.reconcileVaultRecycleBin(context: Context): Int {
    if (!isVaultUnlocked) return 0
    val binFolder = getVaultRecycleBin(context) ?: return 0
    var cleaned = 0
    val children = binFolder.listFiles() ?: return 0
    for (child in children) {
        if (child.isFile && (child.name.startsWith(".tmp_") || child.name == "$VAULT_RESTORE_INFO_FILE.tmp")) {
            if (runCatching { child.delete() }.getOrDefault(false)) {
                cleaned++
            }
        }
    }
    return cleaned
}


fun CryptoManager.moveEncryptedFilesToVaultRecycleBin(context: Context, paths: List<String>): Boolean {
    return moveEncryptedFilesToVaultRecycleBinDetailed(context, paths).allSucceeded
}


fun CryptoManager.moveEncryptedFilesToVaultRecycleBinDetailed(
    context: Context,
    paths: List<String>,
    onProgress: ((current: Int, total: Int) -> Unit)? = null
): DeleteBatchResult {
    if (paths.isEmpty()) return DeleteBatchResult(emptyList(), emptyList(), false)
    return ForegroundOperationRegistry.withOperation(context, "vault-delete") {
        val binFolder = getOrCreateVaultRecycleBin(context)
            ?: return@withOperation DeleteBatchResult(emptyList(), paths.toList(), false)
        val restoreMap = getVaultRecycleBinRestoreMap(context)
        val deletedPaths = ArrayList<String>(paths.size)
        val failedPaths = ArrayList<String>()
        var cancelled = false
        var dirtyMapCount = 0
        var lastMapFlushMs = System.currentTimeMillis()
        val total = paths.size
        onProgress?.invoke(0, total)

        for ((index, path) in paths.withIndex()) {
            if (ForegroundOperationRegistry.isCancelled) {
                cancelled = true
                break
            }
            val moved = moveSingleEncryptedFileToBin(context, path, binFolder, restoreMap)
            if (moved) {
                deletedPaths.add(path)
                dirtyMapCount++
                val now = System.currentTimeMillis()
                if (dirtyMapCount >= 10 || now - lastMapFlushMs >= 500L) {
                    saveVaultRecycleBinRestoreMap(context, restoreMap)
                    dirtyMapCount = 0
                    lastMapFlushMs = now
                }
            } else {
                failedPaths.add(path)
            }
            onProgress?.invoke(index + 1, total)
        }

        saveVaultRecycleBinRestoreMap(context, restoreMap)
        if (deletedPaths.isNotEmpty()) {
            MediaIndexCoordinator.markPathsDirty(deletedPaths, destinationFolder = binFolder.absolutePath)
        }
        DeleteBatchResult(deletedPaths, failedPaths, cancelled)
    } ?: DeleteBatchResult(emptyList(), paths.toList(), false)
}


private fun CryptoManager.moveSingleEncryptedFileToBin(
    context: Context,
    path: String,
    binFolder: File,
    restoreMap: HashMap<String, String>
): Boolean {
    val sourceFile = File(path)
    if (!sourceFile.exists() || !isEncryptedFile(sourceFile.name)) return false
    val parentPath = sourceFile.parent ?: return false
    val albumName = getDecryptedRawFolderName(sourceFile.parentFile)
    if (parentPath == binFolder.absolutePath) return false

    var destFile = File(binFolder, sourceFile.name)
    while (destFile.exists()) {
        destFile = File(binFolder, "${randomHex(8)}$ENCRYPTED_BIN_EXT")
    }

    val destPath = destFile.absolutePath
    var moved = sourceFile.renameTo(destFile) && destFile.exists() && !sourceFile.exists()
    if (!moved) {
        val copied = DeleteOperationEngine.copyToRecycleBinAtomically(
            expectedSize = sourceFile.length(),
            lastModified = sourceFile.lastModified(),
            destFile = destFile,
            keepLastModified = true
        ) { runCatching { FileInputStream(sourceFile) }.getOrNull() }
        if (copied) {
            val sourceRemoved = deleteEncryptedFile(context, sourceFile) && !sourceFile.exists()
            if (sourceRemoved) {
                moved = true
            } else {
                runCatching { destFile.delete() }
            }
        }
    }

    if (moved) {
        restoreMap[destFile.name] = parentPath + RESTORE_TARGET_SEPARATOR + albumName.orEmpty()
        context.updateVirtualAlbumItemPath(path, destPath)
        metadataCache.remove(path)?.let { meta ->
            metadataCache[destPath] = meta
        }
    }
    return moved
}


/**
 * Resolves where a recycled `.bin` belongs. When the whole album was recycled its empty
 * folder was cleaned up, so the recorded original folder is recreated (with its recorded
 * display name, or the cached one for legacy entries) instead of falling back to an
 * unrelated existing album. Only entries without any recorded folder use the fallback.
 */
private fun CryptoManager.resolveVaultRestoreTargetFolder(
    context: Context,
    vaultRoot: File,
    restoreTarget: String?
): File {
    val (originalParentPath, recordedAlbumName) = parseVaultRestoreTarget(restoreTarget)
    if (!originalParentPath.isNullOrEmpty()) {
        recreateOriginalVaultAlbumFolder(context, File(originalParentPath), recordedAlbumName)?.let { return it }
    }
    return fallbackVaultRestoreFolder(context, vaultRoot)
}

/** Splits a restore-map value into (original parent path, recorded album name). */
private fun parseVaultRestoreTarget(restoreTarget: String?): Pair<String?, String?> {
    val separatorIndex = restoreTarget?.indexOf(RESTORE_TARGET_SEPARATOR) ?: -1
    if (separatorIndex < 0) return restoreTarget to null
    val path = restoreTarget?.substring(0, separatorIndex)
    val name = restoreTarget?.substring(separatorIndex + RESTORE_TARGET_SEPARATOR.length)
        ?.takeIf { it.isNotEmpty() }
    return path to name
}

/** Returns the original album folder, recreating it (with its name) if it was cleaned up. */
private fun CryptoManager.recreateOriginalVaultAlbumFolder(
    context: Context,
    originalFolder: File,
    recordedAlbumName: String?
): File? {
    if (!originalFolder.exists()) {
        val cachedAlbumName = getDecryptedRawFolderName(originalFolder)
        if (originalFolder.mkdirs()) {
            val albumName = recordedAlbumName ?: cachedAlbumName ?: "Restored"
            val resolvedName = resolveUniqueEncryptedAlbumName(
                parentDir = originalFolder.parentFile ?: originalFolder,
                desiredName = albumName,
                excludeFolder = originalFolder
            )
            writeEncryptedFolderMeta(context, originalFolder, resolvedName)
            encryptedFolderCache[originalFolder.absolutePath] = true
        }
    }
    return originalFolder.takeIf { it.isDirectory }
}

private fun CryptoManager.fallbackVaultRestoreFolder(context: Context, vaultRoot: File): File {
    val existingFolders = vaultRoot.listFiles()?.filter {
        it.isDirectory && !it.name.startsWith(".") && !isVaultRecycleBin(it)
    }
    return existingFolders?.firstOrNull() ?: run {
        var newSub = File(vaultRoot, randomHex(6))
        while (newSub.exists()) {
            newSub = File(vaultRoot, randomHex(6))
        }
        newSub.mkdirs()
        writeEncryptedFolderMeta(context, newSub, "Restored")
        newSub
    }
}


fun CryptoManager.restoreVaultRecycleBinFiles(
    context: Context,
    paths: List<String>,
    onProgress: ((current: Int, total: Int) -> Unit)? = null
): Int {
    if (paths.isEmpty()) return 0
    return ForegroundOperationRegistry.withOperation(context, "vault-restore") {
        val binFolder = getVaultRecycleBin(context) ?: return@withOperation 0
        val restoreMap = getVaultRecycleBinRestoreMap(context)
        val vaultRoot = findVaultRoot(context) ?: return@withOperation 0
        var restoredCount = 0
        var dirtyMapCount = 0
        var lastMapFlushMs = System.currentTimeMillis()
        val restoredFolders = LinkedHashSet<String>()
        val total = paths.size
        onProgress?.invoke(0, total)

        for ((index, path) in paths.withIndex()) {
            if (ForegroundOperationRegistry.isCancelled) break
            val binFile = File(path)
            if (!binFile.exists() || binFile.parentFile?.absolutePath != binFolder.absolutePath) {
                onProgress?.invoke(index + 1, total)
                continue
            }

            val targetFolder = resolveVaultRestoreTargetFolder(context, vaultRoot, restoreMap[binFile.name])

            var targetFile = File(targetFolder, binFile.name)
            while (targetFile.exists()) {
                targetFile = File(targetFolder, "${randomHex(8)}$ENCRYPTED_BIN_EXT")
            }

            val targetPath = targetFile.absolutePath
            if (binFile.renameTo(targetFile)) {
                // An album never holds two files with the same original name: if the target
                // album gained a same-named file while this one was in the bin, the restored
                // file gets the next collision-variant name instead of duplicating it.
                val restoredMeta = readMetadata(targetFile, includeThumbnail = false, cacheResult = false)
                if (restoredMeta != null) {
                    val targetIndex = CryptoManager.TargetEncryptedIndex(targetFolder)
                    val hasDuplicateName = targetIndex.findExactEntries(restoredMeta.originalName)
                        .any { it.first.absolutePath != targetPath }
                    if (hasDuplicateName) {
                        val alternativeName = targetIndex.getAlternativeOriginalName(restoredMeta.originalName)
                        renameEncryptedFile(targetFile, alternativeName)
                    }
                }
                restoreMap.remove(binFile.name)
                context.updateVirtualAlbumItemPath(path, targetPath)
                metadataCache.remove(path)?.let { meta ->
                    metadataCache[targetPath] = meta
                }
                restoredFolders.add(targetFolder.absolutePath)
                restoredCount++
                dirtyMapCount++
                val now = System.currentTimeMillis()
                if (dirtyMapCount >= 10 || now - lastMapFlushMs >= 500L) {
                    saveVaultRecycleBinRestoreMap(context, restoreMap)
                    dirtyMapCount = 0
                    lastMapFlushMs = now
                }
            }
            onProgress?.invoke(index + 1, total)
        }

        saveVaultRecycleBinRestoreMap(context, restoreMap)
        if (restoredCount > 0) {
            MediaIndexCoordinator.markFoldersDirty(restoredFolders + binFolder.absolutePath)
        }
        restoredCount
    } ?: 0
}


fun CryptoManager.permanentlyDeleteVaultRecycleBinFiles(context: Context, paths: List<String>): Int {
    return permanentlyDeleteVaultRecycleBinFilesDetailed(context, paths).deletedPaths.size
}


fun CryptoManager.permanentlyDeleteVaultRecycleBinFilesDetailed(
    context: Context,
    paths: List<String>,
    onProgress: ((current: Int, total: Int) -> Unit)? = null
): DeleteBatchResult {
    if (paths.isEmpty()) return DeleteBatchResult(emptyList(), emptyList(), false)
    return ForegroundOperationRegistry.withOperation(context, "secure-wipe") {
        val binFolder = getVaultRecycleBin(context)
            ?: return@withOperation DeleteBatchResult(emptyList(), paths.toList(), false)
        val restoreMap = getVaultRecycleBinRestoreMap(context)
        val deletedPaths = ArrayList<String>(paths.size)
        val failedPaths = ArrayList<String>()
        var cancelled = false
        var dirtyMapCount = 0
        var lastMapFlushMs = System.currentTimeMillis()
        val total = paths.size
        onProgress?.invoke(0, total)

        for ((index, path) in paths.withIndex()) {
            if (ForegroundOperationRegistry.isCancelled) {
                cancelled = true
                break
            }
            val binFile = File(path)
            if (!binFile.exists() || binFile.parentFile?.absolutePath != binFolder.absolutePath) {
                failedPaths.add(path)
                onProgress?.invoke(index + 1, total)
                continue
            }

            val wiped = secureWipeAndDeleteFile(context, binFile) && !binFile.exists()
            if (wiped) {
                metadataCache.remove(path)
                context.deleteVirtualAlbumItemFromAllAlbums(path)
                restoreMap.remove(binFile.name)
                deletedPaths.add(path)
                dirtyMapCount++
                val now = System.currentTimeMillis()
                if (dirtyMapCount >= 10 || now - lastMapFlushMs >= 500L) {
                    saveVaultRecycleBinRestoreMap(context, restoreMap)
                    dirtyMapCount = 0
                    lastMapFlushMs = now
                }
            } else {
                failedPaths.add(path)
            }
            onProgress?.invoke(index + 1, total)
        }

        saveVaultRecycleBinRestoreMap(context, restoreMap)
        if (deletedPaths.isNotEmpty()) {
            MediaIndexCoordinator.markFoldersDirty(listOf(binFolder.absolutePath))
        }
        DeleteBatchResult(deletedPaths, failedPaths, cancelled)
    } ?: DeleteBatchResult(emptyList(), paths.toList(), false)
}


fun CryptoManager.emptyVaultRecycleBin(
    context: Context,
    onProgress: ((current: Int, total: Int) -> Unit)? = null
): Boolean {
    return ForegroundOperationRegistry.withOperation(context, "secure-wipe") {
        val binFolder = getVaultRecycleBin(context) ?: return@withOperation true
        val binFiles = binFolder.listFiles()?.filter { isEncryptedFile(it.name) } ?: emptyList()
        val restoreMap = getVaultRecycleBinRestoreMap(context)
        var cancelled = false
        var allDeleted = true
        val total = binFiles.size
        onProgress?.invoke(0, total)

        for ((index, file) in binFiles.withIndex()) {
            if (ForegroundOperationRegistry.isCancelled) {
                cancelled = true
                break
            }
            val path = file.absolutePath
            val wiped = secureWipeAndDeleteFile(context, file) && !file.exists()
            if (wiped) {
                metadataCache.remove(path)
                context.deleteVirtualAlbumItemFromAllAlbums(path)
                restoreMap.remove(file.name)
            } else {
                allDeleted = false
            }
            onProgress?.invoke(index + 1, total)
        }

        val restoreFile = File(binFolder, VAULT_RESTORE_INFO_FILE)
        if (!cancelled && allDeleted && restoreFile.exists()) {
            restoreFile.delete()
        } else {
            saveVaultRecycleBinRestoreMap(context, restoreMap)
        }
        MediaIndexCoordinator.markFoldersDirty(listOf(binFolder.absolutePath))
        !cancelled && allDeleted
    } ?: false
}
