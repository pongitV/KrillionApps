package com.krillion.calendar.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Serializador JSON puro usando [KrillionJson] para eventos e categorias do Krillion Calendar.
 */
object CalendarJsonCodec {
    fun encode(db: CalendarDatabase): String = buildString {
        append("{\"schemaVersion\":").append(db.schemaVersion)
        append(",\"events\":[")
        db.events.forEachIndexed { idx, event ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, event.id)
            append(",\"title\":"); KrillionJson.appendQuoted(this, event.title)
            append(",\"description\":"); KrillionJson.appendQuoted(this, event.description)
            append(",\"location\":"); KrillionJson.appendQuoted(this, event.location)
            append(",\"dateEpochDay\":").append(event.dateEpochDay)
            append(",\"startMinute\":").append(event.startMinute)
            append(",\"endMinute\":").append(event.endMinute)
            append(",\"allDay\":").append(event.allDay)
            append(",\"recurrence\":"); KrillionJson.appendQuoted(this, event.recurrence.name)
            if (event.customRecurrenceDays != 1) append(",\"customRecurrenceDays\":").append(event.customRecurrenceDays)
            append(",\"categoryId\":"); KrillionJson.appendQuoted(this, event.categoryId)
            append(",\"reminderMinutesBefore\":").append(event.reminderMinutesBefore ?: "null")
            append(",\"colorIndex\":").append(event.colorIndex)
            append(",\"timeZoneId\":"); KrillionJson.appendQuoted(this, event.timeZoneId)
            if (event.deviceEventId != null) append(",\"deviceEventId\":").append(event.deviceEventId)
            if (event.deviceCalendarId != null) append(",\"deviceCalendarId\":").append(event.deviceCalendarId)
            if (event.sourceAccountKey.isNotBlank()) {
                append(",\"sourceAccountKey\":"); KrillionJson.appendQuoted(this, event.sourceAccountKey)
            }
            append(",\"createdAt\":").append(event.createdAt)
            append('}')
        }
        append("],\"filters\":")
        KrillionFilterJson.appendFilterList(this, db.filters)
        append('}')
    }

    fun decode(rawJson: String): CalendarDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return CalendarDatabase()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1
        val events = (root["events"] as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            CalendarEvent(
                id = id,
                title = obj["title"] as? String ?: "",
                description = obj["description"] as? String ?: "",
                location = obj["location"] as? String ?: "",
                dateEpochDay = (obj["dateEpochDay"] as? Number)?.toLong() ?: return@mapNotNull null,
                startMinute = ((obj["startMinute"] as? Number)?.toInt() ?: (9 * 60)).coerceIn(0, 1439),
                endMinute = ((obj["endMinute"] as? Number)?.toInt() ?: (10 * 60)).coerceIn(0, 1439),
                allDay = obj["allDay"] as? Boolean ?: false,
                recurrence = runCatching {
                    EventRecurrence.valueOf(obj["recurrence"] as? String ?: EventRecurrence.NONE.name)
                }.getOrDefault(EventRecurrence.NONE),
                customRecurrenceDays = ((obj["customRecurrenceDays"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                categoryId = (obj["categoryId"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: "personal",
                reminderMinutesBefore = (obj["reminderMinutesBefore"] as? Number)?.toInt(),
                colorIndex = (obj["colorIndex"] as? Number)?.toInt() ?: 0,
                timeZoneId = obj["timeZoneId"] as? String ?: "",
                deviceEventId = (obj["deviceEventId"] as? Number)?.toLong(),
                deviceCalendarId = (obj["deviceCalendarId"] as? Number)?.toLong(),
                sourceAccountKey = obj["sourceAccountKey"] as? String ?: "",
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            )
        } ?: emptyList()

        val filters = if (root.containsKey("filters")) {
            KrillionFilterJson.parseFilterList(root["filters"])
        } else {
            defaultCalendarCategories()
        }

        return CalendarDatabase(
            schemaVersion = schemaVersion,
            events = events,
            filters = filters,
        )
    }
}
