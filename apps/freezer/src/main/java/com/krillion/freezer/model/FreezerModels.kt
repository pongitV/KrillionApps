package com.krillion.freezer.model

import com.krillion.core.common.KrillionFilterItem

enum class FreezeMode {
    DISABLE,
    SUSPEND,
    HIDE,
}

data class AutoFreezePolicy(
    val enabledOnScreenOff: Boolean = false,
    val delayMinutes: Int = 5,
    val skipWhileCharging: Boolean = true,
    val skipForegroundApp: Boolean = true,
)

data class FreezerAppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val isSuspended: Boolean,
) {
    val isFrozen: Boolean get() = !isEnabled || isSuspended
}

data class FreezerDatabase(
    val freezeMode: FreezeMode = FreezeMode.DISABLE,
    val groups: List<KrillionFilterItem> = defaultFreezeGroups(),
    val appGroups: Map<String, List<String>> = emptyMap(),
    val whitelist: List<String> = defaultProtectedPackages().sorted(),
    val policy: AutoFreezePolicy = AutoFreezePolicy(),
)

/**
 * Grupos editáveis padrão inspirados no Hail para congelamento em lote por categoria.
 */
fun defaultFreezeGroups(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "social", label = "Social", rule = "group:social"),
    KrillionFilterItem(id = "shopping", label = "Shopping", rule = "group:shopping"),
    KrillionFilterItem(id = "games", label = "Games", rule = "group:games"),
    KrillionFilterItem(id = "bloat", label = "Bloat", rule = "group:bloat"),
    KrillionFilterItem(id = "frozen", label = "Frozen", rule = "state:frozen"),
)

/**
 * Pacotes essenciais protegidos por padrão contra congelamento acidental.
 */
fun defaultProtectedPackages(): Set<String> = setOf(
    "com.krillion.freezer",
    "com.krillion.manager",
    "com.android.systemui",
    "com.android.settings",
    "com.android.phone",
)
