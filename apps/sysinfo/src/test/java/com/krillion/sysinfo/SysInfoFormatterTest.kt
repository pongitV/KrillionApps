package com.krillion.sysinfo

import com.krillion.core.common.KrillionFilterItem
import com.krillion.sysinfo.data.BatterySnapshot
import com.krillion.sysinfo.data.CameraEntry
import com.krillion.sysinfo.data.CodecSummary
import com.krillion.sysinfo.data.CpuCoreInfo
import com.krillion.sysinfo.data.CpuSnapshot
import com.krillion.sysinfo.data.DeviceOverview
import com.krillion.sysinfo.data.DisplaySnapshot
import com.krillion.sysinfo.data.FeatureFlagEntry
import com.krillion.sysinfo.data.MemorySnapshot
import com.krillion.sysinfo.data.NetworkInterfaceEntry
import com.krillion.sysinfo.data.SensorEntry
import com.krillion.sysinfo.data.StorageSnapshot
import com.krillion.sysinfo.data.SysInfoFormatter
import com.krillion.sysinfo.data.SysInfoSensorFilterEngine
import com.krillion.sysinfo.data.SysInfoTelemetryHistory
import com.krillion.sysinfo.data.SystemReport
import com.krillion.sysinfo.data.TelemetrySample
import com.krillion.sysinfo.data.defaultSensorFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SysInfoFormatterTest {
    @Test
    fun formatsBytesUptimeAndBatteryMetricsCleanly() {
        assertEquals("512 B", SysInfoFormatter.formatBytes(512L))
        assertEquals("2.0 KB", SysInfoFormatter.formatBytes(2048L))
        assertEquals("1.50 GB", SysInfoFormatter.formatBytes(1_610_612_736L))
        assertEquals("1d 2h 5m", SysInfoFormatter.formatUptime(((26L * 60L) + 5L) * 60_000L))
        assertEquals("2.40 GHz", SysInfoFormatter.formatFreqKhz(2_400_000L))
        assertEquals("300 MHz", SysInfoFormatter.formatFreqKhz(300_000L))
        assertEquals(90, SysInfoFormatter.estimateBatteryHealthPercent(4500, 5000))
        assertNull(SysInfoFormatter.estimateBatteryHealthPercent(null, 5000))
        assertEquals(18.0f, SysInfoFormatter.computeWattage(9000, -2000), 0.01f)
        assertEquals("xxhdpi", SysInfoFormatter.densityBucket(420))
        assertTrue(SysInfoFormatter.physicalInches(1080, 2400, 420f, 420f) > 6.0f)
    }

    @Test
    fun parsesCpuInfoMemInfoAndClampsUsageFraction() {
        val sample = """
            processor : 0
            Hardware : Qualcomm Snapdragon
            Features : fp asimd evtstrm
        """.trimIndent()
        val parsed = SysInfoFormatter.parseCpuInfo(sample)
        assertEquals("Qualcomm Snapdragon", parsed["Hardware"])
        assertEquals(0.5f, SysInfoFormatter.computeUsageFraction(50L, 100L), 0.001f)
        assertEquals(0f, SysInfoFormatter.computeUsageFraction(10L, 0L), 0.001f)

        val memRaw = """
            MemTotal:       12288000 kB
            Buffers:          102400 kB
            Cached:          2048000 kB
            SwapTotal:       4194304 kB
            SwapFree:        3145728 kB
        """.trimIndent()
        val memParsed = SysInfoFormatter.parseMemInfoKb(memRaw)
        assertEquals(102400L, memParsed["Buffers"])
        assertEquals(4194304L, memParsed["SwapTotal"])
    }

    @Test
    fun buildsComprehensiveMarkdownReportForNotesExport() {
        val report = SystemReport(
            overview = DeviceOverview(
                manufacturer = "Krillion",
                model = "Phone X",
                brand = "krillion",
                device = "px1",
                androidVersion = "16",
                sdkInt = 36,
                securityPatch = "2026-12-01",
                kernelVersion = "6.6",
                uptimeMillis = 3_600_000L,
                socName = "Krillion X1",
            ),
            memory = MemorySnapshot(8_000_000_000L, 2_000_000_000L, false),
            storage = StorageSnapshot(128_000_000_000L, 64_000_000_000L),
            battery = BatterySnapshot(
                levelPercent = 88,
                isCharging = true,
                statusLabel = "Charging",
                temperatureCelsius = 31.5f,
                voltageMv = 4150,
                technology = "Li-ion",
                healthLabel = "Good",
                plugSource = "USB",
                currentNowMa = 1500,
                designCapacityMah = 5000,
                estimatedFullMah = 4650,
                estimatedHealthPercent = 93,
                cycleCount = 42,
            ),
            cpu = CpuSnapshot(
                coreCount = 8,
                supportedAbis = listOf("arm64-v8a"),
                hardware = "Krillion SoC",
                features = "asimd",
                maxFreqKhz = 2_400_000L,
                minFreqKhz = 300_000L,
                gpuRenderer = "Krillion GPU G78",
                gpuVendor = "Krillion",
                openGlEsVersion = "3.2",
                vulkanSupported = true,
            ),
            display = DisplaySnapshot(
                widthPx = 1080,
                heightPx = 2400,
                densityDpi = 420,
                refreshRateHz = 120f,
                hdrSupported = true,
                densityBucket = "xxhdpi",
                physicalInches = 6.26f,
                hdrTypes = listOf("HDR10"),
            ),
            sensors = emptyList(),
            cameras = listOf(
                CameraEntry("0", "Back", 50.0f, "8160x6144", listOf(5.2f), listOf(1.8f), true, true, true, "Full"),
            ),
            codecs = listOf(
                CodecSummary("video/av01", "AV1", listOf("c2.hw.av1.decoder"), emptyList(), 1),
            ),
            features = listOf(
                FeatureFlagEntry("NFC", true),
            ),
        )
        val md = SysInfoFormatter.buildMarkdownReport(report)
        assertTrue(md.contains("# System Info"))
        assertTrue(md.contains("Krillion Phone X"))
        assertTrue(md.contains("88%"))
        assertTrue(md.contains("Good (~93%)"))
        assertTrue(md.contains("Cycle count: 42"))
        assertTrue(md.contains("Krillion GPU G78"))
        assertTrue(md.contains("50.0 MP"))
        assertTrue(md.contains("AV1"))
        assertTrue(md.contains("NFC: Yes"))
        assertTrue(md.contains("120 Hz"))
    }

    @Test
    fun `sensor filter engine supports keywords wakeup and vendor rules`() {
        val accel = SensorEntry("LSM6DSO Accelerometer", "STMicro", 1, "accelerometer", 0.25f, 78f, 0.01f, isWakeUp = false)
        val sigMotion = SensorEntry("Significant Motion Wake", "QTI", 17, "significant_motion", 0.30f, 1f, 1f, isWakeUp = true)
        val prox = SensorEntry("Proximity Sensor", "AMS", 8, "proximity", 0.15f, 5f, 1f, isWakeUp = true)

        val defaults = defaultSensorFilters()
        val motion = defaults.first { it.id == "motion" }
        val wakeup = defaults.first { it.id == "wakeup" }
        val vendorFilter = KrillionFilterItem(id = "v", label = "ST", rule = "vendor:stmicro")

        assertTrue(SysInfoSensorFilterEngine.matches(accel, motion))
        assertTrue(SysInfoSensorFilterEngine.matches(sigMotion, wakeup))
        assertEquals(false, SysInfoSensorFilterEngine.matches(accel, wakeup))
        assertTrue(SysInfoSensorFilterEngine.matches(prox, wakeup))
        assertTrue(SysInfoSensorFilterEngine.matches(accel, vendorFilter))
        assertEquals(false, SysInfoSensorFilterEngine.matches(prox, vendorFilter))
    }

    @Test
    fun `telemetry history caps rolling samples at limit`() {
        val baseReport = SystemReport(
            overview = DeviceOverview(
                manufacturer = "M",
                model = "B",
                brand = "D",
                device = "P",
                androidVersion = "15",
                sdkInt = 35,
                securityPatch = "2026-12-01",
                kernelVersion = "6.6",
                uptimeMillis = 100L,
            ),
            memory = MemorySnapshot(totalBytes = 1000L, availableBytes = 500L, lowMemory = false),
            storage = StorageSnapshot(totalBytes = 2000L, availableBytes = 1000L),
            battery = BatterySnapshot(
                levelPercent = 80,
                isCharging = true,
                statusLabel = "Charging",
                temperatureCelsius = 32.5f,
                voltageMv = 4100,
                technology = "Li-ion",
                healthLabel = "Good",
                plugSource = "USB",
            ),
            cpu = CpuSnapshot(
                coreCount = 8,
                supportedAbis = listOf("arm64"),
                hardware = "soc",
                features = "",
                maxFreqKhz = 2_000_000L,
                minFreqKhz = 300_000L,
                cores = listOf(CpuCoreInfo(0, 1_800_000L, null, 2_000_000L, "schedutil")),
            ),
            display = DisplaySnapshot(1080, 2400, 420, 60f, false),
            sensors = emptyList(),
            networkInterfaces = listOf(NetworkInterfaceEntry("wlan0", isUp = true, isLoopback = false, listOf("192.168.1.25"), emptyList())),
        )
        var history = emptyList<TelemetrySample>()
        repeat(40) {
            history = SysInfoTelemetryHistory.append(history, baseReport, maxSamples = 30)
        }
        assertEquals(30, history.size)
        assertEquals(50f, history.last().ramUsagePercent, 0.1f)
        assertEquals(32.5f, history.last().batteryTempCelsius, 0.01f)
        assertEquals(1800f, history.last().avgCpuMhz, 0.1f)
    }
}
