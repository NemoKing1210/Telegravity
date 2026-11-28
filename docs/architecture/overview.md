# Architecture overview

Telegravity is a modular Clean Architecture Android TV application with unidirectional data
flow. `PLAN.md` is the source of truth; this document explains how the modules fit together.

## Dependency graph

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

Rules enforced by review:

- `core:model` is pure Kotlin: no Android, TDLib, Room or Compose.
- `core:domain` contains repository contracts and use cases, also pure Kotlin.
- `core:telegram` owns TDLib session lifecycle, request correlation, update routing, auth
  state machine, file availability and error mapping. Generated or JSON TDLib types never
  leave this module.
- `core:data` implements repositories, maps DTOs and coordinates pagination and local
  persistence.
- `core:media` owns the player factory, playback lifecycle, the Telegram-backed Media3
  DataSource, track selection and progress events.
- Features are presentation only: immutable state, ViewModels, screens and actions. They do
  not depend on other features; navigation uses typed contracts in `app`.
- `app` is the only composition root: Hilt bindings, navigation graph, startup and process
  lifecycle.

## MVI convention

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

ViewModels expose read-only `StateFlow`, accept actions through a single `onAction`, and run
use cases in `viewModelScope`. State is collected with lifecycle awareness. Durable
navigation and authentication decisions are state, not effects. Reducers are deterministic;
conflicting operations are serialized; `SavedStateHandle` holds route identifiers only.

## Domain identifiers

`AccountId`, `ChatId`, `MessageId`, `MediaKey` are value classes over `Long` (Telegram
identifiers). `MediaKey` also includes the account and file identity. Every persisted
Telegram-related key includes the account ID so accounts cannot leak into each other.

## TDLib boundary

`core:telegram` exposes a `TelegramGateway` contract with typed requests and a stream of
updates. The production implementation uses the official JSON/Java binding from
`native:tdlib`; tests use a fake gateway. See ADR-0006.

## Phase mapping

| Phase | Modules introduced |
|---|---|
| 0 | `app`, `core:designsystem`, `feature:*` placeholders, `native:tdlib` |
| 1 | `core:model`, `core:domain`, `core:telegram`, `core:preferences`, `core:security` |
| 2 | `core:media`, `core:data` file gateway |
| 3 | `core:database`, `core:data` repositories, conversation/player features |
| 4–5 | search, accounts, additional media, release hardening |

Modules are added only when they have real responsibilities; empty scaffolding is avoided.
The Phase 0 plan lists the exact modules and gates.
