plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.krillion.systemtools"

    defaultConfig {
        applicationId = "com.krillion.systemtools"
        versionCode = 2
        versionName = "0.3.6-SYSTEMTOOLS-2"
    }
}

dependencies { implementation(project(":apps:sysinfo")) }
