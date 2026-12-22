package com.krillion.freezer.model

import com.krillion.core.common.KrillionFilterItem

/**
 * Motor puro de regras de grupos editáveis e geração de scripts de congelamento/descongelamento.
 */
object FreezerEngine {
    fun matchesFilter(
        app: FreezerAppEntry,
        appGroupIds: List<String>,
        filter: KrillionFilterItem,
    ): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val groupsLower = appGroupIds.map { it.lowercase() }
        return tokens.any { token ->
            when {
                token.startsWith("group:") -> {
                    val g = token.removePrefix("group:").trim()
                    g.isEmpty() || groupsLower.any { it == g || it.contains(g) }
                }
                token == "state:frozen" -> app.isFrozen
                token == "state:active" -> !app.isFrozen
                token == "type:user" -> !app.isSystem
                token == "type:system" -> app.isSystem
                else -> app.label.lowercase().contains(token) ||
                    app.packageName.lowercase().contains(token)
            }
        }
    }

    fun buildFreezeCommand(packageName: String, mode: FreezeMode): String = when (mode) {
        FreezeMode.DISABLE -> "pm disable-user --user 0 $packageName"
        FreezeMode.SUSPEND -> "cmd package suspend $packageName"
        FreezeMode.HIDE -> "pm hide $packageName"
    }

    fun buildUnfreezeCommand(packageName: String, mode: FreezeMode): String = when (mode) {
        FreezeMode.DISABLE -> "pm enable $packageName"
        FreezeMode.SUSPEND -> "cmd package unsuspend $packageName"
        FreezeMode.HIDE -> "pm unhide $packageName"
    }

    fun buildBatchScript(
        packages: List<String>,
        mode: FreezeMode,
        freeze: Boolean,
        whitelist: Set<String>,
    ): String {
        val targets = packages
            .distinct()
            .filter { !freeze || it !in whitelist }
            .sorted()
        return buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# Krillion App Freezer batch script (${mode.name}, freeze=$freeze)")
            targets.forEach { pkg ->
                appendLine(if (freeze) buildFreezeCommand(pkg, mode) else buildUnfreezeCommand(pkg, mode))
            }
        }
    }
}
