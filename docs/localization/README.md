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

## Adding a language

1. Copy `values/strings.xml` to `values-<qualifier>/strings.xml`.
2. Translate every string, preserving placeholders and escaping.
3. Review with a native speaker; machine translation alone is not accepted for a release.
4. Test: pseudo-locale, RTL mirroring (`values-ar`), plural rules, placeholder parity,
   truncation at 720p with large fonts, and the TV IME for text input.
5. Add the language to the in-app selector and `CHANGELOG.md`.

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

Keep the glossary consistent across UI, documentation and store listings.

## Checking parity

A CI check may compare keys between `values` and `values-<locale>` once more modules use
resources. Until then, review the diff of every resource change. Do not ship a locale with
missing or extra placeholders.
