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
- Phase 1 core modules: pure Kotlin model and domain contracts; TDLib JSON gateway with
  `@extra` correlation, error mapping, session lifecycle, auth-state mapping and file
  availability; Keystore-backed secret storage; Preferences DataStore settings and proxy;
  Room playback/favorites schema; repository implementations; Media3 DataSource reading
  TDLib files.
- QR, phone, code, two-step password and registration screens with a D-pad-first ten-foot
  layout, proxy setup (direct/SOCKS5/MTProto) before login, and a settings screen with
  logout. English and Russian resources.
- Build-time Telegram credentials through `local.properties` or environment variables with a
  non-crashing configuration error when they are missing.
- Phase 2 playback prototype: `TdFileAvailabilityProvider` contract, prefix-aware
  `TdLibDataSource` that never reads sparse bytes, ExoPlayer factory and playback-engine
  abstraction, plus six device tests for range reads, EOF, sparse prefixes, timeouts and
  close behavior.
- Phase 3 browsing: real chats list with filters, paging, refresh and typed errors;
  conversation timeline with media rows and older-page loading; full-screen player with
  D-pad play/pause, ±10 second seeking, buffering state, favorites and resume; continue
  watching on Home; recently watched and favorites in Library.
- Conversation tabs with a media grid and a message-details pane showing sender, localized
  timestamp, full text and playable attachments.
- Debounced chat search by title with case-insensitive matching and a two-character minimum.
- In-chat message search through TDLib `searchChatMessages`: debounced query, two-character
  minimum, cancelled superseded requests, encoded failure state and results that open the
  message details even when they are outside the loaded page. Opening search focuses the
  query field and applies the shared focus ring, so a remote can type immediately.
- Settings storage management: cache clearing through TDLib `optimizeStorage`, explicit
  logout and clear-cache confirmations, and surfaced failures.
- Download-then-play fallback in the player when progressive playback reports an error.
- Android-test runner dependencies for plain library modules so every module's
  `connectedDebugAndroidTest` task starts cleanly, including modules without tests.
- Cancellable TDLib playback waits: closing the data source cancels a pending availability
  wait so a discarded source no longer holds its loading thread until the timeout, plus
  device tests for slow staged downloads and close-during-wait.
- English/Russian resource-parity unit test (names and format placeholders), accessibility
  labels and RTL rendering tests for the TV shell.
- Room schema validation tests with `MigrationTestHelper` and the exported schema wired into
  androidTest assets, ready for the first real migration.
- Optional release signing from a git-ignored `keystore.properties` or `TELEGRAVITY_*`
  environment variables, plus a manual unsigned release-candidate workflow and
  `docs/development/release-signing.md`.
- Audio and subtitle track selection in the player: the playback boundary exposes
  Media3 tracks as plain `PlaybackTrack` values, the ViewModel forwards selection and the
  D-pad panel offers audio renditions plus a subtitles-off choice.
- Photo viewing: photos are downloaded through the existing TDLib file pipeline, decoded
  with bounded sampling and shown full-screen, without creating a playback engine.
- Document handling: the player route downloads a document through TDLib and offers "Open in
  another app" through a `FileProvider` read grant, reporting a readable state when no viewer
  is installed.
- Threat model reviewed against the implemented Keystore-backed TDLib database key, cache
  clearing, download fallback, release signing and Room schema.
- Telegram API terms reviewed against the official pages with the compliance matrix and
  open risks recorded in `docs/legal/telegram-terms-compliance.md`; onboarding and README now
  state that the app is an unofficial client of the official Telegram API.
- Room schema v2 with a tested `MIGRATION_1_2`: the continue-watching index
  `(account_id, updated_at)` is added and the migration test proves rows survive.
- Release SBOM generation with the CycloneDX Gradle plugin, wired into the release-candidate
  workflow; release notes and `docs/development/release-signing.md` describe the artifact.
- `docs/troubleshooting.md` covering build, runtime and emulator symptoms, and
  `docs/distribution/README.md` recording the Google Play TV and F-Droid requirements.
- Localized 320 × 180 TV banners with the wordmark and a per-language tagline, shipped as
  `drawable/`, `drawable-xhdpi/`, `drawable-ru/` and `drawable-ru-xhdpi/`, with the
  store-listing copies documented in `docs/distribution/banners/`.
- In-app language selection: `AppLanguage` carries a BCP 47 tag, `GravityLocale` re-resolves
  every string against the chosen locale without recreating the activity, and the choice is
  offered on the welcome screen before sign-in and in Settings, persisted in DataStore.
  Language names are shown in their own language, are marked non-translatable and live only
  in the default resources; the active choice is exposed as `selected` state for TalkBack.
- Account-slot foundation for switching: a `TelegramSession` seam over a per-activation
  `SessionRuntime` (transport, gateway and client are rebuilt on every start because a
  `TdLibGateway` cannot be restarted), per-slot TDLib directories and Keystore keys, slot
  persistence in DataStore, and `AccountRepository.addSlot`/`switchTo`/`removeSlot` that clear
  the chat caches before another account starts.
- Accounts section in Settings: lists the slots, exposes the active one as `selected` state for
  TalkBack, switches on OK, adds an empty slot, and removes the active account only behind a
  confirmation that names what is deleted. English and Russian strings; the two-account device
  check is still outstanding.
- Account switching drives navigation: the root observes the session's authorization state, so
  a switch to a slot without a session lands on sign-in and an authorized slot returns to the
  shell. The welcome screen lists the device's other accounts, so adding an account does not
  trap the user on the sign-in screen.
- Playback preference in Settings: resume playback can be turned on or off, is persisted, and
  is honoured by the player on its next start; recorded progress is kept either way.
- Proxy editing in Settings: the current choice is shown with a "Change proxy" action, and the
  form validates host, port, credentials or the MTProto secret before saving, applies the
  choice to the running session and can test the connection. The labelled TV text field moved
  to the design system so onboarding and Settings share it.
- Player controls for playback speed (0.5×–2×, cycling) and video scale (fit, fill, zoom),
  plus a MediaSession so system and hardware media buttons reach playback and ExoPlayer takes
  audio focus explicitly with media usage and movie content type.
- Privacy section in Settings stating what the app stores and that it runs no analytics,
  crash reporting or third-party services.
- Configurable cache limit in Settings (256 MiB–2 GiB): the choice is persisted and applied
  through TDLib's storage optimizer, which treats it as a cleanup target and keeps small
  media.
- Archived chats: both TDLib lists are loaded, an Archive filter shows them, and they no
  longer mix into the main filters. `getChats` pages are now read by chat id and missing
  chats are fetched with `getChat` instead of relying on the update stream alone.
- Explicit read behavior: opening a conversation marks the shown page read through
  `viewMessages` with the chat-history source and `force_read = false`; browsing the media
  grid, search results or a message detail never marks anything read.
- Player overlay: controls float over full-bleed video, retreat after four seconds of
  uninterrupted playback, return on any remote press with focus restored to play/pause, and
  leave Back and Escape to navigation. Paused, buffering, loading and error states keep the
  controls on screen.
- Explicit resume prompt: a saved position is offered as "Resume from …" or "Start over"
  instead of resuming silently; the Settings playback toggle still decides whether a saved
  position is offered at all, and a retry after a failure never asks again.
- Protected-content handling: `message.can_be_saved` reaches `MediaItem`, documents marked
  protected offer no "Open in another app", and the player window adds `FLAG_SECURE` while
  such media is open.
- Dependency license review covering all 161 resolved `releaseRuntimeClasspath`
  components; `THIRD_PARTY_NOTICES.md` corrected and unused Coil/Paging catalog entries
  removed.

### Known limitations

- Translation review, physical TV focus/D-pad verification and real-media playback are
  still pending.
- Progressive seeking is prefix-based and experimental. Real Telegram media playback,
  physical TV remote input, D-pad focus and real-device cache eviction remain unverified.
- Native TDLib artifacts must be built locally or in CI; none are committed.
- No physical TV device verification has been recorded for Phase 0.
- Application ID `io.github.telegravity.app` is provisional pending ownership confirmation.
