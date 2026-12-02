plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm()
    android {
        namespace = "com.rcl.nextshiki.composemain"
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":presentation"))
            implementation(libs.compose.foundation)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.decompose.compose)
            implementation(libs.bundles.coil)
            implementation(libs.materialKolor)
            implementation(libs.kmpalette.core)
            implementation(libs.rich.text)
            implementation(libs.bundles.moko)
            implementation(libs.paging.compose)
            implementation(libs.compose.resources)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
    }
}

compose.resources {
    packageOfResClass = "com.rcl.nextshiki.compose.resources"
}

compose {
    dependencyCompatibility {
        // Coil 3.6.3 still declares Skiko 0.150.1. Desktop image decoding was checked with 0.156.1.
        exclude("io.coil-kt.coil3")
    }
}
