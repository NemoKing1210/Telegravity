# Agent Guide

Telegravity is a free, open-source, TV-first Telegram media client for Android TV and Google
TV, built with Kotlin, Jetpack Compose for TV and the official TDLib. This guide defines how
automated agents and human contributors work in this repository.

## 1. Authority and reading order

Read these before changing anything, in this order:

1. **`PLAN.md`** — product and engineering specification. It is the implementation source of
   truth.
2. **`docs/architecture/`** — module boundaries and system overview.
3. **`docs/development/native-tdlib.md`** — pinned toolchain and TDLib revision.
4. **This guide** — execution rules for day-to-day work.
5. **[`DESIGN.md`](DESIGN.md)** — required for UI work. Use it when planning, creating, updating,
   or reviewing screens and shared components. Check layout, visual hierarchy, D-pad focus and
   Back behavior, accessibility, localization, and the applicable acceptance criteria.

If a request conflicts with `PLAN.md`, stop and surface the conflict. Scope changes require
an explicit `PLAN.md` amendment, not an undocumented shortcut. Phase status and acceptance
gates live in `PLAN.md` §12; do not assume a phase is complete because code exists.

## 2. Project snapshot

| Item | Value |
|---|---|
| Platform | Android TV / Google TV, ten-foot D-pad UI |
| Language / UI | Kotlin 2.2.21, Jetpack Compose, `androidx.tv:tv-material` |
| Architecture | Modular Clean Architecture, MVI, Hilt, typed Navigation Compose |
| Build | Gradle 8.14.3 wrapper, AGP 8.13.2, version catalog, convention plugins |
| SDK | `minSdk` 26, `compileSdk` / `targetSdk` 36, JVM target 17 |
| Telegram | Official TDLib 1.8.71, commit `f10611ee1f03f91ddae8185483a1ccfd3d664668`, `JSONJava` binding |
| Persistence | Room 2.7.2, Preferences DataStore, Android Keystore-backed secrets |
| Media | AndroidX Media3 1.8.0 (ExoPlayer, MediaSession, custom DataSource) |
| Quality | ktlint 1.7.0, detekt 1.23.8, Android Lint, JUnit, Turbine, Compose UI tests |
| License | Apache-2.0 for original code; dependency notices in `THIRD_PARTY_NOTICES.md` |

Exact dependency versions are declared in `gradle/libs.versions.toml`. Never bump a version,
change an SDK level or alter the TDLib revision without a documented reason and a passing
full gate.

## 3. Repository map

| Path | Responsibility |
|---|---|
| `app/` | Composition root: Hilt bindings, navigation graph, startup, TV shell |
| `core:model` | Pure Kotlin identifiers and models; no Android or framework dependencies |
| `core:domain` | Repository contracts and use cases; pure Kotlin |
| `core:telegram` | TDLib session lifecycle, request correlation, updates, auth state machine, file availability, error mapping |
| `core:data` | Repository implementations, DTO mapping, pagination, persistence coordination |
| `core:media` | Player factory, playback boundary, TDLib-backed Media3 DataSource |
| `core:database` | Room entities, DAOs, migrations, exported schemas |
| `core:preferences` | Preferences DataStore, non-secret settings and proxy configuration |
| `core:security` | Keystore-backed secret storage and encryption-key management |
| `core:designsystem` | Design tokens, theme, shared TV components |
| `core:navigation` | Typed route contracts shared by features and `app` |
| `native:tdlib` | Official TDLib JNI surface and typed availability probe |
| `feature:*` | Presentation only: immutable state, ViewModels, screens, actions |
| `build-logic/` | Convention plugins for Android application, library, Compose, Hilt and JVM modules |
| `native/tdlib/` | Pinned native build instructions and generated artifacts (artifacts are never committed) |
| `scripts/` | Reproducible TDLib fetch, build and verification scripts |
| `docs/` | Architecture, ADRs, development, distribution, testing, security and localization documentation |

Allowed and forbidden module dependencies are defined in
`docs/architecture/module-boundaries.md`. Review every change against that table.

## 4. Non-negotiable rules

### Architecture
- Features depend only on `core:domain`, `core:model`, `core:designsystem`, typed routes from
  `core:navigation`, and `core:media` for the player. A feature never depends on another
  feature; navigate through `app` contracts.
- `core:domain` and `core:model` stay JVM-testable: no Android, TDLib, Room, DataStore or
  Compose dependencies.
- Only `core:telegram` exposes TDLib. Generated or JSON TDLib types never reach features.
- `app` is the only composition root.
- MVI: immutable UI state, a single action entry point, deterministic reducers, effects only
  for disposable feedback. No duplicate state or shared mutable globals.

### Language and content
- English for identifiers, comments, commits, issues, documentation and default resources.
- Localized resource values are the intentional exception. All user-facing text lives in
  `values/` and `values-ru/` with matching names and placeholders; never concatenate
  translated sentences.
- Never hardcode user-facing strings, credentials, phone numbers or message content.

### Security and privacy
- Never commit secrets, API hashes, signing keys, session databases, personal media, real
  chats or unredacted logs. Local credentials belong in the git-ignored `local.properties`
  or CI secrets only.
- Never log codes, passwords, QR payloads, session keys, proxy secrets or private message
  text.
- Preserve account isolation: every persisted Telegram-related key includes the account ID.
- Do not disable backup exclusions, log redaction, TLS or other security controls to make a
  test pass.

### Engineering discipline
- Verify external APIs against the pinned TDLib revision or official Android documentation.
  Never invent methods, Gradle versions, device results or test outcomes.
- Prefer small, reviewable changes. No unrelated refactors, speculative abstractions or
  empty modules.
- Add tests for behavior changes. UI changes are verified with D-pad only.
- New dependencies require a license check and a stated reason.
- Update `PLAN.md` checkboxes only when acceptance evidence exists.
- Never commit phase reports, profiling or debugging evidence, screenshots, test/lint/coverage
  output, SBOM dumps or logs. They are local artifacts; keep them outside the repository and
  summarize only verified results in the commit, PR or `PLAN.md` when evidence is required.
- Use conventional commits: `feat:`, `fix:`, `test:`, `docs:`, `build:`, `refactor:`, `ci:`,
  `chore:`. Do not push, publish or release without maintainer authorization.

## 5. Workflow

1. **Scope** — select one bounded phase or task. Identify dependencies and acceptance
   criteria. Do not start a second phase until the current one is verified.
2. **Read** — `PLAN.md`, relevant ADRs, the code you will touch and its tests.
3. **Plan** — state the intended change and how it will be verified. For protocol, playback
   or security changes, confirm the approach against the pinned sources first.
4. **Implement** — keep the diff focused. Preserve module boundaries and account isolation.
5. **Test** — add or update unit, contract, data, media or UI tests appropriate to the risk.
6. **Verify** — run the relevant gate commands and record exact output. A failure you did
   not cause is still reported; never claim success without execution.
7. **Report** — summarize the change, files, verification evidence, remaining risks and the
   recommended next task.

## 6. Commands

Run from the repository root. On Windows use `gradlew.bat`; in PowerShell prefix with
`.\` if required by the execution policy.

| Purpose | Command |
|---|---|
| Debug APK | `./gradlew :app:assembleDebug` |
| Unit tests | `./gradlew testDebugUnitTest` |
| Single module tests | `./gradlew :core:domain:testDebugUnitTest` |
| Formatting | `./gradlew ktlintCheck` (fix: `ktlintFormat`) |
| Static analysis | `./gradlew detekt` |
| Android Lint | `./gradlew lintDebug` |
| Instrumented tests | `./gradlew connectedDebugAndroidTest` (requires a device or emulator) |
| Full CI gate | `./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug` |
| Native TDLib | `scripts/build-tdlib-android.sh` (Linux or WSL2) |

Report the exact command and result. If a check was not run, say so explicitly and explain
why.

## 7. Testing expectations

| Level | Focus |
|---|---|
| Unit | Reducers, use cases, mapping, pagination, validation, progress rules |
| Contract | Fake TDLib gateway, auth transitions, cancellation, update ordering |
| Data | Room migrations, account isolation, cache cleanup, preferences |
| Media | Range reads, EOF, seek, cancellation, timeout, concurrent consumers, fallback |
| UI | D-pad navigation, focus restoration, Back, loading/error/empty, localization |
| Integration | Opt-in only: dedicated test accounts, synthetic or consented media, never personal chats |

Use fakes and deterministic coroutine dispatchers. PR CI must not require real Telegram
credentials. Aim for meaningful branch coverage of security and media logic rather than a
coverage number alone.

## 8. Environment notes

- **JDK** 17 or 19. Kotlin 2.2.21 rejects JDK 25's version string.
- **Android SDK** platform 36 and build-tools 36; configure `ANDROID_HOME` or a git-ignored
  `local.properties`.
- **Gradle** is downloaded by the wrapper on first use (about 137 MB). On a slow or proxied
  network, extract Gradle 8.14.3 once and run its `bin/gradle` with the same arguments. Keep
  the wrapper configuration unchanged for CI.
- **Native TDLib** is optional for UI work: the app builds and starts without native
  artifacts and reports their absence instead of crashing. Build native artifacts on Linux
  or WSL2; a Windows NDK cannot cross-compile for WSL. Never mix bindings and libraries from
  different TDLib revisions.
- **Credentials** — real authentication needs maintainer-owned `api_id`/`api_hash` in
  `local.properties` (or `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` in CI). Never ship
  third-party credentials.
- **Release signing** — requires a git-ignored `keystore.properties` or `TELEGRAVITY_*`
  variables; see `docs/development/release-signing.md`. Unsigned release APKs are not
  installable.
- `docs/reports/` holds local phase reports and debugging evidence; `docs/superpowers/` holds
  local planning artifacts. Both are git-ignored; never commit them.

## 9. Definition of done

A task is complete only when all applicable items hold:

- [ ] Code compiles and the relevant tests and lint pass (or failures are documented).
- [ ] Behavior changes have tests; new UI is verified with D-pad-only navigation.
- [ ] UI changes follow [`DESIGN.md`](DESIGN.md) and meet its applicable acceptance criteria.
- [ ] No hardcoded user-facing strings; `values` and `values-ru` stay in parity.
- [ ] Module boundaries, account isolation and security controls are preserved.
- [ ] Documentation and `PLAN.md` evidence are updated where the change requires it.
- [ ] No unexplained TODOs in critical paths and no committed secrets, debug evidence or binary artifacts.
- [ ] The final report states commands run, outcomes and untested areas.

## 10. References

- [`PLAN.md`](PLAN.md) — product and engineering specification
- [`DESIGN.md`](DESIGN.md) — interface specification and TV interaction patterns
- [`docs/architecture/overview.md`](docs/architecture/overview.md)
- [`docs/architecture/module-boundaries.md`](docs/architecture/module-boundaries.md)
- [`docs/development/getting-started.md`](docs/development/getting-started.md)
- [`docs/development/native-tdlib.md`](docs/development/native-tdlib.md)
- [`docs/testing/manual-tv-checklist.md`](docs/testing/manual-tv-checklist.md)
- [`CONTRIBUTING.md`](CONTRIBUTING.md), [`SECURITY.md`](SECURITY.md), [`PRIVACY.md`](PRIVACY.md)
