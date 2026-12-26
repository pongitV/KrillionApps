plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.weather"

    defaultConfig {
        applicationId = "com.krillion.weather"
        versionCode = 16
        versionName = "0.2.9-WEATHER1"
    }
}
