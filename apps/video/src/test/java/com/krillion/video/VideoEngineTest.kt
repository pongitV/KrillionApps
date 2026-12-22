package com.krillion.video

import com.krillion.core.common.KrillionFilterItem
import com.krillion.video.model.SubtitleParser
import com.krillion.video.model.VideoDatabase
import com.krillion.video.model.VideoFilterEngine
import com.krillion.video.model.VideoJsonCodec
import com.krillion.video.model.VideoLibraryItem
import com.krillion.video.model.defaultVideoFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoEngineTest {
    @Test
    fun parsesSrtVttAndAssSubtitlesAndAppliesDelayOffset() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,000
            <i>Hello</i> World

            2
            00:00:05,500 --> 00:00:08,000
            Second line
        """.trimIndent()
        val srtCues = SubtitleParser.parse(srt)
        assertEquals(2, srtCues.size)
        assertEquals("Hello World", srtCues[0].text)
        assertEquals(1000L, srtCues[0].startMs)
        assertNotNull(SubtitleParser.findActiveCue(srtCues, 2000L, delayOffsetMs = 0L))
        assertNull(SubtitleParser.findActiveCue(srtCues, 2000L, delayOffsetMs = 1500L))

        val ass = """
            [Events]
            Dialogue: 0,0:00:02.00,0:00:05.50,Default,,0,0,0,,{\pos(320,240)}Line one\NLine two
        """.trimIndent()
        val assCues = SubtitleParser.parse(ass)
        assertEquals(1, assCues.size)
        assertEquals("Line one\nLine two", assCues.first().text)
        assertEquals(2000L, assCues.first().startMs)
    }

    @Test
    fun matchesVideoEditableFiltersAndRoundTripsDatabaseJson() {
        val movie = VideoLibraryItem("content://v1", "Movie_4K.mkv", "Movies", 3_600_000L, 1_000_000_000L, 3840, 2160, "video/x-matroska", 10L)
        val filters = defaultVideoFilters()
        assertTrue(VideoFilterEngine.matches(movie, isFavorite = true, resumeMs = 45_000L, filters.first { it.id == "hd" }))
        assertTrue(VideoFilterEngine.matches(movie, isFavorite = true, resumeMs = 45_000L, filters.first { it.id == "long" }))
        assertTrue(VideoFilterEngine.matches(movie, isFavorite = true, resumeMs = 45_000L, filters.first { it.id == "progress" }))
        assertTrue(VideoFilterEngine.matches(movie, isFavorite = true, resumeMs = 45_000L, filters.first { it.id == "favorites" }))
        assertFalse(VideoFilterEngine.matches(movie, isFavorite = false, resumeMs = 0L, KrillionFilterItem("s", "Short", "dur_min:<5")))

        val db = VideoDatabase(
            favoriteUris = listOf("content://v1"),
            resumePositionsMs = mapOf("content://v1" to 45_000L),
            subtitleFontScale = 1.25f,
            defaultSpeed = 1.5f,
        )
        val decoded = VideoJsonCodec.decode(VideoJsonCodec.encode(db))
        assertNotNull(decoded)
        assertEquals(45_000L, decoded?.resumePositionsMs?.get("content://v1"))
        assertEquals(1.25f, decoded?.subtitleFontScale ?: 0f, 0.01f)
    }
}
