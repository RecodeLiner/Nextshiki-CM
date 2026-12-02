import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvm()

    sourceSets {
        jvmMain.dependencies {
            implementation(project(":app:graph"))
            implementation(project(":ui:compose"))
            implementation(project(":data:settings"))
            implementation(project(":core:clipboard"))
            implementation(libs.decompose.compose)
            implementation(libs.moko.compose)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.compose.foundation)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.desktop {
    application {
        mainClass = "MainKt"
        jvmArgs += "--enable-native-access=ALL-UNNAMED"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.Exe, TargetFormat.Msi)
            packageName = rootProject.name
            packageVersion = "1.0.0"
        }

        buildTypes.release {
            proguard {
                version.set("7.10.0")
                configurationFiles.from(
                    "compose.desktop.pro",
                    rootProject.file("core/security/desktop.pro"),
                )
            }
        }
    }
}

tasks.withType<Jar> {
    manifest {
        attributes["Main-Class"] = "MainKt"
    }
}

// Coil 3.6.3 still declares Skiko 0.150.1. Desktop image decoding was checked with 0.156.1.
compose {
    dependencyCompatibility {
        exclude("io.coil-kt.coil3")
    }
}
