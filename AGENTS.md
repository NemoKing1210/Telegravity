# Agent guide

`PLAN.md` is the implementation source of truth. If this file or any task conflicts with
`PLAN.md`, `PLAN.md` wins until it is deliberately amended through an ADR.

## Before editing

1. Read `PLAN.md`, the relevant ADRs in `docs/adr/`, the existing code and the current task.
2. Work on one bounded phase or task at a time. Identify dependencies and acceptance criteria.
3. Verify external APIs against the pinned TDLib revision (`1.8.71`,
   `f10611ee1f03f91ddae8185483a1ccfd3d664668`) or official Android documentation. Never
   invent TDLib methods, Gradle versions or test results.
4. Never commit secrets, personal media, signing keys or real session databases.

## Editing rules

- Preserve dependency boundaries: features depend on `core:domain`, `core:designsystem`
  and typed navigation contracts, never on other features.
- English identifiers, comments, commits, issues and documentation. Localized resource
  values are the intentional exception. No hardcoded user-facing strings.
- Prefer small, reviewable changes; no unrelated refactors, speculative abstractions or
  duplicate state.
- Add tests for behavior changes. Run the relevant checks and report exact commands,
  outcomes and untested areas.
- Use conventional commits: `feat:`, `fix:`, `test:`, `docs:`, `build:`, `refactor:`,
  `ci:`, `chore:`.
- Do not push, publish or release without maintainer authorization.
- Update PLAN.md checkboxes only when acceptance evidence exists.

## Definition of done

Code compiles; relevant tests and lint pass or failures are explicitly documented; no
hardcoded user-facing strings; remote navigation verified for UI changes; security and
account isolation preserved; documentation updated; no unexplained TODOs in critical paths.

## Local environment notes

- Gradle: 8.14.3 wrapper, AGP 8.13.2, Kotlin 2.2.21, bytecode target 17.
- `gradlew` downloads the distribution on first use. On a slow or proxied network, use an
  extracted Gradle 8.14.3 binary with the same arguments.
- Native TDLib artifacts are optional for app builds and required for real Telegram work.
- `docs/superpowers/` holds local planning artifacts and is git-ignored.
