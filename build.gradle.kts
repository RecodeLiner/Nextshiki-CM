import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CompileSdkSpec
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget

plugins {
    alias(libs.plugins.multiplatform).apply(false)
    alias(libs.plugins.metro).apply(false)
    alias(libs.plugins.compose).apply(false)
    alias(libs.plugins.compose.compiler).apply(false)
    alias(libs.plugins.android.application).apply(false)
    alias(libs.plugins.android.kmp.library).apply(false)
    alias(libs.plugins.buildConfig).apply(false)
    alias(libs.plugins.kotlinx.serialization).apply(false)
}

val javaVersion = libs.versions.java.get()
val androidCompileSdk = libs.versions.android.compile.sdk.asProvider().get().toInt()
val androidCompileSdkMinor = libs.versions.android.compile.sdk.minor.get().toInt()
val androidMinSdk = libs.versions.android.min.sdk.get().toInt()
val configureCompileSdk: CompileSdkSpec.() -> Unit = {
    version = release(androidCompileSdk) {
        minorApiLevel = androidCompileSdkMinor
    }
}

subprojects {
    pluginManager.withPlugin("com.android.application") {
        extensions.configure<ApplicationExtension> {
            compileSdk(configureCompileSdk)
            defaultConfig.minSdk = androidMinSdk
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(javaVersion.toInt())
            compilerOptions {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }
            targets.withType(KotlinJvmTarget::class.java).configureEach {
                compilerOptions.jvmTarget.set(JvmTarget.fromTarget(javaVersion))
            }
            targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach {
                compileSdk(configureCompileSdk)
                minSdk = androidMinSdk
                compilerOptions.jvmTarget.set(JvmTarget.fromTarget(javaVersion))
            }
        }
    }
}
