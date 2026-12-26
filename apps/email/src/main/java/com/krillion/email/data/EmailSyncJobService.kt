package com.krillion.email.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.krillion.email.MainActivity
import com.krillion.email.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * JobService periódico que consulta contas IMAP configuradas e notifica novos e-mails não lidos.
 */
class EmailSyncJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        serviceScope.launch {
            try {
                val repo = EmailRepository(applicationContext)
                val db = repo.database.value
                val knownIds = db.messages.mapTo(HashSet()) { it.id }
                var newUnreadCount = 0
                var lastSubject = ""

                db.accounts.forEach { account ->
                    val res = DirectMailClient.syncInbox(account, maxMessages = 15)
                    if (res.ok && res.messages.isNotEmpty()) {
                        val fresh = res.messages.filter { it.id !in knownIds }
                        if (fresh.isNotEmpty()) {
                            repo.addOrMergeMessages(fresh)
                            val unread = fresh.filter { !it.isRead }
                            newUnreadCount += unread.size
                            if (unread.isNotEmpty()) {
                                lastSubject = unread.first().subject
                            }
                            fresh.forEach { knownIds += it.id }
                        }
                    }
                }
                if (newUnreadCount > 0) {
                    postNewMailNotification(applicationContext, newUnreadCount, lastSubject)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        serviceScope.cancel()
        return true
    }

    private fun postNewMailNotification(context: Context, count: Int, lastSubject: String) {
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
                    context.getString(R.string.email_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIF_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(context.getString(R.string.email_notif_new_fmt, count))
            .setContentText(lastSubject.ifBlank { context.getString(R.string.app_name) })
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify(NOTIF_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "krillion_email_inbox"
        private const val NOTIF_ID = 7103
    }
}
