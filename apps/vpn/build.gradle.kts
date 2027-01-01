plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.vpn"

    defaultConfig {
        applicationId = "com.krillion.vpn"
        versionCode = 10
        versionName = "0.3.6-VPN-2"
    }

    packaging.jniLibs.useLegacyPackaging = true

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.wireguard.tunnel)
}
