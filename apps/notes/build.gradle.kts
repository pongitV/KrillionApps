plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.notes"

    defaultConfig {
        applicationId = "com.krillion.notes"
        versionCode = 23
        versionName = "0.3.2-NOTES-2"
    }
}
