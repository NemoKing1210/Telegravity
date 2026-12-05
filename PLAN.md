# Telegravity — Implementation Plan

> Status: proposed engineering specification. Language: English. Target: Android TV / Google TV. License: Apache-2.0 for original project code, subject to dependency and asset license review.

## 1. Product vision

Telegravity is a free, open-source, TV-first Telegram media client. It turns a user's existing chats, groups and channels into a comfortable, remote-controlled media browsing experience. It communicates directly with Telegram through TDLib; no proprietary backend, advertising, subscription, analytics or account intermediary is required.

### Goals
- Browse chats, channels, messages, photos, videos and audio accessible to the authenticated user.
- Play videos progressively, seek, resume playback, select supported audio/subtitle tracks and handle network interruptions.
- Provide a polished ten-foot interface with complete D-pad navigation.
- Support QR and phone authentication, two-step verification and MTProto/SOCKS5 proxies.
- Run comfortably on Xiaomi TV Stick 4K and other modest Android TV devices.
- Keep user data local and support multiple languages and accounts.

### Non-goals
- Reimplementing MTProto, hosting media, bypassing Telegram access restrictions or protected-content controls.
- Full mobile messenger parity, calls, stories, bots UI, editing videos or live streaming in the MVP.
- Automatically indexing every historical message or downloading entire channels.
- Windows, iOS and mobile-first layouts in the initial release.

## 2. Engineering decisions

| Concern | Selection | Rationale |
|---|---|---|
| Language | Kotlin | Native Android, structured concurrency |
| UI | Jetpack Compose + androidx.tv.material3 | TV focus, native rendering |
| Navigation | AndroidX Navigation Compose | Typed routes and predictable back stack |
| State | Unidirectional data flow / MVI | Explicit state, actions and effects |
| Architecture | Modular Clean Architecture | Isolated Telegram and playback implementations |
| DI | Hilt | Compile-time dependency graph, Android lifecycle integration |
| Telegram | Official TDLib, pinned source revision | Supported protocol and local cache |
| Playback | AndroidX Media3 ExoPlayer + MediaSession | Hardware decoding, custom data sources |
| Async | Kotlin Coroutines and Flow | Cancellation and observable state |
| Persistence | Room + Preferences DataStore | Structured local metadata and settings |
| Images | Coil with local-file integration | Bounded caching and Compose integration |
| Serialization | kotlinx.serialization | Typed routes and portable non-secret settings |
| Build | Gradle Kotlin DSL, version catalog, convention plugins | Reproducible modular builds |
| Quality | ktlint, detekt, Android Lint, JUnit, Turbine, Compose UI tests | Automated verification |
| CI | GitHub Actions | Public builds, checks and releases |

Use stable, mutually compatible dependency versions verified against official documentation during bootstrap. Pin versions and Gradle wrapper; do not use dynamic versions. Record exact versions, source revisions and reasons in ADRs. Use JDK 17 unless the selected Android Gradle Plugin requires another version. Start with minSdk 26, compileSdk and targetSdk selected against current stable Android tooling and distribution requirements. Verify actual device OS and ABI before freezing support. Build arm64-v8a and armeabi-v7a release variants and x86_64 emulator builds if supported by the selected TDLib revision. Do not assume a 64-bit CPU implies a 64-bit Android userspace.

## 3. Repository structure

```text
Telegravity/
  .github/
    workflows/
    ISSUE_TEMPLATE/
    pull_request_template.md
  app/
  build-logic/
  gradle/
    libs.versions.toml
    wrapper/
  core/
    common/
    model/
    domain/
    designsystem/
    testing/
    database/
    preferences/
    security/
    telegram/
    media/
    data/
  feature/
    onboarding/
    auth/
    home/
    chats/
    conversation/
    library/
    search/
    player/
    settings/
    accounts/
  native/
    tdlib/
  scripts/
  docs/
    architecture/
    development/
    distribution/
    testing/
    security/
    localization/
  README.md
  PLAN.md
  AGENTS.md
  CONTRIBUTING.md
  CODE_OF_CONDUCT.md
  SECURITY.md
  PRIVACY.md
  LICENSE
  NOTICE
  THIRD_PARTY_NOTICES.md
  CHANGELOG.md
  settings.gradle.kts
  build.gradle.kts
  gradle.properties
  .editorconfig
  .gitignore
```

Create modules incrementally when they have real responsibilities. Avoid empty modules, unnecessary abstractions and speculative frameworks. Use a neutral application ID such as `io.github.telegravity.app` provisionally; confirm ownership before public distribution.

## 4. Architecture and dependency rules

```mermaid
flowchart TD
  App[app: composition root] --> Feature[feature modules]
  Feature --> Domain[core:domain]
  Feature --> UI[core:designsystem]
  Domain --> Model[core:model]
  App --> Data[core:data]
  Data --> Domain
  Data --> Telegram[core:telegram]
  Data --> DB[core:database]
  Data --> Prefs[core:preferences]
  App --> Media[core:media]
  Media --> Domain
  Media --> Telegram
  Telegram --> Security[core:security]
  Telegram --> Native[native:tdlib]
```

- Domain: pure Kotlin models, repository contracts and use cases with no Android, TDLib, Room or Compose dependencies.
- Data: repository implementations, DTO mapping, paging coordination and local persistence. TDLib is authoritative for Telegram data; Room stores only application-owned metadata.
- Telegram: native bindings, request correlation, update routing, authentication state machine, file availability and session lifecycle. Never expose generated TDLib classes to feature modules.
- Media: player factory, playback lifecycle, Telegram-backed Media3 DataSource, track selection and progress events.
- Presentation: immutable UI state, ViewModels, screen composables and user actions. No direct database or TDLib calls.
- App: Hilt bindings, navigation graph, startup and lifecycle composition. Features must not depend on other features; navigate through typed contracts.

### MVI convention

```kotlin
data class ConversationUiState(
    val loading: Boolean = true,
    val messages: List<MessageSummary> = emptyList(),
    val error: UiError? = null,
)
sealed interface ConversationAction {
    data object Retry : ConversationAction
    data object LoadOlder : ConversationAction
    data class OpenMedia(val messageId: Long) : ConversationAction
}
```

ViewModels expose read-only StateFlow, accept actions through a single entry point and run use cases in viewModelScope. Collect state with lifecycle awareness. Represent durable navigation/authentication decisions as state; reserve transient effects for disposable feedback. Keep reducers deterministic, avoid global mutable state, and serialize conflicting operations. Use SavedStateHandle for route identifiers, not credentials or large message lists.

### Domain contracts

Define `AccountId`, `ChatId`, `MessageId`, `MediaKey`, `ChatSummary`, `MessageSummary`, `MediaItem`, `PlaybackProgress`, `ProxyConfig`, `AuthState`, `AppError`. Use Long for Telegram identifiers. Include account ID in every persisted Telegram-related key. Define `AuthRepository`, `ChatRepository`, `MessageRepository`, `MediaRepository`, `PlaybackProgressRepository`, `FavoritesRepository`, `SettingsRepository`, `ProxyRepository`, `AccountRepository`. Prefer suspend for commands and Flow for observable state. Model typed errors, retryability and cancellation; never swallow CancellationException. Map unknown TDLib variants safely.

## 5. TDLib integration

### Native build and supply chain
- Pin official https://github.com/tdlib/td to a reviewed commit; document license and notices.
- Build JNI library and matching generated Java bindings using the official Android build procedure and compatible NDK/CMake toolchain. Do not mix bindings and binaries from different revisions.
- Automate reproducible builds in Linux CI; record toolchain versions, checksums and ABI outputs. Provide Windows developer instructions using WSL2 or Docker for native compilation and Android Studio on Windows for app development.
- Test native library loading on every supported ABI; check Android native library alignment and current 16 KB page-size requirements.
- Keep native artifacts out of ordinary source commits unless a documented, verified distribution strategy requires them.

### Session service
- Wrap TDLib client creation, request dispatch, callback correlation and updates in a lifecycle-owned service. Use structured concurrency, bounded queues and explicit shutdown.
- Register update handlers before initialization; serialize state mutations per account. Do not block TDLib callback threads.
- Maintain connection state, authorization state, chat/message updates and file updates. Coalesce high-frequency progress updates without losing terminal events.
- Use account-specific database and files directories. Start only the active account in the MVP; close inactive clients and release resources.
- Use TDLib-generated API types from the pinned revision as the source of truth; verify method signatures rather than inventing wrappers around assumed APIs.

### Authentication
Implement a state machine covering TDLib initialization, QR confirmation, phone number, code, password, registration or unsupported states, ready, logging out and closed. Handle QR expiry and refresh, code delivery variants, rate limits, invalid codes and recovery guidance. Use QR as the default TV flow and phone as fallback. Never log codes, passwords, QR payloads or session keys. Do not persist transient credentials in saved UI state. Display Telegram-provided authentication requirements accurately; do not promise every account can authenticate through QR alone.

Register a legitimate project API ID/hash via https://my.telegram.org/ and review Telegram API terms before public release. For development, inject developer-owned credentials via ignored local configuration or CI secrets. Never ship someone else's credentials. An embedded API hash cannot be treated as a securely hidden secret; document the release credential strategy and abuse implications.

### Chat and message browsing
Use TDLib chat loading and history APIs with incremental pagination, stable IDs and update-driven invalidation. Support main/archive lists, channels, groups and private chats; exclude unsupported content gracefully. Render text, captions, photos, videos, documents with supported media types and audio. Handle deleted/edited messages, inaccessible chats, empty results and offline cached data. Do not silently mark messages read while browsing media; define explicit read behavior and test it against Telegram semantics.

### Proxies
Provide direct, SOCKS5 and MTProto modes using supported TDLib proxy APIs. Validate host, port, optional credentials and MTProto secret without logging them. Add connection testing, timeout, clear error feedback, enable/disable and reconnect. Verify compatibility with a real Telemt proxy in manual integration testing. Explain that proxying Telegram does not proxy all device traffic. Do not claim HTTP proxy support unless verified in the pinned TDLib API.

## 6. Media playback: critical technical spike

Progressive playback is the highest-risk feature. Complete this spike before building the full library UI.

Implement a Media3 DataSource backed by TDLib file downloads and local available ranges. A media identifier must resolve to an account-scoped TDLib file reference; never assume a public HTTP URL exists.

1. Resolve message media and current file metadata; validate access and supported format.
2. On DataSource.open, interpret DataSpec position and requested length, initiate an appropriate TDLib download range and report length only when known.
3. On read, wait on a cancellable availability mechanism, read only verified downloaded bytes from the local file and return EOF only at actual end of input. Do not confuse sparse file length with available data.
4. On seek, cancel obsolete read waits, request the new range and coordinate competing download consumers. Use TDLib file updates and available-prefix APIs supported by the pinned revision.
5. On close, release file handles, waiters and playback-specific leases; cancel downloads only when no other consumer needs them.
6. Handle unknown sizes, partial downloads, range changes, timeouts, file eviction, logout, network loss and inaccessible messages. Avoid busy polling and unbounded buffering.
7. Verify MP4 with metadata at beginning and end, MKV, large files, repeated seeking and slow connections. Treat container/codec support as device-dependent.

If progressive seeking cannot be made reliable, ship an explicitly labeled download-then-play fallback and keep progressive playback experimental. Do not falsely advertise streaming readiness.

### Player experience
- Full-screen video with play/pause, seek bar, ±10-second jumps, elapsed/remaining time, buffering, error and retry.
- D-pad controls, auto-hide overlay, Back behavior and focus restoration. Keep the title above the video and the seek timeline and transport in a compact bottom overlay, with additional choices in a separate panel.
- Audio/subtitle track selection where supported, playback speed, aspect ratio and resume prompt.
- MediaSession integration for hardware media buttons; pause on audio focus loss and appropriate lifecycle transitions.
- Prefer hardware decoding; do not force software decoding or transcode by default. HDR, Dolby Vision, passthrough and AV1 are capability-dependent, not guarantees.
- Persist progress periodically and on pause/exit. Record completion when playback ends or reaches 95% of the known duration. Offer a manual watched action on video. Show viewing progress and completion in History and on video cards in the chat's media grid. No background playback in MVP.
- Respect protected-content restrictions; do not expose export/share or persistent favorites copies for restricted media. Disable playback where required restrictions cannot be enforced.

## 7. Persistence, caching and security

Room tables: playback_progress (account/chat/message composite key, position, duration, updatedAt, completion), favorites (account/chat/message key, createdAt), optional app-owned library metadata only after profiling. Store schema exports and test migrations. DataStore holds non-secret preferences such as locale, theme, cache limits and selected account identifier. TDLib owns its own chat/message database.

Use app-private storage and Android Keystore-backed encryption for locally persisted sensitive values and TDLib database encryption key management. Verify TDLib encryption scope; do not claim all downloaded media is encrypted. Disable or explicitly exclude sensitive files from Android backup and device transfer. No broad storage permissions. Store only necessary metadata; never send it to external services. Redact logs, crash reports and diagnostics; release logs must not contain raw TDLib payloads, phone numbers, proxy secrets or private message content.

Cache policy: default provisional 512 MiB configurable cap for app-managed cache, bounded image memory cache, disk-space checks and LRU cleanup. TDLib storage optimization must use supported APIs and exclude active playback. Treat cap as a cleanup target rather than a hard guarantee for large active downloads. Never delete TDLib files directly behind its back. Provide clear cache, per-account data removal and explicit logout confirmation. Stop playback and close client before deleting account data; handle interrupted cleanup on next startup.

Threat model: stolen device, malicious media, compromised dependencies, leaked credentials, unsafe update APKs and cross-account data exposure. Document mitigations and residual risks in SECURITY.md. Use signed releases, dependency review and minimal permissions. No analytics or remote crash collection by default.

## 8. TV-first UX and visual system

Use a dark, cinematic interface with neutral surfaces and a restrained gravity-inspired accent. Create original branding; do not imply official Telegram affiliation. Define design tokens for color, typography, spacing, focus ring, shape and motion. Support system font scaling and accessible contrast. Use TV Material components rather than mobile touch-only widgets. Adapt Material 3 Expressive to TV through tonal containers, role-based shapes, a compact type hierarchy and restrained focus motion. Align media previews and caption space within each collection, and size grids to the usable width while preserving readable labels and D-pad targets.

Use slim page headers, grouped tabs, and outlined filters to distinguish navigation and actions from content. Pair section titles and key controls with meaningful icons. Rail and header surfaces meet the shell edges inside system insets, with compact gutters around the browsing content.

### Screens and behavior
| Screen | Requirements |
|---|---|
| Onboarding | Privacy summary, language, sign-in entry |
| Authentication | QR, phone/code/password fallback, proxy access before login |
| Home | Continue Watching, recent media, selected channels, loading/empty states |
| Chats | Synced Telegram folders, channel/group/private and unread filters, paged lists, title search |
| Conversation | Message timeline, photo gallery, media type filters, captions, media detail |
| Library | Videos/photos/audio, favorites, local progress, history filters and ordering; no full-account crawl |
| Search | Chat search and supported message/media search, debounced input |
| Player | Full-screen controls, tracks, progress, retry |
| Settings | Language, appearance, proxy, storage, playback, privacy, about |
| Accounts | Switch, add, remove, clear local data |

Navigation: left rail on large screens, content pane with lazy rows/grids, typed detail routes. Back returns to the previous screen and restores selected item and scroll position. Avoid nested focus traps. Use visible focus states distinct from selection, deterministic directional movement, sensible initial focus and focus recovery after asynchronous list changes. All essential functions must work without mouse, touch or keyboard. Support Android TV IME for text input. Test long labels, RTL, 720p/1080p/4K displays, safe margins and large text. Avoid excessive animation and expensive blur effects on low-end hardware.

Android manifest: declare LEANBACK_LAUNCHER, TV banner, no required touchscreen, appropriate TV feature declaration, minimal permissions and no unnecessary exported components. Verify launch from TV home and correct behavior on suspend/resume.

## 9. Localization

All source identifiers, comments, commits, issues, documentation and default resources are English. Translated resource values are the intentional exception. Use Android string resources, plurals and positional placeholders; no hardcoded UI strings or concatenated translated sentences. Format dates, numbers and durations with locale-aware APIs. Do not translate user-generated Telegram messages automatically.

Initial release: English (`values`) and Russian (`values-ru`). Next wave: Spanish, German, French, Portuguese (Brazil), Turkish, Ukrainian, Arabic, Hindi, Japanese, Korean, Simplified Chinese and Indonesian. Add languages only when reviewed; fall back to English for missing strings. Support system locale and in-app locale selection using supported Android APIs, persist selection and recreate UI safely. Test pseudo-locales, RTL mirroring, plural rules, placeholder parity and truncation. Maintain `docs/localization/README.md` and a translation glossary. Consider Weblate after the project has contributors; no mandatory hosted service.

## 10. Performance and reliability targets

These are provisional acceptance targets, not measured claims. Establish baseline on Xiaomi TV Stick 4K and record OS, ABI, RAM, network and build type.
- Cold launch to usable cached screen: target ≤ 4 seconds after initial setup.
- D-pad focus feedback: target ≤ 100 ms; no visible focus loss in normal navigation.
- Video start: target ≤ 5 seconds for supported media on a controlled 50 Mbps connection, excluding Telegram-side delays; report p50/p95.
- Seek recovery: target ≤ 3 seconds under the same conditions where requested range is available quickly.
- No OOM, ANR or native crash during a two-hour mixed browsing/playback soak test.
- Track PSS memory, frame jank, disk growth, startup and buffering; set memory budgets after baseline rather than inventing device-specific limits.
- Use lazy layouts, stable keys, thumbnail-size decoding, bounded caches, pagination, cancellation and no main-thread disk/network operations. Use Macrobenchmark and Baseline Profiles where supported; profile release builds, not debug builds.

## 11. Testing strategy

| Level | Required coverage |
|---|---|
| Unit | Reducers, use cases, mapping, pagination, error handling, proxy validation, progress rules |
| Contract | Fake TDLib gateway, authorization transitions, request cancellation, update ordering |
| Data | Room migrations, account isolation, cache cleanup, preferences |
| Media | Range reads, EOF, seek, cancellation, timeout, concurrent consumers, fallback |
| UI | D-pad navigation, focus restoration, Back, loading/error/empty states, localization |
| Integration | Real TDLib login, QR refresh, 2FA, proxy, media download/playback, logout |
| Device | Xiaomi TV Stick 4K, TV emulator, additional ARM device when available |
| Security | Secret scanning, log redaction, backup exclusions, release signature, account separation |

Use fake repositories and deterministic coroutine test dispatchers. CI must not require real Telegram credentials for normal PRs. Real-account tests are opt-in, use dedicated test accounts and synthetic or consented media, never personal chats. Document manual test scripts and fixtures. Target at least 80% line coverage for pure domain and critical state-machine code as a guideline; prioritize meaningful branch coverage for security and media. Do not claim tests passed unless executed. Debug builds without credentials run a scripted demo session for UI work, documented in `docs/development/getting-started.md`; release builds cannot enable demo mode and contain neither the demo session nor its fixture.

## 12. Delivery roadmap and acceptance gates

### Phase 0 — Bootstrap and feasibility
- [x] Create repository, Gradle modules, version catalog, convention plugins and CI skeleton.
- [x] Record ADRs for stack, license, minSdk, ABIs, TDLib build and credentials.
- [ ] Build and launch TV shell on emulator and physical target.
- [ ] Build TDLib and prove native initialization on target ABI.
- [x] Verify Telegram terms, credential strategy and dependency licenses.
- Gate: clean checkout builds; native initialization works; unresolved constraints documented.

### Phase 1 — Authentication and foundation
- [x] Implement domain contracts, Hilt composition, TDLib session lifecycle and error mapping.
- [x] Implement QR, phone, code, 2FA and logout flows.
- [x] Add proxy setup before login, direct/SOCKS5/MTProto modes.
- [x] Add English/Russian resources, design tokens and TV navigation shell.
- Gate: real test account can authenticate, restart and log out without leaked data; proxy works in manual test.

### Phase 2 — Playback feasibility
- [x] Implement TDLib file gateway and Media3 DataSource prototype.
- [x] Test progressive start, range seeking, cancellation, slow network and download fallback.
- [ ] Verify hardware decoding and physical remote controls.
- Gate: documented playback capability matrix and reproducible device test; decide whether streaming is stable or experimental.

### Phase 3 — Browsing and MVP
- [x] Implement chat list, history pagination, media grid and message details.
- [x] Integrate player, progress persistence, favorites and home shelves.
- [x] Implement settings, cache management and error/empty/offline states.
- [ ] Verify D-pad-only end-to-end flows and English/Russian UI.
- Gate: user can sign in, find a channel video, play, seek where supported, resume after restart and log out on target device.

### Phase 4 — Beta hardening
- [x] Add search, account switching, additional media types and track selection.
- [ ] Add translations with review, accessibility and RTL tests.
- [ ] Profile startup, memory, jank, storage and two-hour soak behavior.
- [x] Complete threat model, migration tests and release signing workflow.
- Gate: no known critical data-loss, auth, playback or security defect; beta APK and documented limitations.

### Phase 5 — Stable release
- [ ] Publish signed APKs, checksums, release notes, SBOM and third-party notices.
- [ ] Publish installation, build, privacy, contribution and troubleshooting documentation.
- [ ] Verify update from prior signed beta without data loss.
- [x] Evaluate Google Play TV distribution requirements and F-Droid feasibility separately.
- Gate: release checklist signed off by maintainer; reproducible CI evidence and physical-device results available.

### Post-1.0 backlog
Optional message sending with explicit user confirmation, richer global search, playlists, multiple active sessions, live streams, optional background audio and additional device families. Each requires a separate design note or feature specification. Do not delay MVP for these features.

## 13. CI/CD and distribution

PR workflow: validate wrapper, compile, lint, formatting, unit tests, dependency review and debug APK. Main workflow: repeat checks, build native artifacts when inputs change, run emulator tests where feasible and publish test reports. Release workflow: protected tags, manual approval, pinned actions, least-privilege permissions, signed APKs per ABI or universal APK as appropriate, SHA-256 checksums, SBOM and changelog. Store signing keys in protected secrets; never expose them to fork PRs. Keep release signing identity stable. Use semantic versioning and monotonically increasing Android versionCode. Do not claim reproducible binaries until verified.

GitHub Releases is the initial distribution channel. Provide installation via ADB and trusted APK transfer; no root required. Optional in-app update checker may query GitHub Releases only with clear user disclosure, validate package/signature/version and delegate installation to Android with explicit user consent. Never silently install APKs or request installation permission at startup. Google Play and F-Droid builds may need separate update behavior and credential handling.

## 14. Agent execution protocol

This PLAN.md is the implementation source of truth. Create a concise AGENTS.md referencing it. Agents must:
1. Read PLAN.md, relevant ADRs, existing code and current task before editing.
2. Work on one bounded phase/task at a time; identify dependencies and acceptance criteria.
3. Verify external APIs against pinned source or official documentation. Never invent TDLib methods, Gradle versions or test results.
4. Preserve dependency boundaries, English code/documentation and localized UI resources.
5. Prefer small, reviewable changes; avoid unrelated refactors, speculative abstractions and duplicate state.
6. Add tests for behavior changes; run relevant checks and report exact commands, outcomes and untested areas.
7. Never commit secrets, personal media, signing keys or real session databases. Do not disable security controls to make tests pass.
8. Update task checkboxes only when acceptance evidence exists; record blockers and decisions in ADRs. Do not silently change product scope.
9. Use conventional commits (`feat:`, `fix:`, `test:`, `docs:`, `build:`, `refactor:`). Do not push, publish or release without maintainer authorization.
10. End each task with a summary, changed files, verification evidence, remaining risks and next recommended task.

Definition of done: code compiles; relevant tests and lint pass or failures are explicitly documented; no hardcoded user-facing strings; remote navigation verified for UI changes; security and account isolation preserved; documentation updated; no unexplained TODOs in critical paths.

Suggested first agent task: implement Phase 0 only, produce a runnable TV shell and verify native TDLib feasibility; keep the evidence outside the repository. Do not build the entire application in a single agent run.

## 15. Reference documentation

- Android TV: https://developer.android.com/training/tv
- Compose for TV: https://developer.android.com/training/tv/playback/compose
- Android architecture: https://developer.android.com/topic/architecture
- TDLib: https://github.com/tdlib/td
- Telegram API terms: https://core.telegram.org/api/terms
- Telegram API credentials: https://my.telegram.org/
- Media3: https://developer.android.com/media/media3
- Hilt: https://developer.android.com/training/dependency-injection/hilt-android
- Room: https://developer.android.com/training/data-storage/room
- DataStore: https://developer.android.com/topic/libraries/architecture/datastore
- Coil: https://coil-kt.github.io/coil/
- Android localization: https://developer.android.com/guide/topics/resources/localization
- GitHub Actions: https://docs.github.com/actions

## 16. Open decisions and risks

The project name is confirmed; package ownership, final branding, license compatibility, release API credentials, supported Android versions and distribution channels beyond GitHub require maintainer verification. Dependency versions and current store policies have not been independently checked in this planning document. Streaming, actual device performance, native ABI compatibility and proxy behavior require implementation spikes and physical testing. No application code has been implemented or tested by this plan.
