plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.reader"

    defaultConfig {
        applicationId = "com.krillion.reader"
        versionCode = 16
        versionName = "0.3.6-READER-2"
    }
}

dependencies {
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.brotli)
    implementation(libs.okhttp.zstd)
    implementation(libs.jsoup)
    implementation(libs.rxjava)
    implementation(libs.kotlinx.serialization.protobuf)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.serialization.json.okio)
    implementation(libs.injekt.core)
    implementation(libs.androidx.preference)
}
