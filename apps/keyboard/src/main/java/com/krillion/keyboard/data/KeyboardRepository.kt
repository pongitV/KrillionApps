package com.krillion.keyboard.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.keyboard.model.KeyboardDatabase
import com.krillion.keyboard.model.KeyboardJsonCodec
import com.krillion.keyboard.model.KeyboardSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class KeyboardRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "keyboard_db.json")

    private val _database = MutableStateFlow(loadDatabase())
    val database: StateFlow<KeyboardDatabase> = _database.asStateFlow()

    private fun loadDatabase(): KeyboardDatabase {
        if (!dbFile.exists()) return KeyboardDatabase()
        return runCatching {
            KeyboardJsonCodec.decode(dbFile.readText(Charsets.UTF_8)) ?: KeyboardDatabase()
        }.getOrDefault(KeyboardDatabase())
    }

    private fun save(next: KeyboardDatabase) {
        _database.value = next
        runCatching {
            AtomicFileStore.writeTextAtomic(dbFile, KeyboardJsonCodec.encode(next))
        }
    }

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        val current = _database.value
        save(current.copy(settings = transform(current.settings)))
    }

    fun addUserWord(word: String) {
        val clean = word.trim()
        if (clean.length < 2) return
        val current = _database.value
        if (current.userWords.any { it.equals(clean, ignoreCase = true) }) return
        save(current.copy(userWords = (listOf(clean) + current.userWords).take(500)))
    }

    fun removeUserWord(word: String) {
        val current = _database.value
        save(current.copy(userWords = current.userWords.filterNot { it == word }))
    }

    fun pushClipboardSnippet(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 500) return
        val current = _database.value
        if (!current.settings.clipboardHistoryEnabled) return
        val updated = (listOf(clean) + current.clipboardHistory.filterNot { it == clean }).take(25)
        save(current.copy(clipboardHistory = updated))
    }

    fun clearClipboardHistory() {
        val current = _database.value
        save(current.copy(clipboardHistory = emptyList()))
    }

    fun reloadFromDisk() {
        _database.value = loadDatabase()
    }

    fun exportBackupJson(): String = KeyboardJsonCodec.encode(_database.value)

    fun importBackupJson(raw: String): Boolean {
        val decoded = KeyboardJsonCodec.decode(raw) ?: return false
        save(decoded)
        return true
    }

    companion object {
        @Volatile
        private var instance: KeyboardRepository? = null

        fun getInstance(context: Context): KeyboardRepository =
            instance ?: synchronized(this) {
                instance ?: KeyboardRepository(context).also { instance = it }
            }
    }
}
