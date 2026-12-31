plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.keyboard"

    defaultConfig {
        applicationId = "com.krillion.keyboard"
        versionCode = 16
        versionName = "0.3.6-RC-1"
    }
}

dependencies {
    implementation("androidx.customview:customview:1.1.0")
}
