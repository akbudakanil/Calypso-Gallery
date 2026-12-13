package org.fossify.gallery

import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.NativeVaultSession
import org.fossify.gallery.helpers.PROTECTION_PASSWORD
import org.fossify.gallery.helpers.vault.VaultKeyfileGenerator
import org.fossify.gallery.helpers.vault.VaultKeyfileParser
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest

class VaultKeyfileTest {

    @Before
    fun setUp() {
        CryptoManager.lockVault()
    }

    @After
    fun tearDown() {
        CryptoManager.lockVault()
    }

    private fun locateAppFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../app/$relativePath")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun keyxGeneratorAndParserRoundTripAndVerifyHash() {
        val generated = VaultKeyfileGenerator.generate()
        try {
            val xmlString = String(generated.xmlBytes, Charsets.UTF_8)
            assertTrue(xmlString.contains("<Version>2.0</Version>"))
            assertTrue(xmlString.contains("Hash=\""))

            val parsed = VaultKeyfileParser.parseStream(
                ByteArrayInputStream(generated.xmlBytes),
                "calypso-vault.keyx"
            )
            assertTrue(parsed is VaultKeyfileParser.KeyfileParseResult.Success)
            val success = parsed as VaultKeyfileParser.KeyfileParseResult.Success
            try {
                assertTrue(success.isKeyx)
                assertArrayEquals(generated.material, success.material)
            } finally {
                success.wipe()
            }
        } finally {
            generated.wipe()
        }
    }

    @Test
    fun keyxParserStripsWhitespaceAndRejectsCorruptedHashOrVersion() {
        val keyBytes = ByteArray(32) { (it * 3 + 5).toByte() }
        val keyHex = keyBytes.joinToString("") { "%02X".format(it) }
        val hashHex = MessageDigest.getInstance("SHA-256").digest(keyBytes)
            .take(4).joinToString("") { "%02X".format(it) }

        val spacedXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <KeyFile>
                <Meta><Version>2.0</Version></Meta>
                <Key><Data Hash="$hashHex">
                    ${keyHex.substring(0, 32)}
                    ${keyHex.substring(32)}
                </Data></Key>
            </KeyFile>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val validResult = VaultKeyfileParser.parseStream(ByteArrayInputStream(spacedXml), null)
        assertTrue(validResult is VaultKeyfileParser.KeyfileParseResult.Success)
        val ok = validResult as VaultKeyfileParser.KeyfileParseResult.Success
        assertArrayEquals(keyBytes, ok.material)
        ok.wipe()

        val badHashXml = String(spacedXml, Charsets.UTF_8).replace(hashHex, "DEADBEEF")
        val badHashRes = VaultKeyfileParser.parseStream(
            ByteArrayInputStream(badHashXml.toByteArray(Charsets.UTF_8)),
            "test.keyx"
        )
        assertTrue(badHashRes is VaultKeyfileParser.KeyfileParseResult.ParseError)

        val badVersionXml = String(spacedXml, Charsets.UTF_8)
            .replace("<Version>2.0</Version>", "<Version>1.0</Version>")
        val badVerRes = VaultKeyfileParser.parseStream(
            ByteArrayInputStream(badVersionXml.toByteArray(Charsets.UTF_8)),
            "test.keyx"
        )
        assertTrue(badVerRes is VaultKeyfileParser.KeyfileParseResult.ParseError)
    }

    @Test
    fun keyxParserRejectsEmptyOversizedAndMalformedXmlWithoutFallback() {
        val empty = VaultKeyfileParser.parseStream(ByteArrayInputStream(ByteArray(0)), "empty.keyx")
        assertTrue(empty is VaultKeyfileParser.KeyfileParseResult.EmptyFile)

        val malformedKeyx = VaultKeyfileParser.parseStream(
            ByteArrayInputStream("not xml bytes".toByteArray(Charsets.UTF_8)),
            "broken.keyx"
        )
        assertTrue(malformedKeyx is VaultKeyfileParser.KeyfileParseResult.ParseError)

        val oversized = ("<KeyFile><Meta><Version>2.0</Version></Meta><Key><Data>" +
            "A".repeat(70_000) + "</Data></Key></KeyFile>").toByteArray(Charsets.UTF_8)
        val oversizedRes = VaultKeyfileParser.parseStream(ByteArrayInputStream(oversized), "huge.keyx")
        assertTrue(oversizedRes is VaultKeyfileParser.KeyfileParseResult.ParseError)
    }

    @Test
    fun arbitraryFileUsesStreamingSha256AndReportsLength() {
        val payload = ByteArray(140_000) { (it % 251).toByte() }
        val expected = MessageDigest.getInstance("SHA-256").digest(payload)

        val result = VaultKeyfileParser.parseStream(ByteArrayInputStream(payload), "photo.jpg")
        assertTrue(result is VaultKeyfileParser.KeyfileParseResult.Success)
        val ok = result as VaultKeyfileParser.KeyfileParseResult.Success
        try {
            assertFalse(ok.isKeyx)
            assertEquals(payload.size.toLong(), ok.byteLength)
            assertArrayEquals(expected, ok.material)
        } finally {
            ok.wipe()
        }

        val small = ByteArray(14) { 7 }
        val smallRes = VaultKeyfileParser.parseStream(ByteArrayInputStream(small), "tiny.bin")
        assertTrue(smallRes is VaultKeyfileParser.KeyfileParseResult.Success)
        val smallOk = smallRes as VaultKeyfileParser.KeyfileParseResult.Success
        assertTrue(smallOk.byteLength < VaultKeyfileParser.SMALL_FILE_WARNING_THRESHOLD_BYTES)
        smallOk.wipe()
    }

    @Test
    fun nativeCompositeKdfCreatesUnlocksVerifiesAndRewrapsCorrectly() {
        val pwd = "correct-horse-battery".toByteArray(Charsets.UTF_8)
        val keyfileA = ByteArray(32) { (it + 1).toByte() }
        val keyfileB = ByteArray(32) { (it + 99).toByte() }

        val headerWithKeyfile = NativeVaultSession.createOrUpdateVaultHeaderWithKeyfileNative(
            pwd,
            keyfileA,
            65_536,
            2,
            1,
            PROTECTION_PASSWORD,
            true
        )
        assertTrue(NativeVaultSession.isSessionUnlockedNative())
        CryptoManager.lockVault()

        // Missing or wrong keyfile fails even with right password
        assertFalse(NativeVaultSession.unlockVaultHeaderNative(headerWithKeyfile, pwd))
        assertFalse(NativeVaultSession.unlockVaultHeaderWithKeyfileNative(headerWithKeyfile, pwd, keyfileB))
        assertFalse(NativeVaultSession.verifyVaultSecretWithKeyfileNative(headerWithKeyfile, pwd, keyfileB))

        // Correct password + keyfileA succeeds
        assertTrue(NativeVaultSession.verifyVaultSecretWithKeyfileNative(headerWithKeyfile, pwd, keyfileA))
        assertTrue(NativeVaultSession.unlockVaultHeaderWithKeyfileNative(headerWithKeyfile, pwd, keyfileA))
        assertTrue(NativeVaultSession.isSessionUnlockedNative())

        // Rewrap KDF preserving keyfileA
        val rewrapped = NativeVaultSession.rewrapVaultHeaderWithKeyfileNative(
            headerWithKeyfile,
            pwd,
            keyfileA,
            65_536,
            3,
            1,
            PROTECTION_PIN
        )
        assertNotNull(rewrapped)
        CryptoManager.lockVault()
        assertTrue(NativeVaultSession.unlockVaultHeaderWithKeyfileNative(rewrapped!!, pwd, keyfileA))
        assertFalse(NativeVaultSession.unlockVaultHeaderNative(rewrapped, pwd))
    }

    @Test
    fun securityContractsForPlausibleDeniabilityCliIsolationAndLifecycleHold() {
        val storageSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/vault/VaultKeyfileStorage.kt"
        ).readText()
        val configSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/Config.kt").readText()
        assertFalse(storageSrc.contains("hasKeyfile"))
        assertTrue(
            "Only the hide-when-not-selected display preference may use putBoolean; " +
                "no keyfile-usage flag may be stored",
            storageSrc.split("putBoolean").size == 2 &&
                storageSrc.contains("putBoolean(PREF_HIDE_KEYFILE_FACTOR_WHEN_NOT_SELECTED, hidden)")
        )
        assertFalse(configSrc.contains("hasKeyfile"))

        val cliBridgeSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/CliBridgeManager.kt").readText()
        assertFalse(cliBridgeSrc.contains("keyfile", ignoreCase = true))
        assertFalse(cliBridgeSrc.contains(".keyx", ignoreCase = true))

        val settingsKeyfileSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        assertTrue(settingsKeyfileSrc.contains("allowBiometrics = false"))

        val sessionMgrSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultSessionManager.kt"
        ).readText()
        val screenOffBlock = sessionMgrSrc
            .substringAfter("fun onScreenOff(")
            .substringBefore("fun onForegroundOperationEnded(")
        assertTrue(screenOffBlock.contains("externalSafPickerActive = false"))
        assertTrue(screenOffBlock.contains("wipeRamKeysPreservingSession"))
    }

    @Test
    fun keyxParserRejectsDoctypeAndEntityPayloadsAndGuardsOptionalXmlFeatures() {
        val valid = VaultKeyfileGenerator.generate()
        try {
            val xml = String(valid.xmlBytes, Charsets.UTF_8)
            val withDoctype = xml.replace(
                "<KeyFile>",
                "<!DOCTYPE KeyFile [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><KeyFile>"
            )
            val doctypeRes = VaultKeyfileParser.parseStream(
                ByteArrayInputStream(withDoctype.toByteArray(Charsets.UTF_8)),
                "evil.keyx"
            )
            assertTrue(doctypeRes is VaultKeyfileParser.KeyfileParseResult.ParseError)

            val withEntity = xml.replace("<KeyFile>", "<!ENTITY custom \"abc\"><KeyFile>")
            val entityRes = VaultKeyfileParser.parseStream(
                ByteArrayInputStream(withEntity.toByteArray(Charsets.UTF_8)),
                "entity.keyx"
            )
            assertTrue(entityRes is VaultKeyfileParser.KeyfileParseResult.ParseError)
        } finally {
            valid.wipe()
        }

        val parserSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/vault/VaultKeyfileParser.kt"
        ).readText()
        assertTrue(parserSrc.contains("<!DOCTYPE"))
        val factoryLines = parserSrc.lines().filter { line ->
            line.contains("isXIncludeAware =") || line.contains("setFeature(")
        }
        assertTrue(factoryLines.isNotEmpty())
        assertTrue(factoryLines.all { it.contains("runCatching") })
    }

    @Test
    fun settingsKeyfileAbandonedFlowsReturnToManagingModalWithoutReauth() {
        val settingsSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        // No abandoned confirmation/selection path may finish the authenticated
        // session (which would drop the user back in Settings); each reopens the
        // modal it was launched from, keeping the verified secret alive.
        assertFalse(settingsSrc.contains("onCancelled = onDone"))
        assertFalse(settingsSrc.contains("onCancel = onDone"))
        assertFalse(settingsSrc.contains("onNegative = onDone"))
        assertTrue(
            "ReplaceCreate/ReplacePick picker+confirm cancels and Remove return must reopen management",
            settingsSrc.split("openSettingsManageKeyfileModal(").size - 1 >= 6
        )
        assertTrue(settingsSrc.split("openSettingsAddKeyfileModal(").size - 1 >= 3)
        assertTrue(settingsSrc.contains("onReturnToManage"))
        assertTrue(settingsSrc.contains("onNegative = onReturnToManage"))
    }

    @Test
    fun keyfileDialogsIgnoreOutsideTapsButStayBackCancelable() {
        val builderSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfileModalViewBuilder.kt"
        ).readText()
        assertTrue(builderSrc.contains("setCanceledOnTouchOutside(false)"))
        assertFalse(builderSrc.contains("setCanceledOnTouchOutside(true)"))
        assertTrue(builderSrc.contains(".setCancelable(true)"))

        val pickerSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfilePickerHelper.kt"
        ).readText()
        assertFalse(pickerSrc.contains("canceledOnTouchOutside = true"))
        assertTrue(pickerSrc.contains("canceledOnTouchOutside = false"))

        val modalSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/VaultKeyfileModalDialog.kt"
        ).readText()
        assertTrue(modalSrc.contains("canceledOnTouchOutside = false"))
        assertFalse(modalSrc.contains("canceledOnTouchOutside = true"))

        val settingsSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        assertFalse(settingsSrc.contains("canceledOnTouchOutside = true"))
    }
}
