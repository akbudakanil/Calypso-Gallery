package org.fossify.gallery

import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.NativeVaultSession
import org.fossify.gallery.helpers.PROTECTION_PASSWORD
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.createVaultRoot
import org.fossify.gallery.helpers.encryptStreamToDirectory
import org.fossify.gallery.helpers.getOrCreateDefaultHiddenAlbum
import org.fossify.gallery.helpers.isCurrentVaultSecret
import org.fossify.gallery.helpers.openDecryptedContentStream
import org.fossify.gallery.helpers.rewrapVaultHeaderForKeyfileChange
import org.fossify.gallery.helpers.rewrapVaultHeaderWithCurrentKdf
import org.fossify.gallery.helpers.unlockWithSecret
import org.fossify.gallery.helpers.vault.VaultKeyfileGenerator
import org.fossify.gallery.helpers.vault.VaultKeyfileParser
import org.fossify.gallery.helpers.vault.VaultKeyfileStorage
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * End-to-end Android keyfile lifecycle, KeePassXC `.keyx` interoperability, and
 * 11-locale translation completeness tests (ADR 0012 Phase 3/4 app-side verification).
 */
class VaultKeyfileEndToEndTest : VaultTestBase() {

    private fun locateRepoFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../$relativePath")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun usableDocPathRejectsBareMediaIdsButKeepsRealPaths() {
        // Media/Downloads providers whose document id is a bare numeric id
        // ("image:12345" -> "12345") must not shadow the real DISPLAY_NAME,
        // otherwise a picked photo shows as a random number instead of its name.
        assertNull(VaultKeyfileStorage.usableDocPath("12345"))
        assertNull(VaultKeyfileStorage.usableDocPath("98765"))
        assertNull(VaultKeyfileStorage.usableDocPath(""))
        assertNull(VaultKeyfileStorage.usableDocPath(null))
        // Real storage paths and plain file names stay usable as labels.
        assertEquals("Download/calypso-vault.keyx", VaultKeyfileStorage.usableDocPath("Download/calypso-vault.keyx"))
        assertEquals("DCIM/Camera/IMG_0001.jpg", VaultKeyfileStorage.usableDocPath("DCIM/Camera/IMG_0001.jpg"))
        assertEquals("calypso-vault.keyx", VaultKeyfileStorage.usableDocPath("calypso-vault.keyx"))
        assertEquals("12345.jpg", VaultKeyfileStorage.usableDocPath("12345.jpg"))
    }

    @Test
    fun endToEndKeyfileAddRotateRemovePreservesMediaAndUpdatesCredentials() {
        val password = "vault-e2e-password!".toCharArray()
        val vaultParent = File(tempRoot, "vault_parent").apply { mkdirs() }
        val vaultRoot = requireNotNull(CryptoManager.createVaultRoot(testContext, vaultParent))
        testContext.config.cachedStdArgon2Ms = 200
        testContext.config.hiddenPasswordHash = "argon2id_aes256_gcm"
        testContext.config.hiddenProtectionType = PROTECTION_PASSWORD
        testContext.config.isHiddenPasswordProtectionOn = true
        val secretBytes = NativeVaultSession.secretCharsToUtf8Bytes(password)
        val initialHeader = try {
            NativeVaultSession.createOrUpdateVaultHeaderNative(
                secretBytes,
                65536,
                3,
                2,
                PROTECTION_PASSWORD,
                true
            )
        } finally {
            secretBytes.fill(0)
        }
        File(vaultRoot, VAULT_HEADER_FILE).writeBytes(initialHeader)
        assertTrue(CryptoManager.isVaultUnlocked)

        val album = requireNotNull(CryptoManager.getOrCreateDefaultHiddenAlbum(testContext))
        val plainBytes = ByteArray(1024 * 64 + 321) { (it * 13 + 7).toByte() }
        val encFile = requireNotNull(
            CryptoManager.encryptStreamToDirectory(
                context = testContext,
                inputStream = ByteArrayInputStream(plainBytes),
                targetDir = album,
                originalName = "secret-photo.jpg",
                contentLength = plainBytes.size.toLong()
            )
        )

        fun assertMediaDecryptsIdentically() {
            val meta = CryptoManager.readMetadata(encFile)
            assertNotNull(meta)
            val decrypted = CryptoManager.openDecryptedContentStream(encFile, 0L, meta!!)!!.use { it.readBytes() }
            assertArrayEquals(plainBytes, decrypted)
        }
        assertMediaDecryptsIdentically()

        // 1. Add keyfile A via header-only rewrap
        val keyfileA = VaultKeyfileGenerator.generate()
        try {
            assertTrue(CryptoManager.rewrapVaultHeaderForKeyfileChange(testContext, password, keyfileA.material))
            CryptoManager.lockVault()
            assertFalse(CryptoManager.isVaultUnlocked)

            assertFalse(CryptoManager.unlockWithSecret(testContext, password, null))
            val wrongKeyfile = ByteArray(32) { 0x5A }
            assertFalse(CryptoManager.unlockWithSecret(testContext, password, wrongKeyfile))
            assertTrue(CryptoManager.unlockWithSecret(testContext, password, keyfileA.material))
            assertTrue(CryptoManager.isVaultUnlocked)
            assertMediaDecryptsIdentically()

            // Decision log #5: same password string with different/missing keyfile is a different credential
            assertTrue(CryptoManager.isCurrentVaultSecret(testContext, password, keyfileA.material))
            assertFalse(CryptoManager.isCurrentVaultSecret(testContext, password, null))
            assertFalse(CryptoManager.isCurrentVaultSecret(testContext, password, wrongKeyfile))

            // KDF rewrap preserves keyfile A
            assertTrue(CryptoManager.rewrapVaultHeaderWithCurrentKdf(testContext, password, keyfileA.material))
            CryptoManager.lockVault()
            assertFalse(CryptoManager.unlockWithSecret(testContext, password, null))
            assertTrue(CryptoManager.unlockWithSecret(testContext, password, keyfileA.material))

            // 2. Rotate to keyfile B
            val keyfileB = VaultKeyfileGenerator.generate()
            try {
                assertTrue(CryptoManager.rewrapVaultHeaderForKeyfileChange(testContext, password, keyfileB.material))
                CryptoManager.lockVault()
                assertFalse(CryptoManager.unlockWithSecret(testContext, password, keyfileA.material))
                assertTrue(CryptoManager.unlockWithSecret(testContext, password, keyfileB.material))
                assertMediaDecryptsIdentically()

                // 3. Remove keyfile (back to password-only)
                assertTrue(CryptoManager.rewrapVaultHeaderForKeyfileChange(testContext, password, null))
                CryptoManager.lockVault()
                assertFalse(CryptoManager.unlockWithSecret(testContext, password, keyfileB.material))
                assertTrue(CryptoManager.unlockWithSecret(testContext, password, null))
                assertMediaDecryptsIdentically()
            } finally {
                keyfileB.wipe()
            }
        } finally {
            keyfileA.wipe()
            password.fill('\u0000')
        }
    }

    @Test
    fun keepassXcFormattedMultilineKeyxInteroperatesCleanly() {
        val rawKey = ByteArray(32) { (0xA0 + it).toByte() }
        val hexGrouped = rawKey.joinToString("") { "%02x".format(it) }
            .chunked(8)
            .joinToString(" ")
        val keepassXcXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <KeyFile>
                <Meta>
                    <Version>2.0</Version>
                </Meta>
                <Key>
                    <Data Hash="D4C52E11">
                        ${hexGrouped.substring(0, 35)}
                        ${hexGrouped.substring(36)}
                    </Data>
                </Key>
            </KeyFile>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        // With mismatched Hash attribute, strict verification rejects before Argon2id
        val rejected = VaultKeyfileParser.parseStream(ByteArrayInputStream(keepassXcXml), "keepassxc.keyx")
        assertTrue(rejected is VaultKeyfileParser.KeyfileParseResult.ParseError)

        // With matching SHA-256 prefix Hash, multiline space-grouped KeePassXC payload parses cleanly
        val expectedHash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(rawKey).take(4).joinToString("") { "%02X".format(it) }
        val validXml = String(keepassXcXml, Charsets.UTF_8).replace("D4C52E11", expectedHash)
        val accepted = VaultKeyfileParser.parseStream(
            ByteArrayInputStream(validXml.toByteArray(Charsets.UTF_8)),
            "keepassxc.keyx"
        )
        assertTrue(accepted is VaultKeyfileParser.KeyfileParseResult.Success)
        val ok = accepted as VaultKeyfileParser.KeyfileParseResult.Success
        try {
            assertTrue(ok.isKeyx)
            assertArrayEquals(rawKey, ok.material)
        } finally {
            ok.wipe()
        }
    }

    @Test
    fun allElevenAuditedLocalesAndBlindTestDocsContainAllAdr0012Strings() {
        val requiredKeys = listOf(
            "require_password_after_reboot",
            "vault_keyfile_title",
            "vault_keyfile_setup_title",
            "vault_keyfile_loss_warning_title",
            "vault_keyfile_loss_warning_body",
            "vault_keyfile_create_title",
            "vault_keyfile_create_sub",
            "vault_keyfile_pick_title",
            "vault_keyfile_pick_sub",
            "vault_keyfile_remember_all",
            "vault_keyfile_remember_short",
            "vault_keyfile_remember_security_note",
            "vault_keyfile_selected_title",
            "vault_keyfile_selected_note_create",
            "vault_keyfile_replace_create_title",
            "vault_keyfile_replace_pick_title",
            "vault_keyfile_replace_sub",
            "vault_keyfile_remove_title",
            "vault_keyfile_remove_sub_create",
            "vault_keyfile_remove_sub_change",
            "vault_keyfile_remove_sub_settings",
            "vault_keyfile_unlock_hint",
            "vault_keyfile_remembered_unreachable",
            "vault_wrong_password_or_keyfile",
            "vault_wrong_pin_or_keyfile",
            "vault_keyfile_change_keep_title",
            "vault_keyfile_change_keep_sub",
            "vault_keyfile_add_title",
            "vault_keyfile_manage_title",
            "vault_keyfile_verified_with_current",
            "vault_keyfile_remove_confirm_title",
            "vault_keyfile_remove_confirm_body",
            "vault_keyfile_remove_confirm_action",
            "vault_keyfile_updated_success",
            "vault_keyfile_forget_location_done",
            "vault_keyfile_biometric_bypass_note",
            "vault_keyfile_small_title",
            "vault_keyfile_small_body",
            "vault_keyfile_small_continue",
            "vault_keyfile_read_error_title",
            "vault_keyfile_empty_file_body",
            "vault_keyfile_parse_error_body",
            "vault_keyfile_change_removed_note",
            "vault_keyfile_done",
            "vault_keyfile_remember_note_toggle_desc",
            "vault_keyfile_change_footer_note"
        )

        val xmlDirs = listOf(
            "values",
            "values-tr",
            "values-az",
            "values-de",
            "values-es",
            "values-b+es+419",
            "values-es-rUS",
            "values-ja",
            "values-nb-rNO",
            "values-nn",
            "values-zh-rTW"
        )
        val factory = DocumentBuilderFactory.newInstance()
        for (dir in xmlDirs) {
            val xmlFile = locateRepoFile("app/src/main/res/$dir/strings.xml")
            val doc = factory.newDocumentBuilder().parse(xmlFile)
            val nodes = doc.getElementsByTagName("string")
            val map = HashMap<String, String>()
            for (i in 0 until nodes.length) {
                val elem = nodes.item(i) as org.w3c.dom.Element
                map[elem.getAttribute("name")] = elem.textContent.orEmpty()
            }
            for (key in requiredKeys) {
                val value = map[key]
                assertNotNull("Missing key '$key' in $dir/strings.xml", value)
                assertTrue("Empty key '$key' in $dir/strings.xml", value!!.isNotBlank())
            }
            assertTrue(
                "Missing %1\$d placeholder in $dir vault_keyfile_small_title",
                map["vault_keyfile_small_title"]!!.contains("%1\$d")
            )
            assertTrue(
                "Missing %1\$d placeholder in $dir vault_keyfile_small_body",
                map["vault_keyfile_small_body"]!!.contains("%1\$d")
            )
            assertEquals(46, requiredKeys.size)
        }

        val mdFiles = listOf(
            "translation-blind-tests/az/az_translation_comparison.md",
            "translation-blind-tests/de/de_translation_comparison.md",
            "translation-blind-tests/es/es_translation_comparison.md",
            "translation-blind-tests/es/b+es+419_translation_comparison.md",
            "translation-blind-tests/es/es-rUS_translation_comparison.md",
            "translation-blind-tests/ja/ja_translation_comparison.md",
            "translation-blind-tests/no/nb-rNO_translation_comparison.md",
            "translation-blind-tests/no/nn_translation_comparison.md",
            "translation-blind-tests/zh-rTW/zh-rTW_translation_comparison.md"
        )
        for (rel in mdFiles) {
            val mdText = locateRepoFile(rel).readText(Charsets.UTF_8)
            for (key in requiredKeys) {
                assertTrue("Missing key '$key' in $rel", mdText.contains("`$key`"))
            }
        }
    }
}
