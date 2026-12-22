package com.krillion.freezer.data

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.krillion.freezer.MainActivity
import com.krillion.freezer.R

// Cria atalhos fixados na tela inicial para descongelar e abrir um app em 1 toque
object FreezerShortcutHelper {
    const val EXTRA_LAUNCH_PACKAGE = "com.krillion.freezer.EXTRA_LAUNCH_PACKAGE"

    fun buildLaunchIntent(context: Context, packageName: String): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_LAUNCH_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

    fun requestPinShortcut(context: Context, packageName: String, label: String): Boolean {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
        if (!sm.isRequestPinShortcutSupported) return false
        val info = ShortcutInfo.Builder(context, "freeze_launch_$packageName")
            .setShortLabel(label.ifBlank { packageName }.take(24))
            .setLongLabel(label.ifBlank { packageName })
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher_dark))
            .setIntent(buildLaunchIntent(context, packageName))
            .build()
        return runCatching { sm.requestPinShortcut(info, null) }.getOrDefault(false)
    }
}
