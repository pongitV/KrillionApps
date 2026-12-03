package com.krillion.sysinfo.data

/**
 * Visão geral do dispositivo e da versão do sistema operacional.
 */
data class DeviceOverview(
    val manufacturer: String,
    val model: String,
    val brand: String,
    val device: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val kernelVersion: String,
    val uptimeMillis: Long,
)

/**
 * Fotografia atual do uso de memória RAM.
 */
data class MemorySnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val lowMemory: Boolean,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
}

/**
 * Fotografia atual do armazenamento interno do aplicativo/dados.
 */
data class StorageSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
}

/**
 * Estado e saúde da bateria via broadcast sticky local `ACTION_BATTERY_CHANGED`.
 */
data class BatterySnapshot(
    val levelPercent: Int,
    val isCharging: Boolean,
    val statusLabel: String,
    val temperatureCelsius: Float,
    val voltageMv: Int,
    val technology: String,
)

/**
 * Informações de processador, arquiteturas suportadas e frequências locais.
 */
data class CpuSnapshot(
    val coreCount: Int,
    val supportedAbis: List<String>,
    val hardware: String,
    val features: String,
    val maxFreqKhz: Long?,
    val minFreqKhz: Long?,
)

/**
 * Métricas físicas e visuais da tela atual.
 */
data class DisplaySnapshot(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
    val hdrSupported: Boolean,
)

/**
 * Metadados de um sensor físico ou virtual registrado no dispositivo.
 */
data class SensorEntry(
    val name: String,
    val vendor: String,
    val type: Int,
    val typeName: String,
    val powerMa: Float,
    val maxRange: Float,
    val resolution: Float,
)

/**
 * Relatório completo local reunindo todos os snapshots sem qualquer envio externo.
 */
data class SystemReport(
    val overview: DeviceOverview,
    val memory: MemorySnapshot,
    val storage: StorageSnapshot,
    val battery: BatterySnapshot,
    val cpu: CpuSnapshot,
    val display: DisplaySnapshot,
    val sensors: List<SensorEntry>,
)
