plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.files"

    defaultConfig {
        applicationId = "com.krillion.files"
        versionCode = 31
        versionName = "0.3.6-FILES-1"
    }
}

dependencies { implementation(project(":core:storage")) }
