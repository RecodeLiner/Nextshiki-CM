import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.COPY_ATTRIBUTES
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import javax.inject.Inject
import org.gradle.process.ExecOperations
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractCreateDistributableTask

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

tasks.register<PackageFlatpak>("packageFlatpak") {
    group = "distribution"
    description = "Packages the Linux release application image as a Flatpak bundle."

    val releaseImage = tasks.named<AbstractCreateDistributableTask>("createReleaseDistributable")
    dependsOn(releaseImage)
    applicationImage.set(releaseImage.flatMap { it.destinationDir }.map { it.dir("Nextshiki") })
    desktopFile.set(layout.projectDirectory.file("flatpak/com.rcl.nextshiki.desktopApp.desktop"))
    iconFile.set(rootProject.layout.projectDirectory.file("resources/src/commonMain/moko-resources/images/icon.svg"))
    bundleFile.set(layout.buildDirectory.file("flatpak/Nextshiki.flatpak"))
}

@UntrackedTask(because = "Flatpak uses the host CLI and installed Freedesktop runtime.")
abstract class PackageFlatpak : DefaultTask() {
    @get:InputDirectory
    abstract val applicationImage: DirectoryProperty

    @get:InputFile
    abstract val desktopFile: RegularFileProperty

    @get:InputFile
    abstract val iconFile: RegularFileProperty

    @get:OutputFile
    abstract val bundleFile: RegularFileProperty

    @get:Inject
    abstract val processes: ExecOperations

    @get:Inject
    abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun packageBundle() {
        val appId = "com.rcl.nextshiki.desktopApp"
        val runtime = "org.freedesktop.Platform"
        val sdk = "org.freedesktop.Sdk"
        val runtimeVersion = "26.08"
        val flathub = "https://dl.flathub.org/repo/flathub.flatpakrepo"
        val image = applicationImage.get().asFile.toPath()
        check(Files.isExecutable(image.resolve("bin/Nextshiki"))) {
            "The Linux Compose application image is missing its Nextshiki launcher: $image"
        }

        if (!isInstalled("$sdk//$runtimeVersion") || !isInstalled("$runtime//$runtimeVersion")) {
            flatpak("remote-add", "--user", "--if-not-exists", "flathub", flathub)
            flatpak("install", "--user", "--noninteractive", "-y", "flathub", "$sdk//$runtimeVersion", "$runtime//$runtimeVersion")
        }

        val staging = Files.createTempDirectory(temporaryDir.toPath(), "flatpak-")
        try {
            val app = staging.resolve("app")
            val files = app.resolve("files")
            flatpak("build-init", app.toString(), appId, sdk, runtime, runtimeVersion)
            Files.walk(image).use { entries ->
                entries.forEach { source ->
                    val target = files.resolve(image.relativize(source))
                    if (Files.isDirectory(source, NOFOLLOW_LINKS)) {
                        Files.createDirectories(target)
                    } else {
                        Files.copy(source, target, NOFOLLOW_LINKS, COPY_ATTRIBUTES)
                    }
                }
            }

            val desktop = files.resolve("share/applications/$appId.desktop")
            val icon = files.resolve("share/icons/hicolor/scalable/apps/$appId.svg")
            Files.createDirectories(desktop.parent)
            Files.createDirectories(icon.parent)
            Files.copy(desktopFile.get().asFile.toPath(), desktop, REPLACE_EXISTING)
            Files.copy(iconFile.get().asFile.toPath(), icon, REPLACE_EXISTING)

            flatpak(
                "build-finish", app.toString(), "--command=Nextshiki",
                "--share=network", "--share=ipc", "--socket=x11", "--device=dri",
                "--talk-name=org.freedesktop.secrets",
                "--persist=.nextshiki", "--persist=.java", "--persist=.skiko",
            )
            val repo = staging.resolve("repo")
            val stagedBundle = staging.resolve("Nextshiki.flatpak")
            flatpak("build-export", repo.toString(), app.toString())
            flatpak("build-bundle", "--runtime-repo=$flathub", repo.toString(), stagedBundle.toString(), appId)

            val output = bundleFile.get().asFile.toPath()
            Files.createDirectories(output.parent)
            Files.move(stagedBundle, output, REPLACE_EXISTING)
            logger.lifecycle("Flatpak bundle: $output")
        } finally {
            fileSystem.delete { delete(staging.toFile()) }
        }
    }

    private fun isInstalled(ref: String): Boolean = processes.exec {
        commandLine("flatpak", "info", ref)
        isIgnoreExitValue = true
        standardOutput = OutputStream.nullOutputStream()
        errorOutput = OutputStream.nullOutputStream()
    }.exitValue == 0

    private fun flatpak(vararg arguments: String) {
        processes.exec { commandLine("flatpak", *arguments) }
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
