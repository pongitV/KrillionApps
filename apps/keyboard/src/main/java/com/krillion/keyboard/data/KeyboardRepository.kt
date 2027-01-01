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
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

class KeyboardRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, "keyboard_db.json")
    private val writeExecutor = Executors.newSingleThreadScheduledExecutor()

    @Volatile
    private var pendingWrite: ScheduledFuture<*>? = null

    @Volatile
    private var lastKnownModMs: Long = if (dbFile.exists()) dbFile.lastModified() else 0L

    private val _database = MutableStateFlow(loadDatabase())
    val database: StateFlow<KeyboardDatabase> = _database.asStateFlow()

    private fun loadDatabase(): KeyboardDatabase {
        if (!dbFile.exists()) return KeyboardDatabase()
        return runCatching {
            KeyboardJsonCodec.decode(dbFile.readText(Charsets.UTF_8)) ?: KeyboardDatabase()
        }.getOrDefault(KeyboardDatabase())
    }

    private fun save(next: KeyboardDatabase, immediate: Boolean = false) {
        _database.value = next
        schedulePersist(next, immediate)
    }

    private fun schedulePersist(snapshot: KeyboardDatabase, immediate: Boolean) {
        synchronized(this) {
            pendingWrite?.cancel(false)
            val delayMs = if (immediate) 0L else 150L
            pendingWrite = writeExecutor.schedule(
                {
                    runCatching {
                        AtomicFileStore.writeTextAtomic(dbFile, KeyboardJsonCodec.encode(snapshot))
                        lastKnownModMs = dbFile.lastModified()
                    }
                },
                delayMs,
                TimeUnit.MILLISECONDS,
            )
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
        save(current.copy(userWords = (listOf(clean) + current.userWords).take(500)), immediate = true)
    }

    fun removeUserWord(word: String) {
        val current = _database.value
        save(current.copy(userWords = current.userWords.filterNot { it == word }), immediate = true)
    }

    fun clearUserWords() {
        val current = _database.value
        save(current.copy(userWords = emptyList()), immediate = true)
    }

    fun pushClipboardSnippet(text: String) {
        val clean = text
        if (clean.isBlank() || clean.length > 16_384) return
        val current = _database.value
        if (!current.settings.clipboardHistoryEnabled || current.settings.incognitoMode) return
        val updated = (listOf(clean) + current.clipboardHistory.filterNot { it == clean }).take(25)
        if (updated != current.clipboardHistory) save(current.copy(clipboardHistory = updated), immediate = true)
    }

    fun removeClipboardSnippet(text: String) {
        val current = _database.value
        save(current.copy(clipboardHistory = current.clipboardHistory.filterNot { it == text }), immediate = true)
    }

    fun clearClipboardHistory() {
        val current = _database.value
        save(current.copy(clipboardHistory = emptyList()), immediate = true)
    }

    fun reloadFromDisk() {
        if (!dbFile.exists()) return
        val mod = dbFile.lastModified()
        if (mod > lastKnownModMs && pendingWrite?.isDone != false) {
            lastKnownModMs = mod
            _database.value = loadDatabase()
        }
    }

    fun exportBackupJson(): String = KeyboardJsonCodec.encode(_database.value)

    fun importBackupJson(raw: String): Boolean {
        val decoded = KeyboardJsonCodec.decode(raw) ?: return false
        save(decoded, immediate = true)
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
