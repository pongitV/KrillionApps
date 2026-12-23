package com.krillion.music

import android.media.AudioFormat
import com.krillion.music.data.AudioTagWriter
import com.krillion.music.data.HiResPcmEngine
import com.krillion.music.data.OnlineMetadataClient
import com.krillion.music.data.SubsonicClient
import com.krillion.music.dsp.FirConvolver
import com.krillion.music.dsp.ReplayGainScanner
import com.krillion.music.dsp.TpdfDither
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.MusicJsonCodec
import com.krillion.music.model.TrackTagOverride
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class AudiophileEnginesTest {
    @Test
    fun tpdfDitherKeepsSignalBoundedAndFinite() {
        val dither = TpdfDither(targetBits = 16, noiseShaping = true)
        val out = (0 until 256).map { i ->
            dither.processSample(sin(i * 0.1).toFloat() * 0.5f, i % 2)
        }
        assertTrue(out.all { it.isFinite() && it in -1f..1f })
        assertTrue(abs(out[10] - sin(10 * 0.1).toFloat() * 0.5f) < 0.01f)
    }

    @Test
    fun firConvolverParsesWav16AndPreservesUnitImpulse() {
        val buf = ByteBuffer.allocate(44 + 8).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + 8)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1) // PCM
        buf.putShort(1) // mono
        buf.putInt(48_000)
        buf.putInt(96_000)
        buf.putShort(2)
        buf.putShort(16)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(8)
        buf.putShort(16384)
        buf.putShort(0)
        buf.putShort(0)
        buf.putShort(0)

        val taps = FirConvolver.parseWavImpulse(buf.array(), maxTaps = 16)
        assertNotNull(taps)
        assertEquals(4, taps!!.size)
        assertEquals(0.5f, taps[0], 0.001f)

        val conv = FirConvolver(floatArrayOf(1f), channelCount = 1)
        assertEquals(0.75f, conv.processSample(0.75f, 0), 0.0001f)
    }

    @Test
    fun replayGainScannerComputesReasonableGains() {
        val loud = FloatArray(1000) { i -> sin(2.0 * PI * i / 50.0).toFloat() }
        val quiet = FloatArray(1000) { i -> sin(2.0 * PI * i / 50.0).toFloat() * 0.01f }

        val loudRes = ReplayGainScanner.computeFromPcm(loud)
        val quietRes = ReplayGainScanner.computeFromPcm(quiet)
        assertTrue(loudRes.gainDb < -10f)
        assertTrue(quietRes.gainDb > 10f)
    }

    @Test
    fun audioTagWriterPatchesMp3AndFlacCleanly() {
        val ov = TrackTagOverride(title = "Song", artist = "Artist", album = "Album", genre = "Rock", year = 2026, trackNumber = 3)
        val mp3Audio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte(), 0x01, 0x02)
        val tag = AudioTagWriter.buildId3v23Tag(ov)
        val patchedMp3 = AudioTagWriter.patchMp3Bytes(mp3Audio, tag)
        assertEquals("ID3", String(patchedMp3, 0, 3, Charsets.US_ASCII))
        assertArrayEquals(mp3Audio, patchedMp3.copyOfRange(tag.size, patchedMp3.size))

        // Re-patching should replace previous ID3 header without duplicating
        val repatched = AudioTagWriter.patchMp3Bytes(patchedMp3, tag)
        assertEquals(patchedMp3.size, repatched.size)

        // Minimal FLAC with STREAMINFO (type 0, isLast=1, 4 bytes payload) + dummy audio bytes
        val flacRaw = byteArrayOf(
            'f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte(),
            0x80.toByte(), 0, 0, 4, 1, 2, 3, 4,
            0xAA.toByte(), 0xBB.toByte(),
        )
        val vorbis = AudioTagWriter.buildVorbisCommentPayload(ov)
        val patchedFlac = AudioTagWriter.patchFlacBytes(flacRaw, vorbis)
        assertNotNull(patchedFlac)
        assertEquals("fLaC", String(patchedFlac!!, 0, 4, Charsets.US_ASCII))
        // STREAMINFO must no longer have isLast bit set
        assertEquals(0, patchedFlac[4].toInt() and 0x80)
        // Dummy audio tail preserved
        assertEquals(0xAA.toByte(), patchedFlac[patchedFlac.size - 2])
        assertEquals(0xBB.toByte(), patchedFlac[patchedFlac.size - 1])
    }

    @Test
    fun subsonicClientBuildsStreamUrlAndParsesSongs() {
        val url = SubsonicClient.buildStreamUrl("http://192.168.1.5:4533/", "alice", "secret", "s1", salt = "abc")
        assertTrue(url.contains("/rest/stream?id=s1&format=raw"))
        assertTrue(url.contains("t=${SubsonicClient.md5Hex("secretabc")}"))

        val json = """
            {
              "subsonic-response": {
                "status": "ok",
                "album": {
                  "name": "Test Album",
                  "song": [
                    {
                      "id": "42",
                      "title": "Lossless Track",
                      "artist": "Test Artist",
                      "duration": 200,
                      "size": 30000000,
                      "suffix": "flac"
                    }
                  ]
                }
              }
            }
        """.trimIndent()
        val songs = SubsonicClient.parseAlbumSongsJson(json, "http://192.168.1.5:4533", "alice", "secret")
        assertEquals(1, songs.size)
        assertEquals("Lossless Track", songs[0].title)
        assertEquals("audio/flac", songs[0].mimeType)
        assertEquals(200_000L, songs[0].durationMs)
    }

    @Test
    fun hiResEngineDownmixesResamplesAndConvertsPcm16Cleanly() {
        // 5.1 -> stereo (2 frames x 6 channels)
        val surround = floatArrayOf(
            0.8f, 0.2f, 0.5f, 0.9f, 0.4f, 0.0f,
            -0.8f, -0.2f, 0.0f, 0.5f, 0.0f, -0.4f,
        )
        val stereo = FloatArray(4)
        val stereoCount = HiResPcmEngine.downmixToStereo(surround, surround.size, 6, stereo)
        assertEquals(4, stereoCount)
        assertTrue(stereo.all { it.isFinite() && it in -1f..1f })
        assertTrue(stereo[0] > stereo[1])

        // 192 kHz -> 48 kHz (8 stereo frames -> 2 stereo frames)
        val hiRes = FloatArray(16) { idx -> (idx / 2).toFloat() / 8f }
        val resampled = FloatArray(8)
        val resCount = HiResPcmEngine.resampleInterleaved(hiRes, hiRes.size, 2, 192_000, 48_000, resampled)
        assertEquals(4, resCount)
        assertEquals(0f, resampled[0], 0.001f)
        assertEquals(0.5f, resampled[2], 0.001f)

        // Float32 -> PCM16 with clamping
        val floats = floatArrayOf(-1.5f, -0.5f, 0f, 0.5f, 1.5f)
        val shorts = ShortArray(5)
        val pcmCount = HiResPcmEngine.floatToPcm16(floats, floats.size, shorts)
        assertEquals(5, pcmCount)
        assertEquals((-32767).toShort(), shorts[0])
        assertEquals(0.toShort(), shorts[2])
        assertEquals(32767.toShort(), shorts[4])
    }

    @Test
    fun verifyDecodedPcmEncodingFixesFloatAndPcm16Mismatches() {
        val frames = 128
        val sampleRate = 44_100.0
        val freq = 440.0

        // Onda senoidal codificada em PCM16 estéreo
        val pcm16Buf = ByteBuffer.allocate(frames * 2 * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freq * i / sampleRate) * 16000.0).toInt().toShort()
            pcm16Buf.putShort(s)
            pcm16Buf.putShort(s)
        }
        pcm16Buf.flip()
        assertEquals(
            AudioFormat.ENCODING_PCM_16BIT,
            HiResPcmEngine.verifyDecodedPcmEncoding(pcm16Buf, AudioFormat.ENCODING_PCM_FLOAT, 2),
        )
        assertEquals(
            AudioFormat.ENCODING_PCM_16BIT,
            HiResPcmEngine.verifyDecodedPcmEncoding(pcm16Buf, AudioFormat.ENCODING_PCM_16BIT, 2),
        )
        assertEquals(0, pcm16Buf.position())

        // Onda senoidal codificada em Float32 estéreo
        val floatBuf = ByteBuffer.allocate(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freq * i / sampleRate) * 0.5).toFloat()
            floatBuf.putFloat(s)
            floatBuf.putFloat(s)
        }
        floatBuf.flip()
        assertEquals(
            AudioFormat.ENCODING_PCM_FLOAT,
            HiResPcmEngine.verifyDecodedPcmEncoding(floatBuf, AudioFormat.ENCODING_PCM_16BIT, 2),
        )
        assertEquals(
            AudioFormat.ENCODING_PCM_FLOAT,
            HiResPcmEngine.verifyDecodedPcmEncoding(floatBuf, AudioFormat.ENCODING_PCM_FLOAT, 2),
        )
        assertEquals(0, floatBuf.position())
    }

    @Test
    fun parsesLyricsOvhFallbackAndRoundTripsAutoLyricsPreference() {
        val ovh = OnlineMetadataClient.parseLyricsOvhJson("""{"lyrics":"Line one\nLine two"}""")
        assertNotNull(ovh)
        assertEquals("Line one\nLine two", ovh?.plainLyrics)

        val dbOff = MusicDatabase(autoFetchLyricsOnline = false)
        val decoded = MusicJsonCodec.decode(MusicJsonCodec.encode(dbOff))
        assertNotNull(decoded)
        assertEquals(false, decoded?.autoFetchLyricsOnline)
    }
}
