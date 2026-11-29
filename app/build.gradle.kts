plugins {
    id("com.android.application")
}

android {
    namespace = "com.hubterchan.hello"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hubterchan.hello"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "2.2"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
