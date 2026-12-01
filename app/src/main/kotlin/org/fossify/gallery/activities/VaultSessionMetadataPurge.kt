package org.fossify.gallery.activities

import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry
import org.fossify.gallery.helpers.vault.VaultSessionExpiryListener
import org.fossify.gallery.models.Medium

/**
 * Purges process-local decrypted album metadata from [MediaActivity.mMedia] when the full
 * background vault session expires, without evicting normal unencrypted gallery listings.
 */
internal fun purgeEncryptedStaticMediaCache() {
    val cached = MediaActivity.mMedia
    if (cached.any { it is Medium && CryptoManager.isEncryptedFile(it.path) }) {
        MediaActivity.mMedia = ArrayList()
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
