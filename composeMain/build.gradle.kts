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
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":components"))
            implementation(libs.windowSize)
            implementation(compose.runtime)
            implementation(compose.material3)
            implementation(libs.material.icons.extended)
            implementation(libs.decompose.compose)
            implementation(libs.decompose.comp.experimtental)
            implementation(libs.bundles.coil)
            implementation(libs.materialKolor)
            implementation(libs.bundles.kmpalette)
            implementation(libs.rich.text)
            implementation(libs.bundles.moko)
            implementation(libs.paging.compose.common)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(compose.desktop.common)
        }
    }
}
