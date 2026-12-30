package com.krillion.phone.telecom

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.krillion.phone.R
import com.krillion.phone.data.PhoneRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Serviço Telecom obrigatório para exibir a tela própria de chamadas quando o app é `ROLE_DIALER`,
 * integrado ao gravador automático de ligações.
 */
class KrillionInCallService : InCallService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        KrillionCallManager.attachService(this)
        serviceScope.launch {
            KrillionCallManager.uiState.collectLatest { state ->
                if (state == null || state.state == Call.STATE_DISCONNECTED || state.state == Call.STATE_DISCONNECTING) {
                    if (KrillionCallRecorder.liveState.value.isRecording) {
                        KrillionCallRecorder.stopAndAutoSave(applicationContext)
                    }
                } else if (state.state == Call.STATE_ACTIVE && !KrillionCallRecorder.liveState.value.isRecording) {
                    maybeAutoStartRecording(state)
                }
            }
        }
    }

    override fun onDestroy() {
        if (KrillionCallRecorder.liveState.value.isRecording) {
            KrillionCallRecorder.stopAndAutoSave(applicationContext)
        }
        serviceScope.cancel()
        cancelNotification()
        KrillionCallManager.detachService(this)
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        KrillionCallManager.onCallAdded(call)
        launchInCallScreen()
        postOngoingNotification(call)
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        KrillionCallManager.onCallRemoved(call)
        if (KrillionCallManager.uiState.value == null) {
            if (KrillionCallRecorder.liveState.value.isRecording) {
                KrillionCallRecorder.stopAndAutoSave(applicationContext)
            }
            cancelNotification()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        KrillionCallManager.onAudioStateChanged(audioState)
    }

    private fun maybeAutoStartRecording(state: ActiveCallUiState) {
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasMic) return
        val repo = PhoneRepository.getInstance(applicationContext)
        repo.reloadFromDisk()
        if (repo.database.value.autoRecordCalls) {
            KrillionCallRecorder.startRecording(
                context = applicationContext,
                callerName = state.displayName,
                callerNumber = state.number,
            )
        }
    }

    private fun launchInCallScreen() {
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    private fun postOngoingNotification(call: Call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.call_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ),
            )
        }
        val pending = PendingIntent.getActivity(
            this,
            NOTIF_ID,
            Intent(this, InCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val label = call.details.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: call.details.handle?.schemeSpecificPart.orEmpty()
                .ifBlank { getString(R.string.app_name) }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle(label)
            .setContentText(getString(R.string.call_notification_active))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .build()

        nm.notify(NOTIF_ID, notification)
    }

    private fun cancelNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(NOTIF_ID)
    }

    companion object {
        private const val CHANNEL_ID = "krillion_phone_active_call"
        private const val NOTIF_ID = 4201
    }
}
