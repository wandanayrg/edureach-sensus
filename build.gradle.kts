// Plugins block defines the plugins that will be used by all modules in the project
plugins {
    // Android application plugin with a specific version, not applied to this root project itself
    id("com.android.application") version "8.5.2" apply false
    // Kotlin Android plugin with a specific version, not applied to this root project itself
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    // Google Services plugin for Firebase, not applied to this root project itself
    id("com.google.gms.google-services") version "4.4.1" apply false
}
