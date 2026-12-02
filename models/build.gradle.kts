plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.models"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":resources"))
            implementation(libs.moko.base)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
