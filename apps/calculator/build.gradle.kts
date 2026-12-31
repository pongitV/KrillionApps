plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.calculator"

    defaultConfig {
        applicationId = "com.krillion.calculator"
        versionCode = 24
        versionName = "0.3.6-RC-1"
    }
}
