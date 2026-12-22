package com.krillion.freezer.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.freezer.model.AutoFreezePolicy
import com.krillion.freezer.model.FreezeMode
import com.krillion.freezer.model.FreezerDatabase
import com.krillion.freezer.model.FreezerJsonCodec
import com.krillion.freezer.model.defaultFreezeGroups
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório local em JSON para grupos editáveis de congelamento, whitelist e automação.
 */
class FreezerRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_freezer_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<FreezerDatabase> = _database.asStateFlow()

    fun setFreezeMode(mode: FreezeMode) {
        update { it.copy(freezeMode = mode) }
    }

    fun updatePolicy(transform: (AutoFreezePolicy) -> AutoFreezePolicy) {
        update { it.copy(policy = transform(it.policy)) }
    }

    fun addGroup(label: String, rule: String) {
        val cleanRule = rule.ifBlank { "group:${label.trim().lowercase().replace(' ', '_')}" }
        update { db -> db.copy(groups = KrillionFilterMutations.addFilter(db.groups, label, cleanRule)) }
    }

    fun updateGroup(id: String, label: String, rule: String) {
        update { db -> db.copy(groups = KrillionFilterMutations.updateFilter(db.groups, id, label, rule)) }
    }

    fun deleteGroup(id: String) {
        update { db -> db.copy(groups = KrillionFilterMutations.deleteFilter(db.groups, id)) }
    }

    fun moveGroup(id: String, delta: Int) {
        update { db -> db.copy(groups = KrillionFilterMutations.moveFilter(db.groups, id, delta)) }
    }

    fun resetGroups() {
        update { db -> db.copy(groups = defaultFreezeGroups()) }
    }

    fun toggleAppInGroup(packageName: String, groupId: String) {
        update { db ->
            val current = db.appGroups[packageName].orEmpty()
            val updated = if (groupId in current) current - groupId else current + groupId
            val nextMap = db.appGroups.toMutableMap()
            if (updated.isEmpty()) nextMap.remove(packageName) else nextMap[packageName] = updated
            db.copy(appGroups = nextMap)
        }
    }

    fun toggleWhitelist(packageName: String) {
        update { db ->
            val next = if (packageName in db.whitelist) db.whitelist - packageName else db.whitelist + packageName
            db.copy(whitelist = next.sorted())
        }
    }

    fun exportJson(): String = FreezerJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = FreezerJsonCodec.decode(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, FreezerJsonCodec.encode(parsed))
        return true
    }

    private fun update(transform: (FreezerDatabase) -> FreezerDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, FreezerJsonCodec.encode(next))
    }

    private fun loadInitial(): FreezerDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return FreezerJsonCodec.decode(raw) ?: FreezerDatabase()
    }
}
