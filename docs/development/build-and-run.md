# Build and run

## Gradle tasks

| Command | Purpose |
|---|---|
| `./gradlew :app:assembleDebug` | Build the debug APK |
| `./gradlew :app:assembleRelease` | Build an unsigned release APK (signing is a release-phase task) |
| `./gradlew :app:testDebugUnitTest` | JVM unit tests |
| `./gradlew :app:connectedDebugAndroidTest` | Instrumented tests on a device/emulator |
| `./gradlew ktlintCheck` | Kotlin formatting |
| `./gradlew detekt` | Static analysis |
| `./gradlew lintDebug` | Android Lint |
| `./gradlew :native:tdlib:testDebugUnitTest` | Native-availability probe tests |

## Install and launch on a device

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.telegravity.app/.MainActivity
```

The app is also launchable from an Android TV home screen through the
`LEANBACK_LAUNCHER` intent filter and the TV banner.

## Emulator

```bash
sdkmanager "system-images;android-36;google_apis;x86_64"
avdmanager create avd -n telegravity-tv -k "system-images;android-36;google_apis;x86_64" -d tv_1080p
emulator -avd telegravity-tv
```

If a TV system image is unavailable, a phone/tablet image still runs the shell for layout
and navigation checks. Use a TV image or a physical TV device for the actual ten-foot gate.

## Build variants

- Debug: debuggable, no minification, tooling included.
- Release: not minified in Phase 0; minification, resource shrinking, baseline profiles and
  signing are Phase 4/5 tasks. Never commit signing keys.

## Native libraries

`native:tdlib:copyTdLibJniLibs` copies `native/tdlib/libs/<abi>/*.so` into the generated
`jniLibs` directory. If the directory is absent the task is skipped and the app starts with
`NativeTdLib.isAvailable == false`.

## Troubleshooting

| Symptom | Cause / action |
|---|---|
| Wrapper download stalls | Slow network; use a pre-downloaded Gradle 8.14.3 binary |
| `SDK location not found` | Set `ANDROID_HOME` or create `local.properties` |
| `TDLib native library unavailable` | Build native artifacts (see `native/tdlib/README.md`) |
| `Namespace is not a valid Java package` | Module path contains a Java keyword; override `android.namespace` in the module |
| `java.lang.IllegalArgumentException: 25.0.x.y` at configuration | Kotlin 2.2.21 cannot parse a JDK 25 version string; run Gradle with JDK 17 or 19 via `JAVA_HOME` |
| `detected dubious ownership` in WSL | The checkout is on `/mnt/c`; the fetch script already scopes `safe.directory`, or build under `/root` |
| Instrumented test cannot start activity | Use a device/emulator with API 26+ and install the debug APK |
