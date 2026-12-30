plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.tasks"

    defaultConfig {
        applicationId = "com.krillion.tasks"
        versionCode = 25
        versionName = "0.3.2-TASKS-2"
    }
}
