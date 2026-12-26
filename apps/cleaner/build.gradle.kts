plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.cleaner"

    defaultConfig {
        applicationId = "com.krillion.cleaner"
        versionCode = 13
        versionName = "0.2.10"
    }
}
