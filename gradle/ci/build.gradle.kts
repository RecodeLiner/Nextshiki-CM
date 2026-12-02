val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

fun requiredVersion(alias: String): String =
    catalog.findVersion(alias).orElseThrow {
        GradleException("Missing version '$alias' in libs.versions.toml")
    }.requiredVersion

val javaVersion = requiredVersion("java")
val androidMajor = requiredVersion("android-compile-sdk")
val androidMinor = catalog.findVersion("android-compile-sdk-minor")
    .map { ".${it.requiredVersion}" }
    .orElse("")
val buildTools = requiredVersion("android-build-tools")
val githubOutput = providers.environmentVariable("GITHUB_OUTPUT")

tasks.register("githubBuildVersions") {
    doLast {
        val values = "java=$javaVersion\n" +
            "android-packages=platforms;android-$androidMajor$androidMinor build-tools;$buildTools\n"
        val outputFile = githubOutput.orNull
        if (outputFile == null) {
            print(values)
        } else {
            File(outputFile).appendText(values)
        }
    }
}
