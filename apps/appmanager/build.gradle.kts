plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.appmanager"

    defaultConfig {
        applicationId = "com.krillion.appmanager"
        versionCode = 23
        versionName = "0.3.1-APPMANAGER-1"
    }
}
