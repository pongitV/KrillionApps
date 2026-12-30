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
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.MailAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * JobService periódico que consulta TODAS as contas IMAP configuradas, aplica anti-spam local
 * e posta notificações agrupadas por conta com deep-link direto para a caixa de entrada correspondente.
 */
class EmailSyncJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        serviceScope.launch {
            try {
                val repo = EmailRepository(applicationContext)
                val db = repo.database.value
                var notifiedAccounts = 0
                var totalUnread = 0

                db.accounts.forEach { account ->
                    val res = DirectMailClient.syncInbox(account, maxMessages = 15)
                    if (res.ok) {
                        repo.updateAccountLastSynced(account.id, System.currentTimeMillis())
                        if (res.messages.isNotEmpty()) {
                            val freshNonSpam = repo.addOrMergeMessagesWithSpamFilter(res.messages)
                            val unread = freshNonSpam.filter { !it.isRead }
                            if (account.notificationsEnabled && unread.isNotEmpty()) {
                                postAccountNotification(applicationContext, account, unread)
                                notifiedAccounts++
                                totalUnread += unread.size
                            }
                        }
                    }
                }
                if (notifiedAccounts >= 2 && totalUnread > 0) {
                    postGroupSummaryNotification(applicationContext, totalUnread, notifiedAccounts)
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

    private fun ensureChannel(context: Context): NotificationManager? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return null
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.email_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        return nm
    }

    private fun postAccountNotification(
        context: Context,
        account: MailAccount,
        unread: List<EmailMessage>,
    ) {
        val nm = ensureChannel(context) ?: return
        val notifId = BASE_ACCOUNT_NOTIF_ID + (account.id.hashCode() and 0x7FFF)
        val accountLabel = account.displayName.ifBlank { account.emailAddress }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_ACCOUNT_ID, account.id)
            if (unread.size == 1) {
                putExtra(MainActivity.EXTRA_MESSAGE_ID, unread.first().id)
            }
        }
        val pending = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val style = NotificationCompat.InboxStyle().setBigContentTitle(accountLabel)
        unread.take(5).forEach { msg ->
            style.addLine(msg.subject)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(accountLabel)
            .setContentText(context.getString(R.string.email_notif_new_fmt, unread.size))
            .setStyle(style)
            .setGroup(GROUP_KEY)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify(notifId, notification)
    }

    private fun postGroupSummaryNotification(
        context: Context,
        totalUnread: Int,
        accountCount: Int,
    ) {
        val nm = ensureChannel(context) ?: return
        val pending = PendingIntent.getActivity(
            context,
            NOTIF_SUMMARY_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val summary = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(context.getString(R.string.email_notif_new_fmt, totalUnread))
            .setContentText(context.getString(R.string.email_notif_summary_accounts_fmt, accountCount))
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        nm.notify(NOTIF_SUMMARY_ID, summary)
    }

    companion object {
        private const val CHANNEL_ID = "krillion_email_inbox"
        private const val GROUP_KEY = "krillion_email_accounts"
        private const val NOTIF_SUMMARY_ID = 7103
        private const val BASE_ACCOUNT_NOTIF_ID = 7200
    }
}
