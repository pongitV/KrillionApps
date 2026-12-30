plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.phone"

    defaultConfig {
        applicationId = "com.krillion.phone"
        versionCode = 26
        versionName = "0.3.2-PHONE-3"
    }
}
