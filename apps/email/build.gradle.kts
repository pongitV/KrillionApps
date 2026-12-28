plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.email"

    defaultConfig {
        applicationId = "com.krillion.email"
        versionCode = 18
        versionName = "0.2.14"
    }
}
