package org.fossify.gallery.activities

import android.app.Activity
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import org.fossify.gallery.adapters.DirectoryAdapter
import org.fossify.gallery.adapters.MediaAdapter
import org.fossify.gallery.fragments.PhotoFragment
import org.fossify.gallery.fragments.VideoFragment
import org.fossify.gallery.fragments.ViewPagerFragment
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.GridSpacingItemDecoration
import org.fossify.gallery.helpers.MEDIUM
import org.fossify.gallery.helpers.decryptStringFromVault
import org.fossify.gallery.helpers.encryptStringForVault
import org.fossify.gallery.helpers.isEncryptedVaultString

private const val VAULT_SEARCH_QUERY_PURPOSE = "vault_search_query"

/**
 * Scrubs live decoded bitmaps, adapter backing lists, [GridLayoutManager.SpanSizeLookup] adapter
 * captures, and [GridSpacingItemDecoration.items] references held by a vault [RecyclerView] so no
 * decrypted [org.fossify.gallery.models.Medium] or [org.fossify.gallery.models.Directory] objects
 * stay reachable on the heap while locked or after destroy.
 */
internal fun scrubRecyclerViewVaultState(activity: Activity, recyclerView: RecyclerView) {
    scrubRecyclerViewImageBitmaps(activity, recyclerView)
    when (val adapter = recyclerView.adapter) {
        is MediaAdapter -> adapter.media.clear()
        is DirectoryAdapter -> adapter.dirs.clear()
    }
    (recyclerView.layoutManager as? GridLayoutManager)?.spanSizeLookup =
        GridLayoutManager.DefaultSpanSizeLookup()
    for (i in recyclerView.itemDecorationCount - 1 downTo 0) {
        val decoration = recyclerView.getItemDecorationAt(i)
        if (decoration is GridSpacingItemDecoration) {
            decoration.items = ArrayList()
        }
        recyclerView.removeItemDecorationAt(i)
    }
    recyclerView.adapter = null
    recyclerView.recycledViewPool.clear()
}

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
 * Clears decrypted [MEDIUM] argument bundles and plaintext names from any [ViewPagerFragment]
 * retained by [FragmentActivity.getSupportFragmentManager], and optionally detaches/removes them.
 */
internal fun scrubSupportFragmentsForVaultLock(
    activity: FragmentActivity,
    removeFromManager: Boolean,
) {
    val fm = activity.supportFragmentManager
    val viewerFragments = fm.fragments.filterIsInstance<ViewPagerFragment>()
    if (viewerFragments.isEmpty()) {
        return
    }
    for (fragment in viewerFragments) {
        fragment.arguments?.remove(MEDIUM)
        fragment.arguments?.clear()
        if (removeFromManager) {
            fragment.listener = null
        }
        when (fragment) {
            is PhotoFragment -> if (fragment.isMediumInitialized()) {
                fragment.mMedium.name = ""
            }
            is VideoFragment -> {
                fragment.mFrameStallState.reset()
                if (fragment.isBindingReady()) {
                    fragment.mMedium.name = ""
                }
            }
        }
    }
    if (removeFromManager && !fm.isStateSaved) {
        runCatching {
            val tx = fm.beginTransaction()
            for (fragment in viewerFragments) {
                tx.remove(fragment)
            }
            tx.commitNowAllowingStateLoss()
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
