plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.clock"

    defaultConfig {
        applicationId = "com.krillion.clock"
        versionCode = 27
        versionName = "0.3.6-CLOCK-1"
    }
}
