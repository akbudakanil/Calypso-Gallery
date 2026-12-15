package org.fossify.gallery.extensions

import android.app.KeyguardManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import org.fossify.gallery.R

/**
 * Device-owner check for changes to the vault *configuration* (switching or archiving
 * vaults). It never unlocks vault content and never releases a vault key. Devices without a
 * secure lock have no owner signal to check, so the guard is intentionally skipped there.
 *
 * Mirrors SettingsActivity.requireDeviceOwner(): weak biometrics and the device credential
 * are accepted because this is not a crypto-bound vault unlock. Android's system prompt
 * adapts the credential UI to the configured lock type (PIN, pattern, or password).
 */
fun FragmentActivity.verifyDeviceOwner(onConfirmed: () -> Unit) {
    val keyguard = getSystemService(KeyguardManager::class.java)
    if (keyguard?.isDeviceSecure != true) {
        onConfirmed()
        return
    }
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(getString(R.string.device_owner_verify_title))
        .setSubtitle(getString(R.string.device_owner_verify_subtitle))
        .setAllowedAuthenticators(authenticators)
        .build()
    BiometricPrompt(
        this,
        ContextCompat.getMainExecutor(this),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onConfirmed()
            }
        }
    ).authenticate(promptInfo)
}
