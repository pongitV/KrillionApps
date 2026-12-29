plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.reader"

    defaultConfig {
        applicationId = "com.krillion.reader"
        versionCode = 2
        versionName = "0.3.1"
    }
}
