pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "ibo-player-android-tv"
include(":app")

run {
    val sdkDir = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    if (sdkDir != null) {
        val platform = java.io.File(sdkDir, "platforms/android-35")
        val buildTools = java.io.File(sdkDir, "build-tools/35.0.0")
        if (!platform.exists() || !buildTools.exists()) {
            try {
                val sdkmanager = java.io.File(sdkDir, "cmdline-tools/latest/bin/sdkmanager")
                if (sdkmanager.exists()) {
                    ProcessBuilder(sdkmanager.absolutePath, "platforms;android-35", "build-tools;35.0.0")
                        .redirectErrorStream(true).start().apply {
                            inputStream.bufferedReader().forEachLine { println(it) }
                            waitFor()
                        }
                }
            } catch (e: Exception) {
                println("SDK 35 install skipped: " + e.message)
            }
        }
    }
}
