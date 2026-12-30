package com.krillion.freezer.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON puro em Kotlin para persistir grupos editáveis, whitelist e política de congelamento.
 */
object FreezerJsonCodec {
    fun encode(db: FreezerDatabase): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"freezeMode\": "); KrillionJson.appendQuoted(sb, db.freezeMode.name)
        sb.append(",\n  \"policy\": {")
        sb.append("\"enabledOnScreenOff\": ").append(db.policy.enabledOnScreenOff)
        sb.append(", \"delayMinutes\": ").append(db.policy.delayMinutes)
        sb.append(", \"skipWhileCharging\": ").append(db.policy.skipWhileCharging)
        sb.append(", \"skipForegroundApp\": ").append(db.policy.skipForegroundApp)
        sb.append("},\n  \"groups\": ")
        KrillionFilterJson.appendFilterList(sb, db.groups)
        sb.append(",\n  \"whitelist\": "); KrillionJson.appendStringList(sb, db.whitelist)
        sb.append(",\n  \"appGroups\": {\n")
        val entries = db.appGroups.entries.toList()
        entries.forEachIndexed { idx, (pkg, ids) ->
            if (idx > 0) sb.append(",\n")
            sb.append("    "); KrillionJson.appendQuoted(sb, pkg)
            sb.append(": "); KrillionJson.appendStringList(sb, ids)
        }
        sb.append("\n  }\n}")
        return sb.toString()
    }

    fun decode(raw: String): FreezerDatabase? {
        if (raw.isBlank()) return null
        return runCatching {
            val root = KrillionJson.parseObject(raw) ?: return null
            val mode = runCatching { FreezeMode.valueOf((root["freezeMode"] as? String).orEmpty()) }
                .getOrDefault(FreezeMode.DISABLE)
            val polMap = root["policy"] as? Map<*, *>
            val policy = AutoFreezePolicy(
                enabledOnScreenOff = (polMap?.get("enabledOnScreenOff") as? Boolean) ?: false,
                delayMinutes = (polMap?.get("delayMinutes") as? Number)?.toInt() ?: 5,
                skipWhileCharging = (polMap?.get("skipWhileCharging") as? Boolean) ?: true,
                skipForegroundApp = (polMap?.get("skipForegroundApp") as? Boolean) ?: true,
            )
            val groups = KrillionFilterJson.parseFilterList(root["groups"]).ifEmpty { defaultFreezeGroups() }
            val whitelist = (root["whitelist"] as? List<*>)?.mapNotNull { it as? String }
                ?.distinct()
                ?: defaultProtectedPackages().sorted()
            val rawMap = root["appGroups"] as? Map<*, *>
            val appGroups = buildMap<String, List<String>> {
                rawMap?.forEach { (k, v) ->
                    val pkg = k as? String ?: return@forEach
                    if (!com.krillion.core.common.KrillionSanitizer.isValidPackageName(pkg)) return@forEach
                    val list = (v as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    if (list.isNotEmpty()) put(pkg, list)
                }
            }
            FreezerDatabase(
                freezeMode = mode,
                groups = groups,
                appGroups = appGroups,
                whitelist = whitelist,
                policy = policy,
            )
        }.getOrNull()
    }
}
