package com.krillion.sysinfo.data

import android.content.Context
import android.net.wifi.WifiManager

enum class WifiBand(val label: String) {
    BAND_2_4_GHZ("2.4 GHz"),
    BAND_5_GHZ("5 GHz"),
    BAND_6_GHZ("6 GHz"),
    UNKNOWN("Unknown"),
}

data class WifiSnapshot(
    val band: WifiBand,
    val channel: Int?,
    val frequencyMhz: Int,
    val rssiDbm: Int,
    val qualityPercent: Int,
    val linkSpeedMbps: Int,
)

/**
 * Motor puro para análise de banda, canal e qualidade de sinal Wi-Fi local.
 */
object NetworkAnalyzerEngine {
    fun frequencyToBand(freqMhz: Int): WifiBand = when (freqMhz) {
        in 2400..2500 -> WifiBand.BAND_2_4_GHZ
        in 4900..5900 -> WifiBand.BAND_5_GHZ
        in 5925..7125 -> WifiBand.BAND_6_GHZ
        else -> WifiBand.UNKNOWN
    }

    fun frequencyToChannel(freqMhz: Int): Int? = when (freqMhz) {
        2484 -> 14
        in 2412..2472 -> ((freqMhz - 2407) / 5).takeIf { it in 1..13 }
        in 5160..5885 -> (freqMhz - 5000) / 5
        in 5955..7115 -> (freqMhz - 5950) / 5
        else -> null
    }

    fun rssiToQualityPercent(rssiDbm: Int): Int =
        ((rssiDbm + 100) * 2).coerceIn(0, 100)

    @Suppress("DEPRECATION")
    fun readCurrentWifi(context: Context): WifiSnapshot? = runCatching {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return@runCatching null
        val info = wm.connectionInfo ?: return@runCatching null
        val freq = info.frequency
        if (freq <= 0 || info.rssi <= -127) return@runCatching null
        WifiSnapshot(
            band = frequencyToBand(freq),
            channel = frequencyToChannel(freq),
            frequencyMhz = freq,
            rssiDbm = info.rssi,
            qualityPercent = rssiToQualityPercent(info.rssi),
            linkSpeedMbps = info.linkSpeed.coerceAtLeast(0),
        )
    }.getOrNull()
}
