package com.krillion.recorder

import com.krillion.recorder.model.ChapterBookmark
import com.krillion.recorder.model.RecorderDatabase
import com.krillion.recorder.model.RecorderJsonCodec
import com.krillion.recorder.model.RecorderSettings
import com.krillion.recorder.model.RecordingEntry
import com.krillion.recorder.model.RecordingFormat
import com.krillion.recorder.model.WavAudioEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class RecorderEngineTest {
    @Test
    fun wavHeaderAndTrimPreservePcmDuration() {
        val sampleRate = 16000
        val pcmSamples = ShortArray(sampleRate * 2) { idx -> ((idx % 100) * 100).toShort() }
        val pcmBytes = ByteArray(pcmSamples.size * 2)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcmSamples)

        val header = WavAudioEngine.buildHeader(pcmBytes.size.toLong(), sampleRateHz = sampleRate, channels = 1)
        assertEquals(44, header.size)
        assertEquals('R'.code.toByte(), header[0])
        assertEquals('W'.code.toByte(), header[8])

        val fullWav = ByteArrayOutputStream().apply {
            write(header)
            write(pcmBytes)
        }.toByteArray()

        val trimmed = WavAudioEngine.trimWavBytes(fullWav, startMs = 500L, endMs = 1500L)
        assertNotNull(trimmed)
        val trimmedPcmLen = (trimmed!!.size - WavAudioEngine.HEADER_SIZE_BYTES).toLong()
        assertEquals(1000L, WavAudioEngine.estimateDurationMs(trimmedPcmLen, sampleRate, channels = 1))
    }

    @Test
    fun jsonCodecRoundTripsChaptersAndSettings() {
        val db = RecorderDatabase(
            entries = listOf(
                RecordingEntry(
                    id = "r1",
                    title = "Interview",
                    fileName = "rec_1.wav",
                    format = RecordingFormat.WAV,
                    sampleRateHz = 48000,
                    durationMs = 45000L,
                    sizeBytes = 4_320_044L,
                    chapters = listOf(ChapterBookmark(id = "c1", label = "Intro", positionMs = 2000L)),
                    waveformPreview = listOf(0.2f, 0.7f, 0.4f),
                ),
            ),
            settings = RecorderSettings(
                format = RecordingFormat.M4A,
                sampleRateHz = 48000,
                gainMultiplier = 1.5f,
                playbackSpeed = 1.25f,
            ),
        )
        val decoded = RecorderJsonCodec.decode(RecorderJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(RecordingFormat.M4A, decoded!!.settings.format)
        assertEquals(1, decoded.entries.size)
        assertEquals("Intro", decoded.entries.first().chapters.first().label)
    }

    @Test
    fun supportsAllFormatsWithApiGateAndJsonRoundTrip() {
        val api28 = RecordingFormat.availableFormats(28)
        assertFalse(api28.contains(RecordingFormat.OGG))
        assertEquals(3, api28.size)

        val api29 = RecordingFormat.availableFormats(29)
        assertTrue(api29.contains(RecordingFormat.OGG))
        assertEquals(4, api29.size)

        listOf(RecordingFormat.OGG, RecordingFormat.AAC).forEach { fmt ->
            val db = RecorderDatabase(
                entries = listOf(
                    RecordingEntry(
                        id = "id_${fmt.name}",
                        title = "Sample ${fmt.label}",
                        fileName = "sample.${fmt.extension}",
                        format = fmt,
                        sampleRateHz = 16000,
                        durationMs = 5000L,
                        sizeBytes = 12345L,
                        isCallRecording = true,
                    ),
                ),
                settings = RecorderSettings(format = fmt),
            )
            val decoded = RecorderJsonCodec.decode(RecorderJsonCodec.encode(db))
            assertNotNull(decoded)
            assertEquals(fmt, decoded!!.settings.format)
            assertEquals(fmt, decoded.entries.first().format)
            assertTrue(decoded.entries.first().isCallRecording)
        }
    }

    @Test
    fun trashExpirationSeparatesOldEntries() {
        val now = 100L * 24L * 60L * 60L * 1000L
        val old = RecordingEntry(
            title = "Old",
            fileName = "old.wav",
            format = RecordingFormat.WAV,
            sampleRateHz = 44100,
            durationMs = 1000L,
            sizeBytes = 100L,
            trashedAtMillis = now - WavAudioEngine.TRASH_RETENTION_MS - 1000L,
        )
        val recent = RecordingEntry(
            title = "Recent",
            fileName = "recent.wav",
            format = RecordingFormat.WAV,
            sampleRateHz = 44100,
            durationMs = 1000L,
            sizeBytes = 100L,
            trashedAtMillis = now - 1000L,
        )
        val (kept, expired) = WavAudioEngine.partitionExpiredTrash(listOf(old, recent), now)
        assertEquals(1, kept.size)
        assertEquals(1, expired.size)
        assertTrue(expired.first().title == "Old")
    }

    @Test
    fun streamingTrimMatchesInMemoryTrimAtFrameBoundaries() {
        val source = java.io.File.createTempFile("input", ".wav")
        val target = java.io.File.createTempFile("output", ".wav")
        try {
            val pcm = ByteArray(44100 * 4 * 3) { it.toByte() }
            val original = WavAudioEngine.buildHeader(pcm.size.toLong(), 44100, 2) + pcm
            source.writeBytes(original)
            val expected = WavAudioEngine.trimWavBytes(original, 117, 2499)
            assertNotNull(WavAudioEngine.trimWavFile(source, target, 117, 2499))
            org.junit.Assert.assertArrayEquals(expected, target.readBytes())
            org.junit.Assert.assertNull(WavAudioEngine.trimWavFile(source, target, 800, 700))
            org.junit.Assert.assertArrayEquals(expected, target.readBytes())
        } finally {
            source.delete()
            target.delete()
        }
    }
}
