plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "br.com.ij.damasintelligence"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.ij.damasintelligence"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
}
