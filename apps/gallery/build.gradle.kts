plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.gallery"

    defaultConfig {
        applicationId = "com.krillion.gallery"
        versionCode = 30
        versionName = "0.3.5-GALLERY-2"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    androidResources {
        noCompress += "tflite"
    }
}

dependencies {
    implementation(project(":core:video"))
    implementation(libs.tensorflow.lite)
}
