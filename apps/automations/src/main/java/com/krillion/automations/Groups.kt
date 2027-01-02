package com.krillion.automations

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.krillion.core.common.KrillionSanitizer
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class FreezerGroup(val id: String, val name: String, val members: List<String>)

internal suspend fun Context.userGroups(): List<FreezerGroup> = withContext(Dispatchers.IO) {
    val provider = "com.krillion.appmanager.groups"
    val manager = "com.krillion.appmanager"
    val pm = packageManager
    if (pm.resolveContentProvider(provider, 0)?.packageName != manager ||
        pm.checkSignatures(manager, packageName) != PackageManager.SIGNATURE_MATCH) return@withContext emptyList()
    val groups = mutableMapOf<Pair<String,String>, MutableSet<String>>()
    contentResolver.query(Uri.parse("content://$provider"), null, null, null, null)?.use { rows ->
        while (rows.moveToNext()) {
            val pkg = rows.getString(2)
            if (KrillionSanitizer.isValidPackageName(pkg) && !pkg.startsWith("com.krillion.")) {
                groups.getOrPut(rows.getString(0) to rows.getString(1)) { sortedSetOf() }.add(pkg)
            }
        }
    }
    groups.map { (key, members) -> FreezerGroup(key.first, key.second, members.toList()) }
}

internal suspend fun Context.applyGroup(value: String, suspendApps: Boolean) {
    val group = userGroups().first { it.id == value.substringBefore('|') }
    val op = if (suspendApps) "suspend" else "unsuspend"
    val user = android.os.Process.myUid() / 100000
    for (members in group.members.chunked(20)) {
        val result = KrillionShizukuBridge.runShizukuCommand(this,
            "cmd package $op --user $user " + members.joinToString(" "), 15000).getOrThrow()
        check(members.all { pkg -> result.lineSequence().any { pkg in it && it.endsWith(suspendApps.toString()) } })
    }
}
