plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.appmanager"

    defaultConfig {
        applicationId = "com.krillion.appmanager"
        versionCode = 17
        versionName = "0.2.11"
    }
}
