package org.fossify.gallery

import com.google.gson.GsonBuilder
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.isStorageVolumeMountedAndReadable
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.ReferenceBackupManager
import org.fossify.gallery.helpers.appendPendingWipe
import org.fossify.gallery.helpers.getPendingWipeJournalFile
import org.fossify.gallery.helpers.operations.BatchOperationInfo
import org.fossify.gallery.helpers.operations.JournalItem
import org.fossify.gallery.helpers.operations.OperationContext
import org.fossify.gallery.helpers.operations.OperationJournal
import org.fossify.gallery.helpers.operations.OperationReconciler
import org.fossify.gallery.helpers.operations.OperationRecovery
import org.fossify.gallery.helpers.operations.OperationResumeExecutor
import org.fossify.gallery.helpers.processPendingWipeJournalSync
import org.fossify.gallery.interfaces.FavoritesDao
import org.fossify.gallery.interfaces.PendingOperationsDao
import org.fossify.gallery.models.Favorite
import org.fossify.gallery.models.ITEM_STATE_OK
import org.fossify.gallery.models.PendingOperation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

private const val SAMPLE_FAV_SIZE = 2_048_000L
private const val SAMPLE_FAV_MTIME = 1_700_123_456_000L

class UnmountedStorageSafetyTest : VaultTestBase() {

    private lateinit var pendingDao: SimplePendingOperationsDao
    private lateinit var favoritesDao: SimpleFavoritesDao

    @Before
    fun setUpTestHooks() {
        pendingDao = SimplePendingOperationsDao()
        favoritesDao = SimpleFavoritesDao()
        OperationJournal.initForTest(pendingDao)
        OperationRecovery.resetForTests()
        ReferenceBackupManager.favoritesDaoProviderForTest = { favoritesDao }
        ReferenceBackupManager.mediaFavoriteUpdaterForTest = { _, _, _ -> }
    }

    @After
    fun tearDownTestHooks() {
        OperationJournal.initForTest(null)
        OperationRecovery.resetForTests()
        ReferenceBackupManager.customFavoritesDirForTest = null
        ReferenceBackupManager.favoritesDaoProviderForTest = null
        ReferenceBackupManager.mediaFavoriteUpdaterForTest = null
    }

    private fun locate(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun isStorageVolumeMountedAndReadable_handlesMntSubmountsWithoutFalsePositiveOnRootContainer() {
        assertFalse(isStorageVolumeMountedAndReadable("/mnt/usb/Trip/photo.jpg"))
        assertFalse(isStorageVolumeMountedAndReadable("/mnt/sdcard1/DCIM/Camera/IMG_001.jpg"))
        assertFalse(isStorageVolumeMountedAndReadable("/mnt/expand/0123-4567/media/0/DCIM/a.jpg"))
        assertFalse(isStorageVolumeMountedAndReadable("/mnt/runtime/default/9ABC-DEF0/Pictures/a.jpg"))
        assertFalse(isStorageVolumeMountedAndReadable("/storage/9ABC-DEF0/DCIM/Camera/a.jpg"))
        assertFalse(isStorageVolumeMountedAndReadable("/mnt"))
        assertFalse(isStorageVolumeMountedAndReadable("/storage"))
    }

    @Test
    fun restoreFavorites_preservesUnmountedExternalVolumeFavoritesWhileSkippingMountedDeletedOnes() {
        val backupDir = File(tempRoot, "Favorites").apply { mkdirs() }
        ReferenceBackupManager.customFavoritesDirForTest = backupDir
        testContext.config.autoBackupFavoritesAndVirtualAlbums = true
        testContext.config.hasCompletedInitialFavoritesRestore = false

        val mountedAlbum = File(tempRoot, "MountedDCIM").apply { mkdirs() }
        val existingMountedFile = File(mountedAlbum, "present.jpg").apply {
            writeBytes("present-image".toByteArray(Charsets.UTF_8))
        }
        val deletedMountedPath = File(mountedAlbum, "deleted_from_mounted.jpg").absolutePath
        val unmountedSdPath = "/storage/ABCD-1234/DCIM/Camera/SD_FAV.jpg"
        val unmountedUsbPath = "/mnt/usb/Vacation/USB_FAV.jpg"

        val backup = ReferenceBackupManager.FavoritesBackup(
            version = 1,
            favorites = listOf(
                ReferenceBackupManager.FavoriteBackup(
                    fullPath = existingMountedFile.absolutePath,
                    filename = existingMountedFile.name,
                    parentPath = mountedAlbum.absolutePath,
                    mediaStoreId = 11L,
                    fileSize = existingMountedFile.length(),
                    lastModified = existingMountedFile.lastModified(),
                    fingerprint = "fp_present"
                ),
                ReferenceBackupManager.FavoriteBackup(
                    fullPath = deletedMountedPath,
                    filename = "deleted_from_mounted.jpg",
                    parentPath = mountedAlbum.absolutePath,
                    mediaStoreId = 22L,
                    fileSize = SAMPLE_FAV_SIZE,
                    lastModified = SAMPLE_FAV_MTIME,
                    fingerprint = "fp_deleted_mounted"
                ),
                ReferenceBackupManager.FavoriteBackup(
                    fullPath = unmountedSdPath,
                    filename = "SD_FAV.jpg",
                    parentPath = "/storage/ABCD-1234/DCIM/Camera",
                    mediaStoreId = 33L,
                    fileSize = SAMPLE_FAV_SIZE,
                    lastModified = SAMPLE_FAV_MTIME,
                    fingerprint = "fp_unmounted_sd"
                ),
                ReferenceBackupManager.FavoriteBackup(
                    fullPath = unmountedUsbPath,
                    filename = "USB_FAV.jpg",
                    parentPath = "/mnt/usb/Vacation",
                    mediaStoreId = 44L,
                    fileSize = SAMPLE_FAV_SIZE,
                    lastModified = SAMPLE_FAV_MTIME,
                    fingerprint = "fp_unmounted_usb"
                )
            )
        )
        ReferenceBackupManager.getFavoritesBackupFile().writeText(
            GsonBuilder().setPrettyPrinting().create().toJson(backup),
            Charsets.UTF_8
        )

        val restoredCount = ReferenceBackupManager.restoreFavorites(testContext)
        assertEquals(3, restoredCount)
        assertNotNull(favoritesDao.getFavorite(existingMountedFile.absolutePath))
        assertNull(
            "Genuinely deleted file on mounted folder must not resurrect",
            favoritesDao.getFavorite(deletedMountedPath)
        )

        val sdFav = favoritesDao.getFavorite(unmountedSdPath)
        assertNotNull("Unmounted SD favorite must survive initial restore", sdFav)
        assertEquals(ITEM_STATE_OK, sdFav?.state)
        assertEquals("fp_unmounted_sd", sdFav?.fingerprint)

        val usbFav = favoritesDao.getFavorite(unmountedUsbPath)
        assertNotNull("Unmounted /mnt/usb favorite must survive initial restore", usbFav)
        assertEquals("fp_unmounted_usb", usbFav?.fingerprint)

        // Subsequent saveFavorites must NOT wipe the unmounted SD/USB favorites from favorites.json
        ReferenceBackupManager.saveFavorites(testContext)
        val savedText = ReferenceBackupManager.getFavoritesBackupFile().readText(Charsets.UTF_8)
        assertTrue(savedText.contains(unmountedSdPath))
        assertTrue(savedText.contains(unmountedUsbPath))
    }

    @Test
    fun pendingSourceDeletionAndPendingWipe_stayQueuedWhileExternalVolumeIsUnmounted() {
        val unmountedSourcePath = "/storage/DEAD-BEEF/DCIM/Camera/secret_src.jpg"
        val mountedDestDir = File(tempRoot, "DestInternal").apply { mkdirs() }
        val mountedDest = File(mountedDestDir, "secret_src.jpg").apply {
            writeBytes("copied-bytes".toByteArray(Charsets.UTF_8))
        }

        val batch = BatchOperationInfo(isMove = true, wipeSource = false, deleteSource = true)
        val opCtx = OperationContext(
            operationId = "unmounted_move_1",
            itemIndex = 0,
            kind = OperationJournal.KIND_MOVE,
            batch = batch
        )
        OperationJournal.beginBatch(
            opCtx.copy(itemIndex = -1),
            listOf(
                JournalItem(
                    unmountedSourcePath,
                    mountedDest.absolutePath,
                    mountedDest.length(),
                    kind = OperationJournal.KIND_MOVE
                )
            )
        )
        OperationJournal.markVerified(opCtx, "", mountedDest.absolutePath)

        val row = OperationJournal.itemsFor("unmounted_move_1").single()
        val deletedWhileUnmounted = OperationResumeExecutor.completePendingSourceDeletion(
            context = testContext,
            item = row,
            source = File(unmountedSourcePath),
            dest = mountedDest,
            ctx = opCtx
        )
        assertFalse("Unmounted source must not be falsely marked deleted", deletedWhileUnmounted)
        assertEquals(OperationJournal.STATE_VERIFIED, OperationJournal.itemsFor("unmounted_move_1").single().state)

        // Silent crash reconciliation must also keep the move journaled while source volume is unmounted
        OperationReconciler.reconcileSilentCopyMoveAfterCrash(testContext, isVaultUnlocked = false)
        val remainingRows = OperationJournal.itemsFor("unmounted_move_1")
        assertEquals(1, remainingRows.size)
        assertEquals(OperationJournal.STATE_VERIFIED, remainingRows.single().state)

        // Pending wipe journal must likewise preserve unmounted paths until remounted
        val unmountedWipePath = "/mnt/usb/Private/to_wipe.jpg"
        val mountedAlreadyGone = File(mountedDestDir, "already_gone.jpg").absolutePath
        CryptoManager.appendPendingWipe(testContext, unmountedWipePath)
        CryptoManager.appendPendingWipe(testContext, mountedAlreadyGone)

        CryptoManager.processPendingWipeJournalSync(testContext)
        val journalLines = CryptoManager.getPendingWipeJournalFile(testContext)
            .readLines(Charsets.UTF_8)
            .map { it.trim() }
        assertTrue("Unmounted /mnt/usb wipe path must remain queued", unmountedWipePath in journalLines)
        assertFalse("Confirmed-absent path on mounted folder must be pruned", mountedAlreadyGone in journalLines)
    }

    @Test
    fun fullStreamCopyVerificationAndResumePreCommitContractsHold() {
        val copyMoveSrc = locate("src/main/kotlin/org/fossify/gallery/helpers/CopyMoveRunner.kt").readText()
        assertTrue(
            "CopyMoveRunner must compute full-stream SHA-256 on fileStaging before commit",
            copyMoveSrc.contains("FileInputStream(fileStaging).use { AtomicStaging.streamFingerprint(it) }")
        )
        val verifyIdx = copyMoveSrc.indexOf("val preCommitFingerprint")
        val commitIdx = copyMoveSrc.indexOf("AtomicStaging.commit(fileStaging, File(dest.path))")
        assertTrue(verifyIdx in 0 until commitIdx)

        val resumeSrc = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationResumeExecutor.kt"
        ).readText()
        val resumeVerifyIdx = resumeSrc.indexOf("stageAndVerifyResumedPlainCopy(")
        val resumeCommitIdx = resumeSrc.indexOf("AtomicStaging.commit(staging, dest")
        assertTrue(
            "resumePlainCopy must verify staged bytes before AtomicStaging.commit",
            resumeVerifyIdx in 0 until resumeCommitIdx
        )
        assertFalse(
            "resumePlainCopy must not wipe committed destination on post-commit mismatch",
            resumeSrc.contains("CryptoManager.secureWipeAndDeleteFile(file = dest")
        )
    }

    private class SimpleFavoritesDao : FavoritesDao {
        private val map = LinkedHashMap<String, Favorite>()
        override fun insert(favorite: Favorite) { map[favorite.fullPath] = favorite }
        override fun insertAll(favorites: List<Favorite>) { favorites.forEach(::insert) }
        override fun getAll(): List<Favorite> = map.values.toList()
        override fun getActive(): List<Favorite> = map.values.filter { it.state == ITEM_STATE_OK }
        override fun getEncryptedDormant(): List<Favorite> = map.values.filter { it.state != ITEM_STATE_OK }
        override fun getFavorite(path: String): Favorite? =
            map.entries.firstOrNull { it.key.equals(path, ignoreCase = true) }?.value
        override fun getValidFavoritePaths(): List<String> = getActive().map { it.fullPath }
        override fun isFavorite(path: String): Boolean = getFavorite(path) != null
        override fun updateFavorite(newFilename: String, newFullPath: String, newParentPath: String, oldPath: String) {
            val old = getFavorite(oldPath) ?: return
            map.keys.removeAll { it.equals(oldPath, ignoreCase = true) }
            map[newFullPath] = old.copy(filename = newFilename, fullPath = newFullPath, parentPath = newParentPath)
        }
        override fun updateFavoriteState(path: String, state: String) {
            val old = getFavorite(path) ?: return
            map[old.fullPath] = old.copy(state = state)
        }
        override fun restoreEncryptedFavorite(
            oldPath: String,
            newFilename: String,
            newFullPath: String,
            newParentPath: String
        ) {
            val old = getFavorite(oldPath) ?: return
            map.keys.removeAll { it.equals(oldPath, ignoreCase = true) }
            map[newFullPath] = old.copy(
                filename = newFilename,
                fullPath = newFullPath,
                parentPath = newParentPath,
                state = ITEM_STATE_OK
            )
        }
        override fun deleteFavoritePath(path: String) {
            map.keys.removeAll { it.equals(path, ignoreCase = true) }
        }
        override fun deleteFavoritesByPrefix(pathPrefix: String) {
            val prefix = pathPrefix.lowercase() + "/"
            map.keys.removeAll { it.lowercase().startsWith(prefix) }
        }
        override fun clearFavorites() = map.clear()
        override fun updateFavoritesByFolderPrefix(oldRoot: String, newRoot: String) = Unit
        override fun updateFavoriteParentsAtFolder(oldRoot: String, newRoot: String) = Unit
        override fun updateFavoriteParentsByFolderPrefix(oldRoot: String, newRoot: String) = Unit
        override fun updateFavoriteIdentity(
            path: String,
            mediaStoreId: Long,
            fileSize: Long,
            lastModified: Long,
            fingerprint: String,
            folderInode: Long,
            folderSignature: String,
            capturedAtSec: Long
        ) {
            val old = getFavorite(path) ?: return
            map[old.fullPath] = old.copy(
                mediaStoreId = if (mediaStoreId > 0) mediaStoreId else old.mediaStoreId,
                fileSize = fileSize,
                lastModified = lastModified,
                fingerprint = fingerprint,
                folderInode = if (folderInode > 0) folderInode else old.folderInode,
                folderSignature = folderSignature.ifEmpty { old.folderSignature },
                capturedAtSec = if (capturedAtSec > 0) capturedAtSec else old.capturedAtSec
            )
        }
    }

    private class SimplePendingOperationsDao : PendingOperationsDao {
        private val rows = ArrayList<PendingOperation>()
        private var nextId = 1L
        override fun all(): List<PendingOperation> = rows.map { it.copy() }
        override fun forOperation(operationId: String): List<PendingOperation> =
            rows.filter { it.operationId == operationId }.sortedBy { it.itemIndex }.map { it.copy() }
        override fun findItem(operationId: String, itemIndex: Int): PendingOperation? =
            rows.firstOrNull { it.operationId == operationId && it.itemIndex == itemIndex }?.copy()
        override fun operationIds(): List<String> = rows.map { it.operationId }.distinct()
        override fun activeItems(): List<PendingOperation> =
            rows.filter {
                it.state in setOf(
                    OperationJournal.STATE_PENDING,
                    OperationJournal.STATE_IN_FLIGHT,
                    OperationJournal.STATE_COPIED_UNVERIFIED,
                    OperationJournal.STATE_WAITING_FOR_SPACE
                )
            }.map { it.copy() }
        override fun resumableItems(): List<PendingOperation> =
            rows.filter {
                it.state !in setOf(
                    OperationJournal.STATE_SOURCE_DELETED,
                    OperationJournal.STATE_SKIPPED_CONFLICT,
                    OperationJournal.STATE_FAILED,
                    OperationJournal.STATE_SPACE_CHECK_FAILED
                )
            }.map { it.copy() }
        override fun upsert(item: PendingOperation) {
            val idx = rows.indexOfFirst { it.operationId == item.operationId && it.itemIndex == item.itemIndex }
            val copy = item.copy(id = if (item.id == 0L) nextId++ else item.id)
            if (idx >= 0) rows[idx] = copy else rows.add(copy)
        }
        override fun upsertAll(items: List<PendingOperation>) = items.forEach(::upsert)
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
        override fun deleteOperation(operationId: String) { rows.removeAll { it.operationId == operationId } }
        override fun clear() = rows.clear()
    }
}
