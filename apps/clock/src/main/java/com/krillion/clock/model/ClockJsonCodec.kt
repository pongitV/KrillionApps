package com.krillion.clock.model

import com.krillion.core.common.KrillionJson

/**
 * Serializador JSON em Kotlin puro usando [KrillionJson] para alarmes e relógios mundiais.
 */
object ClockJsonCodec {
    fun encode(db: ClockDatabase): String = buildString {
        append("{\"schemaVersion\":").append(db.schemaVersion)
        append(",\"alarms\":[")
        db.alarms.forEachIndexed { idx, alarm ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, alarm.id)
            append(",\"hour\":").append(alarm.hour)
            append(",\"minute\":").append(alarm.minute)
            append(",\"label\":"); KrillionJson.appendQuoted(this, alarm.label)
            append(",\"enabled\":").append(alarm.enabled)
            append(",\"repeatDays\":[")
            alarm.repeatDays.sorted().forEachIndexed { dIdx, day ->
                if (dIdx > 0) append(',')
                append(day)
            }
            append("],\"snoozeMinutes\":").append(alarm.snoozeMinutes)
            append(",\"vibrate\":").append(alarm.vibrate)
            append('}')
        }
        append("],\"worldClocks\":[")
        db.worldClocks.forEachIndexed { idx, clock ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, clock.id)
            append(",\"zoneId\":"); KrillionJson.appendQuoted(this, clock.zoneId)
            append(",\"cityLabel\":"); KrillionJson.appendQuoted(this, clock.cityLabel)
            append('}')
        }
        append("]}")
    }

    fun decode(rawJson: String): ClockDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return ClockDatabase()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1

        val alarms = (root["alarms"] as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            val days = (obj["repeatDays"] as? List<*>)?.mapNotNull {
                (it as? Number)?.toInt()?.takeIf { d -> d in 1..7 }
            }?.toSet() ?: emptySet()

            AlarmItem(
                id = id,
                hour = ((obj["hour"] as? Number)?.toInt() ?: 7).coerceIn(0, 23),
                minute = ((obj["minute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59),
                label = obj["label"] as? String ?: "",
                enabled = obj["enabled"] as? Boolean ?: true,
                repeatDays = days,
                snoozeMinutes = ((obj["snoozeMinutes"] as? Number)?.toInt() ?: 5).coerceIn(1, 30),
                vibrate = obj["vibrate"] as? Boolean ?: true,
            )
        } ?: emptyList()

        val worldClocks = if (root.containsKey("worldClocks")) {
            (root["worldClocks"] as? List<*>)?.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val id = obj["id"] as? String ?: return@mapNotNull null
                WorldClockEntry(
                    id = id,
                    zoneId = obj["zoneId"] as? String ?: "UTC",
                    cityLabel = obj["cityLabel"] as? String ?: "UTC",
                )
            } ?: emptyList()
        } else {
            ClockDatabase.defaultWorldClocks()
        }

        return ClockDatabase(
            schemaVersion = schemaVersion,
            alarms = alarms,
            worldClocks = worldClocks,
        )
    }
}
