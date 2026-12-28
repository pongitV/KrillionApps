plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.launcher"

    defaultConfig {
        applicationId = "com.krillion.launcher"
        versionCode = 31
        versionName = "0.2.14-LAUNCHER2"
    }
}
