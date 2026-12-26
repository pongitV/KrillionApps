plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.messages"

    defaultConfig {
        applicationId = "com.krillion.messages"
        versionCode = 15
        versionName = "0.2.10"
    }
}
