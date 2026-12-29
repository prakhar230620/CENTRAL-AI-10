plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.customcountdown.widget"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.customcountdown.widget"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
