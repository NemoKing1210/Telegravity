# ADR-0002: Technology stack

- Status: Accepted
- Date: 2026-11-28
- Supersedes: none

## Context

Telegravity needs a native Android TV application with a ten-foot interface, direct Telegram
protocol access, reliable video playback and long-term maintainability by a small team.

## Decision

| Concern | Selection | Version |
|---|---|---|
| Language | Kotlin | 2.2.21 |
| UI | Jetpack Compose + androidx.tv.material3 | Compose BOM 2025.09.01, tv-material 1.0.1 |
| Navigation | AndroidX Navigation Compose | 2.9.5 |
| State | Unidirectional data flow / MVI | project convention |
| Architecture | Modular Clean Architecture | `app`, `core:*`, `feature:*`, `native:tdlib` |
| DI | Hilt | 2.57.2 |
| Telegram | TDLib, JSON/Java interface | 1.8.71, commit `f10611ee1f03f91ddae8185483a1ccfd3d664668` |
| Playback | AndroidX Media3 ExoPlayer + MediaSession | 1.8.0 |
| Async | Kotlin Coroutines and Flow | 1.10.2 |
| Persistence | Room + Preferences DataStore | 2.7.2 / 1.1.7 |
| Images | Coil 3 | 3.3.0 |
| Serialization | kotlinx.serialization | 1.9.0 |
| Build | Gradle Kotlin DSL, version catalog, convention plugins | Gradle 8.14.3, AGP 8.13.2 |
| Quality | ktlint, detekt, Android Lint, JUnit4, Turbine | ktlint 1.7.0, detekt 1.23.8 |
| CI | GitHub Actions | `ubuntu-latest`, JDK 17 |

Bytecode target is Java 17. Gradle may run on any JDK 17+; the project does not require a
locally installed JDK 17 toolchain.

## Consequences

- All versions are pinned in `gradle/libs.versions.toml`; no dynamic versions.
- Native TDLib is the only JNI dependency and is isolated in `native:tdlib`.
- Compose for TV provides D-pad behavior without custom focus engines.
- Hilt uses KSP, so annotation processing stays in the Kotlin compiler pipeline.
- Dependency upgrades are grouped through Dependabot and require a green build.

## Alternatives considered

- XML Views + Leanback: rejected because Compose for TV is the supported modern path and
  gives finer focus and layout control.
- Koin instead of Hilt: rejected because Hilt provides compile-time graph validation and
  first-party Android lifecycle integration.
- Room only for Telegram data: rejected because TDLib owns that database and duplicating it
  would create consistency and privacy problems.
- Reactive TDLib generated bindings: see ADR-0006.
