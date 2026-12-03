package com.krillion.sysinfo.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.view.WindowManager
import java.io.File

/**
 * Coletor local e somente leitura de informações de sistema, memória, bateria, CPU, tela e sensores.
 */
object SysInfoCollector {
    fun collect(context: Context): SystemReport {
        val appContext = context.applicationContext
        return SystemReport(
            overview = collectOverview(),
            memory = collectMemory(appContext),
            storage = collectStorage(),
            battery = collectBattery(appContext),
            cpu = collectCpu(),
            display = collectDisplay(appContext),
            sensors = collectSensors(appContext),
        )
    }

    private fun collectOverview(): DeviceOverview = DeviceOverview(
        manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
        model = Build.MODEL.orEmpty(),
        brand = Build.BRAND.orEmpty(),
        device = Build.DEVICE.orEmpty(),
        androidVersion = Build.VERSION.RELEASE.orEmpty(),
        sdkInt = Build.VERSION.SDK_INT,
        securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty(),
        kernelVersion = System.getProperty("os.version") ?: "-",
        uptimeMillis = SystemClock.elapsedRealtime(),
    )

    private fun collectMemory(context: Context): MemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        return MemorySnapshot(
            totalBytes = info.totalMem,
            availableBytes = info.availMem,
            lowMemory = info.lowMemory,
        )
    }

    private fun collectStorage(): StorageSnapshot {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageSnapshot(
            totalBytes = stat.totalBytes,
            availableBytes = stat.availableBytes,
        )
    }

    private fun collectBattery(context: Context): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.takeIf { it > 0 } ?: 100
        val percent = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else 0
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty().ifBlank { "Li-ion" }

        return BatterySnapshot(
            levelPercent = percent,
            isCharging = isCharging,
            statusLabel = statusLabel,
            temperatureCelsius = tempTenths / 10f,
            voltageMv = voltageMv,
            technology = tech,
        )
    }

    private fun collectCpu(): CpuSnapshot {
        val rawCpuInfo = runCatching { File("/proc/cpuinfo").readText() }.getOrDefault("")
        val parsed = SysInfoFormatter.parseCpuInfo(rawCpuInfo)
        val hardware = parsed["Hardware"] ?: parsed["model name"] ?: Build.HARDWARE.orEmpty()
        val features = parsed["Features"] ?: parsed["flags"] ?: "-"
        val maxKhz = readFreqKhz("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
        val minKhz = readFreqKhz("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_min_freq")

        return CpuSnapshot(
            coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            hardware = hardware.ifBlank { Build.BOARD.orEmpty() },
            features = features,
            maxFreqKhz = maxKhz,
            minFreqKhz = minKhz,
        )
    }

    private fun readFreqKhz(path: String): Long? = runCatching {
        File(path).readText().trim().toLongOrNull()
    }.getOrNull()

    private fun collectDisplay(context: Context): DisplaySnapshot {
        val metrics = context.resources.displayMetrics
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { context.display }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            wm?.defaultDisplay
        }
        val widthPx: Int
        val heightPx: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.currentWindowMetrics.bounds
            widthPx = bounds.width()
            heightPx = bounds.height()
        } else {
            widthPx = metrics.widthPixels
            heightPx = metrics.heightPixels
        }

        val refreshRate = display?.refreshRate ?: 60f
        val hdr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && display != null) {
            runCatching {
                @Suppress("DEPRECATION")
                display.hdrCapabilities?.supportedHdrTypes?.isNotEmpty() == true
            }.getOrDefault(false)
        } else {
            false
        }

        return DisplaySnapshot(
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = metrics.densityDpi,
            refreshRateHz = refreshRate,
            hdrSupported = hdr,
        )
    }

    private fun collectSensors(context: Context): List<SensorEntry> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return emptyList()
        return sm.getSensorList(Sensor.TYPE_ALL).map { sensor ->
            SensorEntry(
                name = sensor.name.orEmpty(),
                vendor = sensor.vendor.orEmpty(),
                type = sensor.type,
                typeName = sensor.stringType.orEmpty().substringAfterLast('.'),
                powerMa = sensor.power,
                maxRange = sensor.maximumRange,
                resolution = sensor.resolution,
            )
        }.sortedBy { it.name.lowercase() }
    }
}
