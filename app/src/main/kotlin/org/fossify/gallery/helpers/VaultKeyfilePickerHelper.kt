package org.fossify.gallery.helpers

import android.content.Intent
import android.net.Uri
import java.security.MessageDigest
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.dialogs.VaultNoticeDialog
import org.fossify.gallery.helpers.vault.VaultKeyfileGenerator
import org.fossify.gallery.helpers.vault.VaultKeyfileParser
import org.fossify.gallery.helpers.vault.VaultKeyfileStorage

/**
 * Coordinates SAF `.keyx` creation, existing keyfile picking, background parsing/validation,
 * small-file warnings (`5b`), and unreadable/empty file error dialogs (`5c`).
 */
object VaultKeyfilePickerHelper {
    class KeyfileSelection(
        val uri: Uri?,
        val displayName: String,
        val material: ByteArray
    ) {
        fun copy(): KeyfileSelection = KeyfileSelection(
            uri = uri,
            displayName = displayName,
            material = material.copyOf()
        )

        fun wipe() {
            material.fill(0)
        }
    }

    fun launchCreateKeyxFlow(
        activity: BaseSimpleActivity,
        onSelected: (KeyfileSelection) -> Unit,
        onCancelled: () -> Unit = {}
    ) {
        val host = activity as? SimpleActivity
        if (host == null) {
            onCancelled()
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, VaultKeyfileGenerator.DEFAULT_KEYX_FILENAME)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        host.launchKeyfileSafIntent(intent) { uri ->
            if (uri == null) {
                onCancelled()
                return@launchKeyfileSafIntent
            }
            ensureBackgroundThread {
                val generated = VaultKeyfileGenerator.generate()
                val written = VaultKeyfileGenerator.writeToUri(activity, uri, generated)
                val label = if (written) VaultKeyfileStorage.resolveDisplayLabel(activity, uri) else ""
                val selection = if (written) {
                    KeyfileSelection(uri, label, generated.material.copyOf())
                } else {
                    null
                }
                generated.wipe()
                activity.runOnUiThread {
                    if (activity.isFinishing || activity.isDestroyed) {
                        selection?.wipe()
                        return@runOnUiThread
                    }
                    if (selection != null) {
                        onSelected(selection)
                    } else {
                        activity.toast(R.string.vault_keyfile_parse_error_body)
                        onCancelled()
                    }
                }
            }
        }
    }

    internal fun isSameKeyfileMaterial(first: ByteArray, second: ByteArray): Boolean =
        MessageDigest.isEqual(first, second)

    /**
     * @param warnOnSmallFile show the small-file warning for a picked file below the
     * entropy threshold. Only true while the file is being configured as the vault's
     * keyfile (creation, password change, Settings add/replace); unlock and
     * verification picks of an already-configured keyfile must pass false so the
     * warning is not repeated on every login.
     * @param rejectSameMaterialAs when replacing an existing keyfile, reject picks whose
     * derived material matches this selection (same file or identical copy) so the user
     * is warned instead of running a no-op header re-wrap.
     */
    fun launchPickExistingFlow(
        activity: BaseSimpleActivity,
        onSelected: (KeyfileSelection) -> Unit,
        onCancelled: () -> Unit = {},
        warnOnSmallFile: Boolean = true,
        rejectSameMaterialAs: KeyfileSelection? = null
    ) {
        val host = activity as? SimpleActivity
        if (host == null) {
            onCancelled()
            return
        }
        val excludedMaterial = rejectSameMaterialAs?.material?.copyOf()
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        host.launchKeyfileSafIntent(intent) { uri ->
            if (uri == null) {
                excludedMaterial?.fill(0)
                onCancelled()
                return@launchKeyfileSafIntent
            }
            ensureBackgroundThread {
                val label = VaultKeyfileStorage.resolveDisplayLabel(activity, uri)
                val result = VaultKeyfileParser.parseUri(activity, uri, label)
                activity.runOnUiThread {
                    if (activity.isFinishing || activity.isDestroyed) {
                        excludedMaterial?.fill(0)
                        if (result is VaultKeyfileParser.KeyfileParseResult.Success) result.wipe()
                        return@runOnUiThread
                    }
                    try {
                        handleParseResult(
                            activity = activity,
                            uri = uri,
                            label = label,
                            result = result,
                            onSelected = onSelected,
                            onCancelled = onCancelled,
                            warnOnSmallFile = warnOnSmallFile,
                            excludedMaterial = excludedMaterial
                        )
                    } finally {
                        excludedMaterial?.fill(0)
                    }
                }
            }
        }
    }

    @Suppress("LongParameterList")
    private fun handleParseResult(
        activity: BaseSimpleActivity,
        uri: Uri,
        label: String,
        result: VaultKeyfileParser.KeyfileParseResult,
        onSelected: (KeyfileSelection) -> Unit,
        onCancelled: () -> Unit,
        warnOnSmallFile: Boolean,
        excludedMaterial: ByteArray?
    ) {
        when (result) {
            VaultKeyfileParser.KeyfileParseResult.EmptyFile -> {
                showReadErrorDialog(activity, R.string.vault_keyfile_empty_file_body, onCancelled)
            }
            is VaultKeyfileParser.KeyfileParseResult.ParseError -> {
                showReadErrorDialog(activity, R.string.vault_keyfile_parse_error_body, onCancelled)
            }
            is VaultKeyfileParser.KeyfileParseResult.Success -> {
                if (excludedMaterial != null && isSameKeyfileMaterial(excludedMaterial, result.material)) {
                    result.wipe()
                    showSameKeyfileDialog(activity, onCancelled)
                } else if (warnOnSmallFile && !result.isKeyx &&
                    result.byteLength < VaultKeyfileParser.SMALL_FILE_WARNING_THRESHOLD_BYTES
                ) {
                    showSmallFileWarning(activity, result.byteLength.toInt()) { accepted ->
                        if (accepted) {
                            onSelected(KeyfileSelection(uri, label, result.material))
                        } else {
                            result.wipe()
                            onCancelled()
                        }
                    }
                } else {
                    onSelected(KeyfileSelection(uri, label, result.material))
                }
            }
        }
    }

    private fun showSameKeyfileDialog(
        activity: BaseSimpleActivity,
        onDismissed: () -> Unit
    ) {
        VaultNoticeDialog(
            activity = activity,
            title = activity.getString(R.string.vault_keyfile_same_file_title),
            message = activity.getString(R.string.vault_keyfile_same_file_body),
            positiveText = activity.getString(org.fossify.commons.R.string.ok),
            cancelable = true,
            canceledOnTouchOutside = false,
            alignSingleActionEnd = true,
            onPositive = onDismissed,
            onCancel = onDismissed
        )
    }

    private fun showSmallFileWarning(
        activity: BaseSimpleActivity,
        byteCount: Int,
        onDecision: (Boolean) -> Unit
    ) {
        VaultNoticeDialog(
            activity = activity,
            title = activity.getString(R.string.vault_keyfile_small_title, byteCount),
            message = activity.getString(R.string.vault_keyfile_small_body, byteCount),
            positiveText = activity.getString(R.string.vault_keyfile_small_continue),
            negativeText = activity.getString(org.fossify.commons.R.string.cancel),
            cancelable = true,
            canceledOnTouchOutside = false,
            filledPositiveButton = true,
            onPositive = { onDecision(true) },
            onNegative = { onDecision(false) },
            onCancel = { onDecision(false) }
        )
    }

    private fun showReadErrorDialog(
        activity: BaseSimpleActivity,
        messageResId: Int,
        onDismissed: () -> Unit
    ) {
        VaultNoticeDialog(
            activity = activity,
            title = activity.getString(R.string.vault_keyfile_read_error_title),
            message = activity.getString(messageResId),
            positiveText = activity.getString(org.fossify.commons.R.string.ok),
            cancelable = true,
            canceledOnTouchOutside = false,
            alignSingleActionEnd = true,
            onPositive = onDismissed,
            onCancel = onDismissed
        )
    }
}
