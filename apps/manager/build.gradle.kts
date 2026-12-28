plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.manager"

    defaultConfig {
        applicationId = "com.krillion.manager"
        versionCode = 26
        versionName = "0.2.14-MANAGER1"
    }
}
