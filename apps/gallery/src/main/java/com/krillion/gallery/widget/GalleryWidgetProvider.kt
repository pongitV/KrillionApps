package com.krillion.gallery.widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper
import com.krillion.gallery.MainActivity
import com.krillion.gallery.R
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryJsonCodec
import java.io.File

class GalleryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "summary")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "summary")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        fun loadSummary(context: Context): Triple<String, String, List<Pair<String, String>>> {
            val hasImg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
            var photos = 0
            var videos = 0
            if (hasImg) {
                runCatching {
                    context.contentResolver.query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Images.Media._ID),
                        null,
                        null,
                        null,
                    )?.use { photos = it.count }
                }
                runCatching {
                    context.contentResolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Video.Media._ID),
                        null,
                        null,
                        null,
                    )?.use { videos = it.count }
                }
            }
            val dbFile = File(context.filesDir, "krillion_gallery_db.json")
            val db = AtomicFileStore.readTextOrNull(dbFile)?.let { raw ->
                runCatching { GalleryJsonCodec.decode(raw) }.getOrNull()
            } ?: GalleryDatabase()
            val rated = db.annotations.values.count { it.rating > 0 }
            val total = photos + videos
            val hero = if (hasImg) total.toString() else "-"
            val sub = if (hasImg) {
                context.getString(R.string.widget_gallery_sub, photos, videos)
            } else {
                context.getString(R.string.widget_gallery_perm)
            }
            val triple = listOf(
                context.getString(R.string.widget_gallery_photos) to photos.toString(),
                context.getString(R.string.widget_gallery_videos) to videos.toString(),
                context.getString(R.string.widget_gallery_favs) to rated.toString(),
            )
            return Triple(hero, sub, triple)
        }

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val (hero, sub, triple) = loadSummary(context)
            val rootClick = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1201)
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = context.getString(R.string.widget_gallery_badge),
                heroValue = hero,
                heroSubtitle = sub,
                metricsTriple = triple,
                rootClick = rootClick,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, GalleryWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "summary")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
