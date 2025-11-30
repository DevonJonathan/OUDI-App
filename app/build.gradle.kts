plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.oudi"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.oudi"
        minSdk = 24
        targetSdk = 35  // Changed from 36 to 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Core Android & Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Material Icons Extended - FIXED: removed <compose_version> placeholder
    implementation("androidx.compose.material:material-icons-extended:1.6.0")

    // Navigation for Compose
    implementation("androidx.navigation:navigation-compose:2.7.6")

    // ViewModel for Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

    // Firebase BOM - manages all Firebase library versions
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-storage-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")

    // REMOVED duplicate firebase-storage-ktx line (you had it twice)

    // Image loading for Compose
    implementation("io.coil-kt:coil-compose:2.5.0")

    // Camera & Gallery access
    implementation("androidx.camera:camera-core:1.3.1")
    implementation("androidx.camera:camera-camera2:1.3.1")
    implementation("androidx.camera:camera-lifecycle:1.3.1")
    implementation("androidx.camera:camera-video:1.3.1")
    implementation("androidx.camera:camera-view:1.3.1")
    implementation("androidx.camera:camera-extensions:1.3.1")

    // Permissions handling
    implementation("com.google.accompanist:accompanist-permissions:0.32.0")

    // System UI controller (status bar, etc.)
    implementation("com.google.accompanist:accompanist-systemuicontroller:0.32.0")

    // For bottom sheet and advanced UI
    implementation("androidx.compose.material:material:1.6.0")

    // Date/Time formatting
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.5.0")

    // Swipe refresh for feed
    implementation("com.google.accompanist:accompanist-swiperefresh:0.32.0")

    // Image picker
    implementation("androidx.activity:activity-compose:1.8.2")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}