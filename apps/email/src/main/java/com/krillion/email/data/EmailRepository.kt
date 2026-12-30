package com.krillion.email.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionSecretBox
import com.krillion.email.model.ALL_ACCOUNTS_SCOPE
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailJsonCodec
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.EmailSpamEngine
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import com.krillion.email.model.defaultEmailFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Repositório local em JSON para contas IMAP/SMTP, preferências de privacidade, anti-spam, filtros e mensagens.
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

    fun setStripTrackingParamsStrict(enabled: Boolean) {
        update { db -> db.copy(stripTrackingParamsStrict = enabled) }
    }

    fun setPreferPlainText(enabled: Boolean) {
        update { db -> db.copy(preferPlainText = enabled) }
    }

    fun setPhishingWarnings(enabled: Boolean) {
        update { db -> db.copy(phishingWarnings = enabled) }
    }

    fun setConfirmExternalLinks(enabled: Boolean) {
        update { db -> db.copy(confirmExternalLinks = enabled) }
    }

    fun setBlockReadReceipts(enabled: Boolean) {
        update { db -> db.copy(blockReadReceipts = enabled) }
    }

    fun setMinimalOutgoingHeaders(enabled: Boolean) {
        update { db -> db.copy(minimalOutgoingHeaders = enabled) }
    }

    fun setAutoFilterSpam(enabled: Boolean) {
        update { db -> db.copy(autoFilterSpam = enabled) }
    }

    fun setSpamSensitivity(sensitivity: Int) {
        update { db -> db.copy(spamSensitivity = sensitivity.coerceIn(0, 2)) }
    }

    fun saveAccount(account: MailAccount) {
        val clean = if (account.id.isBlank()) account.copy(id = UUID.randomUUID().toString()) else account
        update { db ->
            val exists = db.accounts.any { it.id == clean.id }
            val next = if (exists) db.accounts.map { if (it.id == clean.id) clean else it } else db.accounts + clean
            db.copy(accounts = next)
        }
    }

    fun setAccountNotifications(accountId: String, enabled: Boolean) {
        update { db ->
            db.copy(
                accounts = db.accounts.map { acc ->
                    if (acc.id == accountId) acc.copy(notificationsEnabled = enabled) else acc
                },
            )
        }
    }

    fun updateAccountLastSynced(accountId: String, timestampMillis: Long) {
        update { db ->
            db.copy(
                accounts = db.accounts.map { acc ->
                    if (acc.id == accountId) acc.copy(lastSyncedMillis = timestampMillis) else acc
                },
            )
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

    /**
     * Mescla mensagens aplicando o filtro anti-spam local quando ativo.
     * Retorna apenas as novas mensagens que NÃO foram classificadas como spam.
     */
    fun addOrMergeMessagesWithSpamFilter(incoming: List<EmailMessage>): List<EmailMessage> {
        if (incoming.isEmpty()) return emptyList()
        val addedNonSpam = mutableListOf<EmailMessage>()
        update { db ->
            val existingIds = db.messages.mapTo(hashSetOf()) { it.id }
            val processed = incoming
                .filter { it.id !in existingIds }
                .map { msg ->
                    val shouldSpam = db.autoFilterSpam &&
                        msg.folder == MailFolder.INBOX &&
                        EmailSpamEngine.evaluate(msg, db).isSpam
                    if (shouldSpam) {
                        msg.copy(folder = MailFolder.SPAM)
                    } else {
                        addedNonSpam += msg
                        msg
                    }
                }
            db.copy(messages = (processed + db.messages).sortedByDescending { it.timestampMillis })
        }
        return addedNonSpam
    }

    fun markAsSpam(messageId: String, blockSender: Boolean = false, blockDomain: Boolean = false) {
        update { db ->
            val target = db.messages.firstOrNull { it.id == messageId } ?: return@update db
            val senderEmail = EmailSpamEngine.extractSenderEmail(target.fromAddress)
            val senderDomain = EmailSpamEngine.extractSenderDomain(target.fromAddress)
            val nextBlockedSenders = if (blockSender && senderEmail.isNotBlank()) {
                (db.blockedSenders + senderEmail).map { it.trim().lowercase() }.distinct()
            } else {
                db.blockedSenders
            }
            val nextBlockedDomains = if (blockDomain && senderDomain.isNotBlank()) {
                (db.blockedDomains + senderDomain).map { it.trim().lowercase() }.distinct()
            } else {
                db.blockedDomains
            }
            val nextTrusted = if (blockSender && senderEmail.isNotBlank()) {
                db.trustedSenders.filterNot { it.equals(senderEmail, ignoreCase = true) }
            } else {
                db.trustedSenders
            }
            val nextMessages = db.messages.map { m ->
                val matchesSender = blockSender && senderEmail.isNotBlank() &&
                    EmailSpamEngine.extractSenderEmail(m.fromAddress).equals(senderEmail, ignoreCase = true)
                val matchesDomain = blockDomain && senderDomain.isNotBlank() &&
                    EmailSpamEngine.extractSenderDomain(m.fromAddress).equals(senderDomain, ignoreCase = true)
                if (m.id == messageId || ((matchesSender || matchesDomain) && m.folder == MailFolder.INBOX)) {
                    m.copy(folder = MailFolder.SPAM)
                } else {
                    m
                }
            }
            db.copy(
                blockedSenders = nextBlockedSenders,
                blockedDomains = nextBlockedDomains,
                trustedSenders = nextTrusted,
                messages = nextMessages,
            )
        }
    }

    fun markAsNotSpam(messageId: String, trustSender: Boolean = false) {
        update { db ->
            val target = db.messages.firstOrNull { it.id == messageId } ?: return@update db
            val senderEmail = EmailSpamEngine.extractSenderEmail(target.fromAddress)
            val nextTrusted = if (trustSender && senderEmail.isNotBlank()) {
                (db.trustedSenders + senderEmail).map { it.trim().lowercase() }.distinct()
            } else {
                db.trustedSenders
            }
            val nextBlocked = if (trustSender && senderEmail.isNotBlank()) {
                db.blockedSenders.filterNot { it.equals(senderEmail, ignoreCase = true) }
            } else {
                db.blockedSenders
            }
            db.copy(
                trustedSenders = nextTrusted,
                blockedSenders = nextBlocked,
                messages = db.messages.map { m ->
                    if (m.id == messageId) m.copy(folder = MailFolder.INBOX) else m
                },
            )
        }
    }

    fun emptyFolder(folder: MailFolder, accountId: String? = null) {
        val scoped = accountId != null && accountId != ALL_ACCOUNTS_SCOPE
        update { db ->
            db.copy(
                messages = db.messages.filterNot { m ->
                    m.folder == folder && (!scoped || m.accountId == accountId)
                },
            )
        }
    }

    fun deleteMessagesFromSender(senderEmail: String, accountId: String? = null) {
        val clean = senderEmail.trim().lowercase()
        if (clean.isEmpty()) return
        val scoped = accountId != null && accountId != ALL_ACCOUNTS_SCOPE
        update { db ->
            db.copy(
                messages = db.messages.map { m ->
                    val matches = EmailSpamEngine.extractSenderEmail(m.fromAddress) == clean &&
                        (!scoped || m.accountId == accountId) &&
                        m.folder != MailFolder.SENT &&
                        m.folder != MailFolder.DRAFTS
                    if (matches) m.copy(folder = MailFolder.TRASH) else m
                },
            )
        }
    }

    fun blockSender(email: String, moveExistingToSpam: Boolean = true) {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        update { db ->
            val nextBlocked = (db.blockedSenders + clean).distinct()
            val nextTrusted = db.trustedSenders.filterNot { it.equals(clean, ignoreCase = true) }
            val nextMessages = if (moveExistingToSpam) {
                db.messages.map { m ->
                    if (m.folder == MailFolder.INBOX &&
                        EmailSpamEngine.extractSenderEmail(m.fromAddress).equals(clean, ignoreCase = true)
                    ) {
                        m.copy(folder = MailFolder.SPAM)
                    } else {
                        m
                    }
                }
            } else {
                db.messages
            }
            db.copy(blockedSenders = nextBlocked, trustedSenders = nextTrusted, messages = nextMessages)
        }
    }

    fun unblockSender(email: String) {
        val clean = email.trim().lowercase()
        update { db ->
            db.copy(blockedSenders = db.blockedSenders.filterNot { it.equals(clean, ignoreCase = true) })
        }
    }

    fun blockDomain(domain: String, moveExistingToSpam: Boolean = true) {
        val clean = domain.trim().lowercase().removePrefix("@")
        if (clean.isEmpty()) return
        update { db ->
            val nextDomains = (db.blockedDomains + clean).distinct()
            val nextMessages = if (moveExistingToSpam) {
                db.messages.map { m ->
                    val d = EmailSpamEngine.extractSenderDomain(m.fromAddress)
                    if (m.folder == MailFolder.INBOX && (d == clean || d.endsWith(".$clean"))) {
                        m.copy(folder = MailFolder.SPAM)
                    } else {
                        m
                    }
                }
            } else {
                db.messages
            }
            db.copy(blockedDomains = nextDomains, messages = nextMessages)
        }
    }

    fun unblockDomain(domain: String) {
        val clean = domain.trim().lowercase().removePrefix("@")
        update { db ->
            db.copy(blockedDomains = db.blockedDomains.filterNot { it.equals(clean, ignoreCase = true) })
        }
    }

    fun addTrustedSender(email: String) {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        update { db ->
            db.copy(
                trustedSenders = (db.trustedSenders + clean).distinct(),
                blockedSenders = db.blockedSenders.filterNot { it.equals(clean, ignoreCase = true) },
            )
        }
    }

    fun removeTrustedSender(email: String) {
        val clean = email.trim().lowercase()
        update { db ->
            db.copy(trustedSenders = db.trustedSenders.filterNot { it.equals(clean, ignoreCase = true) })
        }
    }

    fun addSpamKeyword(keyword: String) {
        val clean = keyword.trim().lowercase()
        if (clean.isEmpty()) return
        update { db ->
            db.copy(spamKeywords = (db.spamKeywords + clean).distinct())
        }
    }

    fun removeSpamKeyword(keyword: String) {
        val clean = keyword.trim().lowercase()
        update { db ->
            db.copy(spamKeywords = db.spamKeywords.filterNot { it.equals(clean, ignoreCase = true) })
        }
    }

    fun markSenderUnsubscribed(email: String) {
        val clean = email.trim().lowercase()
        if (clean.isEmpty()) return
        update { db ->
            db.copy(unsubscribedSenders = (db.unsubscribedSenders + clean).distinct())
        }
    }

    fun scanInboxForSpam(): Int {
        var moved = 0
        update { db ->
            val nextMessages = db.messages.map { m ->
                if (m.folder == MailFolder.INBOX && EmailSpamEngine.evaluate(m, db).isSpam) {
                    moved++
                    m.copy(folder = MailFolder.SPAM)
                } else {
                    m
                }
            }
            db.copy(messages = nextMessages)
        }
        return moved
    }

    fun clearCachedMessages() {
        update { db -> db.copy(messages = emptyList()) }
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
        val needsUpgrade = decoded.accounts.any {
            (it.password.isNotEmpty() && !KrillionSecretBox.isEncrypted(it.password)) ||
                (it.oauthAccessToken.isNotEmpty() && !KrillionSecretBox.isEncrypted(it.oauthAccessToken))
        }
        val decrypted = decryptDatabaseSecrets(decoded)
        if (needsUpgrade) {
            AtomicFileStore.writeTextAtomic(file, EmailJsonCodec.encode(encryptDatabaseSecrets(decrypted)))
        }
        return decrypted
    }

    private fun encryptDatabaseSecrets(db: EmailDatabase): EmailDatabase =
        db.copy(
            accounts = db.accounts.map { acc ->
                acc.copy(
                    password = KrillionSecretBox.encrypt(acc.password),
                    oauthAccessToken = KrillionSecretBox.encrypt(acc.oauthAccessToken),
                )
            },
        )

    private fun decryptDatabaseSecrets(db: EmailDatabase): EmailDatabase =
        db.copy(
            accounts = db.accounts.map { acc ->
                acc.copy(
                    password = KrillionSecretBox.decrypt(acc.password),
                    oauthAccessToken = KrillionSecretBox.decrypt(acc.oauthAccessToken),
                )
            },
        )
}
