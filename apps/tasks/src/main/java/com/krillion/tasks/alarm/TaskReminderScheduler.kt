package com.krillion.tasks.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.krillion.tasks.model.TaskItem
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Agendador local de lembretes diários às 09:00 para tarefas pendentes com data definida.
 */
object TaskReminderScheduler {
    const val ACTION_TASK_REMINDER = "com.krillion.tasks.ACTION_TASK_REMINDER"
    const val ACTION_MARK_DONE = "com.krillion.tasks.ACTION_MARK_DONE"
    const val EXTRA_TASK_ID = "task_id"
    const val EXTRA_TASK_TITLE = "task_title"

    fun rescheduleAll(context: Context, tasks: List<TaskItem>) {
        val appContext = context.applicationContext
        val nowMs = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        tasks.forEach { task ->
            val due = task.dueDateEpochDay
            if (task.completed || due == null) {
                cancelReminder(appContext, task.id)
                return@forEach
            }
            val triggerAt = LocalDate.ofEpochDay(due)
                .atTime(LocalTime.of(9, 0))
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            if (triggerAt <= nowMs) {
                cancelReminder(appContext, task.id)
                return@forEach
            }
            scheduleReminder(appContext, task, triggerAt)
        }
    }

    private fun scheduleReminder(context: Context, task: TaskItem, triggerAtMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = ACTION_TASK_REMINDER
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_TASK_TITLE, task.title)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            task.id.hashCode() and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }.onFailure {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending) }
        }
    }

    fun cancelReminder(context: Context, taskId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java).apply { action = ACTION_TASK_REMINDER }
        val pending = PendingIntent.getBroadcast(
            context,
            taskId.hashCode() and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pending)
        pending.cancel()
    }
}
