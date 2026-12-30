package com.krillion.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
        assertEquals("00:09", KrillionFormatters.formatDurationMs(9_000L, padMinutes = true))
        assertTrue(KrillionFormatters.formatShortDateTime(1_700_000_000_000L).isNotBlank())
        assertTrue(KrillionFormatters.formatTimeHm(1_700_000_000_000L).contains(':'))
        assertEquals("", KrillionFormatters.formatShortDateTime(0L))
    }

    @Test
    fun sanitizerAndDigestHelpersWorkDeterministically() {
        assertTrue(KrillionSanitizer.isValidPackageName("com.krillion.freezer"))
        assertFalse(KrillionSanitizer.isValidPackageName("com.evil;rm -rf /"))
        assertEquals("hello_world.txt", KrillionSanitizer.sanitizeFileName("../hello/world.txt"))
        assertTrue(KrillionSanitizer.escapeHtml("<script>&\"'").contains("&lt;script&gt;&amp;&quot;"))
        assertEquals("cafe", KrillionSanitizer.foldDiacritics("café"))
        assertEquals("ab", KrillionSanitizer.stripControlChars("a\r\u0000\nb"))
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            KrillionDigest.sha256Hex("hello"),
        )
    }
}
