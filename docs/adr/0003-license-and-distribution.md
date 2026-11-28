# ADR-0003: License and distribution

- Status: Accepted
- Date: 2026-11-28

## Context

Telegravity uses TDLib (Boost Software License 1.0), AndroidX/Compose (Apache-2.0), Kotlin
(Apache-2.0) and OpenSSL (Apache-2.0). The project intends to publish source and signed APKs
on GitHub Releases, with possible later distribution through F-Droid and Google Play. The
name, icon and banner must not imply Telegram affiliation.

## Decision

- Original project code is licensed under Apache License 2.0.
- Third-party components remain under their own licenses; `NOTICE` and
  `THIRD_PARTY_NOTICES.md` record attribution and a release audit checklist.
- Initial distribution is GitHub Releases with SHA-256 checksums, SBOM and release notes.
  Google Play and F-Droid are evaluated separately because their update and credential
  policies differ.
- Branding is original: the orbit/play mark, name "Telegravity" and the non-affiliation
  notice are used everywhere the product is described.

## Consequences

- A full dependency and asset license audit and SBOM generation are release blockers.
- The provisional application ID `io.github.telegravity.app` must be confirmed before public
  distribution; changing it after release breaks updates.
- Releases must keep a stable signing identity and monotonically increasing `versionCode`.
- No release may be published until maintainer sign-off and physical-device evidence exist.

## Alternatives considered

- GPL-3.0: not required by any dependency, and Apache-2.0 is friendlier for TV OEM
  integration and reuse.
- Distributing only through F-Droid: rejected as the initial channel because GitHub Releases
  provides direct control of signing and release notes; F-Droid remains an option.
