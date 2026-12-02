plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlinx.serialization)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.components"
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":data:shikimori"))
            api(project(":core:clipboard"))
            api(project(":data:settings"))
            api(project(":data:paging"))
            api(project(":core:locale"))
            api(project(":resources"))
            api(project(":models"))
            api(project(":utils"))
            api(libs.moko.base)
            api(libs.decompose.base)
            api(libs.kotlinx.coroutines.core)
            api(libs.napier)
        }
    }
}
