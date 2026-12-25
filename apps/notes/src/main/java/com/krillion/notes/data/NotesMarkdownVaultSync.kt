package com.krillion.notes.data

import android.content.Context
import android.os.Environment
import com.krillion.core.common.AtomicFileStore
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Sincronizador físico em Markdown (estilo Obsidian):
 * - Cada Livro (`Book`) corresponde a uma pasta real em `Documents/KrillionNotes/<Book>/`
 * - Cada Nota é salva fisicamente como arquivo `<Title>.md`
 * - Lê automaticamente notas Markdown em `Documents/KrillionNotes/Contacts/` (gravadas pelo Krillion Phone)
 *   para exibi-los dentro do Livro `Contacts`!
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

    suspend fun ensureBookDirectory(context: Context, bookName: String): File = withContext(Dispatchers.IO) {
        val root = resolveVaultRoot(context)
        File(root, sanitizeSegment(bookName, "Book")).apply { mkdirs() }
    }

    /**
     * Lê notas de contatos salvas pelo Krillion Phone em `Documents/KrillionNotes/Contacts/`.
     */
    suspend fun readContactNotesFromDisk(context: Context, existingFolders: List<NoteFolder>): Pair<NoteFolder?, List<NoteItem>> =
        withContext(Dispatchers.IO) {
            val root = resolveVaultRoot(context)
            val contactsDir = File(root, "Contacts")
            if (!contactsDir.exists() || !contactsDir.isDirectory) return@withContext (null to emptyList())
            val mdFiles = contactsDir.listFiles { f -> f.isFile && f.extension.equals("md", ignoreCase = true) }
                ?.toList()
                .orEmpty()
            if (mdFiles.isEmpty()) return@withContext (null to emptyList())

            val contactsBook = existingFolders.firstOrNull { it.name.equals("Contacts", ignoreCase = true) }
                ?: NoteFolder(id = "book_contacts", name = "Contacts")

            val imported = mdFiles.mapNotNull { file ->
                runCatching {
                    val raw = file.readText(Charsets.UTF_8)
                    val title = file.nameWithoutExtension.replace('_', ' ')
                    NoteItem(
                        id = "contact_md_${file.nameWithoutExtension.lowercase()}",
                        title = title,
                        content = raw,
                        folderId = contactsBook.id,
                        tags = listOf("contacts"),
                        updatedAt = file.lastModified(),
                    )
                }.getOrNull()
            }
            contactsBook to imported
        }
}
