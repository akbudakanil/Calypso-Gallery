package org.fossify.gallery.extensions

import android.app.Activity
import org.fossify.commons.dialogs.FileConflictDialog
import org.fossify.gallery.helpers.trackAsInAppWindow
import org.fossify.commons.extensions.recycleBinPath
import org.fossify.commons.helpers.CONFLICT_KEEP_BOTH
import org.fossify.commons.helpers.CONFLICT_OVERWRITE
import org.fossify.commons.helpers.CONFLICT_SKIP
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.FileDirItem
import org.fossify.gallery.R
import org.fossify.gallery.dialogs.CryptoProgressDialog
import org.fossify.gallery.dialogs.SmartFileConflictDialog
import org.fossify.gallery.dialogs.SmartConflictItem
import org.fossify.gallery.helpers.CONFLICT_HANDLING_AUTO
import org.fossify.gallery.helpers.CONFLICT_HANDLING_SMART_DIALOG
import org.fossify.gallery.helpers.FolderIdentity
import org.fossify.gallery.helpers.MediaIdentity
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.OperationNotificationCategory
import org.fossify.gallery.helpers.areEncryptedFilesIdenticalContent
import org.fossify.gallery.helpers.VirtualAlbumSyncManager
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.models.VirtualAlbumItem
import java.io.File

/**
 * Applies the app's three conflict-handling modes when adding files to a virtual album.
 * Virtual albums store references, so "overwrite" replaces the reference with the new source file;
 * "keep both" keeps two references with the same display name.
 */
object VirtualAlbumConflictHelper {

    fun add(
        activity: Activity,
        albumId: Long,
        fileDirItems: Collection<FileDirItem>,
        forceMarkAlbumHidden: Boolean = false,
        onComplete: (Int) -> Unit
    ) {
        val valid = fileDirItems
            .filter { !it.isDirectory && !it.path.startsWith(activity.recycleBinPath) }
            .distinctBy { it.path.lowercase() }
        if (valid.isEmpty()) {
            onComplete(0)
            return
        }

        val scanDialog = CryptoProgressDialog(
            activity = activity,
            max = valid.size,
            titleId = R.string.updating_virtual_album_progress,
            notificationChannelId = OperationNotificationCategory.CHANNEL_VIRTUAL_ALBUM
        )

        ensureBackgroundThread {
            val existing = activity.virtualAlbumsDB.getItems(albumId)
            // Stored filenames of encrypted items are physical .bin names; conflict
            // detection must key on the display name or it never matches incoming items.
            val byName = existing.groupBy { existingDisplayName(it).lowercase() }
            val session = FolderIdentity.CaptureSession()

            val pending = valid.map { item ->
                // Incoming encrypted items may carry the physical .bin name (MediaAdapter
                // builds FileDirItems from paths), so resolve the header display name here
                // at the single funnel every add entry point passes through.
                val displayName = incomingDisplayName(item)
                val conflict = byName[displayName.lowercase()]?.firstOrNull()
                val identical = if (conflict != null) {
                    encryptedContentIdentical(item.path, conflict) ?: run {
                        val identity = MediaIdentity.ofWithFolder(activity, File(item.path), item.mediaStoreId, session)
                        if (conflict.fingerprint.isNotEmpty() && identity.fingerprint.isNotEmpty()) {
                            conflict.fingerprint == identity.fingerprint
                        } else {
                            conflict.fileSize == identity.size && conflict.lastModified == identity.lastModified
                        }
                    }
                } else {
                    false
                }
                Pending(item, conflict, identical, displayName)
            }

            val conflicting = pending.filter { it.conflict != null }
            if (conflicting.isEmpty()) {
                val added = ForegroundOperationRegistry.withOperation(activity, "virtual-album-add") {
                    scanDialog.updateProgress(0, valid.size)
                    val count = activity.addFileDirItemsToVirtualAlbum(albumId, valid, forceMarkAlbumHidden)
                    scanDialog.updateProgress(valid.size, valid.size)
                    count
                } ?: 0
                activity.runOnUiThread {
                    scanDialog.dismiss()
                    onComplete(added)
                }
                return@ensureBackgroundThread
            }

            val resolutions = HashMap<String, Int>()
            when (activity.config.conflictHandlingMode) {
                CONFLICT_HANDLING_AUTO -> {
                    pending.forEach { resolutions[it.item.path] = if (it.identical) CONFLICT_SKIP else CONFLICT_OVERWRITE }
                    apply(activity, albumId, pending, resolutions, forceMarkAlbumHidden, scanDialog, onComplete)
                }

                CONFLICT_HANDLING_SMART_DIALOG -> {
                    val identicalPaths = pending.filter { it.conflict != null && it.identical }.map { it.item.path }
                    identicalPaths.forEach { resolutions[it] = CONFLICT_SKIP }
                    val different = pending.filter { it.conflict != null && !it.identical }
                    if (different.isEmpty()) {
                        apply(activity, albumId, pending, resolutions, forceMarkAlbumHidden, scanDialog, onComplete)
                    } else {
                        activity.runOnUiThread {
                            scanDialog.dismiss()
                            askSmart(activity, different, 0, resolutions) {
                                apply(activity, albumId, pending, resolutions, forceMarkAlbumHidden, null, onComplete)
                            }
                        }
                    }
                }

                else -> activity.runOnUiThread {
                    scanDialog.dismiss()
                    // A reference that is already in the album (same path, hence identical)
                    // is a no-op in every mode; Standard must not prompt against itself.
                    val alreadyInAlbum = conflicting.filter {
                        it.identical && it.conflict?.fullPath == it.item.path
                    }
                    alreadyInAlbum.forEach { resolutions[it.item.path] = CONFLICT_SKIP }
                    val toAsk = conflicting.filterNot {
                        it.identical && it.conflict?.fullPath == it.item.path
                    }
                    askStandard(activity, toAsk, 0, resolutions) {
                        apply(activity, albumId, pending, resolutions, forceMarkAlbumHidden, null, onComplete)
                    }
                }
            }
        }
    }

    /** Display name of an incoming item (header name for encrypted files). */
    private fun incomingDisplayName(item: FileDirItem): String {
        if (CryptoManager.isEncryptedFile(item.path)) {
            val meta = CryptoManager.readMetadata(
                File(item.path), includeThumbnail = false, cacheResult = false
            )
            if (meta != null) return meta.originalName
        }
        return item.name
    }

    /** Display name of an existing virtual album item (header name for encrypted files). */
    private fun existingDisplayName(item: VirtualAlbumItem): String {
        if (CryptoManager.isEncryptedFile(item.fullPath)) {
            val meta = CryptoManager.readMetadata(
                File(item.fullPath), includeThumbnail = false, cacheResult = false
            )
            if (meta != null) return meta.originalName
        }
        return item.filename
    }

    /**
     * Bit-for-bit decrypted-content comparison for encrypted pairs, or null when either
     * side is not an encrypted file (caller falls back to fingerprint/size identity).
     * Re-encrypted copies of the same plaintext have different .bin fingerprints, so the
     * plain identity check alone would miss them.
     */
    private fun encryptedContentIdentical(incomingPath: String, existing: VirtualAlbumItem): Boolean? {
        val incomingFile = File(incomingPath)
        val existingFile = File(existing.fullPath)
        if (!CryptoManager.isEncryptedFile(incomingFile.name) ||
            !CryptoManager.isEncryptedFile(existingFile.name)
        ) {
            return null
        }
        val incomingMeta = CryptoManager.readMetadata(incomingFile, includeThumbnail = false, cacheResult = false)
            ?: return null
        val existingMeta = CryptoManager.readMetadata(existingFile, includeThumbnail = false, cacheResult = false)
            ?: return null
        return CryptoManager.areEncryptedFilesIdenticalContent(
            incomingFile, incomingMeta, existingFile, existingMeta
        )
    }

    private fun askStandard(
        activity: Activity,
        items: List<Pending>,
        index: Int,
        resolutions: MutableMap<String, Int>,
        done: () -> Unit
    ) {
        if (index >= items.size || activity.isFinishing || activity.isDestroyed) {
            done()
            return
        }
        val pending = items[index]
        val conflictDialog = FileConflictDialog(
            activity = activity,
            fileDirItem = FileDirItem(
                path = pending.item.path,
                name = pending.displayName,
                isDirectory = false,
                modified = pending.item.modified,
                size = pending.item.size
            ),
            showApplyToAllCheckbox = items.size > 1
        ) { resolution, applyToAll ->
            resolutions[pending.item.path] = resolution
            if (applyToAll) {
                items.forEach { resolutions[it.item.path] = resolution }
                done()
            } else {
                askStandard(activity, items, index + 1, resolutions, done)
            }
        }
        conflictDialog.view.root.trackAsInAppWindow()
    }

    private fun askSmart(
        activity: Activity,
        items: List<Pending>,
        index: Int,
        resolutions: MutableMap<String, Int>,
        done: () -> Unit
    ) {
        if (index >= items.size || activity.isFinishing || activity.isDestroyed) {
            done()
            return
        }
        val pending = items[index]
        SmartFileConflictDialog(
            activity = activity,
            conflict = SmartConflictItem(
                resolutionKey = pending.item.path,
                displayName = pending.displayName,
                sourcePath = pending.item.path,
                existingPath = pending.conflict!!.fullPath
            ),
            currentIndex = index,
            totalCount = items.size
        ) { resolution, applyToAll ->
            resolutions[pending.item.path] = resolution
            if (applyToAll) {
                items.forEach { resolutions[it.item.path] = resolution }
                done()
            } else {
                askSmart(activity, items, index + 1, resolutions, done)
            }
        }
    }

    private fun apply(
        activity: Activity,
        albumId: Long,
        pending: List<Pending>,
        resolutions: Map<String, Int>,
        forceMarkAlbumHidden: Boolean,
        existingDialog: CryptoProgressDialog?,
        onComplete: (Int) -> Unit
    ) {
        val applyWithDialog = { dialog: CryptoProgressDialog ->
            ensureBackgroundThread {
                val accepted = ArrayList<FileDirItem>()
                val removePaths = ArrayList<String>()
                pending.forEach { p ->
                    when (resolutions[p.item.path] ?: CONFLICT_KEEP_BOTH) {
                        CONFLICT_SKIP -> Unit
                        CONFLICT_OVERWRITE -> {
                            p.conflict?.let { removePaths.add(it.fullPath) }
                            accepted.add(p.item)
                        }
                        else -> accepted.add(p.item)
                    }
                }
                val total = maxOf(accepted.size + removePaths.size, 1)
                val added = ForegroundOperationRegistry.withOperation(activity, "virtual-album-add") {
                    dialog.updateProgress(0, total)
                    if (!ForegroundOperationRegistry.isCancelled) {
                        removePaths.forEach { activity.virtualAlbumsDB.removeItemFromAlbum(albumId, it) }
                        val count = activity.addFileDirItemsToVirtualAlbum(albumId, accepted, forceMarkAlbumHidden)
                        if (removePaths.isNotEmpty()) {
                            VirtualAlbumSyncManager.saveAlbumToFile(activity, albumId)
                        }
                        dialog.updateProgress(total, total)
                        count
                    } else {
                        0
                    }
                } ?: 0
                activity.runOnUiThread {
                    dialog.dismiss()
                    onComplete(added)
                }
            }
        }

        if (existingDialog != null) {
            applyWithDialog(existingDialog)
        } else {
            activity.runOnUiThread {
                val dialog = CryptoProgressDialog(
                    activity = activity,
                    max = pending.size,
                    titleId = R.string.updating_virtual_album_progress,
                    notificationChannelId = OperationNotificationCategory.CHANNEL_VIRTUAL_ALBUM
                )
                applyWithDialog(dialog)
            }
        }
    }

    private data class Pending(
        val item: FileDirItem,
        val conflict: VirtualAlbumItem?,
        val identical: Boolean,
        val displayName: String
    )
}
