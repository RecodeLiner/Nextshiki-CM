plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.di.paging"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":data:shikimori"))
            implementation(project(":models"))
            api(libs.paging.common)
        }
    }
}
