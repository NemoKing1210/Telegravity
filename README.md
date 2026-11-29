<img src="docs/distribution/telegravity-icon.svg" alt="Telegravity app icon" width="108" height="108" />

# Telegravity

A free, open-source, TV-first Telegram media client for Android TV and Google TV.

Telegravity turns the chats, groups and channels you already have into a comfortable
ten-foot browsing and playback experience: a D-pad-first interface, progressive video
playback, resume support and a local-first privacy model. It talks to Telegram directly
through TDLib. There is no Telegravity account, backend, advertising, analytics or
intermediary server.

> **Status: Phase 3 complete, Phase 4 in progress.** Authentication, chat browsing,
> conversation media, in-chat search, playback with track selection, photo viewing, document
> hand-off and in-app English/Russian language selection are implemented and covered by unit
> and emulator tests. Physical TV verification, real-account playback, account switching and
> a signed release are still outstanding. No APK has been released.

## Not affiliated with Telegram

Telegravity is an independent, unofficial client built on the official Telegram API. It is
not produced by, endorsed by or affiliated with Telegram Messenger LLP or Telegram FZ-LLC.
"Telegram" is used only to describe protocol compatibility. See
[`docs/legal/telegram-terms-compliance.md`](docs/legal/telegram-terms-compliance.md) for the
terms review and its open risks.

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

## Install on a TV

Telegravity targets Android TV 8.0 (API 26) and newer and has no store listing yet, so it is
sideloaded:

```bash
# Over the network, with wireless debugging enabled on the TV
adb connect <tv-ip>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk

# Or with a USB cable / on the emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The app then appears on the TV home screen under the Telegravity banner. On a device without
developer access, copy the APK with a file manager or `Downloader`-style tool and open it.

A build without the native TDLib library starts and explains that Telegram is unavailable
instead of crashing, so UI work does not need native artifacts. Real sign-in needs them —
see [`native/tdlib/README.md`](native/tdlib/README.md).

Checks used by CI:

```bash
./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug
```

## Documentation

- [PLAN.md](PLAN.md) — product and engineering specification, source of truth.
- [Architecture overview](docs/architecture/overview.md)
- [Getting started](docs/development/getting-started.md)
- [Native TDLib](docs/development/native-tdlib.md)
- [Release signing](docs/development/release-signing.md)
- [Security policy](SECURITY.md) and [privacy](PRIVACY.md)
- [Localization](docs/localization/README.md)
- [Troubleshooting](docs/troubleshooting.md)
- [Telegram API terms review](docs/legal/telegram-terms-compliance.md)
- [Distribution requirements](docs/distribution/README.md)
- [Manual TV checklist](docs/testing/manual-tv-checklist.md)

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [AGENTS.md](AGENTS.md). Never commit API
credentials, session databases, signing keys or personal media.

## License

Original project code is licensed under the Apache License, Version 2.0. See
[LICENSE](LICENSE), [NOTICE](NOTICE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
TDLib is distributed under the Boost Software License 1.0. Distribution and branding checks
are recorded in [`docs/distribution/README.md`](docs/distribution/README.md).
