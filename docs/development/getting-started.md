# Getting started

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 or 19 | CI uses Temurin 17. Kotlin 2.2.21 rejects JDK 25's version string |
| Android SDK | platform 36, build-tools 36 | `ANDROID_HOME` or `local.properties` |
| Android Studio | current stable | Optional but recommended |
| Gradle | wrapper 8.14.3 | Downloaded by `gradlew` on first use |
| NDK | 27.2.12479018 + CMake 3.22.1 | Only for native TDLib builds |

## Install the SDK pieces

```bash
sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
```

For native TDLib, build inside Linux/WSL2 and download a Linux SDK there; the Windows SDK
NDK contains only the Windows host toolchain and cannot be used from WSL:

```bash
cd "$TDLIB_WORK_ROOT/src/example/android"
./fetch-sdk.sh /root/android-sdk 27.2.12479018
```

See [`native-tdlib.md`](native-tdlib.md).

## Configure the SDK location

Create an ignored `local.properties` in the repository root:

```properties
sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
```

`ANDROID_HOME` also works. Never commit this file.

## Build and test

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew ktlintCheck detekt lintDebug
```

On Windows use `gradlew.bat`. For build and test failures, see
[`../troubleshooting.md`](../troubleshooting.md).

### Slow or proxied networks

The wrapper downloads Gradle 8.14.3 (about 137 MB) on first use. If that download stalls,
download the distribution once, extract it, and run its `bin/gradle` with the same
arguments. The wrapper configuration stays unchanged for CI.

## Install and launch

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n io.github.telegravity.app/.MainActivity
```

The app is also launchable from an Android TV home screen through the `LEANBACK_LAUNCHER`
intent filter and the TV banner.

## Emulator

```bash
sdkmanager "system-images;android-36;google_apis;x86_64"
avdmanager create avd -n telegravity-tv -k "system-images;android-36;google_apis;x86_64" -d tv_1080p
emulator -avd telegravity-tv
```

If a TV system image is unavailable, a phone or tablet image still runs the shell for layout
and navigation checks. Use a TV image or a physical TV device for the ten-foot gate.

## Build variants

- Debug: debuggable, no minification, tooling included.
- Release: signing, minification, resource shrinking and baseline profiles are release-phase
  work. Never commit signing keys; see [`release-signing.md`](release-signing.md).

## Native TDLib (optional for UI work)

Follow [`native/tdlib/README.md`](../../native/tdlib/README.md). Without native artifacts
the app builds and starts; authentication and playback report native unavailability instead
of crashing.

`native:tdlib:copyTdLibJniLibs` copies `native/tdlib/libs/<abi>/*.so` into the generated
`jniLibs` directory. If the directory is absent the task is skipped and
`NativeTdLib.isAvailable` is `false`.

## Telegram API credentials

Real authentication needs developer-owned `api_id`/`api_hash` from
https://my.telegram.org/. Add them to the same ignored `local.properties`:

```properties
telegram.apiId=123456
telegram.apiHash=0123456789abcdef0123456789abcdef
```

`TELEGRAM_API_ID` and `TELEGRAM_API_HASH` environment variables are used as a fallback for
CI. `local.properties.example` shows the keys without values. The values become
`BuildConfig` fields; source code, tests and logs must never contain real credentials. A
build without them still starts and reports a configuration error during authentication.
See `PLAN.md` for the release credential strategy.

Release builds need a maintainer-owned keystore; follow
[`release-signing.md`](release-signing.md). Never commit signing material. Without it
`:app:assembleRelease` still compiles but produces an unsigned, non-installable APK.

## Demo mode (debug builds only)

A debug build without `telegram.apiId`/`telegram.apiHash` runs a scripted demo session
instead of TDLib, so the whole UI can be exercised before credentials exist. Demo mode
answers the same TDLib-shaped requests the data layer already sends, which means the real
stores, mappers, repositories, view models and screens are what you are testing — not a
parallel fake UI.

```bash
gradlew.bat :app:assembleDebug                     # demo on: no credentials configured
gradlew.bat :app:assembleDebug -Ptelegravity.demo=true   # force demo on
gradlew.bat :app:assembleDebug -Ptelegravity.demo=false  # force demo off
```

Passing `-Ptelegravity.demo=false` also disables it when credentials are missing; the app then
reports the configuration error during authentication, as before. A value other than `true`
or `false` fails the build.

What the demo simulates: onboarding and sign-in (phone/code, password, registration, and a
QR link that confirms itself after a moment), five chats across every filter including the
archive, message history, in-chat search, photo, video, audio and document messages, the
Media3 player and its tracks panel with the fixture's two audio tracks, favorites,
continue-watching progress, library, settings, and account add/switch/remove. The fixture also
carries a `mov_text` subtitle track, but the Media3 version in this project does not currently
offer it in the tracks panel, so subtitle selection is not exercised by the demo. Logout
returns to sign-in; logging back in returns to the shell. The rail shows a "Demo mode" badge so
the build is never mistaken for real content.

All demo content is synthetic. The photo, audio and document are generated on device under
`filesDir/tdlib/files/demo`; the short MP4 in `app/src/debug/assets/demo/` is the one
committed fixture. Demo activation, the demo session and the fixture are debug-only: a release
build has no `DEMO_MODE` flag, no demo session binding and no fixture, so demo mode cannot be
turned on there.

## Next steps

- Read `docs/architecture/overview.md` and `docs/architecture/module-boundaries.md`.
- Read `docs/testing/manual-tv-checklist.md` before testing on a device.
- Pick a bounded task from `PLAN.md` and follow `AGENTS.md`.
