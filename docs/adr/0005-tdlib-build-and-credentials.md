# ADR-0005: TDLib build and API credential strategy

- Status: Accepted
- Date: 2026-11-28

## Context

Telegravity requires TDLib, which must be built for Android together with a compatible JNI
library. TDLib also requires a Telegram `api_id`/`api_hash` supplied by the application. The
project must be reproducible, must not ship credentials it does not own, and must document
the abuse implications of an embedded API hash.

## Decision

### Build

- Pin TDLib 1.8.71, commit `f10611ee1f03f91ddae8185483a1ccfd3d664668` (see ADR-0007;
  v1.8.0 predates `example/android` and the JSONJava binding).
- Use the official Android scripts from `example/android` with the `JSONJava` interface.
- Toolchain: Android NDK `27.2.12479018`, CMake `3.22.1`, API 26, static C++ runtime,
  OpenSSL `OpenSSL_1_1_1w` (the revision default), ABIs `arm64-v8a`, `armeabi-v7a`,
  `x86_64`.
- Build in Linux/WSL2 or CI; never patch generated bindings or mix revisions.
- Native artifacts stay out of git; `scripts/build-tdlib-android.sh` produces them and
  `scripts/verify-tdlib-artifacts.sh` records checksums and checks 16 KiB alignment on 64-bit ABIs.

### Credentials

- Development uses developer-owned credentials injected through an ignored
  `local.properties` entry (`telegram.apiId`, `telegram.apiHash`) or CI secrets.
- Release builds read credentials from protected CI secrets; the release credential owner
  must be the project maintainer and must comply with Telegram API terms.
- Source code, tests, fixtures and logs must never contain real credentials.
- An embedded API hash is not a hidden secret: an APK can be reverse-engineered. The
  release notes and `SECURITY.md` must state this residual risk. The hash must be revocable
  and attributable to the project.
- Missing credentials produce a clear, non-crashing configuration error; the app must not
  fall back to someone else's credentials.

## Consequences

- Every release requires a fresh native build and checksum verification.
- API credential availability is a release blocker and is documented in the Phase 0 report.
- The project must monitor Telegram API terms and be prepared to rotate or revoke
  credentials.
- Users who build from source must obtain their own API credentials.

## Alternatives considered

- Vendoring prebuilt TDLib from an unofficial source: rejected because revision, JNI
  compatibility and supply-chain integrity cannot be guaranteed.
- Using a generated Java interface: see ADR-0006.
- Committing an API hash: rejected as a false security measure and a policy risk.
