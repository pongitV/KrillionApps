plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.calendar"

    defaultConfig {
        applicationId = "com.krillion.calendar"
        versionCode = 23
        versionName = "0.3.2-CALENDAR-2"
    }
}
