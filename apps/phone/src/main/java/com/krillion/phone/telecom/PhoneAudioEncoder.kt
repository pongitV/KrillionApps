package com.krillion.phone.telecom

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Motor offline puro Android SDK para gravação de chamadas (WAV PCM 16-bit + transcodificação AAC M4A).
 */
object PhoneAudioEncoder {
    const val HEADER_SIZE_BYTES = 44
    const val BITS_PER_SAMPLE = 16

    fun buildHeader(
        pcmDataBytes: Long,
        sampleRateHz: Int,
        channels: Int = 1,
        bitsPerSample: Int = BITS_PER_SAMPLE,
    ): ByteArray {
        val safeData = pcmDataBytes.coerceAtLeast(0L).coerceAtMost(0xFFFFFFFFL - 36L)
        val totalDataLen = safeData + 36L
        val byteRate = sampleRateHz.toLong() * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()

        val header = ByteArray(HEADER_SIZE_BYTES)
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, totalDataLen.toInt())
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16)
        writeShortLE(header, 20, 1)
        writeShortLE(header, 22, channels.toShort())
        writeIntLE(header, 24, sampleRateHz)
        writeIntLE(header, 28, byteRate.toInt())
        writeShortLE(header, 32, blockAlign)
        writeShortLE(header, 34, bitsPerSample.toShort())
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, safeData.toInt())
        return header
    }

    fun patchHeaderInFile(file: File, sampleRateHz: Int, channels: Int = 1) {
        if (!file.exists()) return
        val pcmBytes = (file.length() - HEADER_SIZE_BYTES).coerceAtLeast(0L)
        val header = buildHeader(pcmBytes, sampleRateHz, channels)
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }

    fun applyGainSoftClip(samples: ShortArray, count: Int, gain: Float) {
        if (abs(gain - 1.0f) < 0.01f) return
        val safeCount = count.coerceIn(0, samples.size)
        for (i in 0 until safeCount) {
            val normalized = (samples[i] / 32768.0) * gain.toDouble()
            val clipped = if (abs(normalized) > 0.85) tanh(normalized) else normalized
            samples[i] = (clipped.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
    }

    fun computeRmsNormalized(samples: ShortArray, count: Int): Float {
        val safeCount = count.coerceIn(0, samples.size)
        if (safeCount == 0) return 0f
        var sumSq = 0.0
        for (i in 0 until safeCount) {
            val v = samples[i] / 32768.0
            sumSq += v * v
        }
        return sqrt(sumSq / safeCount).toFloat().coerceIn(0f, 1f)
    }

    fun computePeakDb(samples: ShortArray, count: Int): Float {
        val safeCount = count.coerceIn(0, samples.size)
        var maxAbs = 0
        for (i in 0 until safeCount) {
            val a = abs(samples[i].toInt())
            if (a > maxAbs) maxAbs = a
        }
        if (maxAbs <= 0) return -60f
        val ratio = maxAbs / 32768.0
        return (20.0 * log10(ratio)).toFloat().coerceIn(-60f, 0f)
    }

    fun estimateDurationMs(pcmDataBytes: Long, sampleRateHz: Int, channels: Int = 1): Long {
        val byteRate = sampleRateHz.toLong() * channels * (BITS_PER_SAMPLE / 8)
        if (byteRate <= 0L) return 0L
        return (pcmDataBytes.coerceAtLeast(0L) * 1000L) / byteRate
    }

    fun wavToM4a(wavFile: File, m4aFile: File, bitRate: Int = 128_000): Boolean {
        if (!wavFile.exists() || wavFile.length() <= HEADER_SIZE_BYTES) return false
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        return try {
            val header = ByteArray(HEADER_SIZE_BYTES)
            FileInputStream(wavFile).use { fis ->
                val read = fis.read(header)
                if (read < HEADER_SIZE_BYTES) return false
                if (header[0] != 'R'.code.toByte() || header[8] != 'W'.code.toByte()) return false

                val channels = readShortLE(header, 22).coerceIn(1, 2)
                val sampleRate = readIntLE(header, 24).coerceAtLeast(8000)
                val frameSize = channels * (BITS_PER_SAMPLE / 8)
                val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
                }

                val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                codec = enc
                enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                enc.start()

                val mx = MediaMuxer(m4aFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxer = mx
                val bufferInfo = MediaCodec.BufferInfo()
                val chunk = ByteArray(8192)
                var inputDone = false
                var outputDone = false
                var totalFramesRead = 0L

                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = enc.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = enc.getInputBuffer(inIdx)
                            inBuf?.clear()
                            val maxRead = minOf(chunk.size, inBuf?.remaining() ?: 0)
                            val readCount = if (maxRead > 0) fis.read(chunk, 0, maxRead) else -1
                            if (readCount <= 0) {
                                enc.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    (totalFramesRead * 1_000_000L) / sampleRate,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                inBuf?.put(chunk, 0, readCount)
                                val ptsUs = (totalFramesRead * 1_000_000L) / sampleRate
                                enc.queueInputBuffer(inIdx, 0, readCount, ptsUs, 0)
                                totalFramesRead += (readCount / frameSize).toLong()
                            }
                        }
                    }

                    val outIdx = enc.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = mx.addTrack(enc.outputFormat)
                                mx.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = enc.getOutputBuffer(outIdx)
                            val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && bufferInfo.size > 0 && outBuf != null && muxerStarted) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                mx.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                        }
                    }
                }
            }
            muxerStarted && m4aFile.exists() && m4aFile.length() > 0L
        } catch (_: Throwable) {
            runCatching { m4aFile.delete() }
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Short) {
        val v = value.toInt()
        buf[offset] = (v and 0xFF).toByte()
        buf[offset + 1] = ((v ushr 8) and 0xFF).toByte()
    }

    private fun readIntLE(buf: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(buf, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun readShortLE(buf: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(buf, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
}
