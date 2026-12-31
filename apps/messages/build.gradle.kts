plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.messages"

    defaultConfig {
        applicationId = "com.krillion.messages"
        versionCode = 26
        versionName = "0.3.6-RC-1"
    }
}
