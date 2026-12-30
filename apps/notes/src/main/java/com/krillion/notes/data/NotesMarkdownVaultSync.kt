package com.krillion.notes.data

import android.content.Context
import android.os.Environment
import com.krillion.core.common.AtomicFileStore
import com.krillion.notes.model.NoteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Sincronizador físico em Markdown (estilo Obsidian):
 * - Cada Livro (`Book`) corresponde a uma pasta real em `Documents/KrillionNotes/<Book>/`
 * - Cada Nota é salva fisicamente como arquivo `<Title>.md`
 */
object NotesMarkdownVaultSync {
    fun resolveVaultRoot(context: Context): File {
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            "KrillionNotes",
        )
        return if (publicDir.mkdirs() || publicDir.canWrite()) {
            publicDir
        } else {
            File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "KrillionNotes").apply { mkdirs() }
        }
    }

    private fun sanitizeSegment(raw: String, fallback: String): String =
        raw.trim()
            .replace(Regex("[^A-Za-z0-9À-ÿ _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .ifBlank { fallback }

    suspend fun mirrorNoteToDisk(context: Context, note: NoteItem, bookName: String?) = withContext(Dispatchers.IO) {
        if (note.isTrashed || note.isLocked) return@withContext
        runCatching {
            val root = resolveVaultRoot(context)
            val bookDir = if (bookName.isNullOrBlank()) {
                root
            } else {
                File(root, sanitizeSegment(bookName, "Book")).apply { mkdirs() }
            }
            val fileName = sanitizeSegment(note.title, "Note_${note.id.take(6)}") + ".md"
            val outFile = File(bookDir, fileName)
            val body = buildString {
                if (note.title.isNotBlank()) {
                    appendLine("# ${note.title.trim()}")
                    appendLine()
                }
                if (note.tags.isNotEmpty()) {
                    appendLine(note.tags.joinToString(" ") { "#$it" })
                    appendLine()
                }
                append(note.content)
                if (note.checklist.isNotEmpty()) {
                    appendLine()
                    appendLine()
                    note.checklist.forEach { item ->
                        appendLine("- [${if (item.checked) "x" else " "}] ${item.text}")
                    }
                }
            }
            AtomicFileStore.writeTextAtomic(outFile, body)
        }
    }

    suspend fun deleteMirroredNote(context: Context, note: NoteItem, bookName: String?) = withContext(Dispatchers.IO) {
        runCatching {
            val root = resolveVaultRoot(context)
            val bookDir = if (bookName.isNullOrBlank()) {
                root
            } else {
                File(root, sanitizeSegment(bookName, "Book"))
            }
            val fileName = sanitizeSegment(note.title, "Note_${note.id.take(6)}") + ".md"
            val target = File(bookDir, fileName)
            if (target.exists() && target.isFile) target.delete()
        }
    }

    suspend fun ensureBookDirectory(context: Context, bookName: String): File = withContext(Dispatchers.IO) {
        val root = resolveVaultRoot(context)
        File(root, sanitizeSegment(bookName, "Book")).apply { mkdirs() }
    }
}
