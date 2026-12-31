package org.fossify.gallery

import org.fossify.commons.helpers.NOMEDIA
import org.fossify.gallery.dialogs.deleteSkippedCryptoSourcesBlocking
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.DeleteOperationEngine
import org.fossify.gallery.helpers.HiddenFoldersPolicy
import org.fossify.gallery.helpers.RECYCLE_BIN
import org.fossify.gallery.helpers.SECRETS_DIR_NAME
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.canDeleteSafDocument
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.decryptFolder
import org.fossify.gallery.helpers.previewEncryptAlbumConflicts
import org.fossify.gallery.helpers.setVaultRootLocation
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.SecureRandom

private const val KEY_BYTES = 32
private const val SAMPLE_PAYLOAD_BYTES = 512

class AlbumDeletionAndConflictSafetyTest : VaultTestBase() {

    private fun locate(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    private fun initTestVault(dirName: String): File {
        val random = SecureRandom()
        val masterKey = ByteArray(KEY_BYTES).also { random.nextBytes(it) }
        val vaultRoot = File(tempRoot, "$dirName/$SECRETS_DIR_NAME").apply { mkdirs() }
        File(vaultRoot, VAULT_HEADER_FILE).writeBytes(
            "FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(KEY_BYTES)
        )
        setMasterKey(masterKey)
        CryptoManager.setVaultRootLocation(testContext, vaultRoot)
        return vaultRoot
    }

    @Test
    fun canDeleteSafDocument_blocksDirectoriesUnlessAllowDeleteFolderIsTrue() {
        assertFalse(canDeleteSafDocument(isDirectory = true, allowDeleteFolder = false))
        assertTrue(canDeleteSafDocument(isDirectory = false, allowDeleteFolder = false))
        assertTrue(canDeleteSafDocument(isDirectory = true, allowDeleteFolder = true))
        assertTrue(canDeleteSafDocument(isDirectory = false, allowDeleteFolder = true))

        val plainDeleteSrc = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/PlainDeleteExecutor.kt"
        ).readText()
        assertTrue(plainDeleteSrc.contains("canDeleteSafDocument(isDirTarget || doc?.isDirectory == true"))
        assertTrue(plainDeleteSrc.contains("canDeleteSafDocument(doc?.isDirectory == true, allowDeleteFolder)"))

        val mainActivitySrc = locate(
            "src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt"
        ).readText()
        val removeTempFn = mainActivitySrc
            .substringAfter("private fun removeTempFolder()")
            .substringBefore("private fun checkOTGPath()")
        assertTrue(removeTempFn.contains("cleanupEmptyPlaintextAlbumIfNeeded(newFolder, forceIfEmpty = true)"))
        assertFalse(removeTempFn.contains("tryDeleteFileDirItem"))
    }

    @Test
    fun resolveUniqueRecycleBinDest_preservesPreExistingBinCopyAndRecoversOriginalPath() {
        val binRoot = File(tempRoot, "recycle_bin_root").apply { mkdirs() }
        val origPath = "/storage/emulated/0/DCIM/Camera/IMG_001.jpg"

        val firstDest = DeleteOperationEngine.resolveUniqueRecycleBinDest(binRoot, origPath)
        firstDest.parentFile?.mkdirs()
        firstDest.writeText("first-recycled-version")

        val secondDest = DeleteOperationEngine.resolveUniqueRecycleBinDest(binRoot, origPath)
        secondDest.writeText("second-recycled-version")

        val reserved = HashSet<String>()
        val thirdDest = DeleteOperationEngine.resolveUniqueRecycleBinDest(binRoot, origPath, reserved)
        val fourthDest = DeleteOperationEngine.resolveUniqueRecycleBinDest(binRoot, origPath, reserved)

        assertEquals("IMG_001.jpg", firstDest.name)
        assertEquals("IMG_001.__bin_1__.jpg", secondDest.name)
        assertEquals("IMG_001.__bin_2__.jpg", thirdDest.name)
        assertEquals("IMG_001.__bin_3__.jpg", fourthDest.name)
        assertEquals("first-recycled-version", firstDest.readText())
        assertEquals("second-recycled-version", secondDest.readText())

        assertEquals(
            origPath,
            DeleteOperationEngine.resolveOriginalPathFromRecycleBin(
                secondDest.absolutePath.replace('\\', '/'),
                binRoot.absolutePath.replace('\\', '/')
            )
        )
        assertEquals(
            origPath,
            DeleteOperationEngine.originalPathFromRecycleBinDbKey(
                "$RECYCLE_BIN/storage/emulated/0/DCIM/Camera/IMG_001.__bin_2__.jpg",
                RECYCLE_BIN
            )
        )
        assertEquals(
            "/storage/emulated/0/Docs/README",
            DeleteOperationEngine.stripRecycleBinCollisionSuffix("/storage/emulated/0/Docs/README.__bin_4__")
        )
        assertEquals(
            "/storage/emulated/0/Docs/archive.tar.gz",
            DeleteOperationEngine.stripRecycleBinCollisionSuffix("/storage/emulated/0/Docs/archive.tar.__bin_2__.gz")
        )
    }

    @Test
    fun reconcileRecycleBinState_handlesCollisionSuffixedOrphansWithoutTouchingFirstCopy() {
        val binRoot = File(tempRoot, "reconcile_bin_root").apply { mkdirs() }
        val firstOrig = "/storage/emulated/0/DCIM/photo.jpg"
        val firstBin = File(binRoot, "storage/emulated/0/DCIM/photo.jpg").apply {
            parentFile?.mkdirs()
            writeText("first-copy")
        }
        val dupCollisionBin = File(binRoot, "storage/emulated/0/DCIM/photo.__bin_1__.jpg").apply {
            writeText("aborted-second-copy")
        }
        val orphanCollisionBin = File(binRoot, "storage/emulated/0/DCIM/other.__bin_1__.jpg").apply {
            writeText("orphan-second-copy")
        }

        val adopted = ArrayList<Pair<String, String>>()
        val result = DeleteOperationEngine.reconcileRecycleBinState(
            recycleBinRoot = binRoot,
            registeredDeletedOrigPaths = setOf(firstOrig),
            doesOriginalExist = { origPath -> origPath == firstOrig },
            adoptMissingDbEntry = { binRelPath, file -> adopted.add(binRelPath to file.absolutePath) }
        )

        assertEquals(1, result.orphanBinCopiesRolledBack)
        assertEquals(1, result.orphanedDeletesAdopted)
        assertTrue("First registered bin copy must remain intact", firstBin.exists())
        assertEquals("first-copy", firstBin.readText())
        assertFalse("Uncommitted duplicate bin copy must be rolled back", dupCollisionBin.exists())
        assertTrue("Orphan deleted bin copy must be preserved and adopted", orphanCollisionBin.exists())
        assertEquals(
            listOf("/storage/emulated/0/DCIM/other.__bin_1__.jpg" to orphanCollisionBin.absolutePath),
            adopted
        )
    }

    @Test
    fun deleteSkippedCryptoSourcesBlocking_keepsNonIdenticalUserSkippedUnlessExplicitlyAllowed() {
        initTestVault("SkippedGuardVault")
        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "SkippedAlbum")!!
        val vaultBytes = ByteArray(SAMPLE_PAYLOAD_BYTES) { 0x33 }
        val differentBytes = ByteArray(SAMPLE_PAYLOAD_BYTES) { 0x77 }
        val encTarget = encryptBytesForTest(album, "shot.jpg", vaultBytes)

        val plainDir = File(tempRoot, "PlainSkipped").apply { mkdirs() }
        val userSkippedNonIdentical = File(plainDir, "shot.jpg").apply { writeBytes(differentBytes) }
        val verifiedIdentical = File(plainDir, "dup.jpg").apply { writeBytes(vaultBytes) }

        val deletedAuto = deleteSkippedCryptoSourcesBlocking(
            context = testContext,
            skippedFiles = listOf(userSkippedNonIdentical, verifiedIdentical),
            identicalTargetMap = mapOf(verifiedIdentical.absolutePath to encTarget)
        )
        assertEquals("Only verified identical copy may be deleted by default", 1, deletedAuto)
        assertFalse("Verified identical source should be deleted", verifiedIdentical.exists())
        assertTrue("Non-identical user-skipped source must remain intact", userSkippedNonIdentical.isFile)
        assertArrayEquals(differentBytes, userSkippedNonIdentical.readBytes())

        val deletedExplicit = deleteSkippedCryptoSourcesBlocking(
            context = testContext,
            skippedFiles = listOf(userSkippedNonIdentical),
            identicalTargetMap = emptyMap(),
            allowUnverifiedNonIdentical = true
        )
        assertEquals(1, deletedExplicit)
        assertFalse(userSkippedNonIdentical.exists())
    }

    @Test
    fun previewEncryptAlbumConflicts_detectsIntraBatchDuplicateAlbumNames() {
        initTestVault("BatchConflictVault")
        val firstVacation = File(tempRoot, "DCIM/Vacation").apply { mkdirs() }
        val secondVacation = File(tempRoot, "Pictures/Vacation").apply { mkdirs() }
        val uniqueAlbum = File(tempRoot, "Pictures/UniqueTrip").apply { mkdirs() }

        val conflicts = CryptoManager.previewEncryptAlbumConflicts(
            testContext,
            listOf(firstVacation.absolutePath, uniqueAlbum.absolutePath, secondVacation.absolutePath)
        )

        assertEquals(1, conflicts.size)
        assertEquals("Vacation", conflicts.single().existingName)
        assertEquals("Vacation(1)", conflicts.single().renamedPreview)
    }

    @Test
    fun decryptFolder_mergeIntoExistingVisibleAlbumDoesNotCreateNoMedia() {
        initTestVault("NoMediaMergeVault")
        val encAlbum = CryptoManager.createHiddenPhysicalAlbum(testContext, "HiddenAlbum")!!
        File(encAlbum, NOMEDIA).createNewFile()
        encryptBytesForTest(encAlbum, "secret.jpg", ByteArray(SAMPLE_PAYLOAD_BYTES) { 0x4A })

        val existingVisibleTarget = File(tempRoot, "ExistingVisible").apply { mkdirs() }
        File(existingVisibleTarget, "existing.jpg").writeBytes(ByteArray(SAMPLE_PAYLOAD_BYTES) { 0x1B })

        val mergedOut = CryptoManager.decryptFolder(
            context = testContext,
            folderPath = encAlbum.absolutePath,
            targetFolderOverride = existingVisibleTarget,
            options = CryptoManager.AlbumCryptoOptions(
                resolution = CryptoManager.AlbumConflictResolution.MERGE,
                deleteEmptySourceFolder = false
            )
        )
        assertNotNull(mergedOut)
        assertTrue(File(existingVisibleTarget, "secret.jpg").exists())
        assertFalse(
            "Merging into an existing visible album must not plant .nomedia",
            File(existingVisibleTarget, NOMEDIA).exists()
        )

        val encAlbum2 = CryptoManager.createHiddenPhysicalAlbum(testContext, "HiddenAlbumNew")!!
        File(encAlbum2, NOMEDIA).createNewFile()
        encryptBytesForTest(encAlbum2, "hidden.jpg", ByteArray(SAMPLE_PAYLOAD_BYTES) { 0x5C })
        val freshTarget = File(tempRoot, "FreshDecryptedTarget")

        val freshOut = CryptoManager.decryptFolder(
            context = testContext,
            folderPath = encAlbum2.absolutePath,
            targetFolderOverride = freshTarget
        )
        assertNotNull(freshOut)
        assertTrue(File(freshTarget, "hidden.jpg").exists())
        assertTrue("Freshly created decrypted hidden album should keep .nomedia", File(freshTarget, NOMEDIA).exists())
    }

    @Test
    fun hiddenFoldersPolicy_blocksExternalSdAndOtgAndroidDataAndObbSubpaths() {
        val internal = "/storage/emulated/0"
        assertTrue(HiddenFoldersPolicy.isAndroidRestrictedSubpath("/storage/emulated/0/Android/data/com.a", internal))
        assertTrue(HiddenFoldersPolicy.isAndroidRestrictedSubpath("/storage/ABCD-1234/Android/data/com.a", internal))
        assertTrue(HiddenFoldersPolicy.isAndroidRestrictedSubpath("/storage/ABCD-1234/Android/obb", internal))
        assertTrue(HiddenFoldersPolicy.isAndroidRestrictedSubpath("/mnt/media_rw/USB-1/Android/data/com.a", internal))
        assertFalse(HiddenFoldersPolicy.isAndroidRestrictedSubpath("/storage/ABCD-1234/Android/media/com.a", internal))
        assertFalse(HiddenFoldersPolicy.isAndroidRestrictedSubpath("/storage/ABCD-1234/DCIM/Camera", internal))
    }

    @Test
    fun daoPrefixQueries_enforceDirectorySeparatorBoundary() {
        val mediumDao = locate("src/main/kotlin/org/fossify/gallery/interfaces/MediumDao.kt").readText()
        val directoryDao = locate("src/main/kotlin/org/fossify/gallery/interfaces/DirectoryDao.kt").readText()
        assertFalse(mediumDao.contains("LIKE :pathPrefix || '%'"))
        assertFalse(directoryDao.contains("LIKE :pathPrefix || '%'"))
        assertTrue(mediumDao.contains("RTRIM(:pathPrefix, '/') || '/'"))
        assertTrue(directoryDao.contains("RTRIM(:pathPrefix, '/') || '/'"))
    }
}
