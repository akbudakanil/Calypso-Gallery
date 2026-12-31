package org.fossify.gallery.helpers

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.extensions.config

/**
 * Classification of a window under ADR 0015:
 * - [CREDENTIAL]: credential entry / unlock surfaces, always protected regardless of preferences.
 * - [ORDINARY]: all other Activities and dialogs, protected by the screen-capture policy.
 */
enum class ScreenCaptureSurface {
    CREDENTIAL,
    ORDINARY,
}

/**
 * Pure policy input (ADR 0015, amended 2026-12-21).
 * Pending vault re-authentication (`requiresVaultReauth`) and application-password state
 * (`isAppPasswordProtectionOn`) are intentionally excluded from `FLAG_SECURE` decisions.
 *
 * On Android 12 and below ([supportsRecentsScreenshotControl] == false), `FLAG_SECURE` is
 * mandatory while the vault is unlocked because `Activity.setRecentsScreenshotEnabled(false)`
 * does not exist to prevent Recents task-snapshot leaks independently of `FLAG_SECURE`.
 */
data class ScreenCaptureState(
    val surface: ScreenCaptureSurface,
    val globalBlockScreenshots: Boolean,
    val isVaultUnlocked: Boolean,
    val blockVaultScreenshots: Boolean,
    val isVaultSurface: Boolean = false,
    val supportsRecentsScreenshotControl: Boolean = true,
)

/**
 * Decoupled window-protection decision:
 * - [blockCapture]: controls `WindowManager.LayoutParams.FLAG_SECURE` (screenshots & screen recording).
 * - [hardenWindow]: controls Recents task-snapshot suppression (`setRecentsScreenshotEnabled(false)`),
 *   overlay-window hiding (`setHideOverlayWindows(true)`), autofill exclusion, content-capture
 *   exclusion, and accessibility sensitivity. Remains active whenever the vault is unlocked or the
 *   window is a vault surface, even when the user disables [Config.blockVaultScreenshots] on API 33+.
 */
data class ScreenCaptureProtection(
    val blockCapture: Boolean,
    val hardenWindow: Boolean,
)

var Config.globalBlockScreenshots: Boolean
    get() = context.getSharedPrefs().getBoolean(GLOBAL_BLOCK_SCREENSHOTS, false)
    set(value) = context.getSharedPrefs().edit {
        putBoolean(GLOBAL_BLOCK_SCREENSHOTS, value)
        putBoolean(GLOBAL_BLOCK_SCREENSHOTS_MIGRATED, true)
    }

var Config.globalBlockScreenshotsMigrated: Boolean
    get() = context.getSharedPrefs().getBoolean(GLOBAL_BLOCK_SCREENSHOTS_MIGRATED, false)
    set(value) = context.getSharedPrefs().edit { putBoolean(GLOBAL_BLOCK_SCREENSHOTS_MIGRATED, value) }

internal val Config.hasExplicitGlobalBlockScreenshots: Boolean
    get() = context.getSharedPrefs().contains(GLOBAL_BLOCK_SCREENSHOTS)

object ScreenCapturePolicy {

    @VisibleForTesting
    internal var sdkIntProvider: () -> Int = { Build.VERSION.SDK_INT }

    /**
     * Allowing screenshots inside the encrypted vault while still blocking Recents task snapshots
     * requires Android 13 (API 33) `Activity.setRecentsScreenshotEnabled(false)`. On older Android
     * versions the vault screenshot toggle is hidden and `FLAG_SECURE` stays mandatory in the vault.
     */
    fun canAllowVaultScreenshots(sdkInt: Int = sdkIntProvider()): Boolean =
        sdkInt >= Build.VERSION_CODES.TIRAMISU

    /**
     * Pure `FLAG_SECURE` decision formula (ADR 0015 §2.1, amended 2026-12-21):
     * `blockCapture = CREDENTIAL OR globalBlockScreenshots OR (isVaultUnlocked AND effectiveBlockVault)`
     * where `effectiveBlockVault = !supportsRecentsScreenshotControl || blockVaultScreenshots`.
     */
    fun shouldProtect(state: ScreenCaptureState): Boolean {
        val effectiveBlockVault = !state.supportsRecentsScreenshotControl || state.blockVaultScreenshots
        return state.surface == ScreenCaptureSurface.CREDENTIAL ||
            state.globalBlockScreenshots ||
            (state.isVaultUnlocked && effectiveBlockVault)
    }

    /**
     * Pure non-capture window hardening decision (Recents suppression, overlay hiding, autofill,
     * content-capture, and accessibility sensitivity). Never weakened by turning off
     * [Config.blockVaultScreenshots] while the vault is unlocked or on a vault surface.
     */
    fun shouldHardenWindow(state: ScreenCaptureState): Boolean {
        return shouldProtect(state) || state.isVaultUnlocked || state.isVaultSurface
    }

    fun evaluate(state: ScreenCaptureState): ScreenCaptureProtection {
        val blockCapture = shouldProtect(state)
        val hardenWindow = blockCapture || state.isVaultUnlocked || state.isVaultSurface
        return ScreenCaptureProtection(blockCapture = blockCapture, hardenWindow = hardenWindow)
    }

    /**
     * One-time upgrade migration (ADR 0015 §2.2): users who already had application-password
     * protection enabled receive [Config.globalBlockScreenshots] = true once, preserving their
     * previous all-windows capture protection without ever overwriting subsequent changes.
     */
    fun ensureGlobalMigration(config: Config) {
        if (config.globalBlockScreenshotsMigrated) return
        if (!config.hasExplicitGlobalBlockScreenshots && config.isAppPasswordProtectionOn) {
            config.globalBlockScreenshots = true
        } else {
            config.globalBlockScreenshotsMigrated = true
        }
    }

    fun evaluate(
        context: Context,
        surface: ScreenCaptureSurface = ScreenCaptureSurface.ORDINARY,
        isVaultSurface: Boolean = false,
        sdkInt: Int = sdkIntProvider(),
    ): ScreenCaptureProtection {
        val cfg = context.config
        ensureGlobalMigration(cfg)
        return evaluate(
            ScreenCaptureState(
                surface = surface,
                globalBlockScreenshots = cfg.globalBlockScreenshots,
                isVaultUnlocked = CryptoManager.isVaultUnlocked,
                blockVaultScreenshots = cfg.blockVaultScreenshots,
                isVaultSurface = isVaultSurface,
                supportsRecentsScreenshotControl = canAllowVaultScreenshots(sdkInt),
            )
        )
    }

    fun shouldProtect(
        context: Context,
        surface: ScreenCaptureSurface = ScreenCaptureSurface.ORDINARY,
        sdkInt: Int = sdkIntProvider(),
    ): Boolean = evaluate(context = context, surface = surface, sdkInt = sdkInt).blockCapture

    /**
     * Single window-application path (ADR 0015 §3, amended 2026-12-21): applies `FLAG_SECURE`
     * from [ScreenCaptureProtection.blockCapture], and independently enforces Recents screenshot
     * suppression, overlay-window hiding, and autofill / content-capture / accessibility
     * sensitivity from [ScreenCaptureProtection.hardenWindow].
     */
    fun applyToWindow(
        window: Window,
        protection: ScreenCaptureProtection,
        activity: Activity? = null,
    ) {
        runCatching {
            if (protection.blockCapture) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            val harden = protection.hardenWindow
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                window.setHideOverlayWindows(harden)
            }
            if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.setRecentsScreenshotEnabled(!harden)
            }
            val decorView = window.decorView
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                decorView.importantForAutofill = if (harden) {
                    View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                } else {
                    View.IMPORTANT_FOR_AUTOFILL_AUTO
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                decorView.importantForContentCapture = if (harden) {
                    View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
                } else {
                    View.IMPORTANT_FOR_CONTENT_CAPTURE_AUTO
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                decorView.setAccessibilityDataSensitive(
                    if (harden) {
                        View.ACCESSIBILITY_DATA_SENSITIVE_YES
                    } else {
                        View.ACCESSIBILITY_DATA_SENSITIVE_AUTO
                    }
                )
            }
        }
    }
}

fun Activity.applyScreenCapturePolicy(
    surface: ScreenCaptureSurface = ScreenCaptureSurface.ORDINARY,
) {
    val isVaultSurface = (this as? SimpleActivity)?.isVaultSessionSurface() == true
    val protection = ScreenCapturePolicy.evaluate(
        context = this,
        surface = surface,
        isVaultSurface = isVaultSurface,
    )
    ScreenCapturePolicy.applyToWindow(window = window, protection = protection, activity = this)
}

fun Dialog.applyScreenCapturePolicy(
    surface: ScreenCaptureSurface = ScreenCaptureSurface.ORDINARY,
) {
    trackAsInAppWindow()
    val protection = ScreenCapturePolicy.evaluate(context = context, surface = surface)
    ScreenCapturePolicy.applyToWindow(window = window ?: return, protection = protection)
}
