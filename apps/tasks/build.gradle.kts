plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.tasks"

    defaultConfig {
        applicationId = "com.krillion.tasks"
        versionCode = 17
        versionName = "0.2.12"
    }
}
