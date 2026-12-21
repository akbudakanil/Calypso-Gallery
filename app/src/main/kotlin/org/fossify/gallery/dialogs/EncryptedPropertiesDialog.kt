package org.fossify.gallery.dialogs

import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.formatSize
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getFormattedDuration
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.helpers.AppearanceManager
import org.fossify.gallery.helpers.AppearancePalette
import org.fossify.gallery.helpers.CompactDialogSizing
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.SettingsCardUi
import org.fossify.gallery.helpers.TYPE_VIDEOS
import org.fossify.gallery.helpers.ThemedDialogUi
import org.fossify.gallery.helpers.getDecryptedFolderName
import java.io.File

private const val ROW_PADDING_V_DP = 8f
private const val VALUE_TOP_MARGIN_DP = 2f
private const val DIVIDER_HEIGHT_DP = 1f
private const val VALUE_TEXT_SIZE_SP = 14.5f

private data class EncryptedPropertyRow(
    @StringRes val labelRes: Int,
    val value: String,
)

/**
 * Theme-aware Properties dialog for items inside the encrypted vault.
 *
 * Uses [AppearancePalette] and [CompactDialogSizing] so the card surface, text hierarchy, and
 * OK button match the user's selected theme without inheriting Commons' default green button tint,
 * and applies screen-capture policy via [applyScreenCapturePolicy].
 */
class EncryptedPropertiesDialog(
    val activity: BaseSimpleActivity,
    val paths: List<String>,
) {
    constructor(activity: BaseSimpleActivity, path: String) : this(activity, listOf(path))

    init {
        ensureBackgroundThread {
            val rows = loadRows()
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    showThemedDialog(rows)
                }
            }
        }
    }

    private fun loadRows(): List<EncryptedPropertyRow> {
        if (paths.size != 1) {
            var totalSize = 0L
            paths.forEach { path ->
                val meta = CryptoManager.readMetadata(File(path))
                totalSize += meta?.originalSize ?: File(path).length()
            }
            return listOf(
                EncryptedPropertyRow(org.fossify.commons.R.string.size, totalSize.formatSize()),
            )
        }

        val file = File(paths.first())
        val meta = CryptoManager.readMetadata(file)
        val displayName = meta?.originalName ?: file.name
        val albumName = file.parentFile?.let { CryptoManager.getDecryptedFolderName(it, activity) }
            ?: activity.getString(R.string.secret_vault)

        val rows = ArrayList<EncryptedPropertyRow>()
        rows.add(EncryptedPropertyRow(org.fossify.commons.R.string.filename, displayName))
        rows.add(EncryptedPropertyRow(R.string.album_name, albumName))
        if (meta != null) {
            rows.add(EncryptedPropertyRow(org.fossify.commons.R.string.size, meta.originalSize.formatSize()))
            if (meta.lastModified > 0L) {
                rows.add(
                    EncryptedPropertyRow(
                        org.fossify.commons.R.string.last_modified,
                        meta.lastModified.formatDate(activity),
                    ),
                )
            }
            if (meta.dateTaken > 0L) {
                rows.add(
                    EncryptedPropertyRow(
                        org.fossify.commons.R.string.date_taken,
                        meta.dateTaken.formatDate(activity),
                    ),
                )
            }
            if (meta.mediaType == TYPE_VIDEOS && meta.videoDuration > 0) {
                rows.add(
                    EncryptedPropertyRow(
                        org.fossify.commons.R.string.duration,
                        meta.videoDuration.getFormattedDuration(),
                    ),
                )
            }
        }
        return rows
    }

    private fun showThemedDialog(rows: List<EncryptedPropertyRow>) {
        val palette = AppearanceManager.resolve(activity, activity.config)
        val density = activity.resources.displayMetrics.density
        var dialog: AlertDialog? = null

        val root = ThemedDialogUi.createDialogCard(activity, palette, density)
        root.addView(
            ThemedDialogUi.createTitle(
                activity = activity,
                text = activity.getString(org.fossify.commons.R.string.properties),
                palette = palette,
                density = density,
            ),
        )

        val rowsContainer = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
        }
        val dividerColor = SettingsCardUi.dividerColor(palette)
        rows.forEachIndexed { index, row ->
            rowsContainer.addView(createPropertyRowView(row, palette, density))
            if (index < rows.lastIndex) {
                rowsContainer.addView(
                    View(activity).apply {
                        setBackgroundColor(dividerColor)
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (DIVIDER_HEIGHT_DP * density).toInt().coerceAtLeast(1),
                        )
                    },
                )
            }
        }

        val scrollView = ThemedDialogUi.createScrollWrapper(activity, rowsContainer)
        root.addView(scrollView)

        val actionsRow = ThemedDialogUi.createActionsRow(activity, density)
        actionsRow.addView(
            ThemedDialogUi.createTextActionButton(
                activity = activity,
                palette = palette,
                density = density,
                label = activity.getString(org.fossify.commons.R.string.ok),
            ) {
                dialog?.dismiss()
            },
        )
        root.addView(actionsRow)

        val clampScroll = {
            ThemedDialogUi.clampScrollViewHeight(activity, scrollView, R.dimen.compact_dialog_scroll_max_height)
        }
        clampScroll()

        val builder = activity.getAlertDialogBuilder()
            .setView(root)
            .setCancelable(true)

        activity.setupTrackedDialogStuff(root, builder) { alertDialog ->
            // After setupDialogStuff applied the user font: bounds rows and action box.
            root.normalizeCustomFontLineHeightRecursively()
            alertDialog.applyScreenCapturePolicy()
            dialog = alertDialog
            alertDialog.setCanceledOnTouchOutside(true)
            CompactDialogSizing.applyResponsiveWidth(
                activity = activity,
                dialog = alertDialog,
                onConfigurationChangedExtra = clampScroll,
            )
        }
    }

    private fun createPropertyRowView(
        row: EncryptedPropertyRow,
        palette: AppearancePalette,
        density: Float,
    ): LinearLayout {
        val padV = (ROW_PADDING_V_DP * density).toInt()
        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, padV, 0, padV)
            setOnLongClickListener {
                activity.copyToClipboard(row.value)
                true
            }
        }

        val labelView = TextView(activity).apply {
            setText(row.labelRes)
            setTextColor(palette.secondary)
            setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                activity.resources.getDimension(R.dimen.compact_dialog_note_text_size),
            )
        }
        val valueView = TextView(activity).apply {
            text = row.value
            setTextColor(palette.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, VALUE_TEXT_SIZE_SP)
            setTextIsSelectable(true)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = (VALUE_TOP_MARGIN_DP * density).toInt()
            }
        }
        container.addView(labelView)
        container.addView(valueView)
        return container
    }
}
