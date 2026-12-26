package com.krillion.tasks.alarm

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
import com.krillion.tasks.MainActivity
import com.krillion.tasks.R
import com.krillion.tasks.data.TasksRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receptor de lembretes de tarefas com ação direta "Concluir" na barra de notificações.
 */
class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val taskId = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_ID).orEmpty()
        val taskTitle = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_TITLE).orEmpty()

        when (intent.action) {
            TaskReminderScheduler.ACTION_MARK_DONE -> {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(taskId.hashCode() and 0x7FFFFFFF)
                if (taskId.isNotBlank()) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val repo = TasksRepository(appContext)
                            val target = repo.database.value.tasks.firstOrNull { it.id == taskId }
                            if (target != null && !target.completed) {
                                repo.toggleTaskCompleted(taskId)
                            }
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            TaskReminderScheduler.ACTION_TASK_REMINDER -> {
                postNotification(appContext, taskId, taskTitle)
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = TasksRepository(appContext)
                        TaskReminderScheduler.rescheduleAll(appContext, repo.database.value.tasks)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    private fun postNotification(context: Context, taskId: String, title: String) {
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
                    context.getString(R.string.tasks_reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }
        val notifId = taskId.hashCode() and 0x7FFFFFFF
        val openPending = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val donePending = PendingIntent.getBroadcast(
            context,
            notifId + 1,
            Intent(context, TaskReminderReceiver::class.java).apply {
                action = TaskReminderScheduler.ACTION_MARK_DONE
                putExtra(TaskReminderScheduler.EXTRA_TASK_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
            .setContentText(context.getString(R.string.tasks_reminder_body))
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.tasks_action_mark_done), donePending)
            .build()
        nm.notify(notifId, notification)
    }

    companion object {
        private const val CHANNEL_ID = "krillion_tasks_reminders"
    }
}
