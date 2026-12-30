plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.manager"

    defaultConfig {
        applicationId = "com.krillion.manager"
        versionCode = 35
        versionName = "0.3.2-MANAGER-2"
    }
}
