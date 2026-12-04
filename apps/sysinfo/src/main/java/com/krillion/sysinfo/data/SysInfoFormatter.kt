package com.krillion.sysinfo.data

import com.krillion.core.common.KrillionShareHelper
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Funções puras de formatação de hardware, parsing de `/proc/cpuinfo` e `/proc/meminfo` e geração de relatório Markdown.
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
     * Formata frequência em kHz de forma compacta (`MHz` ou `GHz`).
     */
    fun formatFreqKhz(khz: Long?): String {
        if (khz == null || khz <= 0L) return "-"
        val mhz = khz / 1000.0
        return if (mhz >= 1000.0) {
            String.format(Locale.US, "%.2f GHz", mhz / 1000.0)
        } else {
            "${mhz.roundToInt()} MHz"
        }
    }

    /**
     * Calcula razão normalizada `[0f..1f]` segura contra divisão por zero.
     */
    fun computeUsageFraction(used: Long, total: Long): Float {
        if (total <= 0L) return 0f
        return (used.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Calcula potência elétrica instantânea em Watts (`V * A`).
     */
    fun computeWattage(voltageMv: Int, currentMa: Int): Float =
        (voltageMv / 1000f) * (abs(currentMa) / 1000f)

    /**
     * Calcula percentual estimado de saúde da bateria a partir da capacidade plena medida e nominal.
     */
    fun estimateBatteryHealthPercent(
        estimatedFullMah: Int?,
        designCapacityMah: Int?,
    ): Int? {
        if (estimatedFullMah == null || designCapacityMah == null || designCapacityMah <= 0 || estimatedFullMah <= 0) {
            return null
        }
        return ((estimatedFullMah.toDouble() / designCapacityMah.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(1, 115)
    }

    /**
     * Mapeia o DPI lógico para o bucket padrão Android (`ldpi` até `xxxhdpi`).
     */
    fun densityBucket(densityDpi: Int): String = when {
        densityDpi <= 0 -> "-"
        densityDpi <= 120 -> "ldpi"
        densityDpi <= 160 -> "mdpi"
        densityDpi <= 240 -> "hdpi"
        densityDpi <= 320 -> "xhdpi"
        densityDpi <= 480 -> "xxhdpi"
        else -> "xxxhdpi"
    }

    /**
     * Estima o tamanho físico diagonal da tela em polegadas usando resolução e DPI físico por eixo.
     */
    fun physicalInches(widthPx: Int, heightPx: Int, xdpi: Float, ydpi: Float): Float {
        if (widthPx <= 0 || heightPx <= 0 || xdpi <= 10f || ydpi <= 10f) return 0f
        val widthIn = widthPx / xdpi.toDouble()
        val heightIn = heightPx / ydpi.toDouble()
        return hypot(widthIn, heightIn).toFloat()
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
     * Extrai métricas em KiB a partir do conteúdo bruto de `/proc/meminfo`.
     */
    fun parseMemInfoKb(raw: String): Map<String, Long> {
        val result = LinkedHashMap<String, Long>()
        for (line in raw.lineSequence()) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).trim()
            val numToken = line.substring(idx + 1).trim().split(Regex("\\s+")).firstOrNull()
            val value = numToken?.toLongOrNull() ?: continue
            if (key.isNotEmpty()) {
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

        val overviewText = buildList {
            add("- Model: ${o.manufacturer} ${o.model} (${o.device})")
            if (o.brand.isNotBlank()) add("- Brand / Product: ${o.brand} / ${o.product.ifBlank { o.device }}")
            if (o.socName.isNotBlank()) add("- SoC: ${o.socName}")
            add("- Android: ${o.androidVersion} (API ${o.sdkInt}${if (o.codename.isNotBlank()) ", ${o.codename}" else ""})")
            add("- Security Patch: ${o.securityPatch.ifBlank { "-" }}")
            add("- Kernel: ${o.kernelVersion}")
            if (o.buildId.isNotBlank()) add("- Build: ${o.buildId} (${o.buildType.ifBlank { "-" }})")
            if (o.bootloader.isNotBlank()) add("- Bootloader: ${o.bootloader}")
            if (o.radioVersion.isNotBlank()) add("- Baseband: ${o.radioVersion}")
            if (o.architecture.isNotBlank()) add("- Architecture: ${o.architecture}")
            add("- Uptime: ${formatUptime(o.uptimeMillis)} (Deep sleep: ${formatUptime(o.deepSleepMillis)})")
            if (o.encryptionStatus.isNotBlank()) add("- Encryption: ${o.encryptionStatus}")
            add("- ADB / Dev Options / Root: ${o.adbEnabled} / ${o.devOptionsEnabled} / ${o.rootDetected}")
            if (o.webViewVersion.isNotBlank()) add("- WebView: ${o.webViewVersion}")
        }.joinToString("\n")

        val ramStorageText = buildList {
            add("- RAM: ${formatBytes(m.usedBytes)} / ${formatBytes(m.totalBytes)} (Available: ${formatBytes(m.availableBytes)}, Low memory: ${m.lowMemory})")
            if (m.buffersBytes > 0L || m.cachedBytes > 0L) {
                add("- Buffers / Cached: ${formatBytes(m.buffersBytes)} / ${formatBytes(m.cachedBytes)}")
            }
            if (m.swapTotalBytes > 0L) {
                add("- Swap: ${formatBytes(m.swapUsedBytes)} / ${formatBytes(m.swapTotalBytes)}")
            }
            add("- Internal Storage: ${formatBytes(s.usedBytes)} / ${formatBytes(s.totalBytes)}")
            if (s.systemTotalBytes > 0L) {
                add("- System Partition: ${formatBytes(s.systemUsedBytes)} / ${formatBytes(s.systemTotalBytes)}")
            }
        }.joinToString("\n")

        val batteryText = buildList {
            add("- Level: ${b.levelPercent}% (${b.statusLabel}, ${b.plugSource})")
            add("- Health: ${b.healthLabel}${b.estimatedHealthPercent?.let { " (~$it%)" } ?: ""}")
            if (b.cycleCount != null) add("- Cycle count: ${b.cycleCount}")
            add("- Temperature: ${String.format(Locale.US, "%.1f °C", b.temperatureCelsius)}")
            add("- Voltage: ${b.voltageMv} mV")
            if (b.currentNowMa != null) {
                val watts = computeWattage(b.voltageMv, b.currentNowMa)
                add("- Current / Power: ${b.currentNowMa} mA (${String.format(Locale.US, "%.2f W", watts)})")
            }
            if (b.chargeCounterMah != null) add("- Remaining Charge: ${b.chargeCounterMah} mAh")
            if (b.designCapacityMah != null) add("- Design Capacity: ${b.designCapacityMah} mAh")
            if (b.estimatedFullMah != null) add("- Estimated Full Capacity: ${b.estimatedFullMah} mAh")
            add("- Tech: ${b.technology}")
            add("- Power Save / Thermal: ${b.powerSaveMode} / ${b.thermalStatusLabel}")
        }.joinToString("\n")

        val cpuGpuDisplayText = buildList {
            add("- CPU: ${c.coreCount} cores (${c.hardware})")
            add("- Frequency Range: ${formatFreqKhz(c.minFreqKhz)} - ${formatFreqKhz(c.maxFreqKhz)}")
            add("- ABIs: ${c.supportedAbis.joinToString(", ")}")
            if (c.gpuRenderer.isNotBlank()) add("- GPU: ${c.gpuRenderer} (${c.gpuVendor})")
            if (c.openGlEsVersion.isNotBlank()) add("- OpenGL ES: ${c.openGlEsVersion} | Vulkan: ${c.vulkanSupported}")
            val diagText = if (d.physicalInches > 0f) String.format(Locale.US, " (%.2f in)", d.physicalInches) else ""
            add("- Display: ${d.widthPx}x${d.heightPx}$diagText @ ${d.densityDpi} dpi (${d.densityBucket.ifBlank { densityBucket(d.densityDpi) }}, ${d.refreshRateHz.toInt()} Hz)")
            if (d.hdrTypes.isNotEmpty()) add("- HDR: ${d.hdrTypes.joinToString(", ")}")
            add("- Wide Color Gamut: ${d.wideColorGamut}")
            if (report.cameras.isNotEmpty()) {
                val camSummary = report.cameras.joinToString("; ") { cam ->
                    "${cam.facing} ${String.format(Locale.US, "%.1f MP", cam.megapixels)} (${cam.hardwareLevel})"
                }
                add("- Cameras (${report.cameras.size}): $camSummary")
            }
            add("- Sensors detected: ${report.sensors.size}")
        }.joinToString("\n")

        val sections = mutableListOf(
            "Device & OS" to overviewText,
            "Memory & Storage" to ramStorageText,
            "Battery & Health" to batteryText,
            "CPU, GPU & Display" to cpuGpuDisplayText,
        )

        if (report.features.isNotEmpty()) {
            val featureText = report.features.joinToString("\n") {
                "- ${it.key}: ${if (it.supported) "Yes" else "No"}"
            }
            sections += "Capabilities" to featureText
        }

        if (report.codecs.isNotEmpty()) {
            val codecText = report.codecs.joinToString("\n") { codec ->
                val hwDec = if (codec.hardwareDecoders.isEmpty()) "-" else codec.hardwareDecoders.joinToString(", ")
                val hwEnc = if (codec.hardwareEncoders.isEmpty()) "-" else codec.hardwareEncoders.joinToString(", ")
                "- ${codec.label}: HW Dec [$hwDec] | HW Enc [$hwEnc] | SW [${codec.softwareCount}]"
            }
            sections += "Media Codecs" to codecText
        }

        return KrillionShareHelper.formatMarkdownDocument(
            title = "System Info - ${o.manufacturer} ${o.model}",
            sections = sections,
        )
    }
}
