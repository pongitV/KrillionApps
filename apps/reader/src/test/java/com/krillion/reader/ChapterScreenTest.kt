package com.krillion.reader

import android.app.Application
import android.graphics.Bitmap
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.krillion.reader.model.MangaReadingMode
import com.krillion.reader.model.ReaderChapter
import com.krillion.reader.model.ReaderWork
import com.krillion.reader.ui.MangaChapterViewerScreen
import com.krillion.reader.ui.ViewerOptions
import com.krillion.reader.ui.ViewOption
import com.krillion.reader.ui.ReaderSettingsContent
import com.krillion.reader.ui.ReaderBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Protocol
import com.krillion.reader.data.ReaderRepository
import com.krillion.reader.widget.ReaderWidgetProvider
import com.krillion.reader.ui.WorkDetailScreen
import com.krillion.reader.model.LibraryItemType
import com.krillion.core.designsystem.locale.LocalAppResources
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import okhttp3.OkHttpClient
import okhttp3.Headers
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ChapterScreenTest {
    @Test fun crashReportIsOfferedOnlyOnceAndIncludesTheReadingStage() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        ReaderCrashLog.chapterStage = "loading page list"
        try {
            ReaderCrashLog.write(context, IllegalStateException("test failure"))
            val report = requireNotNull(ReaderCrashLog.pending(context))
            assertTrue(report.contains("loading page list"))
            assertTrue(report.contains("test failure"))
            assertNull(ReaderCrashLog.pending(context))
        } finally {
            ReaderCrashLog.chapterStage = null
            ReaderCrashLog.clear(context)
        }
    }

    @Test fun opensRemoteChapterAtSavedPage() {
        open(MangaReadingMode.RTL)
        open(MangaReadingMode.LTR)
        open(MangaReadingMode.WEBTOON)
        open(MangaReadingMode.SINGLE_VERTICAL)
        open(MangaReadingMode.GAPPED)
    }

    @Test fun rotationIsPerSeriesAndFiltersAreShared() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        val opts = ViewerOptions(context, "one")
        opts[ViewOption.ROTATION] = 4
        opts[ViewOption.BLUE] = 112
        assertEquals(4, ViewerOptions(context, "one")[ViewOption.ROTATION])
        val other = ViewerOptions(context, "two")
        assertEquals(0, other[ViewOption.ROTATION])
        assertEquals(112, other[ViewOption.BLUE])
    }

    @Test fun settingsAndBothSeekbarsCanBeDisplayed() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val opts = ViewerOptions(activity, "menu")
        val tab = mutableStateOf(-1)
        val displayed = mutableSetOf<Int>()
        val side = mutableStateOf(false)
        val chapter = ReaderChapter("ch", "Chapter")
        val work = ReaderWork(title = "Series", chapters = listOf(chapter))
        activity.setContent {
            CompositionLocalProvider(LocalAppResources provides activity.resources) {
                Box(Modifier.fillMaxSize()) {
                    ReaderBars(work, chapter, 11, 60, null, null, true, side.value, ViewOption.CROP, false,
                        opts, {}, {}, {}, {}, {})
                    if (tab.value >= 0) androidx.compose.runtime.key(tab.value) {
                        ReaderSettingsContent(opts, null, {}, tab.value)
                        androidx.compose.runtime.SideEffect { displayed.add(tab.value) }
                    }
                }
            }
        }
        val main = shadowOf(Looper.getMainLooper())
        main.idleFor(Duration.ofMillis(120))
        side.value = true
        main.idleFor(Duration.ofMillis(120))
        for (i in 0..2) {
            tab.value = i
            main.idleFor(Duration.ofMillis(150))
        }
        assertEquals(setOf(0, 1, 2), displayed)
        tab.value = -1
        main.idleFor(Duration.ofMillis(150))
        controller.pause().stop().destroy()
        main.idleFor(Duration.ofMillis(100))
    }

    private fun open(mode: MangaReadingMode) {
        val bytes = ByteArrayOutputStream().also {
            Bitmap.createBitmap(300, 500, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        val source = object : HttpSource() {
            override val name = "Example"
            @Suppress("OVERRIDE_DEPRECATION")
            override val lang = "en"
            override val baseUrl = "https://example.invalid"
            override val supportsLatest = false
            override suspend fun getPageList(chapter: SChapter) =
                List(60) { Page(it, imageUrl = "$baseUrl/$it.png") }
            override val headers = Headers.Builder().build()
            override val client = OkHttpClient.Builder().addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body(bytes.toResponseBody()).build()
            }.build()
        }
        val chapter = ReaderChapter("/chapter", "Chapter", lastPageRead = 11)
        val work = ReaderWork(title = "Example", chapters = listOf(chapter), type = LibraryItemType.EXTENSION_MANGA)
        var progress: Triple<Int, Int, Boolean>? = null
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val repository = ReaderRepository.getInstance(activity)
        repository.upsertWork(work)
        val main = shadowOf(Looper.getMainLooper())
        val opened = mutableStateOf<ReaderChapter?>(null)
        lateinit var select: (ReaderChapter) -> Unit
        activity.setContent {
            CompositionLocalProvider(LocalAppResources provides activity.resources) {
                if (opened.value == null) {
                    select = { opened.value = it }
                    WorkDetailScreen(
                        work, emptyList(), { url, n -> repository.rememberPageCount(work.id, url, n) },
                        emptyList(), source, isRefreshing = false, downloadingChapterUrl = null,
                        onToggleLibrary = {}, onToggleShelf = {}, onRefreshFromSource = {},
                        onOpenWebView = {}, onOpenLocalDocument = {}, onReadChapter = select,
                        onToggleChapterRead = {}, onToggleChapterBookmark = {}, onDownloadChapter = {},
                        onDeleteWork = {}, onBack = {},
                    )
                } else {
                    MangaChapterViewerScreen(
                        work, opened.value, null, source, mode, {},
                        { page, total, read ->
                            repository.updateChapterProgress(work.id, chapter.url, page, total, read)
                            ReaderWidgetProvider.requestUpdate(activity)
                            progress = Triple(page, total, read)
                        }, {},
                    )
                }
            }
        }
        // The info screen must resolve the total from the source before opening the reader.
        fun saved() = repository.database.value.works.first { it.id == work.id }.chapters.single()
        for (frame in 1..300) {
            main.idleFor(Duration.ofMillis(20))
            if (saved().totalPages != 0) break
            Thread.sleep(5)
        }
        assertEquals(60, saved().totalPages)
        assertEquals(11, saved().lastPageRead)
        assertNull(progress)
        select(chapter)
        for (frame in 1..300) {
            main.idleFor(Duration.ofMillis(20))
            if (progress != null) break
            Thread.sleep(5)
        }
        assertEquals(mode.name, Triple(11, 60, false), progress)
        controller.pause().stop().destroy()
        main.idleFor(Duration.ofMillis(100))
    }
}
