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

include(":sharedApp")
include(":composeMain")
include(":components")
include(":di:repository")
include(":di:settings")
include(":di:clipboard")
include(":di:paging")
include(":di:language")
include(":utils")
include(":resources")
include(":models")
include(":androidApp")
