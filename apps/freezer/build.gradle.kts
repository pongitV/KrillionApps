plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.freezer"

    defaultConfig {
        applicationId = "com.krillion.freezer"
        versionCode = 14
        versionName = "0.2.11"
    }
}
