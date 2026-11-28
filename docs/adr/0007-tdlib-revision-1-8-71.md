# ADR-0007: Re-pin TDLib to 1.8.71 for the Android JSONJava build

- Status: Accepted
- Date: 2026-11-28
- Supersedes: the TDLib revision in ADR-0005 and ADR-0002
- Relates to: ADR-0006, PLAN.md section 5, Phase 0 feasibility report

## Context

ADR-0005 pinned TDLib tag `v1.8.0`, commit
`b3ab664a18f8611f4dfcd3054717504271eeaa7a` (2021-12-29), and ADR-0006 chose the
official JSONJava interface (`JsonClient.java` + `libtdjsonjava.so`). Phase 0 attempted
the native build against that revision and found two hard incompatibilities in the pinned
tree:

1. `example/android` does not exist at `b3ab664a`. The official Android build scripts
   (`build-openssl.sh`, `build-tdlib.sh`, `fetch-sdk.sh`) were added to TDLib later; the
   first commits touching `example/android` are dated 2022-08-11.
2. `example/java/org/drinkless/tdlib/JsonClient.java` does not exist at `b3ab664a`.
   The official JSON-in-Java binding and the `TD_ANDROID_JSON_JAVA` CMake option that
   produces `libtdjsonjava.so` were added on 2024-05-31 in commit `f9b7e1bc2ea9`
   ("Add example of JSON interface usage from Java").

The revision therefore cannot produce the native library the architecture depends on,
regardless of toolchain. This is a revision-selection defect, not a build-environment
problem.

## Decision

Pin TDLib to the 1.8.71 release commit,
`f10611ee1f03f91ddae8185483a1ccfd3d664668` (2026-11-22, "Update version to 1.8.71").

Evidence that this revision satisfies the constraints:

- It ships `example/android` with the official build scripts and the unchanged
  `build-openssl.sh`/`build-tdlib.sh` parameter contracts documented in the TDLib README.
- Its `example/android/CMakeLists.txt` defines `TD_ANDROID_JSON_JAVA`, builds the `tdjni`
  target against `Td::TdJsonStatic`, and names the output `libtdjsonjava.so`.
- Its `example/java/org/drinkless/tdlib/JsonClient.java` matches the copy in `native:tdlib`
  byte for byte, except for a comment added by this project.
- It is a version-bump commit, not an arbitrary master snapshot, and predates the
  2026-11-24 full-LTO change, keeping local builds on thin LTO.

The pinned commit hash is the source of truth; `v1.8.71` is only a human-readable label.
`TDLIB_COMMIT` remains overridable for experiments, but any change must be accompanied by
a new ADR and matching `JsonClient.java`.

## Consequences

- `scripts/fetch-tdlib-android.sh` checks out `f10611ee1f...`, which also makes the
  `example/android` guard in `scripts/build-tdlib-android.sh` meaningful.
- The JSONJava surface (`send`, `receive`, `execute`, log handlers) stays identical; no
  application code changes are required.
- `td_api.tl` at 1.8.71 is newer than 1.8.0, so request/response fixtures must be checked
  against the new schema when `core:telegram` is implemented.
- Native artifacts for 1.8.0 must never be mixed with the 1.8.71 binding; artifacts stay
  out of git and are rebuilt by the scripts.

## Alternatives considered

- **Keep 1.8.0 and write a custom JNI shim over `libtdjson.so`:** rejected in ADR-0006 as
  more risk than the official binding, and it would contradict the pinned-revision rule.
- **Keep 1.8.0 and use the generated Java interface:** rejected for the same reasons as
  ADR-0006, and the Android JNI target is also absent at that revision.
- **Pin to current master (`a2d13b0`):** rejected because it is four days old and contains
  an unreleased full-LTO build change; a release commit is a more defensible baseline.
