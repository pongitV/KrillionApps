package com.krillion.music.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import com.krillion.music.dsp.DspConfig
import com.krillion.music.dsp.HiResDspProcessor
import com.krillion.music.dsp.ReplayGainParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Metadados em tempo real do caminho de sinal de áudio ativo no player.
 */
data class AudioPipelineInfo(
    val engineLabel: String,
    val mimeType: String,
    val sampleRateHz: Int,
    val channelCount: Int,
    val bitDepth: Int,
    val bitPerfectActive: Boolean,
    val replayGainDb: Float? = null,
)

/**
 * Motor Hi-Res em Kotlin puro usando MediaExtractor + MediaCodec + AudioTrack.
 * Suporta FLAC/WAV/Hi-Res com fallback seguro de formato MediaCodec/AudioTrack,
 * downmix multicanal para estéreo, resampling linear quando o DAC rejeita taxas extremas,
 * DSP em ponto flutuante (Float32), Gapless e passthrough bit-perfect USB no Android 14+.
 */
class HiResPcmEngine {
    private val scopeLock = Any()
    @Volatile
    private var scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playbackJob: Job? = null
    private val engineMutex = Mutex()
    private val sessionSeq = AtomicLong(0L)

    private val running = AtomicBoolean(false)
    private val paused = AtomicBoolean(false)
    private val pendingSeekMs = AtomicLong(-1L)

    private fun ensureScope(): CoroutineScope = synchronized(scopeLock) {
        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        }
        scope
    }

    fun currentSessionId(): Long = sessionSeq.get()

    @Volatile
    private var dspConfig: DspConfig = DspConfig()

    @Volatile
    private var detectedReplayGainDb: Float? = null

    @Volatile
    private var dspProcessor: HiResDspProcessor? = null

    @Volatile
    private var currentTrack: AudioTrack? = null

    @Volatile
    private var currentPosMs: Long = 0L

    @Volatile
    private var totalDurationMs: Long = 0L

    @Volatile
    private var bitPerfectUsbDevice: AudioDeviceInfo? = null

    @Volatile
    private var bitPerfectAttrs: AudioAttributes? = null

    @Volatile
    private var audioManagerRef: AudioManager? = null

    fun isRunning(): Boolean = running.get()

    fun isPlaying(): Boolean = running.get() && !paused.get()

    fun currentPositionMs(): Long = currentPosMs

    fun durationMs(): Long = totalDurationMs

    fun updateDspConfig(config: DspConfig) {
        val merged = config.copy(replayGainDb = detectedReplayGainDb ?: config.replayGainDb)
        dspConfig = merged
        dspProcessor?.updateConfig(merged)
    }

    fun start(
        context: Context,
        uriString: String,
        startPositionMs: Long,
        bitPerfectRequested: Boolean,
        initialDspConfig: DspConfig,
        nextUriProvider: () -> String? = { null },
        onGaplessAdvance: (String) -> Unit = {},
        onPipelineInfo: (AudioPipelineInfo) -> Unit,
        onCompletion: () -> Unit,
        onError: () -> Unit,
    ) {
        val mySession = sessionSeq.incrementAndGet()
        val prevJob = playbackJob
        // Unblock any AudioTrack.write(WRITE_BLOCKING) from previous track immediately
        currentTrack?.let { prevTrack ->
            runCatching { prevTrack.pause() }
            runCatching { prevTrack.flush() }
            runCatching { prevTrack.stop() }
        }
        prevJob?.cancel()

        dspConfig = initialDspConfig
        running.set(true)
        paused.set(false)
        pendingSeekMs.set(-1L)
        currentPosMs = startPositionMs.coerceAtLeast(0L)
        totalDurationMs = 0L

        val appContext = context.applicationContext

        playbackJob = ensureScope().launch {
            prevJob?.let { runCatching { it.cancelAndJoin() } }
            engineMutex.withLock {
                if (!isActive || sessionSeq.get() != mySession || !running.get()) {
                    return@withLock
                }
            var extractor: MediaExtractor? = null
            var codec: MediaCodec? = null
            var audioTrack: AudioTrack? = null
            var activeOutSr = 0
            var activeOutCh = 0
            var activeOutputEnc = 0
            var bitPerfectActive = false
            var reachedCompletion = false
            var hadError = false

            fun pickSupportedOutputFormat(
                manager: AudioManager?,
                audioAttrs: AudioAttributes,
                srcSr: Int,
                outChMask: Int,
                srcEnc: Int,
            ): Triple<Int, Int, Boolean> {
                if (bitPerfectRequested && manager != null) {
                    val negotiated = tryEnableUsbBitPerfect(manager, audioAttrs, srcSr, outChMask, srcEnc)
                    if (negotiated != null && AudioTrack.getMinBufferSize(srcSr, outChMask, negotiated) > 0) {
                        return Triple(srcSr, negotiated, negotiated == srcEnc)
                    }
                }
                if (AudioTrack.getMinBufferSize(srcSr, outChMask, AudioFormat.ENCODING_PCM_FLOAT) > 0) {
                    return Triple(srcSr, AudioFormat.ENCODING_PCM_FLOAT, false)
                }
                if (AudioTrack.getMinBufferSize(srcSr, outChMask, AudioFormat.ENCODING_PCM_16BIT) > 0) {
                    return Triple(srcSr, AudioFormat.ENCODING_PCM_16BIT, false)
                }
                for (candidateSr in FALLBACK_SAMPLE_RATES_HZ) {
                    if (AudioTrack.getMinBufferSize(candidateSr, outChMask, AudioFormat.ENCODING_PCM_FLOAT) > 0) {
                        return Triple(candidateSr, AudioFormat.ENCODING_PCM_FLOAT, false)
                    }
                    if (AudioTrack.getMinBufferSize(candidateSr, outChMask, AudioFormat.ENCODING_PCM_16BIT) > 0) {
                        return Triple(candidateSr, AudioFormat.ENCODING_PCM_16BIT, false)
                    }
                }
                return Triple(48_000, AudioFormat.ENCODING_PCM_16BIT, false)
            }

            fun setupOutputChain(
                mime: String,
                inputFormat: MediaFormat,
                srcSr: Int,
                srcCh: Int,
                srcEnc: Int,
            ): Boolean {
                val safeOutCh = if (srcCh <= 1) 1 else 2
                val chMask = if (safeOutCh == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                val manager = appContext.getSystemService(AudioManager::class.java)
                audioManagerRef = manager
                val (rawOutSr, rawOutEnc, rawBitPerfect) = pickSupportedOutputFormat(
                    manager = manager,
                    audioAttrs = audioAttrs,
                    srcSr = srcSr,
                    outChMask = chMask,
                    srcEnc = srcEnc,
                )
                // Passthrough só é válido quando taxa e canais nativos não exigem conversão
                val truePassthrough = rawBitPerfect && rawOutSr == srcSr && srcCh <= 2
                val desiredOutSr = rawOutSr
                val desiredOutEnc = if (truePassthrough) rawOutEnc else rawOutEnc
                val sourceBits = detectSourceBitDepth(inputFormat, mime, srcEnc)

                // Reutiliza o AudioTrack ativo em transição gapless se o formato for idêntico.
                val canReuse = audioTrack != null &&
                    activeOutSr == desiredOutSr &&
                    activeOutCh == safeOutCh &&
                    activeOutputEnc == desiredOutEnc &&
                    bitPerfectActive == truePassthrough

                bitPerfectActive = truePassthrough
                if (canReuse) {
                    dspProcessor?.updateConfig(
                        dspConfig.copy(
                            replayGainDb = detectedReplayGainDb ?: 0f,
                            bypassForBitPerfect = bitPerfectActive,
                        ),
                    )
                    onPipelineInfo(
                        AudioPipelineInfo(
                            engineLabel = if (bitPerfectActive) "USB Bit-Perfect" else "Hi-Res Float32",
                            mimeType = mime,
                            sampleRateHz = desiredOutSr,
                            channelCount = safeOutCh,
                            bitDepth = sourceBits,
                            bitPerfectActive = bitPerfectActive,
                            replayGainDb = detectedReplayGainDb,
                        ),
                    )
                    return true
                }

                audioTrack?.let {
                    runCatching { it.stop() }
                    runCatching { it.release() }
                }
                clearBitPerfectMixer()

                val bytesPerSample = when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && desiredOutEnc == AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
                    desiredOutEnc == AudioFormat.ENCODING_PCM_16BIT -> 2
                    else -> 4
                }
                val minBuf = AudioTrack.getMinBufferSize(desiredOutSr, chMask, desiredOutEnc).coerceAtLeast(4096)
                val targetBuf = maxOf(minBuf, desiredOutSr * safeOutCh * bytesPerSample / 10)
                val track = runCatching {
                    AudioTrack.Builder()
                        .setAudioAttributes(audioAttrs)
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(desiredOutEnc)
                                .setSampleRate(desiredOutSr)
                                .setChannelMask(chMask)
                                .build(),
                        )
                        .setBufferSizeInBytes(targetBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                }.getOrElse {
                    // Fallback seguro para 48 kHz 16-bit caso o AudioTrack rejeite o formato Float/Hi-Res
                    val fbSr = 48_000
                    val fbMin = AudioTrack.getMinBufferSize(fbSr, chMask, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
                    AudioTrack.Builder()
                        .setAudioAttributes(audioAttrs)
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(fbSr)
                                .setChannelMask(chMask)
                                .build(),
                        )
                        .setBufferSizeInBytes(maxOf(fbMin, fbSr * safeOutCh * 2 / 10))
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                }

                val actualSr = track.sampleRate.takeIf { it > 0 } ?: desiredOutSr
                val actualEnc = track.audioFormat
                audioTrack = track
                currentTrack = track
                activeOutSr = actualSr
                activeOutCh = safeOutCh
                activeOutputEnc = actualEnc
                if (actualSr != srcSr || actualEnc != srcEnc || srcCh > 2) {
                    bitPerfectActive = false
                }
                if (!paused.get()) {
                    track.play()
                }

                val processor = HiResDspProcessor(actualSr, safeOutCh)
                processor.updateConfig(
                    dspConfig.copy(
                        replayGainDb = detectedReplayGainDb ?: 0f,
                        bypassForBitPerfect = bitPerfectActive,
                    ),
                )
                dspProcessor = processor

                val engineLabel = when {
                    bitPerfectActive -> "USB Bit-Perfect"
                    actualEnc == AudioFormat.ENCODING_PCM_FLOAT -> "Hi-Res Float32"
                    else -> "Hi-Res PCM16"
                }
                onPipelineInfo(
                    AudioPipelineInfo(
                        engineLabel = engineLabel,
                        mimeType = mime,
                        sampleRateHz = actualSr,
                        channelCount = safeOutCh,
                        bitDepth = sourceBits,
                        bitPerfectActive = bitPerfectActive,
                        replayGainDb = detectedReplayGainDb,
                    ),
                )
                return false
            }

            fun configureDecoder(ext: MediaExtractor, trackIndex: Int, mime: String): MediaCodec {
                // Sempre usa o MediaFormat original do extractor (injetar ENCODING_PCM_FLOAT quebra decoders FLAC OEM
                // e provoca ruído estourado por incompatibilidade entre Float32 e PCM16).
                val rawFormat = ext.getTrackFormat(trackIndex)
                val dec = MediaCodec.createDecoderByType(mime)
                try {
                    dec.configure(rawFormat, null, null, 0)
                    dec.start()
                    return dec
                } catch (t: Throwable) {
                    runCatching { dec.release() }
                    throw t
                }
            }

            try {
                var activeUriString = uriString
                var activeStartMs = startPositionMs
                var floatScratch = FloatArray(8192)
                var stereoScratch = FloatArray(8192)
                var resampleScratch = FloatArray(8192)
                var shortScratch = ShortArray(8192)
                val bufferInfo = MediaCodec.BufferInfo()

                while (isActive && running.get() && sessionSeq.get() == mySession) {
                    val uri = Uri.parse(activeUriString)
                    val rgInfo = ReplayGainParser.readFromUri(appContext, uri)
                    detectedReplayGainDb = rgInfo?.trackGainDb
                    dspConfig = dspConfig.copy(replayGainDb = rgInfo?.trackGainDb ?: 0f)

                    val ext = MediaExtractor()
                    extractor = ext
                    ext.setDataSource(appContext, uri, null)

                    val trackIndex = findAudioTrackIndex(ext)
                    if (trackIndex < 0) {
                        hadError = true
                        break
                    }
                    ext.selectTrack(trackIndex)

                    val inputFormat = ext.getTrackFormat(trackIndex)
                    val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: run {
                        hadError = true
                        break
                    }
                    val durationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                        inputFormat.getLong(MediaFormat.KEY_DURATION)
                    } else {
                        0L
                    }
                    totalDurationMs = (durationUs / 1000L).coerceAtLeast(0L)

                    val dec = configureDecoder(ext, trackIndex, mime)
                    codec = dec

                    if (activeStartMs > 0L && activeStartMs < totalDurationMs) {
                        ext.seekTo(activeStartMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    }

                    val initialOutFmt = runCatching { dec.outputFormat }.getOrNull() ?: inputFormat
                    var sampleRate = when {
                        initialOutFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE) -> initialOutFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE) -> inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        else -> 44_100
                    }
                    var channelCount = when {
                        initialOutFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT) -> initialOutFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT) -> inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        else -> 2
                    }
                    var pcmEncoding = when {
                        initialOutFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                            initialOutFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                            inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        else -> AudioFormat.ENCODING_PCM_16BIT
                    }
                    var encodingVerified = false
                    var explicitHighBitDepth = (
                        initialOutFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                            inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (
                            pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED ||
                                pcmEncoding == AudioFormat.ENCODING_PCM_32BIT
                            )

                    setupOutputChain(mime, inputFormat, sampleRate, channelCount, pcmEncoding)

                    var inputDone = false
                    var outputDone = false

                    while (isActive && running.get() && sessionSeq.get() == mySession && !outputDone) {
                        val requestedSeek = pendingSeekMs.getAndSet(-1L)
                        if (requestedSeek >= 0L) {
                            ext.seekTo(requestedSeek * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                            dec.flush()
                            dspProcessor?.resetState()
                            audioTrack?.let {
                                runCatching { it.pause() }
                                runCatching { it.flush() }
                                if (!paused.get()) runCatching { it.play() }
                            }
                            inputDone = false
                            outputDone = false
                            currentPosMs = requestedSeek
                        }

                        if (paused.get()) {
                            delay(25L)
                            continue
                        }

                        if (!inputDone) {
                            val inIdx = dec.dequeueInputBuffer(10_000L)
                            if (inIdx >= 0) {
                                val inBuf = dec.getInputBuffer(inIdx)
                                val sampleSize = if (inBuf != null) ext.readSampleData(inBuf, 0) else -1
                                if (sampleSize < 0) {
                                    dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    val pts = ext.sampleTime.coerceAtLeast(0L)
                                    dec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                    ext.advance()
                                }
                            }
                        }

                        val outIdx = dec.dequeueOutputBuffer(bufferInfo, 10_000L)
                        when {
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                val outFmt = dec.outputFormat
                                sampleRate = if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                    outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                } else {
                                    sampleRate
                                }
                                channelCount = if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                    outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                } else {
                                    channelCount
                                }
                                pcmEncoding = when {
                                    outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                                        outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                    initialOutFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                                        initialOutFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                    inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING) ->
                                        inputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                                    else -> pcmEncoding
                                }
                                explicitHighBitDepth = (
                                    outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                                        initialOutFmt.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                                        inputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                                    ) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    (
                                        pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED ||
                                            pcmEncoding == AudioFormat.ENCODING_PCM_32BIT
                                        )
                                encodingVerified = false
                                setupOutputChain(mime, inputFormat, sampleRate, channelCount, pcmEncoding)
                            }

                            outIdx >= 0 -> {
                                val isCodecConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                val outBuf = dec.getOutputBuffer(outIdx)
                                if (!isCodecConfig && outBuf != null && bufferInfo.size > 0) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    outBuf.order(ByteOrder.LITTLE_ENDIAN)

                                    if (!encodingVerified) {
                                        val detected = verifyDecodedPcmEncoding(
                                            buffer = outBuf,
                                            declaredEncoding = pcmEncoding,
                                            channels = channelCount,
                                            explicitHighBitDepth = explicitHighBitDepth,
                                        )
                                        if (detected != null) {
                                            encodingVerified = true
                                            if (detected != pcmEncoding) {
                                                pcmEncoding = detected
                                                if (bitPerfectActive && activeOutputEnc != pcmEncoding) {
                                                    bitPerfectActive = false
                                                    dspProcessor?.updateConfig(
                                                        dspConfig.copy(
                                                            replayGainDb = detectedReplayGainDb ?: 0f,
                                                            bypassForBitPerfect = false,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (bitPerfectActive) {
                                        audioTrack?.write(outBuf, bufferInfo.size, AudioTrack.WRITE_BLOCKING)
                                    } else {
                                        val decodedCount = estimateSampleCount(bufferInfo.size, pcmEncoding)
                                        if (floatScratch.size < decodedCount) {
                                            floatScratch = FloatArray(decodedCount)
                                        }
                                        val rawWritten = decodePcmToFloat(outBuf, pcmEncoding, floatScratch)
                                        if (rawWritten > 0) {
                                            var working = floatScratch
                                            var workingCount = rawWritten
                                            var workingCh = channelCount

                                            // Downmix de áudio multicanal (ex.: FLAC 5.1) para estéreo
                                            if (workingCh > 2) {
                                                val frames = workingCount / workingCh
                                                val neededStereo = frames * 2
                                                if (stereoScratch.size < neededStereo) {
                                                    stereoScratch = FloatArray(neededStereo)
                                                }
                                                workingCount = downmixToStereo(working, workingCount, workingCh, stereoScratch)
                                                working = stereoScratch
                                                workingCh = 2
                                            }

                                            // Resampling linear quando a taxa de saída do AudioTrack difere da fonte
                                            if (sampleRate != activeOutSr && activeOutSr > 0) {
                                                val estOutFrames = (((workingCount / workingCh.coerceAtLeast(1)).toLong() * activeOutSr) / sampleRate).toInt().coerceAtLeast(1)
                                                val neededOut = estOutFrames * workingCh
                                                if (resampleScratch.size < neededOut) {
                                                    resampleScratch = FloatArray(neededOut)
                                                }
                                                workingCount = resampleInterleaved(
                                                    input = working,
                                                    inputSampleCount = workingCount,
                                                    channels = workingCh,
                                                    srcRate = sampleRate,
                                                    dstRate = activeOutSr,
                                                    output = resampleScratch,
                                                )
                                                working = resampleScratch
                                            }

                                            dspProcessor?.processInterleaved(working, workingCount)

                                            if (activeOutputEnc == AudioFormat.ENCODING_PCM_16BIT) {
                                                if (shortScratch.size < workingCount) {
                                                    shortScratch = ShortArray(workingCount)
                                                }
                                                floatToPcm16(working, workingCount, shortScratch)
                                                audioTrack?.write(shortScratch, 0, workingCount, AudioTrack.WRITE_BLOCKING)
                                            } else {
                                                audioTrack?.write(working, 0, workingCount, AudioTrack.WRITE_BLOCKING)
                                            }
                                        }
                                    }
                                    currentPosMs = (bufferInfo.presentationTimeUs / 1000L).coerceAtLeast(0L)
                                }
                                dec.releaseOutputBuffer(outIdx, false)
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    outputDone = true
                                }
                            }
                        }
                    }

                    runCatching {
                        dec.stop()
                        dec.release()
                    }
                    codec = null
                    runCatching { ext.release() }
                    extractor = null

                    if (!isActive || !running.get() || sessionSeq.get() != mySession) break

                    val nextUri = nextUriProvider()
                    if (nextUri != null) {
                        activeUriString = nextUri
                        activeStartMs = 0L
                        currentPosMs = 0L
                        onGaplessAdvance(nextUri)
                    } else {
                        reachedCompletion = true
                        break
                    }
                }
            } catch (_: Throwable) {
                if (running.get() && sessionSeq.get() == mySession) {
                    hadError = true
                }
            } finally {
                val isCurrentSession = sessionSeq.get() == mySession
                if (isCurrentSession) {
                    clearBitPerfectMixer()
                    currentTrack = null
                    dspProcessor = null
                }
                runCatching {
                    audioTrack?.pause()
                    audioTrack?.flush()
                    audioTrack?.stop()
                    audioTrack?.release()
                }
                runCatching {
                    codec?.stop()
                    codec?.release()
                }
                runCatching {
                    extractor?.release()
                }
                if (isCurrentSession) {
                    val wasStillRunning = running.getAndSet(false)
                    if (wasStillRunning) {
                        if (hadError) {
                            onError()
                        } else if (reachedCompletion) {
                            currentPosMs = 0L
                            onCompletion()
                        }
                    }
                }
            }
            }
        }
    }

    fun togglePlayPause(): Boolean {
        if (!running.get()) return false
        val nextPaused = !paused.get()
        paused.set(nextPaused)
        currentTrack?.let { track ->
            runCatching {
                if (nextPaused) track.pause() else track.play()
            }
        }
        return !nextPaused
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceAtLeast(0L)
        pendingSeekMs.set(clamped)
        currentPosMs = clamped
    }

    fun stop() {
        sessionSeq.incrementAndGet()
        running.set(false)
        paused.set(false)
        currentTrack?.let { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
        }
        playbackJob?.cancel()
        playbackJob = null
        clearBitPerfectMixer()
    }

    fun release() {
        stop()
        synchronized(scopeLock) {
            scope.cancel()
        }
    }

    private fun tryEnableUsbBitPerfect(
        audioManager: AudioManager,
        audioAttrs: AudioAttributes,
        sampleRate: Int,
        channelMask: Int,
        preferredEncoding: Int,
    ): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        return runCatching {
            val usbDevice = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            } ?: return@runCatching null

            val supported = audioManager.getSupportedMixerAttributes(usbDevice)
            val bitPerfect = supported.firstOrNull { attrs ->
                attrs.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
                    attrs.format.sampleRate == sampleRate &&
                    attrs.format.channelMask == channelMask &&
                    attrs.format.encoding == preferredEncoding
            } ?: supported.firstOrNull { attrs ->
                attrs.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
                    attrs.format.sampleRate == sampleRate
            } ?: return@runCatching null

            val applied = audioManager.setPreferredMixerAttributes(audioAttrs, usbDevice, bitPerfect)
            if (applied) {
                bitPerfectUsbDevice = usbDevice
                bitPerfectAttrs = audioAttrs
                bitPerfect.format.encoding
            } else {
                null
            }
        }.getOrNull()
    }

    private fun clearBitPerfectMixer() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val device = bitPerfectUsbDevice ?: return
        val attrs = bitPerfectAttrs ?: return
        val manager = audioManagerRef ?: return
        runCatching {
            manager.clearPreferredMixerAttributes(attrs, device)
        }
        bitPerfectUsbDevice = null
        bitPerfectAttrs = null
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) return i
        }
        return -1
    }

    private fun detectSourceBitDepth(format: MediaFormat, mime: String, pcmEncoding: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && format.containsKey("bits-per-sample")) {
            val raw = runCatching { format.getInteger("bits-per-sample") }.getOrDefault(0)
            if (raw in 8..32) return raw
        }
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_32BIT -> 32
            pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT -> if (mime.contains("flac") || mime.contains("wav")) 24 else 32
            else -> 16
        }
    }

    private fun estimateSampleCount(byteSize: Int, pcmEncoding: Int): Int = when {
        pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT -> byteSize / 4
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_32BIT -> byteSize / 4
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> byteSize / 3
        else -> byteSize / 2
    }.coerceAtLeast(0)

    private fun decodePcmToFloat(buffer: ByteBuffer, pcmEncoding: Int, target: FloatArray): Int {
        val remaining = buffer.remaining()
        return when {
            pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT -> {
                val count = minOf(remaining / 4, target.size)
                val fb = buffer.asFloatBuffer()
                fb.get(target, 0, count)
                count
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> {
                val count = minOf(remaining / 3, target.size)
                for (i in 0 until count) {
                    val b0 = buffer.get().toInt() and 0xFF
                    val b1 = buffer.get().toInt() and 0xFF
                    val b2 = buffer.get().toInt()
                    val sample24 = (b2 shl 16) or (b1 shl 8) or b0
                    target[i] = sample24 / PCM_24_DIVISOR
                }
                count
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pcmEncoding == AudioFormat.ENCODING_PCM_32BIT -> {
                val count = minOf(remaining / 4, target.size)
                for (i in 0 until count) {
                    target[i] = buffer.int / PCM_32_DIVISOR
                }
                count
            }

            else -> {
                val count = minOf(remaining / 2, target.size)
                for (i in 0 until count) {
                    target[i] = buffer.short / PCM_16_DIVISOR
                }
                count
            }
        }
    }

    internal companion object {
        const val PCM_16_DIVISOR = 32768f
        const val PCM_24_DIVISOR = 8388608f
        const val PCM_32_DIVISOR = 2147483648f
        val FALLBACK_SAMPLE_RATES_HZ = listOf(192_000, 96_000, 88_200, 48_000, 44_100)

        /**
         * Converte áudio intercalado multicanal (ex.: 5.1) para estéreo evitando clipping.
         */
        fun downmixToStereo(
            input: FloatArray,
            inputSampleCount: Int,
            channels: Int,
            output: FloatArray,
        ): Int {
            if (channels <= 2) {
                val copyCount = minOf(inputSampleCount, output.size)
                System.arraycopy(input, 0, output, 0, copyCount)
                return copyCount
            }
            val frames = minOf(inputSampleCount / channels, output.size / 2)
            for (f in 0 until frames) {
                val base = f * channels
                var left = input[base]
                var right = input[base + 1]
                // Mistura canal central (índice 2) em L e R com atenuação de -3 dB
                if (channels >= 3) {
                    val center = input[base + 2] * 0.707f
                    left += center
                    right += center
                }
                // Ignora LFE (índice 3 em 5.1) e soma surround (índices 4+) atenuados
                if (channels >= 6) {
                    left += input[base + 4] * 0.5f
                    right += input[base + 5] * 0.5f
                }
                output[f * 2] = (left * 0.65f).coerceIn(-1f, 1f)
                output[f * 2 + 1] = (right * 0.65f).coerceIn(-1f, 1f)
            }
            return frames * 2
        }

        /**
         * Resampler linear leve para adaptar taxas Hi-Res não suportadas pelo mixer nativo.
         */
        fun resampleInterleaved(
            input: FloatArray,
            inputSampleCount: Int,
            channels: Int,
            srcRate: Int,
            dstRate: Int,
            output: FloatArray,
        ): Int {
            val safeCh = channels.coerceAtLeast(1)
            val inFrames = inputSampleCount / safeCh
            if (inFrames <= 0 || srcRate <= 0 || dstRate <= 0) return 0
            if (srcRate == dstRate) {
                val copyCount = minOf(inFrames * safeCh, output.size)
                System.arraycopy(input, 0, output, 0, copyCount)
                return copyCount
            }
            val targetFrames = ((inFrames.toLong() * dstRate) / srcRate).toInt().coerceAtLeast(1)
            val outFrames = minOf(targetFrames, output.size / safeCh)
            val ratio = srcRate.toDouble() / dstRate.toDouble()
            for (of in 0 until outFrames) {
                val srcPos = of * ratio
                val idx0 = srcPos.toInt().coerceIn(0, inFrames - 1)
                val idx1 = (idx0 + 1).coerceIn(0, inFrames - 1)
                val frac = (srcPos - idx0).toFloat()
                val base0 = idx0 * safeCh
                val base1 = idx1 * safeCh
                val outBase = of * safeCh
                for (c in 0 until safeCh) {
                    val s0 = input[base0 + c]
                    val s1 = input[base1 + c]
                    output[outBase + c] = s0 + (s1 - s0) * frac
                }
            }
            return outFrames * safeCh
        }

        /**
         * Auto-verifica em tempo de execução se um buffer PCM não silencioso é Float32 ou PCM16
         * para evitar ruído extremo quando decoders FLAC OEM omitem ou mentem KEY_PCM_ENCODING.
         * Retorna null enquanto o buffer for silencioso (aguarda o próximo buffer com sinal).
         */
        fun verifyDecodedPcmEncoding(
            buffer: ByteBuffer,
            declaredEncoding: Int,
            channels: Int,
            explicitHighBitDepth: Boolean = false,
        ): Int? {
            val savedPos = buffer.position()
            val savedOrder = buffer.order()
            return try {
                val slice = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
                val remaining = slice.remaining()
                if (remaining < 16) return null

                // Preserva 24-bit/32-bit somente quando o formato reportou explicitamente e o alinhamento bate
                if (explicitHighBitDepth &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (
                        (declaredEncoding == AudioFormat.ENCODING_PCM_24BIT_PACKED && remaining % 3 == 0) ||
                            (declaredEncoding == AudioFormat.ENCODING_PCM_32BIT && remaining % 4 == 0)
                        )
                ) {
                    return declaredEncoding
                }

                // Verifica se o buffer contém energia real (ignora silêncio inicial)
                var hasNonZero = false
                for (i in 0 until minOf(remaining, 256)) {
                    if (slice.get(i).toInt() != 0) {
                        hasNonZero = true
                        break
                    }
                }
                if (!hasNonZero) return null

                val safeCh = channels.coerceIn(1, 8)
                val floatCount = minOf(remaining / 4, 128)
                var floatAlignedAndValid = remaining % 4 == 0 && floatCount >= safeCh * 2
                var floatSubnormalCount = 0
                var floatMeaningfulCount = 0
                val floats = FloatArray(floatCount)

                if (floatAlignedAndValid) {
                    for (i in 0 until floatCount) {
                        val v = slice.getFloat(i * 4)
                        if (!v.isFinite() || abs(v) > 2.0f) {
                            floatAlignedAndValid = false
                            break
                        }
                        val av = abs(v)
                        if (av > 1e-45f && av < 1e-8f) {
                            floatSubnormalCount++
                        } else if (av > 1e-5f) {
                            floatMeaningfulCount++
                        }
                        floats[i] = v
                    }
                    // Domínio de subnormais IEEE-754 indica bytes inteiros PCM16 lidos como Float32
                    if (floatAlignedAndValid && (floatMeaningfulCount == 0 || floatSubnormalCount > floatMeaningfulCount)) {
                        floatAlignedAndValid = false
                    }
                }

                if (declaredEncoding == AudioFormat.ENCODING_PCM_FLOAT && !floatAlignedAndValid) {
                    return AudioFormat.ENCODING_PCM_16BIT
                }
                if (!floatAlignedAndValid) {
                    return AudioFormat.ENCODING_PCM_16BIT
                }

                val shortCount = minOf(remaining / 2, 256)
                val shorts = FloatArray(shortCount) { i ->
                    slice.getShort(i * 2) / PCM_16_DIVISOR
                }

                val floatRough = computeChannelRoughness(floats, floatCount, safeCh)
                val pcm16Rough = computeChannelRoughness(shorts, shortCount, safeCh)

                when (declaredEncoding) {
                    AudioFormat.ENCODING_PCM_16BIT ->
                        if (floatRough < pcm16Rough * 0.65f) AudioFormat.ENCODING_PCM_FLOAT else AudioFormat.ENCODING_PCM_16BIT
                    AudioFormat.ENCODING_PCM_FLOAT ->
                        if (pcm16Rough < floatRough * 0.65f) AudioFormat.ENCODING_PCM_16BIT else AudioFormat.ENCODING_PCM_FLOAT
                    else ->
                        if (floatRough < pcm16Rough * 0.65f) AudioFormat.ENCODING_PCM_FLOAT else AudioFormat.ENCODING_PCM_16BIT
                }
            } finally {
                buffer.order(savedOrder)
                buffer.position(savedPos)
            }
        }

        private fun computeChannelRoughness(samples: FloatArray, count: Int, channels: Int): Float {
            if (count <= channels) return Float.MAX_VALUE
            var diffSum = 0.0
            var diffN = 0
            var sqSum = 0.0
            for (i in 0 until count) {
                val s = samples[i].toDouble()
                sqSum += s * s
                if (i >= channels) {
                    diffSum += abs(s - samples[i - channels].toDouble())
                    diffN++
                }
            }
            val rms = sqrt(sqSum / count.coerceAtLeast(1)).coerceAtLeast(1e-5)
            val meanDiff = if (diffN > 0) diffSum / diffN else 0.0
            return (meanDiff / rms).toFloat()
        }

        /**
         * Quantiza amostras Float32 (-1..1) para PCM 16-bit quando o dispositivo não aceita FLOAT.
         */
        fun floatToPcm16(input: FloatArray, sampleCount: Int, output: ShortArray): Int {
            val count = minOf(sampleCount, input.size, output.size)
            for (i in 0 until count) {
                output[i] = (input[i].coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
            }
            return count
        }
    }
}
