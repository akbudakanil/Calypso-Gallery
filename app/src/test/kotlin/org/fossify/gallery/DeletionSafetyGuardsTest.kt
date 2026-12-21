package org.fossify.gallery

import org.fossify.commons.helpers.NOMEDIA
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.SECRETS_DIR_NAME
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.VAULT_DEFAULT_ALBUM_NAME
import org.fossify.gallery.helpers.cleanupEmptyEncryptedAlbumIfNeeded
import org.fossify.gallery.helpers.cleanupEmptyEncryptedParents
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.sweepEmptyEncryptedAlbums
import org.fossify.gallery.helpers.decryptFolder
import org.fossify.gallery.helpers.encryptFolder
import org.fossify.gallery.helpers.exportEncryptedVault
import org.fossify.gallery.helpers.isProtectedPlaintextAlbumFolder
import org.fossify.gallery.helpers.operations.AtomicStaging
import org.fossify.gallery.helpers.operations.copyFileAtomically
import org.fossify.gallery.helpers.operations.moveFileReplacingSafely
import org.fossify.gallery.helpers.operations.writeBytesAtomically
import org.fossify.gallery.helpers.setVaultRootLocation
import org.fossify.gallery.helpers.syncVaultFromExternalDirectory
import org.fossify.gallery.helpers.verifyFileIntegrity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.SecureRandom

class DeletionSafetyGuardsTest : VaultTestBase() {

    private fun locate(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    private fun initTestVault(dirName: String): File {
        val random = SecureRandom()
        val masterKey = ByteArray(KEY_LENGTH_BYTES).also { random.nextBytes(it) }
        val vaultRoot = File(tempRoot, "$dirName/$SECRETS_DIR_NAME").apply { mkdirs() }
        File(vaultRoot, VAULT_HEADER_FILE).writeBytes(
            "FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(KEY_LENGTH_BYTES)
        )
        setMasterKey(masterKey)
        CryptoManager.setVaultRootLocation(testContext, vaultRoot)
        return vaultRoot
    }

    @Test
    fun cleanupEmptyEncryptedAlbumIfNeeded_preservesAlbumWhenListFilesReturnsNull() {
        initTestVault("NullListVault")
        testContext.config.deleteEmptyFolders = true
        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "UnreadableAlbum")!!
        testContext.config.addEncryptedFolder(album.absolutePath)

        val unreadableRef = object : File(album.absolutePath) {
            override fun listFiles(): Array<File>? = null
        }

        assertFalse(CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, unreadableRef))
        assertTrue(album.exists())
    }

    @Test
    fun cleanupEmptyEncryptedAlbumIfNeeded_preservesAlbumWithSubfolderNamedLikeMetadata() {
        initTestVault("SubfolderMetaVault")
        testContext.config.deleteEmptyFolders = true
        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "SubfolderAlbum")!!
        testContext.config.addEncryptedFolder(album.absolutePath)

        val nested = File(album, NOMEDIA).apply { mkdirs() }
        val nestedDoc = File(nested, "keep.txt").apply { writeText("important") }

        assertFalse(CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, album))
        assertTrue(album.exists())
        assertTrue(nestedDoc.exists())
    }

    @Test
    fun cleanupEmptyEncryptedAlbumIfNeeded_respectsSettingAndOverride() {
        initTestVault("CleanupGateVault")

        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "GatedAlbum")!!
        testContext.config.deleteEmptyFolders = false
        assertFalse(
            "Meta-only album must survive when deleteEmptyFolders is off",
            CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, album)
        )
        assertTrue(album.exists())
        assertTrue(
            "Explicit override must delete even when the setting is off",
            CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, album, deleteEmptyOverride = true)
        )
        assertFalse(album.exists())

        val album2 = CryptoManager.createHiddenPhysicalAlbum(testContext, "GatedAlbum2")!!
        testContext.config.deleteEmptyFolders = true
        assertFalse(
            "Explicit override false must keep the album even when the setting is on",
            CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, album2, deleteEmptyOverride = false)
        )
        assertTrue(album2.exists())
        assertTrue(CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, album2))
        assertFalse(album2.exists())
    }

    @Test
    fun cleanupEmptyEncryptedParents_removesEmptiedAlbumOnlyWhenSettingOn() {
        initTestVault("ParentsCleanupVault")
        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "ParentsAlbum")!!
        val bin = encryptBytesForTest(album, "one.jpg", ByteArray(512) { 0x2A })
        bin.delete()

        testContext.config.deleteEmptyFolders = false
        CryptoManager.cleanupEmptyEncryptedParents(testContext, listOf(bin.absolutePath))
        assertTrue("Emptied album must stay while deleteEmptyFolders is off", album.exists())

        testContext.config.deleteEmptyFolders = true
        CryptoManager.cleanupEmptyEncryptedParents(testContext, listOf(bin.absolutePath))
        assertFalse("Emptied album must be removed once the setting is on", album.exists())
    }

    @Test
    fun sweepEmptyEncryptedAlbums_onlyDeletesMetaOnlyAlbumsWhenSettingOn() {
        initTestVault("SweepVault")
        testContext.config.deleteEmptyFolders = true

        val metaOnly = CryptoManager.createHiddenPhysicalAlbum(testContext, "SweepMetaOnly")!!
        val defaultAlbum = CryptoManager.createHiddenPhysicalAlbum(testContext, VAULT_DEFAULT_ALBUM_NAME)!!
        val withEmptyUserFile = CryptoManager.createHiddenPhysicalAlbum(testContext, "SweepUserFile")!!
        File(withEmptyUserFile, "notes.txt").apply { writeBytes(ByteArray(0)) }
        val withEmptySubdir = CryptoManager.createHiddenPhysicalAlbum(testContext, "SweepEmptySubdir")!!
        File(withEmptySubdir, "empty-dir").apply { mkdirs() }

        assertEquals(1, CryptoManager.sweepEmptyEncryptedAlbums(testContext))
        assertFalse("Meta-only album must be swept", metaOnly.exists())
        assertTrue("Default album must never be swept", defaultAlbum.exists())
        assertTrue("Empty non-exception file must block the sweep", withEmptyUserFile.exists())
        assertTrue(File(withEmptyUserFile, "notes.txt").exists())
        assertTrue("Empty subfolder must block the sweep", withEmptySubdir.exists())

        val keptWhenOff = CryptoManager.createHiddenPhysicalAlbum(testContext, "SweepKeptWhenOff")!!
        testContext.config.deleteEmptyFolders = false
        assertEquals(0, CryptoManager.sweepEmptyEncryptedAlbums(testContext))
        assertTrue("Sweep must be a no-op while deleteEmptyFolders is off", keptWhenOff.exists())
    }

    @Test
    fun decryptFolder_sourceAlbumCleanupRespectsSettingAndOverride() {
        initTestVault("DecryptGateVault")

        val plainA = File(tempRoot, "DecryptGateA").apply { mkdirs() }
        File(plainA, "a.jpg").apply { writeBytes(ByteArray(SAMPLE_MEDIA_BYTES) { 0x11 }) }
        testContext.config.deleteEmptyFolders = false
        val encA = File(CryptoManager.encryptFolder(testContext, plainA.absolutePath)!!)
        val outA = File(tempRoot, "DecryptGateA-out")
        assertNotNull(
            CryptoManager.decryptFolder(testContext, encA.absolutePath, targetFolderOverride = outA)
        )
        assertTrue(File(outA, "a.jpg").exists())
        assertTrue("Source album must stay when deleteEmptyFolders is off", encA.exists())

        val plainB = File(tempRoot, "DecryptGateB").apply { mkdirs() }
        File(plainB, "b.jpg").apply { writeBytes(ByteArray(SAMPLE_MEDIA_BYTES) { 0x22 }) }
        val encB = File(CryptoManager.encryptFolder(testContext, plainB.absolutePath)!!)
        val outB = File(tempRoot, "DecryptGateB-out")
        assertNotNull(
            CryptoManager.decryptFolder(
                testContext,
                encB.absolutePath,
                targetFolderOverride = outB,
                options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = true)
            )
        )
        assertFalse("Override true must remove the emptied source album", encB.exists())
    }

    @Test
    fun moveReplacingSafely_replacesTargetAtomicallyAndPreservesTargetOnFailure() {
        val dir = File(tempRoot, "move_replace_test").apply { mkdirs() }
        val existingTarget = File(dir, "photo.jpg").apply { writeBytes("original-target".toByteArray()) }
        val missingSource = File(dir, "does_not_exist.jpg")

        assertFalse(moveFileReplacingSafely(missingSource, existingTarget))
        assertTrue(existingTarget.exists())
        assertArrayEquals("original-target".toByteArray(), existingTarget.readBytes())

        assertTrue(moveFileReplacingSafely(existingTarget, existingTarget))
        assertTrue(existingTarget.exists())

        val validSource = File(dir, ".photo.jpg").apply { writeBytes("replacement-source".toByteArray()) }
        assertTrue(moveFileReplacingSafely(validSource, existingTarget))
        assertFalse(validSource.exists())
        assertTrue(existingTarget.exists())
        assertArrayEquals("replacement-source".toByteArray(), existingTarget.readBytes())
    }

    @Test
    fun emptyFolderCleanupDoesNotBypassProtectedGuardOrUseRecursiveDelete() {
        val deleteHelper = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/DeleteOperationHelper.kt"
        ).readText()
        assertFalse(
            "DeleteOperationHelper must not bypass cleanupEmptyPlaintextAlbumIfNeeded with allowDeleteFolder = true",
            deleteHelper.contains("deletePlainFileDirectlySync(folder.toFileDirItem(this), allowDeleteFolder = true)")
        )

        val deleteItemsFn = deleteHelper
            .substringAfter("fun BaseSimpleActivity.deleteMediaItemsWithProgress(")
            .substringBefore("fun BaseSimpleActivity.deleteFoldersWithProgress(")
        assertTrue(
            "Per-item delete must clean emptied encrypted parents from the actually deleted paths",
            deleteItemsFn.contains("CryptoManager.cleanupEmptyEncryptedParents(this, res.deletedPaths)")
        )

        val mediaActivity = locate(
            "src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt"
        ).readText()
        val mediaEmptyFn = mediaActivity.substringAfter("private fun deleteDirectoryIfEmpty()")
            .substringBefore("private fun getMedia()")
        assertTrue(mediaEmptyFn.contains("cleanupEmptyPlaintextAlbumIfNeeded"))
        assertFalse(mediaEmptyFn.contains("tryDeleteFileDirItem"))

        val viewPager = locate(
            "src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt"
        ).readText()
        val pagerEmptyFn = viewPager.substringAfter("private fun deleteDirectoryIfEmpty()")
            .substringBefore("private fun checkOrientation()")
        assertTrue(pagerEmptyFn.contains("cleanupEmptyPlaintextAlbumIfNeeded"))
        assertFalse(pagerEmptyFn.contains("tryDeleteFileDirItem"))

        val conflict = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerConflict.kt"
        ).readText()
        val cleanupEncFn = conflict.substringAfter("fun CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(")
        assertFalse(cleanupEncFn.contains("deleteRecursively()"))
        assertTrue(cleanupEncFn.contains("albumDir.listFiles() ?: return false"))

        val folderDecrypt = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFolderDecrypt.kt"
        ).readText()
        assertFalse(folderDecrypt.contains("deleteRecursively()"))
        assertFalse(folderDecrypt.contains("allowDeleteFolder = true"))

        val folderCrypto = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFolderCrypto.kt"
        ).readText()
        assertFalse(folderCrypto.contains("deleteRecursively()"))
        assertFalse(folderCrypto.contains("tryFastDocumentDelete(folder.absolutePath, true)"))
    }

    @Test
    fun conflictOverwritePathsDoNotPreDeleteExactTargetBeforeMoveOrCommit() {
        val transferActions = locate(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityTransferActions.kt"
        ).readText()
        val vaultDecrypt = locate(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityVaultDecrypt.kt"
        ).readText()
        val mediaAdapter = locate(
            "src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt"
        ).readText()

        assertFalse(transferActions.contains("exactTarget.delete()"))
        assertFalse(vaultDecrypt.contains("exactTarget.delete()"))
        assertFalse(mediaAdapter.contains("exactTarget.delete()"))
    }

    @Test
    fun encryptFolder_preservesSubfoldersNonMediaAndRespectsDeleteEmptyOption() {
        initTestVault("EncryptPreserveVault")

        val mixedFolder = File(tempRoot, "MixedAlbum").apply { mkdirs() }
        val mediaFile = File(mixedFolder, "photo.jpg").apply { writeBytes(ByteArray(SAMPLE_MEDIA_BYTES) { 0x5A }) }
        val nonMediaDoc = File(mixedFolder, "notes.pdf").apply { writeText("keep-this-document") }
        val nestedDir = File(mixedFolder, "SubAlbum").apply { mkdirs() }
        val nestedFile = File(nestedDir, "nested.txt").apply { writeText("keep-this-nested-file") }

        val encryptedMixedPath = CryptoManager.encryptFolder(
            context = testContext,
            folderPath = mixedFolder.absolutePath,
            options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = true)
        )
        assertNotNull(encryptedMixedPath)
        assertFalse("Encrypted media source should be wiped", mediaFile.exists())
        assertTrue("Folder with remaining non-media/subfolder must not be deleted", mixedFolder.exists())
        assertTrue("Non-media file must stay untouched", nonMediaDoc.exists())
        assertTrue("Nested subfolder must stay untouched", nestedDir.exists())
        assertTrue("Nested file inside subfolder must stay untouched", nestedFile.exists())

        val mediaOnlyFolder = File(tempRoot, "MediaOnlyAlbum").apply { mkdirs() }
        val onlyPhoto = File(mediaOnlyFolder, "only.jpg").apply {
            writeBytes(ByteArray(SAMPLE_MEDIA_BYTES) { 0x3C })
        }

        val encryptedOnlyPath = CryptoManager.encryptFolder(
            context = testContext,
            folderPath = mediaOnlyFolder.absolutePath,
            options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = false)
        )
        assertNotNull(encryptedOnlyPath)
        assertFalse("Encrypted media source should be wiped", onlyPhoto.exists())
        assertTrue("Empty source folder must be kept when deleteEmptySourceFolder is false", mediaOnlyFolder.exists())
    }

    @Test
    fun editAndExtraOutputPathsPreferTruncatingWriteMode() {
        val editActivity = locate(
            "src/main/kotlin/org/fossify/gallery/activities/EditActivity.kt"
        ).readText()
        val saveContentFn = editActivity.substringAfter("private fun saveBitmapToContentUri(")
            .substringBefore("private fun editWith()")
        assertTrue(saveContentFn.contains("""contentResolver.openOutputStream(uri, "wt")"""))
        assertFalse(
            "EditActivity must not fall back to non-truncating openOutputStream(uri)",
            saveContentFn.contains("openOutputStream(uri)")
        )

        val mainActivity = locate(
            "src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt"
        ).readText()
        val fillExtraFn = mainActivity.substringAfter("private fun fillExtraOutput(")
            .substringBefore("private fun fillPickedPaths(")
        assertTrue(fillExtraFn.contains("""contentResolver.openOutputStream(output, "wt")"""))

        val settingsActivity = locate(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivity.kt"
        ).readText()
        assertTrue(settingsActivity.contains("openTruncatingExportStream(resultData.data!!)"))

        val keyfileGen = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/vault/VaultKeyfileGenerator.kt"
        ).readText()
        assertTrue(keyfileGen.contains("out.channel.truncate(xmlBytes.size.toLong())"))
        assertTrue(keyfileGen.contains("openTruncatingOrWriteDescriptor(resolver, uri)"))
    }

    @Test
    fun encryptAndDecryptFolder_preserveSubfoldersNamedLikeMetadata() {
        initTestVault("MetaNamedSubfolderVault")

        val plainAlbum = File(tempRoot, "NoMediaDirAlbum").apply { mkdirs() }
        val photo = File(plainAlbum, "shot.jpg").apply {
            writeBytes(ByteArray(SAMPLE_MEDIA_BYTES) { 0x42 })
        }
        val noMediaSubdir = File(plainAlbum, NOMEDIA).apply { mkdirs() }
        val hiddenNote = File(noMediaSubdir, "keep.txt").apply { writeText("do-not-delete") }

        val encAlbumPath = CryptoManager.encryptFolder(
            context = testContext,
            folderPath = plainAlbum.absolutePath,
            options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = true)
        )
        assertNotNull(encAlbumPath)
        assertFalse(photo.exists())
        assertTrue("Source folder with .nomedia directory must be preserved", plainAlbum.exists())
        assertTrue("Subdirectory named .nomedia must be preserved", noMediaSubdir.exists())
        assertTrue("File inside .nomedia subdirectory must be preserved", hiddenNote.exists())

        val encAlbum = File(encAlbumPath!!)
        File(encAlbum, NOMEDIA).delete()
        val vaultNested = File(encAlbum, NOMEDIA).apply { mkdirs() }
        val vaultNestedFile = File(vaultNested, "extra.dat").apply { writeText("preserve-in-vault") }
        val decryptDest = File(tempRoot, "DecryptedOutAlbum")

        val decryptedPath = CryptoManager.decryptFolder(
            context = testContext,
            folderPath = encAlbum.absolutePath,
            targetFolderOverride = decryptDest
        )
        assertNotNull(decryptedPath)
        assertTrue(File(decryptDest, "shot.jpg").exists())
        assertTrue("Encrypted folder with unexpected subdirectory must not be wiped", encAlbum.exists())
        assertTrue(vaultNestedFile.exists())
    }

    @Test
    fun directoryMoveAndSdk30DeferredDeleteRespectEmptyFolderAndDbOrdering() {
        val dirAdapter = locate(
            "src/main/kotlin/org/fossify/gallery/adapters/DirectoryAdapter.kt"
        ).readText()
        val copyMoveFn = dirAdapter.substringAfter("private fun copyMoveTo(\n        validPaths")
            .substringBefore("private fun tryCreateShortcut()")
        assertTrue(
            "Album move in DirectoryAdapter must respect config.deleteEmptyFolders (forceIfEmpty = false)",
            copyMoveFn.contains("activity.cleanupEmptyPlaintextAlbumIfNeeded(dir, forceIfEmpty = false)")
        )
        assertFalse(copyMoveFn.contains("cleanupEmptyPlaintextAlbumIfNeeded(dir, forceIfEmpty = true)"))

        val vaultEncrypt = locate(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityVaultEncrypt.kt"
        ).readText()
        assertTrue(vaultEncrypt.contains("cleanupEmptyPlaintextAlbumIfNeeded(it, forceIfEmpty = false)"))

        val mediaAdapter = locate(
            "src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt"
        ).readText()
        assertTrue(
            mediaAdapter.contains(
                "CryptoManager.cleanupEmptyEncryptedParents(activity, selectedMedia.map { it.path })"
            )
        )

        val copyMoveRunner = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/CopyMoveRunner.kt"
        ).readText()
        val copyFileTail = copyMoveRunner
            .substringAfter("finalizeCopiedFile(dest, capturedLastModified, capturedDateTaken)")
            .substringBefore("private fun finalizeCopiedFile(")
        assertTrue(
            "CopyMoveRunner must update DB and cleanup empty folder only when deleteSourceFile succeeds immediately",
            copyFileTail.contains("if (deleteSourceFile(source, dest.path, itemContext))")
        )
    }

    @Test
    fun protectedPlaintextAlbumFolder_protectsExternalSdOtgAndTopLevelMediaRoots() {
        val internalRoot = File(tempRoot, "sim_internal").apply { mkdirs() }
        val sdRoot = File(tempRoot, "storage/ABCD-1234").apply { mkdirs() }
        val otgRoot = File(tempRoot, "storage/USB-9999").apply { mkdirs() }
        val internalAppFiles = File(internalRoot, "Android/data/com.calypso.gallery/files").apply { mkdirs() }
        val sdAppFiles = File(sdRoot, "Android/data/com.calypso.gallery/files").apply { mkdirs() }

        val sdContext = FakeVaultContext(tempRoot, arrayOf(internalAppFiles, sdAppFiles))
        sdContext.config.OTGPath = otgRoot.absolutePath

        val sdDcim = File(sdRoot, "DCIM").apply { mkdirs() }
        val sdPictures = File(sdRoot, "Pictures").apply { mkdirs() }
        val sdUserAlbum = File(sdDcim, "CameraTrip").apply { mkdirs() }
        val otgMovies = File(otgRoot, "Movies").apply { mkdirs() }
        val otgUserAlbum = File(otgMovies, "Clips").apply { mkdirs() }

        assertTrue(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, sdRoot))
        assertTrue(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, otgRoot))
        assertTrue(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, sdDcim))
        assertTrue(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, sdPictures))
        assertTrue(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, otgMovies))
        assertFalse(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, sdUserAlbum))
        assertFalse(CryptoManager.isProtectedPlaintextAlbumFolder(sdContext, otgUserAlbum))
    }

    @Test
    fun atomicStagingHelpers_preserveExistingTargetAndCleanStagingOnDisconnectOrFailure() {
        val sdDir = File(tempRoot, "sd_atomic_target").apply { mkdirs() }
        val targetManifest = File(sdDir, "pending_sync").apply {
            writeText("Album1/keep_existing.bin\n", Charsets.UTF_8)
        }
        assertTrue(
            writeBytesAtomically(
                targetManifest,
                "Album2/updated.bin\n".toByteArray(Charsets.UTF_8)
            )
        )
        assertEquals("Album2/updated.bin\n", targetManifest.readText(Charsets.UTF_8))
        assertTrue(sdDir.listFiles().orEmpty().none { AtomicStaging.isStagingFile(it.name) })

        val existingPhoto = File(sdDir, "target.jpg").apply {
            writeBytes("intact-sd-photo".toByteArray(Charsets.UTF_8))
        }
        val missingSource = File(tempRoot, "unmounted_sd/missing.jpg")
        assertFalse(copyFileAtomically(missingSource, existingPhoto))
        assertArrayEquals(
            "intact-sd-photo".toByteArray(Charsets.UTF_8),
            existingPhoto.readBytes()
        )
        assertTrue(sdDir.listFiles().orEmpty().none { AtomicStaging.isStagingFile(it.name) })

        val validSource = File(tempRoot, "internal_src/fresh.jpg").apply {
            parentFile?.mkdirs()
            writeBytes("fresh-verified-photo".toByteArray(Charsets.UTF_8))
        }
        assertTrue(copyFileAtomically(validSource, existingPhoto))
        assertArrayEquals(
            "fresh-verified-photo".toByteArray(Charsets.UTF_8),
            existingPhoto.readBytes()
        )
        assertTrue(sdDir.listFiles().orEmpty().none { AtomicStaging.isStagingFile(it.name) })
    }

    @Test
    fun externalManifestSyncAndExport_preserveDataIntegrityOnSimulatedSdCardDisconnect() {
        val phoneVault = initTestVault("PhoneSyncTargetVault")

        val sdStaging = File(tempRoot, "sd_card_cli_bridge").apply { mkdirs() }
        val sdAlbum = File(sdStaging, "TripAlbum").apply { mkdirs() }
        val validBin1 = encryptBytesForTest(sdAlbum, "img1.jpg", "sd-payload-1".toByteArray())
        val validBin2Payload = "sd-payload-2".toByteArray()
        val missingBinName = "ab12cd34ef567890.bin"

        val pendingManifest = File(sdStaging, "pending_sync")
        pendingManifest.writeText(
            "TripAlbum/${validBin1.name}\nTripAlbum/$missingBinName\n",
            Charsets.UTF_8
        )

        // 1. Simulated sudden SD card unmount (directory listing returns null): manifest must NOT be deleted.
        val unmountedDir = object : File(sdStaging.absolutePath) {
            override fun listFiles(): Array<File>? = null
        }
        assertNull(CryptoManager.syncVaultFromExternalDirectory(testContext, unmountedDir))
        assertTrue("Manifest must survive volume disconnect", pendingManifest.exists())
        assertTrue(pendingManifest.readText(Charsets.UTF_8).contains(validBin1.name))

        // 2. Partial transfer / mid-copy disconnect where second .bin is missing:
        //    first .bin imports, failedCount == 1, and pending_sync retains ONLY the failed entry atomically.
        val partialSync = CryptoManager.syncVaultFromExternalDirectory(testContext, sdStaging)
        assertNotNull(partialSync)
        assertEquals(1, partialSync!!.copiedCount)
        assertEquals(1, partialSync.failedCount)
        assertTrue("Manifest must remain for unimported entry", pendingManifest.exists())
        assertEquals("TripAlbum/$missingBinName\n", pendingManifest.readText(Charsets.UTF_8))

        // 3. Once the SD card / drive reconnects with the intact second .bin, retry completes and clears manifest.
        val validBin2 = encryptBytesForTest(sdAlbum, "img2.jpg", validBin2Payload)
        assertTrue(validBin2.renameTo(File(sdAlbum, missingBinName)))
        val recoverySync = CryptoManager.syncVaultFromExternalDirectory(testContext, sdStaging)
        assertNotNull(recoverySync)
        assertEquals(1, recoverySync!!.copiedCount)
        assertEquals(0, recoverySync.failedCount)
        assertFalse("Manifest should be deleted only after all entries succeed", pendingManifest.exists())

        // 4. Vault export to external SD card uses atomic staging and produces verified containers with no leftovers.
        val sdExportTarget = File(tempRoot, "sd_card_backup").apply { mkdirs() }
        val exportRes = CryptoManager.exportEncryptedVault(
            context = testContext,
            targetDir = sdExportTarget,
            onlyVaultHeader = false
        )
        assertNotNull(exportRes)
        assertEquals(0, exportRes!!.failedFilesCount)
        assertTrue(exportRes.exportedFilesCount >= 2)
        val exportedBins = exportRes.exportDirectory.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".bin") }
            .toList()
        assertEquals(2, exportedBins.size)
        assertTrue(exportedBins.all { CryptoManager.verifyFileIntegrity(it) })
        assertTrue(
            exportRes.exportDirectory.walkTopDown().none { AtomicStaging.isStagingFile(it.name) }
        )
        assertTrue(phoneVault.exists())
    }

    @Test
    fun copyToRecycleBinAtomically_preservesExistingTargetOnShortWriteAndReplacesSafely() {
        val binDir = File(tempRoot, "bin_atomic_replace").apply { mkdirs() }
        val existingBin = File(binDir, "item.jpg").apply {
            writeBytes("existing-intact-bin".toByteArray(Charsets.UTF_8))
        }

        val failed = org.fossify.gallery.helpers.DeleteOperationEngine.copyToRecycleBinAtomically(
            expectedSize = 100L,
            lastModified = 0L,
            destFile = existingBin,
            keepLastModified = false,
            openInput = { "short".toByteArray(Charsets.UTF_8).inputStream() }
        )
        assertFalse(failed)
        assertArrayEquals(
            "existing-intact-bin".toByteArray(Charsets.UTF_8),
            existingBin.readBytes()
        )
        assertTrue(binDir.listFiles().orEmpty().none { it.name.contains(".tmp_") })

        val fresh = "fresh-complete-bin".toByteArray(Charsets.UTF_8)
        val replaced = org.fossify.gallery.helpers.DeleteOperationEngine.copyToRecycleBinAtomically(
            expectedSize = fresh.size.toLong(),
            lastModified = 0L,
            destFile = existingBin,
            keepLastModified = false,
            openInput = { fresh.inputStream() }
        )
        assertTrue(replaced)
        assertArrayEquals(fresh, existingBin.readBytes())
        assertTrue(binDir.listFiles().orEmpty().none { it.name.contains(".tmp_") })
    }

    @Test
    fun externalStorageSafetyInvariants_noUnsafeRestoreFallbackAndVerifyBeforeCommit() {
        val recycleBinSrc = locate("src/main/kotlin/org/fossify/gallery/extensions/ActivityRecycleBin.kt").readText()
        assertFalse(
            "Recycle-bin restore must not delete destination before staging rename",
            recycleBinSrc.contains("File(destination).delete()")
        )
        assertFalse(
            "Recycle-bin restore must not fall back to direct copy from staging to final destination",
            recycleBinSrc.contains("copyRecycleFileToDestination(staging.absolutePath, destination")
        )
        assertTrue(
            "Recycle-bin restore must fsync FileOutputStream before commit",
            recycleBinSrc.contains("out.fd.sync()")
        )

        val copyMoveSrc = locate("src/main/kotlin/org/fossify/gallery/helpers/CopyMoveRunner.kt").readText()
        val verifyIdx = copyMoveSrc.indexOf("val preCommitFingerprint")
        val commitIdx = copyMoveSrc.indexOf("AtomicStaging.commit(fileStaging, File(dest.path))")
        assertTrue("CopyMoveRunner must verify staging fingerprint before commit", verifyIdx in 0 until commitIdx)

        val resumeSrc = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationResumeExecutor.kt"
        ).readText()
        assertFalse(
            "Resume must not treat null directory listing (unmounted SD card) as empty",
            resumeSrc.contains("source.list().isNullOrEmpty()")
        )
    }

    private companion object {
        const val KEY_LENGTH_BYTES = 32
        const val SAMPLE_MEDIA_BYTES = 1024
    }
}
