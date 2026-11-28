# Changelog

All notable changes to this project are documented in this file. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project intends to use
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Phase 0 modular Gradle project with version catalog, convention plugins and pinned
  Gradle 8.14.3 / AGP 8.13.2 / Kotlin 2.2.21 toolchain.
- Android TV application shell with LEANBACK_LAUNCHER, TV banner, D-pad navigation rail,
  design tokens and English/Russian placeholder destinations.
- TDLib 1.8.71 native build automation, official `JsonClient` binding and typed
  native-availability probe that builds and starts without native artifacts.
- CI workflows for build/quality checks and native TDLib builds, Dependabot, issue and PR
  templates, ADRs, threat model, privacy and contribution documentation.

### Known limitations

- No authentication, chat browsing or playback yet; these are Phases 1–3 in `PLAN.md`.
- Native TDLib artifacts must be built locally or in CI; none are committed.
- No physical TV device verification has been recorded for Phase 0.
- Application ID `io.github.telegravity.app` is provisional pending ownership confirmation.
