package com.krillion.sysinfo.data

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.MediaCodecList
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import android.webkit.WebView
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Coletor local e somente leitura de informações detalhadas do aparelho sem permissões extras.
 */
object SysInfoCollector {
    fun collect(context: Context, previous: SystemReport? = null): SystemReport {
        val appContext = context.applicationContext
        val memInfoRaw = runCatching { File("/proc/meminfo").readText() }.getOrDefault("")
        val cpuInfoRaw = runCatching { File("/proc/cpuinfo").readText() }.getOrDefault("")

        return SystemReport(
            overview = collectOverview(appContext),
            memory = collectMemory(appContext, memInfoRaw),
            storage = collectStorage(),
            battery = collectBattery(appContext),
            cpu = collectCpuAndGpu(appContext, cpuInfoRaw),
            display = collectDisplay(appContext),
            sensors = previous?.sensors ?: collectSensors(appContext),
            cameras = previous?.cameras ?: collectCameras(appContext),
            codecs = previous?.codecs ?: collectCodecs(),
            features = previous?.features ?: collectFeatures(appContext),
            networkInterfaces = collectNetworkInterfaces(),
        )
    }

    private fun collectOverview(context: Context): DeviceOverview {
        val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && it != Build.UNKNOWN }
                .joinToString(" ")
        } else {
            ""
        }

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val encryptionLabel = when (runCatching { dpm?.storageEncryptionStatus }.getOrNull()) {
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE -> "Encrypted"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY -> "Encrypted (default key)"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER -> "File-based (FBE)"
            DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE -> "Inactive"
            DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED -> "Unsupported"
            else -> "Unknown"
        }

        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)

        val devEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)

        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/su",
            "/vendor/bin/su",
            "/su/bin/su",
        )
        val rootDetected = suPaths.any { runCatching { File(it).exists() }.getOrDefault(false) } ||
            Build.TAGS.orEmpty().contains("test-keys", ignoreCase = true)

        val webViewVersion = runCatching {
            val pkg = WebView.getCurrentWebViewPackage()
            if (pkg != null) "${pkg.versionName.orEmpty()} (${pkg.packageName})" else "-"
        }.getOrDefault("-")

        val elapsed = SystemClock.elapsedRealtime()
        val awake = SystemClock.uptimeMillis()
        val deepSleep = (elapsed - awake).coerceAtLeast(0L)

        return DeviceOverview(
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            model = Build.MODEL.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty(),
            kernelVersion = System.getProperty("os.version") ?: "-",
            uptimeMillis = elapsed,
            product = Build.PRODUCT.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            socName = socName,
            bootloader = Build.BOOTLOADER.orEmpty().takeUnless { it == Build.UNKNOWN }.orEmpty(),
            radioVersion = runCatching { Build.getRadioVersion().orEmpty() }.getOrDefault(""),
            buildId = Build.ID.orEmpty(),
            buildDisplay = Build.DISPLAY.orEmpty(),
            buildType = Build.TYPE.orEmpty(),
            buildTags = Build.TAGS.orEmpty(),
            codename = Build.VERSION.CODENAME.orEmpty(),
            architecture = System.getProperty("os.arch").orEmpty(),
            javaVm = listOfNotNull(
                System.getProperty("java.vm.name"),
                System.getProperty("java.vm.version"),
            ).joinToString(" "),
            deepSleepMillis = deepSleep,
            locale = Locale.getDefault().toLanguageTag(),
            timeZone = TimeZone.getDefault().id,
            encryptionStatus = encryptionLabel,
            adbEnabled = adbEnabled,
            devOptionsEnabled = devEnabled,
            rootDetected = rootDetected,
            webViewVersion = webViewVersion,
        )
    }

    private fun collectMemory(context: Context, memInfoRaw: String): MemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val memKb = SysInfoFormatter.parseMemInfoKb(memInfoRaw)
        val runtime = Runtime.getRuntime()
        val heapUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)

        return MemorySnapshot(
            totalBytes = info.totalMem,
            availableBytes = info.availMem,
            lowMemory = info.lowMemory,
            thresholdBytes = info.threshold,
            buffersBytes = (memKb["Buffers"] ?: 0L) * 1024L,
            cachedBytes = ((memKb["Cached"] ?: 0L) + (memKb["SReclaimable"] ?: 0L)) * 1024L,
            swapTotalBytes = (memKb["SwapTotal"] ?: 0L) * 1024L,
            swapFreeBytes = (memKb["SwapFree"] ?: 0L) * 1024L,
            appHeapUsedBytes = heapUsed,
            appHeapMaxBytes = runtime.maxMemory(),
        )
    }

    private fun collectStorage(): StorageSnapshot {
        val dataStat = StatFs(Environment.getDataDirectory().path)
        val sysStat = runCatching { StatFs(Environment.getRootDirectory().path) }.getOrNull()
        return StorageSnapshot(
            totalBytes = dataStat.totalBytes,
            availableBytes = dataStat.availableBytes,
            systemTotalBytes = sysStat?.totalBytes ?: 0L,
            systemAvailableBytes = sysStat?.availableBytes ?: 0L,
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

        val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val plugSource = when {
            plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> "AC"
            plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> "USB"
            plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> "Wireless"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                plugged and BatteryManager.BATTERY_PLUGGED_DOCK != 0 -> "Dock"
            else -> "Battery"
        }

        val isPresent = intent?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true) ?: true
        val isBatteryLow = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            intent?.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false) ?: false
        } else {
            percent <= 15
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty().ifBlank { "Li-ion" }

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val chargeCounterUah = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?.takeIf { it > 0 }
        val chargeCounterMah = chargeCounterUah?.let { it / 1000 }

        val currentNowUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE && it != Int.MAX_VALUE }
        val currentAvgUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
            ?.takeIf { it != Int.MIN_VALUE && it != Int.MAX_VALUE }
        val currentNowMa = currentNowUa?.let { normalizeMicroToMilli(it) }
        val currentAvgMa = currentAvgUa?.let { normalizeMicroToMilli(it) }

        val cycleExtra = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it >= 0 }
        } else {
            null
        }
        val sysfsCycle = readLongFile("/sys/class/power_supply/battery/cycle_count")?.toInt()
        val cycleCount = cycleExtra ?: sysfsCycle

        val sysfsDesignUah = readLongFile("/sys/class/power_supply/battery/charge_full_design")
        val sysfsFullUah = readLongFile("/sys/class/power_supply/battery/charge_full")

        val designFromProfile = readDesignCapacityFromPowerProfile(context)
        val designCapacityMah = (sysfsDesignUah?.let { normalizeUahToMah(it) }) ?: designFromProfile

        val estimatedFullFromSysfs = sysfsFullUah?.let { normalizeUahToMah(it) }
        val estimatedFullFromCounter = if (chargeCounterMah != null && percent >= 10) {
            ((chargeCounterMah * 100.0) / percent).roundToInt()
        } else {
            null
        }
        val estimatedFullMah = estimatedFullFromSysfs ?: estimatedFullFromCounter
        val estimatedHealthPercent = SysInfoFormatter.estimateBatteryHealthPercent(
            estimatedFullMah = estimatedFullMah,
            designCapacityMah = designCapacityMah,
        )

        val chargeTimeRemainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isCharging) {
            runCatching { bm?.computeChargeTimeRemaining() ?: -1L }.getOrDefault(-1L).takeIf { it > 0L }
        } else {
            null
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSaveMode = pm?.isPowerSaveMode ?: false
        val thermalStatusLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (runCatching { pm?.currentThermalStatus }.getOrNull()) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Normal"
            }
        } else {
            "Normal"
        }

        return BatterySnapshot(
            levelPercent = percent,
            isCharging = isCharging,
            statusLabel = statusLabel,
            temperatureCelsius = tempTenths / 10f,
            voltageMv = voltageMv,
            technology = tech,
            healthCode = healthCode,
            healthLabel = healthLabel,
            plugSource = plugSource,
            isPresent = isPresent,
            isBatteryLow = isBatteryLow,
            currentNowMa = currentNowMa,
            currentAvgMa = currentAvgMa,
            chargeCounterMah = chargeCounterMah,
            designCapacityMah = designCapacityMah,
            estimatedFullMah = estimatedFullMah,
            estimatedHealthPercent = estimatedHealthPercent,
            cycleCount = cycleCount,
            chargeTimeRemainingMs = chargeTimeRemainingMs,
            powerSaveMode = powerSaveMode,
            thermalStatusLabel = thermalStatusLabel,
            thermalZones = collectThermalZones(),
        )
    }

    /**
     * Alguns drivers reportam corrente em uA e outros em mA; normaliza mantendo o sinal.
     */
    private fun normalizeMicroToMilli(rawValue: Int): Int {
        return if (abs(rawValue) > 10_000) rawValue / 1000 else rawValue
    }

    private fun normalizeUahToMah(rawValue: Long): Int? {
        if (rawValue <= 0L) return null
        val mah = if (rawValue > 50_000L) rawValue / 1000L else rawValue
        return mah.toInt().takeIf { it in 300..30_000 }
    }

    @SuppressLint("PrivateApi")
    private fun readDesignCapacityFromPowerProfile(context: Context): Int? = runCatching {
        val cls = Class.forName("com.android.internal.os.PowerProfile")
        val instance = cls.getConstructor(Context::class.java).newInstance(context)
        val capacity = cls.getMethod("getBatteryCapacity").invoke(instance) as? Double
        capacity?.roundToInt()?.takeIf { it in 300..30_000 }
    }.getOrNull()

    private fun collectThermalZones(): List<ThermalZoneEntry> = runCatching {
        val dir = File("/sys/class/thermal")
        val zones = dir.listFiles { file -> file.name.startsWith("thermal_zone") }
            ?.sortedBy { it.name.removePrefix("thermal_zone").toIntOrNull() ?: Int.MAX_VALUE }
            ?: return emptyList()
        zones.mapNotNull { zone ->
            val type = runCatching { File(zone, "type").readText().trim() }.getOrNull()
                ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val rawTemp = readLongFile(File(zone, "temp").path) ?: return@mapNotNull null
            val tempC = if (abs(rawTemp) > 1000L) rawTemp / 1000f else rawTemp.toFloat()
            if (tempC !in -40f..150f) return@mapNotNull null
            ThermalZoneEntry(type = type, temperatureCelsius = tempC)
        }.take(16)
    }.getOrDefault(emptyList())

    private fun collectCpuAndGpu(context: Context, rawCpuInfo: String): CpuSnapshot {
        val parsed = SysInfoFormatter.parseCpuInfo(rawCpuInfo)
        val hardware = parsed["Hardware"] ?: parsed["model name"] ?: Build.HARDWARE.orEmpty()
        val features = parsed["Features"] ?: parsed["flags"] ?: "-"
        val bogoMips = parsed["BogoMIPS"] ?: parsed["bogomips"] ?: ""

        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val cores = (0 until coreCount).map { idx ->
            val base = "/sys/devices/system/cpu/cpu$idx/cpufreq"
            CpuCoreInfo(
                index = idx,
                currentKhz = readLongFile("$base/scaling_cur_freq"),
                minKhz = readLongFile("$base/cpuinfo_min_freq"),
                maxKhz = readLongFile("$base/cpuinfo_max_freq"),
                governor = runCatching { File("$base/scaling_governor").readText().trim() }
                    .getOrDefault(""),
            )
        }

        val maxKhz = cores.mapNotNull { it.maxKhz }.maxOrNull()
            ?: readLongFile("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
        val minKhz = cores.mapNotNull { it.minKhz }.minOrNull()
            ?: readLongFile("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_min_freq")

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val glEsVersion = runCatching { am?.deviceConfigurationInfo?.glEsVersion.orEmpty() }
            .getOrDefault("")
        val (gpuRenderer, gpuVendor) = probeGpuInfo()
        val vulkanSupported = context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)

        return CpuSnapshot(
            coreCount = coreCount,
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            hardware = hardware.ifBlank { Build.BOARD.orEmpty() },
            features = features,
            maxFreqKhz = maxKhz,
            minFreqKhz = minKhz,
            cores = cores,
            bogoMips = bogoMips,
            gpuRenderer = gpuRenderer,
            gpuVendor = gpuVendor,
            openGlEsVersion = glEsVersion,
            vulkanSupported = vulkanSupported,
        )
    }

    /**
     * Consulta renderer e fabricante OpenGL ES em um pbuffer 1x1 sem exigir superfície de UI.
     */
    private fun probeGpuInfo(): Pair<String, String> = runCatching {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return "" to ""
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) return "" to ""

        val configAttribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0)
        val config = configs.firstOrNull() ?: run {
            EGL14.eglTerminate(display)
            return "" to ""
        }

        val pbuffer = EGL14.eglCreatePbufferSurface(
            display,
            config,
            intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE),
            0,
        )
        val eglContext = EGL14.eglCreateContext(
            display,
            config,
            EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
            0,
        )
        return try {
            if (pbuffer == EGL14.EGL_NO_SURFACE || eglContext == EGL14.EGL_NO_CONTEXT) {
                "" to ""
            } else if (!EGL14.eglMakeCurrent(display, pbuffer, pbuffer, eglContext)) {
                "" to ""
            } else {
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty()
                val vendor = GLES20.glGetString(GLES20.GL_VENDOR).orEmpty()
                renderer to vendor
            }
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (pbuffer != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, pbuffer)
            if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, eglContext)
            EGL14.eglTerminate(display)
        }
    }.getOrDefault("" to "")

    private fun readLongFile(path: String): Long? = runCatching {
        File(path).readText().trim().toLongOrNull()
    }.getOrNull()

    private fun collectDisplay(context: Context): DisplaySnapshot {
        val metrics = context.resources.displayMetrics
        val config = context.resources.configuration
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
        val supportedRates = runCatching {
            display?.supportedModes?.map { it.refreshRate }?.distinct()?.sortedDescending().orEmpty()
        }.getOrDefault(emptyList())

        val hdrTypeCodes = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                display?.mode?.supportedHdrTypes?.toList().orEmpty()
            } else {
                @Suppress("DEPRECATION")
                display?.hdrCapabilities?.supportedHdrTypes?.toList().orEmpty()
            }
        }.getOrDefault(emptyList())

        val hdrNames = hdrTypeCodes.map { code ->
            when (code) {
                Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                else -> "HDR ($code)"
            }
        }.distinct()

        val wideColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && display != null) {
            runCatching { display.isWideColorGamut }.getOrDefault(false)
        } else {
            false
        }

        val brightnessRaw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrNull()
        val brightnessPercent = brightnessRaw?.let { ((it.coerceIn(0, 255) * 100) / 255f).roundToInt() }
        val autoBrightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE) ==
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrNull()

        return DisplaySnapshot(
            widthPx = widthPx,
            heightPx = heightPx,
            densityDpi = metrics.densityDpi,
            refreshRateHz = refreshRate,
            hdrSupported = hdrNames.isNotEmpty(),
            xdpi = metrics.xdpi,
            ydpi = metrics.ydpi,
            densityBucket = SysInfoFormatter.densityBucket(metrics.densityDpi),
            physicalInches = SysInfoFormatter.physicalInches(widthPx, heightPx, metrics.xdpi, metrics.ydpi),
            smallestWidthDp = config.smallestScreenWidthDp,
            supportedRefreshRatesHz = supportedRates,
            hdrTypes = hdrNames,
            wideColorGamut = wideColor,
            brightnessPercent = brightnessPercent,
            autoBrightness = autoBrightness,
        )
    }

    private fun collectCameras(context: Context): List<CameraEntry> = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return emptyList()
        cm.cameraIdList.mapNotNull { id ->
            runCatching {
                val chars = cm.getCameraCharacteristics(id)
                val facing = when (chars.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_BACK -> "Back"
                    CameraCharacteristics.LENS_FACING_FRONT -> "Front"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "External"
                    else -> "Other"
                }
                val pixelSize = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                val resText = if (pixelSize != null) "${pixelSize.width}x${pixelSize.height}" else "-"
                val mp = if (pixelSize != null) {
                    (pixelSize.width.toLong() * pixelSize.height.toLong()) / 1_000_000f
                } else {
                    0f
                }
                val focals = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.toList().orEmpty()
                val apertures = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                    ?.toList().orEmpty()
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val oisModes = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                val hasOis = oisModes?.any { it != CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_OFF } == true
                val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                val supportsRaw = caps?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW) == true
                val level = when (chars.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "Level 3"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "Full"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "Limited"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "Legacy"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "External"
                    else -> "Standard"
                }
                CameraEntry(
                    id = id,
                    facing = facing,
                    megapixels = mp,
                    resolutionPx = resText,
                    focalLengthsMm = focals,
                    apertures = apertures,
                    hasFlash = hasFlash,
                    hasOis = hasOis,
                    supportsRaw = supportsRaw,
                    hardwareLevel = level,
                )
            }.getOrNull()
        }
    }.getOrDefault(emptyList())

    private fun collectCodecs(): List<CodecSummary> = runCatching {
        val trackedMimes = listOf(
            "video/av01" to "AV1",
            "video/hevc" to "HEVC (H.265)",
            "video/avc" to "AVC (H.264)",
            "video/x-vnd.on2.vp9" to "VP9",
            "audio/mp4a-latm" to "AAC",
            "audio/opus" to "Opus",
            "audio/flac" to "FLAC",
        )
        val infos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        trackedMimes.mapNotNull { (mime, label) ->
            val hwDec = mutableListOf<String>()
            val hwEnc = mutableListOf<String>()
            var swCount = 0
            for (codec in infos) {
                if (codec.supportedTypes.none { it.equals(mime, ignoreCase = true) }) continue
                val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    codec.isHardwareAccelerated
                } else {
                    !codec.name.startsWith("OMX.google.", ignoreCase = true) &&
                        !codec.name.startsWith("c2.android.", ignoreCase = true)
                }
                if (!isHw) {
                    swCount++
                } else if (codec.isEncoder) {
                    hwEnc += codec.name
                } else {
                    hwDec += codec.name
                }
            }
            if (hwDec.isEmpty() && hwEnc.isEmpty() && swCount == 0) {
                null
            } else {
                CodecSummary(
                    mimeType = mime,
                    label = label,
                    hardwareDecoders = hwDec.distinct(),
                    hardwareEncoders = hwEnc.distinct(),
                    softwareCount = swCount,
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun collectFeatures(context: Context): List<FeatureFlagEntry> {
        val pm = context.packageManager
        val specs = listOf(
            "Wi-Fi" to PackageManager.FEATURE_WIFI,
            "Wi-Fi Direct" to PackageManager.FEATURE_WIFI_DIRECT,
            "Bluetooth" to PackageManager.FEATURE_BLUETOOTH,
            "Bluetooth LE" to PackageManager.FEATURE_BLUETOOTH_LE,
            "NFC" to PackageManager.FEATURE_NFC,
            "NFC HCE" to PackageManager.FEATURE_NFC_HOST_CARD_EMULATION,
            "GPS" to PackageManager.FEATURE_LOCATION_GPS,
            "Telephony" to PackageManager.FEATURE_TELEPHONY,
            "Fingerprint" to PackageManager.FEATURE_FINGERPRINT,
            "Face Auth" to if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) PackageManager.FEATURE_FACE else "",
            "USB Host (OTG)" to PackageManager.FEATURE_USB_HOST,
            "Low Latency Audio" to PackageManager.FEATURE_AUDIO_LOW_LATENCY,
            "MIDI" to PackageManager.FEATURE_MIDI,
            "IR Blaster" to PackageManager.FEATURE_CONSUMER_IR,
            "Barometer" to PackageManager.FEATURE_SENSOR_BAROMETER,
            "Step Counter" to PackageManager.FEATURE_SENSOR_STEP_COUNTER,
            "Picture-in-Picture" to PackageManager.FEATURE_PICTURE_IN_PICTURE,
        )
        return specs.map { (name, flag) ->
            FeatureFlagEntry(
                key = name,
                supported = flag.isNotEmpty() && runCatching { pm.hasSystemFeature(flag) }.getOrDefault(false),
            )
        }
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
                isWakeUp = sensor.isWakeUpSensor,
                minDelayUs = sensor.minDelay,
            )
        }.sortedBy { it.name.lowercase() }
    }

    private fun collectNetworkInterfaces(): List<NetworkInterfaceEntry> = runCatching {
        val rawInterfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
        val entries = mutableListOf<NetworkInterfaceEntry>()
        while (rawInterfaces.hasMoreElements()) {
            val iface = rawInterfaces.nextElement()
            val ipv4 = mutableListOf<String>()
            val ipv6 = mutableListOf<String>()
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                val text = addr.hostAddress?.substringBefore('%')?.trim().orEmpty()
                if (text.isBlank()) continue
                when (addr) {
                    is Inet4Address -> ipv4 += text
                    is Inet6Address -> ipv6 += text
                }
            }
            val isUp = runCatching { iface.isUp }.getOrDefault(false)
            val isLoopback = runCatching { iface.isLoopback }.getOrDefault(false)
            if ((isUp || ipv4.isNotEmpty() || ipv6.isNotEmpty()) && (ipv4.isNotEmpty() || ipv6.isNotEmpty())) {
                entries += NetworkInterfaceEntry(
                    name = iface.name.orEmpty(),
                    isUp = isUp,
                    isLoopback = isLoopback,
                    ipv4Addresses = ipv4,
                    ipv6Addresses = ipv6,
                )
            }
        }
        entries.sortedWith(compareBy<NetworkInterfaceEntry> { it.isLoopback }.thenBy { it.name.lowercase() })
    }.getOrDefault(emptyList())
}
