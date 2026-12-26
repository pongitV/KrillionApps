plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.gallery"

    defaultConfig {
        applicationId = "com.krillion.gallery"
        versionCode = 17
        versionName = "0.2.11"
    }
}
