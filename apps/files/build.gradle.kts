plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.files"

    defaultConfig {
        applicationId = "com.krillion.files"
        versionCode = 19
        versionName = "0.2.14-FILES1"
    }
}
