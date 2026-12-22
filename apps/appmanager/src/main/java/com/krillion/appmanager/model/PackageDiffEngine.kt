package com.krillion.appmanager.model

import com.krillion.core.common.KrillionJson

data class PackageSnapshot(
    val packageName: String,
    val versionCode: Long,
    val permissions: List<String>,
)

data class PackageDiffReport(
    val packageName: String,
    val oldVersion: Long,
    val newVersion: Long,
    val addedPermissions: List<String>,
    val removedPermissions: List<String>,
)

// Compara snapshots locais de pacotes instalados para detectar mudanças de versão e permissões
object PackageDiffEngine {
    fun diffSnapshots(
        previous: List<PackageSnapshot>,
        current: List<PackageSnapshot>,
    ): List<PackageDiffReport> {
        val prevMap = previous.associateBy { it.packageName }
        return current.mapNotNull { cur ->
            val old = prevMap[cur.packageName] ?: return@mapNotNull null
            val oldSet = old.permissions.toSet()
            val curSet = cur.permissions.toSet()
            val added = (curSet - oldSet).sorted()
            val removed = (oldSet - curSet).sorted()
            if (old.versionCode != cur.versionCode || added.isNotEmpty() || removed.isNotEmpty()) {
                PackageDiffReport(
                    packageName = cur.packageName,
                    oldVersion = old.versionCode,
                    newVersion = cur.versionCode,
                    addedPermissions = added,
                    removedPermissions = removed,
                )
            } else {
                null
            }
        }
    }

    fun encodeSnapshots(snapshots: List<PackageSnapshot>): String = buildString {
        append("{\"items\":[")
        snapshots.forEachIndexed { idx, s ->
            if (idx > 0) append(',')
            append("{\"pkg\":")
            KrillionJson.appendQuoted(this, s.packageName)
            append(",\"ver\":")
            append(s.versionCode)
            append(",\"perms\":")
            KrillionJson.appendStringList(this, s.permissions)
            append('}')
        }
        append("]}")
    }

    fun decodeSnapshots(raw: String): List<PackageSnapshot> {
        if (raw.isBlank()) return emptyList()
        val root = KrillionJson.parseObject(raw) ?: return emptyList()
        val parsed = root["items"] as? List<*> ?: return emptyList()
        return parsed.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val pkg = map["pkg"] as? String ?: return@mapNotNull null
            val ver = (map["ver"] as? Number)?.toLong() ?: 0L
            val perms = (map["perms"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            PackageSnapshot(packageName = pkg, versionCode = ver, permissions = perms)
        }
    }
}
