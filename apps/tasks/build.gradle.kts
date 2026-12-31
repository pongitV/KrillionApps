plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.tasks"

    defaultConfig {
        applicationId = "com.krillion.tasks"
        versionCode = 29
        versionName = "0.3.6-RC-1"
    }
}
