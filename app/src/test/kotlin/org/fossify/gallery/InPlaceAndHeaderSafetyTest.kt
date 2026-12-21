package org.fossify.gallery

import org.fossify.gallery.dialogs.deleteSkippedCryptoSourcesBlocking
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.InPlaceMetadataSanitizer
import org.fossify.gallery.helpers.SECRETS_DIR_NAME
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.arePlainAndEncryptedIdentical
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.isValidVaultHeader
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.readParsedVaultHeader
import org.fossify.gallery.helpers.setVaultRootLocation
import org.fossify.gallery.helpers.writeVaultHeader
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.SecureRandom

private const val TEST_KDF_MEM_KB = 65_536
private const val TEST_KDF_ITERATIONS = 3
private const val TEST_KDF_PARALLELISM = 4
private const val TEST_KEY_LEN = 32
private const val TEST_SALT_LEN = 16
private const val TEST_IV_LEN = 12
private const val TEST_WRAPPED_LEN = 48
private const val FAST_SAMPLE_COLLISION_SIZE = 8 * 1024 * 1024
private const val COLLISION_MIDDLE_OFFSET = 1024 * 1024
private const val EXPECTED_SANITIZED_LEN = 4096L

class InPlaceAndHeaderSafetyTest : VaultTestBase() {

    private fun locate(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun writeVaultHeader_recoversInterruptedTmpWithoutVaultLockout() {
        val vaultDir = File(tempRoot, "HeaderHeal/$SECRETS_DIR_NAME").apply { mkdirs() }
        val headerFile = File(vaultDir, VAULT_HEADER_FILE)
        val tmpFile = File(vaultDir, "$VAULT_HEADER_FILE.tmp")
        val random = SecureRandom()

        CryptoManager.writeVaultHeader(
            headerFile = headerFile,
            salt = ByteArray(TEST_SALT_LEN).also { random.nextBytes(it) },
            memoryKb = TEST_KDF_MEM_KB,
            iterations = TEST_KDF_ITERATIONS,
            parallelism = TEST_KDF_PARALLELISM,
            ivPdk = ByteArray(TEST_IV_LEN).also { random.nextBytes(it) },
            wrappedVmK = ByteArray(TEST_WRAPPED_LEN).also { random.nextBytes(it) },
            ivVmk = ByteArray(TEST_IV_LEN).also { random.nextBytes(it) },
            wrappedKeyring = ByteArray(TEST_WRAPPED_LEN).also { random.nextBytes(it) }
        )
        val validBytes = headerFile.readBytes()
        assertFalse(tmpFile.exists())

        // Case 1: Crash left valid .vault.tmp and missing .vault
        Files.move(headerFile.toPath(), tmpFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        assertFalse(headerFile.exists())
        assertTrue(CryptoManager.isValidVaultHeader(headerFile))
        assertTrue(headerFile.isFile)
        assertFalse(tmpFile.exists())
        assertArrayEquals(validBytes, headerFile.readBytes())

        // Case 2: Crash left 0-byte truncated .vault alongside valid .vault.tmp
        tmpFile.writeBytes(validBytes)
        headerFile.writeBytes(ByteArray(0))
        val parsed = readParsedVaultHeader(headerFile)
        assertNotNull(parsed)
        parsed?.wipe()
        assertFalse(tmpFile.exists())
        assertArrayEquals(validBytes, headerFile.readBytes())

        // Case 3: Valid .vault already committed alongside corrupt .vault.tmp
        tmpFile.writeBytes("corrupt".toByteArray(Charsets.US_ASCII))
        assertTrue(CryptoManager.isValidVaultHeader(headerFile))
        assertFalse(tmpFile.exists())
        assertArrayEquals(validBytes, headerFile.readBytes())
    }

    @Test
    fun recoverInterruptedBackups_restoresTruncatedTargetAndClearTempSkipsActiveRun() {
        val cacheDir = File(tempRoot, "app_cache").apply { mkdirs() }
        val ctx = object : android.content.ContextWrapper(testContext) {
            override fun getCacheDir(): File = cacheDir
            override fun getApplicationContext(): android.content.Context = this
            override fun getSharedPreferences(name: String?, mode: Int) =
                testContext.getSharedPreferences(name, mode)
            override fun getFilesDir(): File = testContext.filesDir
            override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
                testContext.checkPermission(permission, pid, uid)
            override fun getPackageName(): String = testContext.packageName
        }

        val target = File(tempRoot, "photo.jpg")
        val originalBytes = "intact-original-image-payload".toByteArray(Charsets.UTF_8)
        target.writeBytes(originalBytes)

        val stagingDir = File(cacheDir, InPlaceMetadataSanitizer.STAGING_DIR_NAME).apply { mkdirs() }
        val backupFile = File(stagingDir, ".calypso_meta_bak_crash1").apply { writeBytes(originalBytes) }
        val sidecarFile = File(stagingDir, ".calypso_meta_bak_crash1.target").apply {
            writeText("${target.absolutePath}\n$EXPECTED_SANITIZED_LEN\n")
        }
        // Simulate process death mid-overwrite leaving truncated bytes at target
        target.writeBytes(byteArrayOf(1, 2, 3))

        // While metadata-sanitize owns ForegroundOperationRegistry, clearTemp must NOT wipe active backups
        ForegroundOperationRegistry.withOperation(ctx, InPlaceMetadataSanitizer.OPERATION_OWNER) {
            InPlaceMetadataSanitizer.clearTemp(ctx)
            assertTrue("Active sanitize staging must survive clearTemp", backupFile.exists())
            assertTrue("Active sanitize sidecar must survive clearTemp", sidecarFile.exists())
        }

        // Once idle, clearTemp must recover the interrupted backup into target before removing stagingDir
        InPlaceMetadataSanitizer.clearTemp(ctx)
        assertArrayEquals(originalBytes, target.readBytes())
        assertFalse(stagingDir.exists())
    }

    @Test
    fun deleteSkippedCryptoSourcesBlocking_refusesWipeOnFastSamplingCollision() {
        val random = SecureRandom()
        val masterKey = ByteArray(TEST_KEY_LEN).also { random.nextBytes(it) }
        val vaultRoot = File(tempRoot, "CollisionVault/$SECRETS_DIR_NAME").apply { mkdirs() }
        File(vaultRoot, VAULT_HEADER_FILE).writeBytes(
            "FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(TEST_KEY_LEN)
        )
        setMasterKey(masterKey)
        CryptoManager.setVaultRootLocation(testContext, vaultRoot)
        val album = CryptoManager.createHiddenPhysicalAlbum(testContext, "CollisionAlbum")!!

        // Construct two 1 MiB payloads identical at all 5 fast-sample windows (0, 1/4, 1/2, 3/4, end)
        // but differing at byte 160 KiB between sample 0 and sample 1.
        val basePayload = ByteArray(FAST_SAMPLE_COLLISION_SIZE) { (it and 0x7F).toByte() }
        val collidingSourcePayload = basePayload.copyOf().also {
            it[COLLISION_MIDDLE_OFFSET] = (it[COLLISION_MIDDLE_OFFSET].toInt() xor 0x55).toByte()
        }

        val encTarget = encryptBytesForTest(album, "clip.mp4", basePayload)
        val plainDir = File(tempRoot, "PlainClips").apply { mkdirs() }
        val plainSource = File(plainDir, "clip.mp4").apply { writeBytes(collidingSourcePayload) }

        // Confirm that fastSampling=true would consider them identical, whereas full check detects difference
        assertTrue(
            CryptoManager.arePlainAndEncryptedIdentical(
                plainFile = plainSource,
                encryptedFile = encTarget,
                verifyIntegrity = false,
                fastSampling = true
            )
        )

        val deleted = deleteSkippedCryptoSourcesBlocking(
            context = testContext,
            skippedFiles = listOf(plainSource),
            identicalTargetMap = mapOf(plainSource.absolutePath to encTarget)
        )
        assertEquals("Colliding non-identical source must NOT be wiped", 0, deleted)
        assertTrue("Non-identical source file must stay intact on disk", plainSource.isFile)
        assertArrayEquals(collidingSourcePayload, plainSource.readBytes())

        // Truly identical source IS deleted when verified bit-for-bit
        val trueDuplicate = File(plainDir, "exact_clip.mp4").apply { writeBytes(basePayload) }
        val deletedExact = deleteSkippedCryptoSourcesBlocking(
            context = testContext,
            skippedFiles = listOf(trueDuplicate),
            identicalTargetMap = mapOf(trueDuplicate.absolutePath to encTarget)
        )
        assertEquals(1, deletedExact)
        assertFalse(trueDuplicate.exists())
    }

    @Test
    fun inPlaceWriteAndPreCommitVerificationContractsHold() {
        val editActivity = locate(
            "src/main/kotlin/org/fossify/gallery/activities/EditActivity.kt"
        ).readText()
        val cryptoHeader = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerHeader.kt"
        ).readText()
        val fileDecrypt = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFileDecrypt.kt"
        ).readText()
        val transferActions = locate(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityTransferActions.kt"
        ).readText()

        assertTrue(editActivity.contains("SafeImageWriteHelper.saveEditedBitmapAtomically"))
        assertFalse(
            "Vault header write must never fall back to non-atomic copyTo overwrite",
            cryptoHeader.contains("copyTo(headerFile")
        )
        val decryptSizeCheckIdx = fileDecrypt.indexOf("verifyDecryptedFileLength(staging, meta.originalSize")
        val decryptCommitIdx = fileDecrypt.indexOf("AtomicStaging.commit(staging, outFile")
        assertTrue(
            "Decrypted staging size must be verified before AtomicStaging.commit",
            decryptSizeCheckIdx in 0 until decryptCommitIdx
        )
        val plainVerifyIdx = transferActions.indexOf("stageAndVerifyPlainCopy(")
        val plainCommitIdx = transferActions.indexOf("AtomicStaging.commit(plainStaging, targetFile")
        assertTrue(
            "Mixed-batch plain copy must verify staging before AtomicStaging.commit",
            plainVerifyIdx in 0 until plainCommitIdx
        )
        assertFalse(
            "Failed post-commit wipe of overwrite targetFile must not remain in mixed-batch plain copy",
            transferActions.contains("CryptoManager.secureWipeAndDeleteFile(this, targetFile)")
        )
    }
}
