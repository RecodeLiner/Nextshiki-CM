import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.components"
        compileSdk = libs.versions.android.compile.sdk.get().toInt()
        minSdk = libs.versions.android.min.sdk.get().toInt()
        compilerOptions.configure {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get()))
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":di:repository"))
            api(project(":di:clipboard"))
            api(project(":di:settings"))
            api(project(":di:paging"))
            api(project(":di:language"))
            api(project(":resources"))
            api(project(":models"))
            api(project(":utils"))
            api(libs.moko.base)
            api(libs.kotlinx.datetime)
            api(libs.decompose.base)
            api(libs.kotlinx.coroutines.core)
            api(libs.napier)
        }
    }
}
