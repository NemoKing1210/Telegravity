# TDLib native module

This module owns the only JNI surface in Telegravity: the official TDLib JSON/Java client
and a typed availability probe. It contains no server logic, no request correlation and no
authentication state; those live in `core:telegram`.

## Pinned revision

| Item | Value |
|---|---|
| Repository | https://github.com/tdlib/td |
| Version | 1.8.71 (release commit) |
| Commit | `f10611ee1f03f91ddae8185483a1ccfd3d664668` |
| Interface | `JSONJava` (official `JsonClient`, JNI library `libtdjsonjava.so`) |
| License | Boost Software License 1.0 |

Never combine `JsonClient.java` from this module with a native library built from another
TDLib revision: JNI method signatures are revision-specific.

## Build

Native artifacts are not committed. Build them on Linux or WSL2:

```bash
export ANDROID_SDK_ROOT=/root/android-sdk
export TDLIB_WORK_ROOT=/root/tdlib-build
sudo apt install cmake ninja-build gperf php perl openjdk-17-jdk zip unzip
scripts/fetch-tdlib-android.sh
(cd "$TDLIB_WORK_ROOT/src/example/android" && ./fetch-sdk.sh "$ANDROID_SDK_ROOT" 27.2.12479018)
scripts/build-tdlib-android.sh
```

The script clones the pinned commit into the ignored `build/` directory, builds OpenSSL
once, builds TDLib for `arm64-v8a`, `armeabi-v7a` and `x86_64` at API 26, copies
`libs/<abi>/libtdjsonjava.so` and `java/` into this module, and prints checksums plus
16 KB page-alignment results. Gradle copies `libs/` into generated `jniLibs` on every build.

## Without native artifacts

`./gradlew :app:assembleDebug` succeeds. `NativeTdLib.isAvailable` is `false` and
`NativeTdLib.unavailableReason` carries the typed failure, so the app can show a recoverable
message instead of crashing. Unit tests exercise this path with fake loaders.

## Security

- Do not log session keys, phone numbers, QR payloads or TDLib payloads.
- Build with a reviewed revision and record the SHA-256 of every `.so` in the release notes.
- Re-verify 16 KB page alignment when changing NDK or TDLib versions.
