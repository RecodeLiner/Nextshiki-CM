plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.utils"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":models"))
        }
    }
}
