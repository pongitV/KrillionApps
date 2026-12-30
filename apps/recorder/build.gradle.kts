plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.recorder"

    defaultConfig {
        applicationId = "com.krillion.recorder"
        versionCode = 5
        versionName = "0.3.2-RECORDER-2"
    }
}
