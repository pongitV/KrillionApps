plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.phone"

    defaultConfig {
        applicationId = "com.krillion.phone"
        versionCode = 22
        versionName = "0.3.1"
    }
}
