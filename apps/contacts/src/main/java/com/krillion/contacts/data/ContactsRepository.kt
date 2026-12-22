package com.krillion.contacts.data

import android.content.Context
import com.krillion.contacts.model.ContactItem
import com.krillion.contacts.model.ContactsDatabase
import com.krillion.contacts.model.ContactsEngine
import com.krillion.contacts.model.ContactsJsonCodec
import com.krillion.contacts.model.VCardCodec
import com.krillion.contacts.model.defaultContactGroups
import com.krillion.core.common.AtomicFileStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repositório local do Krillion Contacts com persistência atômica JSON e importação/exportação `.vcf`.
 */
class ContactsRepository(context: Context) {
    private val dbFile = File(context.applicationContext.filesDir, "krillion_contacts_db.json")
    private val mutex = Mutex()

    private val _database = MutableStateFlow(loadInitialDatabase())
    val database: StateFlow<ContactsDatabase> = _database.asStateFlow()

    private fun loadInitialDatabase(): ContactsDatabase {
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return ContactsDatabase()
        return runCatching { ContactsJsonCodec.decode(raw) }.getOrDefault(ContactsDatabase())
    }

    private suspend fun mutate(transform: (ContactsDatabase) -> ContactsDatabase) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_database.value)
                AtomicFileStore.writeTextAtomic(dbFile, ContactsJsonCodec.encode(updated))
                _database.value = updated
            }
        }
    }

    suspend fun upsertContact(contact: ContactItem) {
        mutate { db ->
            val updatedList = if (db.contacts.any { it.id == contact.id }) {
                db.contacts.map { if (it.id == contact.id) contact else it }
            } else {
                db.contacts + contact
            }
            val mergedGroups = (db.groups + contact.groups).distinct()
            db.copy(contacts = updatedList, groups = mergedGroups)
        }
    }

    suspend fun toggleFavorite(contactId: String) {
        mutate { db ->
            db.copy(
                contacts = db.contacts.map {
                    if (it.id == contactId) it.copy(isFavorite = !it.isFavorite) else it
                },
            )
        }
    }

    suspend fun deleteContact(contactId: String) {
        mutate { db ->
            db.copy(contacts = db.contacts.filterNot { it.id == contactId })
        }
    }

    suspend fun createGroup(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutate { db ->
            if (db.groups.any { it.equals(clean, ignoreCase = true) }) db
            else db.copy(groups = db.groups + clean)
        }
    }

    suspend fun renameGroup(oldName: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        mutate { db ->
            val newGroups = db.groups.map { if (it == oldName) clean else it }.distinct()
            val newContacts = db.contacts.map { c ->
                if (oldName in c.groups) {
                    c.copy(groups = (c.groups - oldName) + clean)
                } else {
                    c
                }
            }
            db.copy(groups = newGroups, contacts = newContacts)
        }
    }

    suspend fun deleteGroup(name: String) {
        mutate { db ->
            db.copy(
                groups = db.groups.filterNot { it == name },
                contacts = db.contacts.map { c -> c.copy(groups = c.groups - name) },
            )
        }
    }

    suspend fun moveGroup(name: String, delta: Int) {
        mutate { db ->
            val idx = db.groups.indexOf(name)
            if (idx == -1) return@mutate db
            val targetIdx = (idx + delta).coerceIn(0, db.groups.lastIndex)
            if (idx == targetIdx) return@mutate db
            val mutable = db.groups.toMutableList()
            val moved = mutable.removeAt(idx)
            mutable.add(targetIdx, moved)
            db.copy(groups = mutable)
        }
    }

    suspend fun resetDefaultGroups() {
        mutate { db ->
            val merged = (defaultContactGroups() + db.contacts.flatMap { it.groups }).distinct()
            db.copy(groups = merged)
        }
    }

    suspend fun mergeDuplicateCluster(cluster: List<ContactItem>) {
        if (cluster.size < 2) return
        val merged = ContactsEngine.mergeContacts(cluster)
        val removedIds = cluster.map { it.id }.toSet() - merged.id
        mutate { db ->
            db.copy(
                contacts = db.contacts
                    .filterNot { it.id in removedIds }
                    .map { if (it.id == merged.id) merged else it },
            )
        }
    }

    suspend fun importContacts(entries: List<ContactItem>): Int {
        if (entries.isEmpty()) return 0
        var added = 0
        mutate { db ->
            val existingKeys = db.contacts.map { it.displayName.trim().lowercase() }.toMutableSet()
            val newItems = entries.filter { item ->
                val key = item.displayName.trim().lowercase()
                val isNew = key.isNotEmpty() && key !in existingKeys
                if (isNew) existingKeys += key
                isNew
            }
            added = newItems.size
            val newGroups = (db.groups + newItems.flatMap { it.groups }).distinct()
            db.copy(contacts = db.contacts + newItems, groups = newGroups)
        }
        return added
    }

    suspend fun exportVCard(): String = withContext(Dispatchers.IO) {
        mutex.withLock { VCardCodec.exportVCard(_database.value.contacts) }
    }

    suspend fun importVCard(rawVcf: String): Int = runCatching {
        importContacts(VCardCodec.importVCard(rawVcf))
    }.getOrDefault(0)

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock { ContactsJsonCodec.encode(_database.value) }
    }

    suspend fun importBackupJson(rawJson: String): Boolean = runCatching {
        val decoded = ContactsJsonCodec.decode(rawJson)
        mutate { current ->
            val mergedContacts = (current.contacts + decoded.contacts).distinctBy { it.id }
            val mergedGroups = (current.groups + decoded.groups).distinct()
            current.copy(contacts = mergedContacts, groups = mergedGroups)
        }
        true
    }.getOrDefault(false)
}
