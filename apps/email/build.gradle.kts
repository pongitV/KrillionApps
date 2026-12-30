plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.email"

    defaultConfig {
        applicationId = "com.krillion.email"
        versionCode = 23
        versionName = "0.3.3"
    }
}
