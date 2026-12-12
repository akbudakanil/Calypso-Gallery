package org.fossify.gallery.helpers

import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.Editable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import androidx.core.graphics.ColorUtils
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.beInvisible
import org.fossify.commons.extensions.beVisible
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogVaultSecurityBinding
import org.fossify.gallery.dialogs.BruteForceDialog
import org.fossify.gallery.extensions.config

/**
 * Sets up the setup-mode brute-force target card and password strength guidance meter
 * for [org.fossify.gallery.dialogs.VaultSecurityDialog].
 */
internal object VaultSetupUiHelper {
    private const val CARD_CORNER_DP = 10f
    private const val STRENGTH_BAR_CORNER_DP = 3f
    private const val STRENGTH_TRACK_BLEND = 0.12f

    fun setupBruteForceCard(
        activity: BaseSimpleActivity,
        binding: DialogVaultSecurityBinding,
        palette: AppearancePalette
    ) {
        val density = activity.resources.displayMetrics.density
        binding.vaultBruteForceHolder.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = CARD_CORNER_DP * density
            setColor(palette.surface)
            setStroke((1f * density).toInt().coerceAtLeast(1), palette.border)
        }
        fun refreshBruteForceLabel() {
            val value = BruteForceDialog.summary(activity)
            binding.vaultBruteForceHolder.text = SpannableStringBuilder().apply {
                append(
                    activity.getString(R.string.brute_force_time_title),
                    StyleSpan(Typeface.BOLD),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                if (value.isNotEmpty()) {
                    append('\n')
                    val valueStart = length
                    append(value)
                    setSpan(
                        ForegroundColorSpan(palette.primary),
                        valueStart,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    append(" · ")
                    val levelStart = length
                    append(BruteForceDialog.levelForCurrentTarget(activity))
                    setSpan(
                        ForegroundColorSpan(palette.secondary),
                        levelStart,
                        length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }
        refreshBruteForceLabel()
        binding.vaultBruteForceHolder.setOnClickListener {
            BruteForceDialog.show(activity) { refreshBruteForceLabel() }
        }
    }

    fun setupStrengthMeter(
        activity: BaseSimpleActivity,
        binding: DialogVaultSecurityBinding,
        inputHelper: VaultAuthInputHelper,
        palette: AppearancePalette
    ) {
        val density = activity.resources.displayMetrics.density
        val strengthRadius = STRENGTH_BAR_CORNER_DP * density
        val track = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = strengthRadius
            setColor(ColorUtils.blendARGB(palette.background, palette.text, STRENGTH_TRACK_BLEND))
        }
        val fill = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = strengthRadius
            setColor(palette.primary)
        }
        binding.vaultStrengthBar.progressDrawable = LayerDrawable(
            arrayOf(track, ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL))
        ).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }
        binding.vaultStrengthLabel.setTextColor(palette.secondary)
        binding.vaultStrengthHolder.beVisible()
        binding.vaultStrengthBar.beInvisible()
        binding.vaultStrengthLabel.beInvisible()

        fun refreshStrength(secret: CharArray, isPin: Boolean) {
            if (secret.isEmpty()) {
                binding.vaultStrengthBar.beInvisible()
                binding.vaultStrengthLabel.beInvisible()
                return
            }
            binding.vaultStrengthBar.beVisible()
            binding.vaultStrengthLabel.beVisible()
            val result = VaultPasswordStrength.evaluate(secret, isPin)
            binding.vaultStrengthBar.progress = result.score
            binding.vaultStrengthLabel.text = activity.getString(
                when (result.level) {
                    VaultPasswordStrength.Level.BAD -> R.string.password_strength_bad
                    VaultPasswordStrength.Level.POOR -> R.string.password_strength_poor
                    VaultPasswordStrength.Level.WEAK -> R.string.password_strength_weak
                    VaultPasswordStrength.Level.GOOD -> R.string.password_strength_good
                    VaultPasswordStrength.Level.EXCELLENT -> R.string.password_strength_excellent
                }
            )
        }
        inputHelper.onPinChanged = { pin ->
            try {
                refreshStrength(pin, true)
            } finally {
                pin.fill('\u0000')
            }
        }
        binding.vaultPasswordInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val chars = if (s != null) CharArray(s.length) { s[it] } else CharArray(0)
                try {
                    refreshStrength(chars, false)
                } finally {
                    chars.fill('\u0000')
                }
            }
        })
    }
}
