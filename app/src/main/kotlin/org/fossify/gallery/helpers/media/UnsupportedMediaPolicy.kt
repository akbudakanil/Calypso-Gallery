package org.fossify.gallery.helpers.media

import android.content.Context
import android.os.Build
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.models.Medium

/**
 * AVIF has no platform decoder below Android 12 (API 31). The isolated decoder surfaces
 * that as STATUS_UNSUPPORTED (see isFormatAllowed), the grid shows a neutral placeholder
 * instead of the corruption warning icon, and the viewer shows a dedicated explanation.
 * All checks take an explicit sdkInt so JVM tests can cover the below-31 branch without
 * legacy hardware (precedent: shouldPreferImageDecoderForFormat).
 */
internal object UnsupportedMediaPolicy {

    fun isUnsupportedAvif(format: IsolatedMediaFormat, sdkInt: Int): Boolean =
        format == IsolatedMediaFormat.AVIF && sdkInt < Build.VERSION_CODES.S

    fun isUnsupportedAvifName(name: String?, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt < Build.VERSION_CODES.S && name?.endsWith(".avif", ignoreCase = true) == true

    fun isUnsupportedAvifMedium(medium: Medium?, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        medium != null && sdkInt < Build.VERSION_CODES.S && medium.isAvif()

    fun shouldHideUnsupportedAvif(
        context: Context,
        fileName: String?,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Boolean = context.config.hideUnsupportedAvifFiles && isUnsupportedAvifName(fileName, sdkInt)

    fun thumbnailErrorDrawableRes(unsupportedAvif: Boolean): Int =
        if (unsupportedAvif) {
            R.drawable.ic_vector_image_unsupported
        } else {
            R.drawable.ic_vector_warning_colored
        }

    fun viewerErrorTextRes(medium: Medium?, sdkInt: Int = Build.VERSION.SDK_INT): Int =
        if (isUnsupportedAvifMedium(medium, sdkInt)) {
            R.string.avif_unsupported_android_12_required
        } else {
            R.string.failed_to_load_media
        }
}
