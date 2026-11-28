# Security policy

## Reporting a vulnerability

Report security issues privately through GitHub Security Advisories:

https://github.com/NemoKing1210/Telegravity/security/advisories/new

Do not open a public issue for a vulnerability. Include the affected version or commit,
device and OS, reproduction steps, impact and any suggested mitigation. Never include real
session keys, phone numbers, QR payloads, proxy secrets or private message content; use
synthetic data.

Maintainer: [NemoKing1210](https://github.com/NemoKing1210). No response-time SLA is
promised for this volunteer project, but valid reports will be acknowledged and coordinated
disclosure will be preferred.

## Supported versions

No public release exists yet. Security fixes target the `main` branch until the first
release and the latest release afterwards.

## Security model (summary)

- TDLib is the only component that talks to Telegram. Credentials, session keys and message
  content stay in the app's private storage under the TDLib database directory.
- No analytics, advertising, remote crash collection or Telegravity backend exists.
- Android backup and device transfer are disabled for app data; downloaded media is not
  claimed to be encrypted by Telegravity.
- Logs must never contain raw TDLib payloads, phone numbers, codes, passwords, QR payloads,
  session keys or proxy secrets. Debug builds may log type names and error codes only.
- Release builds are signed with a stable key held outside the repository; CI never exposes
  signing material to fork pull requests.
- Proxy support uses TDLib's SOCKS5 and MTProto proxy APIs only. Proxying Telegram traffic
  does not proxy other device traffic.
- Unknown or unsupported TDLib updates are mapped to typed errors and ignored safely rather
  than crashing the session.

## Non-goals

Telegravity does not bypass Telegram access restrictions, protected-content controls or
account limitations, and does not support exporting restricted media.

## Handling secrets during development

- Telegram API credentials are developer-owned and injected through an ignored
  `local.properties` entry or CI secrets. Never commit them.
- An embedded API hash is not a securely hidden secret; the release strategy and abuse
  implications are documented in `docs/development/getting-started.md` and `PLAN.md`.
- Revoke and rotate any credential that is accidentally committed, then report it.
