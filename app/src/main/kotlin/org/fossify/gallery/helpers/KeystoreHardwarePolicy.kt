package org.fossify.gallery.helpers

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import androidx.annotation.VisibleForTesting
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory

/**
 * Shared hardware-backing policy for all Android Keystore vault keys (`K_bio` and `K_boot`).
 *
 * Devices advertising [PackageManager.FEATURE_STRONGBOX_KEYSTORE] must strictly use StrongBox
 * with zero silent fallback to TEE. Devices without StrongBox hardware may use TEE, while
 * software-only keys are always rejected on every API level.
 */
internal object KeystoreHardwarePolicy {
    @VisibleForTesting
    internal var strongBoxFeatureProvider: (Context) -> Boolean = { context ->
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && runCatching {
            context.packageManager?.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE) == true
        }.getOrDefault(false)
    }

    @VisibleForTesting
    internal fun resetTestHooks() {
        strongBoxFeatureProvider = { context ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && runCatching {
                context.packageManager?.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE) == true
            }.getOrDefault(false)
        }
    }

    fun hasStrongBoxHardware(context: Context): Boolean = strongBoxFeatureProvider(context)

    fun evaluateSecurityLevel(
        sdkInt: Int,
        strongBoxRequired: Boolean,
        securityLevel: Int?,
        insideSecureHardware: Boolean
    ): BiometricHardwareBacking {
        val acceptable = if (sdkInt >= Build.VERSION_CODES.S) {
            isApi31SecurityLevelAcceptable(strongBoxRequired, securityLevel)
        } else {
            insideSecureHardware
        }
        return if (acceptable) {
            BiometricHardwareBacking.HARDWARE_BACKED
        } else {
            BiometricHardwareBacking.SOFTWARE_ONLY
        }
    }

    private fun isApi31SecurityLevelAcceptable(strongBoxRequired: Boolean, securityLevel: Int?): Boolean {
        if (strongBoxRequired) {
            return securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX
        }
        return securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX ||
            securityLevel == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT ||
            securityLevel == KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE
    }

    fun checkKeyHardwareBacking(context: Context, key: SecretKey): BiometricHardwareBacking {
        return try {
            val factory = SecretKeyFactory.getInstance(key.algorithm, CryptoManager.ANDROID_KEYSTORE)
            val keyInfo = factory.getKeySpec(key, KeyInfo::class.java) as? KeyInfo
                ?: return BiometricHardwareBacking.TRANSIENT_ERROR
            val securityLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                keyInfo.securityLevel
            } else {
                null
            }
            @Suppress("DEPRECATION")
            val insideSecureHardware = keyInfo.isInsideSecureHardware
            evaluateSecurityLevel(
                sdkInt = Build.VERSION.SDK_INT,
                strongBoxRequired = hasStrongBoxHardware(context),
                securityLevel = securityLevel,
                insideSecureHardware = insideSecureHardware
            )
        } catch (_: Throwable) {
            BiometricHardwareBacking.TRANSIENT_ERROR
        }
    }
}
