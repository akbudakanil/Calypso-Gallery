package org.fossify.gallery.helpers.media

import android.graphics.ColorSpace

/**
 * Decides whether a source image may be decoded through [android.graphics.BitmapRegionDecoder].
 *
 * Some devices apply embedded ICC v4 profiles (for example Apple's "Display P3") differently in
 * [android.graphics.BitmapRegionDecoder] than in [android.graphics.BitmapFactory]. Passing the
 * probed [ColorSpace] through `inPreferredColorSpace` does not make the two code paths agree, so
 * deep-zoom tiles can suddenly change color shortly after the full-screen image is displayed.
 *
 * Platform-owned named RGB spaces are known to be decoded consistently. Custom ICC spaces must
 * stay on the regular `BitmapFactory` path, which is what the non-deep-zoom viewer already uses.
 * An embedded ICC v4 profile is rejected even when Android reports a named color space, because
 * the profile version itself is what some decoders interpret differently.
 */
internal object RegionColorSpacePolicy {
    private val SAFE_NAMED_SPACES = listOf(
        ColorSpace.Named.SRGB,
        ColorSpace.Named.DISPLAY_P3,
        ColorSpace.Named.BT2020,
        ColorSpace.Named.DCI_P3,
        ColorSpace.Named.ADOBE_RGB,
    )

    fun isSafeForRegionDecoding(colorSpace: ColorSpace?, hasIccV4Profile: Boolean = false): Boolean {
        if (hasIccV4Profile) return false
        if (colorSpace == null) return true
        if (colorSpace.model != ColorSpace.Model.RGB) return false
        return SAFE_NAMED_SPACES.any { colorSpace === ColorSpace.get(it) }
    }
}
