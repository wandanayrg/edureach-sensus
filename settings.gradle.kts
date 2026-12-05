// pluginManagement block configures how Gradle finds and loads plugins
pluginManagement {
    repositories {
        google() // Check Google's Maven repository for plugins
        mavenCentral() // Check Maven Central for plugins
        gradlePluginPortal() // Check the official Gradle Plugin Portal
    }
}

// dependencyResolutionManagement block configures how project dependencies are resolved
dependencyResolutionManagement {
    // Fail the build if a module defines its own repositories, ensuring centralized management
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google() // Central repository for Android-specific libraries
        mavenCentral() // Standard repository for most Java/Kotlin libraries
    }
}

// Name of the root project as it appears in IDE and build outputs
rootProject.name = "EduReachCensus"

// Include the ':app' module in the multi-project build
include(":app")
