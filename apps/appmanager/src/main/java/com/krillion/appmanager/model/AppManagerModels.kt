package com.krillion.appmanager.model

enum class DebloatTier {
    RECOMMENDED,
    ADVANCED,
    EXPERT,
    UNSAFE,
    UNKNOWN,
}

enum class ComponentKind {
    ACTIVITY,
    SERVICE,
    RECEIVER,
    PROVIDER,
}

enum class PackageSortMode {
    NAME,
    SIZE,
    UPDATED,
    TRACKERS,
}

data class DebloatAdvice(
    val packagePrefix: String,
    val tier: DebloatTier,
    val description: String,
)

data class TrackerHit(
    val trackerName: String,
    val matchedClass: String,
)

data class ComponentEntry(
    val name: String,
    val kind: ComponentKind,
    val exported: Boolean,
    val enabled: Boolean,
)

data class ManagedAppEntry(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val isSystem: Boolean,
    val isEnabled: Boolean,
    val isUpdatedSystem: Boolean,
    val targetSdk: Int,
    val minSdk: Int,
    val apkSizeBytes: Long,
    val sourceDir: String,
    val installerPackage: String,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val requestedPermissions: List<String>,
    val grantedPermissions: List<String>,
    val components: List<ComponentEntry>,
    val debloatTier: DebloatTier,
    val debloatNote: String,
    val trackers: List<TrackerHit>,
    val uid: Int = -1,
)

data class AppOpsPermissionGroup(
    val fullPermission: String,
    val shortName: String,
    val apps: List<ManagedAppEntry>,
)
