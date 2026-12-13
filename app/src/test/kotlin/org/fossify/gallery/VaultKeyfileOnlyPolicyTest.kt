package org.fossify.gallery

import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.NativeVaultSession
import org.fossify.gallery.helpers.PROTECTION_PASSWORD
import org.fossify.gallery.helpers.VaultCredentialPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * ADR 0012 Phase 3.5 (revised D1): keyfile-only vaults. The 4-character floor is
 * lifted per attempt while a keyfile is included; removal (never replacement) from
 * a sub-4-character secret is refused.
 */
class VaultKeyfileOnlyPolicyTest {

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
    fun lengthFloorAppliesOnlyWithoutKeyfile() {
        // Without a keyfile the historical floor stands for every shorter length.
        assertFalse(VaultCredentialPolicy.isSecretLengthAllowed(0, hasKeyfile = false))
        assertFalse(VaultCredentialPolicy.isSecretLengthAllowed(1, hasKeyfile = false))
        assertFalse(VaultCredentialPolicy.isSecretLengthAllowed(3, hasKeyfile = false))
        assertTrue(VaultCredentialPolicy.isSecretLengthAllowed(4, hasKeyfile = false))
        assertTrue(VaultCredentialPolicy.isSecretLengthAllowed(12, hasKeyfile = false))
        // With a keyfile included, any length (empty included) may be submitted.
        assertTrue(VaultCredentialPolicy.isSecretLengthAllowed(0, hasKeyfile = true))
        assertTrue(VaultCredentialPolicy.isSecretLengthAllowed(1, hasKeyfile = true))
        assertTrue(VaultCredentialPolicy.isSecretLengthAllowed(3, hasKeyfile = true))
    }

    @Test
    fun removalGuardRequiresAtLeastFourCharacters() {
        assertFalse(VaultCredentialPolicy.canRemoveKeyfile(0))
        assertFalse(VaultCredentialPolicy.canRemoveKeyfile(2))
        assertFalse(VaultCredentialPolicy.canRemoveKeyfile(3))
        assertTrue(VaultCredentialPolicy.canRemoveKeyfile(4))
        assertTrue(VaultCredentialPolicy.canRemoveKeyfile(9))
    }

    @Test
    fun weakWarningPreservedForEveryNonEmptySecret() {
        // Empty secret with a keyfile: never the weak dialog (dedicated dialog owns it).
        assertFalse(VaultCredentialPolicy.shouldShowWeakSecretWarning(0, hasKeyfile = true, isWeak = true))
        // 1-3 characters normally evaluate as weak and keep the warning, keyfile or not:
        // the weak warning is independent of the lifted length toast.
        assertTrue(VaultCredentialPolicy.shouldShowWeakSecretWarning(1, hasKeyfile = true, isWeak = true))
        assertTrue(VaultCredentialPolicy.shouldShowWeakSecretWarning(3, hasKeyfile = true, isWeak = true))
        assertTrue(VaultCredentialPolicy.shouldShowWeakSecretWarning(3, hasKeyfile = false, isWeak = true))
        // At least 4 characters keep the existing weak behaviour, keyfile or not.
        assertTrue(VaultCredentialPolicy.shouldShowWeakSecretWarning(4, hasKeyfile = true, isWeak = true))
        assertTrue(VaultCredentialPolicy.shouldShowWeakSecretWarning(6, hasKeyfile = false, isWeak = true))
        // A non-weak secret never warns.
        assertFalse(VaultCredentialPolicy.shouldShowWeakSecretWarning(6, hasKeyfile = true, isWeak = false))
        assertFalse(VaultCredentialPolicy.shouldShowWeakSecretWarning(2, hasKeyfile = true, isWeak = false))
    }

    @Test
    fun nativeCompositeKdfAcceptsEmptyAndShortSecretsWithKeyfileOnly() {
        val keyfileA = ByteArray(32) { (it + 7).toByte() }
        val keyfileB = ByteArray(32) { (it + 42).toByte() }

        // Empty secret + keyfile creates a keyfile-only vault header.
        val emptyHeader = NativeVaultSession.createOrUpdateVaultHeaderWithKeyfileNative(
            ByteArray(0),
            keyfileA,
            65_536,
            2,
            1,
            PROTECTION_PASSWORD,
            true
        )
        CryptoManager.lockVault()

        // Empty secret without the keyfile (or with the wrong one) must fail.
        assertFalse(NativeVaultSession.unlockVaultHeaderNative(emptyHeader, ByteArray(0)))
        assertFalse(
            NativeVaultSession.unlockVaultHeaderWithKeyfileNative(emptyHeader, ByteArray(0), keyfileB)
        )
        assertFalse(
            NativeVaultSession.verifyVaultSecretWithKeyfileNative(emptyHeader, ByteArray(0), keyfileB)
        )
        // Empty secret with the correct keyfile verifies and unlocks.
        assertTrue(
            NativeVaultSession.verifyVaultSecretWithKeyfileNative(emptyHeader, ByteArray(0), keyfileA)
        )
        assertTrue(
            NativeVaultSession.unlockVaultHeaderWithKeyfileNative(emptyHeader, ByteArray(0), keyfileA)
        )
        CryptoManager.lockVault()

        // A 2-character secret with a keyfile behaves the same way.
        val shortSecret = "ab".toByteArray(Charsets.UTF_8)
        val shortHeader = NativeVaultSession.createOrUpdateVaultHeaderWithKeyfileNative(
            shortSecret,
            keyfileA,
            65_536,
            2,
            1,
            PROTECTION_PASSWORD,
            true
        )
        CryptoManager.lockVault()
        assertFalse(NativeVaultSession.unlockVaultHeaderNative(shortHeader, shortSecret))
        assertTrue(
            NativeVaultSession.unlockVaultHeaderWithKeyfileNative(shortHeader, shortSecret, keyfileA)
        )
        CryptoManager.lockVault()

        // The empty composite must differ from every non-empty one (no aliasing).
        assertFalse(
            NativeVaultSession.verifyVaultSecretWithKeyfileNative(
                emptyHeader, "a".toByteArray(Charsets.UTF_8), keyfileA
            )
        )
    }

    @Test
    fun setupEmptySecretWithKeyfileSkipsConfirmationStep() {
        val dialogSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/VaultSecurityDialog.kt"
        ).readText()
        // Repeat labelling keys off nullness for non-empty secrets.
        assertTrue(dialogSrc.contains("if (savedFirst == null)"))
        assertFalse(dialogSrc.contains("savedFirst == null || savedFirst.isEmpty()"))
        assertTrue(dialogSrc.contains("val hasFirstStep = firstStepSecret != null"))
        // The empty-secret warning replaces the weak warning at first entry, and
        // accepting it commits directly instead of asking for a repeat entry.
        assertTrue(dialogSrc.contains("R.string.vault_keyfile_only_warning_title"))
        assertTrue(dialogSrc.contains("R.string.vault_keyfile_only_warning_body"))
        assertTrue(dialogSrc.contains("val isKeyfileOnlyWarning = secret.isEmpty() && hasKeyfile"))
        assertTrue(dialogSrc.contains("commitSetupCredentials(pending)"))
        assertTrue(dialogSrc.contains("VaultCredentialPolicy.shouldShowWeakSecretWarning"))
        // The per-attempt predicate is wired in. After an in-dialog removal the generic
        // at-least-4 toast applies, so the Settings removal-guard wording must not be
        // reused as this dialog's blocked-secret toast.
        assertTrue(dialogSrc.contains("inputHelper.shortSecretAllowed"))
        assertFalse(dialogSrc.contains("shortSecretBlockedMessageRes"))
        assertFalse(dialogSrc.contains("R.string.vault_keyfile_remove_requires_password_body"))
    }

    @Test
    fun smallFileWarningOnlyWhenConfiguringKeyfile() {
        val pickerSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfilePickerHelper.kt"
        ).readText()
        assertTrue(pickerSrc.contains("warnOnSmallFile: Boolean = true"))
        assertTrue(
            pickerSrc.contains(
                "if (warnOnSmallFile && !result.isKeyx &&"
            )
        )
        // Exactly one opted-out site: the unlock/verification pick. Setup and
        // Settings add/replace picks keep the default (warn once when configuring).
        val authSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfileAuthHelper.kt"
        ).readText()
        assertEquals(1, authSrc.split("warnOnSmallFile = false").size - 1)
        val unlockModal = authSrc.substringAfter("fun launchUnlockKeyfilePicker")
        assertTrue(unlockModal.contains("warnOnSmallFile = false"))
        val settingsSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        assertFalse(settingsSrc.contains("warnOnSmallFile"))
    }

    @Test
    fun lockAndSettingsSurfacesWireTheSamePolicy() {
        val lockSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/VaultLockActivity.kt"
        ).readText()
        assertTrue(lockSrc.contains("inputHelper.shortSecretAllowed"))

        val settingsSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        // Exactly one guard site: the removal confirmation path. Replacement (rotate)
        // branches never consult canRemoveKeyfile.
        assertEquals(1, settingsSrc.split("canRemoveKeyfile").size - 1)
        val guardIndex = settingsSrc.indexOf("canRemoveKeyfile")
        val confirmIndex = settingsSrc.indexOf("vault_keyfile_remove_confirm_title")
        assertTrue("Removal guard must run before the remove confirmation", guardIndex in 0 until confirmIndex)
        assertTrue(settingsSrc.contains("R.string.vault_keyfile_remove_requires_password_title"))
        assertTrue(settingsSrc.contains("R.string.vault_keyfile_remove_requires_password_body"))
        assertTrue(settingsSrc.contains("alignSingleActionEnd = true"))
    }

    @Test
    fun replacementKeyfileResetsRememberLocationAndRemovalReopensCreationFlow() {
        val settingsSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        assertFalse(settingsSrc.contains("remember = action.rememberLocation"))
        assertTrue(settingsSrc.contains("forgetExistingUri = true"))

        val authSrc = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfileAuthHelper.kt"
        ).readText()
        assertFalse(authSrc.contains("action.rememberLocation, replaced"))
        assertTrue(authSrc.contains("replacedInChangeMode || activeSelection == null"))
        assertTrue(authSrc.contains("!removedInChangeMode"))
        assertTrue(authSrc.contains("val replaced = helper.isChangePasswordMode && helper.initialSelection != null"))
    }

    @Test
    fun keyfileOnlyStringsExistInAllAuditedLocalesAndReminderSaysCredentials() {
        val requiredKeys = listOf(
            "vault_keyfile_only_warning_title",
            "vault_keyfile_only_warning_body",
            "vault_keyfile_remove_requires_password_title",
            "vault_keyfile_remove_requires_password_body",
            "vault_password_reminder_due_title",
            "vault_password_reminder_verified",
            "vault_keyfile_small_body",
            "vault_password_saved_title",
            "vault_password_saved_message",
            "vault_biometric_offer_message",
            "vault_biometric_setup_password_note",
            "vault_keyfile_loss_warning_body",
            "vault_keyfile_change_removed_note",
            "require_password_after_reboot"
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
            val xmlFile = locateAppFile("src/main/res/$dir/strings.xml")
            val doc = factory.newDocumentBuilder().parse(xmlFile)
            val nodes = doc.getElementsByTagName("string")
            val map = HashMap<String, String>()
            for (i in 0 until nodes.length) {
                val elem = nodes.item(i) as org.w3c.dom.Element
                map[elem.getAttribute("name")] = elem.textContent.orEmpty()
            }
            for (key in requiredKeys) {
                val value = map[key]
                assertNotNullValue("Missing key '$key' in $dir/strings.xml", value)
            }
            if (dir == "values") {
                assertFalse(map["vault_password_reminder_due_title"]!!.contains("password", ignoreCase = true))
                assertFalse(map["vault_password_reminder_verified"]!!.contains("password", ignoreCase = true))
                // A keyfile may be the only credential, so these surfaces must not
                // frame it as a mere second factor or assume a password exists.
                assertFalse(map["vault_keyfile_small_body"]!!.contains("second", ignoreCase = true))
                assertFalse(map["vault_password_saved_title"]!!.contains("password", ignoreCase = true))
                assertFalse(map["vault_password_saved_message"]!!.contains("your password", ignoreCase = true))
                assertFalse(map["vault_biometric_offer_message"]!!.contains("password", ignoreCase = true))
                assertFalse(
                    map["vault_biometric_setup_password_note"]!!.contains("password", ignoreCase = true)
                )
                assertFalse(map["vault_keyfile_loss_warning_body"]!!.contains("password", ignoreCase = true))
                assertFalse(map["faq_keyfile_security_text"]!!.contains("second factor", ignoreCase = true))
                assertFalse(map["require_password_after_reboot"]!!.contains("password", ignoreCase = true))
            }
            if (dir == "values-tr") {
                assertTrue(map["vault_password_reminder_due_title"]!!.contains("giri\u015f"))
                assertFalse(map["vault_keyfile_small_body"]!!.contains("ikinci faktör"))
                assertFalse(map["faq_keyfile_security_text"]!!.contains("ikinci faktör"))
                assertTrue(
                    map["vault_password_saved_title"]!!.contains("giri\u015f", ignoreCase = true)
                )
                assertTrue(map["require_password_after_reboot"]!!.contains("giri\u015f"))
                assertTrue(
                    map["vault_keyfile_remove_requires_password_body"]!!
                        .contains("en az 4 karakterli")
                )
            }
        }
    }

    private fun assertNotNullValue(message: String, value: String?) {
        assertTrue(message, value != null && value.isNotBlank())
    }
}
