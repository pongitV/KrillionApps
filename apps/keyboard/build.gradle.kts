plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.keyboard"

    defaultConfig {
        applicationId = "com.krillion.keyboard"
        versionCode = 19
        versionName = "0.3.6-KEYBOARD-3"
    }
}

dependencies {
    implementation("androidx.customview:customview:1.1.0")
}
