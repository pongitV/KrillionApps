plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.cleaner"

    defaultConfig {
        applicationId = "com.krillion.cleaner"
        versionCode = 22
        versionName = "0.3.2-CLEANER-1"
    }
}
