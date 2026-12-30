# Release a version
Last verified: 2026-12-30

1. On `main`, with everything merged: raise `versionCode` and `versionName` in `build.gradle.kts`.
2. Run the tests, then build: `tools/build.sh testDebugUnitTest`, then `tools/build.sh assembleRelease`.
3. Check the signature of the APK (`build.md`, "Signing key"). Another key cannot update the installed apps.
4. On the virtual phone, install the last released APK, put some data in it, then the new one with `adb install -r`. The data must still be there.
5. On Android 8.0 too (`build.md`, "Virtual phone"): first start, a backup restored, a workout with its rest, a file imported.
6. Tag and publish. The notes start with what changed, for people who use the app, then link the install guide:
   `cp build/outputs/apk/release/MeVsMe-release.apk private/to-phone/fitness-app-X.Y.Z.apk`
   `gh release create vX.Y.Z private/to-phone/fitness-app-X.Y.Z.apk --title "X.Y.Z" --notes-file <notes>`

The install guide and the app link the page `releases/latest`: it shows the last release that is neither a draft nor a "pre-release".
Installed apps ask GitHub for it once a day (`ui/NewVersion.kt`): the tag must be `vX.Y.Z`, higher than the last one, and the APK attached. They then offer that file.
The name of the app stays out of the README, the guides and the release page, as the user asked.
Before the first public release: `src/assets/licences/` must hold the licence of every library and font in the app (`./gradlew dependencies --configuration releaseRuntimeClasspath`). Again when one is added.
