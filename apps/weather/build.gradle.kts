plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.weather"

    defaultConfig {
        applicationId = "com.krillion.weather"
        versionCode = 23
        versionName = "0.3.1"
    }
}
