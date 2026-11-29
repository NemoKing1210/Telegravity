# TV banner assets

Google Play TV listings and Android TV launchers require a home-screen banner of
320 × 180 px at xhdpi with the application name baked into the artwork, provided once per
supported language.

| File | Language | Purpose |
|---|---|---|
| `tv-banner-en.png` | English | Store listing asset and source of `drawable/tv_banner.png` |
| `tv-banner-ru.png` | Russian | Store listing asset and source of `drawable-ru/tv_banner.png` |

The same images ship inside the APK:

- `app/src/main/res/drawable/tv_banner.png` (default, mdpi bucket)
- `app/src/main/res/drawable-xhdpi/tv_banner.png`
- `app/src/main/res/drawable-ru/tv_banner.png`
- `app/src/main/res/drawable-ru-xhdpi/tv_banner.png`

The unqualified `drawable/` copy exists so that a device in an unsupported language or at an
unusual density still resolves `android:banner`, which the manifest references.

## Design

The banner pairs a left-aligned Telegravity wordmark and localized tagline with an
orbital G on the right. The mark uses ice blue (`#E3ECFF`) and mint (`#82E2D5`) on a
dark blue field. The same shape and colors appear in the
[adaptive icon foreground](../../../app/src/main/res/drawable/ic_launcher_foreground.xml).
See the [Telegram branding requirements](../../legal/telegram-terms-compliance.md).

## Regenerating

Export each localized composition as a 320 × 180 PNG. Keep the wordmark and tagline at
least 24 px from the edges and keep the orbital tracks clear of the text. Copy each export
unchanged to its two matching drawable locations.
