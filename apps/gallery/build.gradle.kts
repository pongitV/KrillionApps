plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.gallery"

    defaultConfig {
        applicationId = "com.krillion.gallery"
        versionCode = 35
        versionName = "0.3.6-GALLERY-4"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    buildTypes {
        getByName("debug") {
            ndk.abiFilters.add("x86_64")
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

dependencies { implementation(project(":core:scanner")) }
