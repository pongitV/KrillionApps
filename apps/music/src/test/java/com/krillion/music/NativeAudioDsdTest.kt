package com.krillion.music

import com.krillion.music.nativeaudio.DsdContainer
import com.krillion.music.nativeaudio.DsdParser
import com.krillion.music.nativeaudio.KrillionNativeAudio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class NativeAudioDsdTest {
    @Test
    fun parsesDsfHeader() {
        val buf = ByteBuffer.allocate(92).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("DSD ".toByteArray(Charsets.US_ASCII)) // 0..3
        buf.putLong(28L) // 4..11 chunk size
        buf.putLong(1000L) // 12..19 file size
        buf.putLong(0L) // 20..27 metadata ptr
        buf.put("fmt ".toByteArray(Charsets.US_ASCII)) // 28..31
        buf.putLong(52L) // 32..39
        buf.putInt(1) // 40..43 format version
        buf.putInt(0) // 44..47 format id
        buf.putInt(2) // 48..51 channel type
        buf.putInt(2) // 52..55 channel count
        buf.putInt(2_822_400) // 56..59 sample rate (DSD64)
        buf.putInt(1) // 60..63 bits per sample (LSB first)
        buf.putLong(4096L) // 64..71? Actually sample count at 64..71, block size at 72..75; wait parser reads 68
        buf.putInt(4096) // 72..75
        buf.putInt(0) // 76..79
        buf.put("data".toByteArray(Charsets.US_ASCII)) // 80..83
        buf.putLong(1012L) // 84..91

        val meta = DsdParser.parseHeader(buf.array())
        assertNotNull(meta)
        assertEquals(DsdContainer.DSF, meta!!.container)
        assertEquals(2_822_400, meta.sampleRateHz)
        assertEquals(2, meta.channelCount)
        assertTrue(meta.lsbFirst)
        assertEquals(1000L, meta.dataSizeBytes)
    }

    @Test
    fun parsesDffHeader() {
        val fsChunk = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
            .put("FS  ".toByteArray(Charsets.US_ASCII))
            .putLong(4L)
            .putInt(5_644_800) // DSD128
            .array()
        val chnlChunk = ByteBuffer.allocate(14).order(ByteOrder.BIG_ENDIAN)
            .put("CHNL".toByteArray(Charsets.US_ASCII))
            .putLong(2L)
            .putShort(2)
            .array()
        val propPayload = "SND ".toByteArray(Charsets.US_ASCII) + fsChunk + chnlChunk
        val propChunk = ByteBuffer.allocate(12 + propPayload.size).order(ByteOrder.BIG_ENDIAN)
            .put("PROP".toByteArray(Charsets.US_ASCII))
            .putLong(propPayload.size.toLong())
            .put(propPayload)
            .array()
        val dsdChunk = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN)
            .put("DSD ".toByteArray(Charsets.US_ASCII))
            .putLong(2048L)
            .array()
        val total = ByteBuffer.allocate(16 + propChunk.size + dsdChunk.size).order(ByteOrder.BIG_ENDIAN)
            .put("FRM8".toByteArray(Charsets.US_ASCII))
            .putLong((4 + propChunk.size + dsdChunk.size).toLong())
            .put("DSD ".toByteArray(Charsets.US_ASCII))
            .put(propChunk)
            .put(dsdChunk)
            .array()

        val meta = DsdParser.parseHeader(total)
        assertNotNull(meta)
        assertEquals(DsdContainer.DFF, meta!!.container)
        assertEquals(5_644_800, meta.sampleRateHz)
        assertEquals(2, meta.channelCount)
        assertEquals(2048L, meta.dataSizeBytes)
    }

    @Test
    fun decimatesDsdBytesToFloatAndPacksDoP24Markers() {
        val ones = byteArrayOf(0xFF.toByte(), 0xFF.toByte())
        val pcm = FloatArray(4)
        val produced = KrillionNativeAudio.decimateDsdToFloat(ones, ones.size, true, 8, pcm)
        assertEquals(2, produced)
        assertEquals(1f, pcm[0], 0.001f)
        assertEquals(1f, pcm[1], 0.001f)

        val left = byteArrayOf(0x11, 0x22, 0x33, 0x44)
        val right = byteArrayOf(0x55, 0x66, 0x77, 0x88.toByte())
        val dop = IntArray(4)
        val pairs = KrillionNativeAudio.packDoP24(left, right, 2, true, dop)
        assertEquals(2, pairs)
        assertEquals(0x051122, dop[0])
        assertEquals(0x055566, dop[1])
        assertEquals(0xFA3344, dop[2])
        assertEquals(0xFA7788, dop[3])
    }
}
