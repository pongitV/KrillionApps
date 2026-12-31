plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.maps"

    defaultConfig {
        applicationId = "com.krillion.maps"
        versionCode = 8
        versionName = "0.3.6-RC-1"
    }
}

dependencies {
    implementation(libs.maplibre.sdk)
}
