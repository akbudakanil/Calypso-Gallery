package org.fossify.gallery.activities

import android.os.Build
import android.view.ViewGroup
import android.widget.CompoundButton
import com.bumptech.glide.Glide
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.gallery.R
import org.fossify.gallery.dialogs.VaultNoticeDialog
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.TYPE_SVGS

internal fun SettingsActivity.setupHideUnsupportedAvifFiles() {
    // No view IDs on this row (ActivitySettingsBinding is at the javac parameter limit);
    // locate it by tag and toggle its switch child manually, like the SVG row does.
    val holder = binding.root.findViewWithTag<ViewGroup>("settings_hide_unsupported_avif_files_holder") ?: return
    val switch = holder.getChildAt(0) as? CompoundButton ?: return
    holder.beVisibleIf(Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
    switch.isChecked = config.hideUnsupportedAvifFiles
    holder.setOnClickListener {
        config.hideUnsupportedAvifFiles = !config.hideUnsupportedAvifFiles
        switch.isChecked = config.hideUnsupportedAvifFiles
        Glide.get(applicationContext).clearMemory()
    }
}

internal fun SettingsActivity.setupShowSvgFiles() {
    binding.settingsShowSvgFiles.isChecked = config.showSvgFiles
    binding.settingsShowSvgFilesHolder.setOnClickListener {
        if (config.showSvgFiles) {
            config.showSvgFiles = false
            config.filterMedia = config.filterMedia and TYPE_SVGS.inv()
            binding.settingsShowSvgFiles.isChecked = false
            Glide.get(applicationContext).clearMemory()
        } else {
            showEnableSvgConfirmationDialog()
        }
    }
}

private fun SettingsActivity.showEnableSvgConfirmationDialog() {
    VaultNoticeDialog(
        activity = this,
        title = getString(R.string.show_svg_files),
        message = "",
        noteText = getString(R.string.show_svg_files_warning),
        positiveText = getString(R.string.enable_svg_files),
        negativeText = getString(org.fossify.commons.R.string.cancel),
        cancelable = true,
        canceledOnTouchOutside = true,
        showNoteShieldIcon = true,
        filledPositiveButton = true,
        onPositive = {
            config.showSvgFiles = true
            config.filterMedia = config.filterMedia or TYPE_SVGS
            binding.settingsShowSvgFiles.isChecked = true
            Glide.get(applicationContext).clearMemory()
        },
    )
}
