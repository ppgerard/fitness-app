# Build and install the app
Last verified: 2026-12-30

## Once per computer
1. Java 21 (`sudo apt install openjdk-21-jdk`).
2. The Android command-line tools, from https://developer.android.com/studio#command-line-tools-only, unzipped in
   `~/Android/Sdk/cmdline-tools/latest`. Then, which also asks to accept Google's licence:
   `~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;36.0.0" "emulator" "system-images;android-36;default;x86_64"`
3. In the project: `echo "sdk.dir=$HOME/Android/Sdk" > local.properties`

Gradle downloads itself and the libraries at the first build.

## The three apps
| | Release: MeVsMe | Preview: MeVsMe test | Debug: MeVsMe debug |
|---|---|---|---|
| Use | The real one, with your workouts | A version not accepted yet, on the real phone | To try a change while writing it |
| Build | `tools/build.sh assembleRelease` | `tools/build.sh assemblePreview` | `tools/build.sh assembleDebug` |
| Install on the connected device | `tools/build.sh installRelease` | `tools/build.sh installPreview` | `tools/build.sh installDebug` |
| Signed with | The signing key | The signing key | A throwaway key made by the tools |

They have separate data and can all be on the phone. To try the preview with your data: Export in MeVsMe, then Restore in MeVsMe test.
Not the other way round: an older version of the app cannot open the data of a newer one. The APK is in `build/outputs/apk/`.

## Tests
`tools/build.sh testDebugUnitTest`. They run on the computer, without a phone.
A change of a table raises `VERSION` in `AppDatabase.kt`, adds a migration and a step in `UpgradeTest.kt`. The schemas in `schemas/` are committed.
To run them as on the oldest Android: add the line `sdk=26` to `tests/resources/robolectric.properties`, run, and take it out again. They do not see an old database (SQLite): the old virtual phone does.

## Load on the computer
- Always build with `tools/build.sh`: it refuses while a flight simulation runs, and stops the build above 4 GB. A build takes about 2 GB.
  Run the tests and `assemblePreview` one after the other: together they go over the 4 GB and the build is stopped.
  A plain `./gradlew` with larger limits reached 5.5 GB and the system closed other programs, a flight simulation included (2026-12-29).
- The virtual phone takes up to 4 GB. Close it before a flight campaign: it also slows the campaign down.
- To free the memory after a session: `./gradlew --stop`, and close the virtual phone.

## Virtual phone on the computer
Shows the app in a window, to check features and layout without the real phone. It has the same Android version and screen size.
- Create it, once: `~/Android/Sdk/cmdline-tools/latest/bin/avdmanager create avd -n mevsme -k "system-images;android-36;default;x86_64" -d medium_phone`,
  then in `~/.android/avd/mevsme.avd/config.ini`: `hw.lcd.width=1220`, `hw.lcd.height=2712`, `hw.lcd.density=440`, `hw.keyboard=yes`.
- Start it: `systemd-run --user --scope -q -p MemoryMax=4G ~/Android/Sdk/emulator/emulator -avd mevsme`, then `tools/build.sh installDebug`.
- Oldest Android, 8.0, with its database of 2017 (SQLite 3.18, the app uses the one of the phone): `sdkmanager "system-images;android-26;default;x86_64"` (3.2 GB on the disk), then
  `avdmanager create avd -n mevsme-old -k "system-images;android-26;default;x86_64" -d medium_phone`, and `-avd mevsme-old` to start it. One virtual phone at a time.
  A small phone on either: `adb shell wm size 1080x1920` and `adb shell wm density 480`; `reset` puts them back.
- With the real phone plugged in too, `install` goes to both. Unplug one, or set `ANDROID_SERIAL` (names given by `~/Android/Sdk/platform-tools/adb devices`).
- It cannot tell whether HyperOS lets the rest countdown alert with the screen off: test that on the real phone.

## Install on the real phone, without debugging
1. Phone unlocked, plugged in, USB mode "File transfer". Copy the release APK to its Download folder.
2. On the phone: File Manager > Download > tap the APK, allow installs from File Manager the first time, then Install.
3. For an update, raise `versionCode` and `versionName` in `build.gradle.kts` first.

## Signing key
- Created once with `tools/create-signing-key.sh`, which refuses to replace an existing key.
- The key is `~/.mevsme/mevsme-release.jks`; its password is in `keystore.properties`. Neither goes in the repo.
- To check that an APK is signed with it: `~/Android/Sdk/build-tools/36.0.0/apksigner verify --print-certs <apk>` must give the SHA-256
  `27348e4d5457caf53bb0f576d8a521055687fb99051a4700de9f2d14cceee419`.
- A second copy of the key is kept away from this computer; the password is kept in another place. If the key is lost, nobody can update the app
  without uninstalling it, which deletes their data.
- On a new computer: put the key back in the same place and rewrite `keystore.properties` with
  `storeFile` (full path), `keyAlias=mevsme` and `storePassword`.

## Versions
- Tools and libraries: `gradle/libs.versions.toml`, and `gradle/wrapper/gradle-wrapper.properties` for Gradle.
- The map (`maplibre`, decision 0006) and `okhttp` go together: `okhttp` must be the version that the map uses.
- Oldest Android: 8.0 (API 26). The app targets Android 16 (API 36), the version of the test phone.
