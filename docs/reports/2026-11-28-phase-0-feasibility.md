# Phase 0 feasibility report

- Date: 2026-11-28
- Status: in progress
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
| Emulator | emulator 36.2.12; system image `android-36.1;google_apis_playstore;x86_64` (API 36, x86_64) |
| git | present, repository initialised on `main` |

## Results

| Gate item | Result | Evidence |
|---|---|---|
| Clean checkout builds | _pending_ | _pending_ |
| TV shell builds | _pending_ | _pending_ |
| Unit tests pass | _pending_ | _pending_ |
| lint / ktlint / detekt | _pending_ | _pending_ |
| App launches on emulator/device | _pending_ | _pending_ |
| Native TDLib builds for target ABI | _pending_ | _pending_ |
| Native initialization on device | _pending_ | _pending_ |
| Unresolved constraints documented | _pending_ | this report |

## Unresolved constraints

- Provisional application ID `io.github.telegravity.app` needs ownership confirmation.
- Telegram API credentials are not configured; authentication is Phase 1 work.
- No physical Xiaomi TV Stick 4K has been tested; results are emulator/desktop only.
- Native TDLib build requires NDK and a long build; see `docs/development/native-tdlib.md`.
- Streaming, seeking and hardware decoding have not been tested (Phase 2).
- Dependency versions are pinned and compile, but license review for release is incomplete.

## Next recommended task

Phase 1: domain contracts, Hilt composition, TDLib session lifecycle and error mapping,
authentication flows, proxy setup, design tokens already in place.
