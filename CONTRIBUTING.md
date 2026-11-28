# Contributing to Telegravity

Thank you for helping build a TV-first Telegram client. Please read `PLAN.md`, `AGENTS.md`
and the relevant docs in `docs/architecture/` before starting.

## Workflow

1. Open an issue or comment on an existing one describing the bounded change and its
   acceptance criteria. Large features need a short design note or a `PLAN.md` amendment
   first.
2. Fork the repository and create a topic branch from `main`.
3. Keep changes small and reviewable. Do not mix refactors with behavior changes.
4. Add tests for behavior changes. UI changes must be verified with a D-pad only.
5. Run the full local gate:

   ```bash
   ./gradlew ktlintCheck detekt testDebugUnitTest lintDebug assembleDebug
   ```

6. Open a pull request using the template and include exact commands and results.

## Commit messages

Use conventional commits:

```text
feat(player): add seek recovery for range requests
fix(auth): expire QR codes on schedule
test(data): cover account isolation in progress queries
docs(native-tdlib): record TDLib credential strategy
build: pin Gradle 8.14.3
```

## Code rules

- Kotlin, English identifiers and comments. No hardcoded user-facing strings.
- Preserve module boundaries: no feature depends on another feature; features use
  `core:domain`, `core:designsystem` and typed navigation contracts.
- MVI: immutable state, one action entry point, effects only for disposable feedback.
- Never swallow `CancellationException`; map unknown TDLib variants to typed errors.
- Do not log credentials, codes, QR payloads, session keys, proxy secrets or message text.
- No new dependency without a license check and a reason in the PR.
- Do not commit generated native libraries, local session data or signing material.

## Localization

English is the default. Russian is the first reviewed translation. Add strings to both
`values` and `values-ru`, keep placeholder parity, and never concatenate translated
sentences. See `docs/localization/README.md`.

## Testing

- Unit tests for reducers, use cases, mapping, validation and progress rules.
- Contract tests with a fake TDLib gateway.
- Instrumented tests for navigation, focus and state rendering where practical.
- Real-account integration tests are opt-in, use dedicated test accounts and synthetic
  media, and must not run in normal pull-request CI.

## Security

Do not report vulnerabilities in public issues. See `SECURITY.md`. Never include personal
data, real chats or credentials in issues, tests or screenshots.

## Licensing

By contributing you agree that your contribution is licensed under the Apache License 2.0.
Do not add code, fonts, icons or media with incompatible licenses.
