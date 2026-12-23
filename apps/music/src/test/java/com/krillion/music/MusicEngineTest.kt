package com.krillion.music

import com.krillion.core.common.KrillionFilterItem
import com.krillion.music.data.OnlineMetadataClient
import com.krillion.music.dsp.AutoEqParser
import com.krillion.music.dsp.DspConfig
import com.krillion.music.dsp.HiResDspProcessor
import com.krillion.music.dsp.ParametricBand
import com.krillion.music.dsp.ParametricFilterType
import com.krillion.music.dsp.ReplayGainParser
import com.krillion.music.model.AbRepeatEngine
import com.krillion.music.model.AudioTrackItem
import com.krillion.music.model.EqPresetId
import com.krillion.music.model.LrcParser
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.MusicFilterEngine
import com.krillion.music.model.MusicJsonCodec
import com.krillion.music.model.MusicPlaylist
import com.krillion.music.model.MusicQueue
import com.krillion.music.model.PlaybackOrderEngine
import com.krillion.music.model.PlaylistCodec
import com.krillion.music.model.RepeatMode
import com.krillion.music.model.TrackMetadataResolver
import com.krillion.music.model.TrackTagOverride
import com.krillion.music.model.defaultMusicFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

class MusicEngineTest {
    @Test
    fun parsesSyncedLrcTimestampsAndFindsActiveLine() {
        val raw = """
            [00:10.50]First verse line
            [00:05.00][00:25.00]Chorus hook
            [01:02.125]Bridge line
        """.trimIndent()
        val lines = LrcParser.parse(raw)
        assertEquals(4, lines.size)
        assertEquals(5_000L, lines[0].timeMs)
        assertEquals(10_500L, lines[1].timeMs)
        assertEquals(62_125L, lines[3].timeMs)
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 15_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 25_000L))
    }

    @Test
    fun evaluatesAbRepeatMusicFiltersAndRoundTripsJson() {
        assertTrue(AbRepeatEngine.shouldLoopBack(12_000L, 4_000L, 12_000L))
        assertFalse(AbRepeatEngine.shouldLoopBack(8_000L, 4_000L, 12_000L))
        assertFalse(AbRepeatEngine.shouldLoopBack(15_000L, 12_000L, 4_000L))

        val flac = AudioTrackItem("content://1", "Symphony", "Artist", "Album", "Classical", 400_000L, 35_000_000L, "audio/flac")
        val filters = defaultMusicFilters()
        assertTrue(MusicFilterEngine.matches(flac, listOf("fav"), isFavorite = true, savedPosMs = 5000L, filters.first { it.id == "favorites" }))
        assertTrue(MusicFilterEngine.matches(flac, emptyList(), false, 0L, filters.first { it.id == "long" }))
        assertTrue(MusicFilterEngine.matches(flac, emptyList(), false, 0L, filters.first { it.id == "lossless" }))
        assertTrue(MusicFilterEngine.matches(flac, emptyList(), false, 5000L, filters.first { it.id == "resumable" }))
        assertFalse(MusicFilterEngine.matches(flac, emptyList(), false, 0L, KrillionFilterItem("short", "Short", "dur_min:<2")))

        val db = MusicDatabase(
            queues = listOf(MusicQueue("q1", "Workout", listOf("content://1"))),
            activeQueueId = "q1",
            eqPreset = EqPresetId.ROCK,
            lyricsByUri = mapOf("content://1" to "[00:01.00]Hello"),
        )
        val decoded = MusicJsonCodec.decode(MusicJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals("q1", decoded?.activeQueueId)
        assertEquals(EqPresetId.ROCK, decoded?.eqPreset)
        assertEquals("[00:01.00]Hello", decoded?.lyricsByUri?.get("content://1"))
    }

    @Test
    fun hiResDspProcessesFlatBoostLimiterBalanceAndBitPerfectBypass() {
        val sampleRate = 48_000
        val frames = 2048
        val original = FloatArray(frames * 2) { i ->
            val frame = i / 2
            (0.4 * sin(2.0 * PI * 62.0 * frame / sampleRate)).toFloat()
        }

        // 1. Flat passthrough
        val flat = original.copyOf()
        val flatDsp = HiResDspProcessor(sampleRate, 2)
        flatDsp.updateConfig(DspConfig(eqEnabled = false, preampDb = 0f, replayGainEnabled = false, limiterEnabled = false))
        flatDsp.processInterleaved(flat, flat.size)
        for (i in flat.indices) {
            assertEquals(original[i], flat[i], 1e-6f)
        }

        // 2. 62 Hz bass boost (+10 dB) increases RMS energy
        val boosted = original.copyOf()
        val boostDsp = HiResDspProcessor(sampleRate, 2)
        boostDsp.updateConfig(
            DspConfig(
                eqEnabled = true,
                bands10Db = listOf(0f, 10f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
                limiterEnabled = false,
            ),
        )
        boostDsp.processInterleaved(boosted, boosted.size)
        val origRms = rms(original)
        val boostRms = rms(boosted)
        assertTrue("Expected boosted RMS ($boostRms) > original RMS ($origRms)", boostRms > origRms * 1.8)

        // 3. Soft-knee limiter clamps +12 dB full-scale signal within [-1f, 1f]
        val loud = FloatArray(256) { if (it % 2 == 0) 0.99f else -0.99f }
        val limiterDsp = HiResDspProcessor(sampleRate, 2)
        limiterDsp.updateConfig(DspConfig(preampDb = 12f, limiterEnabled = true))
        limiterDsp.processInterleaved(loud, loud.size)
        assertTrue(loud.all { it in -1f..1f })

        // 4. Stereo balance -1f mutes right channel while preserving left
        val balBuf = FloatArray(100) { 0.5f }
        val balDsp = HiResDspProcessor(sampleRate, 2)
        balDsp.updateConfig(DspConfig(balance = -1f, limiterEnabled = false))
        balDsp.processInterleaved(balBuf, balBuf.size)
        assertEquals(0.5f, balBuf[0], 1e-5f)
        assertEquals(0f, balBuf[1], 1e-5f)

        // 5. Bit-perfect bypass keeps samples bit-exact
        val bypassBuf = original.copyOf()
        val bypassDsp = HiResDspProcessor(sampleRate, 2)
        bypassDsp.updateConfig(
            DspConfig(
                eqEnabled = true,
                bands10Db = List(10) { 12f },
                preampDb = 12f,
                balance = -1f,
                bypassForBitPerfect = true,
            ),
        )
        bypassDsp.processInterleaved(bypassBuf, bypassBuf.size)
        for (i in bypassBuf.indices) {
            assertEquals(original[i], bypassBuf[i], 0f)
        }
    }

    @Test
    fun parsesReplayGainVorbisAndId3Tags() {
        val vorbis = "fLaC....ARTIST=Test\u0000REPLAYGAIN_TRACK_GAIN=-6.42 dB\u0000REPLAYGAIN_TRACK_PEAK=0.98123\u0000".toByteArray(Charsets.ISO_8859_1)
        val vorbisInfo = ReplayGainParser.parseFromHeaderBytes(vorbis)
        assertNotNull(vorbisInfo)
        assertEquals(-6.42f, vorbisInfo!!.trackGainDb, 0.001f)
        assertEquals(0.98123f, vorbisInfo.trackPeak!!, 0.0001f)

        val id3 = "ID3...TXXX...REPLAYGAIN_TRACK_GAIN\u0000+2.15 dB\u0000".toByteArray(Charsets.ISO_8859_1)
        val id3Info = ReplayGainParser.parseFromHeaderBytes(id3)
        assertNotNull(id3Info)
        assertEquals(2.15f, id3Info!!.trackGainDb, 0.001f)

        assertNull(ReplayGainParser.parseFromHeaderBytes("no replaygain tag here".toByteArray(Charsets.ISO_8859_1)))
    }

    @Test
    fun roundTripsHiResDspConfigAndSupportsLegacyJson() {
        val bands10 = listOf(3.5f, 3.0f, 1.5f, 0f, -0.5f, 0f, 1.5f, 2.5f, 1.5f, 0.5f)
        val db = MusicDatabase(
            eqPreset = EqPresetId.HARMAN,
            eqEnabled = true,
            hiResEngineEnabled = true,
            bitPerfectUsbDac = true,
            replayGainEnabled = false,
            limiterEnabled = true,
            crossfeedEnabled = true,
            preampDb = -2.5f,
            balance = 0.25f,
            customEq10BandsDb = bands10,
        )
        val decoded = MusicJsonCodec.decode(MusicJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(EqPresetId.HARMAN, decoded!!.eqPreset)
        assertTrue(decoded.hiResEngineEnabled)
        assertTrue(decoded.bitPerfectUsbDac)
        assertFalse(decoded.replayGainEnabled)
        assertTrue(decoded.limiterEnabled)
        assertTrue(decoded.crossfeedEnabled)
        assertEquals(-2.5f, decoded.preampDb, 0.001f)
        assertEquals(0.25f, decoded.balance, 0.001f)
        assertEquals(10, decoded.customEq10BandsDb.size)
        assertEquals(3.5f, decoded.customEq10BandsDb[0], 0.001f)

        val defaults = MusicDatabase()
        assertTrue(defaults.hiResEngineEnabled)
        assertTrue(defaults.bitPerfectUsbDac)
        assertTrue(defaults.replayGainEnabled)
        assertTrue(defaults.limiterEnabled)
        assertTrue(defaults.ditherEnabled)
        assertTrue(defaults.dopOutputEnabled)
        assertEquals(1, defaults.audioDefaultsVersion)

        val legacyJson = """{"activeQueueId":"main","eqPreset":"FLAT","eqEnabled":false,"bassBoostStrength":0}"""
        val legacy = MusicJsonCodec.decode(legacyJson)
        assertNotNull(legacy)
        assertTrue(legacy!!.hiResEngineEnabled)
        assertTrue(legacy.bitPerfectUsbDac)
        assertTrue(legacy.replayGainEnabled)
        assertTrue(legacy.limiterEnabled)
        assertTrue(legacy.ditherEnabled)
        assertTrue(legacy.dopOutputEnabled)
        assertEquals(0, legacy.audioDefaultsVersion)
        assertEquals(10, legacy.customEq10BandsDb.size)
        assertFalse(legacy.shuffleEnabled)
        assertEquals(RepeatMode.OFF, legacy.repeatMode)
    }

    @Test
    fun resolvesShuffleAndRepeatPlaybackOrder() {
        assertEquals(1, PlaybackOrderEngine.resolveNextIndex(0, 3, RepeatMode.OFF, shuffleEnabled = false))
        assertNull(PlaybackOrderEngine.resolveNextIndex(2, 3, RepeatMode.OFF, shuffleEnabled = false))
        assertEquals(0, PlaybackOrderEngine.resolveNextIndex(2, 3, RepeatMode.ALL, shuffleEnabled = false))
        assertEquals(1, PlaybackOrderEngine.resolveNextIndex(1, 3, RepeatMode.ONE, shuffleEnabled = true))

        val shuffled = PlaybackOrderEngine.resolveNextIndex(1, 5, RepeatMode.OFF, shuffleEnabled = true, randomSeed = 42L)
        assertNotNull(shuffled)
        assertTrue(shuffled!! in 0..4 && shuffled != 1)

        assertEquals(0, PlaybackOrderEngine.resolvePreviousIndex(1, 3, RepeatMode.OFF))
        assertEquals(0, PlaybackOrderEngine.resolvePreviousIndex(0, 3, RepeatMode.OFF))
        assertEquals(2, PlaybackOrderEngine.resolvePreviousIndex(0, 3, RepeatMode.ALL))
        assertEquals(2, PlaybackOrderEngine.resolvePreviousIndex(2, 3, RepeatMode.ONE))
    }

    @Test
    fun appliesTagOverridesAndGroupsLibrary() {
        val rawA = AudioTrackItem("content://a", "Old Title", "Artist B", "Album Z", "Rock", 180_000L, 1L, "audio/flac", trackNumber = 2)
        val rawB = AudioTrackItem("content://b", "Intro", "Artist A", "Album Z", "Rock", 90_000L, 1L, "audio/flac", trackNumber = 1)
        val editedA = TrackMetadataResolver.applyOverride(
            rawA,
            TrackTagOverride(title = "New Title", genre = "Alt Rock", year = 2024),
        )
        assertEquals("New Title", editedA.title)
        assertEquals("Alt Rock", editedA.genre)
        assertEquals(2024, editedA.year)
        assertEquals("Artist B", editedA.artist)

        val albums = TrackMetadataResolver.groupByAlbum(listOf(editedA, rawB))
        assertEquals(listOf("Intro", "New Title"), albums["Album Z"]?.map { it.title })
        assertEquals(2, TrackMetadataResolver.groupByArtist(listOf(editedA, rawB)).size)
        assertEquals(1, TrackMetadataResolver.groupByFolder(listOf(editedA, rawB)).size)
    }

    @Test
    fun exportsAndImportsM3u8AndSpotifyCsv() {
        val t1 = AudioTrackItem("content://1", "Café del Mar", "Energy 52", "Classics", "Electronic", 300_000L, 1L, "audio/flac")
        val t2 = AudioTrackItem("content://2", "Time", "Pink Floyd", "Dark Side", "Rock", 413_000L, 1L, "audio/flac")
        val library = listOf(t1, t2)

        val m3u8 = PlaylistCodec.exportM3u8("Favorites", library)
        assertTrue(m3u8.startsWith("#EXTM3U"))
        val importedM3u = PlaylistCodec.parseM3u8(m3u8, library)
        assertEquals(listOf("content://1", "content://2"), importedM3u)

        val spotifyCsv = """
            "Track Name","Artist Name(s)","Album Name"
            "Cafe del Mar","Energy 52","Classics"
            "Time","Pink Floyd, David Gilmour","The Dark Side of the Moon"
            "Missing Song","Unknown Band","Nowhere"
        """.trimIndent()
        val result = PlaylistCodec.importSpotifyCsv(spotifyCsv, library)
        assertEquals(3, result.totalRows)
        assertEquals(2, result.matchedCount)
        assertEquals(listOf("content://1", "content://2"), result.matchedUris)
    }

    @Test
    fun roundTripsPlaylistsTagOverridesAndPlaybackModes() {
        val db = MusicDatabase(
            playlists = listOf(MusicPlaylist("p1", "Road Trip", listOf("content://1", "content://2"))),
            tagOverrides = mapOf("content://1" to TrackTagOverride(title = "Remaster", artist = "Band", year = 2025, trackNumber = 3)),
            shuffleEnabled = true,
            repeatMode = RepeatMode.ALL,
        )
        val decoded = MusicJsonCodec.decode(MusicJsonCodec.encode(db))
        assertNotNull(decoded)
        assertTrue(decoded!!.shuffleEnabled)
        assertEquals(RepeatMode.ALL, decoded.repeatMode)
        assertEquals("Road Trip", decoded.playlists.firstOrNull()?.name)
        assertEquals(listOf("content://1", "content://2"), decoded.playlists.firstOrNull()?.trackUris)
        assertEquals("Remaster", decoded.tagOverrides["content://1"]?.title)
        assertEquals(2025, decoded.tagOverrides["content://1"]?.year)
        assertEquals(3, decoded.tagOverrides["content://1"]?.trackNumber)
    }

    @Test
    fun parsesAutoEqProfileAndRunsParametricShelves() {
        val raw = """
            Preamp: -4.2 dB
            Filter 1: ON LSC Fc 105 Hz Gain 4.0 dB Q 0.70
            Filter 2: ON PK Fc 2500 Hz Gain -3.5 dB Q 2.10
            Filter 3: ON HSC Fc 10000 Hz Gain 2.0 dB Q 0.71
            Filter 4: OFF PK Fc 500 Hz Gain 6.0 dB Q 1.00
        """.trimIndent()
        val profile = AutoEqParser.parse(raw, "HD600")
        assertNotNull(profile)
        assertEquals("HD600", profile!!.name)
        assertEquals(-4.2f, profile.preampDb, 0.001f)
        assertEquals(4, profile.bands.size)
        assertEquals(ParametricFilterType.LOW_SHELF, profile.bands[0].type)
        assertEquals(ParametricFilterType.PEAKING, profile.bands[1].type)
        assertEquals(ParametricFilterType.HIGH_SHELF, profile.bands[2].type)
        assertFalse(profile.bands[3].enabled)

        val sr = 48_000
        val bassWave = FloatArray(2048 * 2) { i ->
            (0.3 * sin(2.0 * PI * 60.0 * (i / 2) / sr)).toFloat()
        }
        val boosted = bassWave.copyOf()
        val dsp = HiResDspProcessor(sr, 2)
        dsp.updateConfig(
            DspConfig(
                eqEnabled = true,
                parametricBands = listOf(ParametricBand(105f, 8f, 0.7f, ParametricFilterType.LOW_SHELF, true)),
                limiterEnabled = false,
            ),
        )
        dsp.processInterleaved(boosted, boosted.size)
        assertTrue(rms(boosted) > rms(bassWave) * 1.5)
    }

    @Test
    fun parsesLrcLibAndMusicBrainzResponsesAndRoundTripsNewFields() {
        val lrcGet = """{"syncedLyrics":"[00:12.00]Hello world","plainLyrics":"Hello world"}"""
        val lrcRes = OnlineMetadataClient.parseLrcLibJson(lrcGet)
        assertEquals("[00:12.00]Hello world", lrcRes?.syncedLyrics)

        val lrcSearch = """[{"id":1,"syncedLyrics":"[00:05.50]Found","plainLyrics":"Found"}]"""
        assertEquals("[00:05.50]Found", OnlineMetadataClient.parseLrcLibJson(lrcSearch)?.syncedLyrics)

        val mbJson = """
            {
              "recordings": [
                {
                  "title": "505",
                  "artist-credit": [{"name": "Arctic Monkeys"}],
                  "releases": [{"id": "mbid-123", "title": "Favourite Worst Nightmare", "date": "2007-04-23"}],
                  "tags": [{"name": "indie rock"}]
                }
              ]
            }
        """.trimIndent()
        val matches = OnlineMetadataClient.parseMusicBrainzJson(mbJson)
        assertEquals(1, matches.size)
        assertEquals("505", matches[0].title)
        assertEquals("Arctic Monkeys", matches[0].artist)
        assertEquals("Favourite Worst Nightmare", matches[0].album)
        assertEquals(2007, matches[0].year)
        assertEquals("Indie rock", matches[0].genre)
        assertEquals("mbid-123", matches[0].releaseMbid)

        val db = MusicDatabase(
            autoEqName = "HD600",
            parametricBands = listOf(ParametricBand(105f, 4.0f, 0.7f, ParametricFilterType.LOW_SHELF, true)),
            customCoverPaths = mapOf("content://1" to "/data/user/0/com.krillion.music/files/cover_art/abc.jpg"),
        )
        val decoded = MusicJsonCodec.decode(MusicJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals("HD600", decoded!!.autoEqName)
        assertEquals(1, decoded.parametricBands.size)
        assertEquals(ParametricFilterType.LOW_SHELF, decoded.parametricBands[0].type)
        assertEquals("/data/user/0/com.krillion.music/files/cover_art/abc.jpg", decoded.customCoverPaths["content://1"])
    }

    @Test
    fun resolvesSmartPlaylistsAndDeterministicWaveformBars() {
        val t1 = AudioTrackItem(
            uriString = "content://1",
            title = "FLAC Long",
            artist = "A",
            album = "X",
            folderName = "Music",
            durationMs = 7 * 60_000L,
            sizeBytes = 100L,
            mimeType = "audio/flac",
        )
        val t2 = AudioTrackItem(
            uriString = "content://2",
            title = "MP3 Short",
            artist = "B",
            album = "Y",
            folderName = "Music",
            durationMs = 3 * 60_000L,
            sizeBytes = 50L,
            mimeType = "audio/mpeg",
        )
        val db = MusicDatabase(
            favoriteUris = listOf("content://2"),
            tagOverrides = mapOf("content://1" to TrackTagOverride(title = "Edited")),
        )
        val tracks = listOf(t1, t2)
        assertEquals(listOf("content://2"), com.krillion.music.model.SmartPlaylistEngine.resolveSmartPlaylist(com.krillion.music.model.SmartPlaylistKind.FAVORITES, tracks, db).map { it.uriString })
        assertEquals(listOf("content://1"), com.krillion.music.model.SmartPlaylistEngine.resolveSmartPlaylist(com.krillion.music.model.SmartPlaylistKind.LOSSLESS_HIRES, tracks, db).map { it.uriString })
        assertEquals(listOf("content://1"), com.krillion.music.model.SmartPlaylistEngine.resolveSmartPlaylist(com.krillion.music.model.SmartPlaylistKind.LONG_TRACKS, tracks, db).map { it.uriString })
        assertEquals(listOf("content://1"), com.krillion.music.model.SmartPlaylistEngine.resolveSmartPlaylist(com.krillion.music.model.SmartPlaylistKind.EDITED_TAGS, tracks, db).map { it.uriString })

        val barsA = com.krillion.music.model.SmartPlaylistEngine.buildWaveformBars("content://1", 24)
        val barsB = com.krillion.music.model.SmartPlaylistEngine.buildWaveformBars("content://1", 24)
        assertEquals(24, barsA.size)
        assertEquals(barsA, barsB)
        assertTrue(barsA.all { it in 0.2f..1.0f })
    }

    private fun rms(samples: FloatArray): Double {
        var sumSq = 0.0
        for (s in samples) sumSq += s.toDouble() * s.toDouble()
        return sqrt(sumSq / samples.size)
    }
}
