# Third-party notices

This file tracks third-party components and their licenses. It must be reviewed and
completed before any public release. Entries marked **TODO** are not yet audited.

| Component | Version / revision | License | Use | Status |
|---|---|---|---|---|
| Kotlin | 2.2.21 | Apache-2.0 | Language and runtime | Reviewed |
| kotlinx.coroutines | 1.10.2 | Apache-2.0 | Async | Reviewed |
| kotlinx.serialization | 1.9.0 | Apache-2.0 | JSON DTOs and typed routes | Reviewed |
| Android Gradle Plugin | 8.13.2 | Apache-2.0 | Build only | Reviewed |
| AndroidX Core / Lifecycle / Navigation / Activity | see `gradle/libs.versions.toml` | Apache-2.0 | App framework | Reviewed |
| Jetpack Compose (BOM 2025.09.01) | see catalog | Apache-2.0 | UI | Reviewed |
| androidx.tv.material3 | 1.0.1 | Apache-2.0 | TV components | Reviewed |
| Media3 | 1.8.0 | Apache-2.0 | Playback | Reviewed |
| Room | 2.7.2 | Apache-2.0 | Local metadata | Reviewed |
| DataStore | 1.1.7 | Apache-2.0 | Preferences | Reviewed |
| DataStore protobuf support | 1.1.7 | BSD-3-Clause | Preferences serialization | Reviewed 2026-11-28 |
| `javax.inject` | 1 | Not declared in POM (known Apache-2.0) | Generated DI code | Metadata gap; known Apache-2.0 |
| Dagger / Hilt | 2.57.2 | Apache-2.0 | Dependency injection | Reviewed |
| TDLib | 1.8.71 `f10611ee1f03f91ddae8185483a1ccfd3d664668` | Boost-1.0 | Telegram protocol, JNI | Reviewed |
| OpenSSL (built for TDLib) | OpenSSL_1_1_1w (TDLib Android default) | OpenSSL/SSLeay (BSD-style) | TLS for TDLib | Built by `scripts/build-tdlib-android.sh`; artifact checksum required |
| JUnit 4 | 4.13.2 | EPL-1.0 | Unit tests | Reviewed |
| Turbine | 1.2.1 | Apache-2.0 | Flow tests | Reviewed |
| ktlint | 1.7.0 | Apache-2.0 | Formatting | Reviewed |
| detekt | 1.23.8 | Apache-2.0 | Static analysis | Reviewed |

## Release checklist

- [ ] Generate an SBOM (for example CycloneDX) for the release build.
- [x] Verify every resolved dependency's license from its POM and include required notices
      (161 components, all Apache-2.0 except one BSD-3-Clause; `javax.inject` POM declares
      no license).
- [ ] Confirm TDLib and OpenSSL licenses for the exact built binaries and record SHA-256.
- [ ] Confirm the launcher icon, banner and name are original and do not imply Telegram
      affiliation.
- [ ] Verify Telegram API terms for the release credential strategy (see
      `docs/development/getting-started.md`).

## Notes

- The POM review covers all resolved `releaseRuntimeClasspath` components. Re-run it when
  the version catalog changes; it is metadata, not legal advice. Keep any generated
  inventory outside the repository.
- Coil and Paging are declared in `gradle/libs.versions.toml` but are not used yet and are
  therefore absent from the resolved classpath and this table.
- TDLib is consumed as a native library built from the pinned revision. No TDLib source is
  vendored in this repository; `native/tdlib/libs/` and `native/tdlib/java/` are ignored.
- JUnit 4's EPL-1.0 applies to test-only code and is not distributed in the APK.
