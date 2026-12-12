package org.fossify.gallery.helpers.vault

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.edit
import androidx.core.net.toUri
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.Config

private const val PREF_REMEMBERED_KEYFILE_URI = "vault_remembered_keyfile_uri"
private const val PREF_HIDE_KEYFILE_FACTOR_WHEN_NOT_SELECTED = "vault_hide_keyfile_factor_when_not_selected"
private const val PRIMARY_DOC_PREFIX = "primary:"

internal var Config.rememberedKeyfileUri: String
    get() = context.getSharedPrefs().getString(PREF_REMEMBERED_KEYFILE_URI, "").orEmpty()
    set(value) = context.getSharedPrefs().edit { putString(PREF_REMEMBERED_KEYFILE_URI, value) }

/**
 * Optional keyfile URI location persistence (ADR 0012 D2 & O3-B).
 *
 * Strictly stores only the opt-in SAF URI string when remembered. Never stores any
 * boolean flag indicating keyfile usage or any key material on disk. The
 * hide-when-not-selected flag below is a device-local display preference only: it
 * records no key material and is deliberately excluded from settings export, like
 * the remembered URI, so it cannot leak through a backup file.
 */
object VaultKeyfileStorage {
    /** Whether the unlock keyfile pill is collapsed until a keyfile is selected. Off by default. */
    fun isFactorHiddenWhenNotSelected(context: Context): Boolean =
        context.getSharedPrefs().getBoolean(PREF_HIDE_KEYFILE_FACTOR_WHEN_NOT_SELECTED, false)

    fun setFactorHiddenWhenNotSelected(context: Context, hidden: Boolean) {
        context.getSharedPrefs().edit {
            putBoolean(PREF_HIDE_KEYFILE_FACTOR_WHEN_NOT_SELECTED, hidden)
        }
    }

    fun getRememberedUri(context: Context): Uri? {
        val raw = context.config.rememberedKeyfileUri.trim()
        if (raw.isEmpty()) return null
        return runCatching { raw.toUri() }.getOrNull()
    }

    fun persistRememberedUri(context: Context, uri: Uri) {
        val existing = getRememberedUri(context)
        if (existing != null && existing != uri) {
            releasePersistablePermission(context, existing)
        }
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        context.config.rememberedKeyfileUri = uri.toString()
    }

    fun forgetRememberedUri(context: Context) {
        val existing = getRememberedUri(context)
        if (existing != null) {
            releasePersistablePermission(context, existing)
        }
        context.config.rememberedKeyfileUri = ""
    }

    private fun releasePersistablePermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun resolveDisplayLabel(context: Context, uri: Uri): String {
        val docPath = runCatching {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                val docId = DocumentsContract.getDocumentId(uri)
                when {
                    docId.startsWith(PRIMARY_DOC_PREFIX) -> docId.removePrefix(PRIMARY_DOC_PREFIX)
                    docId.contains(":") -> docId.substringAfter(":")
                    else -> null
                }
            } else {
                null
            }
        }.getOrNull()
        if (!docPath.isNullOrBlank()) {
            return docPath
        }

        val queriedName = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
        if (!queriedName.isNullOrBlank()) {
            return queriedName
        }

        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: uri.toString()
    }
}
