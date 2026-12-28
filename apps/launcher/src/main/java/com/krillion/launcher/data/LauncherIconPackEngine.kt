package com.krillion.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.krillion.core.designsystem.components.KrillionAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.util.Locale

data class InstalledIconPack(
    val packageName: String,
    val label: String,
)

data class IconPackEntry(
    val packPackageName: String,
    val drawableName: String,
) {
    val spec: String get() = "$packPackageName:$drawableName"
}

/**
 * Discovers installed Play Store icon packs (ADW, Nova, Apex, Lawnchair, GO) and parses
 * appfilter.xml / drawable.xml resources to support custom per-app icons.
 */
object LauncherIconPackEngine {
    private val ICON_PACK_ACTIONS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
    )

    private val bitmapCache = object : LruCache<String, ImageBitmap>(180) {}

    fun parseSpec(spec: String?): Pair<String, String>? {
        val raw = spec?.trim().orEmpty()
        val idx = raw.indexOf(':')
        if (idx <= 0 || idx >= raw.lastIndex) return null
        return raw.substring(0, idx) to raw.substring(idx + 1)
    }

    suspend fun discoverInstalledIconPacks(context: Context): List<InstalledIconPack> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val found = linkedMapOf<String, InstalledIconPack>()
        for (action in ICON_PACK_ACTIONS) {
            val intent = Intent(action)
            val resolved = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())
            resolved.forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (pkg == context.packageName || pkg in found) return@forEach
                val label = runCatching { info.loadLabel(pm).toString().trim() }.getOrDefault(pkg).ifBlank { pkg }
                found[pkg] = InstalledIconPack(packageName = pkg, label = label)
            }
        }
        found.values.sortedBy { it.label.lowercase(Locale.US) }
    }

    suspend fun loadPackIcons(
        context: Context,
        packPackageName: String,
        targetPackageName: String? = null,
    ): Pair<String?, List<IconPackEntry>> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val res = runCatching { pm.getResourcesForApplication(packPackageName) }.getOrNull()
            ?: return@withContext (null to emptyList())

        val drawables = linkedSetOf<String>()
        var matchedDrawable: String? = null

        fun parseXml(parser: XmlPullParser) {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
                    val drawable = parser.getAttributeValue(null, "drawable")?.trim().orEmpty()
                    val component = parser.getAttributeValue(null, "component")?.trim().orEmpty()
                    if (drawable.isNotBlank() && !drawable.startsWith("iconback") && !drawable.startsWith("iconmask") && !drawable.startsWith("iconupon")) {
                        drawables.add(drawable)
                        if (matchedDrawable == null && !targetPackageName.isNullOrBlank() && component.contains("$targetPackageName/")) {
                            matchedDrawable = drawable
                        }
                    }
                }
                event = parser.next()
            }
        }

        fun tryParseResourceXml(xmlName: String) {
            val xmlId = res.getIdentifier(xmlName, "xml", packPackageName)
            if (xmlId != 0) {
                runCatching { res.getXml(xmlId).use { parseXml(it) } }
            }
            runCatching {
                res.assets.open("$xmlName.xml").use { input ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(input, "UTF-8")
                    parseXml(parser)
                }
            }
        }

        tryParseResourceXml("appfilter")
        tryParseResourceXml("drawable")

        val entries = drawables.map { IconPackEntry(packPackageName, it) }
        matchedDrawable to entries
    }

    suspend fun loadIconBitmap(
        context: Context,
        packPackageName: String,
        drawableName: String,
        sizePx: Int = 144,
    ): ImageBitmap? {
        val key = "$packPackageName:$drawableName@$sizePx"
        bitmapCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val img = runCatching {
                val res: Resources = context.packageManager.getResourcesForApplication(packPackageName)
                val resId = res.getIdentifier(drawableName, "drawable", packPackageName)
                if (resId == 0) return@runCatching null
                @Suppress("DEPRECATION")
                val drawable = res.getDrawable(resId, null) ?: return@runCatching null
                drawableToImageBitmap(drawable, sizePx)
            }.getOrNull()
            if (img != null) {
                bitmapCache.put(key, img)
            }
            img
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            return drawable.bitmap.asImageBitmap()
        }
        val w = drawable.intrinsicWidth.takeIf { it in 32..256 } ?: sizePx
        val h = drawable.intrinsicHeight.takeIf { it in 32..256 } ?: sizePx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }
}

@Composable
fun LauncherCustomAppIcon(
    packageName: String,
    customIconSpec: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val parsed = LauncherIconPackEngine.parseSpec(customIconSpec)
    if (parsed == null) {
        KrillionAppIcon(
            packageName = packageName,
            contentDescription = contentDescription,
            modifier = modifier,
        )
        return
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, parsed.first, parsed.second) {
        value = LauncherIconPackEngine.loadIconBitmap(context, parsed.first, parsed.second)
    }
    val resolved = bitmap
    if (resolved != null) {
        Image(
            bitmap = resolved,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        KrillionAppIcon(
            packageName = packageName,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}
