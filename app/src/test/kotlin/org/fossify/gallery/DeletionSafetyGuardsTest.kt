package org.fossify.gallery

import org.fossify.commons.helpers.NOMEDIA
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.SECRETS_DIR_NAME
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.cleanupEmptyEncryptedAlbumIfNeeded
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.encryptFolder
import org.fossify.gallery.helpers.operations.moveFileReplacingSafely
import org.fossify.gallery.helpers.setVaultRootLocation
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "SubfolderAlbum")!!
        testContext.config.addEncryptedFolder(album.absolutePath)

        val nested = File(album, NOMEDIA).apply { mkdirs() }
        val nestedDoc = File(nested, "keep.txt").apply { writeText("important") }

        assertFalse(CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, album))
        assertTrue(album.exists())
        assertTrue(nestedDoc.exists())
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
        assertFalse(folderDecrypt.contains("targetFolder.deleteRecursively()"))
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
    }

    private companion object {
        const val KEY_LENGTH_BYTES = 32
        const val SAMPLE_MEDIA_BYTES = 1024
    }
}
