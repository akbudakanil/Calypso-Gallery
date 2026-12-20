package org.fossify.gallery.activities

import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.vault.VaultLockAwareSurface
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry
import org.fossify.gallery.helpers.vault.VaultSessionExpiryListener
import org.fossify.gallery.helpers.vault.VaultSurfaceLockRegistry
import org.fossify.gallery.models.Medium

/**
 * Purges process-local decrypted album metadata from [MediaActivity.mMedia] whenever the vault
 * locks (background / screen-off) or the full background vault session expires, without evicting
 * normal unencrypted gallery listings.
 */
internal fun purgeEncryptedStaticMediaCache() {
    val cached = MediaActivity.mMedia
    if (cached.any { it is Medium && CryptoManager.isEncryptedFile(it.path) }) {
        MediaActivity.mMedia = ArrayList()
    }
}

internal fun registerVaultSurfaceLockHook(onLockedScrub: () -> Unit): VaultLockAwareSurface {
    val listener = object : VaultLockAwareSurface {
        override fun onVaultLockedScrub() {
            onLockedScrub()
        }
    }
    VaultSurfaceLockRegistry.register(listener)
    return listener
}

internal fun unregisterVaultSurfaceLockHook(listener: VaultLockAwareSurface?) {
    if (listener != null) {
        VaultSurfaceLockRegistry.unregister(listener)
    }
}

internal fun registerVaultSessionExpiryHook(onExpired: () -> Unit): VaultSessionExpiryListener {
    val listener = object : VaultSessionExpiryListener {
        override fun onVaultSessionExpired() {
            onExpired()
        }
    }
    VaultPlaybackSessionRegistry.registerSessionExpiryListener(listener)
    return listener
}

internal fun unregisterVaultSessionExpiryHook(listener: VaultSessionExpiryListener?) {
    if (listener != null) {
        VaultPlaybackSessionRegistry.unregisterSessionExpiryListener(listener)
    }
}
