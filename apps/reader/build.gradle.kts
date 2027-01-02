plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.reader"

    testOptions.unitTests.isIncludeAndroidResources = true

    defaultConfig {
        applicationId = "com.krillion.reader"
        versionCode = 23
        versionName = "0.3.6-READER-9"
    }
}

dependencies {
    testImplementation("org.robolectric:robolectric:4.16.1")
    // Extension APKs link directly to resume(Object, Function3) and runBlockingK.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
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
