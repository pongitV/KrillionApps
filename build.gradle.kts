import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

val rootDebugApksDir = layout.projectDirectory.dir("apks/debug")
val rootReleaseApksDir = layout.projectDirectory.dir("apks/release")
val activeApps = file("tools/active-apps.txt").readLines().filter(String::isNotBlank)
require(activeApps.isNotEmpty() && activeApps.distinct().size == activeApps.size)
activeApps.forEach { require(findProject(":apps:$it") != null) { "Unknown app: $it" } }

subprojects {
    pluginManager.withPlugin("com.android.application") {
        val appModuleName = project.name
        val libsCatalog = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")

        extensions.configure(ApplicationExtension::class.java) {
            compileSdk = 36

            defaultConfig {
                minSdk = 26
                targetSdk = 36
                testInstrumentationRunner = "com.krillion.quality.SuiteSmoke"

            }

            sourceSets.getByName("androidTest").kotlin.srcDir(rootProject.file("tools/androidTest/java"))

            val ksPath = System.getenv("KRILLION_KEYSTORE_PATH")
            val ksPass = System.getenv("KRILLION_KEYSTORE_PASSWORD")
            val keyAlias = System.getenv("KRILLION_KEY_ALIAS")
            val keyPass = System.getenv("KRILLION_KEY_PASSWORD")
            val releaseSigning = if (
                !ksPath.isNullOrBlank() &&
                !ksPass.isNullOrBlank() &&
                !keyAlias.isNullOrBlank() &&
                !keyPass.isNullOrBlank() &&
                file(ksPath).exists()
            ) {
                signingConfigs.create("release") {
                    storeFile = file(ksPath)
                    storePassword = ksPass
                    this.keyAlias = keyAlias
                    this.keyPassword = keyPass
                }
            } else {
                signingConfigs.getByName("debug")
            }

            buildTypes {
                getByName("release") {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    signingConfig = releaseSigning
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro",
                    )
                }
            }

            buildFeatures {
                compose = true
                buildConfig = true
            }

            testOptions {
                unitTests.isReturnDefaultValues = true
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
        }

        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:common"))
            add("implementation", libsCatalog.findLibrary("androidx-core-ktx").get())
            add("implementation", libsCatalog.findLibrary("androidx-activity-compose").get())
            add("implementation", libsCatalog.findLibrary("androidx-lifecycle-runtime-ktx").get())
            add("implementation", libsCatalog.findLibrary("androidx-lifecycle-runtime-compose").get())
            add("implementation", libsCatalog.findLibrary("androidx-datastore-preferences").get())
            add("debugImplementation", libsCatalog.findLibrary("androidx-compose-ui-tooling").get())
            add("testImplementation", libsCatalog.findLibrary("junit").get())
        }

        val apkSourceDir = layout.buildDirectory.dir("outputs/apk/debug")
        val releaseApkSourceDir = layout.buildDirectory.dir("outputs/apk/release")

        val copyDebugApkToRoot = tasks.register<Copy>("copyDebugApkToRoot") {
            group = "build"
            description = "Copies the debug APK of $appModuleName to the root apks/debug directory."
            from(apkSourceDir)
            include("*.apk")
            into(rootDebugApksDir)
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
            rename { "krillion-$appModuleName-debug.apk" }
        }

        val copyReleaseApkToRoot = tasks.register<Copy>("copyReleaseApkToRoot") {
            group = "build"
            description = "Copies the release APK of $appModuleName to the root apks/release directory."
            from(releaseApkSourceDir)
            include("*.apk")
            into(rootReleaseApksDir)
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
            rename { "krillion-$appModuleName-release.apk" }
        }

        tasks.matching { it.name == "assembleDebug" }.configureEach {
            finalizedBy(copyDebugApkToRoot)
        }
        tasks.matching { it.name == "assembleRelease" }.configureEach {
            finalizedBy(copyReleaseApkToRoot)
        }
    }
}

tasks.register("assembleAllDebug") {
    group = "build"
    description = "Builds all app debug APKs and collects them into apks/debug."
    dependsOn(
        activeApps.map { ":apps:$it:assembleDebug" }
    )
}

tasks.register("assembleAllRelease") {
    group = "build"
    description = "Builds all app R8-minified release APKs and collects them into apks/release."
    dependsOn(
        activeApps.map { ":apps:$it:assembleRelease" }
    )
}

tasks.register("testAllDebug") {
    group = "verification"
    description = "Runs all debug unit tests across core and app modules."
    dependsOn(":core:common:testDebugUnitTest")
    dependsOn(":core:designsystem:testDebugUnitTest")
    dependsOn(":core:video:testDebugUnitTest")
    dependsOn(
        subprojects
            .filter { it.path.startsWith(":apps:") && it.path.count { ch -> ch == ':' } == 2 }
            .map { "${it.path}:testDebugUnitTest" }
    )
}

tasks.register<Delete>("cleanApks") {
    group = "build"
    description = "Deletes generated APKs in the root apks directory."
    delete(rootDebugApksDir, rootReleaseApksDir)
}

tasks.register("assembleSuiteUiTests") {
    group = "verification"
    description = "Builds app and smoke test APKs for each active application."
    dependsOn("assembleAllDebug")
    dependsOn(activeApps.map { ":apps:$it:assembleDebugAndroidTest" })
}
