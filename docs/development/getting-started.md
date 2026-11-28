# Getting started

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 or 19 | JDK 19 used for local Phase 0 verification; CI uses Temurin 17. Kotlin 2.2.21 rejects JDK 25's version string |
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

See [`docs/development/native-tdlib.md`](native-tdlib.md).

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

On Windows use `gradlew.bat`.

### Slow or proxied networks

The wrapper downloads Gradle 8.14.3 (about 137 MB) on first use. If that download stalls,
download the distribution once, extract it, and run its `bin/gradle` with the same
arguments. The wrapper configuration stays unchanged for CI.

## Native TDLib (optional for UI work)

Follow [`native/tdlib/README.md`](../../native/tdlib/README.md). Without native artifacts
the app builds and starts; authentication and playback report native unavailability instead
of crashing.

## Telegram API credentials

Real authentication needs developer-owned `api_id`/`api_hash` from
https://my.telegram.org/. They are supplied through ignored local configuration or CI
secrets; never commit them. See `docs/adr/0005-tdlib-build-and-credentials.md`. Phase 0 does
not yet implement authentication.

## Next steps

- Read `docs/architecture/overview.md` and `docs/architecture/module-boundaries.md`.
- Read `docs/testing/manual-tv-checklist.md` before testing on a device.
- Pick a bounded task from `PLAN.md` and follow `AGENTS.md`.
