plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.launcher"

    defaultConfig {
        applicationId = "com.krillion.launcher"
        versionCode = 19
        versionName = "0.2.8-LAUNCHER1"
    }
}
