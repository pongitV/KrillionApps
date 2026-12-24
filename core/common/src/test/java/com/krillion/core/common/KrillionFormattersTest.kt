package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class KrillionFormattersTest {
    @Test
    fun formatsBytesAcrossUnitsAndClampsNegative() {
        assertEquals("0 B", KrillionFormatters.formatBytes(-10L))
        assertEquals("512 B", KrillionFormatters.formatBytes(512L))
        assertEquals("2.0 KB", KrillionFormatters.formatBytes(2048L))
        assertEquals("1.5 MB", KrillionFormatters.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", KrillionFormatters.formatBytes(1_610_612_736L))
    }

    @Test
    fun formatsKilobytesOrMegabytesForApkBadges() {
        assertEquals("0 KB", KrillionFormatters.formatKilobytesOrMegabytes(-5L))
        assertEquals("512 KB", KrillionFormatters.formatKilobytesOrMegabytes(512L * 1024L))
        assertEquals("4.5 MB", KrillionFormatters.formatKilobytesOrMegabytes((4.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatsDurationMsWithOptionalHours() {
        assertEquals("0:00", KrillionFormatters.formatDurationMs(-5000L))
        assertEquals("0:09", KrillionFormatters.formatDurationMs(9_000L))
        assertEquals("3:05", KrillionFormatters.formatDurationMs(185_000L))
        assertEquals("1:02:03", KrillionFormatters.formatDurationMs(3_723_000L, includeHours = true))
        assertEquals("62:03", KrillionFormatters.formatDurationMs(3_723_000L, includeHours = false))
    }
}
