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
            implementation(libs.bundles.multiplatform.settings)
        }
    }
}
