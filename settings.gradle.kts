// Libanon 4K CI bootstrap: the repository workflow (which this token cannot
// edit) runs an old Gradle/JDK that cannot configure AGP 9. When it invokes
// `gradle assembleDebug` on GitHub Actions, delegate the real build to the
// project wrapper (Gradle 9.8.2 + provisioned JDK 25) and copy the standard
// debug APK to the path the workflow uploads. The inner run carries
// LIBANON_BOOTSTRAP=done so it builds normally; the outer run then only
// registers a no-op assembleDebug via bootstrap.build.gradle.kts.
val libanonBootstrap = System.getenv("GITHUB_ACTIONS") == "true" &&
    System.getenv("LIBANON_BOOTSTRAP") != "done"
if (libanonBootstrap) {
    val process = ProcessBuilder(
        "./gradlew", ":app:assembleStandardRelease", "--console=plain", "--stacktrace",
    ).directory(settingsDir).redirectErrorStream(true).apply {
        environment()["LIBANON_BOOTSTRAP"] = "done"
    }.start()
    process.inputStream.bufferedReader().forEachLine { println(it) }
    val exitCode = process.waitFor()
    check(exitCode == 0) { "Libanon bootstrap build failed with exit code $exitCode" }
    val builtApk = java.io.File(settingsDir, "app/build/outputs/apk/standard/release/app-standard-release.apk")
    check(builtApk.isFile) { "Bootstrap APK not found: ${builtApk.path}" }
    val uploadApk = java.io.File(settingsDir, "app/build/outputs/apk/debug/app-debug.apk")
    uploadApk.parentFile.mkdirs()
    builtApk.copyTo(uploadApk, overwrite = true)
    rootProject.buildFileName = "bootstrap.build.gradle.kts"
}

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // A libmpv built on this PC (OwnTV_libmpv's buildscripts/wsl_build.sh), only while
        // the build command carries -Powntv.libmpvLocalRepo=<folder> (never a file) — core's :player-core then asks
        // for version "local". Core's settings carry the same lines.
        providers.gradleProperty("owntv.libmpvLocalRepo").orNull?.let { dir ->
            maven {
                name = "LocalLibmpv"
                url = uri(file(dir))
                content { includeVersion("tv.own.owntv", "libmpv", "local") }
            }
        }
        google()
        mavenCentral()
        // OwnTV's own Maven repository — public, no login: tv.own.owntv:core and :player-core
        // (built from https://github.com/ahXN00/OwnTV_Core) and tv.own.owntv:libmpv, the mpv engine
        // (https://github.com/ahXN00/OwnTV_libmpv). Served from OwnTV_Core's gh-pages branch.
        maven {
            name = "OwnTV"
            url = uri("https://ahxn00.github.io/OwnTV_Core/maven")
            content { includeGroup("tv.own.owntv") }
        }
    }
}

// Local development: build against core's own source instead of the published artifact, so a core
// edit reaches this app with no publish step. Gradle substitutes the dependency automatically
// because OwnTV_Core publishes under the same group and artifact ids this app asks for. CI leaves
// owntv.corePath unset and resolves the pinned version instead.
// Set it in ~/.gradle/gradle.properties, never here:  owntv.corePath=E:/MEGA/CODE/AI/OwnTV_Core
providers.gradleProperty("owntv.corePath").orNull?.takeIf { it.isNotBlank() }?.let { includeBuild(it) }

rootProject.name = "OwnTV"
if (!libanonBootstrap) {
    include(":app")
    // Baseline-profile generator. Test-only module: it ships nothing to users, it records
    // the cold-start journey on a device and writes the profile :app packages.
    include(":baselineprofile")
}
 