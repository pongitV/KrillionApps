package com.krillion.messages.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krillion.messages.R

/**
 * Receptor obrigatório para apps padrão de SMS/MMS (`WAP_PUSH_DELIVER`),
 * notificando o usuário quando um MMS chega em vez de descartá-lo silenciosamente.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        SmsDeliverReceiver.postSmsNotification(
            context = appContext,
            sender = appContext.getString(R.string.mms_incoming_title),
            body = appContext.getString(R.string.mms_incoming_body),
            otpCode = null,
        )
    }
}
