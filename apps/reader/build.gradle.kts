plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.reader"

    defaultConfig {
        applicationId = "com.krillion.reader"
        versionCode = 1
        versionName = "0.3.0"
    }
}
