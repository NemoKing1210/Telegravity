# Module boundaries

## Allowed dependencies

| Module | May depend on |
|---|---|
| `app` | every `feature:*`, `core:data`, `core:media`, `core:navigation`, `core:designsystem`, `core:telegram` (composition only) |
| `feature:*` | `core:domain`, `core:model`, `core:designsystem`, `core:navigation` route contracts, `core:media` for the player only |
| `core:data` | `core:domain`, `core:model`, `core:telegram`, `core:database`, `core:preferences`, `core:security` |
| `core:media` | `core:domain`, `core:model`, `core:telegram` |
| `core:telegram` | `core:model`, `core:domain`, `core:security`, `native:tdlib` |
| `core:navigation` | nothing project-specific |
| `core:database` | `core:model` |
| `core:preferences` | `core:model`, `core:security` |
| `core:domain` | `core:model` |
| `core:designsystem` | nothing project-specific beyond Compose |
| `native:tdlib` | nothing project-specific |

## Forbidden dependencies

- `feature:*` → `feature:*`. Navigate through `app` contracts instead.
- Anything → `native:tdlib` except `core:telegram` and `app` (for the availability report).
- `core:domain` → Android, TDLib, Room, Compose, DataStore.
- `core:model` → Android or framework libraries.
- Feature → Room DAO, TDLib request, DataStore key or generated TDLib type.
- Shared mutable global state between features.

## Why

- Domain and model stay JVM-testable, so the most important logic runs in fast unit tests.
- Only one module owns the TDLib protocol surface, so a TDLib upgrade or interface change
  has a single blast radius.
- Features stay replaceable and independently reviewable.
- The composition root is the only place that knows concrete implementations, which keeps
  Hilt bindings explicit.

## Enforcement

- Review each pull request against this table.
- Detekt and code review catch obvious leaks; a future Gradle dependency-analysis task can
  enforce them automatically once the module set stabilises.
