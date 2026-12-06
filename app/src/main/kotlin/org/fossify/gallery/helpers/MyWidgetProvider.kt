package org.fossify.gallery.helpers

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getFileSignature
import org.fossify.commons.extensions.setText
import org.fossify.commons.extensions.setVisibleIf
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.activities.MediaActivity
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.getFolderNameFromPath
import org.fossify.gallery.extensions.widgetsDB
import org.fossify.gallery.extensions.useThumbnailWebpCache
import org.fossify.gallery.models.Widget
import java.io.File

class MyWidgetProvider : AppWidgetProvider() {
    private fun setupAppOpenIntent(context: Context, views: RemoteViews, id: Int, widget: Widget) {
        val intent = Intent(context, MediaActivity::class.java).apply {
            putExtra(DIRECTORY, widget.folderPath)
        }

        val pendingIntent = PendingIntent.getActivity(context, widget.widgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(id, pendingIntent)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ensureBackgroundThread {
            val config = context.config
            context.widgetsDB.getWidgets().filter { appWidgetIds.contains(it.widgetId) }.forEach {
                if (CryptoManager.isEncryptedFolderPath(context, it.folderPath)) {
                    return@forEach
                }

                val views = RemoteViews(context.packageName, R.layout.widget).apply {
                    applyColorFilter(R.id.widget_background, config.widgetBgColor)
                    setVisibleIf(R.id.widget_folder_name, config.showWidgetFolderName)
                    setTextColor(R.id.widget_folder_name, config.widgetTextColor)
                    setText(R.id.widget_folder_name, context.getFolderNameFromPath(it.folderPath))
                }

                val path = context.directoryDB.getDirectoryThumbnail(it.folderPath) ?: return@forEach
                val isEncrypted = CryptoManager.isEncryptedFile(path)
                val diskCache = if (isEncrypted) DiskCacheStrategy.NONE else DiskCacheStrategy.RESOURCE
                val options = RequestOptions()
                    .useThumbnailWebpCache(path.getFileSignature())
                    .diskCacheStrategy(diskCache)
                    .skipMemoryCache(isEncrypted)

                if (context.config.cropThumbnails) {
                    options.centerCrop()
                } else {
                    options.fitCenter()
                }

                val density = context.resources.displayMetrics.density
                val appWidgetOptions = appWidgetManager.getAppWidgetOptions(appWidgetIds.first())
                val width = appWidgetOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                val height = appWidgetOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)

                val widgetSize = (Math.max(width, height) * density).toInt()
                try {
                    val image = Glide.with(context)
                        .asBitmap()
                        .load(path)
                        .apply(options)
                        .submit(widgetSize, widgetSize)
                        .get()
                    views.setImageViewBitmap(R.id.widget_imageview, image)
                } catch (e: Exception) {
                }

                setupAppOpenIntent(context, views, R.id.widget_holder, it)

                try {
                    appWidgetManager.updateAppWidget(it.widgetId, views)
                } catch (ignored: Exception) {
                }
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        ensureBackgroundThread {
            appWidgetIds.forEach {
                context.widgetsDB.deleteWidgetId(it)
            }
        }
    }

    companion object {
        fun purgePlaintextWidgetPreviews(
            context: Context,
            wipedPaths: Collection<String>,
            wipedFolderPrefix: String? = null
        ) {
            if (!GalleryDatabase.isInitializedOrPresent(context)) return
            if (wipedPaths.isEmpty() && wipedFolderPrefix.isNullOrBlank()) return
            runCatching {
                purgeMatchingWidgets(context, wipedPaths, wipedFolderPrefix)
            }
        }

        private fun purgeMatchingWidgets(
            context: Context,
            wipedPaths: Collection<String>,
            wipedFolderPrefix: String?
        ) {
            val widgets = context.widgetsDB.getWidgets()
            if (widgets.isEmpty()) return
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
            val cleanPrefix = wipedFolderPrefix?.trimEnd('/', '\\')?.takeIf { it.isNotEmpty() }
            val affectedParents = wipedPaths.mapNotNullTo(HashSet()) { path ->
                File(path).parentFile?.absolutePath?.trimEnd('/', '\\')
            }
            val refreshIds = ArrayList<Int>()
            for (widget in widgets) {
                if (!doesWidgetMatchPurge(widget.folderPath, cleanPrefix, affectedParents)) continue
                val clearedViews = RemoteViews(context.packageName, R.layout.widget).apply {
                    setImageViewBitmap(R.id.widget_imageview, null)
                }
                runCatching { appWidgetManager.updateAppWidget(widget.widgetId, clearedViews) }
                val folderFile = File(widget.folderPath)
                if (folderFile.exists() && folderFile.isDirectory &&
                    !CryptoManager.isEncryptedFolderPath(context, widget.folderPath)
                ) {
                    refreshIds.add(widget.widgetId)
                }
            }
            if (refreshIds.isNotEmpty()) {
                MyWidgetProvider().onUpdate(context, appWidgetManager, refreshIds.toIntArray())
            }
        }

        private fun doesWidgetMatchPurge(
            widgetFolderPath: String,
            cleanPrefix: String?,
            affectedParents: Set<String>
        ): Boolean {
            val cleanWidget = widgetFolderPath.trimEnd('/', '\\')
            val matchesPrefix = cleanPrefix != null && (
                cleanWidget.equals(cleanPrefix, ignoreCase = true) ||
                    cleanWidget.startsWith("$cleanPrefix/", ignoreCase = true) ||
                    cleanWidget.startsWith("$cleanPrefix\\", ignoreCase = true)
                )
            return matchesPrefix || affectedParents.any { it.equals(cleanWidget, ignoreCase = true) }
        }
    }
}
