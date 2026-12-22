package com.krillion.notes

import com.krillion.notes.data.NotesJsonCodec
import com.krillion.notes.model.ChecklistItem
import com.krillion.notes.model.DrawingStroke
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.NoteFilterEngine
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NoteLinkEngine
import com.krillion.notes.model.NoteMarkdownExporter
import com.krillion.notes.model.NotePinHasher
import com.krillion.notes.model.NoteSortOrder
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NoteTint
import com.krillion.notes.model.NotesDatabase
import com.krillion.notes.model.PageTemplate
import com.krillion.notes.model.StrokePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesEngineTest {
    @Test
    fun roundTripsFullDatabaseThroughJsonCodec() {
        val folder = NoteFolder(
            id = "f1",
            name = "Work \"Notes\"",
            colorArgb = 0xFFFF6D1AL,
            tags = listOf("sprint", "priority"),
            createdAt = 100L,
        )
        val note = NoteItem(
            id = "n1",
            title = "Sprint Plan\nLine 2",
            content = "# Heading\n- **Bold** & `code`",
            folderId = "f1",
            tags = listOf("work", "foss"),
            checklist = listOf(
                ChecklistItem(id = "c1", text = "Write tests", checked = true),
                ChecklistItem(id = "c2", text = "Ship APK", checked = false),
            ),
            strokes = listOf(
                DrawingStroke(
                    id = "s1",
                    tool = DrawingTool.HIGHLIGHTER,
                    colorArgb = 0xFFFDD835L,
                    widthRatio = 0.012f,
                    points = listOf(StrokePoint(0.1f, 0.2f), StrokePoint(0.8f, 0.7f)),
                ),
            ),
            imagePaths = listOf("/data/user/0/com.krillion.notes/files/attachments/a.jpg"),
            pageTemplate = PageTemplate.CORNELL,
            tint = NoteTint.PAPER,
            isPinned = true,
            isTrashed = false,
            lockPinHash = NotePinHasher.hashPin("1234", "n1"),
            createdAt = 1000L,
            updatedAt = 2000L,
        )

        val encoded = NotesJsonCodec.encode(
            NotesDatabase(
                folders = listOf(folder),
                notes = listOf(note),
                filters = listOf("custom", "sprint"),
                templates = listOf(NoteTemplateItem(id = "t1", name = "Daily", body = "## Top")),
            ),
        )
        val decoded = NotesJsonCodec.decode(encoded)

        assertEquals(1, decoded.folders.size)
        assertEquals(folder.name, decoded.folders.first().name)
        assertEquals(listOf("sprint", "priority"), decoded.folders.first().tags)
        assertEquals(listOf("custom", "sprint"), decoded.filters)
        assertEquals(1, decoded.templates.size)
        assertEquals("Daily", decoded.templates.first().name)
        assertEquals(1, decoded.notes.size)
        val restored = decoded.notes.first()
        assertEquals(note.title, restored.title)
        assertEquals(note.content, restored.content)
        assertEquals(2, restored.checklist.size)
        assertTrue(restored.checklist.first().checked)
        assertEquals(DrawingTool.HIGHLIGHTER, restored.strokes.first().tool)
        assertEquals(2, restored.strokes.first().points.size)
        assertEquals(PageTemplate.CORNELL, restored.pageTemplate)
        assertEquals(NoteTint.PAPER, restored.tint)
        assertTrue(restored.isPinned)
        assertTrue(restored.isLocked)
    }

    @Test
    fun hashesAndVerifiesSaltedPinsReliably() {
        val hash = NotePinHasher.hashPin("4321", "note-abc")
        assertTrue(NotePinHasher.verifyPin("4321", "note-abc", hash))
        assertFalse(NotePinHasher.verifyPin("0000", "note-abc", hash))
        assertFalse(NotePinHasher.verifyPin("4321", "other-note", hash))
    }

    @Test
    fun filtersByFolderTagsTrashAndRespectsLockedPrivacy() {
        val secretHash = NotePinHasher.hashPin("9999", "secret")
        val notes = listOf(
            NoteItem(id = "a", title = "Grocery", content = "Buy apples", tags = listOf("home"), updatedAt = 10),
            NoteItem(
                id = "b",
                title = "Idea",
                content = "Pinned note",
                folderId = "work",
                isPinned = true,
                updatedAt = 5,
            ),
            NoteItem(
                id = "secret",
                title = "Vault",
                content = "apples hidden secret",
                lockPinHash = secretHash,
                updatedAt = 30,
            ),
            NoteItem(id = "trash", title = "Old apples", isTrashed = true, updatedAt = 40),
        )

        val searchApples = NoteFilterEngine.filterAndSort(notes, query = "apples")
        assertEquals(listOf("a"), searchApples.map { it.id })

        val workFolder = NoteFilterEngine.filterAndSort(notes, folderId = "work")
        assertEquals(listOf("b"), workFolder.map { it.id })

        val pinnedFirst = NoteFilterEngine.filterAndSort(notes, sortOrder = NoteSortOrder.UPDATED_DESC)
        assertEquals("b", pinnedFirst.first().id)

        val trashed = NoteFilterEngine.filterAndSort(notes, showTrash = true)
        assertEquals(listOf("trash"), trashed.map { it.id })
    }

    @Test
    fun collectsSortedDistinctTagsIgnoringTrash() {
        val notes = listOf(
            NoteItem(id = "1", tags = listOf("Work", "android")),
            NoteItem(id = "2", tags = listOf("work", "Ideas")),
            NoteItem(id = "3", tags = listOf("deletedOnly"), isTrashed = true),
        )

        val tags = NoteFilterEngine.collectAllTags(notes)
        assertEquals(listOf("android", "Ideas", "Work"), tags)
    }

    @Test
    fun filtersNotesFoldersAndInheritedFolderTags() {
        val folders = listOf(
            NoteFolder(id = "f-work", name = "Work", tags = listOf("office")),
            NoteFolder(id = "f-home", name = "Home", tags = listOf("personal")),
        )
        val notes = listOf(
            NoteItem(id = "n1", title = "Standalone", tags = listOf("office")),
            NoteItem(id = "n2", title = "Inside work folder", folderId = "f-work"),
            NoteItem(id = "n3", title = "Inside home folder", folderId = "f-home"),
        )

        val matchedNotes = NoteFilterEngine.filterAndSort(notes, tag = "office", folders = folders)
        assertEquals(listOf("n1", "n2"), matchedNotes.map { it.id })

        val matchedFolders = NoteFilterEngine.filterFolders(folders, filterTag = "office")
        assertEquals(listOf("f-work"), matchedFolders.map { it.id })

        val collected = NoteFilterEngine.collectAllFilters(
            NotesDatabase(folders = folders, notes = notes, filters = listOf("pinnedExtra")),
        )
        assertEquals(listOf("office", "personal", "pinnedExtra"), collected)
    }

    @Test
    fun exportsCleanMarkdownWithChecklistAndTags() {
        val note = NoteItem(
            title = "Weekly Review",
            tags = listOf("journal"),
            content = "Everything offline.",
            checklist = listOf(
                ChecklistItem(text = "Backup JSON", checked = true),
                ChecklistItem(text = "Review tasks", checked = false),
            ),
        )

        val md = NoteMarkdownExporter.toMarkdown(note)
        assertTrue(md.contains("# Weekly Review"))
        assertTrue(md.contains("#journal"))
        assertTrue(md.contains("- [x] Backup JSON"))
        assertTrue(md.contains("- [ ] Review tasks"))
    }

    @Test
    fun extractsWikiLinksBacklinksHeadingsAndReadingStats() {
        val alpha = NoteItem(id = "a", title = "Roadmap", content = "# Q1\nSee [[Sprint Plan]] and [[Budget]].\n## Risks")
        val beta = NoteItem(id = "b", title = "Sprint Plan", content = "Details here.")
        val trashed = NoteItem(id = "c", title = "Old", content = "[[Sprint Plan]]", isTrashed = true)

        assertEquals(listOf("Sprint Plan", "Budget"), NoteLinkEngine.extractWikiLinks(alpha.content))
        val backlinks = NoteLinkEngine.findBacklinks("Sprint Plan", listOf(alpha, beta, trashed), excludeNoteId = "b")
        assertEquals(listOf("a"), backlinks.map { it.id })
        assertEquals(listOf(1 to "Q1", 2 to "Risks"), NoteLinkEngine.extractHeadings(alpha.content))
        val stats = NoteLinkEngine.computeStats(alpha.content)
        assertTrue(stats.words >= 6)
        assertEquals(1, stats.readingMinutes)
    }

    @Test
    fun supportsRegexSearchSlashSyntaxMatchCountAndSafeInvalidPattern() {
        val n1 = NoteItem(id = "1", title = "Invoices", content = "Order #1024 and #2048 paid.")
        val n2 = NoteItem(id = "2", title = "Memo", content = "No numbers here")
        val locked = NoteItem(id = "3", title = "Secret", content = "Order #9999", lockPinHash = "hash")

        val regexHits = NoteFilterEngine.filterAndSort(listOf(n1, n2, locked), query = "#\\d{4}", useRegex = true)
        assertEquals(listOf("1"), regexHits.map { it.id })
        assertEquals(2, NoteFilterEngine.countMatches(n1, "#\\d{4}", useRegex = true))

        val slashHits = NoteFilterEngine.filterAndSort(listOf(n1, n2), query = "/#\\d{4}/")
        assertEquals(listOf("1"), slashHits.map { it.id })

        assertFalse(NoteFilterEngine.isValidRegex("[unclosed", useRegex = true))
        assertEquals(0, NoteFilterEngine.filterAndSort(listOf(n1, n2), query = "[unclosed", useRegex = true).size)
    }
}
