@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.di.repository"
    }

    applyDefaultHierarchyTemplate {
        common {
            group("jvmAndAndroid") {
                withJvm()
                withCompilations { it.target.platformType == KotlinPlatformType.androidJvm }
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":domain"))
            implementation(project(":resources"))
            implementation(project(":models"))
            implementation(project(":utils"))
            implementation(libs.bundles.ktor)
            implementation(libs.kotlinx.serialization.json)
        }
        matching { it.name == "jvmAndAndroidMain" }.configureEach {
            dependencies {
                implementation(libs.ktor.client.okhttp)
            }
        }
    }
}
