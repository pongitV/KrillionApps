package com.krillion.appmanager.model

import java.util.Locale

enum class PackageCommandAction {
    UNINSTALL_USER,
    RESTORE_SYSTEM,
    DISABLE_USER,
    ENABLE,
}

/**
 * Gerador puro de comandos seguros (`pm` / `cmd package`) para ADB, Shizuku ou shell root.
 */
object DebloatScriptGenerator {
    fun buildSingleCommand(packageName: String, action: PackageCommandAction): String = when (action) {
        PackageCommandAction.UNINSTALL_USER -> "pm uninstall -k --user 0 $packageName"
        PackageCommandAction.RESTORE_SYSTEM -> "cmd package install-existing $packageName"
        PackageCommandAction.DISABLE_USER -> "pm disable-user --user 0 $packageName"
        PackageCommandAction.ENABLE -> "pm enable $packageName"
    }

    fun buildBatchScript(packages: List<String>, action: PackageCommandAction): String = buildString {
        appendLine("#!/system/bin/sh")
        appendLine("# Krillion App Manager generated script (${action.name})")
        packages.distinct().sorted().forEach { pkg ->
            appendLine(buildSingleCommand(pkg, action))
        }
    }

    fun buildMarkdownAudit(entry: ManagedAppEntry, sha256: String?): String = buildString {
        appendLine("# ${entry.label}")
        appendLine("- Package: `${entry.packageName}`")
        appendLine("- Version: `${entry.versionName}` (${entry.versionCode})")
        appendLine("- Type: ${if (entry.isSystem) "System" else "User"} | Enabled: ${entry.isEnabled}")
        appendLine("- Target / Min SDK: API ${entry.targetSdk} / API ${entry.minSdk}")
        appendLine("- APK Size: ${formatSize(entry.apkSizeBytes)}")
        sha256?.let { appendLine("- SHA-256: `$it`") }
        appendLine("- Debloat Tier: ${entry.debloatTier.name} (${entry.debloatNote.ifBlank { "No note" }})")
        appendLine("- Trackers detected (${entry.trackers.size}): ${if (entry.trackers.isEmpty()) "None" else entry.trackers.joinToString { it.trackerName }}")
        appendLine("- Permissions (${entry.requestedPermissions.size})")
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
