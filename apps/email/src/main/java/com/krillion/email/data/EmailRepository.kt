package com.krillion.email.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionSecretBox
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailJsonCodec
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import com.krillion.email.model.defaultEmailFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Repositório local em JSON para contas IMAP/SMTP, preferências de privacidade, filtros editáveis e mensagens.
 */
class EmailRepository(context: Context) {
    private val appContext = context.applicationContext
    private val file = appContext.filesDir.resolve("krillion_email_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<EmailDatabase> = _database.asStateFlow()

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
        update { db -> db.copy(filters = defaultEmailFilters()) }
    }

    fun setBlockRemoteImages(enabled: Boolean) {
        update { db -> db.copy(blockRemoteImages = enabled) }
    }

    fun setAutoStripUrlTrackers(enabled: Boolean) {
        update { db -> db.copy(autoStripUrlTrackers = enabled) }
    }

    fun saveAccount(account: MailAccount) {
        val clean = if (account.id.isBlank()) account.copy(id = UUID.randomUUID().toString()) else account
        update { db ->
            val exists = db.accounts.any { it.id == clean.id }
            val next = if (exists) db.accounts.map { if (it.id == clean.id) clean else it } else db.accounts + clean
            db.copy(accounts = next)
        }
    }

    fun deleteAccount(id: String) {
        update { db -> db.copy(accounts = db.accounts.filterNot { it.id == id }) }
    }

    fun addOrMergeMessages(incoming: List<EmailMessage>) {
        if (incoming.isEmpty()) return
        update { db ->
            val existingIds = db.messages.mapTo(hashSetOf()) { it.id }
            val added = incoming.filter { it.id !in existingIds }
            db.copy(messages = (added + db.messages).sortedByDescending { it.timestampMillis })
        }
    }

    fun saveLocalMessage(
        accountId: String,
        folder: MailFolder,
        fromAddress: String,
        toAddress: String,
        subject: String,
        rawBody: String,
    ) {
        val item = EmailMessage(
            id = UUID.randomUUID().toString(),
            accountId = accountId,
            folder = folder,
            fromAddress = fromAddress,
            toAddress = toAddress,
            subject = subject.trim().ifBlank { "(No subject)" },
            rawBody = rawBody,
            timestampMillis = System.currentTimeMillis(),
            isRead = true,
        )
        update { db -> db.copy(messages = listOf(item) + db.messages) }
    }

    fun markRead(id: String, read: Boolean) {
        update { db -> db.copy(messages = db.messages.map { if (it.id == id) it.copy(isRead = read) else it }) }
    }

    fun toggleStar(id: String) {
        update { db -> db.copy(messages = db.messages.map { if (it.id == id) it.copy(isStarred = !it.isStarred) else it }) }
    }

    fun moveToFolder(id: String, folder: MailFolder) {
        update { db -> db.copy(messages = db.messages.map { if (it.id == id) it.copy(folder = folder) else it }) }
    }

    fun deletePermanently(id: String) {
        update { db -> db.copy(messages = db.messages.filterNot { it.id == id }) }
    }

    fun exportSafeBackupJson(): String = EmailJsonCodec.encode(_database.value, redactSecrets = true)

    fun importJson(raw: String): Boolean {
        val parsed = EmailJsonCodec.decode(raw)?.let(::decryptDatabaseSecrets) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, EmailJsonCodec.encode(encryptDatabaseSecrets(parsed)))
        return true
    }

    private fun update(transform: (EmailDatabase) -> EmailDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, EmailJsonCodec.encode(encryptDatabaseSecrets(next)))
        runCatching { com.krillion.email.widget.EmailWidgetProvider.requestUpdate(appContext) }
    }

    private fun loadInitial(): EmailDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        val decoded = EmailJsonCodec.decode(raw) ?: return EmailDatabase()
        val needsUpgrade = decoded.accounts.any { it.password.isNotEmpty() && !KrillionSecretBox.isEncrypted(it.password) }
        val decrypted = decryptDatabaseSecrets(decoded)
        if (needsUpgrade) {
            AtomicFileStore.writeTextAtomic(file, EmailJsonCodec.encode(encryptDatabaseSecrets(decrypted)))
        }
        return decrypted
    }

    private fun encryptDatabaseSecrets(db: EmailDatabase): EmailDatabase =
        db.copy(
            accounts = db.accounts.map { acc ->
                acc.copy(password = KrillionSecretBox.encrypt(acc.password))
            },
        )

    private fun decryptDatabaseSecrets(db: EmailDatabase): EmailDatabase =
        db.copy(
            accounts = db.accounts.map { acc ->
                acc.copy(password = KrillionSecretBox.decrypt(acc.password))
            },
        )
}
