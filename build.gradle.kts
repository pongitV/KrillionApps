plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

val rootDebugApksDir = layout.projectDirectory.dir("apks/debug")
val rootApksDir = layout.projectDirectory.dir("apks")

subprojects {
    pluginManager.withPlugin("com.android.application") {
        val appModuleName = project.name
        val apkSourceDir = layout.buildDirectory.dir("outputs/apk/debug")

        val copyDebugApkToRoot = tasks.register<Copy>("copyDebugApkToRoot") {
            group = "build"
            description = "Copies the debug APK of $appModuleName to the root apks/debug directory."
            from(apkSourceDir)
            include("*.apk")
            into(rootDebugApksDir)
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
            rename { "krillion-$appModuleName-debug.apk" }
        }

        tasks.matching { it.name == "assembleDebug" }.configureEach {
            finalizedBy(copyDebugApkToRoot)
        }
    }
}

tasks.register("assembleAllDebug") {
    group = "build"
    description = "Builds all app debug APKs and collects them into apks/debug."
    dependsOn(
        subprojects
            .filter { it.path.startsWith(":apps:") && it.path.count { ch -> ch == ':' } == 2 }
            .map { "${it.path}:assembleDebug" }
    )
}

tasks.register("testAllDebug") {
    group = "verification"
    description = "Runs all debug unit tests across core and app modules."
    dependsOn(":core:common:testDebugUnitTest")
    dependsOn(
        subprojects
            .filter { it.path.startsWith(":apps:") && it.path.count { ch -> ch == ':' } == 2 }
            .map { "${it.path}:testDebugUnitTest" }
    )
}

tasks.register<Delete>("cleanApks") {
    group = "build"
    description = "Deletes generated APKs in the root apks directory."
    delete(rootApksDir)
}
