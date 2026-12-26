package com.krillion.music.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import com.krillion.music.MainActivity
import com.krillion.music.R
import com.krillion.music.data.AlbumArtLoader

/**
 * ForegroundService com MediaSession e notificação de mídia para reprodução em segundo plano,
 * tela de bloqueio e comandos Bluetooth/AVRCP.
 */
class MusicPlaybackService : Service() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        MusicPlaybackController.attachContext(this)
        ensureChannel()
        val session = MediaSession(this, "KrillionMusicSession").apply {
            setCallback(
                object : MediaSession.Callback() {
                    override fun onPlay() {
                        if (!MusicPlaybackController.isPlaying.value) {
                            MusicPlaybackController.togglePlayPause()
                        }
                    }

                    override fun onPause() {
                        MusicPlaybackController.pauseIfPlaying()
                    }

                    override fun onSkipToNext() {
                        MusicPlaybackController.onStepNext?.invoke()
                    }

                    override fun onSkipToPrevious() {
                        MusicPlaybackController.onStepPrevious?.invoke()
                    }

                    override fun onSeekTo(pos: Long) {
                        MusicPlaybackController.seekTo(pos)
                    }

                    override fun onStop() {
                        MusicPlaybackController.stopPlayback()
                        stopSelf()
                    }
                },
            )
            isActive = true
        }
        mediaSession = session
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> MusicPlaybackController.togglePlayPause()
            ACTION_NEXT -> MusicPlaybackController.onStepNext?.invoke()
            ACTION_PREV -> MusicPlaybackController.onStepPrevious?.invoke()
            ACTION_STOP -> {
                MusicPlaybackController.stopPlayback()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        updateNotificationAndSession()
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun updateNotificationAndSession() {
        val track = MusicPlaybackController.currentTrack.value
        if (track == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        val playing = MusicPlaybackController.isPlaying.value
        val posMs = MusicPlaybackController.positionMs.value
        val durMs = MusicPlaybackController.durationMs.value.takeIf { it > 0L } ?: track.durationMs
        val art = AlbumArtLoader.getCached(track.uriString)

        val session = mediaSession
        if (session != null) {
            val state = PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_SEEK_TO or
                        PlaybackState.ACTION_STOP,
                )
                .setState(
                    if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    posMs,
                    if (playing) 1f else 0f,
                )
                .build()
            session.setPlaybackState(state)

            val metaBuilder = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, durMs)
            if (art != null) {
                metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
            }
            session.setMetadata(metaBuilder.build())
        }

        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val prevIntent = serviceActionIntent(ACTION_PREV, 1)
        val toggleIntent = serviceActionIntent(ACTION_TOGGLE, 2)
        val nextIntent = serviceActionIntent(ACTION_NEXT, 3)

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(track.title)
            .setContentText("${track.artist} - ${track.album}")
            .setContentIntent(contentIntent)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_previous),
                    getString(R.string.cd_prev),
                    prevIntent,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(
                        this,
                        if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    ),
                    getString(if (playing) R.string.cd_pause else R.string.cd_play),
                    toggleIntent,
                ).build(),
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_next),
                    getString(R.string.cd_next),
                    nextIntent,
                ).build(),
            )

        if (art != null) {
            builder.setLargeIcon(art)
        }
        if (session != null) {
            builder.setStyle(
                Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2),
            )
        }

        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        runCatching { com.krillion.music.widget.MusicWidgetProvider.requestUpdate(this) }
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun ensureChannel() {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        val existing = mgr.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_playback),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
        }
        mgr.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "krillion_music_playback"
        const val NOTIFICATION_ID = 4102
        const val ACTION_UPDATE = "com.krillion.music.action.UPDATE"
        const val ACTION_TOGGLE = "com.krillion.music.action.TOGGLE"
        const val ACTION_NEXT = "com.krillion.music.action.NEXT"
        const val ACTION_PREV = "com.krillion.music.action.PREV"
        const val ACTION_STOP = "com.krillion.music.action.STOP"
    }
}
