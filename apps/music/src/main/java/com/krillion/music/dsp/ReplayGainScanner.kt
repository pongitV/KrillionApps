package com.krillion.music.dsp

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

data class ReplayGainScanResult(
    val gainDb: Float,
    val peak: Float,
)

/**
 * Scanner local de ganho ReplayGain (RMS dBFS com teto anti-clipping) para faixas sem tag embutida.
 */
object ReplayGainScanner {
    fun computeFromPcm(samples: FloatArray, referenceDbfs: Float = -18f): ReplayGainScanResult {
        if (samples.isEmpty()) return ReplayGainScanResult(0f, 0f)
        var sumSq = 0.0
        var peak = 0f
        for (s in samples) {
            val a = abs(s)
            if (a > peak) peak = a
            sumSq += (s * s).toDouble()
        }
        val rms = sqrt(sumSq / samples.size.toDouble())
        if (rms <= 1e-7) return ReplayGainScanResult(0f, peak)
        val rmsDbfs = (20.0 * log10(rms)).toFloat()
        var gainDb = (referenceDbfs - rmsDbfs).coerceIn(-18f, 18f)
        if (peak > 1e-5f) {
            val maxGainBeforeClip = (20.0 * log10(0.99 / peak.toDouble())).toFloat()
            if (gainDb > maxGainBeforeClip) gainDb = maxGainBeforeClip
        }
        return ReplayGainScanResult(gainDb = gainDb, peak = peak)
    }

    suspend fun scanTrackUri(context: Context, uriString: String, maxSeconds: Int = 20): ReplayGainScanResult? =
        withContext(Dispatchers.IO) {
            var extractor: MediaExtractor? = null
            var codec: MediaCodec? = null
            runCatching {
                extractor = MediaExtractor().apply {
                    setDataSource(context, Uri.parse(uriString), null)
                }
                val ex = extractor!!
                val trackIndex = (0 until ex.trackCount).firstOrNull { idx ->
                    ex.getTrackFormat(idx).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: return@runCatching null
                ex.selectTrack(trackIndex)
                val format = ex.getTrackFormat(trackIndex)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return@runCatching null
                val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
                val targetSamples = sampleRate * channels * maxSeconds.coerceIn(5, 60)

                codec = MediaCodec.createDecoderByType(mime).apply {
                    configure(format, null, null, 0)
                    start()
                }
                val dec = codec!!
                val collected = FloatArray(targetSamples)
                var count = 0
                val info = MediaCodec.BufferInfo()
                var eos = false
                var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

                while (!eos && count < targetSamples) {
                    val inIdx = dec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = dec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sz = ex.readSampleData(inBuf, 0)
                            if (sz < 0) {
                                dec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                eos = true
                            } else {
                                dec.queueInputBuffer(inIdx, 0, sz, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }

                    val outIdx = dec.dequeueOutputBuffer(info, 10_000L)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val outFmt = dec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    } else if (outIdx >= 0) {
                        val outBuf = dec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                val fb = outBuf.asFloatBuffer()
                                while (fb.hasRemaining() && count < targetSamples) {
                                    collected[count++] = fb.get()
                                }
                            } else {
                                val sb = outBuf.asShortBuffer()
                                while (sb.hasRemaining() && count < targetSamples) {
                                    collected[count++] = sb.get().toFloat() / 32768f
                                }
                            }
                        }
                        dec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
                if (count == 0) null else computeFromPcm(collected.copyOf(count))
            }.getOrNull().also {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching { extractor?.release() }
            }
        }
}
