package org.fossify.gallery.helpers

import android.app.Dialog
import android.view.View
import androidx.annotation.VisibleForTesting
import java.util.Collections
import java.util.WeakHashMap

/**
 * Tracks active in-app floating windows (dialogs, popup menus, bottom sheets, and
 * in-flight system confirmation dialogs) so Android 17 (API 37+) window-focus loss
 * distinguishes genuine live-Recents transitions from in-app overlays.
 *
 * Uses a [WeakHashMap]-backed token set and [View.OnAttachStateChangeListener] rather
 * than a raw counter or `Dialog.setOnDismissListener(...)`, preventing counter leaks on
 * unexpected teardowns and preserving any existing dismiss listeners.
 */
internal object InAppDialogTracker {
    private val lock = Any()
    private val activeOwners: MutableSet<Any> = Collections.newSetFromMap(WeakHashMap())
    private val attachedViews: MutableSet<View> = Collections.newSetFromMap(WeakHashMap())

    @Volatile
    var onWindowTracked: (() -> Unit)? = null

    fun hasActiveWindow(): Boolean = synchronized(lock) { activeOwners.isNotEmpty() }

    fun activeCount(): Int = synchronized(lock) { activeOwners.size }

    fun track(owner: Any) {
        val added = synchronized(lock) { activeOwners.add(owner) }
        if (added) {
            onWindowTracked?.invoke()
        }
    }

    fun untrack(owner: Any) {
        synchronized(lock) { activeOwners.remove(owner) }
    }

    internal fun registerAttachedView(view: View) {
        val shouldAttachListener = synchronized(lock) { attachedViews.add(view) }
        if (!shouldAttachListener) return
        if (view.isAttachedToWindow) {
            track(view)
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                track(v)
            }

            override fun onViewDetachedFromWindow(v: View) {
                untrack(v)
            }
        })
    }

    @VisibleForTesting
    internal fun clearForTesting() {
        synchronized(lock) {
            activeOwners.clear()
            attachedViews.clear()
        }
        onWindowTracked = null
    }
}

internal fun View.trackAsInAppWindow() {
    InAppDialogTracker.registerAttachedView(this)
}

internal fun Dialog.trackAsInAppWindow() {
    window?.decorView?.trackAsInAppWindow()
}
