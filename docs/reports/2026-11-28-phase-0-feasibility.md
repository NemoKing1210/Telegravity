# Phase 0 feasibility report

- Date: 2026-11-28
- Status: complete for the achievable scope; physical TV verification remains open
- Plan: `PLAN.md` Phase 0, implementation plan
  `docs/superpowers/plans/2026-11-28-phase-0-bootstrap.md` (git-ignored working artifact)

This report collects executed evidence only. Checkboxes in `PLAN.md` are updated when the
corresponding evidence exists.

## Environment

| Item | Value |
|---|---|
| Host OS | Windows 11 Pro 10.0.26300 |
| JDK used | Eclipse Temurin 19.0.2 (`C:\Program Files\Java\jdk-19`). The machine default is JDK 25.0.4.1, which Kotlin 2.2.21 rejects, so Gradle runs with an explicit `JAVA_HOME` |
| Gradle | 8.14.3 (wrapper pinned; a local 8.14.3 distribution was used because the network is slow) |
| Android SDK (app) | `C:\Users\nemok\AppData\Local\Android\Sdk` |
| SDK platforms | android-35, android-36 |
| Build tools | 35.0.0, 36.1.0 |
| Native build host | WSL2 Ubuntu 26.04 LTS, 12 cores, 15 GiB RAM |
| Native SDK | `/root/android-sdk` (Linux), NDK `27.2.12479018`, CMake `3.22.1` |
| Emulator | `Medium_Phone_API_36.1`, API 36, x86_64 (phone/tablet image, not a TV image) |
| git | repository initialised on `main`; HEAD `34f8bd3`, initial Phase 0 commit `1390307` |

## Results

| Gate item | Result | Evidence |
|---|---|---|
| Clean checkout builds | Passed | `git clone` of `34f8bd3` into an empty temp directory; `ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug` → `BUILD SUCCESSFUL in 13s`, 597 tasks (27 s on the first, less-cached run) |
| TV shell builds | Passed | `:app:assembleDebug` → `BUILD SUCCESSFUL`; APK 12,215,143 bytes without native artifacts, 48,665,268 bytes with `arm64-v8a` + `x86_64` |
| Unit tests pass | Passed | 8 tests, 0 failures, 0 errors: `BuildSmokeTest` (2), `GravityTokensTest` (2), `TdLibAvailabilityTest` (4) |
| lint / ktlint / detekt | Passed | `BUILD SUCCESSFUL` for the full gate in both the working copy and the clean clone |
| App launches on emulator | Passed | `am start -n io.github.telegravity.app/.MainActivity`; screenshot `docs/reports/telegravity-phase0-home.png` |
| Native TDLib builds | Passed | TDLib 1.8.71 `f10611ee1f...` for `arm64-v8a` (16,610,680 bytes, SHA-256 `77f25ca6…94dcf`) and `x86_64` (19,810,816 bytes, SHA-256 `907644fa…3d2dc5`) |
| 16 KB page alignment | Passed | Every LOAD segment reports `0x4000` (16,384) for both ABIs |
| Native initialization with library | Passed on emulator | logcat: `Load .../libtdjsonjava.so ... ok`, `Telegravity: TDLib native library loaded`; `connectedDebugAndroidTest` 5/5 passed, including `executeReturnsTdLibVersion` (returns `1.8.71`) and `clientCanBeCreatedAndClosed` |
| Graceful startup without library | Passed | Clean-clone APK (no `native/tdlib/libs`): app starts, logcat `TDLib native library unavailable: UnsatisfiedLinkError: dlopen failed: library "libtdjsonjava.so" not found`, no crash |
| Unresolved constraints documented | Passed | this report |

## Key finding: the pinned TDLib revision had to change

The original pin, `v1.8.0` (`b3ab664a…`), predates both `example/android` and
`example/java/org/drinkless/tdlib/JsonClient.java`. It cannot build `libtdjsonjava.so` with
the official scripts at all; the first `example/android` commits are dated 2022-08-11 and
the JSONJava binding was added on 2024-05-31 (`f9b7e1bc2ea9`). Phase 0 re-pinned to the
1.8.71 release commit `f10611ee1f03f91ddae8185483a1ccfd3d664668`; ADR-0007 records the
evidence, and the committed `JsonClient.java` matches that revision.

## Reproducing the native build

```bash
# inside WSL2, from the repository root
export ANDROID_SDK_ROOT=/root/android-sdk
export TDLIB_WORK_ROOT=/root/tdlib-build
cd "$TDLIB_WORK_ROOT/src/example/android" && ./fetch-sdk.sh /root/android-sdk 27.2.12479018
cd -
TDLIB_ABIS="arm64-v8a x86_64" scripts/build-tdlib-android.sh
```

The script clones the pinned commit, builds static OpenSSL 1.1.1w and TDLib `JSONJava`,
copies the libraries into `native/tdlib/libs`, prints SHA-256 and verifies 16 KB alignment.
With 12 cores the run took roughly 25 minutes for these two ABIs.

## Unresolved constraints

- Physical Xiaomi TV Stick 4K verification is still missing. The emulator is a phone/tablet
  AVD; TV launcher behaviour, arm64 runtime initialization and real remote-control input
  remain unverified.
- `armeabi-v7a` was not built locally in this run. The same script and CI already build it;
  release packaging still needs its artifact and checksum.
- OpenSSL `1.1.1w` is end-of-life. Its license is OpenSSL/SSLeay (BSD-style), not
  Apache-2.0. Evaluate OpenSSL 3.x before a public release.
- Telegram API credentials are not configured; authentication is Phase 1 work. Telegram API
  terms have not been reviewed by the maintainer for the release credential strategy.
- Provisional application ID `io.github.telegravity.app` needs ownership confirmation.
- Streaming, seeking and hardware decoding have not been tested (Phase 2).
- Dependency licenses are listed and TDLib/OpenSSL are identified, but the full release
  audit and SBOM are Phase 5 work.

## Next recommended task

Phase 1: domain contracts, Hilt composition, TDLib session lifecycle and error mapping,
authentication flows, and proxy setup before login.
