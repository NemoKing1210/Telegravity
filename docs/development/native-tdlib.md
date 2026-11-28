# Native TDLib: build and feasibility report

This document is the Phase 0 native feasibility record required by `PLAN.md`. It is updated
only with executed evidence; see the results section at the end.

## Pinned inputs

| Item | Value |
|---|---|
| TDLib repository | https://github.com/tdlib/td |
| Version | 1.8.71 (release commit) |
| Commit | `f10611ee1f03f91ddae8185483a1ccfd3d664668` |
| Interface | `JSONJava` (official `JsonClient`) |
| JNI library | `libtdjsonjava.so` |
| Android NDK | `27.2.12479018` |
| CMake | `3.22.1` (Android SDK package) |
| Minimum API | 26 |
| ABIs | `arm64-v8a`, `armeabi-v7a`, `x86_64` |
| OpenSSL | `OpenSSL_1_1_1w`, the TDLib script default |
| TDLib license | Boost Software License 1.0 |

TDLib v1.8.0 predates both `example/android` and the JSONJava binding, so it cannot build
`libtdjsonjava.so`; ADR-0007 records the re-pin and the evidence. The revision is not
updated casually. A change requires reviewing `td_api.tl`, rebuilding all ABIs, updating
checksums and re-running the media spike.

## Windows developer setup

Native TDLib cannot be built with the official scripts on native Windows, and the Windows
SDK's NDK contains only the `windows-x86_64` toolchain, which Linux cannot use. Use WSL2
with a Linux Android SDK:

```powershell
wsl --install -d Ubuntu
wsl -u root -- bash -lc "apt-get update && apt-get install -y cmake ninja-build gperf php-cli perl openjdk-17-jdk zip unzip wget curl git"
```

Download the Linux SDK/NDK/CMake with TDLib's own script (from the checked-out revision):

```bash
cd /root/tdlib-build/src/example/android
./fetch-sdk.sh /root/android-sdk 27.2.12479018
```

Then run from the repository inside WSL:

```bash
export ANDROID_SDK_ROOT=/root/android-sdk
export TDLIB_WORK_ROOT=/root/tdlib-build
scripts/build-tdlib-android.sh
```

Keep the native build on the Linux filesystem (`TDLIB_WORK_ROOT=/root/...`); building on
`/mnt/c` through DrvFs is substantially slower. Continue app development in Android Studio
on Windows; the built `libs/` directory is consumed by Gradle.

## Build procedure

1. `scripts/fetch-tdlib-android.sh` clones the pinned commit into the ignored
   `native/tdlib/build/src`.
2. The official `example/android/build-openssl.sh` builds OpenSSL once per ABI into
   `native/tdlib/build/work/openssl`.
3. The official `example/android/build-tdlib.sh` builds TDLib with `JSONJava` and copies
   the JNI libraries and `JsonClient.java`.
4. `scripts/verify-tdlib-artifacts.sh` checks presence, prints SHA-256 and verifies that
   every LOAD segment is aligned to at least 16 KB, as required by newer Android releases.

## Runtime behavior

- `NativeTdLib` loads `libtdjsonjava` lazily through `System.loadLibrary`.
- A missing library yields `NativeStatus.Unavailable` with a typed reason. The app starts,
  logs a warning without user data and can show a recoverable message.
- The probe is unit-tested with fake loaders; see `native/tdlib/src/test`.

## Evidence

Record the following after every native build:

| Field | Value |
|---|---|
| Build date | 2026-11-28 |
| Host | WSL2 Ubuntu 26.04 LTS, 12 cores, 15 GiB RAM |
| NDK / CMake | `27.2.12479018` / `3.22.1` (Linux SDK at `/root/android-sdk`) |
| ABIs built | `arm64-v8a`, `x86_64` (local run; CI builds `armeabi-v7a` too) |
| SHA-256 per `.so` | `arm64-v8a`: `77f25ca628eb0b73bf9c7242ef6b17ec20adb6b9d48d6a155e2bf293fbd94dcf` (16,610,680 bytes); `x86_64`: `907644fa8bafc71d0fdae3d7d62ac44c09573242d6f6cc3b11c765d9743d2dc5` (19,810,816 bytes) |
| 16 KB alignment | Passed: every LOAD segment reports `0x4000` (16,384) for both ABIs |
| Startup with library | Passed on emulator API 36 x86_64: logcat `Load .../libtdjsonjava.so ... ok` and `Telegravity: TDLib native library loaded` |
| Native round-trip | Passed: `JsonClient.execute("getOption version")` returned TDLib `1.8.71`; `createClientId` + `close` acknowledged, via `NativeTdLibInitializationTest` |
| Startup without library | Passed in the clean-checkout build (no `native/tdlib/libs`): app starts and reports `NativeStatus.Unavailable` without crashing |

## Blockers and risks

- OpenSSL `1.1.1w` is the TDLib script default but is end-of-life. Evaluate OpenSSL 3.x
  (larger binary, current security support) before a public release.
- The local run built `arm64-v8a` and `x86_64`; `armeabi-v7a` is produced by the same script
  and by CI but was not part of the local Phase 0 evidence.
- A physical Android TV device is required for the Phase 0 launch gate; emulator-only
  evidence does not prove TV launcher behavior or arm64 runtime initialization.
- Streaming readiness is a Phase 2 question and is not claimed here.
