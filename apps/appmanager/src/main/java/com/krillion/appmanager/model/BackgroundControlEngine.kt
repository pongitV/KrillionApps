package com.krillion.appmanager.model

enum class BackgroundRunMode {
    UNRESTRICTED,
    OPTIMIZED,
    RESTRICTED,
}

data class AppBackgroundState(
    val runMode: BackgroundRunMode = BackgroundRunMode.OPTIMIZED,
    val backgroundDataRestricted: Boolean = false,
)

data class BackgroundSnapshot(
    val restrictedPackages: Set<String> = emptySet(),
    val unrestrictedPackages: Set<String> = emptySet(),
    val restrictedDataUids: Set<Int> = emptySet(),
) {
    fun stateFor(packageName: String, uid: Int): AppBackgroundState {
        val runMode = when {
            packageName in restrictedPackages -> BackgroundRunMode.RESTRICTED
            packageName in unrestrictedPackages -> BackgroundRunMode.UNRESTRICTED
            else -> BackgroundRunMode.OPTIMIZED
        }
        return AppBackgroundState(
            runMode = runMode,
            backgroundDataRestricted = uid > 0 && uid in restrictedDataUids,
        )
    }
}

/**
 * Motor puro para controle de execução em segundo plano (estilo NoMoreBackground)
 * via Shizuku / Root usando AppOps, Doze whitelist, standby buckets, netpolicy e archive.
 */
object BackgroundControlEngine {
    private val PROTECTED_PACKAGES = setOf(
        "com.krillion.appmanager",
        "moe.shizuku.privileged.api",
        "android",
        "com.android.systemui",
        "com.android.phone",
    )

    private const val MARKER_IGNORE = "__BG_IGNORE__"
    private const val MARKER_DENY = "__BG_DENY__"
    private const val MARKER_WHITELIST = "__BG_WHITELIST__"
    private const val MARKER_NETPOLICY = "__BG_NETPOLICY__"
    private val NUMBER_TOKEN_REGEX = Regex("\\b\\d+\\b")

    fun isProtectedBackgroundPackage(packageName: String): Boolean =
        packageName.trim() in PROTECTED_PACKAGES

    fun buildQueryAllStatesCommand(): String = listOf(
        "echo \"$MARKER_IGNORE\"",
        "cmd appops query-op --user current RUN_ANY_IN_BACKGROUND ignore 2>/dev/null || true",
        "echo \"$MARKER_DENY\"",
        "cmd appops query-op --user current RUN_ANY_IN_BACKGROUND deny 2>/dev/null || true",
        "echo \"$MARKER_WHITELIST\"",
        "cmd deviceidle whitelist 2>/dev/null || dumpsys deviceidle whitelist 2>/dev/null || true",
        "echo \"$MARKER_NETPOLICY\"",
        "cmd netpolicy list restrict-background-blacklist 2>/dev/null || true",
    ).joinToString("\n")

    fun parseQueryAllStatesOutput(raw: String): BackgroundSnapshot {
        val restricted = LinkedHashSet<String>()
        val unrestricted = LinkedHashSet<String>()
        val restrictedUids = LinkedHashSet<Int>()
        var section = ""
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            when (trimmed) {
                MARKER_IGNORE, MARKER_DENY, MARKER_WHITELIST, MARKER_NETPOLICY -> {
                    section = trimmed
                    return@forEach
                }
            }
            when (section) {
                MARKER_IGNORE, MARKER_DENY -> {
                    trimmed.split(Regex("\\s+")).forEach { token ->
                        if (token.contains('.') && AppOpsShizukuEngine.isSafeIdentifier(token)) {
                            restricted += token
                        }
                    }
                }
                MARKER_WHITELIST -> {
                    val parts = trimmed.split(',')
                    if (parts.size >= 2) {
                        val kind = parts[0].trim()
                        val pkg = parts[1].trim()
                        if ((kind == "user" || kind == "user-excidle") &&
                            pkg.contains('.') &&
                            AppOpsShizukuEngine.isSafeIdentifier(pkg)
                        ) {
                            unrestricted += pkg
                        }
                    }
                }
                MARKER_NETPOLICY -> {
                    NUMBER_TOKEN_REGEX.findAll(trimmed).forEach { match ->
                        match.value.toIntOrNull()?.takeIf { it > 0 }?.let { restrictedUids += it }
                    }
                }
            }
        }
        return BackgroundSnapshot(
            restrictedPackages = restricted,
            unrestrictedPackages = unrestricted,
            restrictedDataUids = restrictedUids,
        )
    }

    fun buildSetRunModeCommand(packageName: String, mode: BackgroundRunMode): String? {
        val pkg = packageName.trim()
        if (!AppOpsShizukuEngine.isSafeIdentifier(pkg)) return null
        return when (mode) {
            BackgroundRunMode.UNRESTRICTED -> listOf(
                "(cmd deviceidle whitelist +$pkg 2>/dev/null || dumpsys deviceidle whitelist +$pkg 2>/dev/null || true)",
                "cmd appops set --user current $pkg RUN_IN_BACKGROUND allow 2>/dev/null || true",
                "cmd appops set --uid $pkg RUN_ANY_IN_BACKGROUND allow 2>/dev/null || true",
                "am set-standby-bucket --user current $pkg active 2>/dev/null || true",
                "cmd appops set --user current $pkg RUN_ANY_IN_BACKGROUND allow",
            )
            BackgroundRunMode.OPTIMIZED -> listOf(
                "cmd deviceidle whitelist -$pkg 2>/dev/null || true",
                "dumpsys deviceidle whitelist -$pkg 2>/dev/null || true",
                "cmd deviceidle except-idle-whitelist -$pkg 2>/dev/null || true",
                "cmd appops set --user current $pkg RUN_IN_BACKGROUND allow 2>/dev/null || true",
                "cmd appops set --uid $pkg RUN_ANY_IN_BACKGROUND allow 2>/dev/null || true",
                "am set-standby-bucket --user current $pkg working_set 2>/dev/null || true",
                "cmd appops set --user current $pkg RUN_ANY_IN_BACKGROUND allow",
            )
            BackgroundRunMode.RESTRICTED -> listOf(
                "cmd deviceidle whitelist -$pkg 2>/dev/null || true",
                "dumpsys deviceidle whitelist -$pkg 2>/dev/null || true",
                "cmd deviceidle except-idle-whitelist -$pkg 2>/dev/null || true",
                "cmd appops set --user current $pkg RUN_IN_BACKGROUND ignore 2>/dev/null || true",
                "cmd appops set --uid $pkg RUN_ANY_IN_BACKGROUND ignore 2>/dev/null || true",
                "(am set-standby-bucket --user current $pkg restricted 2>/dev/null || am set-standby-bucket --user current $pkg rare 2>/dev/null || true)",
                "cmd appops set --user current $pkg RUN_ANY_IN_BACKGROUND ignore",
            )
        }.joinToString("\n")
    }

    fun buildSetBackgroundDataCommand(uid: Int, restrict: Boolean): String? {
        if (uid < 10_000) return null
        val verb = if (restrict) "add" else "remove"
        return "cmd netpolicy $verb restrict-background-blacklist $uid"
    }

    fun buildForceStopCommand(packageName: String): String? {
        val pkg = packageName.trim()
        if (!AppOpsShizukuEngine.isSafeIdentifier(pkg)) return null
        return "am force-stop --user current $pkg"
    }

    fun buildFreezeToggleCommand(packageName: String, freeze: Boolean): String? {
        val pkg = packageName.trim()
        if (!AppOpsShizukuEngine.isSafeIdentifier(pkg)) return null
        val action = if (freeze) "disable-user" else "enable"
        return "pm $action --user current $pkg"
    }

    fun buildArchiveCommand(packageName: String): String? {
        val pkg = packageName.trim()
        if (!AppOpsShizukuEngine.isSafeIdentifier(pkg)) return null
        return "pm archive --user current $pkg"
    }

    fun buildBatchRestrictCommand(
        targets: List<Pair<String, Int>>,
        restrictData: Boolean,
        forceStop: Boolean,
    ): String? {
        val valid = targets.mapNotNull { (rawPkg, uid) ->
            val pkg = rawPkg.trim()
            if (AppOpsShizukuEngine.isSafeIdentifier(pkg) && !isProtectedBackgroundPackage(pkg)) {
                pkg to uid
            } else {
                null
            }
        }.distinctBy { it.first }
        if (valid.isEmpty()) return null
        val cmds = mutableListOf<String>()
        valid.forEach { (pkg, uid) ->
            cmds += "cmd deviceidle whitelist -$pkg 2>/dev/null || true"
            cmds += "dumpsys deviceidle whitelist -$pkg 2>/dev/null || true"
            cmds += "cmd deviceidle except-idle-whitelist -$pkg 2>/dev/null || true"
            cmds += "cmd appops set --user current $pkg RUN_IN_BACKGROUND ignore 2>/dev/null || true"
            cmds += "cmd appops set --uid $pkg RUN_ANY_IN_BACKGROUND ignore 2>/dev/null || true"
            cmds += "(am set-standby-bucket --user current $pkg restricted 2>/dev/null || am set-standby-bucket --user current $pkg rare 2>/dev/null || true)"
            cmds += "cmd appops set --user current $pkg RUN_ANY_IN_BACKGROUND ignore"
            if (restrictData && uid >= 10_000) {
                cmds += "cmd netpolicy add restrict-background-blacklist $uid 2>/dev/null || true"
            }
            if (forceStop) {
                cmds += "am force-stop --user current $pkg 2>/dev/null || true"
            }
        }
        return cmds.joinToString("\n")
    }
}
