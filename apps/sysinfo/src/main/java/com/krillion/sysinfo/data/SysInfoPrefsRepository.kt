package com.krillion.sysinfo.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Filtros padrão editáveis para categorização rápida dos sensores no System Info.
 */
fun defaultSensorFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(
        id = "motion",
        label = "Motion",
        rule = "accel,gyro,gravity,rotation,step,motion",
    ),
    KrillionFilterItem(
        id = "environment",
        label = "Environment",
        rule = "light,pressure,temp,humid,ambient",
    ),
    KrillionFilterItem(
        id = "position",
        label = "Position",
        rule = "magnetic,proximity,orient,geomag,game_rot",
    ),
    KrillionFilterItem(
        id = "wakeup",
        label = "Wake-up",
        rule = "wakeup:true",
    ),
)

/**
 * Motor puro de avaliação de filtros de sensores e histórico de telemetria ao vivo.
 */
object SysInfoSensorFilterEngine {
    fun matches(sensor: SensorEntry, filter: KrillionFilterItem): Boolean {
        val tokens = filter.rule.split(',')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val nameLower = sensor.name.lowercase()
        val vendorLower = sensor.vendor.lowercase()
        val typeLower = sensor.typeName.lowercase()
        return tokens.any { token ->
            when {
                token == "wakeup:true" -> sensor.isWakeUp
                token == "wakeup:false" -> !sensor.isWakeUp
                token.startsWith("vendor:") -> {
                    val v = token.removePrefix("vendor:").trim()
                    v.isEmpty() || vendorLower.contains(v)
                }
                else -> {
                    nameLower.contains(token) ||
                        vendorLower.contains(token) ||
                        typeLower.contains(token)
                }
            }
        }
    }
}

/**
 * Acumulador puro para séries históricas curtas (até 30 amostras) sem persistência em disco.
 */
object SysInfoTelemetryHistory {
    const val MAX_SAMPLES = 30

    fun fromReport(report: SystemReport): TelemetrySample {
        val ramPct = SysInfoFormatter.computeUsageFraction(
            report.memory.usedBytes,
            report.memory.totalBytes,
        ) * 100f
        val validFreqs = report.cpu.cores.mapNotNull { core ->
            core.currentKhz?.takeIf { it > 0L }?.let { it / 1000f }
        }
        val avgMhz = if (validFreqs.isNotEmpty()) {
            validFreqs.average().toFloat()
        } else {
            (report.cpu.maxFreqKhz ?: 0L) / 1000f
        }
        return TelemetrySample(
            ramUsagePercent = ramPct.coerceIn(0f, 100f),
            batteryTempCelsius = report.battery.temperatureCelsius,
            avgCpuMhz = avgMhz.coerceAtLeast(0f),
        )
    }

    fun append(
        history: List<TelemetrySample>,
        report: SystemReport,
        maxSamples: Int = MAX_SAMPLES,
    ): List<TelemetrySample> {
        val next = history + fromReport(report)
        return if (next.size > maxSamples) next.takeLast(maxSamples) else next
    }
}

/**
 * Repositório local em JSON para os filtros editáveis de sensores do System Info.
 */
class SysInfoPrefsRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_sysinfo_filters.json")
    private val _filters = MutableStateFlow(loadFilters())
    val filters: StateFlow<List<KrillionFilterItem>> = _filters.asStateFlow()

    fun addFilter(label: String, rule: String) {
        updateAndSave(KrillionFilterMutations.addFilter(_filters.value, label, rule))
    }

    fun updateFilter(id: String, label: String, rule: String) {
        updateAndSave(KrillionFilterMutations.updateFilter(_filters.value, id, label, rule))
    }

    fun deleteFilter(id: String) {
        updateAndSave(KrillionFilterMutations.deleteFilter(_filters.value, id))
    }

    fun moveFilter(id: String, delta: Int) {
        updateAndSave(KrillionFilterMutations.moveFilter(_filters.value, id, delta))
    }

    fun resetDefaults() {
        updateAndSave(defaultSensorFilters())
    }

    private fun updateAndSave(next: List<KrillionFilterItem>) {
        _filters.value = next
        saveFilters(next)
    }

    private fun loadFilters(): List<KrillionFilterItem> {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        if (raw.isBlank()) return defaultSensorFilters()
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return defaultSensorFilters()
            val parsed = KrillionFilterJson.parseFilterList(root["filters"])
            parsed.ifEmpty { defaultSensorFilters() }
        }.getOrElse { defaultSensorFilters() }
    }

    private fun saveFilters(list: List<KrillionFilterItem>) {
        val json = buildString {
            append("{\n  \"filters\": ")
            KrillionFilterJson.appendFilterList(this, list)
            append("\n}")
        }
        AtomicFileStore.writeTextAtomic(file, json)
    }
}
