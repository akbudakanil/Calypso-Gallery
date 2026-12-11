package org.fossify.gallery.helpers.vault

import android.os.Handler
import android.os.Looper
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Encrypted media stream that must immediately close its channels and zeroize any read-ahead
 * buffers when the vault locks.
 */
internal interface VaultLockAwareStream {
    fun closeAndZeroizeOnLock()
}

/**
 * Player owner holding encrypted media buffers/surfaces that must tear down on vault lock while
 * preserving only the non-secret playback timestamp for seamless resume.
 */
internal interface VaultLockAwarePlayer {
    fun onVaultLockedTeardown()
}

/**
 * Listener notified only when the full vault session expires (after the background timeout in
 * [org.fossify.gallery.helpers.VaultSessionManager.lockNow]), allowing activities to drop
 * decrypted metadata lists and detached adapters from RAM without disturbing short-lived
 * resumable lock transitions.
 */
internal interface VaultSessionExpiryListener {
    fun onVaultSessionExpired()
}

/**
 * Transient vault UI (such as album pickers or folder-name prompts) that must be dismissed
 * immediately when the vault locks or viewing caches are wiped on background/screen-off.
 */
internal interface VaultLockDismissListener {
    fun onVaultLockedDismiss()
}

/**
 * Coordinates lock-time invalidation across active encrypted video players and
 * [org.fossify.gallery.helpers.EncryptedMediaDataSource] instances without retaining strong
 * references to Activities or Fragments.
 */
internal object VaultPlaybackSessionRegistry {
    private val generation = AtomicLong(1L)
    private val lock = Any()
    private val activeStreams: MutableSet<VaultLockAwareStream> =
        Collections.newSetFromMap(WeakHashMap())
    private val activePlayers: MutableSet<VaultLockAwarePlayer> =
        Collections.newSetFromMap(WeakHashMap())
    private val expiryListeners: MutableSet<VaultSessionExpiryListener> =
        Collections.newSetFromMap(WeakHashMap())

    fun currentGeneration(): Long = generation.get()

    fun registerStream(stream: VaultLockAwareStream) {
        synchronized(lock) {
            activeStreams.add(stream)
        }
    }

    fun unregisterStream(stream: VaultLockAwareStream) {
        synchronized(lock) {
            activeStreams.remove(stream)
        }
    }

    fun registerPlayer(player: VaultLockAwarePlayer) {
        synchronized(lock) {
            activePlayers.add(player)
        }
    }

    fun unregisterPlayer(player: VaultLockAwarePlayer) {
        synchronized(lock) {
            activePlayers.remove(player)
        }
    }

    fun registerSessionExpiryListener(listener: VaultSessionExpiryListener) {
        synchronized(lock) {
            expiryListeners.add(listener)
        }
    }

    fun unregisterSessionExpiryListener(listener: VaultSessionExpiryListener) {
        synchronized(lock) {
            expiryListeners.remove(listener)
        }
    }

    fun onVaultLocked() {
        generation.incrementAndGet()
        val playersSnapshot: List<VaultLockAwarePlayer>
        val streamsSnapshot: List<VaultLockAwareStream>
        synchronized(lock) {
            playersSnapshot = activePlayers.toList()
            streamsSnapshot = activeStreams.toList()
            activeStreams.clear()
        }

        for (stream in streamsSnapshot) {
            runCatching { stream.closeAndZeroizeOnLock() }
        }
        if (playersSnapshot.isNotEmpty()) {
            dispatchOnVaultMainThread {
                for (player in playersSnapshot) {
                    runCatching { player.onVaultLockedTeardown() }
                }
            }
        }
        VaultDialogDismissRegistry.onVaultLocked()
    }

    fun onVaultSessionExpired() {
        val listenersSnapshot: List<VaultSessionExpiryListener>
        synchronized(lock) {
            listenersSnapshot = expiryListeners.toList()
        }
        if (listenersSnapshot.isNotEmpty()) {
            dispatchOnVaultMainThread {
                for (listener in listenersSnapshot) {
                    runCatching { listener.onVaultSessionExpired() }
                }
            }
        }
    }
}

internal object VaultDialogDismissRegistry {
    private val lock = Any()
    private val listeners: MutableSet<VaultLockDismissListener> =
        Collections.newSetFromMap(WeakHashMap())

    fun register(listener: VaultLockDismissListener) {
        synchronized(lock) {
            listeners.add(listener)
        }
    }

    fun unregister(listener: VaultLockDismissListener) {
        synchronized(lock) {
            listeners.remove(listener)
        }
    }

    fun onVaultLocked() {
        val snapshot: List<VaultLockDismissListener>
        synchronized(lock) {
            snapshot = listeners.toList()
            listeners.clear()
        }
        if (snapshot.isNotEmpty()) {
            dispatchOnVaultMainThread {
                for (listener in snapshot) {
                    runCatching { listener.onVaultLockedDismiss() }
                }
            }
        }
    }
}

private fun dispatchOnVaultMainThread(action: () -> Unit) {
    val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull()
    val isMainOrNoLooper = mainLooper == null || Looper.myLooper() == mainLooper
    if (isMainOrNoLooper) {
        action()
    } else {
        runCatching { Handler(mainLooper).post(action) }
    }
}
