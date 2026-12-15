package org.fossify.gallery

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RenameCustomFontMetricsTest {

    private fun locateAppFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val underApp = File("app", relativePath)
        if (underApp.exists()) return underApp
        error("Could not locate $relativePath from working directory ${File(".").absolutePath}")
    }

    @Test
    fun encryptedRenameLayoutsBoundEditFieldMetrics() {
        for (layoutName in listOf("dialog_rename_encrypted_item.xml", "dialog_rename_encrypted_folder.xml")) {
            val layout = locateAppFile("src/main/res/layout/$layoutName").readText()
            assertTrue(
                "$layoutName edit fields must drop font padding and clamp line height",
                layout.contains("android:includeFontPadding=\"false\"") &&
                    layout.contains("android:lineHeight=\"20sp\""),
            )
        }
    }

    @Test
    fun encryptedRenameDialogsNormalizeFieldsProgrammatically() {
        val dialogs = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/RenameEncryptedDialog.kt",
        ).readText()
        assertTrue(
            "every encrypted rename field must be normalized for API 26-27",
            dialogs.contains("renameEncryptedFilenameValue.normalizeCustomFontLineHeight()") &&
                dialogs.contains("renameEncryptedExtensionValue.normalizeCustomFontLineHeight()") &&
                dialogs.contains("editText.normalizeCustomFontLineHeight()"),
        )
    }

    @Test
    fun programmaticNameFieldsNormalizeAtCreation() {
        val virtualAlbumDialogs = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/VirtualAlbumDialogs.kt",
        ).readText()
        val createEncryptedAlbumDialog = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/CreateEncryptedAlbumDialog.kt",
        ).readText()
        assertTrue(
            "virtual album and encrypted album name fields must normalize at creation",
            virtualAlbumDialogs.contains("normalizeCustomFontLineHeight()") &&
                createEncryptedAlbumDialog.contains("normalizeCustomFontLineHeight()"),
        )
    }

    @Test
    fun commonsSingleRenameLayoutOverrideKeepsBindingContractAndBounds() {
        val overrideLayout = locateAppFile("src/main/res/layout/dialog_rename_item.xml").readText()
        val bindingIds = listOf(
            "rename_item_holder",
            "rename_item_title_hint",
            "rename_item_name",
            "rename_item_extension_hint",
            "rename_item_extension",
        )
        assertTrue(
            "commons rename override must keep DialogRenameItemBinding ids and bound both fields",
            bindingIds.all { id -> overrideLayout.contains("android:id=\"@+id/$id\"") } &&
                overrideLayout.contains("android:includeFontPadding=\"false\"") &&
                overrideLayout.contains("android:lineHeight=\"17.5sp\"") &&
                overrideLayout.contains("android:textCursorDrawable=\"@drawable/vault_text_cursor\"") &&
                !overrideLayout.contains("textCursorDrawable=\"@null\""),
        )
    }

    @Test
    fun plainMultiRenameNormalizesCommonsDialogFields() {
        val adapter = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt",
        ).readText()
        val dialogFontMetrics = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/DialogFontMetrics.kt",
        ).readText()
        assertTrue(
            "plain multi rename must reach its edit fields via the dialog window",
            adapter.contains("renameDialog.normalizeCustomFontMetrics()") &&
                dialogFontMetrics.contains("fun RenameDialog.normalizeCustomFontMetrics()"),
        )
    }
}
