package com.krillion.clock.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Serializador JSON em Kotlin puro usando [KrillionJson] para alarmes, grupos, intervalos e relógios mundiais.
 */
object ClockJsonCodec {
    fun encode(db: ClockDatabase): String = buildString {
        append("{\"schemaVersion\":").append(db.schemaVersion)
        append(",\"use24HourFormat\":").append(db.use24HourFormat)
        append(",\"alarmScreenSolidBg\":").append(db.alarmScreenSolidBg)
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
            append(",\"groupId\":"); KrillionJson.appendNullableString(this, alarm.groupId)
            append(",\"requireMathChallenge\":").append(alarm.requireMathChallenge)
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
        append("],\"alarmGroups\":")
        KrillionFilterJson.appendFilterList(this, db.alarmGroups)
        append(",\"intervalPresets\":[")
        db.intervalPresets.forEachIndexed { idx, preset ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, preset.id)
            append(",\"name\":"); KrillionJson.appendQuoted(this, preset.name)
            append(",\"workSeconds\":").append(preset.workSeconds)
            append(",\"restSeconds\":").append(preset.restSeconds)
            append(",\"rounds\":").append(preset.rounds)
            append('}')
        }
        append("]}")
    }

    fun decode(rawJson: String): ClockDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return ClockDatabase()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1
        val use24HourFormat = root["use24HourFormat"] as? Boolean ?: true
        val alarmScreenSolidBg = root["alarmScreenSolidBg"] as? Boolean ?: false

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
                snoozeMinutes = ((obj["snoozeMinutes"] as? Number)?.toInt() ?: 10).coerceIn(1, 30),
                vibrate = obj["vibrate"] as? Boolean ?: true,
                groupId = (obj["groupId"] as? String)?.takeIf { it.isNotBlank() },
                requireMathChallenge = obj["requireMathChallenge"] as? Boolean ?: false,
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

        val alarmGroups = if (root.containsKey("alarmGroups")) {
            KrillionFilterJson.parseFilterList(root["alarmGroups"])
        } else {
            defaultAlarmGroups()
        }

        val intervalPresets = if (root.containsKey("intervalPresets")) {
            (root["intervalPresets"] as? List<*>)?.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val id = obj["id"] as? String ?: return@mapNotNull null
                val name = (obj["name"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
                IntervalPreset(
                    id = id,
                    name = name,
                    workSeconds = ((obj["workSeconds"] as? Number)?.toInt() ?: 60).coerceIn(5, 7200),
                    restSeconds = ((obj["restSeconds"] as? Number)?.toInt() ?: 15).coerceIn(0, 3600),
                    rounds = ((obj["rounds"] as? Number)?.toInt() ?: 4).coerceIn(1, 30),
                )
            } ?: emptyList()
        } else {
            defaultIntervalPresets()
        }

        return ClockDatabase(
            schemaVersion = schemaVersion,
            alarms = alarms,
            worldClocks = worldClocks,
            use24HourFormat = use24HourFormat,
            alarmScreenSolidBg = alarmScreenSolidBg,
            alarmGroups = alarmGroups,
            intervalPresets = intervalPresets,
        )
    }
}
