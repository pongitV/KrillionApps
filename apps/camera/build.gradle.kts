plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.camera"

    defaultConfig {
        applicationId = "com.krillion.camera"
        versionCode = 15
        versionName = "0.2.11"
    }
}
