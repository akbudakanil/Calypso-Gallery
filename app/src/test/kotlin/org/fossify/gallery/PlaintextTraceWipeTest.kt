package org.fossify.gallery

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.pm.PackageManager
import com.google.gson.Gson
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.ENCRYPTED_BIN_EXT
import org.fossify.gallery.helpers.InPlaceMetadataSanitizer
import org.fossify.gallery.helpers.SECRETS_DIR_NAME
import org.fossify.gallery.helpers.ShareMetadataSanitizer
import org.fossify.gallery.helpers.TEMP_FOLDER_NAME
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.MediaStoreTracePurge
import org.fossify.gallery.helpers.clearAppImageCaches
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.decryptFolder
import org.fossify.gallery.helpers.encryptFileToDirectory
import org.fossify.gallery.helpers.encryptFolder
import org.fossify.gallery.helpers.media.IsolatedMetadataCache
import org.fossify.gallery.helpers.renameEncryptedFile
import org.fossify.gallery.helpers.setVaultRootLocation
import org.fossify.gallery.helpers.vault.VaultContainerWriter
import org.fossify.gallery.models.AlbumCover
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.security.SecureRandom

@Suppress("MagicNumber")
class PlaintextTraceWipeTest : VaultTestBase() {

    private class FullCacheFakeContext(
        private val root: File
    ) : ContextWrapper(null) {
        private val prefs = InMemorySharedPreferences()

        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs

        override fun getFilesDir(): File = File(root, "app_files").apply { mkdirs() }

        override fun getCacheDir(): File = File(root, "app_cache").apply { mkdirs() }

        override fun getExternalCacheDir(): File = File(root, "ext_cache").apply { mkdirs() }

        override fun getExternalFilesDir(type: String?): File =
            File(root, "ext_files").apply { mkdirs() }

        override fun getExternalFilesDirs(type: String?): Array<File?> =
            arrayOf(getExternalFilesDir(type))

        override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
            PackageManager.PERMISSION_GRANTED

        override fun getPackageName(): String = "org.fossify.gallery.debug"
    }

    private fun locateRepoFile(relPath: String): File {
        val fromModule = File(relPath.removePrefix("app/"))
        if (fromModule.exists()) return fromModule
        val fromRoot = File(relPath)
        assertTrue("Missing repo file $relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun clearAppImageCachesAndSanitizerClearTempOverwriteBeforeUnlinkAcrossAllDirs() {
        val ctx = FullCacheFakeContext(tempRoot)
        val secretPayload = "PLAINTEXT_WEBP_THUMB_SECRET_".repeat(64).toByteArray(Charsets.UTF_8)

        val candidateFiles = listOf(
            File(File(ctx.cacheDir, "image_manager_disk_cache"), "thumb_01.0"),
            File(File(ctx.cacheDir, "picasso-cache"), "picasso_01.0"),
            File(File(ctx.cacheDir, "glide"), "glide_01.0"),
            File(File(ctx.cacheDir, TEMP_FOLDER_NAME), "temp_edit.png"),
            File(File(ctx.cacheDir, ShareMetadataSanitizer.SHARE_TEMP_DIR), "share_01.jpg"),
            File(File(ctx.cacheDir, InPlaceMetadataSanitizer.STAGING_DIR_NAME), "stage_01.jpg"),
            File(ctx.externalCacheDir, "ext_thumb_01.0"),
            File(File(ctx.getExternalFilesDir(null), ShareMetadataSanitizer.SHARE_TEMP_DIR), "ext_share_01.jpg")
        )
        candidateFiles.forEach { file ->
            file.parentFile?.mkdirs()
            file.writeBytes(secretPayload)
        }

        val glideThumb = candidateFiles.first()
        Files.newByteChannel(glideThumb.toPath(), StandardOpenOption.READ).use { channel ->
            assertEquals(secretPayload.size.toLong(), channel.size())
            CryptoManager.clearAppImageCaches(ctx)
            // Plain unlink without secureWipeFileInternal leaves the open inode at full length;
            // secureWipeFileInternal overwrites with SecureRandom + fsync + truncate(0L) first.
            assertEquals(0L, channel.size())
        }

        candidateFiles.forEach { file ->
            assertFalse("Expected cache trace to be wiped and deleted: ${file.absolutePath}", file.exists())
        }

        // Verify ShareMetadataSanitizer.clearTemp and InPlaceMetadataSanitizer.clearTemp also wipe & delete
        val shareLeftover = File(File(ctx.cacheDir, ShareMetadataSanitizer.SHARE_TEMP_DIR), "leftover.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(secretPayload)
        }
        val stageLeftover = File(File(ctx.cacheDir, InPlaceMetadataSanitizer.STAGING_DIR_NAME), "leftover.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(secretPayload)
        }
        Files.newByteChannel(shareLeftover.toPath(), StandardOpenOption.READ).use { ch ->
            ShareMetadataSanitizer.clearTemp(ctx)
            assertEquals(0L, ch.size())
        }
        Files.newByteChannel(stageLeftover.toPath(), StandardOpenOption.READ).use { ch ->
            InPlaceMetadataSanitizer.clearTemp(ctx)
            assertEquals(0L, ch.size())
        }
        assertFalse(shareLeftover.exists())
        assertFalse(stageLeftover.exists())
    }

    private fun setupUnlockedVault(ctx: Context, random: SecureRandom): File {
        val masterKey = ByteArray(32).also { random.nextBytes(it) }
        val vaultRoot = File(tempRoot, "VaultRoot/$SECRETS_DIR_NAME").apply { mkdirs() }
        File(vaultRoot, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        setMasterKey(masterKey)
        CryptoManager.setVaultRootLocation(ctx, vaultRoot)
        ctx.config.internalStoragePath = tempRoot.absolutePath
        return vaultRoot
    }

    @Test
    fun encryptFilePurgesThumbnailsCachesPreferencesAndRamThumbnailRefs() {
        val ctx = FullCacheFakeContext(tempRoot)
        val random = SecureRandom()
        setupUnlockedVault(ctx, random)

        val picturesDir = File(tempRoot, "Pictures").apply { mkdirs() }
        val picturesThumbsDir = File(picturesDir, ".thumbnails").apply { mkdirs() }
        val sourceImage = File(picturesDir, "vacation_secret.jpg").apply {
            writeBytes(ByteArray(12 * 1024).also { random.nextBytes(it) })
        }
        val dotThumbnail = File(picturesThumbsDir, "vacation_secret.jpg.thumb.jpg").apply {
            writeBytes("DOT_THUMB_PLAINTEXT".repeat(32).toByteArray(Charsets.UTF_8))
        }
        val glideThumb = File(File(ctx.cacheDir, "image_manager_disk_cache"), "grid_thumb.0").apply {
            parentFile?.mkdirs()
            writeBytes("GLIDE_DISK_CACHE_WEBP".repeat(32).toByteArray(Charsets.UTF_8))
        }
        val shareTemp = File(File(ctx.cacheDir, ShareMetadataSanitizer.SHARE_TEMP_DIR), "sanitized.jpg").apply {
            parentFile?.mkdirs()
            writeBytes("SHARE_TEMP_BYTES".repeat(32).toByteArray(Charsets.UTF_8))
        }
        IsolatedMetadataCache.putBounds(sourceImage, isVault = false, width = 4032, height = 3024, rotationDegrees = 0)
        ctx.config.albumCovers = Gson().toJson(
            arrayListOf(AlbumCover(picturesDir.absolutePath, sourceImage.absolutePath))
        )

        val targetVaultAlbum = CryptoManager.createHiddenPhysicalAlbum(ctx, "PrivateTrips")!!
        val encFile = CryptoManager.encryptFileToDirectory(
            context = ctx,
            sourceFile = sourceImage,
            targetDir = targetVaultAlbum,
            wipeSource = true,
            clearCachesNow = true
        )
        assertNotNull(encFile)
        assertFalse(sourceImage.exists())
        assertFalse(dotThumbnail.exists())
        assertFalse(glideThumb.exists())
        assertFalse(shareTemp.exists())
        assertNull(IsolatedMetadataCache.get(sourceImage, isVault = false))
        assertFalse(ctx.config.albumCovers.contains(sourceImage.absolutePath))
        assertNull(CryptoManager.metadataCache[encFile!!.absolutePath]?.thumbnailBytes)

        val embeddedThumb = "JPEG_EMBEDDED_THUMB_DATA".toByteArray(Charsets.UTF_8)
        val containerWithThumb = File(targetVaultAlbum, "aabbccdd11223344$ENCRYPTED_BIN_EXT")
        val payloadBytes = ByteArray(2048).also { random.nextBytes(it) }
        val prepared = VaultContainerWriter.prepare(
            keyId = 1,
            originalName = "with_thumb.jpg",
            lastModified = 1_700_000_000_000L,
            dateTaken = 1_700_000_000_000L,
            originalSize = payloadBytes.size.toLong(),
            mediaType = 1,
            videoDuration = 0,
            thumbnail = embeddedThumb
        )
        try {
            VaultContainerWriter.writeContainer(
                target = containerWithThumb,
                prepared = prepared,
                payloadProvider = { ByteArrayInputStream(payloadBytes) }
            )
        } finally {
            prepared.wipe()
        }

        val readWithThumb = CryptoManager.readMetadata(containerWithThumb, includeThumbnail = true)
        assertArrayEquals(embeddedThumb, readWithThumb?.thumbnailBytes)
        assertNull(CryptoManager.metadataCache[containerWithThumb.absolutePath]?.thumbnailBytes)

        assertTrue(CryptoManager.renameEncryptedFile(containerWithThumb, "renamed_with_thumb.jpg"))
        assertNull(CryptoManager.metadataCache[containerWithThumb.absolutePath]?.thumbnailBytes)
        val readAfterRename = CryptoManager.readMetadata(containerWithThumb, includeThumbnail = true)
        assertArrayEquals(embeddedThumb, readAfterRename?.thumbnailBytes)
    }

    @Test
    fun encryptFolderPurgesThumbnailsCachesAndFolderPreferences() {
        val ctx = FullCacheFakeContext(tempRoot)
        val random = SecureRandom()
        setupUnlockedVault(ctx, random)
        ctx.config.deleteEmptyFolders = true

        val picturesDir = File(tempRoot, "Pictures").apply { mkdirs() }
        val picturesThumbsDir = File(picturesDir, ".thumbnails").apply { mkdirs() }
        val albumFolder = File(picturesDir, "PrivateClipAlbum").apply { mkdirs() }
        val albumVideo = File(albumFolder, "clip_01.mp4").apply {
            writeBytes(ByteArray(16 * 1024).also { random.nextBytes(it) })
        }
        val albumThumb = File(picturesThumbsDir, "clip_01.mp4.jpg").apply {
            writeBytes("VIDEO_DOT_THUMB".repeat(32).toByteArray(Charsets.UTF_8))
        }
        val glideAlbumThumb = File(File(ctx.cacheDir, "image_manager_disk_cache"), "album_thumb.0").apply {
            parentFile?.mkdirs()
            writeBytes("ALBUM_GLIDE_WEBP".repeat(32).toByteArray(Charsets.UTF_8))
        }
        IsolatedMetadataCache.putBounds(albumVideo, isVault = false, width = 1920, height = 1080, rotationDegrees = 0)
        ctx.config.saveLastVideoPosition(albumVideo.absolutePath, 125)
        ctx.config.addPinnedFolders(setOf(albumFolder.absolutePath))

        val encryptedAlbumPath = CryptoManager.encryptFolder(ctx, albumFolder.absolutePath)
        assertNotNull(encryptedAlbumPath)
        assertFalse(albumFolder.exists())
        assertFalse(albumVideo.exists())
        assertFalse(albumThumb.exists())
        assertFalse(glideAlbumThumb.exists())
        assertNull(IsolatedMetadataCache.get(albumVideo, isVault = false))
        assertEquals(0, ctx.config.getLastVideoPosition(albumVideo.absolutePath))
        assertFalse(ctx.config.pinnedFolders.contains(albumFolder.absolutePath))
    }

    @Test
    fun isolatedMetadataCacheInvalidatePrefixEvictsOnlyTargetFolderPublicEntries() {
        val targetFolder = File(tempRoot, "Camera").apply { mkdirs() }
        val nestedFolder = File(targetFolder, "Burst").apply { mkdirs() }
        val siblingFolder = File(tempRoot, "CameraRoll").apply { mkdirs() }

        val targetChild = File(targetFolder, "img1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val nestedChild = File(nestedFolder, "img2.jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val siblingChild = File(siblingFolder, "img3.jpg").apply { writeBytes(byteArrayOf(7, 8, 9)) }
        val vaultEntry = File(targetFolder, "vault.bin").apply { writeBytes(byteArrayOf(10, 11, 12)) }

        IsolatedMetadataCache.putBounds(targetChild, isVault = false, width = 800, height = 600, rotationDegrees = 0)
        IsolatedMetadataCache.putBounds(nestedChild, isVault = false, width = 1024, height = 768, rotationDegrees = 90)
        IsolatedMetadataCache.putBounds(siblingChild, isVault = false, width = 640, height = 480, rotationDegrees = 0)
        IsolatedMetadataCache.putBounds(vaultEntry, isVault = true, width = 1920, height = 1080, rotationDegrees = 0)

        IsolatedMetadataCache.invalidatePrefix(targetFolder.absolutePath, isVault = false)

        assertNull(IsolatedMetadataCache.get(targetChild, isVault = false))
        assertNull(IsolatedMetadataCache.get(nestedChild, isVault = false))
        assertNotNull(IsolatedMetadataCache.get(siblingChild, isVault = false))
        assertNotNull(IsolatedMetadataCache.get(vaultEntry, isVault = true))

        IsolatedMetadataCache.invalidate(siblingChild, isVault = false)
        IsolatedMetadataCache.clearVault()
    }

    @Test
    fun sourceTextContractsEnforceWipeOrderingMediaStoreThumbnailsAndRamZeroization() {
        val wipeSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerWipe.kt"
        ).readText()
        val syncBody = wipeSrc.substringAfter("fun CryptoManager.wipeAppDiskCachesSync(")
            .substringBefore("fun CryptoManager.clearAppImageCaches(")
        val firstWipeIdx = syncBody.indexOf("secureWipeDirectoryContents(")
        val clearDiskIdx = syncBody.indexOf("clearDiskCache()")
        assertTrue(
            "wipeAppDiskCachesSync must overwrite cache files before Glide.clearDiskCache()",
            firstWipeIdx in 0 until clearDiskIdx
        )
        assertFalse(
            "clearAppImageCaches must not demote foreground wipe thread to THREAD_PRIORITY_LOWEST",
            wipeSrc.contains("THREAD_PRIORITY_LOWEST")
        )

        val tracePurgeSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerTracePurge.kt"
        ).readText()
        assertTrue(tracePurgeSrc.contains("MediaStore.Images.Thumbnails.DATA"))
        assertTrue(tracePurgeSrc.contains("MediaStore.Video.Thumbnails.DATA"))
        val thumbHelper = tracePurgeSrc.substringAfter("private fun CryptoManager.wipeAndDeleteMediaStoreThumbnails(")
            .substringBefore("private fun CryptoManager.wipeMatchingThumbnailDirs(")
        val imageWipeIdx = thumbHelper.indexOf("secureWipeAndDeleteFile(")
        val imageDeleteIdx = thumbHelper.indexOf("contentResolver.delete(")
        assertTrue(
            "MediaStore image thumbnail files must be wiped before contentResolver.delete",
            imageWipeIdx in 0 until imageDeleteIdx
        )
        val videoSection = thumbHelper.substringAfter("MediaStore.Video.Thumbnails.EXTERNAL_CONTENT_URI")
        assertTrue(
            "MediaStore video thumbnail files must be wiped before contentResolver.delete",
            videoSection.indexOf("secureWipeAndDeleteFile(") in 0 until videoSection.indexOf("contentResolver.delete(")
        )

        val writerSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/vault/VaultContainerWriter.kt"
        ).readText()
        assertTrue(writerSrc.contains("metaTail.fill(0)"))
        assertTrue(writerSrc.contains("packed.fill(0)"))
        assertTrue(writerSrc.contains("buf.fill(0)"))
        assertTrue(writerSrc.contains("newMetaTail.fill(0)"))

        val fileCryptoSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFileCrypto.kt"
        ).readText()
        assertTrue(fileCryptoSrc.contains("thumbBytes.fill(0)"))
        assertFalse(fileCryptoSrc.contains("generateEmbeddedThumbnailFromEncryptedFile"))

        val fileDecryptSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFileDecrypt.kt"
        ).readText()
        assertTrue(fileDecryptSrc.contains("thumbBytes.fill(0)"))

        val mediaDimsSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/MediaDimensions.kt"
        ).readText()
        assertTrue(mediaDimsSrc.contains("bytes.fill(0)"))

        val videoFragmentFile = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt"
        )
        val videoFragmentLines = videoFragmentFile.readLines()
        assertTrue(
            "VideoFragment.kt must remain <= 2516 lines (actual: ${videoFragmentLines.size})",
            videoFragmentLines.size <= 2516
        )
        val removeCachedBlock = videoFragmentFile.readText()
            .substringAfter("internal fun removeCachedFrame(path: String)")
            .substringBefore("fun clearEncryptedFrameCache()")
        assertTrue(removeCachedBlock.contains("bitmap.eraseColor(0)"))
        assertFalse(removeCachedBlock.contains("isEncryptedFile"))

        val folderCryptoSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFolderCrypto.kt"
        ).readText()
        assertFalse(
            "CryptoManagerFolderCrypto must never issue unslashed prefix LIKE on MediaStore",
            folderCryptoSrc.contains("\"\${folder.absolutePath}%\"")
        )
        assertTrue(folderCryptoSrc.contains("MediaStoreTracePurge.deleteExactPaths"))
        assertTrue(folderCryptoSrc.contains("folderEmptiedCompletely"))
        assertTrue(folderCryptoSrc.contains("shouldDeleteEmptySource"))
        assertFalse(
            "Subfolders inside an encrypted album must never be moved to internalStorageRoot",
            folderCryptoSrc.contains("internalStorageRoot")
        )

        val folderDecryptSrc = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFolderDecrypt.kt"
        ).readText()
        assertFalse(
            "CryptoManagerFolderDecrypt must never issue unslashed prefix LIKE on MediaStore",
            folderDecryptSrc.contains("\"\${folder.absolutePath}%\"")
        )
        assertTrue(folderDecryptSrc.contains("folderChildren == null"))
        assertTrue(folderDecryptSrc.contains("MediaStoreTracePurge.deleteExactPaths"))

        val tracePurgeEncryptBlock = tracePurgeSrc.substringAfter("fun CryptoManager.purgeFolderEncryptionTraces(")
            .substringBefore("internal object MediaStoreTracePurge")
        assertTrue(tracePurgeEncryptBlock.contains("deleteFolderPrefixFromMediaStore = false"))
    }

    @Test
    fun encryptFolder_preservesNonMediaFilesSubfoldersAndSiblingMedia() {
        val ctx = FullCacheFakeContext(tempRoot)
        val random = SecureRandom()
        setupUnlockedVault(ctx, random)
        ctx.config.deleteEmptyFolders = true

        val picturesDir = File(tempRoot, "Pictures").apply { mkdirs() }
        val hotDir = File(picturesDir, "Hot").apply { mkdirs() }
        val directMedia = File(hotDir, "direct.jpg").apply {
            writeBytes(ByteArray(4096).also { random.nextBytes(it) })
        }
        val pdfDoc = File(hotDir, "notes.pdf").apply { writeText("PDF_CONTENT") }
        val txtDoc = File(hotDir, "readme.txt").apply { writeText("TXT_CONTENT") }

        val nestedDir = File(hotDir, "Nested").apply { mkdirs() }
        val nestedMediaBytes = ByteArray(2048).also { random.nextBytes(it) }
        File(nestedDir, "nested.jpg").apply { writeBytes(nestedMediaBytes) }
        File(nestedDir, "doc.md").apply { writeText("MD_CONTENT") }

        val siblingHot2 = File(picturesDir, "Hot2").apply { mkdirs() }
        val siblingMedia = File(siblingHot2, "sibling.jpg").apply { writeBytes(byteArrayOf(7, 8, 9)) }
        IsolatedMetadataCache.putBounds(siblingMedia, isVault = false, width = 800, height = 600, rotationDegrees = 0)

        val encryptedPath = CryptoManager.encryptFolder(ctx, hotDir.absolutePath)
        assertNotNull(encryptedPath)

        // Direct media encrypted and wiped; non-media files and parent folder survive.
        assertFalse(directMedia.exists())
        assertTrue(hotDir.exists())
        assertTrue(pdfDoc.exists())
        assertEquals("PDF_CONTENT", pdfDoc.readText())
        assertTrue(txtDoc.exists())
        assertEquals("TXT_CONTENT", txtDoc.readText())

        // Subfolder remains in place inside hotDir with media and non-media intact.
        assertFalse(File(tempRoot, "Nested").exists())
        assertTrue(nestedDir.isDirectory)
        assertArrayEquals(nestedMediaBytes, File(nestedDir, "nested.jpg").readBytes())
        assertEquals("MD_CONTENT", File(nestedDir, "doc.md").readText())

        // Sibling with shared prefix untouched (both file and metadata cache).
        assertTrue(siblingMedia.exists())
        assertNotNull(IsolatedMetadataCache.get(siblingMedia, isVault = false))
        IsolatedMetadataCache.invalidate(siblingMedia, isVault = false)
    }

    @Test
    fun decryptFolder_preservesUnexpectedNonEncryptedFiles() {
        val ctx = FullCacheFakeContext(tempRoot)
        val random = SecureRandom()
        setupUnlockedVault(ctx, random)

        val picturesDir = File(tempRoot, "Pictures").apply { mkdirs() }
        val albumDir = File(picturesDir, "Trip").apply { mkdirs() }
        val mediaBytes = ByteArray(4096).also { random.nextBytes(it) }
        File(albumDir, "photo.jpg").writeBytes(mediaBytes)

        val encDirPath = CryptoManager.encryptFolder(ctx, albumDir.absolutePath)
        assertNotNull(encDirPath)
        val encDir = File(encDirPath!!)
        val nonBinMarker = File(encDir, "keep_me.txt").apply { writeText("KEEP") }

        val decryptedPath = CryptoManager.decryptFolder(ctx, encDir.absolutePath)
        assertNotNull(decryptedPath)
        assertArrayEquals(mediaBytes, File(File(decryptedPath!!), "photo.jpg").readBytes())
        assertTrue("Non-vault file inside folder must prevent recursive deletion", encDir.exists())
        assertTrue(nonBinMarker.exists())
    }

    @Test
    fun mediaStoreSelectionEscaping_preventsWildcardAndSiblingCollisions() {
        val rawPath = "/storage/emulated/0/Pictures/My_Album%1\\test"
        val escaped = MediaStoreTracePurge.escapeSqlLikePattern(rawPath)
        assertEquals("/storage/emulated/0/Pictures/My\\_Album\\%1\\\\test", escaped)

        val (selection, args) = MediaStoreTracePurge.buildFolderSubtreeSelection(rawPath)
        assertTrue(selection.contains("ESCAPE '\\'"))
        assertEquals(2, args.size)
        assertEquals("$escaped/%", args[0])
        assertEquals(rawPath, args[1])
    }

    @Test
    fun encryptFolder_respectsDeleteEmptyFoldersSettingAndOverride() {
        val ctx = FullCacheFakeContext(tempRoot)
        val random = SecureRandom()
        setupUnlockedVault(ctx, random)

        val picturesDir = File(tempRoot, "Pictures").apply { mkdirs() }

        // Default: deleteEmptyFolders = false -> emptied plaintext folder stays intact
        assertFalse(ctx.config.deleteEmptyFolders)
        val keepDefaultDir = File(picturesDir, "KeepDefault").apply { mkdirs() }
        val media1 = File(keepDefaultDir, "a.jpg").apply {
            writeBytes(ByteArray(2048).also { random.nextBytes(it) })
        }
        assertNotNull(CryptoManager.encryptFolder(ctx, keepDefaultDir.absolutePath))
        assertFalse(media1.exists())
        assertTrue("Emptied source folder must survive when deleteEmptyFolders is false", keepDefaultDir.exists())

        // Override true while config.deleteEmptyFolders stays false -> deletes emptied folder without mutating setting
        val overrideDeleteDir = File(picturesDir, "OverrideDelete").apply { mkdirs() }
        val media2 = File(overrideDeleteDir, "b.jpg").apply {
            writeBytes(ByteArray(2048).also { random.nextBytes(it) })
        }
        assertNotNull(
            CryptoManager.encryptFolder(
                ctx,
                overrideDeleteDir.absolutePath,
                options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = true)
            )
        )
        assertFalse(media2.exists())
        assertFalse(overrideDeleteDir.exists())
        assertFalse("Per-operation override must not mutate config.deleteEmptyFolders", ctx.config.deleteEmptyFolders)

        // Override false while config.deleteEmptyFolders is true -> preserves emptied folder
        ctx.config.deleteEmptyFolders = true
        val overrideKeepDir = File(picturesDir, "OverrideKeep").apply { mkdirs() }
        val media3 = File(overrideKeepDir, "c.jpg").apply {
            writeBytes(ByteArray(2048).also { random.nextBytes(it) })
        }
        assertNotNull(
            CryptoManager.encryptFolder(
                ctx,
                overrideKeepDir.absolutePath,
                options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = false)
            )
        )
        assertFalse(media3.exists())
        assertTrue(overrideKeepDir.exists())
    }

    @Test
    fun encryptFolder_preservesSubfolderOnlyParentEvenWhenDeleteEmptyTrue() {
        val ctx = FullCacheFakeContext(tempRoot)
        val random = SecureRandom()
        setupUnlockedVault(ctx, random)
        ctx.config.deleteEmptyFolders = true

        val picturesDir = File(tempRoot, "Pictures").apply { mkdirs() }
        val parentDir = File(picturesDir, "AlbumWithSub").apply { mkdirs() }
        val directMedia = File(parentDir, "top.jpg").apply {
            writeBytes(ByteArray(2048).also { random.nextBytes(it) })
        }
        val childSub = File(parentDir, "Sub").apply { mkdirs() }
        val subPayload = ByteArray(1024).also { random.nextBytes(it) }
        val subMedia = File(childSub, "inner.jpg").apply { writeBytes(subPayload) }

        assertNotNull(
            CryptoManager.encryptFolder(
                ctx,
                parentDir.absolutePath,
                options = CryptoManager.AlbumCryptoOptions(deleteEmptySourceFolder = true)
            )
        )
        assertFalse(directMedia.exists())
        assertTrue("Folder containing subfolder must never be deleted", parentDir.exists())
        assertTrue("Subfolder must remain in place", childSub.isDirectory)
        assertArrayEquals(subPayload, subMedia.readBytes())
        assertFalse(File(tempRoot, "Sub").exists())
    }
}
