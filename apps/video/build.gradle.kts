plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.video"

    defaultConfig {
        applicationId = "com.krillion.video"
        versionCode = 29
        versionName = "0.3.5-VIDEO-1"
    }
}

dependencies {
    implementation(project(":core:video"))
}
