package org.fossify.gallery

import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.SECRETS_DIR_NAME
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.createVaultRoot
import org.fossify.gallery.helpers.disconnectVault
import org.fossify.gallery.helpers.findVaultRoot
import org.fossify.gallery.helpers.hasExistingVault
import org.fossify.gallery.helpers.isConfiguredVaultTemporarilyUnavailable
import org.fossify.gallery.helpers.isVaultDisconnected
import org.fossify.gallery.helpers.locateVaultRootOnDisk
import org.fossify.gallery.helpers.selectVaultWithoutUnlock
import org.fossify.gallery.helpers.setVaultRootLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VaultDisconnectTest : VaultTestBase() {

    private fun locateAppFile(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun disconnectVault_hidesVaultWithoutDeletingFiles_andReconnects() {
        val validHeaderBytes = "FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32)
        val customSecrets = File(tempRoot, "UsbVault/$SECRETS_DIR_NAME").apply { mkdirs() }
        val vaultHeader = File(customSecrets, VAULT_HEADER_FILE).apply { writeBytes(validHeaderBytes) }
        val encryptedPayload = File(customSecrets, "sample.bin").apply { writeBytes(byteArrayOf(7, 8, 9)) }

        CryptoManager.setVaultRootLocation(testContext, customSecrets)
        testContext.config.isHiddenPasswordProtectionOn = true
        testContext.config.hiddenPasswordHash = "argon2id_aes256_gcm"
        testContext.config.vaultWrappedKeyData = "salt:iv:cipher"
        testContext.config.isVaultBiometricEnabled = true
        testContext.config.vaultBiometricWrappedBundle = "bio_iv:bio_cipher"
        testContext.config.temporarilyShowHidden = true
        testContext.config.addEncryptedFolder(File(customSecrets, "album1").absolutePath)

        assertTrue(CryptoManager.hasExistingVault(testContext))
        assertEquals(customSecrets.absolutePath, CryptoManager.findVaultRoot(testContext)?.absolutePath)

        CryptoManager.disconnectVault(testContext)

        assertTrue(testContext.config.isVaultDisconnected)
        assertEquals("", testContext.config.vaultRootPath)
        assertEquals("", testContext.config.vaultWrappedKeyData)
        assertEquals("", testContext.config.hiddenPasswordHash)
        assertFalse(testContext.config.isHiddenPasswordProtectionOn)
        assertFalse(testContext.config.isVaultBiometricEnabled)
        assertEquals("", testContext.config.vaultBiometricWrappedBundle)
        assertFalse(testContext.config.temporarilyShowHidden)
        assertTrue(testContext.config.encryptedFolders.isEmpty())

        // Files remain intact on disk while vault discovery stays completely off.
        assertTrue(vaultHeader.isFile)
        assertTrue(encryptedPayload.isFile)
        assertNull(CryptoManager.findVaultRoot(testContext))
        assertNull(CryptoManager.locateVaultRootOnDisk(testContext, allowDeepScan = false))
        assertFalse(CryptoManager.hasExistingVault(testContext))
        assertFalse(CryptoManager.isConfiguredVaultTemporarilyUnavailable(testContext))

        // Reconnecting via selectVaultWithoutUnlock clears isVaultDisconnected and restores access.
        assertTrue(CryptoManager.selectVaultWithoutUnlock(testContext, customSecrets))
        assertFalse(testContext.config.isVaultDisconnected)
        assertTrue(CryptoManager.hasExistingVault(testContext))
        assertEquals(customSecrets.absolutePath, CryptoManager.findVaultRoot(testContext)?.absolutePath)

        // Creating a new vault after disconnecting also clears isVaultDisconnected.
        CryptoManager.disconnectVault(testContext)
        assertTrue(testContext.config.isVaultDisconnected)
        val freshTarget = File(tempRoot, "FreshVault")
        val recreated = CryptoManager.createVaultRoot(testContext, freshTarget)
        assertNotNull(recreated)
        assertFalse(testContext.config.isVaultDisconnected)
    }

    @Test
    fun disconnectVault_allowsDisconnectingUnavailableExternalVault() {
        val validHeaderBytes = "FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32)
        val externalVolume = File(tempRoot, "ExternalDrive")
        val externalSecrets = File(externalVolume, SECRETS_DIR_NAME).apply { mkdirs() }
        File(externalSecrets, VAULT_HEADER_FILE).writeBytes(validHeaderBytes)

        CryptoManager.setVaultRootLocation(testContext, externalSecrets)
        externalVolume.deleteRecursively()
        assertTrue(CryptoManager.isConfiguredVaultTemporarilyUnavailable(testContext))

        CryptoManager.disconnectVault(testContext)
        assertTrue(testContext.config.isVaultDisconnected)
        assertFalse(CryptoManager.isConfiguredVaultTemporarilyUnavailable(testContext))
        assertEquals("", testContext.config.vaultRootPath)
    }

    @Test
    fun disconnectVaultRequiresDeviceOwnerAndSitsAboveArchiveAndDelete() {
        val vaultSettings = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVault.kt"
        ).readText()
        val securitySettings = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultSecurity.kt"
        ).readText()
        val layoutText = locateAppFile("src/main/res/layout/activity_settings.xml").readText()
        val disconnectLayout = locateAppFile("src/main/res/layout/item_vault_disconnect.xml").readText()

        val disconnectBody = securitySettings
            .substringAfter("internal fun SettingsActivity.setupDisconnectVault()")
            .substringBefore("internal fun SettingsActivity.setupArchiveVault()")
        assertTrue(
            "Disconnecting the vault must verify the device owner and call disconnectVault",
            disconnectBody.contains("requireDeviceOwner {") &&
                disconnectBody.contains("CryptoManager.disconnectVault(this)") &&
                !disconnectBody.contains("deleteExistingVault")
        )

        val expectedVisibilityGate =
            "val hasConfiguredVault = vaultExists || CryptoManager.isConfiguredVaultTemporarilyUnavailable(this)"
        assertTrue(
            "Disconnect row must remain visible even when a custom/external vault is temporarily unavailable",
            vaultSettings.contains(expectedVisibilityGate) &&
                vaultSettings.contains("findViewById<View>(R.id.settings_disconnect_vault_holder)") &&
                vaultSettings.contains("?.beVisibleIf(hasStoragePermission && hasConfiguredVault)")
        )

        assertTrue(
            "item_vault_disconnect.xml must define settings_disconnect_vault_holder",
            disconnectLayout.contains("settings_disconnect_vault_holder")
        )

        val mgmtCard = layoutText
            .substringAfter("android:id=\"@+id/settings_vault_management_card\"")
            .substringBefore("<!-- CATEGORY 3:")
        val disconnectIdx = mgmtCard.indexOf("@layout/item_vault_disconnect")
        val archiveIdx = mgmtCard.indexOf("settings_archive_vault_holder")
        val deleteIdx = mgmtCard.indexOf("settings_empty_vault_holder")
        assertTrue(
            "Disconnect row must be in settings_vault_management_card above archive and delete",
            disconnectIdx > 0 && archiveIdx > disconnectIdx && deleteIdx > archiveIdx
        )

        val settingsActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivity.kt"
        ).readText()
        val actionRows = settingsActivity
            .substringAfter("internal val ACTION_ROW_IDS = setOf(")
            .substringBefore(")")
        assertTrue(
            "Disconnect row is an immediate action and must suppress the trailing chevron",
            actionRows.contains("R.id.settings_disconnect_vault_holder")
        )
    }
}
