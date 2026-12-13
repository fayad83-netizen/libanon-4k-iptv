// Outer CI shell only (see the Libanon bootstrap in settings.gradle.kts):
// the real APK was already built by the project wrapper during settings
// evaluation and copied to app/build/outputs/apk/debug/app-debug.apk.
tasks.register("assembleDebug") {
    description = "Libanon 4K bootstrap: APK already built by the wrapper."
}
