package com.krillion.sysinfo.data

import com.krillion.core.common.KrillionShareHelper
import java.util.Locale

/**
 * Funções puras de formatação de hardware, parsing de `/proc/cpuinfo` e geração de relatório Markdown.
 */
object SysInfoFormatter {
    /**
     * Formata tamanhos em bytes usando múltiplos binários legíveis (B, KB, MB, GB).
     */
    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        if (safe < 1024L) return "$safe B"
        val kb = safe / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    /**
     * Formata tempo de atividade em milissegundos como `Xd Yh Zm` ou `Yh Zm`.
     */
    fun formatUptime(uptimeMillis: Long): String {
        val totalMinutes = (uptimeMillis.coerceAtLeast(0L)) / 60_000L
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L
        return buildList {
            if (days > 0L) add("${days}d")
            if (hours > 0L || days > 0L) add("${hours}h")
            add("${mins}m")
        }.joinToString(" ")
    }

    /**
     * Calcula razão normalizada `[0f..1f]` segura contra divisão por zero.
     */
    fun computeUsageFraction(used: Long, total: Long): Float {
        if (total <= 0L) return 0f
        return (used.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Extrai pares chave/valor limpos a partir do conteúdo bruto de `/proc/cpuinfo`.
     */
    fun parseCpuInfo(raw: String): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (line in raw.lineSequence()) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim()
            val value = line.substring(idx + 1).trim()
            if (key.isNotEmpty() && value.isNotEmpty() && !result.containsKey(key)) {
                result[key] = value
            }
        }
        return result
    }

    /**
     * Gera relatório completo em Markdown pronto para salvar via SAF ou compartilhar com o Notes.
     */
    fun buildMarkdownReport(report: SystemReport): String {
        val o = report.overview
        val m = report.memory
        val s = report.storage
        val b = report.battery
        val c = report.cpu
        val d = report.display

        val overviewText = """
            - Model: ${o.manufacturer} ${o.model} (${o.device})
            - Android: ${o.androidVersion} (API ${o.sdkInt})
            - Security Patch: ${o.securityPatch}
            - Kernel: ${o.kernelVersion}
            - Uptime: ${formatUptime(o.uptimeMillis)}
        """.trimIndent()

        val ramStorageText = """
            - RAM: ${formatBytes(m.usedBytes)} / ${formatBytes(m.totalBytes)}
            - Storage: ${formatBytes(s.usedBytes)} / ${formatBytes(s.totalBytes)}
        """.trimIndent()

        val batteryText = """
            - Level: ${b.levelPercent}% (${b.statusLabel})
            - Temperature: ${String.format(Locale.US, "%.1f °C", b.temperatureCelsius)}
            - Voltage: ${b.voltageMv} mV
            - Tech: ${b.technology}
        """.trimIndent()

        val cpuDisplayText = """
            - Cores: ${c.coreCount} (${c.hardware})
            - ABIs: ${c.supportedAbis.joinToString(", ")}
            - Display: ${d.widthPx}x${d.heightPx} @ ${d.densityDpi} dpi (${d.refreshRateHz.toInt()} Hz)
            - Sensors detected: ${report.sensors.size}
        """.trimIndent()

        return KrillionShareHelper.formatMarkdownDocument(
            title = "System Info - ${o.manufacturer} ${o.model}",
            sections = listOf(
                "Device" to overviewText,
                "Memory & Storage" to ramStorageText,
                "Battery" to batteryText,
                "Hardware & Display" to cpuDisplayText,
            ),
        )
    }
}
