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

include(":app:desktop")
include(":ui:compose")
include(":presentation")
include(":data:shikimori")
include(":data:settings")
include(":core:security")
include(":core:clipboard")
include(":data:paging")
include(":core:locale")
include(":utils")
include(":resources")
include(":models")
include(":app:android")
