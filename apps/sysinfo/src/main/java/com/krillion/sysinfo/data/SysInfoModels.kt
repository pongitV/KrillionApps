package com.krillion.sysinfo.data

/**
 * Visão geral do dispositivo, sistema operacional, segurança e tempo de atividade.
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
    val product: String = "",
    val hardware: String = "",
    val board: String = "",
    val socName: String = "",
    val bootloader: String = "",
    val radioVersion: String = "",
    val buildId: String = "",
    val buildDisplay: String = "",
    val buildType: String = "",
    val buildTags: String = "",
    val codename: String = "",
    val architecture: String = "",
    val javaVm: String = "",
    val deepSleepMillis: Long = 0L,
    val locale: String = "",
    val timeZone: String = "",
    val encryptionStatus: String = "",
    val adbEnabled: Boolean = false,
    val devOptionsEnabled: Boolean = false,
    val rootDetected: Boolean = false,
    val webViewVersion: String = "",
)

/**
 * Fotografia atual do uso de memória RAM, buffers, cache, swap e heap da VM.
 */
data class MemorySnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val lowMemory: Boolean,
    val thresholdBytes: Long = 0L,
    val buffersBytes: Long = 0L,
    val cachedBytes: Long = 0L,
    val swapTotalBytes: Long = 0L,
    val swapFreeBytes: Long = 0L,
    val appHeapUsedBytes: Long = 0L,
    val appHeapMaxBytes: Long = 0L,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
    val swapUsedBytes: Long get() = (swapTotalBytes - swapFreeBytes).coerceAtLeast(0L)
}

/**
 * Fotografia atual do armazenamento interno de dados e da partição do sistema.
 */
data class StorageSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val systemTotalBytes: Long = 0L,
    val systemAvailableBytes: Long = 0L,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
    val systemUsedBytes: Long get() = (systemTotalBytes - systemAvailableBytes).coerceAtLeast(0L)
}

/**
 * Entrada de sensor térmico exposto pelo kernel via `/sys/class/thermal`.
 */
data class ThermalZoneEntry(
    val type: String,
    val temperatureCelsius: Float,
)

/**
 * Estado completo e saúde da bateria via `ACTION_BATTERY_CHANGED`, `BatteryManager` e sysfs.
 */
data class BatterySnapshot(
    val levelPercent: Int,
    val isCharging: Boolean,
    val statusLabel: String,
    val temperatureCelsius: Float,
    val voltageMv: Int,
    val technology: String,
    val healthCode: Int = 1,
    val healthLabel: String = "Good",
    val plugSource: String = "Battery",
    val isPresent: Boolean = true,
    val isBatteryLow: Boolean = false,
    val currentNowMa: Int? = null,
    val currentAvgMa: Int? = null,
    val chargeCounterMah: Int? = null,
    val designCapacityMah: Int? = null,
    val estimatedFullMah: Int? = null,
    val estimatedHealthPercent: Int? = null,
    val cycleCount: Int? = null,
    val chargeTimeRemainingMs: Long? = null,
    val powerSaveMode: Boolean = false,
    val thermalStatusLabel: String = "Normal",
    val thermalZones: List<ThermalZoneEntry> = emptyList(),
)

/**
 * Estado em tempo real de um núcleo de CPU via `/sys/devices/system/cpu/cpuN/cpufreq`.
 */
data class CpuCoreInfo(
    val index: Int,
    val currentKhz: Long?,
    val minKhz: Long?,
    val maxKhz: Long?,
    val governor: String,
)

/**
 * Informações de processador, núcleos individuais, GPU e APIs gráficas locais.
 */
data class CpuSnapshot(
    val coreCount: Int,
    val supportedAbis: List<String>,
    val hardware: String,
    val features: String,
    val maxFreqKhz: Long?,
    val minFreqKhz: Long?,
    val cores: List<CpuCoreInfo> = emptyList(),
    val bogoMips: String = "",
    val gpuRenderer: String = "",
    val gpuVendor: String = "",
    val openGlEsVersion: String = "",
    val vulkanSupported: Boolean = false,
)

/**
 * Métricas físicas, densidade, taxas de atualização, HDR e brilho da tela atual.
 */
data class DisplaySnapshot(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
    val hdrSupported: Boolean,
    val xdpi: Float = 0f,
    val ydpi: Float = 0f,
    val densityBucket: String = "",
    val physicalInches: Float = 0f,
    val smallestWidthDp: Int = 0,
    val supportedRefreshRatesHz: List<Float> = emptyList(),
    val hdrTypes: List<String> = emptyList(),
    val wideColorGamut: Boolean = false,
    val brightnessPercent: Int? = null,
    val autoBrightness: Boolean? = null,
)

/**
 * Características técnicas de cada câmera física ou lógica exposta pelo `CameraManager`.
 */
data class CameraEntry(
    val id: String,
    val facing: String,
    val megapixels: Float,
    val resolutionPx: String,
    val focalLengthsMm: List<Float>,
    val apertures: List<Float>,
    val hasFlash: Boolean,
    val hasOis: Boolean,
    val supportsRaw: Boolean,
    val hardwareLevel: String,
)

/**
 * Resumo dos codecs de mídia acelerados por hardware ou software para cada formato principal.
 */
data class CodecSummary(
    val mimeType: String,
    val label: String,
    val hardwareDecoders: List<String>,
    val hardwareEncoders: List<String>,
    val softwareCount: Int,
)

/**
 * Disponibilidade de recurso de hardware ou plataforma via `PackageManager`.
 */
data class FeatureFlagEntry(
    val key: String,
    val supported: Boolean,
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
    val isWakeUp: Boolean = false,
    val minDelayUs: Int = 0,
)

/**
 * Endereços IP locais expostos por uma interface de rede sem gerar tráfego.
 */
data class NetworkInterfaceEntry(
    val name: String,
    val isUp: Boolean,
    val isLoopback: Boolean,
    val ipv4Addresses: List<String>,
    val ipv6Addresses: List<String>,
)

/**
 * Amostra instantânea usada para gráficos sparkline ao vivo no System Info.
 */
data class TelemetrySample(
    val ramUsagePercent: Float,
    val batteryTempCelsius: Float,
    val avgCpuMhz: Float,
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
    val cameras: List<CameraEntry> = emptyList(),
    val codecs: List<CodecSummary> = emptyList(),
    val features: List<FeatureFlagEntry> = emptyList(),
    val networkInterfaces: List<NetworkInterfaceEntry> = emptyList(),
)
