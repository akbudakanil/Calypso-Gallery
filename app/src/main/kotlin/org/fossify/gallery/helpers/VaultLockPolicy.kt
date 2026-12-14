package org.fossify.gallery.helpers

/**
 * Determines when an active vault session must be gated behind an isolated re-authentication screen
 * upon returning from background or turning the screen back on.
 */
object VaultLockPolicy {
    fun shouldArmReauth(
        isVaultUnlocked: Boolean,
        hasExistingVault: Boolean,
        isInVaultSession: Boolean
    ): Boolean {
        return isVaultUnlocked && hasExistingVault && isInVaultSession
    }

    fun shouldShowLockScreen(
        requiresVaultReauth: Boolean,
        isLockScreenActivity: Boolean,
        isSplashActivity: Boolean,
        isLockScreenAlreadyActive: Boolean
    ): Boolean {
        return requiresVaultReauth && !isLockScreenActivity && !isSplashActivity && !isLockScreenAlreadyActive
    }

    /**
     * Redirects any vault-backed screen (after the 30-minute background expiry or process death)
     * directly to the normal gallery home screen under the privacy curtain, without ever lifting
     * the curtain or showing stale vault content. Within the 30-minute window [requiresVaultReauth]
     * is true, so [VaultLockActivity] handles re-authentication in place instead.
     */
    fun shouldRedirectExpiredVaultToHome(
        isVaultSurface: Boolean,
        isVaultUnlocked: Boolean,
        requiresVaultReauth: Boolean
    ): Boolean {
        return isVaultSurface && !isVaultUnlocked && !requiresVaultReauth
    }
}
