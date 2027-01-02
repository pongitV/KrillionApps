plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.notes"

    defaultConfig {
        applicationId = "com.krillion.notes"
        versionCode = 28
        versionName = "0.3.6-NOTES-1"
    }
}

dependencies { implementation(project(":core:integration")) }
