plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.launcher"

    defaultConfig {
        applicationId = "com.krillion.launcher"
        versionCode = 37
        versionName = "0.3.1-LAUNCHER-4"
    }
}
