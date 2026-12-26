package com.krillion.calendar.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.krillion.calendar.MainActivity
import com.krillion.calendar.R
import com.krillion.calendar.data.CalendarRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receptor de lembretes de eventos e reagendamento após reboot do sistema.
 */
class CalendarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            CalendarReminderScheduler.ACTION_EVENT_REMINDER -> {
                val id = intent.getStringExtra(CalendarReminderScheduler.EXTRA_EVENT_ID).orEmpty()
                val title = intent.getStringExtra(CalendarReminderScheduler.EXTRA_EVENT_TITLE).orEmpty()
                val location = intent.getStringExtra(CalendarReminderScheduler.EXTRA_EVENT_LOCATION).orEmpty()
                postNotification(appContext, id, title, location)
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = CalendarRepository(appContext)
                        CalendarReminderScheduler.rescheduleAll(appContext, repo.database.value.events)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun postNotification(context: Context, eventId: String, title: String, location: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.cal_reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }
        val notifId = eventId.hashCode() and 0x7FFFFFFF
        val pending = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
            .setContentText(location.ifBlank { context.getString(R.string.cal_reminder_body) })
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify(notifId, notification)
    }

    companion object {
        private const val CHANNEL_ID = "krillion_calendar_reminders"
    }
}
