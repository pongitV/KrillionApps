plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.appmanager"

    defaultConfig {
        applicationId = "com.krillion.appmanager"
        versionCode = 32
        versionName = "0.3.6-APPMANAGER-2"
    }
}

dependencies { implementation(project(":apps:freezer")) }
