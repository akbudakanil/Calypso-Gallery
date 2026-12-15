package org.fossify.gallery

import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CliBridgeManager
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.encryptStreamToDirectory
import org.fossify.gallery.helpers.getDecryptedRawFolderName
import org.fossify.gallery.helpers.hasEncryptedAlbumNameCollision
import org.fossify.gallery.helpers.renameEncryptedFolder
import org.fossify.gallery.helpers.repairDuplicateEncryptedAlbumNames
import org.fossify.gallery.helpers.hasEncryptedNameCollision
import org.fossify.gallery.helpers.renameEncryptedFile
import org.fossify.gallery.helpers.repairDuplicateEncryptedFileNames
import org.fossify.gallery.helpers.writeEncryptedFolderMeta
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression coverage for the CLEAR_TASK shortcut relaunch bug: destroying the Activity that
 * hosts an in-flight decrypt/encrypt (e.g. opening a pinned album shortcut) used to wipe the
 * vault keys from under the operation thread, aborting the operation and freeing the operation
 * registry so a second file operation could start. The vault exit must be deferred until the
 * registered foreground operation ends.
 */
class VaultExitDeferralTest : VaultLockPolicyTestBase() {

    private fun installUnlockedSyntheticSession(keyByte: Int): File {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { keyByte.toByte() })
        return vaultDir
    }

    @Test
    fun vaultExitRequestedDuringForegroundOperationDefersKeyWipeUntilOperationEnds() {
        installUnlockedSyntheticSession(31)

        ForegroundOperationRegistry.withOperation(testContext, "album-decrypt") {
            // User leaves the app while the decrypt is still running: keys stay in RAM.
            VaultSessionManager.onAppBackgrounded(testContext)
            assertTrue(CryptoManager.isVaultUnlocked)

            // Pinned shortcut relaunch destroys the old host Activity mid-decrypt.
            VaultSessionManager.requestVaultExit(testContext)
            assertTrue("Decrypt must keep its keys until the operation ends", CryptoManager.isVaultUnlocked)
            assertNotNull(CliBridgeManager.currentFingerprint())
        }

        // Once the operation releases the registry the deferred exit is applied: keys wiped,
        // no background reauth session left behind.
        assertFalse(CryptoManager.isVaultUnlocked)
        assertNull(CliBridgeManager.currentFingerprint())
        assertFalse(VaultSessionManager.isReauthPending())
    }

    @Test
    fun directLockVaultDuringForegroundOperationIsDeferredAndFlushedOnRelease() {
        installUnlockedSyntheticSession(37)

        ForegroundOperationRegistry.withOperation(testContext, "album-decrypt") {
            CryptoManager.lockVault(testContext)
            assertTrue("Direct lockVault must defer while a foreground op is active", CryptoManager.isVaultUnlocked)
        }

        assertFalse(CryptoManager.isVaultUnlocked)
        assertNull(CliBridgeManager.currentFingerprint())
    }

    @Test
    fun vaultExitDuringForegroundOperationClearsReauthImmediatelyButDefersKeyWipe() {
        installUnlockedSyntheticSession(41)

        ForegroundOperationRegistry.withOperation(testContext, "album-decrypt") {
            // Backgrounding inside the vault arms re-auth; the lock screen is showing.
            VaultSessionManager.onAppBackgrounded(testContext)
            assertTrue(VaultSessionManager.isReauthPending())

            // Top-left arrow on the lock screen exits to the normal gallery home. The session
            // state must reset right away (no re-auth curtain, no lock-screen relaunch, home
            // resume must not early-return) while the keys stay for the running decrypt.
            VaultSessionManager.requestVaultExit(testContext)
            assertFalse(
                "Re-auth must clear immediately so the home screen is not left blank",
                VaultSessionManager.isReauthPending()
            )
            assertTrue("Decrypt must keep its keys until the operation ends", CryptoManager.isVaultUnlocked)
        }

        assertFalse(CryptoManager.isVaultUnlocked)
        assertFalse(VaultSessionManager.isReauthPending())
    }

    @Test
    fun encryptedAlbumNamesStayUniqueAndDuplicatesAreRepaired() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { 7 }, ByteArray(32) { 8 })

        val albumA = File(vaultDir, "aaaa01").apply { mkdirs() }
        val albumB = File(vaultDir, "bbbb02").apply { mkdirs() }
        CryptoManager.writeEncryptedFolderMeta(testContext, albumA, "Holiday")
        CryptoManager.writeEncryptedFolderMeta(testContext, albumB, "Other")

        // Manual rename onto a sibling album name is refused and detectable up front.
        assertTrue(CryptoManager.hasEncryptedAlbumNameCollision(albumB, "holiday"))
        assertFalse(CryptoManager.renameEncryptedFolder(testContext, albumB, "Holiday"))
        assertTrue(CryptoManager.renameEncryptedFolder(testContext, albumB, "Trips"))

        // New albums never reuse a taken display name.
        val created = CryptoManager.createHiddenPhysicalAlbum(testContext, "Holiday")
        assertNotNull(created)
        assertEquals("Holiday(1)", CryptoManager.getDecryptedRawFolderName(created!!))

        // A pre-existing duplicate (written directly, bypassing the guards) is repaired:
        // the first album keeps the name, the duplicate gets the next free variant.
        CryptoManager.writeEncryptedFolderMeta(testContext, albumB, "Holiday")
        assertEquals(1, CryptoManager.repairDuplicateEncryptedAlbumNames(testContext))
        val names = listOf(albumA, albumB, created).mapNotNull { CryptoManager.getDecryptedRawFolderName(it) }
        assertEquals(names.size, names.map { it.lowercase() }.toSet().size)
        assertTrue("Holiday" in names)
        assertTrue("Holiday(1)" in names)
        assertTrue("Holiday(2)" in names)
    }

    @Test
    fun vaultExitPathsDelegateToSessionCoordinatorInsteadOfWipingKeysInline() {
        val mainText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt").readText()
        val mainDestroy = mainText.substringAfter("override fun onDestroy()")
            .substringBefore("override fun onSaveInstanceState")
        assertTrue(mainDestroy.contains("VaultSessionManager.requestVaultExit("))
        assertFalse(mainDestroy.contains("CryptoManager.lockVault("))

        val mediaText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt").readText()
        val mediaDestroy = mediaText.substringAfter("override fun onDestroy()")
            .substringBefore("override fun shouldObserveScreenshotFolders")
        assertTrue(mediaDestroy.contains("VaultSessionManager.requestVaultExit("))
        assertFalse(mediaDestroy.contains("CryptoManager.lockVault("))

        val sessionText = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/VaultSessionManager.kt").readText()
        assertTrue(sessionText.contains("pendingVaultExit"))
        assertTrue(sessionText.contains("CryptoManager.flushPendingLockIfIdle("))
        assertTrue(
            "Deferred exit must still reset the UI session immediately",
            sessionText.contains("onVaultExited(clearPendingVaultExit = false)")
        )

        val cryptoText = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/CryptoManager.kt").readText()
        assertTrue(cryptoText.contains("ForegroundOperationRegistry.isActive"))
    }
    @Test
    fun encryptedAlbumNeverHoldsTwoFilesWithTheSameOriginalName() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        val albumDir = File(vaultDir, "album01").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { 3 }, ByteArray(32) { 4 })
        CryptoManager.writeEncryptedFolderMeta(testContext, albumDir, "Holiday")

        fun encryptNamed(name: String, content: String): File {
            val file = CryptoManager.encryptStreamToDirectory(
                context = testContext,
                inputStream = content.byteInputStream(Charsets.UTF_8),
                targetDir = albumDir,
                originalName = name,
                contentLength = content.length.toLong(),
                onProgress = { _, _ -> }
            )
            assertNotNull(file)
            return file!!
        }

        val first = encryptNamed("photo.jpg", "one")
        val second = encryptNamed("other.jpg", "two")

        // Manual rename onto an existing name in the same album is refused, and the UI can
        // detect that case up front to show the plain-side "already exists" message.
        assertTrue(CryptoManager.hasEncryptedNameCollision(second, "photo.jpg"))
        assertFalse(CryptoManager.hasEncryptedNameCollision(second, "free-name.jpg"))
        assertFalse(CryptoManager.hasEncryptedNameCollision(first, "photo.jpg"))
        assertFalse(CryptoManager.renameEncryptedFile(second, "photo.jpg"))
        assertEquals(
            "other.jpg",
            CryptoManager.readMetadata(second, includeThumbnail = false, cacheResult = false)?.originalName
        )
        assertTrue(CryptoManager.renameEncryptedFile(second, "renamed.jpg"))

        // A pre-existing duplicate (e.g. copied in externally) is repaired by the sweep:
        // the oldest file keeps the name, the duplicate gets the next collision variant.
        val duplicateBin = File(albumDir, "duplicatecopy.bin")
        first.copyTo(duplicateBin)
        assertEquals(1, CryptoManager.repairDuplicateEncryptedFileNames(testContext))

        val names = albumDir.listFiles()?.filter { it.name.endsWith(".bin") }
            ?.mapNotNull { CryptoManager.readMetadata(it, includeThumbnail = false, cacheResult = false)?.originalName }
            ?: emptyList()
        assertEquals(names.size, names.map { it.lowercase() }.toSet().size)
        assertTrue("photo.jpg" in names)
        assertTrue("photo(1).jpg" in names)
    }


    @Test
    fun foregroundOperationRegistryReclaimsTokenFromDeadOwnerThread() {
        val started = java.util.concurrent.CountDownLatch(1)
        val deadOwner = Thread {
            assertTrue(ForegroundOperationRegistry.acquire(testContext, "album-decrypt"))
            started.countDown()
            // Thread exits without releasing, like a killed mid-operation worker.
        }
        deadOwner.start()
        assertTrue(started.await(5, java.util.concurrent.TimeUnit.SECONDS))
        deadOwner.join(5_000L)
        assertFalse(deadOwner.isAlive)

        // The next operation must reclaim the token instead of failing busy all session.
        val result = ForegroundOperationRegistry.withOperation(testContext, "copy-move") { "ok" }
        assertEquals("ok", result)
        assertFalse(ForegroundOperationRegistry.isActive)
    }

    @Test
    fun foregroundOperationRegistryForceReleasesDepthOneHoldFromAnotherThread() {
        val acquiredLatch = java.util.concurrent.CountDownLatch(1)
        val releaseLatch = java.util.concurrent.CountDownLatch(1)
        val owner = Thread {
            assertTrue(ForegroundOperationRegistry.acquire(testContext, "album-decrypt"))
            acquiredLatch.countDown()
            releaseLatch.await(5, java.util.concurrent.TimeUnit.SECONDS)
            ForegroundOperationRegistry.release(testContext, "album-decrypt")
        }
        owner.start()
        assertTrue(acquiredLatch.await(5, java.util.concurrent.TimeUnit.SECONDS))
        assertTrue(ForegroundOperationRegistry.isActive)

        // A depth-1 hold released from a non-owner thread (its operation obviously ended)
        // must clear instead of wedging the registry for the rest of the session.
        ForegroundOperationRegistry.release(testContext, "album-decrypt")
        assertFalse(ForegroundOperationRegistry.isActive)

        releaseLatch.countDown()
        owner.join(5_000L)
        assertFalse(ForegroundOperationRegistry.isActive)
    }


}
