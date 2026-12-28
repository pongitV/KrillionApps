package com.krillion.clock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.krillion.clock.MainActivity
import com.krillion.clock.model.AlarmItem
import com.krillion.clock.model.ClockEngine
import java.time.ZonedDateTime

/**
 * Agendador local de alarmes via [AlarmManager] sem qualquer dependência de rede ou serviço em nuvem.
 */
object AlarmScheduler {
    const val ACTION_TRIGGER_ALARM = "com.krillion.clock.ACTION_TRIGGER_ALARM"
    const val ACTION_DISMISS_ALARM = "com.krillion.clock.ACTION_DISMISS_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.krillion.clock.ACTION_SNOOZE_ALARM"

    const val EXTRA_ALARM_ID = "alarm_id"
    const val EXTRA_ALARM_LABEL = "alarm_label"
    const val EXTRA_ALARM_VIBRATE = "alarm_vibrate"
    const val EXTRA_IS_REPEATING = "is_repeating"
    const val EXTRA_ALARM_HOUR = "alarm_hour"

    /**
     * Reagenda todos os alarmes ativos e cancela os desativados no sistema operacional.
     */
    fun rescheduleAll(
        context: Context,
        alarms: List<AlarmItem>,
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        val appContext = context.applicationContext
        alarms.forEach { alarm ->
            if (alarm.enabled) {
                scheduleAlarm(appContext, alarm, now)
            } else {
                cancelAlarm(appContext, alarm.id)
            }
        }
    }

    /**
     * Agenda o próximo disparo exato do alarme usando `setAlarmClock` com fallback seguro.
     */
    fun scheduleAlarm(
        context: Context,
        alarm: AlarmItem,
        now: ZonedDateTime = ZonedDateTime.now(),
    ) {
        if (!alarm.enabled) {
            cancelAlarm(context, alarm.id)
            return
        }
        val next = ClockEngine.computeNextAlarmTrigger(alarm, now) ?: return
        val triggerAtMillis = next.toInstant().toEpochMilli()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val pending = buildTriggerPendingIntent(
            context = context,
            alarmId = alarm.id,
            label = alarm.label,
            vibrate = alarm.vibrate,
            isRepeating = alarm.repeatDays.isNotEmpty(),
            alarmHour = alarm.hour,
        )
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        runCatching {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pending)
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    /**
     * Agenda soneca local para daqui a [snoozeMinutes] minutos.
     */
    fun scheduleSnooze(
        context: Context,
        alarmId: String,
        label: String,
        snoozeMinutes: Int,
        vibrate: Boolean,
        alarmHour: Int = -1,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = System.currentTimeMillis() + (snoozeMinutes.coerceIn(1, 30) * 60_000L)
        val pending = buildTriggerPendingIntent(
            context = context,
            alarmId = alarmId,
            label = label,
            vibrate = vibrate,
            isRepeating = false,
            alarmHour = alarmHour,
        )
        val showIntent = PendingIntent.getActivity(
            context,
            alarmId.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent), pending)
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    fun cancelAlarm(context: Context, alarmId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarmId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun requestCodeFor(alarmId: String): Int = alarmId.hashCode() and 0x7FFFFFFF

    private fun buildTriggerPendingIntent(
        context: Context,
        alarmId: String,
        label: String,
        vibrate: Boolean,
        isRepeating: Boolean,
        alarmHour: Int = -1,
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(EXTRA_IS_REPEATING, isRepeating)
            putExtra(EXTRA_ALARM_HOUR, alarmHour)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
