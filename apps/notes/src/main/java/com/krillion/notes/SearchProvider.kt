package com.krillion.notes

import com.krillion.core.integration.TitleProvider
import java.io.File

class SearchProvider : TitleProvider() {
    override fun titles(files: File) = com.krillion.notes.data.NotesJsonCodec.decode(File(files, "krillion_notes_db.json").readText())
        .notes.asSequence().filter { !it.isLocked && !it.isTrashed }.map { it.id to it.title }
}
