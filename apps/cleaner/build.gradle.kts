plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.cleaner"

    defaultConfig {
        applicationId = "com.krillion.cleaner"
        versionCode = 31
        versionName = "0.3.6-CLEANER-4"
    }
}

dependencies { implementation(project(":core:storage")) }
