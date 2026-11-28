# Threat model

This is a working threat model for the MVP. It is not a claim that Telegravity is audited.

## Assets

- Telegram session keys, authorization state and the TDLib database.
- Account credentials entered during authentication (phone number, login code, 2FA
  password, QR payloads).
- Proxy credentials and MTProto secrets.
- Private chats, channels, messages, photos and videos.
- Local playback progress, favorites and settings.
- Release signing keys and Telegram API credentials.

## Adversaries and scenarios

| # | Scenario | Mitigation | Residual risk |
|---|---|---|---|
| 1 | Stolen or lost device | Android device encryption, app-private storage, no backup/transfer, logout clears local data; TDLib database encryption key generated and stored through an Android Keystore-backed `SecretStore` | Unlocked device with the app open exposes cached media; screen pinning/OS lock is the user's control |
| 2 | Malicious media file | Play supported containers through Media3/hardware decoders; do not execute or extract arbitrary files; no automatic export | Decoder vulnerabilities are platform-dependent |
| 3 | Compromised dependency | Pinned versions, Dependabot review, minimal dependency set, no dynamic versions, signed releases, SBOM at release | Upstream compromise remains possible |
| 4 | Leaked API credentials | Developer-owned credentials, ignored local config/CI secrets, documented revocation, no commits | Embedded API hash is extractable from any APK; it is not treated as a secret |
| 5 | Unsafe update APK | Signed releases with stable identity, SHA-256 checksums, update checker validates package/signature/version and asks consent, never silent install | Users who sideload arbitrary APKs bypass this |
| 6 | Cross-account data exposure | Account ID in every persisted key, one active TDLib client at a time, per-slot TDLib directories and Keystore entries, switching clears the chat and message caches before another slot starts, removal deletes the slot directory, its key and its local rows | Isolation is covered by repository-level tests with a fake session; the two-account device check is still outstanding |
| 7 | Log or crash-report leakage | No analytics or remote crash collection; logs redact credentials and payloads; release logging limited to type/error codes | Local logcat access requires device access |
| 8 | Proxy interception | Support SOCKS5/MTProto only, validate input, never log secrets, explain that Telegram-only proxying is not system-wide | A malicious proxy can observe metadata and block traffic |
| 9 | Protected-content bypass | Respect restrictions, disable export/share and unsupported playback, do not store restricted copies | Platform screenshot behavior is outside app control |
| 10 | Backup extraction | `allowBackup=false`, backup and data-extraction rules exclude all app data | Rooted or debuggable devices bypass app controls |

## Explicit non-goals

- Bypassing Telegram access restrictions, account limits or protected-content controls.
- Hiding the app from the device owner.
- Providing anonymity beyond Telegram's own properties.

## Review triggers

Revisit this model when adding: background playback, downloads, sharing/export, account
switching, additional auth methods, crash reporting, Play/F-Droid distribution, or any new
JNI code. Reviewed 2026-11-28 against the implemented cache clearing, download fallback,
release signing and Room schema; no claim here is an audit result.
