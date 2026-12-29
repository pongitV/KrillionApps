package com.krillion.music.data

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.krillion.music.dsp.DspConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * Reprodutor local híbrido:
 * - Motor Hi-Res Float32 (MediaCodec + AudioTrack + DSP biquad 10 bandas + USB DAC bit-perfect) quando velocidade = 1.0x.
 * - Fallback transparente para MediaPlayer + Equalizer/BassBoost nativos quando velocidade != 1.0x ou Hi-Res desativado.
 */
class KrillionAudioPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hiResEngine = HiResPcmEngine()
    private val playGeneration = AtomicLong(0L)

    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    private val _pipelineInfo = MutableStateFlow<AudioPipelineInfo?>(null)
    val pipelineInfo: StateFlow<AudioPipelineInfo?> = _pipelineInfo.asStateFlow()

    private var usingHiRes: Boolean = false
    private var lastContext: Context? = null
    private var lastMimeType: String = "audio/*"
    private var lastSpeed: Float = 1f
    private var lastHiResEnabled: Boolean = true
    private var lastBitPerfectUsbDac: Boolean = false
    private var lastDspConfig: DspConfig = DspConfig()
    private var lastBandsMb: List<Int> = listOf(0, 0, 0, 0, 0)
    private var lastBassStrength: Int = 0
    private var lastOnCompletion: () -> Unit = {}
    private var lastOnError: () -> Unit = {}

    var currentUri: String? = null
        private set

    fun play(
        context: Context,
        uriString: String,
        mimeType: String = "audio/*",
        startPositionMs: Long = 0L,
        speed: Float = 1f,
        hiResEnabled: Boolean = true,
        bitPerfectUsbDac: Boolean = false,
        dspConfig: DspConfig = DspConfig(),
        eqEnabled: Boolean = false,
        bandsMb: List<Int> = listOf(0, 0, 0, 0, 0),
        bassStrength: Int = 0,
        nextUriProvider: () -> String? = { null },
        onGaplessAdvance: (String) -> Unit = {},
        onCompletion: () -> Unit,
        onError: () -> Unit = {},
    ) {
        val gen = playGeneration.incrementAndGet()
        stopActiveEngines()
        lastContext = context.applicationContext
        currentUri = uriString
        lastMimeType = mimeType
        lastSpeed = speed
        lastHiResEnabled = hiResEnabled
        lastBitPerfectUsbDac = bitPerfectUsbDac
        lastDspConfig = dspConfig
        lastBandsMb = bandsMb
        lastBassStrength = bassStrength
        lastOnCompletion = onCompletion
        lastOnError = onError

        val canUseHiRes = hiResEnabled && abs(speed - 1.0f) < 0.01f
        if (canUseHiRes) {
            usingHiRes = true
            hiResEngine.start(
                context = context,
                uriString = uriString,
                startPositionMs = startPositionMs,
                bitPerfectRequested = bitPerfectUsbDac,
                initialDspConfig = dspConfig,
                nextUriProvider = nextUriProvider,
                onGaplessAdvance = { nextUri ->
                    mainHandler.post {
                        if (playGeneration.get() != gen) return@post
                        currentUri = nextUri
                        onGaplessAdvance(nextUri)
                    }
                },
                onPipelineInfo = { info ->
                    if (playGeneration.get() == gen) {
                        _pipelineInfo.value = info
                    }
                },
                onCompletion = {
                    mainHandler.post {
                        if (playGeneration.get() == gen) onCompletion()
                    }
                },
                onError = {
                    mainHandler.post {
                        if (playGeneration.get() == gen && currentUri == uriString && usingHiRes) {
                            playWithMediaPlayer(
                                gen = gen,
                                context = context,
                                uriString = uriString,
                                mimeType = mimeType,
                                startPositionMs = hiResEngine.currentPositionMs().takeIf { it > 0L } ?: startPositionMs,
                                speed = speed,
                                eqEnabled = eqEnabled,
                                bandsMb = bandsMb,
                                bassStrength = bassStrength,
                                onCompletion = onCompletion,
                                onError = onError,
                            )
                        }
                    }
                },
            )
        } else {
            playWithMediaPlayer(
                gen = gen,
                context = context,
                uriString = uriString,
                mimeType = mimeType,
                startPositionMs = startPositionMs,
                speed = speed,
                eqEnabled = eqEnabled,
                bandsMb = bandsMb,
                bassStrength = bassStrength,
                onCompletion = onCompletion,
                onError = onError,
            )
        }
    }

    private fun playWithMediaPlayer(
        gen: Long,
        context: Context,
        uriString: String,
        mimeType: String,
        startPositionMs: Long,
        speed: Float,
        eqEnabled: Boolean,
        bandsMb: List<Int>,
        bassStrength: Int,
        onCompletion: () -> Unit,
        onError: () -> Unit,
    ) {
        if (playGeneration.get() != gen) return
        usingHiRes = false
        releaseMediaPlayer()
        val mp = MediaPlayer()
        mediaPlayer = mp
        _pipelineInfo.value = AudioPipelineInfo(
            engineLabel = "MediaPlayer",
            mimeType = mimeType,
            sampleRateHz = 48_000,
            channelCount = 2,
            bitDepth = 16,
            bitPerfectActive = false,
            replayGainDb = null,
        )
        runCatching {
            mp.setDataSource(context, Uri.parse(uriString))
            mp.setOnPreparedListener { ready ->
                if (playGeneration.get() != gen || mediaPlayer !== ready) {
                    runCatching { ready.release() }
                    return@setOnPreparedListener
                }
                if (startPositionMs > 0L && startPositionMs < ready.duration) {
                    ready.seekTo(startPositionMs.toInt())
                }
                ready.start()
                if (abs(speed - 1.0f) >= 0.01f) {
                    applyMediaPlayerSpeed(speed)
                }
                attachEffects(ready.audioSessionId, eqEnabled, bandsMb, bassStrength)
            }
            mp.setOnCompletionListener {
                if (playGeneration.get() == gen) onCompletion()
            }
            mp.setOnErrorListener { _, _, _ ->
                if (playGeneration.get() == gen) onError()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            if (playGeneration.get() == gen) onError()
        }
    }

    fun isPlaying(): Boolean = if (usingHiRes) {
        hiResEngine.isPlaying()
    } else {
        runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
    }

    fun currentPositionMs(): Long = if (usingHiRes) {
        hiResEngine.currentPositionMs()
    } else {
        runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
    }

    fun durationMs(): Long = if (usingHiRes) {
        hiResEngine.durationMs()
    } else {
        runCatching { mediaPlayer?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L }.getOrDefault(0L)
    }

    fun togglePlayPause(): Boolean = if (usingHiRes) {
        hiResEngine.togglePlayPause()
    } else {
        val mp = mediaPlayer ?: return false
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                false
            } else {
                mp.start()
                true
            }
        }.getOrDefault(false)
    }

    fun seekTo(ms: Long) {
        if (usingHiRes) {
            hiResEngine.seekTo(ms)
        } else {
            runCatching { mediaPlayer?.seekTo(ms.coerceAtLeast(0L).toInt()) }
        }
    }

    fun applySpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        val prevSpeed = lastSpeed
        lastSpeed = clamped
        val uri = currentUri
        val ctx = lastContext
        if (uri != null && ctx != null) {
            val needHiRes = lastHiResEnabled && abs(clamped - 1.0f) < 0.01f
            if (needHiRes != usingHiRes && abs(clamped - prevSpeed) > 0.01f) {
                val pos = currentPositionMs()
                play(
                    context = ctx,
                    uriString = uri,
                    mimeType = lastMimeType,
                    startPositionMs = pos,
                    speed = clamped,
                    hiResEnabled = lastHiResEnabled,
                    bitPerfectUsbDac = lastBitPerfectUsbDac,
                    dspConfig = lastDspConfig,
                    eqEnabled = lastDspConfig.eqEnabled,
                    bandsMb = lastBandsMb,
                    bassStrength = lastBassStrength,
                    onCompletion = lastOnCompletion,
                    onError = lastOnError,
                )
                return
            }
        }
        if (!usingHiRes) {
            applyMediaPlayerSpeed(clamped)
        }
    }

    fun updateDspConfig(config: DspConfig) {
        lastDspConfig = config
        hiResEngine.updateDspConfig(config)
    }

    fun updateEffects(eqEnabled: Boolean, bandsMb: List<Int>, bassStrength: Int) {
        lastBandsMb = bandsMb
        lastBassStrength = bassStrength
        runCatching {
            equalizer?.enabled = eqEnabled
            val numBands = equalizer?.numberOfBands?.toInt() ?: 0
            for (b in 0 until minOf(numBands, bandsMb.size)) {
                val range = equalizer?.bandLevelRange
                val minLv = range?.getOrNull(0)?.toInt() ?: -1500
                val maxLv = range?.getOrNull(1)?.toInt() ?: 1500
                val target = bandsMb[b].coerceIn(minLv, maxLv).toShort()
                equalizer?.setBandLevel(b.toShort(), target)
            }
        }
        runCatching {
            bassBoost?.enabled = eqEnabled && bassStrength > 0
            bassBoost?.setStrength(bassStrength.coerceIn(0, 1000).toShort())
        }
    }

    private fun applyMediaPlayerSpeed(speed: Float) {
        val mp = mediaPlayer ?: return
        runCatching {
            val params = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.0f))
            mp.playbackParams = params
        }
    }

    private fun attachEffects(sessionId: Int, eqEnabled: Boolean, bandsMb: List<Int>, bassStrength: Int) {
        runCatching {
            equalizer = Equalizer(0, sessionId)
            bassBoost = BassBoost(0, sessionId)
            updateEffects(eqEnabled, bandsMb, bassStrength)
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
    }

    private fun releaseMediaPlayer() {
        releaseEffects()
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun stopActiveEngines() {
        hiResEngine.stop()
        releaseMediaPlayer()
    }

    fun stop() {
        playGeneration.incrementAndGet()
        stopActiveEngines()
        currentUri = null
        _pipelineInfo.value = null
    }

    fun release() {
        playGeneration.incrementAndGet()
        hiResEngine.release()
        releaseMediaPlayer()
        currentUri = null
        _pipelineInfo.value = null
    }
}
