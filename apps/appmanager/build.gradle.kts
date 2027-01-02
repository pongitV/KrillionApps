plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.appmanager"

    defaultConfig {
        applicationId = "com.krillion.appmanager"
        versionCode = 31
        versionName = "0.3.6-APPMANAGER-1"
    }
}

dependencies { implementation(project(":apps:freezer")) }
