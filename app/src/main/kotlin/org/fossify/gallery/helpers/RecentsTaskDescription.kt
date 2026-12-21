package org.fossify.gallery.helpers

import android.app.ActivityManager
import android.graphics.BitmapFactory
import android.os.Build
import org.fossify.commons.extensions.getAppIconColors
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.extensions.config

private const val OPAQUE_ALPHA_MASK = 0xFF000000.toInt()

/**
 * Forces an ARGB color to be fully opaque as required by
 * [ActivityManager.TaskDescription] (`setPrimaryColor` throws on translucent colors).
 */
internal fun toOpaqueRecentsColor(color: Int): Int = color or OPAQUE_ALPHA_MASK

/**
 * Aligns the Activity's [ActivityManager.TaskDescription] colors with the active
 * `privacyCurtain` / app background color so Android 15–17 Recents task cards never
 * display a Fossify-green fallback strip above the hidden content area.
 *
 * Preserves the custom launcher icon when `config.isUsingModifiedAppIcon` is enabled
 * so overriding `BaseSimpleActivity.updateRecentsAppIcon()` does not clear it.
 */
internal fun SimpleActivity.applyRecentsTaskDescription() {
    runCatching {
        val bgColor = toOpaqueRecentsColor(getProperBackgroundColor())
        val label = getAppLauncherName()
        val iconRes = resolveRecentsAppIconRes()
        setTaskDescription(buildRecentsTaskDescription(label, iconRes, bgColor))
    }
}

private fun SimpleActivity.resolveRecentsAppIconRes(): Int {
    if (!config.isUsingModifiedAppIcon) return 0
    val iconColors = getAppIconColors()
    val index = iconColors.indexOf(config.appIconColor)
    val iconIds = getAppIconIDs()
    return if (index in iconIds.indices) iconIds[index] else 0
}

private fun SimpleActivity.buildRecentsTaskDescription(
    label: String,
    iconRes: Int,
    bgColor: Int,
): ActivityManager.TaskDescription {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            ActivityManager.TaskDescription.Builder()
                .setLabel(label)
                .setPrimaryColor(bgColor)
                .setBackgroundColor(bgColor)
                .setStatusBarColor(bgColor)
                .setNavigationBarColor(bgColor)
                .apply {
                    if (iconRes != 0) {
                        setIcon(iconRes)
                    }
                }
                .build()
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
            @Suppress("DEPRECATION")
            if (iconRes != 0) {
                ActivityManager.TaskDescription(label, iconRes, bgColor)
            } else {
                ActivityManager.TaskDescription(label, 0, bgColor)
            }
        }
        else -> {
            val bitmap = if (iconRes != 0) {
                BitmapFactory.decodeResource(resources, iconRes)
            } else {
                null
            }
            @Suppress("DEPRECATION")
            ActivityManager.TaskDescription(label, bitmap, bgColor)
        }
    }
}
