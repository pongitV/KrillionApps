plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.files"

    defaultConfig {
        applicationId = "com.krillion.files"
        versionCode = 32
        versionName = "0.3.6-FILES-2"
    }
}

dependencies {
    implementation(project(":core:storage"))
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.tukaani:xz:1.10")
}
