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

The artwork reuses the design tokens: background `#08090C`, lower bar `#12141A`, accent
`#7C9CFF`, primary text `#F2F4FA`, secondary text `#BFD0FF`. The mark is an orbital circle
with a play triangle; the wordmark is "Telegravity"; the tagline is localized. No Telegram
wordmark, logo or brand colour is used — see
[`../../legal/telegram-terms-compliance.md`](../../legal/telegram-terms-compliance.md).

## Regenerating

The images are produced from this description with any 2D editor; there is no build step.
Keep the 320 × 180 size, the token colours above and the name text inside the safe area
(24 px margin), then refresh both the files here and the four drawable copies.
