package org.fossify.gallery

import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import org.fossify.gallery.extensions.resolveVaultIncognitoImeOptions
import org.fossify.gallery.views.VaultPasswordEditText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VaultImePrivacyTest {

    @Test
    fun resolveVaultIncognitoImeOptionsSetsAndClearsFlagWithoutClobberingExistingOptions() {
        val base = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        val unlocked = resolveVaultIncognitoImeOptions(base, vaultUnlocked = true)
        assertEquals(base or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING, unlocked)
        assertEquals(unlocked, resolveVaultIncognitoImeOptions(unlocked, vaultUnlocked = true))

        val locked = resolveVaultIncognitoImeOptions(unlocked, vaultUnlocked = false)
        assertEquals(base, locked)
        assertEquals(base, resolveVaultIncognitoImeOptions(base, vaultUnlocked = false))
    }

    @Test
    fun vaultPasswordEditTextAllowsPasteWhileBlockingCopyCutAndShare() {
        assertFalse(android.R.id.paste in VaultPasswordEditText.BLOCKED_CONTEXT_MENU_IDS)
        assertFalse(android.R.id.pasteAsPlainText in VaultPasswordEditText.BLOCKED_CONTEXT_MENU_IDS)
        assertTrue(android.R.id.copy in VaultPasswordEditText.BLOCKED_CONTEXT_MENU_IDS)
        assertTrue(android.R.id.cut in VaultPasswordEditText.BLOCKED_CONTEXT_MENU_IDS)
        assertTrue(android.R.id.shareText in VaultPasswordEditText.BLOCKED_CONTEXT_MENU_IDS)
        assertTrue(android.R.id.selectAll in VaultPasswordEditText.BLOCKED_CONTEXT_MENU_IDS)

        assertEquals(
            setOf(android.R.id.paste, android.R.id.pasteAsPlainText),
            VaultPasswordEditText.ALLOWED_INSERTION_MENU_IDS,
        )

        assertFalse(KeyEvent.KEYCODE_V in VaultPasswordEditText.BLOCKED_CTRL_KEYCODES)
        assertTrue(KeyEvent.KEYCODE_C in VaultPasswordEditText.BLOCKED_CTRL_KEYCODES)
        assertTrue(KeyEvent.KEYCODE_X in VaultPasswordEditText.BLOCKED_CTRL_KEYCODES)

        assertFalse(KeyEvent.KEYCODE_PASTE in VaultPasswordEditText.DEDICATED_CLIPBOARD_KEYCODES)
        assertTrue(KeyEvent.KEYCODE_COPY in VaultPasswordEditText.DEDICATED_CLIPBOARD_KEYCODES)
        assertTrue(KeyEvent.KEYCODE_CUT in VaultPasswordEditText.DEDICATED_CLIPBOARD_KEYCODES)

        assertFalse("text/*" in VaultPasswordEditText.BLOCKED_RECEIVE_MIME_TYPES)
        assertTrue("image/*" in VaultPasswordEditText.BLOCKED_RECEIVE_MIME_TYPES)

        assertFalse(AccessibilityNodeInfo.ACTION_PASTE in VaultPasswordEditText.BLOCKED_ACCESSIBILITY_ACTIONS)
        assertTrue(AccessibilityNodeInfo.ACTION_COPY in VaultPasswordEditText.BLOCKED_ACCESSIBILITY_ACTIONS)
        assertTrue(AccessibilityNodeInfo.ACTION_CUT in VaultPasswordEditText.BLOCKED_ACCESSIBILITY_ACTIONS)
    }

    @Test
    fun dialogsAndSearchBarsWireVaultIncognitoIme() {
        val cursorSource = readAppSource("src/main/kotlin/org/fossify/gallery/extensions/EditTextCursor.kt")
        assertTrue(cursorSource.contains("if (view !is VaultPasswordEditText)"))
        assertTrue(cursorSource.contains("view.applyVaultIncognitoIme(vaultUnlocked)"))

        val searchBarSource = readAppSource("src/main/kotlin/org/fossify/gallery/extensions/SearchBarStyling.kt")
        assertTrue(searchBarSource.contains("input.applyVaultIncognitoIme()"))
    }

    private fun readAppSource(relativePath: String): String {
        val direct = File(relativePath)
        val file = if (direct.exists()) direct else File("app", relativePath)
        return file.readText()
    }
}
