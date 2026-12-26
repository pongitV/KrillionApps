package com.krillion.messages.receiver

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.krillion.messages.MainActivity
import com.krillion.messages.R
import com.krillion.messages.data.MessagesRepository
import com.krillion.messages.model.OtpAndSpamEngine

/**
 * Receptor obrigatório para apps padrão de SMS (`Telephony.SMS_DELIVER`):
 * grava o SMS recebido na caixa do sistema, aplica filtro anti-spam local e dispara notificação.
 */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val appContext = context.applicationContext
        val parts = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull() ?: return
        if (parts.isEmpty()) return

        val grouped = LinkedHashMap<String, StringBuilder>()
        var timestamp = System.currentTimeMillis()
        for (msg in parts) {
            val sender = msg.displayOriginatingAddress ?: msg.originatingAddress ?: continue
            grouped.getOrPut(sender) { StringBuilder() }.append(msg.displayMessageBody ?: msg.messageBody.orEmpty())
            if (msg.timestampMillis > 0L) timestamp = msg.timestampMillis
        }

        val repo = MessagesRepository(appContext)
        val db = repo.database.value

        grouped.forEach { (sender, bodyBuilder) ->
            val body = bodyBuilder.toString()
            val isSpam = OtpAndSpamEngine.matchesSpam(sender, body, db.spamRules) != null
            val otpCode = OtpAndSpamEngine.extractOtpCode(body)

            runCatching {
                val values = ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, sender)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, timestamp)
                    put(Telephony.Sms.READ, if (isSpam) 1 else 0)
                    put(Telephony.Sms.SEEN, if (isSpam) 1 else 0)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                }
                appContext.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
            }

            if (!isSpam) {
                postSmsNotification(appContext, sender, body, otpCode)
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "krillion_sms_inbox"

        fun ensureChannel(context: Context, nm: NotificationManager) {
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.sms_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }

        fun postSmsNotification(context: Context, sender: String, body: String, otpCode: String?) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            ensureChannel(context, nm)

            val notifId = sender.hashCode() and 0x7FFFFFFF
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_THREAD_ADDRESS, sender)
            }
            val pending = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val title = if (!otpCode.isNullOrBlank()) {
                "$sender (${context.getString(R.string.otp_detected_result, otpCode)})"
            } else {
                sender
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            nm.notify(notifId, notification)
        }
    }
}
