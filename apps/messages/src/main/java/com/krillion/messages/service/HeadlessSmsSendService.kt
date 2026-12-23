package com.krillion.messages.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Serviço obrigatório para resposta rápida via SMS em apps padrão (ACTION_RESPOND_VIA_MESSAGE).
 */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
