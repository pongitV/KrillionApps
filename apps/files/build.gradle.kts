plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.files"

    defaultConfig {
        applicationId = "com.krillion.files"
        versionCode = 30
        versionName = "0.3.6-RC-1"
    }
}
