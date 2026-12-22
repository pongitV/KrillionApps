package com.krillion.music.dsp

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Convolução FIR em tempo real (buffer circular) para filtros de sala/fone (Impulse Response .wav).
 */
class FirConvolver(
    private val taps: FloatArray,
    channelCount: Int = 2,
) {
    private val safeChannels = channelCount.coerceIn(1, 2)
    private val length = taps.size
    private val buffers: Array<FloatArray> = Array(safeChannels) { FloatArray(length.coerceAtLeast(1)) }
    private val writeIdx = IntArray(safeChannels)

    fun reset() {
        buffers.forEach { it.fill(0f) }
        writeIdx.fill(0)
    }

    fun processSample(sample: Float, channel: Int): Float {
        if (length == 0) return sample
        val ch = channel.coerceIn(0, safeChannels - 1)
        val buf = buffers[ch]
        val w = writeIdx[ch]
        buf[w] = sample

        var acc = 0f
        var readIdx = w
        for (i in 0 until length) {
            acc += buf[readIdx] * taps[i]
            readIdx--
            if (readIdx < 0) readIdx = length - 1
        }
        writeIdx[ch] = if (w + 1 >= length) 0 else w + 1
        return acc
    }

    companion object {
        /**
         * Analisa um arquivo WAV PCM (16-bit, 24-bit ou 32-bit IEEE Float) e extrai os taps normalizados.
         */
        fun parseWavImpulse(bytes: ByteArray, maxTaps: Int = 256): FloatArray? {
            if (bytes.size < 44) return null
            if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF") return null
            if (String(bytes, 8, 4, Charsets.US_ASCII) != "WAVE") return null

            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var audioFormat = 0
            var channels = 0
            var bitsPerSample = 0
            var dataOffset = -1
            var dataSize = 0

            var offset = 12
            while (offset + 8 <= bytes.size) {
                val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
                val chunkSize = buf.getInt(offset + 4)
                if (chunkSize < 0 || offset + 8 + chunkSize > bytes.size) break

                when (chunkId) {
                    "fmt " -> if (chunkSize >= 16) {
                        audioFormat = buf.getShort(offset + 8).toInt() and 0xFFFF
                        channels = buf.getShort(offset + 10).toInt() and 0xFFFF
                        bitsPerSample = buf.getShort(offset + 22).toInt() and 0xFFFF
                    }
                    "data" -> {
                        dataOffset = offset + 8
                        dataSize = chunkSize
                    }
                }
                offset += 8 + chunkSize + (chunkSize and 1)
            }

            if (dataOffset < 0 || channels <= 0 || dataSize <= 0) return null
            val bytesPerSample = bitsPerSample / 8
            if (bytesPerSample <= 0) return null
            val frameSize = bytesPerSample * channels
            val totalFrames = (dataSize / frameSize).coerceAtMost(maxTaps.coerceAtLeast(1))
            if (totalFrames <= 0) return null

            val taps = FloatArray(totalFrames)
            var energy = 0.0
            for (f in 0 until totalFrames) {
                var sum = 0f
                for (ch in 0 until channels) {
                    val pos = dataOffset + f * frameSize + ch * bytesPerSample
                    val v = when {
                        audioFormat == 1 && bitsPerSample == 16 -> buf.getShort(pos).toFloat() / 32768f
                        audioFormat == 1 && bitsPerSample == 24 -> {
                            val b0 = bytes[pos].toInt() and 0xFF
                            val b1 = bytes[pos + 1].toInt() and 0xFF
                            val b2 = bytes[pos + 2].toInt()
                            val sample24 = (b2 shl 16) or (b1 shl 8) or b0
                            sample24.toFloat() / 8_388_608f
                        }
                        audioFormat == 3 && bitsPerSample == 32 -> buf.getFloat(pos)
                        else -> return null
                    }
                    sum += v
                }
                val mono = sum / channels.toFloat()
                taps[f] = mono
                energy += (mono * mono).toDouble()
            }

            val norm = sqrt(energy).toFloat()
            if (norm > 1e-6f && norm > 1f) {
                for (i in taps.indices) taps[i] /= norm
            }
            return taps
        }
    }
}
