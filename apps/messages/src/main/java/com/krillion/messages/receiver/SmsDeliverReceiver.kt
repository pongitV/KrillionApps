package com.krillion.messages.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receptor obrigatório para apps padrão de SMS (Telephony.SMS_DELIVER).
 */
class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // O provedor de telefonia grava a mensagem quando o app detém ROLE_SMS
    }
}
