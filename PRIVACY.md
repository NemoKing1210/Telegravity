# Privacy

Telegravity is a local-first Telegram client. There is no Telegravity account, backend,
analytics, advertising, telemetry or remote crash collection.

## What is processed

- Your Telegram account credentials and session are handled by TDLib and stored only in the
  app's private storage on this device.
- Chats, messages, photos, videos and files are fetched directly from Telegram servers. They
  are not routed through any Telegravity service.
- Local metadata that Telegravity owns: playback progress, favorites, settings, selected
  account and optional app-managed cache metadata.
- Proxy settings, including credentials you enter, are stored locally. They are never sent
  anywhere except to the proxy you configure.

## What is not collected

- No usage analytics, advertising identifiers, crash reporting, contact upload or address
  book access.
- No broad storage permissions and no reading of files outside app-private storage.
- No automatic upload of local metadata.

## Backups and device transfer

App data is excluded from Android cloud backup and device transfer. This includes the
TDLib database and downloaded media.

## Retention and deletion

- Settings can clear the app-managed cache and per-account local data.
- Logging out stops playback, closes the TDLib client and removes the account's local data
  after confirmation.
- Uninstalling the app removes its private storage, subject to Android platform behavior.

## Media access restrictions

Telegravity respects Telegram's protected-content restrictions. It does not offer export or
share for restricted media and disables features that cannot enforce the restriction.

## Children

Telegravity is not directed at children and does not knowingly collect personal information
from anyone.

## Changes

Material changes to this policy will be recorded in `CHANGELOG.md` with the release that
introduces them.
