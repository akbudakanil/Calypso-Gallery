package org.fossify.gallery.helpers.operations

import android.content.Context
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.recycleBinPath
import org.fossify.gallery.extensions.deleteDBPath
import org.fossify.gallery.extensions.deleteVirtualAlbumItemFromAllAlbums
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.DeleteOperationEngine
import org.fossify.gallery.helpers.doesPlainFileExistSync
import org.fossify.gallery.helpers.isVaultRecycleBinPath
import org.fossify.gallery.helpers.moveEncryptedFilesToVaultRecycleBinDetailed
import org.fossify.gallery.helpers.permanentlyDeleteVaultRecycleBinFilesDetailed
import org.fossify.gallery.helpers.resumePlainDeleteItemSync
import org.fossify.gallery.helpers.secureWipeAndDeleteFile
import org.fossify.gallery.models.PendingOperation
import java.io.File

/**
 * Resumes one journalled DELETE item after process death. Items already deleted before the
 * death are skipped by existence, so the batch continues with exactly the remaining files.
 * Plain deletes need no vault unlock; encrypted `.bin` deletes are only offered after unlock
 * (see `OperationRecovery.selectPromptBatch` / `requiresVaultUnlock`).
 */
internal object OperationDeleteResume {

    fun resumeDeleteItem(
        context: Context,
        item: PendingOperation,
        ctx: OperationContext,
        batch: BatchOperationInfo?
    ): Boolean {
        val path = item.sourcePath
        val useRecycleBin = batch?.recycleBin == true
        if (!sourceStillExists(context, path)) {
            val inPlainRecycleBin = path.startsWith(context.recycleBinPath)
            if (!inPlainRecycleBin && !isSourceConfirmedAbsent(File(path))) {
                return false
            }
            OperationJournal.markSourceDeleted(ctx)
            return true
        }
        OperationJournal.markInFlight(ctx, stagingPath = "")
        val deleted = runCatching { performDelete(context, item, useRecycleBin) }.getOrDefault(false)
        if (!deleted) {
            OperationJournal.markFailed(ctx, "resume delete failed")
            return false
        }
        OperationJournal.markVerified(ctx, "", item.destPath)
        OperationJournal.markSourceDeleted(ctx)
        return true
    }

    private fun sourceStillExists(context: Context, path: String): Boolean {
        val activity = context as? BaseSimpleActivity
        if (activity != null && !CryptoManager.isEncryptedFile(path)) {
            return runCatching { activity.doesPlainFileExistSync(path) }.getOrDefault(File(path).exists())
        }
        return File(path).exists()
    }

    private fun performDelete(context: Context, item: PendingOperation, useRecycleBin: Boolean): Boolean {
        val path = item.sourcePath
        return when {
            CryptoManager.isVaultRecycleBinPath(context, path) ->
                CryptoManager.permanentlyDeleteVaultRecycleBinFilesDetailed(context, listOf(path))
                    .deletedPaths.contains(path)

            CryptoManager.isEncryptedFile(path) -> deleteEncryptedItem(context, path, useRecycleBin)

            path.startsWith(context.recycleBinPath) ->
                deletePlainItem(context, item, useRecycleBin = false)

            else -> deletePlainItem(context, item, useRecycleBin)
        }
    }

    private fun deleteEncryptedItem(context: Context, path: String, useRecycleBin: Boolean): Boolean {
        if (useRecycleBin) {
            return CryptoManager.moveEncryptedFilesToVaultRecycleBinDetailed(context, listOf(path))
                .deletedPaths.contains(path)
        }
        val source = File(path)
        val wiped = CryptoManager.secureWipeAndDeleteFile(context, source) && !source.exists()
        if (wiped) {
            runCatching { context.deleteDBPath(path) }
            runCatching { context.deleteVirtualAlbumItemFromAllAlbums(path) }
        }
        return wiped
    }

    private fun deletePlainItem(context: Context, item: PendingOperation, useRecycleBin: Boolean): Boolean {
        val activity = context as? BaseSimpleActivity
        if (activity != null) {
            return activity.resumePlainDeleteItemSync(item.sourcePath, useRecycleBin, item.destPath)
        }
        return plainFileFallbackDelete(context, item, useRecycleBin)
    }

    private fun plainFileFallbackDelete(
        context: Context,
        item: PendingOperation,
        useRecycleBin: Boolean
    ): Boolean {
        val source = File(item.sourcePath)
        if (!source.exists()) return true
        if (!useRecycleBin) return source.delete()
        val preferred = item.destPath.takeIf { it.isNotBlank() }?.let(::File) ?: return false
        val dest = if (preferred.exists()) {
            DeleteOperationEngine.resolveUniqueRecycleBinDest(File(context.recycleBinPath), item.sourcePath)
        } else {
            preferred
        }
        val copied = copyFileAtomically(source, dest) && dest.isFile && dest.length() == source.length()
        val deleted = copied && (source.delete() || !source.exists())
        if (copied && !deleted) {
            runCatching { dest.delete() }
        }
        return deleted
    }
}
