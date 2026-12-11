package org.fossify.gallery.extensions

import android.app.Dialog
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import org.fossify.gallery.R
import org.fossify.gallery.helpers.vault.VaultDialogDismissRegistry
import org.fossify.gallery.helpers.vault.VaultLockDismissListener

/**
 * Dialog windows do not inherit the host Activity's `FLAG_SECURE`, so a dialog showing vault
 * content must protect its own window. Kept in one place so every vault dialog can opt in with a
 * single call, independent of the user's `blockVaultScreenshots` preference.
 */
fun Dialog.secureVaultWindow() {
    window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
}

internal class VaultLockDialogRegistration(
    private val listener: VaultLockDismissListener
) {
    @Volatile
    private var active = true

    fun unregister() {
        if (active) {
            active = false
            VaultDialogDismissRegistry.unregister(listener)
        }
    }
}

/**
 * Registers a listener that dismisses this dialog as soon as vault keys/viewing caches are wiped
 * (e.g. app backgrounded or screen turned off). Callers must retain the returned registration until
 * the dialog is dismissed so the weak registry reference is kept alive while open.
 */
internal fun Dialog.registerVaultLockAutoDismiss(
    onBeforeDismiss: () -> Unit = {},
    onAutoDismissed: () -> Unit = {}
): VaultLockDialogRegistration {
    lateinit var registration: VaultLockDialogRegistration
    val listener = object : VaultLockDismissListener {
        override fun onVaultLockedDismiss() {
            registration.unregister()
            runCatching { onBeforeDismiss() }
            runCatching {
                if (isShowing) {
                    dismiss()
                }
            }
            runCatching { onAutoDismissed() }
        }
    }
    registration = VaultLockDialogRegistration(listener)
    VaultDialogDismissRegistry.register(listener)
    return registration
}

/**
 * Clears any Glide requests, drawables, and thumbnail tags inside this [RecyclerView] and detaches
 * its adapter so decoded vault cover bitmaps are released from UI views immediately.
 */
internal fun RecyclerView.clearVaultThumbnails(context: Context) {
    fun clearImageViews(view: View) {
        if (view is ImageView) {
            runCatching { Glide.with(context.applicationContext).clear(view) }
            view.setImageDrawable(null)
            view.setTag(R.id.dir_thumbnail, null)
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                clearImageViews(view.getChildAt(i))
            }
        }
    }

    for (i in 0 until childCount) {
        clearImageViews(getChildAt(i))
    }
    adapter = null
}
