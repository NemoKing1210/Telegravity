# CLAUDE.md

Claude Code guidance for **Telegravity**, a TV-first open-source Telegram media client for
Android TV / Google TV.

`AGENTS.md` is the canonical agent contract and `PLAN.md` is the implementation source of
truth. Read both before editing. This file adds Claude-specific orientation, commands and
guardrails; it does not override `AGENTS.md` or `PLAN.md`.

## Read before acting

1. `PLAN.md` — scope, architecture rules, phases, acceptance gates.
2. `AGENTS.md` — execution contract and definition of done.
3. The relevant docs in `docs/architecture/` and `docs/development/`.
4. The code and tests you intend to change.

If a request conflicts with `PLAN.md`, surface the conflict instead of silently changing
scope. Phase status belongs to `PLAN.md` §12; do not infer completion from file presence.

## Quick commands

Run from the repository root.

```bash
./gradlew :app:assembleDebug            # debug APK
./gradlew testDebugUnitTest             # JVM unit tests
./gradlew :core:domain:testDebugUnitTest # one module
./gradlew ktlintCheck                   # formatting check (ktlintFormat to fix)
./gradlew detekt                        # static analysis
./gradlew lintDebug                     # Android Lint
./gradlew connectedDebugAndroidTest     # instrumented tests, needs a device
./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug  # CI gate
```

Windows: use `gradlew.bat`. The wrapper downloads Gradle 8.14.3 on first use; on a slow or
proxied network, run an extracted Gradle 8.14.3 with the same arguments and leave the
wrapper untouched.

## Toolchain facts

| Item | Value |
|---|---|
| JDK | 17 or 19 (JDK 25 is rejected by Kotlin 2.2.21) |
| Gradle / AGP / Kotlin | 8.14.3 / 8.13.2 / 2.2.21 |
| SDK | `minSdk` 26, `compileSdk` and `targetSdk` 36, JVM 17 |
| TDLib | 1.8.71, commit `f10611ee1f03f91ddae8185483a1ccfd3d664668`, `JSONJava` binding |
| Native build | NDK 27.2.12479018, CMake 3.22.1, `arm64-v8a` / `armeabi-v7a` / `x86_64` |

Versions live in `gradle/libs.versions.toml`. Do not bump them, change SDK levels or alter
the TDLib revision without a documented, verified reason and a verified full gate.

## Codebase orientation

| Need to change… | Start at |
|---|---|
| App startup, DI graph, navigation host | `app/src/main/java/io/github/telegravity/app/` |
| Domain contracts or use cases | `core/domain/src/main/kotlin/.../core/domain/` |
| TDLib session, auth, updates, errors | `core/telegram/` |
| Repository implementations, pagination | `core/data/` |
| Player, Media3 DataSource, playback boundary | `core/media/` |
| Room schema and migrations | `core/database/` |
| Settings, proxy, non-secret preferences | `core/preferences/` |
| Keystore-backed secrets | `core/security/` |
| Design tokens and shared TV components | `core/designsystem/` |
| Typed routes | `core/navigation/` |
| Screen / ViewModel / state | `feature/<name>/` |
| Build conventions | `build-logic/convention/` |
| Native TDLib build | `native/tdlib/`, `scripts/` |

Module dependency rules are in `docs/architecture/module-boundaries.md`. Features may depend
on `core:domain`, `core:model`, `core:designsystem`, typed `core:navigation` routes and
`core:media` (player only). Features never depend on other features. `core:domain` and
`core:model` remain free of Android, TDLib, Room, DataStore and Compose.

## Implementation conventions

- **MVI** — immutable `UiState`, one action entry point, deterministic reducers, effects only
  for disposable feedback, no duplicate or global mutable state.
- **ViewModels** — expose read-only `StateFlow`, run use cases in `viewModelScope`, collect
  lifecycle-aware. `SavedStateHandle` holds route identifiers only, never credentials or
  large message lists.
- **Errors** — typed errors with retryability; map unknown TDLib variants safely; never
  swallow `CancellationException`.
- **TDLib** — verify every method and update against the pinned revision. Never expose
  generated or JSON TDLib types outside `core:telegram`.
- **Strings** — all user-facing text in resources; add English (`values/`) and Russian
  (`values-ru/`) with matching names and placeholders; no concatenated translated sentences.
- **Compose for TV** — D-pad-first focus, visible focus states, deterministic directional
  movement and focus restoration. All essential actions must work without touch.
- **Accounts** — every persisted Telegram-related key includes the account ID. Account data
  must never leak across accounts.
- **Tests** — add coverage proportional to risk. Use fake repositories and deterministic
  coroutine dispatchers; real-account tests are opt-in and never run in PR CI.
- **Commits** — conventional commits only. Do not push, publish or release without explicit
  maintainer authorization.

## Security guardrails

Treat these as hard stops:

- Never commit or print API hashes, signing keys, session databases, QR payloads, login
  codes, passwords, proxy secrets or private message content.
- Credentials come from the git-ignored `local.properties` or CI environment; never hardcode
  them or ship someone else's credentials.
- Preserve app-private storage, backup exclusions, log redaction and Keystore-backed
  encryption. Do not weaken a control to make a test pass.
- Do not add analytics, remote crash reporting or network calls to external services.
- New dependencies require a license review and an entry in `THIRD_PARTY_NOTICES.md` when
  applicable. Native libraries are built from the pinned revision and never committed.

## Working with native TDLib

Native artifacts are optional for UI work: the app builds and starts without them and
reports native unavailability instead of crashing. Build them on Linux or WSL2:

```bash
scripts/fetch-tdlib-android.sh
(cd "$TDLIB_WORK_ROOT/src/example/android" && ./fetch-sdk.sh "$ANDROID_SDK_ROOT" 27.2.12479018)
scripts/build-tdlib-android.sh
```

Never combine `JsonClient.java` from one revision with a `libtdjsonjava.so` from another —
JNI signatures are revision-specific. See `native/tdlib/README.md` and
`docs/development/native-tdlib.md`.

## Verification and reporting

Before claiming completion, run the checks that cover the change and read their output. When
finishing a task, report:

1. What changed and why, with file references.
2. Exact commands run and their outcomes.
3. What was not tested and why.
4. Remaining risks or follow-ups.
5. The next recommended bounded task from `PLAN.md`.

Never state that tests, lint or builds passed without executed evidence. Unverified device
behavior (focus, remote input, real media playback, proxy compatibility) must be labeled as
such.

## Do not

- Do not edit `docs/superpowers/` into version control; it is local and git-ignored.
- Do not commit build outputs, logs, reports, debug evidence, APKs, native libraries or local configuration.
- Do not reformat or refactor unrelated code in the same change.
- Do not update `PLAN.md` checkboxes without acceptance evidence.
- Do not invent TDLib methods, Gradle versions, dependencies or test results.

## References

- `PLAN.md` — product and engineering specification
- `AGENTS.md` — agent execution contract
- `docs/architecture/overview.md`, `docs/architecture/module-boundaries.md`
- `docs/development/getting-started.md`, `docs/development/native-tdlib.md`,
  `docs/development/release-signing.md`
- `docs/testing/manual-tv-checklist.md`
- `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`, `THIRD_PARTY_NOTICES.md`
