plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.di.settings"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.datastore.core)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.datastore.android)
        }
        jvmMain.dependencies {
            implementation(libs.okio)
        }
    }
}
