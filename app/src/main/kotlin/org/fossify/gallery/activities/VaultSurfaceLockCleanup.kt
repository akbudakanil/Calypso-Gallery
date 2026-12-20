package org.fossify.gallery.activities

import android.app.Activity
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.decryptStringFromVault
import org.fossify.gallery.helpers.encryptStringForVault
import org.fossify.gallery.helpers.isEncryptedVaultString

private const val VAULT_SEARCH_QUERY_PURPOSE = "vault_search_query"

/**
 * Scrubs and zeroizes live decoded bitmaps held by attached [ImageView]s inside a [RecyclerView]
 * before detaching its adapter, and clears the recycled view pool so decrypted vault thumbnails
 * do not remain in native bitmap memory while the app is backgrounded behind the lock gate.
 */
internal fun scrubRecyclerViewImageBitmaps(activity: Activity, recyclerView: RecyclerView) {
    val glide = if (!activity.isDestroyed) runCatching { Glide.with(activity) }.getOrNull() else null
    for (i in 0 until recyclerView.childCount) {
        scrubViewTreeImageBitmaps(recyclerView.getChildAt(i), glide)
    }
    recyclerView.recycledViewPool.clear()
}

private fun scrubViewTreeImageBitmaps(view: View?, glide: com.bumptech.glide.RequestManager?) {
    if (view == null) return
    if (view is ImageView) {
        val bitmap = (view.drawable as? BitmapDrawable)?.bitmap
        if (glide != null) {
            runCatching { glide.clear(view) }
        }
        view.setImageDrawable(null)
        if (bitmap != null && !bitmap.isRecycled && bitmap.isMutable) {
            runCatching { bitmap.eraseColor(0) }
        }
        return
    }
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            scrubViewTreeImageBitmaps(view.getChildAt(i), glide)
        }
    }
}

/**
 * Encrypts a transient vault search query under the active session key before keys are wiped so
 * plaintext search terms never sit in RAM while locked. Returns null if empty or encryption fails.
 */
internal fun encryptVaultSearchQueryForLock(context: Context, query: String): String? {
    if (query.isEmpty() || !CryptoManager.isVaultUnlocked) {
        return null
    }
    return runCatching {
        val encrypted = CryptoManager.encryptStringForVault(context, query, VAULT_SEARCH_QUERY_PURPOSE)
        if (CryptoManager.isEncryptedVaultString(encrypted)) encrypted else null
    }.getOrNull()
}

/**
 * Decrypts a vault search query previously protected with [encryptVaultSearchQueryForLock].
 * Returns null while locked or for invalid/plaintext values.
 */
internal fun decryptVaultSearchQueryAfterUnlock(encryptedBlob: String?): String? {
    if (encryptedBlob.isNullOrEmpty() || !CryptoManager.isEncryptedVaultString(encryptedBlob)) {
        return null
    }
    if (!CryptoManager.isVaultUnlocked) {
        return null
    }
    return runCatching {
        CryptoManager.decryptStringFromVault(encryptedBlob, VAULT_SEARCH_QUERY_PURPOSE)
    }.getOrNull()
}

internal fun Activity.clearToolbarSearchFieldText() {
    runCatching {
        findViewById<EditText>(org.fossify.commons.R.id.top_toolbar_search)?.setText("")
    }
}

internal fun Activity.restoreToolbarSearchFieldText(query: String) {
    if (query.isEmpty()) return
    runCatching {
        findViewById<EditText>(org.fossify.commons.R.id.top_toolbar_search)?.apply {
            setText(query)
            setSelection(query.length)
        }
    }
}
