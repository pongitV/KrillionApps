plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.music"
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.krillion.music"
        versionCode = 20
        versionName = "0.2.13-MUSIC1"

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-O3", "-std=c++17")
            }
        }
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}
