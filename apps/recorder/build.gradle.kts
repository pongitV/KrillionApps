plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.recorder"

    defaultConfig {
        applicationId = "com.krillion.recorder"
        versionCode = 2
        versionName = "0.3.1"
    }
}
