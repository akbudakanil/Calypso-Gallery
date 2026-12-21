package org.fossify.gallery.helpers

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.GetChars
import android.text.method.PasswordTransformationMethod
import android.text.method.TransformationMethod
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.google.android.material.textfield.TextInputLayout
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogVaultSecurityBinding
import org.fossify.gallery.extensions.applyThemedCursor
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.extensions.config

/**
 * Shared controller for vault PIN, alphanumeric password, and biometric authentication inputs
 * backed by [DialogVaultSecurityBinding]. Used by both [VaultSecurityDialog] and [VaultLockActivity].
 */
class VaultAuthInputHelper(
    private val activity: BaseSimpleActivity,
    private val binding: DialogVaultSecurityBinding,
    expectedPinLength: Int? = null
) {
    /** Grows with the input: a PIN is no longer capped at 16 digits. */
    private var currentPin = CharArray(INITIAL_PIN_CAPACITY)

    /** 0 while a new PIN is being defined; otherwise the digit count saved at setup. */
    private val fixedPinLength: Int = maxOf(0, expectedPinLength ?: activity.config.vaultPinLength)

    /** User preference: draw one dot per digit. The view is also hidden for PINs longer than 12. */
    private val showPinDots: Boolean = activity.config.showVaultPinDots

    private var pinLength = 0
    private var isBusy = false
    private var biometricKeyInvalidated = false
    private var biometricPromptInFlight = false
    private var activeBiometricPrompt: BiometricPrompt? = null

    /** Notified whenever the entered PIN changes (used by the strength meter in setup mode). */
    var onPinChanged: ((CharArray) -> Unit)? = null

    /**
     * True while a keyfile is included in the current attempt (ADR 0012 D1 revised):
     * the minimum-length gate is lifted, so an empty or 1-3 character secret may be
     * submitted and the composite KDF decides. Evaluated at submit time because the
     * keyfile switch/selection can change after this helper is wired up.
     */
    var shortSecretAllowed: () -> Boolean = { false }

    /** Overrides the generic too-short message (e.g. keyfile removal in change mode). */
    var shortSecretBlockedMessageRes: (() -> Int?)? = null

    fun setInputsEnabled(enabled: Boolean) {
        val pinButtons = listOf(
            binding.pin0, binding.pin1, binding.pin2, binding.pin3, binding.pin4,
            binding.pin5, binding.pin6, binding.pin7, binding.pin8, binding.pin9,
            binding.pinBackspace, binding.pinOk
        )
        pinButtons.forEach { it.isEnabled = enabled }
        binding.vaultPasswordInput.isEnabled = enabled
        binding.vaultPasswordOkBtn.isEnabled = enabled
        binding.vaultBiometricBtn.isEnabled = enabled
        binding.vaultBruteForceHolder.isEnabled = enabled
        binding.vaultTabs.isEnabled = enabled
    }

    fun applyThemeColors(translucentSurfaces: Boolean = false) {
        val palette = AppearanceManager.resolve(activity, activity.config)
        val hideKeyPresses = activity.config.hideVaultKeyPresses
        val isLightBg = ColorUtils.calculateLuminance(palette.background) > 0.5
        val surfaceColor = if (translucentSurfaces) {
            ColorUtils.setAlphaComponent(palette.surface, if (isLightBg) 232 else 208)
        } else {
            palette.surface
        }
        val cardBorderColor = if (translucentSurfaces) {
            ColorUtils.blendARGB(palette.border, palette.text, 0.08f)
        } else {
            palette.border
        }
        val density = activity.resources.displayMetrics.density
        val strokePx = (1f * density).toInt().coerceAtLeast(1)
        val disabledTextColor = ColorUtils.setAlphaComponent(palette.text, DISABLED_TEXT_ALPHA)
        val buttonTextColors = ColorStateList(
            arrayOf(
                intArrayOf(-android.R.attr.state_enabled),
                intArrayOf(),
            ),
            intArrayOf(
                disabledTextColor,
                palette.text,
            ),
        )
        val primaryButtonTextColors = ColorStateList(
            arrayOf(
                intArrayOf(-android.R.attr.state_enabled),
                intArrayOf(),
            ),
            intArrayOf(
                ColorUtils.setAlphaComponent(palette.onPrimary, DISABLED_TEXT_ALPHA),
                palette.onPrimary,
            ),
        )
        val rippleColor = ColorStateList.valueOf(ColorUtils.setAlphaComponent(palette.text, BUTTON_RIPPLE_ALPHA))
        val primaryRipple = ColorStateList.valueOf(ColorUtils.setAlphaComponent(palette.onPrimary, BUTTON_RIPPLE_ALPHA))
        val cornerRadiusPx = 16f * density

        val digitButtons = listOf(
            binding.pin0, binding.pin1, binding.pin2, binding.pin3, binding.pin4,
            binding.pin5, binding.pin6, binding.pin7, binding.pin8, binding.pin9
        )
        digitButtons.forEach { button ->
            button.setTextColor(buttonTextColors)
            val content = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = cornerRadiusPx
                setColor(surfaceColor)
                setStroke(strokePx, cardBorderColor)
            }
            if (hideKeyPresses) {
                button.stateListAnimator = null
                button.background = content
            } else {
                val mask = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerRadiusPx
                    setColor(Color.WHITE)
                }
                button.background = RippleDrawable(rippleColor, content, mask)
            }
        }

        // Backspace key: clean borderless tonal surface
        binding.pinBackspace.setTextColor(palette.secondary)
        if (hideKeyPresses) {
            binding.pinBackspace.stateListAnimator = null
            binding.pinBackspace.background = null
        } else {
            binding.pinBackspace.background = RippleDrawable(
                rippleColor,
                null,
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = cornerRadiusPx
                    setColor(Color.WHITE)
                }
            )
        }

        // Confirm buttons: high-contrast primary rounded squares with a centred checkmark.
        listOf(
            binding.pinOk to cornerRadiusPx,
            binding.vaultPasswordOkBtn to 12f * density
        ).forEach { (btn, radius) ->
            btn.setTextColor(primaryButtonTextColors)
            val content = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radius
                setColor(palette.primary)
            }
            if (hideKeyPresses) {
                btn.stateListAnimator = null
                btn.background = content
            } else {
                val mask = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radius
                    setColor(Color.WHITE)
                }
                btn.background = RippleDrawable(primaryRipple, content, mask)
            }
        }

        // Both confirm keys use the same centred slim vector check, tinted to the theme's onPrimary.
        binding.pinOkIcon.imageTintList = primaryButtonTextColors
        binding.vaultPasswordOkIcon.imageTintList = primaryButtonTextColors

        // Legacy bullet dots inherit the fullscreen dialog's white text color; tie it to the theme.
        binding.vaultPinDotsLegacy.setTextColor(palette.text)

        // Compact fit-content PIN capsule (34dp soft pill with adaptive 9.2dp -> 8.0dp slots)
        val capsuleFillColor = ColorUtils.setAlphaComponent(
            palette.surface,
            if (isLightBg) PIN_CAPSULE_LIGHT_ALPHA else PIN_CAPSULE_DARK_ALPHA,
        )
        val capsuleBorderColor = ColorUtils.setAlphaComponent(cardBorderColor, PIN_CAPSULE_BORDER_ALPHA)
        binding.vaultPinDots.background = null
        binding.vaultPinDots.setColors(
            filledColor = palette.text,
            ringFillColor = Color.TRANSPARENT,
            ringStrokeColor = ColorUtils.setAlphaComponent(palette.secondary, PIN_RING_IDLE_ALPHA),
        )
        binding.vaultPinDots.setCapsuleStyle(
            capsuleFillColor = capsuleFillColor,
            capsuleBorderColor = capsuleBorderColor,
        )

        binding.vaultStatusLabel.setTextColor(palette.text)
        binding.vaultBruteForceHolder.setTextColor(palette.text)
        binding.vaultNoRecoveryWarning.setTextColor(palette.secondary)

        // Sleek pill biometric button with fingerprint icon
        applyBiometricButtonStyle(
            context = activity,
            button = binding.vaultBiometricBtn,
            palette = palette,
            surfaceColor = surfaceColor,
            borderColor = cardBorderColor,
        )

        binding.vaultPasswordInputLayout.setColors(palette.text, palette.primary, palette.background)
        val selStart = binding.vaultPasswordInput.selectionStart
        val selEnd = binding.vaultPasswordInput.selectionEnd
        if (hideKeyPresses) {
            binding.vaultPasswordInputLayout.endIconMode = TextInputLayout.END_ICON_NONE
            binding.vaultPasswordInput.transformationMethod = ImmediateMaskTransformationMethod()
        } else {
            binding.vaultPasswordInputLayout.endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
            binding.vaultPasswordInputLayout.setEndIconTintList(ColorStateList.valueOf(palette.secondary))
            if (binding.vaultPasswordInput.transformationMethod !is PasswordTransformationMethod) {
                binding.vaultPasswordInput.transformationMethod = PasswordTransformationMethod.getInstance()
            }
        }
        val textLen = binding.vaultPasswordInput.text?.length ?: 0
        if (selStart >= 0 && selEnd >= 0) {
            binding.vaultPasswordInput.setSelection(
                selStart.coerceIn(0, textLen),
                selEnd.coerceIn(0, textLen)
            )
        }
        binding.vaultPasswordInput.setTextColor(palette.text)
        binding.vaultPasswordInput.setHintTextColor(palette.secondary)
        // Material's TextInputLayout repaints the caret with colorControlActivated on focus, which
        // was overriding our runtime cursor drawable with the library's green accent.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            binding.vaultPasswordInputLayout.setCursorColor(ColorStateList.valueOf(palette.primary))
        }
        binding.vaultPasswordInput.applyThemedCursor(palette.primary)

        // On tablets (sw600dp+), frame the centered vault form in a translucent frosted card so
        // the ambient backdrop acts as a deliberate focus frame rather than empty space.
        if (activity.resources.configuration.smallestScreenWidthDp >= 600) {
            val cardBase = ColorUtils.blendARGB(palette.background, palette.surface, 0.65f)
            val cardAlpha = if (isLightBg) 230 else 210
            val cardBgColor = ColorUtils.setAlphaComponent(cardBase, cardAlpha)
            val frameBorderColor = ColorUtils.blendARGB(palette.border, palette.text, 0.08f)
            binding.vaultSecurityRoot.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 26f * density
                setColor(cardBgColor)
                setStroke(strokePx, frameBorderColor)
            }
            val padH = (28f * density).toInt()
            val padTop = (28f * density).toInt()
            val padBottom = (24f * density).toInt()
            binding.vaultSecurityRoot.setPadding(padH, padTop, padH, padBottom)
        }
    }

    fun applyTouchFilter() {
        binding.root.filterTouchesWhenObscured = true
        binding.vaultPinHolder.filterTouchesWhenObscured = true
        binding.vaultPasswordHolder.filterTouchesWhenObscured = true
    }

    fun setupPinInput(onPinSubmit: (CharArray) -> Unit) {
        val digitButtons = listOf(
            binding.pin0 to '0',
            binding.pin1 to '1',
            binding.pin2 to '2',
            binding.pin3 to '3',
            binding.pin4 to '4',
            binding.pin5 to '5',
            binding.pin6 to '6',
            binding.pin7 to '7',
            binding.pin8 to '8',
            binding.pin9 to '9'
        )

        for ((btn, digit) in digitButtons) {
            btn.setOnClickListener {
                if (pinLength == currentPin.size) {
                    val expanded = currentPin.copyOf(currentPin.size * 2)
                    currentPin.fill('\u0000')
                    currentPin = expanded
                }
                currentPin[pinLength++] = digit
                updatePinDots()
            }
        }

        binding.pinBackspace.setOnClickListener {
            if (pinLength > 0) {
                pinLength--
                currentPin[pinLength] = '\u0000'
                updatePinDots()
            }
        }

        binding.pinBackspace.setOnLongClickListener {
            currentPin.fill('\u0000')
            pinLength = 0
            updatePinDots()
            true
        }

        binding.pinOk.setOnClickListener {
            if (!VaultCredentialPolicy.isSecretLengthAllowed(pinLength, shortSecretAllowed(), MIN_PIN_LENGTH)) {
                val blockedRes = shortSecretBlockedMessageRes?.invoke()
                activity.toast(blockedRes ?: org.fossify.commons.R.string.pin_must_be_4_digits_long)
            } else {
                val chars = currentPin.copyOf(pinLength)
                try {
                    onPinSubmit(chars)
                } finally {
                    chars.fill('\u0000')
                }
            }
        }
    }

    fun setupPasswordInput(onPasswordSubmit: (CharArray) -> Unit) {
        binding.vaultPasswordOkBtn.setOnClickListener {
            submitPassword(onPasswordSubmit)
        }
        binding.vaultPasswordInput.setOnClickListener {
            // The IME is deliberately left closed when the prompt appears so the biometric
            // button stays visible; open it only when the user taps the password field.
            activity.showKeyboard(binding.vaultPasswordInput)
        }
        binding.vaultPasswordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_NULL) {
                submitPassword(onPasswordSubmit)
                true
            } else {
                false
            }
        }
    }

    private fun submitPassword(onPasswordSubmit: (CharArray) -> Unit) {
        // A disabled field can still deliver a queued IME "Done" action; ignore it so a check
        // running on the background thread cannot be submitted twice.
        if (!binding.vaultPasswordInput.isEnabled) return
        val editable = binding.vaultPasswordInput.text ?: return
        val len = editable.length
        if (!VaultCredentialPolicy.isSecretLengthAllowed(len, shortSecretAllowed())) {
            val blockedRes = shortSecretBlockedMessageRes?.invoke()
            activity.toast(blockedRes ?: R.string.password_must_be_at_least_4_characters)
            return
        }
        val chars = CharArray(len) { editable[it] }
        try {
            onPasswordSubmit(chars)
        } finally {
            chars.fill('\u0000')
        }
    }

    fun showProtectionType(type: Int, focusWindow: Window?) {
        val resolvedType = if (type == PROTECTION_PASSWORD) PROTECTION_PASSWORD else PROTECTION_PIN
        clearInputs()
        binding.vaultPatternHolder.beGone()
        binding.vaultPinHolder.beVisibleIf(resolvedType == PROTECTION_PIN)
        binding.vaultPasswordHolder.beVisibleIf(resolvedType == PROTECTION_PASSWORD)

        if (resolvedType == PROTECTION_PASSWORD) {
            focusPasswordInput(focusWindow)
        } else {
            activity.hideKeyboard()
        }
    }

    fun focusPasswordInput(window: Window?) {
        window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        // Keep the IME closed when the prompt is (re)shown. On a background / screen-off return
        // an auto-opened keyboard covers the biometric button. The user either taps the biometric
        // option or taps the password field, which shows the keyboard (see setupPasswordInput).
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
    }

    fun clearInputs() {
        currentPin.fill('\u0000')
        pinLength = 0
        updatePinDots()
        wipeEditableBuffer(binding.vaultPasswordInput.text)
        clearEditorUndoHistory(binding.vaultPasswordInput)
    }

    private fun wipeEditableBuffer(editable: android.text.Editable?) {
        if (editable == null) return
        // Zero the backing char[] mText directly FIRST so Editor's UndoManager never snapshots the
        // old plaintext into EditOperation.mOldText via editable.replace(...).
        val wipedBacking = zeroBackingCharArray(editable)
        if (!wipedBacking && editable.isNotEmpty()) {
            val len = editable.length
            val zeros = java.nio.CharBuffer.wrap(CharArray(len))
            runCatching { editable.replace(0, len, zeros) }
        }
        editable.clear()
    }

    private fun zeroBackingCharArray(target: Any): Boolean = runCatching {
        var cls: Class<*>? = target.javaClass
        while (cls != null && cls != Any::class.java) {
            val field = cls.declaredFields.firstOrNull { it.name == "mText" && it.type == CharArray::class.java }
            if (field != null) {
                field.isAccessible = true
                val buffer = field.get(target) as? CharArray ?: return@runCatching false
                buffer.fill('\u0000')
                return@runCatching true
            }
            cls = cls.superclass
        }
        false
    }.getOrDefault(false)

    private fun clearEditorUndoHistory(textView: TextView) {
        // Android's EditText records EditOperation.mOldText / mNewText inside Editor.mUndoManager
        // while typing; forget all undo/redo entries so plaintext Strings are released immediately.
        runCatching {
            val editorField = TextView::class.java.getDeclaredField("mEditor").apply { isAccessible = true }
            val editor = editorField.get(textView) ?: return@runCatching
            val undoField = editor.javaClass.getDeclaredField("mUndoManager").apply { isAccessible = true }
            val undoManager = undoField.get(editor) ?: return@runCatching
            val forget = undoManager.javaClass.methods.firstOrNull {
                it.name == "forgetUndos" && it.parameterTypes.size == 2
            }
            forget?.invoke(undoManager, null, -1)
            val forgetRedos = undoManager.javaClass.methods.firstOrNull {
                it.name == "forgetRedos" && it.parameterTypes.size == 2
            }
            forgetRedos?.invoke(undoManager, null, -1)
        }
    }

    private fun updatePinDots() {
        onPinChanged?.invoke(currentPin.copyOf(pinLength))
        // Use the fixed-slot capsule only when the setting is enabled and a known PIN length up to
        // 12 digits is being verified. Setup/change-password mode (fixedPinLength == 0) and any
        // entry beyond 12 digits always show standard bullets so digits never vanish from view.
        if (!shouldUsePinCapsule(showPinDots, fixedPinLength, pinLength)) {
            binding.vaultPinDots.beGone()
            binding.vaultPinDotsLegacy.beVisible()
            binding.vaultPinDotsLegacy.text = "•".repeat(pinLength)
            return
        }
        binding.vaultPinDotsLegacy.beGone()
        binding.vaultPinDots.beVisible()
        binding.vaultPinDots.setDots(fixedPinLength, pinLength)
    }

    fun setupBiometricButton(enabled: Boolean, onAuthenticated: () -> Unit) {
        biometricKeyInvalidated = false
        if (enabled && CryptoManager.canUnlockWithBiometrics(activity)) {
            binding.vaultBiometricBtn.beVisible()
            binding.vaultBiometricBtn.setOnClickListener {
                promptBiometricUnlock(isAutoTrigger = false, onAuthenticated = onAuthenticated)
            }
        } else {
            binding.vaultBiometricBtn.beGone()
        }
    }

    fun resetBiometricPromptState() {
        biometricPromptInFlight = false
        activeBiometricPrompt = null
    }

    /**
     * The user dismissed the system prompt via its negative button (or cancel gestures).
     * Cancel explicitly so OEM prompts cannot linger, then bring the credential entry the
     * prompt came from back into focus instead of leaving the user on a dead screen.
     */
    private fun onBiometricPromptDismissedByUser() {
        activeBiometricPrompt?.cancelAuthentication()
        activeBiometricPrompt = null
        biometricPromptInFlight = false
        if (binding.vaultPasswordHolder.visibility == View.VISIBLE) {
            binding.vaultPasswordInput.requestFocus()
            activity.showKeyboard(binding.vaultPasswordInput)
        }
    }

    private fun onBiometricPromptError(errorCode: Int) {
        when (errorCode) {
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_CANCELED -> onBiometricPromptDismissedByUser()
            else -> {
                activeBiometricPrompt = null
                biometricPromptInFlight = false
            }
        }
    }

    fun promptBiometricUnlock(
        isAutoTrigger: Boolean = false,
        onAuthenticated: () -> Unit
    ) {
        if (biometricPromptInFlight || activity.isFinishing || activity.isDestroyed) return
        if (isAutoTrigger && CryptoManager.isDeviceLocked(activity)) return

        if (biometricKeyInvalidated) {
            if (!isAutoTrigger) {
                showInvalidatedBiometricPrompt()
            }
            return
        }

        if (!CryptoManager.canUnlockWithBiometrics(activity)) return

        var cipherResult = CryptoManager.getBiometricDecryptCipherResult(activity)
        if (!isAutoTrigger && cipherResult == BiometricCipherResult.TransientError) {
            cipherResult = CryptoManager.getBiometricDecryptCipherResult(activity)
        }

        when (cipherResult) {
            is BiometricCipherResult.Ready -> {
                showCryptoBiometricPrompt(cipherResult.cipher, onAuthenticated)
            }
            BiometricCipherResult.KeyInvalidated -> {
                biometricKeyInvalidated = true
                if (isAutoTrigger) {
                    activity.toast(R.string.biometric_key_invalidated)
                } else {
                    showInvalidatedBiometricPrompt()
                }
            }
            BiometricCipherResult.DeviceLocked,
            BiometricCipherResult.TransientError -> {
                // Keep biometric key and button intact so the user can retry once Keystore/keyguard settles.
                if (!isAutoTrigger) {
                    activity.toast(org.fossify.commons.R.string.an_error_occurred)
                }
            }
            BiometricCipherResult.Unavailable -> Unit
        }
    }

    private fun buildBiometricPromptInfo(): BiometricPrompt.PromptInfo {
        // BIOMETRIC_STRONG without DEVICE_CREDENTIAL requires a negative button:
        // PromptInfo.Builder.build() throws IllegalArgumentException ("Negative text must
        // be set and non-empty.") otherwise. A plain Cancel (like KeePassDX) dismisses the
        // prompt back to the credential entry already behind it; onBiometricPromptError
        // cancels explicitly and refocuses that entry.
        return BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.biometric_unlock_vault))
            .setSubtitle(activity.getString(R.string.biometric_unlock_prompt))
            .setNegativeButtonText(activity.getString(android.R.string.cancel))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
    }

    private fun showCryptoBiometricPrompt(
        cipher: javax.crypto.Cipher,
        onAuthenticated: () -> Unit
    ) {
        val biometricPrompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    activeBiometricPrompt = null
                    biometricPromptInFlight = false
                    val authCipher = result.cryptoObject?.cipher
                    if (authCipher != null && CryptoManager.completeBiometricUnlock(activity, authCipher)) {
                        activity.applyScreenCapturePolicy()
                        activity.hideKeyboard()
                        onAuthenticated()
                    } else {
                        activity.toast(org.fossify.commons.R.string.an_error_occurred)
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Negative button / cancel: dismiss explicitly and refocus credential entry.
                    onBiometricPromptError(errorCode)
                }

                override fun onAuthenticationFailed() {
                    // Fingerprint unrecognized; BiometricPrompt allows retry
                }
            }
        )
        activeBiometricPrompt = biometricPrompt
        biometricPromptInFlight = true
        try {
            // PromptInfo is built inside the try so a validation failure degrades to a
            // toast instead of crashing the vault entry flow.
            biometricPrompt.authenticate(buildBiometricPromptInfo(), BiometricPrompt.CryptoObject(cipher))
        } catch (_: Throwable) {
            activeBiometricPrompt = null
            biometricPromptInFlight = false
            activity.toast(org.fossify.commons.R.string.an_error_occurred)
        }
    }

    private fun showInvalidatedBiometricPrompt() {
        if (!CryptoManager.isBiometricHardwareAvailable(activity)) {
            activity.toast(R.string.biometric_key_invalidated)
            return
        }
        val biometricPrompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    activeBiometricPrompt = null
                    biometricPromptInFlight = false
                    // The hardware key was permanently invalidated by Android; never unlock without a valid CryptoObject.
                    activity.toast(R.string.biometric_key_invalidated)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onBiometricPromptError(errorCode)
                }

                override fun onAuthenticationFailed() {
                    // Fingerprint unrecognized; BiometricPrompt allows retry
                }
            }
        )
        activeBiometricPrompt = biometricPrompt
        biometricPromptInFlight = true
        try {
            biometricPrompt.authenticate(buildBiometricPromptInfo())
        } catch (_: Throwable) {
            activeBiometricPrompt = null
            biometricPromptInFlight = false
            activity.toast(R.string.biometric_key_invalidated)
        }
    }

    fun unlockWithSecretAsync(
        secret: CharArray,
        currentType: Int,
        keyfileMaterial: ByteArray? = null,
        rewrapKdfOnSuccess: Boolean = false,
        onPreExecute: (() -> Unit)? = null,
        onPostExecute: (() -> Unit)? = null,
        onResult: (Boolean) -> Unit
    ) {
        if (isBusy) return
        isBusy = true
        setInputsEnabled(false)
        onPreExecute?.invoke()
        binding.vaultStatusLabel.beVisible()
        binding.vaultStatusLabel.setText(R.string.unlocking_encrypted_vault)

        val secretCopy = secret.copyOf()
        val keyfileCopy = keyfileMaterial?.copyOf()
        val enteredLength = secretCopy.size
        ensureBackgroundThread {
            val unlocked = try {
                if (rewrapKdfOnSuccess) {
                    CryptoManager.rewrapVaultHeaderWithCurrentKdf(activity, secretCopy, keyfileCopy)
                } else {
                    CryptoManager.unlockWithSecret(activity, secretCopy, keyfileCopy)
                }
            } catch (_: OutOfMemoryError) {
                System.gc()
                false
            } catch (_: Throwable) {
                false
            } finally {
                secretCopy.fill('\u0000')
                keyfileCopy?.fill(0)
            }

            activity.runOnUiThread {
                isBusy = false
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                setInputsEnabled(true)
                onPostExecute?.invoke()
                if (unlocked) {
                    lastAuthenticatedPinLength = if (currentType == PROTECTION_PIN) enteredLength else 0
                    activity.config.hiddenProtectionType = currentType
                    if (!rewrapKdfOnSuccess) {
                        activity.applyScreenCapturePolicy()
                    }
                    activity.hideKeyboard()
                    onResult(true)
                } else {
                    clearInputs()
                    val errId = if (currentType == PROTECTION_PASSWORD) {
                        R.string.vault_wrong_password_or_keyfile
                    } else {
                        R.string.vault_wrong_pin_or_keyfile
                    }
                    activity.toast(errId)
                    onResult(false)
                }
            }
        }
    }

    fun unlockWithSecret(
        secret: CharArray,
        currentType: Int,
        keyfileMaterial: ByteArray? = null
    ): Boolean {
        val unlocked = CryptoManager.unlockWithSecret(activity, secret, keyfileMaterial)
        if (unlocked) {
            activity.config.hiddenProtectionType = currentType
            activity.applyScreenCapturePolicy()
            activity.hideKeyboard()
            return true
        }
        clearInputs()
        val errId = if (currentType == PROTECTION_PASSWORD) {
            R.string.vault_wrong_password_or_keyfile
        } else {
            R.string.vault_wrong_pin_or_keyfile
        }
        activity.toast(errId)
        return false
    }

    private class ImmediateMaskTransformationMethod : TransformationMethod {
        override fun getTransformation(source: CharSequence, view: View): CharSequence {
            return MaskedCharSequence(source)
        }

        override fun onFocusChanged(
            view: View?,
            sourceText: CharSequence?,
            focused: Boolean,
            direction: Int,
            previouslyFocusedRect: Rect?
        ) = Unit

        private class MaskedCharSequence(private val source: CharSequence) : CharSequence, GetChars {
            override val length: Int get() = source.length
            override fun get(index: Int): Char = MASK_CHAR
            override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
                return MaskedCharSequence(source.subSequence(startIndex, endIndex))
            }

            override fun getChars(start: Int, end: Int, dest: CharArray, destoff: Int) {
                val count = (end - start).coerceAtLeast(0)
                for (i in 0 until count) {
                    dest[destoff + i] = MASK_CHAR
                }
            }
        }

        companion object {
            private const val MASK_CHAR = '\u2022'
        }
    }

    companion object {
        /** Temporarily unavailable back arrow; matches DISABLED_TEXT_ALPHA (~0.38). Colour stays theme-driven. */
        const val DISABLED_BACK_ALPHA = 0.4f
        /** Ephemeral in-memory PIN length from the last PIN authentication, used only when enabling PIN dots. */
        @Volatile
        var lastAuthenticatedPinLength: Int = 0
        /**
         * Process-local RAM-only flag set when the active vault's PIN is observed to exceed
         * [VAULT_PIN_DOTS_MAX_LENGTH]. Never persisted to disk (see ADR 0008 §4.5) so no length
         * threshold bit leaks via SharedPreferences or backups; hides the PIN-dot toggle in
         * Settings for the remainder of the current process.
         */
        @Volatile
        var pinDotsHiddenForLongPinInProcess: Boolean = false
        private const val DISABLED_TEXT_ALPHA = 0x61
        private const val BUTTON_RIPPLE_ALPHA = 0x1F
        private const val PIN_CAPSULE_LIGHT_ALPHA = 230
        private const val PIN_CAPSULE_DARK_ALPHA = 184
        private const val PIN_CAPSULE_BORDER_ALPHA = 199
        private const val PIN_RING_IDLE_ALPHA = 133
        private const val PIN_BUTTON_RIPPLE_RADIUS_DP = 12f
        private const val INITIAL_PIN_CAPACITY = 16
        private const val MIN_PIN_LENGTH = 4

        /**
         * Returns true only when the fixed-slot PIN capsule should be shown. Setup and
         * change-password flows (`fixedPinLength <= 0`) and entries exceeding
         * [VAULT_PIN_DOTS_MAX_LENGTH] always fall back to standard bullets.
         */
        internal fun shouldUsePinCapsule(
            showPinDots: Boolean,
            fixedPinLength: Int,
            pinLength: Int,
        ): Boolean {
            if (!showPinDots || fixedPinLength <= 0) return false
            return maxOf(fixedPinLength, pinLength) <= VAULT_PIN_DOTS_MAX_LENGTH
        }

        /**
         * Styles a biometric trigger button with the encrypted vault's pill appearance:
         * theme surface fill, 1dp border, 24dp pill corners, subtle ripple, and 20dp
         * tinted fingerprint icon. Shared between vault unlock and Fossify password flows.
         */
        fun applyBiometricButtonStyle(
            context: Context,
            button: TextView,
            palette: AppearancePalette,
            surfaceColor: Int = palette.surface,
            borderColor: Int = palette.border,
        ) {
            val density = context.resources.displayMetrics.density
            val strokePx = (1f * density).toInt().coerceAtLeast(1)
            val rippleColor = ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(palette.text, BUTTON_RIPPLE_ALPHA)
            )
            val bioRadius = 24f * density
            val bioContent = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = bioRadius
                setColor(surfaceColor)
                setStroke(strokePx, borderColor)
            }
            val bioMask = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = bioRadius
                setColor(Color.WHITE)
            }
            button.setTextColor(palette.text)
            button.backgroundTintList = null
            button.background = RippleDrawable(rippleColor, bioContent, bioMask)
            val fpIcon = ContextCompat.getDrawable(context, R.drawable.ic_onboarding_fingerprint)?.mutate()?.apply {
                val size = (20f * density).toInt()
                setBounds(0, 0, size, size)
                setTint(palette.text)
            }
            button.setCompoundDrawablesRelative(fpIcon, null, null, null)
        }
    }
}
