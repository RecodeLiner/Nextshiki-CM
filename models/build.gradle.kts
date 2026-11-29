import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.models"
        compileSdk = libs.versions.android.compile.sdk.get().toInt()
        minSdk = libs.versions.android.min.sdk.get().toInt()
        compilerOptions.configure {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get()))
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":resources"))
            implementation(libs.moko.base)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
