package org.fossify.gallery.extensions

import android.app.KeyguardManager
import android.os.Build
import androidx.annotation.StringRes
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
 * Two-stage by design: a single combined weak-biometric + credential prompt may skip an
 * enrolled Class 2 face on some devices and go straight to the credential. So an available
 * weak (or strong) biometric is offered first with a biometric-only prompt, and the device
 * credential (PIN, pattern, or alphanumeric password) is only shown as the fallback when
 * biometrics are unavailable, locked out, timed out, or the user picks the screen-lock
 * button. Back/cancel aborts without falling back.
 */
fun FragmentActivity.verifyDeviceOwner(onConfirmed: () -> Unit) {
    verifyDeviceOwner(
        R.string.device_owner_verify_title,
        R.string.device_owner_verify_subtitle,
        onConfirmed,
    )
}

internal fun FragmentActivity.verifyDeviceOwner(
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    onConfirmed: () -> Unit,
) {
    val keyguard = getSystemService(KeyguardManager::class.java)
    if (keyguard?.isDeviceSecure != true) {
        onConfirmed()
        return
    }
    if (canAuthenticateWeakBiometric()) {
        showWeakBiometricPrompt(titleRes, subtitleRes, onConfirmed)
    } else {
        showDeviceCredentialPrompt(titleRes, subtitleRes, onConfirmed)
    }
}

/**
 * Label for the biometric prompt's fallback button. Prefer the system credential
 * button label (short, adapted to the configured PIN/pattern/password); the system
 * prompt layout alone decides the button's position, so a long custom label only
 * makes it wrap/look irregular. Falls back to the app string when unavailable.
 */
private fun FragmentActivity.deviceCredentialButtonLabel(): CharSequence = try {
    BiometricManager.from(this)
        .getStrings(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        ?.buttonLabel
        ?.takeIf { it.isNotBlank() }
        ?: getString(R.string.device_owner_use_screen_lock)
} catch (_: Throwable) {
    getString(R.string.device_owner_use_screen_lock)
}

private fun FragmentActivity.canAuthenticateWeakBiometric(): Boolean = try {
    BiometricManager.from(this)
        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS
} catch (_: Throwable) {
    false
}

private fun FragmentActivity.showWeakBiometricPrompt(
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    onConfirmed: () -> Unit,
) {
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(getString(titleRes))
        .setSubtitle(getString(subtitleRes))
        .setNegativeButtonText(deviceCredentialButtonLabel())
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        .build()
    BiometricPrompt(
        this,
        ContextCompat.getMainExecutor(this),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onConfirmed()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (shouldFallbackToDeviceCredential(errorCode)) {
                    showDeviceCredentialPrompt(titleRes, subtitleRes, onConfirmed)
                }
            }
        }
    ).authenticate(promptInfo)
}

private fun FragmentActivity.showDeviceCredentialPrompt(
    @StringRes titleRes: Int,
    @StringRes subtitleRes: Int,
    onConfirmed: () -> Unit,
) {
    // Credential-only authenticators are supported from API 30; below that, the combined
    // weak-biometric + credential combination is the supported credential prompt.
    val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    } else {
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
    }
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(getString(titleRes))
        .setSubtitle(getString(subtitleRes))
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

/**
 * Errors after which the device credential may still confirm the owner. A negative-button
 * press means the user chose the "use device screen lock" button; user/system cancellation
 * (Back, tapping outside) aborts the whole check instead of trapping the user in a PIN prompt.
 */
internal fun shouldFallbackToDeviceCredential(errorCode: Int): Boolean = when (errorCode) {
    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
    BiometricPrompt.ERROR_HW_UNAVAILABLE,
    BiometricPrompt.ERROR_HW_NOT_PRESENT,
    BiometricPrompt.ERROR_NO_BIOMETRICS,
    BiometricPrompt.ERROR_LOCKOUT,
    BiometricPrompt.ERROR_LOCKOUT_PERMANENT,
    BiometricPrompt.ERROR_SECURITY_UPDATE_REQUIRED,
    BiometricPrompt.ERROR_TIMEOUT -> true

    else -> false
}
