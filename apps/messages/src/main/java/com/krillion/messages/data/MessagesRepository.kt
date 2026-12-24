package com.krillion.messages.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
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
 * Repositório local em JSON para conversas fixadas, arquivos, regras anti-spam e agendamentos de SMS.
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

    /**
     * Marca uma conversa como excluída localmente e remove estados de fixada/arquivada.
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
