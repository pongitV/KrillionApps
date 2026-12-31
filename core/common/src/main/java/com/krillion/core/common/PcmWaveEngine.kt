package com.krillion.core.common

import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Motor puro JVM para áudio PCM 16-bit WAV: cabeçalho RIFF de 44 bytes, ganho com soft-clip,
 * métricas de RMS/dB para Phone e Recorder.
 */
open class PcmWaveEngine {
    val HEADER_SIZE_BYTES = 44
    val BITS_PER_SAMPLE = 16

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
        writeShortLE(header, 20, 1) // PCM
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

    protected fun readIntLE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or
            ((buf[offset + 1].toInt() and 0xFF) shl 8) or
            ((buf[offset + 2].toInt() and 0xFF) shl 16) or
            ((buf[offset + 3].toInt() and 0xFF) shl 24)

    protected fun readShortLE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or ((buf[offset + 1].toInt() and 0xFF) shl 8)
}
