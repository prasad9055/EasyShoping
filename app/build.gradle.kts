
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.ramus.easyshoping"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ramus.easyshoping"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Firebase Bill of Materials
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))

    // Firebase Cloud Messaging
    implementation("com.google.firebase:firebase-messaging")

    implementation("androidx.core:core-ktx:1.16.0")
}
