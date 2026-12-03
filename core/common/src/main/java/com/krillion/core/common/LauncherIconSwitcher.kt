package com.krillion.core.common

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Switches an app's launcher icon and Recent Tasks representation between solid black
 * (AMOLED dark) and solid white (light) using `.LauncherDark` and `.LauncherLight`.
 */
object LauncherIconSwitcher {
    fun applyThemeIcon(context: Context, isDark: Boolean) {
        runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val darkComponent = ComponentName(context, "$pkg.LauncherDark")
            val lightComponent = ComponentName(context, "$pkg.LauncherLight")

            val darkState = pm.getComponentEnabledSetting(darkComponent)
            val lightState = pm.getComponentEnabledSetting(lightComponent)

            val darkEffectiveEnabled =
                darkState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    darkState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            val lightEffectiveEnabled =
                lightState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED

            val alreadyExact = if (isDark) {
                darkEffectiveEnabled && !lightEffectiveEnabled
            } else {
                lightEffectiveEnabled && !darkEffectiveEnabled
            }
            if (alreadyExact) return

            val toEnable = if (isDark) darkComponent else lightComponent
            val toDisable = if (isDark) lightComponent else darkComponent

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.setComponentEnabledSettings(
                    listOf(
                        PackageManager.ComponentEnabledSetting(
                            toEnable,
                            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                            PackageManager.DONT_KILL_APP,
                        ),
                        PackageManager.ComponentEnabledSetting(
                            toDisable,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP,
                        ),
                    ),
                )
            } else {
                // Enable target alias first so launcher never sees zero active MAIN activities.
                pm.setComponentEnabledSetting(
                    toEnable,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
                pm.setComponentEnabledSetting(
                    toDisable,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }

    /**
     * Updates the Recent Tasks switcher card icon, label, and header color immediately to match
     * the currently active theme instead of retaining the static launch-time icon.
     */
    fun applyTaskDescription(activity: Activity, isDark: Boolean) {
        runCatching {
            val pm = activity.packageManager
            val pkg = activity.packageName
            val targetComponent = ComponentName(
                activity,
                "$pkg.${if (isDark) "LauncherDark" else "LauncherLight"}",
            )
            val activityInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getActivityInfo(
                    targetComponent,
                    PackageManager.ComponentInfoFlags.of(
                        PackageManager.MATCH_DISABLED_COMPONENTS.toLong(),
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getActivityInfo(targetComponent, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
            val iconResId = activityInfo.iconResource.takeIf { it != 0 }
                ?: activity.applicationInfo.icon
            val label = activity.applicationInfo.loadLabel(pm).toString()
            val bgColor = if (isDark) Color.BLACK else Color.WHITE

            val taskDescription = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    ActivityManager.TaskDescription.Builder()
                        .setLabel(label)
                        .setIcon(iconResId)
                        .setPrimaryColor(bgColor)
                        .build()
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                    @Suppress("DEPRECATION")
                    ActivityManager.TaskDescription(label, iconResId, bgColor)
                }
                else -> {
                    val drawable = ContextCompat.getDrawable(activity, iconResId)
                        ?: return@runCatching
                    val size = 128
                    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    drawable.setBounds(0, 0, size, size)
                    drawable.draw(canvas)
                    @Suppress("DEPRECATION")
                    ActivityManager.TaskDescription(label, bitmap, bgColor)
                }
            }
            activity.setTaskDescription(taskDescription)
        }
    }
}
