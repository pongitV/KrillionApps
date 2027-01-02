plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.habits"

    defaultConfig {
        applicationId = "com.krillion.habits"
        versionCode = 1
        versionName = "0.3.6-HABITS-1"
    }
}
