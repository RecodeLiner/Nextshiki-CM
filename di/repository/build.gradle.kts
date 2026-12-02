plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.di.repository"
    }

    sourceSets {
        val jvmAndAndroidMain by creating {
            dependsOn(commonMain.get())
        }
        androidMain.get().dependsOn(jvmAndAndroidMain)
        jvmMain.get().dependsOn(jvmAndAndroidMain)
        commonMain.dependencies {
            implementation(project(":resources"))
            implementation(project(":models"))
            implementation(project(":utils"))
            implementation(libs.bundles.ktor)
        }
        jvmAndAndroidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
    }
}
