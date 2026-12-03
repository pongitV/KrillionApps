package com.krillion.sysinfo

import com.krillion.sysinfo.data.BatterySnapshot
import com.krillion.sysinfo.data.CpuSnapshot
import com.krillion.sysinfo.data.DeviceOverview
import com.krillion.sysinfo.data.DisplaySnapshot
import com.krillion.sysinfo.data.MemorySnapshot
import com.krillion.sysinfo.data.StorageSnapshot
import com.krillion.sysinfo.data.SysInfoFormatter
import com.krillion.sysinfo.data.SystemReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SysInfoFormatterTest {
    @Test
    fun formatsBytesAndUptimeCleanly() {
        assertEquals("512 B", SysInfoFormatter.formatBytes(512L))
        assertEquals("2.0 KB", SysInfoFormatter.formatBytes(2048L))
        assertEquals("1.50 GB", SysInfoFormatter.formatBytes(1_610_612_736L))
        assertEquals("1d 2h 5m", SysInfoFormatter.formatUptime(((26L * 60L) + 5L) * 60_000L))
    }

    @Test
    fun parsesCpuInfoAndClampsUsageFraction() {
        val sample = """
            processor : 0
            Hardware : Qualcomm Snapdragon
            Features : fp asimd evtstrm
        """.trimIndent()
        val parsed = SysInfoFormatter.parseCpuInfo(sample)
        assertEquals("Qualcomm Snapdragon", parsed["Hardware"])
        assertEquals(0.5f, SysInfoFormatter.computeUsageFraction(50L, 100L), 0.001f)
        assertEquals(0f, SysInfoFormatter.computeUsageFraction(10L, 0L), 0.001f)
    }

    @Test
    fun buildsMarkdownReportForNotesExport() {
        val report = SystemReport(
            overview = DeviceOverview("Krillion", "Phone X", "krillion", "px1", "16", 36, "2026-12-01", "6.6", 3_600_000L),
            memory = MemorySnapshot(8_000_000_000L, 2_000_000_000L, false),
            storage = StorageSnapshot(128_000_000_000L, 64_000_000_000L),
            battery = BatterySnapshot(88, true, "Charging", 31.5f, 4150, "Li-ion"),
            cpu = CpuSnapshot(8, listOf("arm64-v8a"), "Krillion SoC", "asimd", 2_400_000L, 300_000L),
            display = DisplaySnapshot(1080, 2400, 420, 120f, true),
            sensors = emptyList(),
        )
        val md = SysInfoFormatter.buildMarkdownReport(report)
        assertTrue(md.contains("# System Info"))
        assertTrue(md.contains("Krillion Phone X"))
        assertTrue(md.contains("88%"))
        assertTrue(md.contains("120 Hz"))
    }
}
