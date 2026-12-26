package com.krillion.calendar.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.krillion.calendar.model.CalendarEvent
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Agendador local de lembretes para eventos do Krillion Calendar via `AlarmManager`.
 */
object CalendarReminderScheduler {
    const val ACTION_EVENT_REMINDER = "com.krillion.calendar.ACTION_EVENT_REMINDER"
    const val EXTRA_EVENT_ID = "event_id"
    const val EXTRA_EVENT_TITLE = "event_title"
    const val EXTRA_EVENT_LOCATION = "event_location"

    fun rescheduleAll(context: Context, events: List<CalendarEvent>) {
        val appContext = context.applicationContext
        val nowMs = System.currentTimeMillis()
        events.forEach { event ->
            val remindBefore = event.reminderMinutesBefore
            if (remindBefore == null) {
                cancelReminder(appContext, event.id)
                return@forEach
            }
            val zone = event.timeZoneId.takeIf { it.isNotBlank() }
                ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
                ?: ZoneId.systemDefault()
            val date = LocalDate.ofEpochDay(event.dateEpochDay)
            val startTime = if (event.allDay) LocalTime.of(9, 0) else {
                LocalTime.of((event.startMinute / 60).coerceIn(0, 23), (event.startMinute % 60).coerceIn(0, 59))
            }
            val triggerAt = date.atTime(startTime).atZone(zone).toInstant().toEpochMilli() - (remindBefore * 60_000L)
            if (triggerAt <= nowMs) {
                cancelReminder(appContext, event.id)
                return@forEach
            }
            scheduleReminder(appContext, event, triggerAt)
        }
    }

    private fun scheduleReminder(context: Context, event: CalendarEvent, triggerAtMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CalendarReminderReceiver::class.java).apply {
            action = ACTION_EVENT_REMINDER
            putExtra(EXTRA_EVENT_ID, event.id)
            putExtra(EXTRA_EVENT_TITLE, event.title)
            putExtra(EXTRA_EVENT_LOCATION, event.location)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            event.id.hashCode() and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }.onFailure {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending) }
        }
    }

    fun cancelReminder(context: Context, eventId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CalendarReminderReceiver::class.java).apply { action = ACTION_EVENT_REMINDER }
        val pending = PendingIntent.getBroadcast(
            context,
            eventId.hashCode() and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pending)
        pending.cancel()
    }
}
