package com.krillion.recorder.model

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Transcodificador offline puro (Android SDK MediaCodec + MediaMuxer) de WAV PCM 16-bit para M4A (AAC-LC).
 */
object AudioTranscoder {
    private const val TIMEOUT_US = 10_000L

    fun wavToM4a(wavFile: File, m4aFile: File, bitRate: Int = 128_000): Boolean {
        if (!wavFile.exists() || wavFile.length() <= WavAudioEngine.HEADER_SIZE_BYTES) return false
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        return try {
            val header = ByteArray(WavAudioEngine.HEADER_SIZE_BYTES)
            FileInputStream(wavFile).use { fis ->
                val read = fis.read(header)
                if (read < WavAudioEngine.HEADER_SIZE_BYTES) return false
                if (header[0] != 'R'.code.toByte() || header[8] != 'W'.code.toByte()) return false

                val channels = readShortLE(header, 22).coerceIn(1, 2)
                val sampleRate = readIntLE(header, 24).coerceAtLeast(8000)
                val frameSize = channels * (WavAudioEngine.BITS_PER_SAMPLE / 8)
                val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
                }

                codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                codec!!.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                codec!!.start()

                muxer = MediaMuxer(m4aFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val bufferInfo = MediaCodec.BufferInfo()
                val chunk = ByteArray(8192)
                var inputDone = false
                var outputDone = false
                var totalFramesRead = 0L

                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec!!.dequeueInputBuffer(TIMEOUT_US)
                        if (inIdx >= 0) {
                            val inBuf: ByteBuffer? = codec!!.getInputBuffer(inIdx)
                            inBuf?.clear()
                            val maxRead = minOf(chunk.size, inBuf?.remaining() ?: 0)
                            val readCount = if (maxRead > 0) fis.read(chunk, 0, maxRead) else -1
                            if (readCount <= 0) {
                                codec!!.queueInputBuffer(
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
                                codec!!.queueInputBuffer(inIdx, 0, readCount, ptsUs, 0)
                                totalFramesRead += (readCount / frameSize).toLong()
                            }
                        }
                    }

                    val outIdx = codec!!.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer!!.addTrack(codec!!.outputFormat)
                                muxer!!.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec!!.getOutputBuffer(outIdx)
                            val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && bufferInfo.size > 0 && outBuf != null && muxerStarted) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer!!.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                            codec!!.releaseOutputBuffer(outIdx, false)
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

    private fun readIntLE(buf: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(buf, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun readShortLE(buf: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(buf, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
}
