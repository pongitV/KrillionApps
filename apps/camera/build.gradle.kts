plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.camera"

    defaultConfig {
        applicationId = "com.krillion.camera"
        versionCode = 26
        versionName = "0.3.6-CAMERA-1"
    }
}

dependencies { implementation(project(":core:scanner")) }
