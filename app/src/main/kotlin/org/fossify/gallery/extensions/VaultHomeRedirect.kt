package org.fossify.gallery.extensions

import android.app.Activity
import android.content.Intent
import org.fossify.gallery.activities.EditActivity
import org.fossify.gallery.activities.MainActivity
import org.fossify.gallery.activities.MediaActivity
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.activities.VaultLockActivity
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.DIRECTORY
import org.fossify.gallery.helpers.EXTRA_EXITED_FROM_VAULT
import org.fossify.gallery.helpers.VaultLockPolicy
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.VaultViewPolicy
import org.fossify.gallery.helpers.clearAppImageCaches

/**
 * Returns true when this activity is presenting (or restoring) a vault session surface whose keys
 * are absent and whose 30-minute re-authentication window is no longer active (timeout expired
 * or process was recreated after death).
 */
internal fun Activity.isExpiredVaultHomeRedirectNeeded(): Boolean {
    val simpleActivity = this as? SimpleActivity ?: return false
    if (simpleActivity.mIsRedirectingExpiredVaultToHome || isFinishing || isDestroyed) {
        return false
    }
    val isVaultSurface = when (simpleActivity) {
        is VaultLockActivity -> true
        is EditActivity -> {
            val rawUri = intent?.data?.toString().orEmpty()
            rawUri.isNotEmpty() && CryptoManager.isEncryptedFile(rawUri)
        }
        else -> simpleActivity.isVaultSessionSurface()
    }
    return VaultLockPolicy.shouldRedirectExpiredVaultToHome(
        isVaultSurface = isVaultSurface,
        isVaultUnlocked = simpleActivity.isVaultSessionUnlocked(),
        requiresVaultReauth = VaultSessionManager.isReauthPending()
    )
}

/**
 * Purges local vault UI state, locks the vault, and resets the task stack to the clean normal
 * gallery home screen without transition animation so no vault frame can flash before exit.
 */
internal fun SimpleActivity.redirectExpiredVaultToGalleryHome(markUnlockDeclined: Boolean = false) {
    if (mIsRedirectingExpiredVaultToHome || isFinishing || isDestroyed) {
        return
    }
    mIsRedirectingExpiredVaultToHome = true
    clearVaultSurfaceStateOnExpiry()
    config.temporarilyShowHidden = false
    config.temporarilyShowVaultExcluded = false
    config.resetTempDeleteConfirmation()
    CryptoManager.lockVault(this)
    CryptoManager.clearAppImageCaches(this)
    VaultSessionManager.onVaultExited()
    if (markUnlockDeclined) {
        VaultSessionManager.markUnlockDeclined()
    }

    val showFilesView = VaultViewPolicy.shouldShowFilesOnAppLaunch(config.homeScreenViewOnLaunch)
    config.showAll = showFilesView
    val targetIntent = if (showFilesView) {
        Intent(this, MediaActivity::class.java).apply {
            putExtra(DIRECTORY, "")
            putExtra(EXTRA_EXITED_FROM_VAULT, true)
        }
    } else {
        Intent(this, MainActivity::class.java).apply {
            putExtra(EXTRA_EXITED_FROM_VAULT, true)
        }
    }.apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    startActivity(targetIntent)
    finish()
    @Suppress("DEPRECATION")
    overridePendingTransition(0, 0)
}
