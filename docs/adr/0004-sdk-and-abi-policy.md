# ADR-0004: SDK, ABI and device policy

- Status: Accepted
- Date: 2026-11-28

## Context

The target device is a Xiaomi TV Stick 4K and comparable Android TV hardware. The plan
requires minSdk 26, current stable compile/target SDK, and no assumption that a 64-bit CPU
implies a 64-bit Android userspace. Native code adds per-ABI artifacts and 16 KB page-size
requirements on newer Android releases.

## Decision

- `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- Bytecode target Java 17; Gradle runs on JDK 17 or 19 (JDK 19 locally, JDK 17 in CI).
  JDK 25 is not usable with Kotlin 2.2.21 because of its four-part version string.
- Release ABIs: `arm64-v8a` and `armeabi-v7a`. `x86_64` is built for emulator/debug use and
  included only where the distribution strategy allows.
- No `x86` ABI.
- Check native libraries for 16 KiB LOAD-segment alignment on 64-bit ABIs before release.
- Actual device OS version and ABI must be verified on the target stick before freezing
  support; see `docs/testing/manual-tv-checklist.md`.
- The application declares `android.software.leanback` as not required and does not require
  a touchscreen, so it installs on TV and phone/emulator devices for development.

## Consequences

- Android 8.0+ devices are supported; older devices are out of scope.
- Two release native artifacts must be built and checksummed; APK size grows accordingly.
- Build tooling must support SDK 36 (AGP 8.13.2 does).
- A 32-bit userspace on a 64-bit CPU would use `armeabi-v7a`; the plan forbids assuming
  otherwise.
- Verify `targetSdk` behavior changes at each Android release.

## Alternatives considered

- minSdk 21: rejected because it adds legacy support without a target audience and increases
  testing surface.
- arm64 only: rejected because some modest TV devices still run 32-bit userspace.
- Targeting the newest preview SDK: rejected because stable tooling and store requirements
  are the release constraint.
