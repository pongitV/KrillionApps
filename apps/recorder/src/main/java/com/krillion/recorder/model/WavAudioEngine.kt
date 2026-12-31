package com.krillion.recorder.model

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

/**
 * Motor puro JVM para áudio PCM 16-bit WAV: cabeçalho RIFF de 44 bytes, ganho com soft-clip,
 * métricas de RMS/dB, corte sem perdas e expiração de lixeira (30 dias).
 */
object WavAudioEngine : com.krillion.core.common.PcmWaveEngine() {
    const val TRASH_RETENTION_MS = 30L * 24L * 60L * 60L * 1000L

    fun estimateFileSizeBytes(durationMs: Long, sampleRateHz: Int, channels: Int = 1): Long {
        val byteRate = sampleRateHz.toLong() * channels * (BITS_PER_SAMPLE / 8)
        return HEADER_SIZE_BYTES + (durationMs.coerceAtLeast(0L) * byteRate) / 1000L
    }

    /**
     * Corta bytes WAV PCM sem perdas preservando o cabeçalho RIFF e alinhamento de amostra.
     */
    fun trimWavBytes(sourceBytes: ByteArray, startMs: Long, endMs: Long): ByteArray? {
        if (sourceBytes.size <= HEADER_SIZE_BYTES) return null
        if (sourceBytes[0] != 'R'.code.toByte() || sourceBytes[8] != 'W'.code.toByte()) return null
        val channels = readShortLE(sourceBytes, 22).coerceIn(1, 2)
        val sampleRate = readIntLE(sourceBytes, 24).coerceAtLeast(8000)
        val frameSize = channels * (BITS_PER_SAMPLE / 8)
        val pcmLength = sourceBytes.size - HEADER_SIZE_BYTES
        val byteRate = sampleRate.toLong() * frameSize
        val startOffset = (((startMs.coerceAtLeast(0L) * byteRate) / 1000L) / frameSize * frameSize)
            .coerceIn(0L, pcmLength.toLong()).toInt()
        val endOffset = (((endMs.coerceAtLeast(startMs) * byteRate) / 1000L) / frameSize * frameSize)
            .coerceIn(startOffset.toLong(), pcmLength.toLong()).toInt()
        val sliceLen = endOffset - startOffset
        if (sliceLen <= 0) return null

        val out = ByteArrayOutputStream(HEADER_SIZE_BYTES + sliceLen)
        out.write(buildHeader(sliceLen.toLong(), sampleRate, channels))
        out.write(sourceBytes, HEADER_SIZE_BYTES + startOffset, sliceLen)
        return out.toByteArray()
    }

    fun trimWavFile(source: File, target: File, startMs: Long, endMs: Long): Long? {
        if (!source.exists() || source.length() <= HEADER_SIZE_BYTES) return null
        return RandomAccessFile(source, "r").use { input ->
            val header = ByteArray(HEADER_SIZE_BYTES)
            input.readFully(header)
            if (header[0] != 'R'.code.toByte() || header[8] != 'W'.code.toByte()) return null
            val rate = readIntLE(header, 24)
            val channels = readShortLE(header, 22)
            if (rate !in 8000..384000 || channels !in 1..2 || readShortLE(header, 34) != 16) return null
            val frame = channels * 2
            val frames = (input.length() - HEADER_SIZE_BYTES) / frame
            fun offset(ms: Long) = (ms.coerceIn(0, frames * 1000 / rate + 1) * rate / 1000)
                .coerceAtMost(frames) * frame
            val start = offset(startMs)
            val length = offset(endMs) - start
            if (length <= 0L) return null
            input.seek(HEADER_SIZE_BYTES + start)
            com.krillion.core.common.AtomicFileStore.writeAtomic(target) { output ->
                output.write(buildHeader(length, rate, channels))
                val buffer = ByteArray(64 * 1024)
                var remaining = length
                while (remaining > 0L) {
                    val chunk = minOf(remaining, buffer.size.toLong()).toInt()
                    input.readFully(buffer, 0, chunk)
                    output.write(buffer, 0, chunk)
                    remaining -= chunk
                }
            }
            estimateDurationMs(length, rate, channels)
        }
    }

    fun partitionExpiredTrash(
        entries: List<RecordingEntry>,
        nowMillis: Long,
    ): Pair<List<RecordingEntry>, List<RecordingEntry>> {
        val expired = mutableListOf<RecordingEntry>()
        val kept = mutableListOf<RecordingEntry>()
        for (entry in entries) {
            val trashedAt = entry.trashedAtMillis
            if (trashedAt != null && nowMillis - trashedAt >= TRASH_RETENTION_MS) {
                expired += entry
            } else {
                kept += entry
            }
        }
        return kept to expired
    }
}
