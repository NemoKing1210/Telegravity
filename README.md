# Telegravity

A free, open-source, TV-first Telegram media client for Android TV and Google TV.

Telegravity turns the chats, groups and channels you already have into a comfortable
ten-foot browsing and playback experience: a D-pad-first interface, progressive video
playback, resume support and a local-first privacy model. It talks to Telegram directly
through TDLib. There is no Telegravity account, backend, advertising, analytics or
intermediary server.

> **Status: Phase 0 scaffold.** The repository currently contains the build system, design
> tokens, the TV navigation shell, localized placeholders and the pinned TDLib native build
> pipeline. Authentication, browsing and playback are implemented in later phases. No APK
> has been released.

## Not affiliated with Telegram

Telegravity is an independent project. It is not produced by, endorsed by or affiliated
with Telegram Messenger LLP or Telegram FZ-LLC. "Telegram" is used only to describe
protocol compatibility.

## Requirements

- JDK 17 or 19 (CI uses 17; JDK 25 is rejected by Kotlin 2.2.21's version parser).
- Android SDK with platform 36 and build-tools 36.
- For native playback and authentication: TDLib built from the pinned revision, see
  [`native/tdlib/README.md`](native/tdlib/README.md). The app builds and starts without
  the native library and reports its absence instead of crashing.

## Build

```bash
# Linux / macOS
./gradlew :app:assembleDebug

# Windows
gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Checks used by CI:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug
```

## Documentation

- [PLAN.md](PLAN.md) — product and engineering specification, source of truth.
- [Architecture overview](docs/architecture/overview.md)
- [Getting started](docs/development/getting-started.md)
- [Native TDLib](docs/development/native-tdlib.md)
- [ADRs](docs/adr/)
- [Security policy](SECURITY.md) and [privacy](PRIVACY.md)
- [Localization](docs/localization/README.md)

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [AGENTS.md](AGENTS.md). Never commit API
credentials, session databases, signing keys or personal media.

## License

Original project code is licensed under the Apache License, Version 2.0. See
[LICENSE](LICENSE), [NOTICE](NOTICE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
TDLib is distributed under the Boost Software License 1.0. Distribution and branding are
subject to the verification items recorded in `docs/adr/0003-license-and-distribution.md`.
