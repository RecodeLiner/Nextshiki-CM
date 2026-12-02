plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.metro)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.app.graph"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":domain"))
            api(project(":presentation"))
            implementation(project(":data:shikimori"))
            implementation(project(":data:settings"))
            implementation(project(":core:clipboard"))
            implementation(project(":core:locale"))
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
