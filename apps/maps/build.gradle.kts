plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.maps"

    defaultConfig {
        applicationId = "com.krillion.maps"
        versionCode = 4
        versionName = "0.3.2-MAPS-4"
    }
}

dependencies {
    implementation(libs.maplibre.sdk)
}
