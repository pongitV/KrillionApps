plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.clock"

    defaultConfig {
        applicationId = "com.krillion.clock"
        versionCode = 15
        versionName = "0.2.11"
    }
}
