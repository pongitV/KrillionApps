package com.krillion.messages.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receptor obrigatório para apps padrão de SMS/MMS (WAP_PUSH_DELIVER).
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Mantém conformidade estrutural com a especificação de app padrão de SMS do Android
    }
}
