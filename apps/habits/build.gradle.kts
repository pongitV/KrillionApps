plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.habits"

    defaultConfig {
        applicationId = "com.krillion.habits"
        versionCode = 2
        versionName = "0.3.6-HABITS-2"
    }
}
