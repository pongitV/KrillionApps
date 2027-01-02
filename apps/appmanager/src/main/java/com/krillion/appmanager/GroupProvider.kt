package com.krillion.appmanager

import android.content.*
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.MatrixCursor
import android.net.Uri
import android.provider.Settings
import com.krillion.freezer.data.FreezerRepository

/** Only explicit group members. Never expose system, protected or core input apps. */
class GroupProvider : ContentProvider() {
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?): MatrixCursor {
        val c = requireNotNull(context)
        val pm = c.packageManager
        check(callingPackage == "com.krillion.automations" &&
            pm.checkSignatures(android.os.Binder.getCallingUid(), android.os.Process.myUid()) == PackageManager.SIGNATURE_MATCH)
        val db = FreezerRepository(c).database.value
        val ime = Settings.Secure.getString(c.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = pm.queryIntentActivities(home, 0).map { it.activityInfo.packageName }.toSet()
        val cursor = MatrixCursor(arrayOf("id", "label", "package"))
        for ((pkg, ids) in db.appGroups) {
            if (pkg in db.whitelist || pkg == ime || pkg in launchers ||
                pkg.startsWith("com.krillion.") || pkg == "moe.shizuku.privileged.api") continue
            val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
            if (info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) continue
            for (group in db.groups) {
                if (!group.rule.startsWith("group:", ignoreCase = true)) continue
                val tag = group.rule.removePrefix("group:").trim().ifBlank { group.id }
                if (tag in ids) cursor.addRow(arrayOf(group.id, group.label, pkg))
            }
        }
        return cursor
    }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}
