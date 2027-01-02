plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.tasks"

    defaultConfig {
        applicationId = "com.krillion.tasks"
        versionCode = 30
        versionName = "0.3.6-TASKS-1"
    }
}

dependencies { implementation(project(":core:integration")) }
