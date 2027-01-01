plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.reader"

    testOptions.unitTests.isIncludeAndroidResources = true

    defaultConfig {
        applicationId = "com.krillion.reader"
        versionCode = 20
        versionName = "0.3.6-READER-6"
    }
}

dependencies {
    testImplementation("org.robolectric:robolectric:4.16.1")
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
