# Localization

## Policy

- All source identifiers, comments, commits, issues and documentation are English.
- User-visible text comes from Android string resources. No hardcoded strings.
- English (`values/`) is the source of truth; Russian (`values-ru/`) is the first reviewed
  translation. Missing translations fall back to English.
- Never concatenate translated sentences. Use positional placeholders and plurals:
  `<string name="items_count">%1$d items</string>` and `<plurals>` where needed.
- Format dates, numbers, durations and sizes with locale-aware APIs (`java.time` formatters,
  `NumberFormat`), not manual string building.
- User-generated Telegram content is never translated automatically.

## Selecting the language

`AppLanguage` (`core:model`) carries the BCP 47 tag that is applied: `null` follows the system
locale, `en` and `ru` force the matching resources. The value is persisted in the settings
DataStore and offered on the welcome screen before sign-in and in Settings.

`GravityLocale` (`app/src/main/java/.../app/locale/`) wraps the Compose tree in a
`ContextWrapper` that overrides only `getResources()`. Every `stringResource` call re-resolves
against the chosen locale on recomposition — the activity is not recreated, and anything that
needs the activity (Hilt's ViewModel factory) still finds it through the wrapper chain.
Surfaces owned by another process, such as the system keyboard, keep the system locale.

Language names in the selector are autonyms and are marked `translatable="false"`; they live
only in `values/`, and Android falls back to them from every locale.

## Adding a language

1. Copy `values/strings.xml` to `values-<qualifier>/strings.xml`.
2. Translate every string, preserving placeholders and escaping.
3. Review with a native speaker; machine translation alone is not accepted for a release.
4. Test: pseudo-locale, RTL mirroring (`values-ar`), plural rules, placeholder parity,
   truncation at 720p with large fonts, and the TV IME for text input.
5. Add the tag to `AppLanguage`, the language to the in-app selector and an entry to
   `CHANGELOG.md`.

## Initial and next-wave languages

- Initial release: English, Russian.
- Next wave (reviewed, in order): Spanish, German, French, Portuguese (Brazil), Turkish,
  Ukrainian, Arabic, Hindi, Japanese, Korean, Simplified Chinese, Indonesian.

## Glossary

| English | Russian | Notes |
|---|---|---|
| Chat | Чат | Generic conversation |
| Channel | Канал | Broadcast chat |
| Group | Группа | Multi-user chat |
| Library | Медиатека | App-owned collection |
| Continue watching | Продолжить просмотр | Home shelf |
| Playback | Воспроизведение | Media playback |
| Proxy | Прокси | Network proxy |
| Sign in | Войти | Authentication entry |
| Favorites | Избранное | Saved items |
| Cache | Кэш | Temporary storage |
| Language | Язык | Locale selector |
| System | Системный | Follow the device locale; agrees with «язык» |

Keep the glossary consistent across UI, documentation and store listings.

## Checking parity

`LocalizationParityTest` (`app/src/test/java/.../app/`) walks every module's
`src/main/res/values/strings.xml`, and for each string or plural requires a Russian entry with
the same set of format placeholders. It runs in `testDebugUnitTest`, so a forgotten translation
fails the normal gate instead of silently falling back at runtime.

It checks keys and placeholders only. Wording, length and grammar still need a human review;
do not ship a locale on the strength of a green parity test.
