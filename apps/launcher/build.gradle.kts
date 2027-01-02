plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.launcher"

    defaultConfig {
        applicationId = "com.krillion.launcher"
        versionCode = 44
        versionName = "0.3.6-LAUNCHER-1"
    }
}

dependencies { implementation(project(":core:integration")) }
