plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.keyboard"

    defaultConfig {
        applicationId = "com.krillion.keyboard"
        versionCode = 12
        versionName = "0.3.4"
    }
}
