rootProject.name = "Nextshiki"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

include(":app:android")
include(":app:desktop")
include(":app:graph")
include(":ui:compose")
include(":presentation")
include(":data:shikimori")
include(":data:settings")
include(":domain")
include(":core:clipboard")
include(":core:locale")
include(":core:security")
include(":utils")
include(":resources")
include(":models")
