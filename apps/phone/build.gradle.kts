plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.phone"

    defaultConfig {
        applicationId = "com.krillion.phone"
        versionCode = 17
        versionName = "0.2.11"
    }
}
