package com.krillion.launcher.data

import kotlinx.coroutines.async
import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherSearchConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.DateFormat
import java.text.Normalizer
import java.util.Date
import java.util.Locale

enum class UniversalFileCategory {
    DOCUMENT,
    IMAGE,
    VIDEO,
    AUDIO,
    OTHER,
}

data class UniversalContactHit(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val phone: String,
)

data class UniversalFileHit(
    val id: String,
    val name: String,
    val subtitle: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uriString: String,
    val category: UniversalFileCategory,
)

data class UniversalCalendarHit(
    val eventId: Long,
    val title: String,
    val timeLabel: String,
    val location: String,
)

data class UniversalSettingShortcut(
    val id: String,
    val titleEn: String,
    val titlePt: String,
    val action: String,
    val keywords: List<String>,
) {
    fun localizedTitle(isPt: Boolean): String = if (isPt) titlePt else titleEn
}

data class UniversalSearchResults(
    val query: String = "",
    val googleUrl: String = "",
    val directUrl: String? = null,
    val apps: List<LauncherAppItem> = emptyList(),
    val mathResult: String? = null,
    val contacts: List<UniversalContactHit> = emptyList(),
    val files: List<UniversalFileHit> = emptyList(),
    val media: List<UniversalFileHit> = emptyList(),
    val calendarEvents: List<UniversalCalendarHit> = emptyList(),
    val folders: List<LauncherFolder> = emptyList(),
    val settings: List<UniversalSettingShortcut> = emptyList(),
) {
    val hasAnyLocalResult: Boolean
        get() = apps.isNotEmpty() ||
            mathResult != null ||
            contacts.isNotEmpty() ||
            files.isNotEmpty() ||
            media.isNotEmpty() ||
            calendarEvents.isNotEmpty() ||
            folders.isNotEmpty() ||
            settings.isNotEmpty()
}

/**
 * Motor de busca universal do Krillion Launcher (zero permissao de rede):
 * pesquisa na internet abrindo o Google no navegador e busca contatos, arquivos,
 * midia, agenda, pastas iniciais, calculo rapido e atalhos de configuracoes do Android.
 */
object LauncherUniversalSearchEngine {
    private const val PREFS_NAME = "krillion_launcher_universal_search"
    private const val KEY_RECENTS = "recent_queries"
    private const val MAX_RECENTS = 8
    private const val RECENTS_SEPARATOR = "\u001F"

    private val urlRegex = Regex(
        pattern = "^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/\\S*)?$",
    )

    val systemSettingsCatalog: List<UniversalSettingShortcut> = listOf(
        UniversalSettingShortcut("wifi", "Wi-Fi", "Wi-Fi", Settings.ACTION_WIFI_SETTINGS, listOf("wifi", "wi-fi", "internet", "rede", "wireless")),
        UniversalSettingShortcut("bluetooth", "Bluetooth", "Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, listOf("bluetooth", "bt", "fone", "headset", "audio")),
        UniversalSettingShortcut("display", "Display", "Tela e brilho", Settings.ACTION_DISPLAY_SETTINGS, listOf("display", "screen", "brightness", "tela", "brilho", "tema", "escuro", "dark")),
        UniversalSettingShortcut("sound", "Sound & Vibration", "Som e vibração", Settings.ACTION_SOUND_SETTINGS, listOf("sound", "volume", "ringtone", "som", "audio", "vibracao", "toque")),
        UniversalSettingShortcut("battery", "Battery", "Bateria", Intent.ACTION_POWER_USAGE_SUMMARY, listOf("battery", "power", "charge", "bateria", "energia", "carga")),
        UniversalSettingShortcut("storage", "Storage", "Armazenamento", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, listOf("storage", "space", "memory", "armazenamento", "espaco", "memoria")),
        UniversalSettingShortcut("apps", "Apps", "Aplicativos", Settings.ACTION_APPLICATION_SETTINGS, listOf("apps", "applications", "aplicativos", "programas", "default", "padrao")),
        UniversalSettingShortcut("security", "Security & Privacy", "Segurança e privacidade", Settings.ACTION_SECURITY_SETTINGS, listOf("security", "privacy", "lock", "fingerprint", "seguranca", "privacidade", "senha", "digital")),
        UniversalSettingShortcut("location", "Location", "Localização", Settings.ACTION_LOCATION_SOURCE_SETTINGS, listOf("location", "gps", "maps", "localizacao")),
        UniversalSettingShortcut("date", "Date & Time", "Data e hora", Settings.ACTION_DATE_SETTINGS, listOf("date", "time", "timezone", "data", "hora", "fuso")),
        UniversalSettingShortcut("accessibility", "Accessibility", "Acessibilidade", Settings.ACTION_ACCESSIBILITY_SETTINGS, listOf("accessibility", "talkback", "font", "acessibilidade", "fonte")),
        UniversalSettingShortcut("locale", "Language & Region", "Idioma e região", Settings.ACTION_LOCALE_SETTINGS, listOf("language", "locale", "region", "idioma", "lingua", "regiao")),
        UniversalSettingShortcut("airplane", "Airplane Mode", "Modo avião", Settings.ACTION_AIRPLANE_MODE_SETTINGS, listOf("airplane", "flight", "aviao", "voo")),
        UniversalSettingShortcut("network", "Mobile Network", "Rede móvel e SIM", Settings.ACTION_WIRELESS_SETTINGS, listOf("network", "mobile", "data", "sim", "rede", "dados", "chip", "4g", "5g")),
        UniversalSettingShortcut("notifications", "Notifications", "Notificações", Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS, listOf("notifications", "alerts", "notificacoes", "alertas", "badges")),
        UniversalSettingShortcut("about", "About Phone", "Sobre o telefone", Settings.ACTION_DEVICE_INFO_SETTINGS, listOf("about", "device", "info", "version", "android", "sobre", "telefone", "versao")),
    )

    fun buildGoogleSearchUrl(query: String): String {
        val trimmed = query.trim()
        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return "https://www.google.com/search?q=$encoded"
    }

    fun detectDirectUrl(query: String): String? {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return null
        if (!urlRegex.matches(trimmed)) return null
        return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun normalizeSearchText(raw: String): String {
        val normalized = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return buildString(normalized.length) {
            normalized.forEach { ch ->
                if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                    append(ch)
                }
            }
        }.lowercase(Locale.US)
    }

    fun classifyFileCategory(name: String, mimeType: String): UniversalFileCategory {
        val lowerMime = mimeType.lowercase(Locale.US)
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            lowerMime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp") ->
                UniversalFileCategory.IMAGE
            lowerMime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") ->
                UniversalFileCategory.VIDEO
            lowerMime.startsWith("audio/") || ext in setOf("mp3", "m4a", "flac", "wav", "ogg", "opus", "aac") ->
                UniversalFileCategory.AUDIO
            lowerMime.startsWith("text/") ||
                lowerMime.contains("pdf") ||
                lowerMime.contains("document") ||
                lowerMime.contains("spreadsheet") ||
                lowerMime.contains("presentation") ||
                ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "json", "epub", "odt") ->
                UniversalFileCategory.DOCUMENT
            else -> UniversalFileCategory.OTHER
        }
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
            safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun searchSystemSettings(query: String): List<UniversalSettingShortcut> {
        val q = normalizeSearchText(query)
        if (q.isEmpty()) return emptyList()
        return systemSettingsCatalog.filter { entry ->
            normalizeSearchText(entry.titleEn).contains(q) ||
                normalizeSearchText(entry.titlePt).contains(q) ||
                entry.keywords.any { normalizeSearchText(it).contains(q) }
        }.take(6)
    }

    fun searchApps(
        query: String,
        installedApps: List<LauncherAppItem>,
        customLabels: Map<String, String>,
    ): List<LauncherAppItem> {
        val q = normalizeSearchText(query)
        if (q.isEmpty() || installedApps.isEmpty()) return emptyList()
        return installedApps.mapNotNull { app ->
            val label = customLabels[app.packageName] ?: app.label
            val normLabel = normalizeSearchText(label)
            val normPkg = normalizeSearchText(app.packageName)
            val rank = when {
                normLabel.startsWith(q) -> 0
                normLabel.contains(q) -> 1
                normPkg.contains(q) -> 2
                else -> return@mapNotNull null
            }
            Triple(rank, normLabel, app)
        }
            .sortedWith(compareBy({ it.first }, { it.second }))
            .map { it.third }
            .take(10)
    }

    fun searchFolders(query: String, folders: List<LauncherFolder>): List<LauncherFolder> {
        val q = normalizeSearchText(query)
        if (q.isEmpty()) return emptyList()
        return folders.filter { normalizeSearchText(it.name).contains(q) }.take(6)
    }

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun hasCalendarPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun requiredMediaPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasMediaPermission(context: Context): Boolean =
        requiredMediaPermissions().any { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }

    fun hasAllFilesPermission(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun searchAll(
        context: Context,
        query: String,
        folders: List<LauncherFolder>,
        includeApps: Boolean = false,
        installedApps: List<LauncherAppItem> = emptyList(),
        customLabels: Map<String, String> = emptyMap(),
        searchConfig: LauncherSearchConfig = LauncherSearchConfig(),
    ): UniversalSearchResults = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext UniversalSearchResults()
        }
        val contacts = async {
            if (searchConfig.searchContacts && hasContactsPermission(context)) queryContacts(context, trimmed)
            else emptyList()
        }
        val events = async {
            if (searchConfig.searchCalendar && hasCalendarPermission(context)) queryCalendarEvents(context, trimmed)
            else emptyList()
        }
        val (fileHits, mediaHits) = if (
            (searchConfig.searchFiles || searchConfig.searchMedia) &&
            (hasMediaPermission(context) || hasAllFilesPermission(context))
        ) {
            queryFilesAndMedia(context, trimmed)
        } else {
            emptyList<UniversalFileHit>() to emptyList()
        }
        UniversalSearchResults(
            query = trimmed,
            googleUrl = if (searchConfig.searchWeb) buildGoogleSearchUrl(trimmed) else "",
            directUrl = if (searchConfig.searchWeb) detectDirectUrl(trimmed) else null,
            apps = if (includeApps && searchConfig.searchApps) searchApps(trimmed, installedApps, customLabels) else emptyList(),
            mathResult = if (searchConfig.searchMath) LauncherCategoryEngine.evaluateQuickMath(trimmed) else null,
            contacts = contacts.await(),
            files = if (searchConfig.searchFiles) fileHits else emptyList(),
            media = if (searchConfig.searchMedia) mediaHits else emptyList(),
            calendarEvents = events.await(),
            folders = searchFolders(trimmed, folders),
            settings = if (searchConfig.searchSettings) searchSystemSettings(trimmed) else emptyList(),
        )
    }

    private fun queryContacts(context: Context, query: String): List<UniversalContactHit> {
        val likeArg = "%$query%"
        val results = mutableListOf<UniversalContactHit>()
        val seenKeys = mutableSetOf<String>()

        runCatching {
            val phoneProj = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )
            val phoneSel = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                phoneProj,
                phoneSel,
                arrayOf(likeArg, likeArg),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { c ->
                while (c.moveToNext() && results.size < 10) {
                    val id = c.getLong(0)
                    val lookup = c.getString(1).orEmpty()
                    val name = c.getString(2).orEmpty().ifBlank { c.getString(3).orEmpty() }
                    val phone = c.getString(3).orEmpty()
                    val dedup = "${id}_$name"
                    if (seenKeys.add(dedup)) {
                        results.add(UniversalContactHit(id, lookup, name, phone))
                    }
                }
            }
        }

        if (results.size < 10) {
            runCatching {
                val cProj = arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.LOOKUP_KEY,
                    ContactsContract.Contacts.DISPLAY_NAME,
                )
                context.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    cProj,
                    "${ContactsContract.Contacts.DISPLAY_NAME} LIKE ?",
                    arrayOf(likeArg),
                    "${ContactsContract.Contacts.DISPLAY_NAME} ASC",
                )?.use { c ->
                    while (c.moveToNext() && results.size < 10) {
                        val id = c.getLong(0)
                        val lookup = c.getString(1).orEmpty()
                        val name = c.getString(2).orEmpty()
                        if (name.isNotBlank() && seenKeys.add("${id}_$name")) {
                            results.add(UniversalContactHit(id, lookup, name, ""))
                        }
                    }
                }
            }
        }
        return results
    }

    private fun queryFilesAndMedia(
        context: Context,
        query: String,
    ): Pair<List<UniversalFileHit>, List<UniversalFileHit>> {
        val docs = mutableListOf<UniversalFileHit>()
        val media = mutableListOf<UniversalFileHit>()
        val seenNames = mutableSetOf<String>()
        val likeArg = "%$query%"

        runCatching {
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.RELATIVE_PATH,
            )
            val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
            context.contentResolver.query(
                collection,
                projection,
                selection,
                arrayOf(likeArg),
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC",
            )?.use { c ->
                while (c.moveToNext() && (docs.size < 12 || media.size < 12)) {
                    val id = c.getLong(0)
                    val name = c.getString(1).orEmpty()
                    if (name.isBlank()) continue
                    val mime = c.getString(2).orEmpty().ifBlank { "*/*" }
                    val size = c.getLong(3)
                    val relPath = c.getString(4).orEmpty().trimEnd('/')
                    val dedup = "${name.lowercase(Locale.US)}|$size"
                    if (!seenNames.add(dedup)) continue
                    val uri = ContentUris.withAppendedId(collection, id).toString()
                    val category = classifyFileCategory(name, mime)
                    val subtitle = buildString {
                        if (relPath.isNotBlank()) append(relPath).append(" • ")
                        append(formatFileSize(size))
                    }
                    val hit = UniversalFileHit(
                        id = "ms_$id",
                        name = name,
                        subtitle = subtitle,
                        mimeType = mime,
                        sizeBytes = size,
                        uriString = uri,
                        category = category,
                    )
                    val isMedia = category == UniversalFileCategory.IMAGE ||
                        category == UniversalFileCategory.VIDEO ||
                        category == UniversalFileCategory.AUDIO
                    if (isMedia) {
                        if (media.size < 12) media.add(hit)
                    } else {
                        if (docs.size < 12) docs.add(hit)
                    }
                }
            }
        }

        if (hasAllFilesPermission(context) && (docs.size < 12 || media.size < 12)) {
            val normQ = normalizeSearchText(query)
            val roots = listOfNotNull(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            )
            roots.forEach { root ->
                if (root.exists() && root.isDirectory) {
                    scanDirectoryShallow(root, normQ, depth = 0, maxDepth = 3, seenNames = seenNames, docs = docs, media = media)
                }
            }
        }

        return docs to media
    }

    private fun scanDirectoryShallow(
        dir: File,
        normQuery: String,
        depth: Int,
        maxDepth: Int,
        seenNames: MutableSet<String>,
        docs: MutableList<UniversalFileHit>,
        media: MutableList<UniversalFileHit>,
    ) {
        if (depth > maxDepth || (docs.size >= 12 && media.size >= 12)) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (file in children) {
            if (docs.size >= 12 && media.size >= 12) return
            if (file.name.startsWith(".")) continue
            if (file.isDirectory) {
                scanDirectoryShallow(file, normQuery, depth + 1, maxDepth, seenNames, docs, media)
            } else if (normalizeSearchText(file.name).contains(normQuery)) {
                val size = file.length()
                val dedup = "${file.name.lowercase(Locale.US)}|$size"
                if (!seenNames.add(dedup)) continue
                val category = classifyFileCategory(file.name, "")
                val mime = when (category) {
                    UniversalFileCategory.IMAGE -> "image/*"
                    UniversalFileCategory.VIDEO -> "video/*"
                    UniversalFileCategory.AUDIO -> "audio/*"
                    UniversalFileCategory.DOCUMENT -> "*/*"
                    UniversalFileCategory.OTHER -> "*/*"
                }
                val hit = UniversalFileHit(
                    id = "fs_${file.absolutePath}",
                    name = file.name,
                    subtitle = "${file.parentFile?.name.orEmpty()} • ${formatFileSize(size)}",
                    mimeType = mime,
                    sizeBytes = size,
                    uriString = Uri.fromFile(file).toString(),
                    category = category,
                )
                val isMedia = category == UniversalFileCategory.IMAGE ||
                    category == UniversalFileCategory.VIDEO ||
                    category == UniversalFileCategory.AUDIO
                if (isMedia) {
                    if (media.size < 12) media.add(hit)
                } else {
                    if (docs.size < 12) docs.add(hit)
                }
            }
        }
    }

    private fun queryCalendarEvents(context: Context, query: String): List<UniversalCalendarHit> {
        val likeArg = "%$query%"
        val list = mutableListOf<UniversalCalendarHit>()
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        runCatching {
            val proj = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.EVENT_LOCATION,
            )
            val sel = "${CalendarContract.Events.DELETED} != 1 AND (${CalendarContract.Events.TITLE} LIKE ? OR ${CalendarContract.Events.EVENT_LOCATION} LIKE ?)"
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                proj,
                sel,
                arrayOf(likeArg, likeArg),
                "${CalendarContract.Events.DTSTART} DESC",
            )?.use { c ->
                while (c.moveToNext() && list.size < 8) {
                    val id = c.getLong(0)
                    val title = c.getString(1).orEmpty()
                    val startMs = c.getLong(2)
                    val loc = c.getString(3).orEmpty()
                    if (title.isBlank()) continue
                    val timeStr = if (startMs > 0L) fmt.format(Date(startMs)) else ""
                    list.add(UniversalCalendarHit(id, title, timeStr, loc))
                }
            }
        }
        return list
    }

    fun loadRecentQueries(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENTS, "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(RECENTS_SEPARATOR).filter { it.isNotBlank() }.take(MAX_RECENTS)
    }

    fun saveRecentQuery(context: Context, query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return loadRecentQueries(context)
        val updated = (listOf(trimmed) + loadRecentQueries(context).filterNot { it.equals(trimmed, ignoreCase = true) })
            .take(MAX_RECENTS)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENTS, updated.joinToString(RECENTS_SEPARATOR))
            .apply()
        return updated
    }

    fun clearRecentQueries(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_RECENTS)
            .apply()
    }

    fun openUrlInBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openContact(context: Context, hit: UniversalContactHit) {
        runCatching {
            val uri = if (hit.lookupKey.isNotBlank()) {
                ContactsContract.Contacts.getLookupUri(hit.id, hit.lookupKey)
            } else {
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, hit.id)
            }
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun dialPhone(context: Context, phone: String) {
        if (phone.isBlank()) return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun sendSms(context: Context, phone: String) {
        if (phone.isBlank()) return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun openFileHit(context: Context, hit: UniversalFileHit) {
        runCatching {
            val uri = Uri.parse(hit.uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, hit.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }

    fun openCalendarEvent(context: Context, eventId: Long) {
        runCatching {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openSystemSetting(context: Context, shortcut: UniversalSettingShortcut) {
        runCatching {
            context.startActivity(Intent(shortcut.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun openAllFilesAccessSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        }
    }
}
