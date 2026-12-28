plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.calendar"

    defaultConfig {
        applicationId = "com.krillion.calendar"
        versionCode = 17
        versionName = "0.2.14"
    }
}
