import java.util.Properties

// Plugins block defines the build plugins used by this module
plugins {
    id("com.android.application") // Android application plugin for building the APK
    id("org.jetbrains.kotlin.android") // Kotlin plugin for Android development
    id("com.google.gms.google-services") // Google Services plugin for Firebase integration
    id("kotlin-kapt") // Kotlin Annotation Processing Tool for Room and other libraries
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.24"
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

// Android block configures the Android-specific build settings
android {
    namespace = "lk.kdu.ac.mc.edureachcensus" // Unique namespace for generated R and BuildConfig classes
    compileSdk = 35 // Increased to 35 to support newer dependencies

    // Default configuration for all build variants
    defaultConfig {
        applicationId = "lk.kdu.ac.mc.edureachcensus" // Unique identifier for the app on the Play Store
        minSdk = 24 // Minimum Android version required to run the app (Android 7.0)
        targetSdk = 34 // The SDK version the app is tested against
        versionCode = 1 // Internal version number for tracking updates
        versionName = "1.0" // User-visible version string
        multiDexEnabled = true // Enable MultiDex support for apps with many methods

        // FIX: Hardcoding the correct Supabase URL as the default if local.properties is missing
        val supabaseUrl = localProperties.getProperty("supabase.url") ?: "https://qrupttoxzedgewqpcwkd.supabase.co"
        val supabaseKey = localProperties.getProperty("supabase.key") ?: "sb_publishable_GsaryWPwO4tnHno9ssmwvQ_ZL4H0Se1"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseKey\"")
    }

    // Configuration for different build types (e.g., debug, release)
    buildTypes {
        release {
            isMinifyEnabled = false // Disable code shrinking/obfuscation for release (usually set to true)
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    configurations.all {
        resolutionStrategy {
            force("androidx.browser:browser:1.8.0")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.multidex:multidex:2.0.1")
    implementation("androidx.cardview:cardview:1.0.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    implementation("androidx.work:work-runtime-ktx:2.9.0")

    implementation("androidx.camera:camera-camera2:1.3.1")
    implementation("androidx.camera:camera-lifecycle:1.3.1")
    implementation("androidx.camera:camera-view:1.3.1")

    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-storage-ktx")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-database-ktx")

    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("androidx.datastore:datastore-preferences:1.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
    implementation("androidx.media:media:1.7.0")

    implementation("io.github.jan-tennert.supabase:supabase-kt:2.6.1")
    implementation("io.github.jan-tennert.supabase:storage-kt:2.6.1")
    implementation("io.github.jan-tennert.supabase:postgrest-kt:2.6.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("io.ktor:ktor-client-android:2.3.12")
    
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
}
