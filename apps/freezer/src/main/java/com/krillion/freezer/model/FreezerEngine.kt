package com.krillion.freezer.model

import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionSanitizer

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

    private fun requireSafePkg(packageName: String): String {
        require(KrillionSanitizer.isValidPackageName(packageName)) {
            "Invalid Android package name: $packageName"
        }
        return packageName
    }

    fun buildFreezeCommand(packageName: String, mode: FreezeMode): String {
        val safe = requireSafePkg(packageName)
        return when (mode) {
            FreezeMode.DISABLE -> "pm disable-user --user 0 $safe"
            FreezeMode.SUSPEND -> "cmd package suspend $safe"
            FreezeMode.HIDE -> "pm hide $safe"
        }
    }

    fun buildUnfreezeCommand(packageName: String, mode: FreezeMode): String {
        val safe = requireSafePkg(packageName)
        return when (mode) {
            FreezeMode.DISABLE -> "pm enable $safe"
            FreezeMode.SUSPEND -> "cmd package unsuspend $safe"
            FreezeMode.HIDE -> "pm unhide $safe"
        }
    }

    fun buildBatchScript(
        packages: List<String>,
        mode: FreezeMode,
        freeze: Boolean,
        whitelist: Set<String>,
    ): String {
        val targets = packages
            .filter { KrillionSanitizer.isValidPackageName(it) }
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
