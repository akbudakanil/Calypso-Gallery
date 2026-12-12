package org.fossify.gallery.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.VaultBootGate
import org.fossify.gallery.helpers.requireVaultPasswordAfterReboot

private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"

/**
 * Direct-Boot-aware receiver that purges `K_boot` in StrongBox/TEE on `LOCKED_BOOT_COMPLETED`
 * and cleans up `bootVmkBlob` on `BOOT_COMPLETED` when post-reboot password enforcement is active.
 */
class VaultBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        handleAction(context, intent?.action)
    }

    internal fun handleAction(context: Context, action: String?) {
        val safeAction = action ?: return
        when (safeAction) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                if (VaultBootGate.isRequirePasswordAfterRebootDeviceEncrypted(context)) {
                    VaultBootGate.purgeBootKey()
                }
            }
            Intent.ACTION_BOOT_COMPLETED, ACTION_QUICKBOOT_POWERON -> {
                runCatching {
                    VaultBootGate.syncDeviceEncryptedPolicyFlag(context)
                    if (context.config.requireVaultPasswordAfterReboot) {
                        VaultBootGate.purgeBootKey(context)
                    }
                }
            }
        }
    }
}
