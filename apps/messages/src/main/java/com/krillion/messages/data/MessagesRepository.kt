package com.krillion.messages.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.messages.model.MessageFolder
import com.krillion.messages.model.MessagesDatabase
import com.krillion.messages.model.MessagesJsonCodec
import com.krillion.messages.model.ScheduledSmsItem
import com.krillion.messages.model.SpamRuleItem
import com.krillion.messages.model.defaultMessagesFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Repositório local em JSON para conversas fixadas, arquivos, pastas, regras anti-spam e agendamentos de SMS.
 */
class MessagesRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_messages_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<MessagesDatabase> = _database.asStateFlow()

    fun addFilter(label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule)) }
    }

    fun updateFilter(id: String, label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, label, rule)) }
    }

    fun deleteFilter(id: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id)) }
    }

    fun moveFilter(id: String, delta: Int) {
        update { db -> db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta)) }
    }

    fun resetFilters() {
        update { db -> db.copy(filters = defaultMessagesFilters()) }
    }

    fun togglePinned(address: String) {
        update { db ->
            val next = if (address in db.pinnedAddresses) db.pinnedAddresses - address else db.pinnedAddresses + address
            db.copy(pinnedAddresses = next)
        }
    }

    fun setPinnedBatch(addresses: Collection<String>, pinned: Boolean) {
        if (addresses.isEmpty()) return
        update { db ->
            val next = if (pinned) {
                (db.pinnedAddresses + addresses).distinct()
            } else {
                db.pinnedAddresses.filterNot { it in addresses }
            }
            db.copy(pinnedAddresses = next)
        }
    }

    fun toggleArchived(threadId: Long) {
        update { db ->
            val next = if (threadId in db.archivedThreads) db.archivedThreads - threadId else db.archivedThreads + threadId
            db.copy(archivedThreads = next)
        }
    }

    fun archiveThreads(threadIds: Collection<Long>) {
        if (threadIds.isEmpty()) return
        update { db ->
            db.copy(archivedThreads = (db.archivedThreads + threadIds).distinct())
        }
    }

    fun unarchiveThreads(threadIds: Collection<Long>) {
        if (threadIds.isEmpty()) return
        update { db ->
            db.copy(archivedThreads = db.archivedThreads.filterNot { it in threadIds })
        }
    }

    fun createFolder(name: String, colorArgb: Long = 0xFFFF6D1AL): MessageFolder? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val folder = MessageFolder(
            id = UUID.randomUUID().toString(),
            name = clean,
            colorArgb = colorArgb,
        )
        update { db ->
            db.copy(folders = db.folders + folder)
        }
        return folder
    }

    fun renameFolder(id: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        update { db ->
            db.copy(folders = db.folders.map { if (it.id == id) it.copy(name = clean) else it })
        }
    }

    fun deleteFolder(id: String) {
        update { db ->
            db.copy(
                folders = db.folders.filterNot { it.id == id },
                threadFolderMap = db.threadFolderMap.filterValues { it != id },
            )
        }
    }

    fun assignThreadsToFolder(threadKeys: Collection<String>, folderId: String?) {
        if (threadKeys.isEmpty()) return
        update { db ->
            val mutable = LinkedHashMap(db.threadFolderMap)
            if (folderId.isNullOrBlank()) {
                threadKeys.forEach { mutable.remove(it) }
            } else {
                threadKeys.forEach { mutable[it] = folderId }
            }
            db.copy(threadFolderMap = mutable)
        }
    }

    /**
     * Marca uma conversa como ocultada localmente e remove estados de fixada/arquivada.
     */
    fun markThreadDeleted(threadId: Long, address: String) {
        update { db ->
            val nextDeletedIds = if (threadId > 0L) (db.deletedThreadIds + threadId).distinct() else db.deletedThreadIds
            val nextDeletedAddrs = if (threadId <= 0L && address.isNotBlank()) (db.deletedAddresses + address).distinct() else db.deletedAddresses
            db.copy(
                deletedThreadIds = nextDeletedIds,
                deletedAddresses = nextDeletedAddrs,
                pinnedAddresses = db.pinnedAddresses - address,
                archivedThreads = db.archivedThreads - threadId,
            )
        }
    }

    fun clearDeletedMarker(threadIds: Collection<Long>, addresses: Collection<String>) {
        if (threadIds.isEmpty() && addresses.isEmpty()) return
        update { db ->
            db.copy(
                deletedThreadIds = db.deletedThreadIds.filterNot { it in threadIds },
                deletedAddresses = db.deletedAddresses.filterNot { it in addresses },
            )
        }
    }

    fun addSpamRule(label: String, pattern: String, isRegex: Boolean) {
        val clean = pattern.trim()
        if (clean.isEmpty()) return
        val item = SpamRuleItem(
            id = UUID.randomUUID().toString(),
            label = label.trim().ifBlank { clean },
            pattern = clean,
            isRegex = isRegex,
        )
        update { db -> db.copy(spamRules = listOf(item) + db.spamRules) }
    }

    fun addSpamSendersBatch(addresses: Collection<String>) {
        val cleaned = addresses.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isEmpty()) return
        update { db ->
            val existingPatterns = db.spamRules.mapTo(HashSet()) { it.pattern.lowercase() }
            val newRules = cleaned.filter { it.lowercase() !in existingPatterns }.map { addr ->
                SpamRuleItem(
                    id = UUID.randomUUID().toString(),
                    label = addr,
                    pattern = addr,
                    isRegex = false,
                    enabled = true,
                )
            }
            if (newRules.isEmpty()) db else db.copy(spamRules = newRules + db.spamRules)
        }
    }

    fun toggleSpamRule(id: String) {
        update { db ->
            db.copy(spamRules = db.spamRules.map { r -> if (r.id == id) r.copy(enabled = !r.enabled) else r })
        }
    }

    fun deleteSpamRule(id: String) {
        update { db -> db.copy(spamRules = db.spamRules.filterNot { it.id == id }) }
    }

    fun addScheduledSms(recipient: String, body: String, delayMinutes: Long) {
        val item = ScheduledSmsItem(
            id = UUID.randomUUID().toString(),
            recipient = recipient.trim(),
            body = body.trim(),
            scheduledAtMillis = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1L) * 60_000L),
        )
        update { db -> db.copy(scheduledMessages = listOf(item) + db.scheduledMessages) }
    }

    fun deleteScheduledSms(id: String) {
        update { db -> db.copy(scheduledMessages = db.scheduledMessages.filterNot { it.id == id }) }
    }

    fun addTemplate(template: String) {
        val clean = template.trim()
        if (clean.isEmpty()) return
        update { db -> db.copy(quickTemplates = (db.quickTemplates + clean).distinct()) }
    }

    fun deleteTemplate(template: String) {
        update { db -> db.copy(quickTemplates = db.quickTemplates - template) }
    }

    fun exportJson(): String = MessagesJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = MessagesJsonCodec.decode(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, MessagesJsonCodec.encode(parsed))
        return true
    }

    private fun update(transform: (MessagesDatabase) -> MessagesDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, MessagesJsonCodec.encode(next))
    }

    private fun loadInitial(): MessagesDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return MessagesJsonCodec.decode(raw) ?: MessagesDatabase()
    }
}
