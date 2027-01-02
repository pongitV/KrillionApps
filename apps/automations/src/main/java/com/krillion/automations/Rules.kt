package com.krillion.automations

import com.krillion.core.common.Entry
import java.time.LocalDateTime
import java.time.LocalTime

internal const val MANUAL = 0
internal const val CLOCK = 1
internal const val BATTERY = 6
internal const val APP = 9
internal const val NETWORK = 10
internal const val DISCONNECTED = 11
internal const val PRIVATE_DNS = 8
internal const val AUTO_DNS = 9

internal fun wifiName(output: String): String? {
    val ssid = output.lineSequence().map { it.trim() }.firstOrNull { it.startsWith("Wifi is connected to ") }
        ?.removePrefix("Wifi is connected to ")?.removeSurrounding("\"")
        ?: Regex("""SSID: "(.+?)", BSSID:""").find(output)?.groupValues?.get(1)
    return ssid?.takeUnless { it.isBlank() || it.equals("<unknown ssid>", true) }
}

internal fun dnsHost(name: String) = name.length in 3..253 && '.' in name &&
    name.substringAfterLast('.').any { it in 'a'..'z' || it in 'A'..'Z' } &&
    name.split('.').all { it.matches(Regex("[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?")) }


internal data class Device(val charging: Boolean, val wifi: Boolean, val screen: Boolean, val battery: Int)

internal val Entry.trigger get() = this[1].toInt()
internal val Entry.action get() = this[4].toInt()
internal val Entry.enabled get() = this[7] == "1"
internal fun Entry.allowed(device: Device, now: LocalDateTime) =
    now.dayOfWeek.value.toString() in this[6] && when (this[3].toInt()) {
        1 -> device.charging
        2 -> !device.charging
        3 -> device.wifi
        4 -> !device.screen
        5 -> device.screen
        else -> true
    }

internal fun Entry.matches(event: Int, now: LocalDateTime, previous: Int, current: Int, pkg: String): Boolean =
    enabled && trigger == event && when (event) {
        CLOCK -> now.toLocalTime().withSecond(0).withNano(0) == LocalTime.parse(this[2])
        BATTERY -> previous > this[2].toInt() && current in 0..this[2].toInt()
        APP, NETWORK -> this[2] == pkg
        else -> true
    }

internal fun validValue(kind: Int, value: String, trigger: Boolean) = when {
    trigger && kind == NETWORK -> value.isNotBlank() && value.toByteArray().size <= 32
    !trigger && kind in 10..11 -> value.substringBefore('|').isNotBlank() && '|' in value
    !trigger && kind == PRIVATE_DNS -> dnsHost(value)
    trigger && kind == CLOCK -> runCatching { LocalTime.parse(value).toString() == value && value.length == 5 }.getOrDefault(false)
    trigger && kind == BATTERY || !trigger && kind in listOf(2,5) -> value.toIntOrNull() in 0..100
    trigger && kind == APP || !trigger && kind == 1 -> value.matches(Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z0-9_]+)+"))
    !trigger && kind == 0 -> value.isNotBlank()
    else -> true
}
