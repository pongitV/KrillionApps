plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.maps"

    defaultConfig {
        applicationId = "com.krillion.maps"
        versionCode = 2
        versionName = "0.3.2-MAPS-2"
    }
}

dependencies {
    implementation(libs.maplibre.sdk)
}
