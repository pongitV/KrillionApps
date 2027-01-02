plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.automations"

    defaultConfig {
        applicationId = "com.krillion.automations"
        versionCode = 2
        versionName = "0.3.6-AUTOMATIONS-2"
    }
}
