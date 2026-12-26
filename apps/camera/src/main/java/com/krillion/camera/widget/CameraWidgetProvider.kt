package com.krillion.camera.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.krillion.camera.MainActivity
import com.krillion.camera.R
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.designsystem.widget.KrillionWidgetRemoteHelper

class CameraWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "quick")
            renderWidget(context, appWidgetManager, id, cfg)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        val cfg = KrillionWidgetConfigStore.get(context, appWidgetId, defaultMode = "quick")
        renderWidget(context, appWidgetManager, appWidgetId, cfg, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        KrillionWidgetConfigStore.delete(context, appWidgetIds)
    }

    companion object {
        const val EXTRA_CAMERA_MODE = "krillion_camera_mode"

        fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            config: KrillionWidgetConfig,
            optionsOverride: Bundle? = null,
        ) {
            val openPhoto = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1001) {
                putExtra(EXTRA_CAMERA_MODE, "PHOTO")
            }
            val openVideo = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1002) {
                putExtra(EXTRA_CAMERA_MODE, "VIDEO")
            }
            val openPro = KrillionWidgetRemoteHelper.launchActivityPendingIntent(context, MainActivity::class.java, 1003) {
                putExtra(EXTRA_CAMERA_MODE, "PRO")
            }
            KrillionWidgetRemoteHelper.renderMetricWidget(
                context = context,
                manager = manager,
                appWidgetId = appWidgetId,
                config = config,
                defaultTitle = context.getString(R.string.app_name),
                badgeText = "CAM",
                heroValue = context.getString(R.string.widget_camera_hero),
                heroSubtitle = context.getString(R.string.widget_camera_sub),
                actions = listOf(
                    context.getString(R.string.widget_camera_photo) to openPhoto,
                    context.getString(R.string.widget_camera_video) to openVideo,
                    context.getString(R.string.widget_camera_pro) to openPro,
                ),
                rootClick = openPhoto,
                optionsOverride = optionsOverride,
            )
        }

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, CameraWidgetProvider::class.java))
            ids.forEach { id ->
                val cfg = KrillionWidgetConfigStore.get(context, id, defaultMode = "quick")
                renderWidget(context, manager, id, cfg)
            }
        }
    }
}
