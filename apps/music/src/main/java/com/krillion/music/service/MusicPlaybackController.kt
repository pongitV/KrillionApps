package com.krillion.music.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.core.content.ContextCompat
import com.krillion.music.data.AudioPipelineInfo
import com.krillion.music.data.KrillionAudioPlayer
import com.krillion.music.dsp.DspConfig
import com.krillion.music.model.AudioTrackItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Controlador singleton de reprodução compartilhado entre a UI e o MusicPlaybackService.
 * Gerencia AudioFocus, desconexão de fone (ACTION_AUDIO_BECOMING_NOISY) e estado global de reprodução.
 */
object MusicPlaybackController {
    val player: KrillionAudioPlayer = KrillionAudioPlayer()

    private val _currentTrack = MutableStateFlow<AudioTrackItem?>(null)
    val currentTrack: StateFlow<AudioTrackItem?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    val pipelineInfo: StateFlow<AudioPipelineInfo?> = player.pipelineInfo

    var onStepNext: (() -> Unit)? = null
    var onStepPrevious: (() -> Unit)? = null

    private var appContext: Context? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var noisyReceiverRegistered = false
    private var hasAudioFocus = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK,
            -> {
                hasAudioFocus = false
                if (_isPlaying.value) {
                    togglePlayPause()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
            }
        }
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY && _isPlaying.value) {
                togglePlayPause()
            }
        }
    }

    fun attachContext(context: Context) {
        if (appContext == null) {
            val ctx = context.applicationContext
            appContext = ctx
            audioManager = ctx.getSystemService(AudioManager::class.java)
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
        }
        registerNoisyReceiver()
    }

    fun play(
        context: Context,
        track: AudioTrackItem,
        startPositionMs: Long,
        speed: Float,
        hiResEnabled: Boolean,
        bitPerfectUsbDac: Boolean,
        dspConfig: DspConfig,
        eqEnabled: Boolean,
        bandsMb: List<Int>,
        bassStrength: Int,
        nextUriProvider: () -> String? = { null },
        onGaplessAdvance: (String) -> AudioTrackItem? = { null },
        onCompletion: () -> Unit,
    ) {
        attachContext(context)
        requestAudioFocus()
        _currentTrack.value = track
        _positionMs.value = startPositionMs
        _durationMs.value = track.durationMs
        _isPlaying.value = true

        player.play(
            context = context.applicationContext,
            uriString = track.uriString,
            mimeType = track.mimeType,
            startPositionMs = startPositionMs,
            speed = speed,
            hiResEnabled = hiResEnabled,
            bitPerfectUsbDac = bitPerfectUsbDac,
            dspConfig = dspConfig,
            eqEnabled = eqEnabled,
            bandsMb = bandsMb,
            bassStrength = bassStrength,
            nextUriProvider = nextUriProvider,
            onGaplessAdvance = { nextUri ->
                val resolved = onGaplessAdvance(nextUri)
                if (resolved != null) {
                    _currentTrack.value = resolved
                    _positionMs.value = 0L
                    _durationMs.value = resolved.durationMs
                    notifyServiceUpdate()
                }
            },
            onCompletion = { onCompletion() },
            onError = {
                _isPlaying.value = false
                notifyServiceUpdate()
            },
        )
        startOrUpdateService()
    }

    fun togglePlayPause(): Boolean {
        if (_currentTrack.value == null) return false
        val willPlay = !_isPlaying.value
        if (willPlay) requestAudioFocus()
        val nowPlaying = player.togglePlayPause()
        _isPlaying.value = nowPlaying
        _positionMs.value = player.currentPositionMs()
        _durationMs.value = player.durationMs().takeIf { it > 0L } ?: _currentTrack.value?.durationMs ?: 0L
        notifyServiceUpdate()
        return nowPlaying
    }

    fun pauseIfPlaying() {
        if (_isPlaying.value) {
            togglePlayPause()
        }
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms)
        _positionMs.value = ms.coerceAtLeast(0L)
        notifyServiceUpdate()
    }

    fun syncPlaybackMetrics() {
        _positionMs.value = player.currentPositionMs()
        val dur = player.durationMs()
        if (dur > 0L) _durationMs.value = dur
    }

    fun updateCurrentTrackMetadata(track: AudioTrackItem) {
        if (_currentTrack.value?.uriString == track.uriString) {
            _currentTrack.value = track
            notifyServiceUpdate()
        }
    }

    fun stopPlayback() {
        _isPlaying.value = false
        _positionMs.value = 0L
        abandonAudioFocus()
        player.stop()
        _currentTrack.value = null
        appContext?.let { ctx ->
            runCatching {
                ctx.stopService(Intent(ctx, MusicPlaybackService::class.java))
            }
        }
    }

    private fun startOrUpdateService() {
        val ctx = appContext ?: return
        runCatching {
            val intent = Intent(ctx, MusicPlaybackService::class.java).apply {
                action = MusicPlaybackService.ACTION_UPDATE
            }
            ContextCompat.startForegroundService(ctx, intent)
        }
    }

    private fun notifyServiceUpdate() {
        val ctx = appContext ?: return
        if (_currentTrack.value == null) return
        runCatching {
            val intent = Intent(ctx, MusicPlaybackService::class.java).apply {
                action = MusicPlaybackService.ACTION_UPDATE
            }
            ctx.startService(intent)
        }
    }

    private fun requestAudioFocus() {
        val mgr = audioManager ?: return
        val req = focusRequest ?: return
        val res = runCatching { mgr.requestAudioFocus(req) }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        val mgr = audioManager ?: return
        val req = focusRequest ?: return
        if (hasAudioFocus) {
            runCatching { mgr.abandonAudioFocusRequest(req) }
            hasAudioFocus = false
        }
    }

    private fun registerNoisyReceiver() {
        val ctx = appContext ?: return
        if (noisyReceiverRegistered) return
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                ctx,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            noisyReceiverRegistered = true
        }
    }
}
