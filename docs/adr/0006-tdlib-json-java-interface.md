# ADR-0006: Use TDLib's official JSON/Java interface

- Status: Accepted
- Date: 2026-11-28
- Relates to: ADR-0005, PLAN.md section 5

## Context

`PLAN.md` prefers TDLib-generated API types as the source of truth for request and response
shapes. TDLib offers three relevant interfaces:

1. **Java** — generated `TdApi.java` with one class per constructor plus a hand-written
   `Client.java`. Strong typing, but the generated file is several megabytes, changes with
   every TDLib revision, and couples compile-time code to the revision.
2. **JSON** — `libtdjson.so` with a C JSON API.
3. **JSONJava** — the official `JsonClient.java` JNI binding (the `libtdjsonjava` library)
   exposing `send`, `receive`, `execute` and log handlers as JSON strings.

The project needs a small, reviewable JNI surface, a gateway that can be faked in unit
tests, and reproducible builds without committing generated sources. The Android JSONJava
interface is officially supported and documented in TDLib's Android example.

## Decision

Use the official **JSONJava** interface:

- `native:tdlib` contains only the official `JsonClient.java` and a typed availability
  probe.
- `core:telegram` implements request correlation with `@extra`, a single receive loop,
  update routing and typed DTOs serialized with kotlinx.serialization.
- Request and response field names are verified against the pinned `td_api.tl` schema
  snapshot. Unknown `@type` values map to a typed `UnknownUpdate`/`UnknownResponse` and are
  ignored safely; they never crash the session.
- Feature modules never see TDLib types or JSON.
- The pinned native library and `JsonClient.java` always come from the same revision.

## Consequences

- The JNI surface stays tiny and stable; app code is testable against a fake gateway without
  native libraries.
- There is no compile-time guarantee that a hand-written DTO matches the pinned schema.
  Mitigation: schema snapshot, contract fixtures, review of every new request against
  `td_api.tl`, and a typed unknown-variant path. A future schema-check script compares
  request/response type names against the snapshot in CI.
- Generating Java bindings later is possible without changing feature or domain code, since
  only `core:telegram` depends on the interface. Migration cost is contained.
- TDLib updates must be reviewed together with the JSON field changes in `core:telegram`.

## Alternatives considered

- **Generated Java interface (plan default):** strongest compile-time safety, but adds a
  multi-megabyte generated source tree, generated Javadoc and revision-coupled imports, and
  complicates review and build time for a client that only needs a bounded subset of the
  API. Rejected for the MVP; revisit if the gateway grows beyond a manageable DTO set.
- **JSON C API with a custom JNI shim:** requires maintaining our own C/C++ JNI code and
  ABI marshalling. Rejected as more risk than the official Java binding.
