plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.calculator"

    defaultConfig {
        applicationId = "com.krillion.calculator"
        versionCode = 14
        versionName = "0.2.11"
    }
}
