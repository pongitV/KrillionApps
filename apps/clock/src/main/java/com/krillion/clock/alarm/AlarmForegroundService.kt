package com.krillion.clock.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.krillion.clock.MainActivity
import com.krillion.clock.R

/**
 * Foreground service ensuring alarms reliably wake the screen, launch full-screen UI,
 * play looping alarm audio, and vibrate even from background/doze.
 */
class AlarmForegroundService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action.orEmpty()
        if (action == ACTION_STOP) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID).orEmpty()
        val label = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
        val vibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, true) ?: true
        val alarmHour = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, -1) ?: -1

        acquireWakeLock()
        val notification = buildAlarmNotification(alarmId, label, vibrate, alarmHour)
        val notifId = AlarmScheduler.requestCodeFor(alarmId.ifBlank { "krillion_alarm" })

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(notifId, notification)
        }

        startLoopingSoundAndVibration(vibrate)

        // Immediately bring full-screen AlarmRingActivity forward
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, alarmHour)
        }
        runCatching { startActivity(fullScreenIntent) }

        return START_STICKY
    }

    override fun onDestroy() {
        stopMediaAndVibration()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun buildAlarmNotification(
        alarmId: String,
        label: String,
        vibrate: Boolean,
        alarmHour: Int,
    ): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureSilentHighChannel(nm)

        val notificationId = AlarmScheduler.requestCodeFor(alarmId.ifBlank { "krillion_alarm" })
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, alarmHour)
        }
        val fullScreenPending = PendingIntent.getActivity(
            this,
            notificationId + 3,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val openPending = PendingIntent.getActivity(
            this,
            notificationId,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissPending = PendingIntent.getBroadcast(
            this,
            notificationId + 1,
            Intent(this, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_DISMISS_ALARM
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snoozePending = PendingIntent.getBroadcast(
            this,
            notificationId + 2,
            Intent(this, AlarmReceiver::class.java).apply {
                action = AlarmScheduler.ACTION_SNOOZE_ALARM
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
                putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, alarmHour)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = label.ifBlank { getString(R.string.alarm_notification_title) }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(getString(R.string.alarm_notification_body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, getString(R.string.btn_dismiss_alarm), dismissPending)
            .addAction(0, getString(R.string.btn_snooze_10m), snoozePending)
            .build()
    }

    private fun ensureSilentHighChannel(nm: NotificationManager) {
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        nm.createNotificationChannel(channel)
    }

    private fun startLoopingSoundAndVibration(vibrateEnabled: Boolean) {
        stopMediaAndVibration()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs)
                .build()
            focusRequest = req
            runCatching { audioManager?.requestAudioFocus(req) }
        }

        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val played = runCatching {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(this@AlarmForegroundService, uri)
                isLooping = true
                prepare()
                start()
            }
            true
        }.getOrDefault(false)

        if (!played) {
            runCatching {
                fallbackRingtone = RingtoneManager.getRingtone(this, uri)?.apply {
                    audioAttributes = attrs
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        isLooping = true
                    }
                    play()
                }
            }
        }

        if (vibrateEnabled) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator = vib
                vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 550L, 350L), 0))
            }
        }
    }

    private fun stopMediaAndVibration() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { req -> runCatching { audioManager?.abandonAudioFocusRequest(req) } }
        }
        focusRequest = null
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return@runCatching
            if (wakeLock?.isHeld != true) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "KrillionClock:AlarmWakeLock",
                ).apply {
                    acquire(15 * 60 * 1000L)
                }
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopAlarmAndSelf() {
        stopMediaAndVibration()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "krillion_clock_alarms_v2"
        const val ACTION_START = "com.krillion.clock.ACTION_SERVICE_START"
        const val ACTION_STOP = "com.krillion.clock.ACTION_SERVICE_STOP"

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AlarmForegroundService::class.java))
            }
        }
    }
}
