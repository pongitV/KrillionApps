plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.weather"

    defaultConfig {
        applicationId = "com.krillion.weather"
        versionCode = 28
        versionName = "0.3.2-WEATHER-2"
    }
}
