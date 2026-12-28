package com.krillion.clock.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.krillion.clock.MainActivity
import com.krillion.clock.R
import com.krillion.clock.data.ClockRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receptor de alarmes locais, soneca, dispensa e reagendamento após reinicialização do aparelho.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val action = intent.action.orEmpty()
        val alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID).orEmpty()
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
        val vibrate = intent.getBooleanExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, true)
        val isRepeating = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_REPEATING, false)
        val alarmHour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, -1)

        when (action) {
            AlarmScheduler.ACTION_DISMISS_ALARM -> {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(AlarmScheduler.requestCodeFor(alarmId.ifBlank { "krillion_alarm" }))
                AlarmForegroundService.stop(appContext)
                appContext.sendBroadcast(Intent(ACTION_STOP_RINGING).setPackage(appContext.packageName))
            }

            AlarmScheduler.ACTION_SNOOZE_ALARM -> {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(AlarmScheduler.requestCodeFor(alarmId.ifBlank { "krillion_alarm" }))
                AlarmForegroundService.stop(appContext)
                appContext.sendBroadcast(Intent(ACTION_STOP_RINGING).setPackage(appContext.packageName))
                if (alarmId.isNotBlank()) {
                    AlarmScheduler.scheduleSnooze(appContext, alarmId, label, 10, vibrate, alarmHour)
                }
            }

            AlarmScheduler.ACTION_TRIGGER_ALARM -> {
                val svcIntent = Intent(appContext, AlarmForegroundService::class.java).apply {
                    this.action = AlarmForegroundService.ACTION_START
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                    putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
                    putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, alarmHour)
                }
                runCatching {
                    ContextCompat.startForegroundService(appContext, svcIntent)
                }.onFailure {
                    postAlarmNotification(appContext, alarmId, label, vibrate)
                }
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = ClockRepository(appContext)
                        if (alarmId.isNotBlank() && !isRepeating) {
                            repo.disableAlarm(alarmId)
                        }
                        AlarmScheduler.rescheduleAll(appContext, repo.database.value.alarms)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = ClockRepository(appContext)
                        AlarmScheduler.rescheduleAll(appContext, repo.database.value.alarms)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun postAlarmNotification(
        context: Context,
        alarmId: String,
        label: String,
        vibrate: Boolean,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(context, nm)

        val notificationId = AlarmScheduler.requestCodeFor(alarmId)
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissPending = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_DISMISS_ALARM
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozePending = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_SNOOZE_ALARM
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val fullScreenPending = PendingIntent.getActivity(
            context,
            notificationId + 3,
            Intent(context, AlarmRingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = label.ifBlank { context.getString(R.string.alarm_notification_title) }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.alarm_notification_body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, context.getString(R.string.btn_dismiss_alarm), dismissPending)
            .addAction(0, context.getString(R.string.btn_snooze_10m), snoozePending)

        if (vibrate) {
            builder.setVibrate(longArrayOf(0L, 450L, 250L, 450L))
        }

        nm.notify(notificationId, builder.build())
    }

    private fun ensureChannel(context: Context, nm: NotificationManager) {
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            enableVibration(true)
            setSound(soundUri, audioAttributes)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "krillion_clock_alarms"
        const val ACTION_STOP_RINGING = "com.krillion.clock.ACTION_STOP_RINGING"
    }
}
