package org.fossify.gallery

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.gallery.activities.MediaActivity
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.vault.VaultDialogDismissRegistry
import org.fossify.gallery.helpers.vault.VaultLockAwareStream
import org.fossify.gallery.helpers.vault.VaultLockDismissListener
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry
import org.fossify.gallery.helpers.vault.VaultSessionExpiryListener
import org.fossify.gallery.models.Medium
import org.fossify.gallery.helpers.TYPE_IMAGES
import org.fossify.gallery.helpers.TYPE_VIDEOS
import org.fossify.gallery.helpers.BiometricCipherResult
import org.fossify.gallery.helpers.CliBridgeManager
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.EncryptedFileMetadata
import org.fossify.gallery.helpers.NativeVaultSession
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.VaultLockPolicy
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.appendPendingWipe
import org.fossify.gallery.helpers.applyEncryptedCachePolicy
import org.fossify.gallery.helpers.biometricUnavailableReason
import org.fossify.gallery.helpers.classifyBiometricCipherFailure
import org.fossify.gallery.helpers.decryptStringFromVault
import org.fossify.gallery.helpers.deriveKeyArgon2id
import org.fossify.gallery.helpers.emptyVaultRecycleBin
import org.fossify.gallery.helpers.encryptStreamToDirectory
import org.fossify.gallery.helpers.encryptStringForVault
import org.fossify.gallery.helpers.exportEncryptedVault
import org.fossify.gallery.helpers.getPendingWipeJournalFile
import org.fossify.gallery.helpers.cleanupEmptyEncryptedAlbumIfNeeded
import org.fossify.gallery.helpers.getDecryptedRawFolderName
import org.fossify.gallery.helpers.getVaultRecycleBin
import org.fossify.gallery.helpers.writeEncryptedFolderMeta
import org.fossify.gallery.helpers.isCurrentVaultSecret
import org.fossify.gallery.helpers.moveEncryptedFilesToVaultRecycleBin
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.permanentlyDeleteVaultRecycleBinFiles
import org.fossify.gallery.helpers.processPendingWipeJournalSync
import org.fossify.gallery.helpers.restoreVaultRecycleBinFiles
import org.fossify.gallery.helpers.secureWipeAndDeleteFile
import org.fossify.gallery.helpers.syncVaultFromExternalDirectory
import org.fossify.gallery.helpers.unlockWithSecret
import org.fossify.gallery.helpers.vault.VaultContainer
import org.fossify.gallery.helpers.writeVaultHeader
import org.fossify.gallery.helpers.writeVaultHeaderBytes
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.file.Files
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec


class VaultLockPolicyTest : VaultLockPolicyTestBase() {

    @Test
    fun armsReauthOnlyWhenVaultIsUnlockedExistsAndInVaultSession() {
        assertTrue(VaultLockPolicy.shouldArmReauth(isVaultUnlocked = true, hasExistingVault = true, isInVaultSession = true))
        assertFalse(VaultLockPolicy.shouldArmReauth(isVaultUnlocked = true, hasExistingVault = true, isInVaultSession = false))
        assertFalse(VaultLockPolicy.shouldArmReauth(isVaultUnlocked = false, hasExistingVault = true, isInVaultSession = true))
        assertFalse(VaultLockPolicy.shouldArmReauth(isVaultUnlocked = true, hasExistingVault = false, isInVaultSession = true))
        assertFalse(VaultLockPolicy.shouldArmReauth(isVaultUnlocked = false, hasExistingVault = false, isInVaultSession = false))
    }

    @Test
    fun showsLockScreenOnlyForNonLockNonSplashWhenPendingAndNotAlreadyOpen() {
        assertTrue(
            VaultLockPolicy.shouldShowLockScreen(
                requiresVaultReauth = true,
                isLockScreenActivity = false,
                isSplashActivity = false,
                isLockScreenAlreadyActive = false
            )
        )
        assertFalse(
            VaultLockPolicy.shouldShowLockScreen(
                requiresVaultReauth = false,
                isLockScreenActivity = false,
                isSplashActivity = false,
                isLockScreenAlreadyActive = false
            )
        )
        assertFalse(
            VaultLockPolicy.shouldShowLockScreen(
                requiresVaultReauth = true,
                isLockScreenActivity = true,
                isSplashActivity = false,
                isLockScreenAlreadyActive = false
            )
        )
        assertFalse(
            VaultLockPolicy.shouldShowLockScreen(
                requiresVaultReauth = true,
                isLockScreenActivity = false,
                isSplashActivity = true,
                isLockScreenAlreadyActive = false
            )
        )
        assertFalse(
            VaultLockPolicy.shouldShowLockScreen(
                requiresVaultReauth = true,
                isLockScreenActivity = false,
                isSplashActivity = false,
                isLockScreenAlreadyActive = true
            )
        )
    }

    @Test
    fun clearKeysZeroizesMasterKeyKekAndCachedFileKeys() {
        val vmk = ByteArray(32) { (it + 1).toByte() }
        val kek = ByteArray(32) { (it + 40).toByte() }
        CryptoManager.installSessionForTesting(vmk, kek)
        val encryptedStr = CryptoManager.encryptStringForVault(testContext, "Secret Album", "album")
        assertNotNull(CliBridgeManager.currentFingerprint())
        CryptoManager.metadataCache["/vault/sample.bin"] = EncryptedFileMetadata(
            originalName = "sample.jpg",
            lastModified = 100L,
            dateTaken = 100L,
            originalSize = 10L,
            mediaType = 1,
            videoDuration = 0,
            payloadOffset = 100L,
            contentIv = ByteArray(0)
        )

        CryptoManager.clearKeys(testContext)

        assertFalse(CryptoManager.isVaultUnlocked)
        assertTrue(CryptoManager.metadataCache.isEmpty())
        assertNull(CryptoManager.decryptStringFromVault(encryptedStr, "album"))
        assertNull(CliBridgeManager.currentFingerprint())
    }

    @Test
    fun withEphemeralVaultKeyZeroizesKeysWithoutPromotingSession() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        val expectedVmk = ByteArray(32) { (it + 11).toByte() }
        val expectedKek = ByteArray(32) { (it + 77).toByte() }
        val secretChars = "p@ssw0rd!".toCharArray()
        writeSyntheticVaultHeader(vaultDir, secretChars, expectedVmk, expectedKek)
        testContext.config.vaultRootPath = vaultDir.absolutePath
        CryptoManager.cachedVaultRoot = vaultDir

        assertTrue(CryptoManager.isCurrentVaultSecret(testContext, secretChars))
        assertFalse("Ephemeral check must never populate Rust VaultSession", CryptoManager.isVaultUnlocked)

        val headerFile = File(vaultDir, VAULT_HEADER_FILE)
        val secretBytes = NativeVaultSession.secretCharsToUtf8Bytes(secretChars)
        val rewrapped = try {
            NativeVaultSession.rewrapVaultHeaderNative(
                headerFile.readBytes(),
                secretBytes,
                19 * 1024,
                3,
                1,
                PROTECTION_PIN
            )
        } finally {
            secretBytes.fill(0)
        }
        assertNotNull(rewrapped)
        assertFalse("Ephemeral rewrap must never populate Rust VaultSession", CryptoManager.isVaultUnlocked)
        writeVaultHeaderBytes(headerFile, rewrapped!!)

        assertTrue(CryptoManager.unlockWithSecret(testContext, secretChars))
        assertTrue(CryptoManager.isVaultUnlocked)
        CryptoManager.lockVault()
    }

    @Test
    fun backgroundAndScreenOffWipeRamKeysImmediatelyWhileKeepingReauthSession() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir

        val vmk = ByteArray(32) { 5 }
        CryptoManager.installSessionForTesting(vmk)

        VaultSessionManager.onAppBackgrounded(testContext)

        // Keys are wiped from Rust RAM immediately, while re-auth UI state remains armed for 30 minutes.
        assertFalse(CryptoManager.isVaultUnlocked)
        assertNull(CliBridgeManager.currentFingerprint())
        assertTrue(VaultSessionManager.isReauthPending())
        assertTrue(testContext.config.temporarilyShowHidden)

        // Foregrounding before 30 minutes keeps re-auth pending so VaultLockActivity resumes in place.
        VaultSessionManager.onAppForegrounded(testContext)
        assertTrue(VaultSessionManager.isReauthPending())
        VaultSessionManager.onVaultReauthenticated(testContext)
        assertFalse(VaultSessionManager.isReauthPending())
        assertTrue(testContext.config.temporarilyShowHidden)

        // Screen off also wipes RAM keys immediately.
        val vmk2 = ByteArray(32) { 7 }
        CryptoManager.installSessionForTesting(vmk2)
        VaultSessionManager.onScreenOff(testContext)
        assertFalse(CryptoManager.isVaultUnlocked)
        assertNull(CliBridgeManager.currentFingerprint())
        assertTrue(VaultSessionManager.isReauthPending())
    }

    @Test
    fun registeredForegroundOperationDefersRamWipeUntilOperationEnds() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir

        val vmk = ByteArray(32) { 9 }
        CryptoManager.installSessionForTesting(vmk)

        ForegroundOperationRegistry.withOperation(testContext, "album-encrypt") {
            VaultSessionManager.onAppBackgrounded(testContext)
            assertTrue("RAM key must stay alive during active foreground operation", CryptoManager.isVaultUnlocked)
            assertNotNull(CliBridgeManager.currentFingerprint())
        }

        // Once the operation finishes while app is still in background, RAM keys are wiped right away.
        assertFalse(CryptoManager.isVaultUnlocked)
        assertNull(CliBridgeManager.currentFingerprint())
        assertTrue(VaultSessionManager.isReauthPending())
    }

    @Test
    fun encryptedGlideCachePolicyDisablesDiskAndMemoryCache() {
        val encOptions = RequestOptions().applyEncryptedCachePolicy(true)
        assertEquals(DiskCacheStrategy.NONE, encOptions.diskCacheStrategy)
        assertFalse(encOptions.isMemoryCacheable)

        val plainOptions = RequestOptions().applyEncryptedCachePolicy(false)
        assertTrue(plainOptions.isMemoryCacheable)
    }

    @Test
    fun manifestBackupRulesAndPasswordImeHygieneMatchAdr0002() {
        val manifestText = locateAppFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifestText.contains("android:allowBackup=\"false\""))
        assertTrue(manifestText.contains("android:fullBackupContent=\"false\""))
        assertTrue(manifestText.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))

        val rulesText = locateAppFile("src/main/res/xml/data_extraction_rules.xml").readText()
        listOf("root", "file", "database", "sharedpref", "external").forEach { domain ->
            assertTrue("Missing backup exclusion for $domain", rulesText.contains("<exclude domain=\"$domain\""))
        }

        val securityLayoutText = locateAppFile("src/main/res/layout/dialog_vault_security.xml").readText()
        assertTrue(securityLayoutText.contains("android:importantForAutofill=\"no\""))
        assertTrue(securityLayoutText.contains("textNoSuggestions"))
        assertTrue(securityLayoutText.contains("flagNoPersonalizedLearning"))

        val decoderText = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/MyGlideImageDecoder.kt").readText()
        assertFalse(decoderText.contains("skipMemoryCache(false)"))
    }

    @Test
    fun productionCryptoUsesUnseededSecureRandomOnly() {
        val mainKotlinDir = locateAppFile("src/main/kotlin")
        val allSources = mainKotlinDir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("Expected production Kotlin sources", allSources.isNotEmpty())

        for (src in allSources) {
            val content = src.readText()
            assertFalse("${src.name} must never call SecureRandom.setSeed()", content.contains("setSeed("))
            assertFalse("${src.name} must never call Math.random()", content.contains("Math.random("))

            val isCryptoModule = src.name.startsWith("CryptoManager") ||
                src.absolutePath.contains("${File.separator}vault${File.separator}")
            if (isCryptoModule) {
                assertFalse("${src.name} must not use kotlin.random.Random", content.contains("kotlin.random"))
                assertFalse("${src.name} must not use java.util.Random", content.contains("java.util.Random"))
            }
        }
    }

    @Test
    fun foregroundOperationRegistryNotifiesStateChangesAndSerializesConcurrentOwners() {
        val states = ArrayList<Boolean>()
        ForegroundOperationRegistry.onStateChanged = { states.add(it) }

        assertEquals("ok", ForegroundOperationRegistry.withOperation(testContext, "vault-sync") {
            assertTrue(ForegroundOperationRegistry.isActive)
            // Same-thread re-entrant nesting must not emit duplicate state transitions.
            val nested = ForegroundOperationRegistry.withOperation(testContext, "secure-wipe") {
                assertTrue(ForegroundOperationRegistry.isActive)
                "nested"
            }
            assertEquals("nested", nested)

            // Different-thread acquisition must be rejected while outer owner holds token.
            var otherThreadAcquired = true
            val t = Thread {
                otherThreadAcquired = ForegroundOperationRegistry.acquire(testContext, "vault-export")
            }
            t.start()
            t.join()
            assertFalse(otherThreadAcquired)
            "ok"
        })

        assertFalse(ForegroundOperationRegistry.isActive)
        assertEquals(listOf(true, false), states)
    }

    @Test
    fun foregroundOperationRegistryCoversExportSyncStreamWipeAndVaultRecycleBinOps() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        val albumDir = File(vaultDir, "album01").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { 3 }, ByteArray(32) { 4 })

        val stateTransitions = ArrayList<Boolean>()
        ForegroundOperationRegistry.onStateChanged = { stateTransitions.add(it) }

        // 1. encryptStreamToDirectory registers foreground operation during streaming write.
        var activeDuringStream = false
        val encFile = CryptoManager.encryptStreamToDirectory(
            context = testContext,
            inputStream = "<svg/>".byteInputStream(Charsets.UTF_8),
            targetDir = albumDir,
            originalName = "sample.svg",
            contentLength = 6L,
            onProgress = { _, _ ->
                activeDuringStream = activeDuringStream || ForegroundOperationRegistry.isActive
            }
        )
        assertNotNull(encFile)
        assertTrue(activeDuringStream)
        assertFalse(ForegroundOperationRegistry.isActive)

        // 2. exportEncryptedVault registers foreground operation across file copy.
        val exportTarget = File(tempRoot, "export_out").apply { mkdirs() }
        var activeDuringExport = false
        val exportResult = CryptoManager.exportEncryptedVault(
            context = testContext,
            targetDir = exportTarget,
            onlyVaultHeader = false
        ) { _, _ ->
            activeDuringExport = activeDuringExport || ForegroundOperationRegistry.isActive
        }
        assertNotNull(exportResult)
        assertTrue(activeDuringExport)
        assertFalse(ForegroundOperationRegistry.isActive)

        // 3. syncVaultFromExternalDirectory registers foreground operation (including pre-sync manifest scan).
        val emptySyncSource = File(tempRoot, "sync_empty").apply { mkdirs() }
        val transitionsBeforeEmptySync = stateTransitions.size
        val emptySyncResult = CryptoManager.syncVaultFromExternalDirectory(
            context = testContext,
            sourceDir = emptySyncSource,
            requirePendingManifest = true
        )
        assertNotNull(emptySyncResult)
        assertEquals(listOf(true, false), stateTransitions.drop(transitionsBeforeEmptySync))
        assertFalse(ForegroundOperationRegistry.isActive)

        val syncSource = File(tempRoot, "sync_src").apply { mkdirs() }
        File(syncSource, "dummy.bin").writeBytes(ByteArray(4))
        File(syncSource, CryptoManager.PENDING_SYNC_FILE_NAME).writeText("dummy.bin\n")
        val syncResult = CryptoManager.syncVaultFromExternalDirectory(
            context = testContext,
            sourceDir = syncSource,
            requirePendingManifest = true
        )
        assertNotNull(syncResult)
        assertFalse(ForegroundOperationRegistry.isActive)

        // 4. Vault recycle bin move / restore / permanent delete / empty + standalone secure wipe.
        val moved = CryptoManager.moveEncryptedFilesToVaultRecycleBin(testContext, listOf(encFile!!.absolutePath))
        assertTrue(moved)
        val binDir = CryptoManager.getVaultRecycleBin(testContext)!!
        val binnedFile = binDir.listFiles()?.firstOrNull { it.name.endsWith(".bin") }
        assertNotNull(binnedFile)
        assertEquals(1, CryptoManager.restoreVaultRecycleBinFiles(testContext, listOf(binnedFile!!.absolutePath)))

        val restoredFile = albumDir.listFiles()?.firstOrNull { it.name.endsWith(".bin") }
        assertNotNull(restoredFile)
        assertTrue(CryptoManager.moveEncryptedFilesToVaultRecycleBin(testContext, listOf(restoredFile!!.absolutePath)))
        val reBinned = binDir.listFiles()?.firstOrNull { it.name.endsWith(".bin") }!!
        assertEquals(1, CryptoManager.permanentlyDeleteVaultRecycleBinFiles(testContext, listOf(reBinned.absolutePath)))
        assertFalse(reBinned.exists())
        assertTrue(CryptoManager.emptyVaultRecycleBin(testContext))

        val wipeTarget = File(tempRoot, "wipe_me.tmp").apply { writeBytes(ByteArray(128) { 9 }) }
        assertTrue(CryptoManager.secureWipeAndDeleteFile(wipeTarget, testContext))
        assertFalse(wipeTarget.exists())
        assertFalse(ForegroundOperationRegistry.isActive)

        // Every registered operation emitted a balanced true -> false transition pair.
        assertTrue("Expected at least 7 operation cycles", stateTransitions.size >= 14)
        for (i in stateTransitions.indices step 2) {
            assertTrue(stateTransitions[i])
            assertFalse(stateTransitions[i + 1])
        }
    }

    @Test
    fun restoreRecreatesOriginalAlbumFolderWhenWholeAlbumWasRecycled() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        val albumDir = File(vaultDir, "album01").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.deleteEmptyFolders = true
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { 3 }, ByteArray(32) { 4 })
        CryptoManager.writeEncryptedFolderMeta(testContext, albumDir, "Holiday")

        val encFile = CryptoManager.encryptStreamToDirectory(
            context = testContext,
            inputStream = "photo".byteInputStream(Charsets.UTF_8),
            targetDir = albumDir,
            originalName = "photo.jpg",
            contentLength = 5L,
            onProgress = { _, _ -> }
        )
        assertNotNull(encFile)

        // Recycle the album's only file, then run the empty-album cleanup that follows a
        // whole-album recycle: the album folder (and its .meta) is gone at restore time.
        assertTrue(CryptoManager.moveEncryptedFilesToVaultRecycleBin(testContext, listOf(encFile!!.absolutePath)))
        CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(testContext, albumDir)
        assertFalse(albumDir.exists())

        val binDir = CryptoManager.getVaultRecycleBin(testContext)!!
        val binnedFile = binDir.listFiles()?.firstOrNull { it.name.endsWith(".bin") }
        assertNotNull(binnedFile)
        assertEquals(1, CryptoManager.restoreVaultRecycleBinFiles(testContext, listOf(binnedFile!!.absolutePath)))

        val restoredFile = albumDir.listFiles()?.firstOrNull { it.name.endsWith(".bin") }
        assertNotNull(restoredFile)
        assertEquals(albumDir.absolutePath, restoredFile!!.parentFile?.absolutePath)
        assertEquals("Holiday", CryptoManager.getDecryptedRawFolderName(albumDir))
    }

    @Test
    fun durableWipeJournalPersistsEntriesOnFailureAndClearsOnlyAfterDeletion() {
        val journalFile = CryptoManager.getPendingWipeJournalFile(testContext)
        assertFalse(journalFile.exists())

        // Idempotent append: repeated path does not duplicate lines.
        val targetA = File(tempRoot, "secret_a.tmp").apply { writeBytes(ByteArray(4096) { 0x5A }) }
        val targetB = File(tempRoot, "secret_b.tmp").apply { writeBytes(ByteArray(2048) { 0x3C }) }
        CryptoManager.appendPendingWipe(testContext, targetA.absolutePath)
        CryptoManager.appendPendingWipe(testContext, targetA.absolutePath)
        CryptoManager.appendPendingWipe(testContext, targetB.absolutePath)
        assertEquals(listOf(targetA.absolutePath, targetB.absolutePath), journalFile.readLines())

        // Wiping a read-only file fails and must leave both targets still flagged in the journal.
        assertTrue(targetA.setWritable(false))
        try {
            assertFalse(CryptoManager.secureWipeAndDeleteFile(targetA, testContext))
            assertTrue(targetA.exists())
            assertTrue(journalFile.exists())
            assertTrue(targetA.absolutePath in journalFile.readLines())

            // Startup retry wipes targetB cleanly while preserving un-wiped targetA.
            assertEquals(1, CryptoManager.processPendingWipeJournalSync(testContext))
            assertFalse(targetB.exists())
            assertTrue(targetA.exists())
            assertEquals(listOf(targetA.absolutePath), journalFile.readLines())
        } finally {
            targetA.setWritable(true)
        }

        // Making targetA writable again lets retry wipe & delete it and wipe the empty journal.
        assertEquals(1, CryptoManager.processPendingWipeJournalSync(testContext))
        assertFalse(targetA.exists())
        assertFalse(journalFile.exists())

        // Direct standalone secureWipeAndDeleteFile also removes any existing journal traces cleanly.
        val targetC = File(tempRoot, "secret_c.tmp").apply { writeBytes(ByteArray(512) { 0x7E }) }
        assertTrue(CryptoManager.secureWipeAndDeleteFile(targetC, testContext))
        assertFalse(targetC.exists())
        assertFalse(journalFile.exists())
    }

    @Test
    fun classifyBiometricCipherFailureDistinguishesInvalidatedFromLockedAndTransient() {
        class FakeKeyInvalidated : Exception("invalidated")
        class FakeUserNotAuth : Exception("not auth")

        val directInvalidated = classifyBiometricCipherFailure(
            error = FakeKeyInvalidated(),
            deviceLocked = false,
            isKeyInvalidatedError = { it is FakeKeyInvalidated },
            isUserNotAuthenticatedError = { it is FakeUserNotAuth }
        )
        assertEquals(BiometricCipherResult.KeyInvalidated, directInvalidated)

        val wrappedInvalidated = classifyBiometricCipherFailure(
            error = RuntimeException("wrapper", FakeKeyInvalidated()),
            deviceLocked = true,
            isKeyInvalidatedError = { it is FakeKeyInvalidated },
            isUserNotAuthenticatedError = { it is FakeUserNotAuth }
        )
        assertEquals(BiometricCipherResult.KeyInvalidated, wrappedInvalidated)

        val userNotAuthAfterUnlock = classifyBiometricCipherFailure(
            error = FakeUserNotAuth(),
            deviceLocked = false,
            isKeyInvalidatedError = { it is FakeKeyInvalidated },
            isUserNotAuthenticatedError = { it is FakeUserNotAuth }
        )
        assertEquals(BiometricCipherResult.DeviceLocked, userNotAuthAfterUnlock)

        val lockedTransient = classifyBiometricCipherFailure(
            error = IllegalStateException("Keystore operation failed"),
            deviceLocked = true,
            isKeyInvalidatedError = { it is FakeKeyInvalidated },
            isUserNotAuthenticatedError = { it is FakeUserNotAuth }
        )
        assertEquals(BiometricCipherResult.DeviceLocked, lockedTransient)

        val strongBoxBusy = classifyBiometricCipherFailure(
            error = IllegalStateException("StrongBox backend busy"),
            deviceLocked = false,
            isKeyInvalidatedError = { it is FakeKeyInvalidated },
            isUserNotAuthenticatedError = { it is FakeUserNotAuth }
        )
        assertEquals(BiometricCipherResult.TransientError, strongBoxBusy)
    }

    @Test
    fun sessionExpiryListenerFiresOnlyOnFullLockNowNotOnImmediateBackgroundWipe() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir

        val encMedium = Medium(
            id = 1L,
            name = "secret.mp4",
            path = File(vaultDir, "item1.bin").absolutePath,
            parentPath = vaultDir.absolutePath,
            modified = 100L,
            taken = 100L,
            size = 4096L,
            type = TYPE_VIDEOS,
            videoDuration = 12,
            isFavorite = false,
            deletedTS = 0L,
            mediaStoreId = 0L,
        )
        val plainMedium = Medium(
            id = 2L,
            name = "vacation.jpg",
            path = File(tempRoot, "DCIM/vacation.jpg").absolutePath,
            parentPath = File(tempRoot, "DCIM").absolutePath,
            modified = 200L,
            taken = 200L,
            size = 2048L,
            type = TYPE_IMAGES,
            videoDuration = 0,
            isFavorite = false,
            deletedTS = 0L,
            mediaStoreId = 1L,
        )

        var expiredCalls = 0
        val listener = object : VaultSessionExpiryListener {
            override fun onVaultSessionExpired() {
                expiredCalls++
            }
        }
        VaultPlaybackSessionRegistry.registerSessionExpiryListener(listener)
        try {
            val vmk = ByteArray(32) { 11 }
            CryptoManager.installSessionForTesting(vmk)
            MediaActivity.mMedia = arrayListOf(encMedium)

            // Background wipe clears RAM keys and purges encrypted static media cache immediately
            VaultSessionManager.onAppBackgrounded(testContext)
            assertFalse(CryptoManager.isVaultUnlocked)
            assertEquals(0, expiredCalls)
            assertTrue(MediaActivity.mMedia.isEmpty())

            // Full 30-min expiry notifies expiry listeners
            VaultSessionManager.lockNow(testContext)
            assertEquals(1, expiredCalls)

            // Unencrypted normal gallery listings are never evicted by background lock or lockNow()
            MediaActivity.mMedia = arrayListOf(plainMedium)
            VaultSessionManager.onAppBackgrounded(testContext)
            assertEquals(1, MediaActivity.mMedia.size)
            VaultSessionManager.lockNow(testContext)
            assertEquals(1, MediaActivity.mMedia.size)
        } finally {
            VaultPlaybackSessionRegistry.unregisterSessionExpiryListener(listener)
            MediaActivity.mMedia = ArrayList()
        }
    }

    @Test
    fun backgroundAndScreenOffStillWipeViewingCachesDuringActiveForegroundOperation() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { 13 })

        var streamClosedCount = 0
        val stream1 = object : VaultLockAwareStream {
            override fun closeAndZeroizeOnLock() {
                streamClosedCount++
            }
        }
        val stream2 = object : VaultLockAwareStream {
            override fun closeAndZeroizeOnLock() {
                streamClosedCount++
            }
        }

        ForegroundOperationRegistry.withOperation(testContext, "album-encrypt") {
            VaultPlaybackSessionRegistry.registerStream(stream1)
            CryptoManager.vaultClipboardTouched = true
            val genBeforeBg = VaultPlaybackSessionRegistry.currentGeneration()

            VaultSessionManager.onAppBackgrounded(testContext)

            assertTrue("VMK/KEK must stay alive during active transfer", CryptoManager.isVaultUnlocked)
            assertTrue(VaultPlaybackSessionRegistry.currentGeneration() > genBeforeBg)
            assertEquals(1, streamClosedCount)
            assertFalse(CryptoManager.vaultClipboardTouched)

            VaultPlaybackSessionRegistry.registerStream(stream2)
            CryptoManager.vaultClipboardTouched = true
            val genBeforeScreenOff = VaultPlaybackSessionRegistry.currentGeneration()

            VaultSessionManager.onScreenOff(testContext)

            assertTrue("VMK/KEK must stay alive on screen-off during active transfer", CryptoManager.isVaultUnlocked)
            assertTrue(VaultPlaybackSessionRegistry.currentGeneration() > genBeforeScreenOff)
            assertEquals(2, streamClosedCount)
            assertFalse(CryptoManager.vaultClipboardTouched)
        }

        assertFalse(CryptoManager.isVaultUnlocked)
        assertTrue(VaultSessionManager.isReauthPending())
    }

    @Test
    fun stalledForegroundOperationIsCancelledAndKeysWipedByWatchdog() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir
        CryptoManager.installSessionForTesting(ByteArray(32) { 17 })

        var fakeClockMs = 1_000L
        ForegroundOperationRegistry.elapsedRealtimeProvider = { fakeClockMs }

        ForegroundOperationRegistry.withOperation(testContext, "album-encrypt") {
            // Healthy operation with fresh heartbeat is NOT cancelled or wiped by lockNow().
            fakeClockMs += VaultSessionManager.FOREGROUND_OP_STALL_TIMEOUT_MS - 1_000L
            ForegroundOperationRegistry.touchHeartbeat()
            fakeClockMs += VaultSessionManager.FOREGROUND_OP_STALL_TIMEOUT_MS - 1_000L
            assertFalse(ForegroundOperationRegistry.isStalled(VaultSessionManager.FOREGROUND_OP_STALL_TIMEOUT_MS))
            VaultSessionManager.lockNow(testContext)
            assertFalse(ForegroundOperationRegistry.isCancelled)
            assertTrue(CryptoManager.isVaultUnlocked)

            // Zero progress past stall threshold cancels operation and force-wipes keys even while
            // activeCryptoOperations > 0 (simulating a permanently hung SAF/USB I/O call).
            fakeClockMs += VaultSessionManager.FOREGROUND_OP_STALL_TIMEOUT_MS
            assertTrue(ForegroundOperationRegistry.isStalled(VaultSessionManager.FOREGROUND_OP_STALL_TIMEOUT_MS))
            CryptoManager.runCryptoOperation {
                VaultSessionManager.lockNow(testContext)
                assertTrue(ForegroundOperationRegistry.isCancelled)
                assertFalse(
                    "Watchdog must force-wipe keys even while crypto op is in flight",
                    CryptoManager.isVaultUnlocked
                )
                assertTrue(VaultSessionManager.isAutoWiped())
            }
            // Clear interrupt flag set by cancelStalledOperation() on the current test thread.
            Thread.interrupted()
        }
    }

    @Test
    fun fileOperationNotificationUsesPrivateLockscreenVisibility() {
        val serviceText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/FileOperationService.kt"
        ).readText()
        assertTrue(serviceText.contains("lockscreenVisibility = Notification.VISIBILITY_PRIVATE"))
        assertFalse(serviceText.contains("lockscreenVisibility = Notification.VISIBILITY_PUBLIC"))
        assertTrue(serviceText.contains(".setVisibility(Notification.VISIBILITY_PRIVATE)"))
        assertTrue(serviceText.contains(".setPublicVersion("))
        assertTrue(serviceText.contains("COUNT_SUMMARY_REGEX"))
        assertTrue(serviceText.contains("WAKE_LOCK_REFRESH_INTERVAL_MS"))
        assertTrue(serviceText.contains("fun refreshWakeLockIfNeeded()"))
    }

    @Test
    fun transientVaultDialogDismissListenerFiresOnBackgroundAndScreenOffOutsideVaultSession() {
        val vaultDir = File(tempRoot, "Secrets").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = false
        CryptoManager.cachedVaultRoot = vaultDir

        var dismissCount = 0
        val listener = object : VaultLockDismissListener {
            override fun onVaultLockedDismiss() {
                dismissCount++
            }
        }
        VaultDialogDismissRegistry.register(listener)
        try {
            CryptoManager.installSessionForTesting(ByteArray(32) { 21 })
            VaultSessionManager.onAppBackgrounded(testContext)
            assertEquals(1, dismissCount)
            assertFalse(CryptoManager.isVaultUnlocked)
            assertFalse(VaultSessionManager.isReauthPending())

            VaultDialogDismissRegistry.register(listener)
            CryptoManager.installSessionForTesting(ByteArray(32) { 23 })
            VaultSessionManager.onScreenOff(testContext)
            assertEquals(2, dismissCount)
            assertFalse(CryptoManager.isVaultUnlocked)

            VaultDialogDismissRegistry.register(listener)
            VaultDialogDismissRegistry.unregister(listener)
            CryptoManager.installSessionForTesting(ByteArray(32) { 25 })
            VaultSessionManager.onAppBackgrounded(testContext)
            assertEquals(2, dismissCount)
        } finally {
            VaultDialogDismissRegistry.unregister(listener)
        }
    }

    @Test
    fun vaultDialogsEnforceFlagSecureAutoDismissAndThumbnailCleanup() {
        val dialogFiles = listOf(
            "src/main/kotlin/org/fossify/gallery/dialogs/CreateEncryptedAlbumDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/PickVaultAlbumDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/PickDirectoryDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/VirtualAlbumDialogs.kt",
        )
        for (path in dialogFiles) {
            val text = locateAppFile(path).readText()
            assertTrue("$path must call applyScreenCapturePolicy()", text.contains("applyScreenCapturePolicy()"))
            assertTrue("$path must call registerVaultLockAutoDismiss(", text.contains("registerVaultLockAutoDismiss("))
        }

        val thumbPickers = listOf(
            "src/main/kotlin/org/fossify/gallery/dialogs/PickDirectoryDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/VirtualAlbumDialogs.kt",
        )
        for (path in thumbPickers) {
            val text = locateAppFile(path).readText()
            assertTrue("$path must call clearVaultThumbnails(", text.contains("clearVaultThumbnails("))
        }

        val configText = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/Config.kt").readText()
        assertTrue(
            configText.contains("prefs.getBoolean(SHOW_VAULT_ALBUM_THUMBNAILS_WHEN_ENCRYPTING, false)")
        )

        val settingsText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVault.kt"
        ).readText()
        val setupEncryptThumbs = settingsText.substringAfter("setupShowVaultEncryptThumbnails()")
        assertTrue(setupEncryptThumbs.contains("requireVaultPassword(verifyOnly = true)"))

        val encryptText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityVaultEncrypt.kt"
        ).readText()
        assertTrue(encryptText.contains("pickEncryptionDestinationAlbum("))

        // Encrypted-target pickers must blank plaintext covers before they reach the
        // loader's disk cache; only .bin/.fenc vault covers may load (RAM-only there).
        val pickDirectoryText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/PickDirectoryDialog.kt"
        ).readText()
        assertTrue(
            pickDirectoryText.contains("sanitizeEncryptedTargetThumbnail(")
        )
    }

}
