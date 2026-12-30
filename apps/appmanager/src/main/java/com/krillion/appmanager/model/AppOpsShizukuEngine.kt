package com.krillion.appmanager.model

import java.util.Locale

data class AppOpEntry(
    val opName: String,
    val mode: String,
    val detail: String = "",
)

/**
 * Motor puro para geração segura de comandos Shizuku/Root de permissões, AppOps e componentes,
 * além de parsing da saída de `cmd appops get`.
 */
object AppOpsShizukuEngine {
    private val SAFE_IDENTIFIER_REGEX = Regex("^[A-Za-z0-9._\\$]+$")
    private val ALLOWED_MODES = setOf("allow", "ignore", "deny", "default", "foreground")

    private val permissionToAppOpMap: Map<String, String> = mapOf(
        "android.permission.SYSTEM_ALERT_WINDOW" to "SYSTEM_ALERT_WINDOW",
        "android.permission.WRITE_SETTINGS" to "WRITE_SETTINGS",
        "android.permission.PACKAGE_USAGE_STATS" to "GET_USAGE_STATS",
        "android.permission.MANAGE_EXTERNAL_STORAGE" to "MANAGE_EXTERNAL_STORAGE",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "REQUEST_INSTALL_PACKAGES",
        "android.permission.SCHEDULE_EXACT_ALARM" to "SCHEDULE_EXACT_ALARM",
        "android.permission.POST_NOTIFICATIONS" to "POST_NOTIFICATION",
        "android.permission.ACCESS_FINE_LOCATION" to "FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION" to "COARSE_LOCATION",
        "android.permission.CAMERA" to "CAMERA",
        "android.permission.RECORD_AUDIO" to "RECORD_AUDIO",
        "android.permission.READ_CONTACTS" to "READ_CONTACTS",
        "android.permission.WRITE_CONTACTS" to "WRITE_CONTACTS",
        "android.permission.READ_CALENDAR" to "READ_CALENDAR",
        "android.permission.WRITE_CALENDAR" to "WRITE_CALENDAR",
        "android.permission.READ_SMS" to "READ_SMS",
        "android.permission.SEND_SMS" to "SEND_SMS",
        "android.permission.RECEIVE_SMS" to "RECEIVE_SMS",
        "android.permission.READ_CALL_LOG" to "READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG" to "WRITE_CALL_LOG",
        "android.permission.READ_PHONE_STATE" to "READ_PHONE_STATE",
        "android.permission.READ_PHONE_NUMBERS" to "READ_PHONE_NUMBERS",
        "android.permission.ANSWER_PHONE_CALLS" to "ANSWER_PHONE_CALLS",
        "android.permission.CALL_PHONE" to "CALL_PHONE",
        "android.permission.GET_ACCOUNTS" to "GET_ACCOUNTS",
        "android.permission.ACTIVITY_RECOGNITION" to "ACTIVITY_RECOGNITION",
        "android.permission.BODY_SENSORS" to "BODY_SENSORS",
        "android.permission.BLUETOOTH_CONNECT" to "BLUETOOTH_CONNECT",
        "android.permission.BLUETOOTH_SCAN" to "BLUETOOTH_SCAN",
        "android.permission.NEARBY_WIFI_DEVICES" to "NEARBY_WIFI_DEVICES",
        "android.permission.ACCESS_MEDIA_LOCATION" to "ACCESS_MEDIA_LOCATION",
        "android.permission.READ_MEDIA_IMAGES" to "READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO" to "READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO" to "READ_MEDIA_AUDIO",
        "android.permission.READ_EXTERNAL_STORAGE" to "READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE" to "WRITE_EXTERNAL_STORAGE",
        "android.permission.RECEIVE_BOOT_COMPLETED" to "BOOT_COMPLETED",
        "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" to "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
        "android.permission.WAKE_LOCK" to "WAKE_LOCK",
        "android.permission.VIBRATE" to "VIBRATE",
        "android.permission.RUN_IN_BACKGROUND" to "RUN_IN_BACKGROUND",
        "android.permission.RUN_ANY_IN_BACKGROUND" to "RUN_ANY_IN_BACKGROUND",
        "android.permission.START_FOREGROUND" to "START_FOREGROUND",
        "android.permission.FOREGROUND_SERVICE" to "START_FOREGROUND",
    )

    fun isSafeIdentifier(value: String): Boolean =
        value.isNotBlank() && SAFE_IDENTIFIER_REGEX.matches(value)

    fun mapPermissionToAppOp(permission: String): String? =
        permissionToAppOpMap[permission.trim()]

    /**
     * Gera comando seguro para conceder/revogar permissão runtime ou especial (fallback AppOps).
     */
    fun buildPermissionToggleCommand(
        packageName: String,
        permission: String,
        allow: Boolean,
    ): String? {
        val pkg = packageName.trim()
        val perm = permission.trim()
        if (!isSafeIdentifier(pkg) || !isSafeIdentifier(perm)) return null
        val pmAction = if (allow) "grant" else "revoke"
        val appOp = mapPermissionToAppOp(perm)
        val appOpMode = if (allow) "allow" else "ignore"
        return if (appOp != null) {
            "(pm $pmAction --user current $pkg $perm 2>/dev/null || true) && cmd appops set --user current $pkg $appOp $appOpMode"
        } else {
            "pm $pmAction --user current $pkg $perm"
        }
    }

    fun buildQueryOpBlockedPackagesCommand(opName: String): String? {
        val op = opName.trim().uppercase(Locale.US)
        if (!Regex("^[A-Z0-9_]+$").matches(op)) return null
        return "cmd appops query-op --user current $op ignore 2>/dev/null || true\ncmd appops query-op --user current $op deny 2>/dev/null || true"
    }

    fun parseQueryOpPackagesOutput(raw: String): Set<String> {
        val pkgs = LinkedHashSet<String>()
        raw.lineSequence().forEach { line ->
            line.trim().split(Regex("\\s+")).forEach { token ->
                if (token.contains('.') && isSafeIdentifier(token)) {
                    pkgs += token
                }
            }
        }
        return pkgs
    }

    fun buildAppOpSetCommand(
        packageName: String,
        opName: String,
        mode: String,
    ): String? {
        val pkg = packageName.trim()
        val op = opName.trim().uppercase(Locale.US)
        val cleanMode = mode.trim().lowercase(Locale.US)
        if (!isSafeIdentifier(pkg) || !Regex("^[A-Z0-9_]+$").matches(op)) return null
        if (cleanMode !in ALLOWED_MODES) return null
        return "cmd appops set --user current $pkg $op $cleanMode"
    }

    fun buildComponentToggleCommand(
        packageName: String,
        componentName: String,
        enable: Boolean,
    ): String? {
        val pkg = packageName.trim()
        val comp = componentName.trim()
        if (!isSafeIdentifier(pkg) || !isSafeIdentifier(comp)) return null
        val action = if (enable) "enable" else "disable-user"
        return "pm $action --user current '$pkg/$comp'"
    }

    /**
     * Interpreta linhas típicas de `cmd appops get <pkg>`, ex.:
     * `CAMERA: allow; time=+5m ago; duration=+12s`
     */
    fun parseAppOpsGetOutput(raw: String): List<AppOpEntry> {
        val entries = LinkedHashMap<String, AppOpEntry>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("Uid mode:", ignoreCase = true) || trimmed.startsWith("No operations", ignoreCase = true)) {
                return@forEach
            }
            val colonIdx = trimmed.indexOf(':')
            if (colonIdx <= 0) return@forEach
            val opName = trimmed.substring(0, colonIdx).trim()
            if (!Regex("^[A-Z0-9_]+$").matches(opName)) return@forEach
            val rest = trimmed.substring(colonIdx + 1).trim()
            val semiIdx = rest.indexOf(';')
            val mode = (if (semiIdx >= 0) rest.substring(0, semiIdx) else rest).trim().lowercase(Locale.US)
            val detail = if (semiIdx >= 0) rest.substring(semiIdx + 1).trim() else ""
            if (mode.isNotEmpty()) {
                entries[opName] = AppOpEntry(opName = opName, mode = mode, detail = detail)
            }
        }
        return entries.values.sortedBy { it.opName }
    }
}
