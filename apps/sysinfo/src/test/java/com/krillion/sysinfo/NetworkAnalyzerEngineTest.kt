package com.krillion.sysinfo

import com.krillion.sysinfo.data.NetworkAnalyzerEngine
import com.krillion.sysinfo.data.WifiBand
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkAnalyzerEngineTest {
    @Test
    fun mapsFrequenciesToBandsAndChannels() {
        assertEquals(WifiBand.BAND_2_4_GHZ, NetworkAnalyzerEngine.frequencyToBand(2437))
        assertEquals(6, NetworkAnalyzerEngine.frequencyToChannel(2437))
        assertEquals(14, NetworkAnalyzerEngine.frequencyToChannel(2484))

        assertEquals(WifiBand.BAND_5_GHZ, NetworkAnalyzerEngine.frequencyToBand(5180))
        assertEquals(36, NetworkAnalyzerEngine.frequencyToChannel(5180))

        assertEquals(WifiBand.BAND_6_GHZ, NetworkAnalyzerEngine.frequencyToBand(5975))
        assertEquals(5, NetworkAnalyzerEngine.frequencyToChannel(5975))

        assertEquals(WifiBand.UNKNOWN, NetworkAnalyzerEngine.frequencyToBand(900))
    }

    @Test
    fun convertsRssiToClampedQualityPercent() {
        assertEquals(0, NetworkAnalyzerEngine.rssiToQualityPercent(-110))
        assertEquals(50, NetworkAnalyzerEngine.rssiToQualityPercent(-75))
        assertEquals(100, NetworkAnalyzerEngine.rssiToQualityPercent(-40))
    }
}
