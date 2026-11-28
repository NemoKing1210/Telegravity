# Distribution

Telegravity is distributed through GitHub Releases first. No store listing has been created
and no APK has been published.

## Google Play (TV track)

Requirements checked against
[Get started with TV apps](https://developer.android.com/training/tv/start/start),
[TV app quality](https://developer.android.com/distribute/essentials/quality/tv) and the
[TV apps checklist](https://developer.android.com/training/tv/publishing/checklist):

- `CATEGORY_LEANBACK_LAUNCHER` on the launcher activity and the
  `android.software.leanback` feature, declared not required.
- `android.hardware.touchscreen` declared not required; every action works with a D-pad.
- A 320 × 180 xhdpi home-screen banner per supported language, with the name baked in; the
  store copies and design notes are in [`banners/`](banners/README.md).
- An adaptive launcher icon.
- `targetSdk` 36 and a stable signing identity with an increasing `versionCode`.
- A privacy policy and a completed data-safety form; [`PRIVACY.md`](../../PRIVACY.md) is the
  source text.

Current blockers: physical-device evidence, a signed release and maintainer authorization.
Account switching is product scope, not a Play requirement.

## F-Droid

Requirements checked against the
[inclusion policy](https://f-droid.org/docs/Inclusion_Policy/):

- A FLOSS license recognised by the FSF/OSI/DFSG. Project code is Apache-2.0 and dependencies
  are listed in [`THIRD_PARTY_NOTICES.md`](../../THIRD_PARTY_NOTICES.md).
- No Google Play Services, Firebase, Crashlytics or proprietary trackers.
- Buildable from published source with a FLOSS toolchain, including the pinned TDLib native
  build; no prebuilt `.so` is committed.
- A reproducible build matching the published APK.
- No self-update or hidden binary downloads.
- An application ID based on an owned domain. `io.github.telegravity.app` is provisional and
  must be confirmed before publishing.

F-Droid is feasible only after the native build is reproducible in their environment and the
application ID is confirmed.

## Release path

1. Confirm the application ID with the maintainer.
2. Build a signed release and publish it through GitHub Releases; see
   [`release-signing.md`](../development/release-signing.md).
3. Re-evaluate store distribution once the native build is reproducible outside the
   maintainer's machine.
