plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.appmanager"

    defaultConfig {
        applicationId = "com.krillion.appmanager"
        versionCode = 26
        versionName = "0.3.2-APPMANAGER-2"
    }
}
