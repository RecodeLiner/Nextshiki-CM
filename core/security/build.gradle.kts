plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.di.settingskey"
    }

    sourceSets {
        jvmMain.dependencies {
            implementation(libs.java.keyring)
        }
    }
}
