# Telegram API terms: compliance review

Status: reviewed 2026-11-28 against the official pages below. This is an engineering
review, not legal advice; the maintainer owns the final decision.

## Sources

- Telegram API Terms of Service — <https://core.telegram.org/api/terms>
- Telegram Terms of Service — <https://telegram.org/tos>
- Telegram Security Guidelines — linked from section 1.1 of the API terms

## Review

| API terms section | Requirement | Telegravity status | Evidence |
|---|---|---|---|
| 1.1 Privacy & security | Protect user privacy, follow the Security Guidelines | App stores data locally, no analytics or intermediary servers. Session keys live in the Android Keystore. | `PRIVACY.md`, `docs/security/threat-model.md` |
| 1.2 Extensions | New features are allowed if they do not break the terms | The app only reads and plays media; it does not alter Telegram behavior. | `PLAN.md` scope |
| 1.3 Core features | Core Telegram features must work, including when talking to other clients | **Gap.** The current build is a read-only media browser: it does not send messages, manage chats or render every service message. | `feature/conversation`, `feature/player` |
| 1.4 No disruption | No acting without consent, hiding presence, faking read state or suppressing typing indicators | The app does not modify presence, read state or typing indicators. | code review of `core/telegram` |
| 1.5 No AI training | Do not use Telegram data to train AI or ML models | No export, training or aggregation path exists. | repository review |
| 2.1 Own `api_id` | Use an own API ID, official API only | Credentials come from `local.properties` or environment variables and are never committed. Only the official TDLib JSON interface is used. | `docs/development/getting-started.md` |
| 2.2 Transparency | Tell users the app uses the Telegram API and is an unofficial part of the ecosystem | README and the onboarding privacy text state that the app connects directly to Telegram; the in-app text now names the official Telegram API and the unofficial status. | `README.md`, `onboarding_privacy_body` |
| 2.3 App title | The title must not contain "Telegram" unless prefixed with "Unofficial" | The product name is Telegravity and contains no Telegram trademark. | `README.md`, `app/src/main/res/values/strings.xml` |
| 2.4 Logo | Do not use the official Telegram logo | Original icon and TV banner; no Telegram artwork is bundled. | `app/src/main/res/drawable*` |
| 3.1–3.2 Monetization | Ads or other monetization are allowed but must be disclosed | The app has no monetization. | `README.md` |
| 3.3 Sponsored messages | A client that shows channel content must support official sponsored messages | **Gap.** Channel posts are displayed, but `sponsoredMessage` results are not requested or rendered. | `core/telegram` |
| 4 Breach | Telegram gives 10 days to fix reported issues before cutting API access | The maintainer contact is the private advisory channel in `SECURITY.md`. | `SECURITY.md` |

## Open risks and recommended actions

1. **Core-feature completeness (1.3).** A media-only client may be judged incomplete.
   Decide before a public beta whether to add message sending or to present the app
   explicitly as a companion viewer and accept the risk.
2. **Sponsored messages (3.3).** Integrate `messages.getSponsoredMessages` through the
   pinned TDLib revision or document why the channel-content path does not require it.
3. **Transparency (2.2).** Keep the README and the onboarding text in sync with the
   published store listing; both must name the Telegram API and the unofficial status.
4. **Breach response (4).** `SECURITY.md` and the repository security advisories are the
   recorded contact channel; keep them monitored so a takedown notice can be answered
   inside the 10-day window.

## Related reviews

- Dependency licenses: `THIRD_PARTY_NOTICES.md`.
- Credential strategy: `docs/development/getting-started.md`, `PLAN.md`.
