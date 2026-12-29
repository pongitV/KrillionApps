plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.gallery"

    defaultConfig {
        applicationId = "com.krillion.gallery"
        versionCode = 22
        versionName = "0.3.0"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    androidResources {
        noCompress += "tflite"
    }
}

dependencies {
    implementation(libs.tensorflow.lite)
}
