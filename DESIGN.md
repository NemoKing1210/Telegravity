# Telegravity Design

This specification defines the target interface for Telegravity on Android TV and Google TV.
It covers screen composition, visual roles, D-pad behavior and acceptance criteria for new
screens and redesigns. Screenshots of the current application show implementation progress.
[PLAN.md](PLAN.md) remains authoritative for product scope, capabilities and release gates.

## 1. Direction

Telegravity is a media browser for the Telegram chats, groups and channels a person already
uses. From the couch, they should be able to identify where they are, find a chat or a media
item, play it and return to the same place with a four-way remote.

Telegram Desktop informs four choices in Telegravity. Keep navigation stable, separate list
rows with fine rules, mark a clear boundary between navigation and content, and give media
most of the viewer. Telegravity uses its own palette, iconography, branding and TV layouts.
[Telegram Desktop reference screenshots](https://github.com/telegramdesktop/tdesktop/blob/dev/lib/xdg/org.telegram.desktop.metainfo.xml)

Use Material 3 Expressive through tone, typography, shape and motion. Reserve the strongest
visual treatment for the current focus, an important state and the primary action. Use Compose
for TV interactions and semantics throughout the application.
[Material Design 3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3)
[Compose for TV](https://developer.android.com/training/tv/playback/compose)

| Decision | Application |
|---|---|
| Put content first | Give previews, chat titles and video more visual weight than the controls around them. |
| Separate by role | Use a softly shaded header, a list with separators, tonal selection and a clear focus ring. |
| Keep density predictable | Align the leading edges of headings and lists. Give comparable items the same height and information order. |
| Show choices when needed | Keep advanced playback, connection and account actions in contextual panels or dialogs. |
| Give each label a job | Keep titles, meaningful metadata, the next action and state feedback. Reuse an existing control when it already provides access to an action. |

## 2. Layout and density

Use three surfaces in the main shell. The navigation rail and the header panel meet the
edges of the shell inside system safe insets. Content has a small interior gutter. The
title and a subtle wash from the leading edge distinguish the header from the body.

```text
┌─────────────────┬──────────────────────────────────────────────────┐
│ Telegravity     │  Section title                  Relevant actions │
│                 ├──────────────────────────────────────────────────┤
│ ▸ Home          │  Section label ─────────────────────────────────  │
│   Chats         │  [ preview ]   [ preview ]   [ preview ]          │
│   Library       │  Title         Title         Title                │
│   Search        │                                                   │
│ ─────────────── │  Section label ─────────────────────────────────  │
│   Settings      │  ○  Channel title                          Unread │
└─────────────────┴──────────────────────────────────────────────────┘
```

| Element | Standard target |
|---|---|
| Rail | 112 dp on compact layouts and 128 dp from 760 dp effective shell width. One icon and one label per destination. |
| Header | 56 dp minimum for a single text line and one action row. Grow for larger text and wrapped controls. |
| Body | 12 dp horizontal gutter. Use 12–16 dp between the header and the first body group and 16–24 dp between major groups. |
| Rows | At least 48 dp for single-line rows and about 60 dp for rows with metadata. Allow essential text to increase height. |
| Grid | 12 dp gutter. At standard scale aim for roughly 158 dp minimum usable tile width between breakpoints. |
| Focus | At least 48 × 48 dp for every ordinary target. Reserve space to keep the 3 dp focus outline visible. |

Measure in effective dp inside the safe area after the interface scale is applied. Subtract
the rail and body gutters before calculating media columns. Start with
`floor((usable width + 12 dp) / (158 dp + 12 dp))` clamped to 1–6. This gives
three columns at a 640 dp shell and four at a 960 dp shell with the standard rail.
A window showing 4K output often has a different density, so derive columns from layout
constraints. Limit the browsing grid to 1440 dp of usable width and keep its leading edge
aligned with its section.

At large font scale, spacing and text wrap take precedence over column count. Start by
testing at 1.3× and allow a single column when the current constraints cannot hold readable
captions. Limit large single-column tiles to about 420 dp and keep full-width data rows at
the width of the list. At a narrow width, let tab and filter strips scroll horizontally or
wrap as a group when the focus order remains predictable. Keep the main viewport free from
multiple nested vertical scroll areas.

Root surfaces may reach the safe bounds. Position critical icons, labels, focus rings and
playback controls within the tested visible area on devices with overscan. Record effective
width and density during review along with output resolution.
[Design for TV](https://developer.android.com/design/ui/tv/guides/foundations/design-for-tv)
[Build adaptive apps for TV](https://developer.android.com/develop/adaptive-apps/guides/tv/build-adaptive-apps-for-tv)

## 3. Visual system

### Color and hierarchy

The default palette is cool charcoal with an ice-blue accent. These are target design values.
Map existing theme and accent preferences to the same semantic roles, and verify each theme
against the contrast checks in [Section 8](#8-accessibility-and-localization).

| Role | Default | Use |
|---|---|---|
| Canvas | `#141B24` | Main content and space between groups |
| Navigation and header | `#1A2530` | Rail, header, and the surface beneath integrated lists |
| Raised surface | `#22313E` | Menus, dialogs, focused rows and missing-artwork previews |
| Selected container | `#234052` | Active route, tab or option |
| Divider | `#30404E` | Boundaries between panes and between data rows |
| Primary text | `#F2F4FA` | Titles, labels and essential controls |
| Secondary text | `#A6ACBF` | Metadata and supporting copy |
| Accent | `#85CBF0` | Active marker, progress, selected icon and primary action |
| Focus outline | `#DAF1FF` | D-pad focus on both selected and unselected items |
| Error / warning | `#FF8A80` / `#FFC46B` | Status with a label or icon that carries its meaning |

Apply flat fills to structural surfaces. Give each list a shared canvas and use dividers
where items need separation. Use a raised fill for a panel or an interactive state. Use
accent fills for the active selection and the primary action in its immediate group. Let
artwork supply most of the color in browsing views. Keep gradients local to player
legibility, such as a fade behind controls over bright video.

### Type, icons and spacing

Use the platform sans-serif family for consistent English and Cyrillic metrics. Keep type
in `sp` and spacing in `dp`. Use tabular numerals for playback time and durations when
available in the typeface.

| Role | Default size / line height | Use |
|---|---|---|
| Page title | 22 / 28 sp, semibold | Rail destination and compact top bar |
| Section title | 18–20 / 24–26 sp, semibold | Media shelves and related settings |
| Item title | 16–18 / 22–24 sp, medium | Chat title, media title and setting label |
| Body | 16 / 22 sp | Messages, instructions and state descriptions |
| Action label | 14 / 18 sp, medium | Tabs, filters and buttons |
| Metadata | 13–14 / 18 sp | Duration, date, progress and attribution |

Use spacing steps of 4, 8, 12, 16, 24 and 32 dp. Use square edges where the rail and header
meet the shell. Use the shared 8 dp shape for compact controls and inset artwork, 16 dp for
cards and standard actions, and 20 dp for dialogs, choice sheets and viewer overlays.
Use fully rounded shapes for badges, round avatars and the primary play or pause action.

Use one coherent vector icon family, approximately 18–22 dp for small controls and 24 dp
for media controls. Pair icons with labels for destinations, tabs and uncommon commands.
An icon-only control has an accessible name and shows a short visible label on focus if
its meaning is ambiguous. Use contextual values such as `1.25×` for speed. Mirror directional
icons that express Back or Next in RTL. Keep timeline time direction consistent.

### Interaction states

| State | Visual | Behavior |
|---|---|---|
| Resting | Flat or transparent surface with readable label | Holds its geometry. |
| Selected | Accent marker, underline or icon with at least 3:1 contrast. Optional tonal fill beneath it. | Identifies the current route, filter or setting even when focus moves away. |
| Focused | 3 dp outline and optional restrained tonal lift | Available on top of selection. Show immediately on a D-pad move. |
| Pressed | Brief tonal change inside the outline | Confirm activation immediately. |
| Disabled | Muted label and icon | Expose disabled semantics. Keep a reason nearby when it explains an unavailable action. |
| Busy | Progress or a short status in the affected region | Keep existing content and focus where possible. Prevent duplicate submissions. |

Use 100–150 ms for nonessential state transitions and cap card focus scale at about 1.015×.
The outline is immediate. Respect the system animation setting and Telegravity's interface
animation preference. Preserve contrast and geometry with animation off.

Fade between routes and animate placement, insertion and removal in collections with stable
item keys. Slide the rail toward the leading edge for a full-window route and back on return.
Give the destination its final width immediately and remove the exiting rail from focus
navigation while it slides away.
[Android TV focus system](https://developer.android.com/design/ui/tv/guides/styles/focus-system)

## 4. Components

| Component | Contract |
|---|---|
| Rail item | Leading icon and text on a softly shaded rail. Mark the current route with a short rounded bar and keep one focus target per item. Anchor Settings to the bottom and allow scrolling when needed. |
| Page header | Title and a rimmed tonal icon plate at the leading edge, rounded outlined actions and a subtle lower divider. Put actions below the title when width or font size calls for it. Add a secondary line only when it identifies a chat, file or state. |
| Navigation tab | Label and optional icon on a shared inset strip. A short underline marks the active tab while the focus outline follows the remote. OK switches the region. |
| Filter | Rounded outline and quiet fill while inactive, accent tone when applied. Keep the control width stable when selected. |
| Switch | Label and a trailing thumb that changes position and tone. Expose the checked state and make the whole control one target. OK changes the value and keeps focus. |
| Data row | Leading icon or initials, title, optional metadata, trailing status. The whole row is one target. Align dividers and trailing content across the list. |
| Chat card | Rounded tonal surface with an avatar at the leading edge and one focus target. Allow two title lines and put unread status in a trailing pill. Separate cards with a small gap. |
| Pagination | Outlined action with a leading icon, status during loading and retry feedback where available. Keep the focus target stable while the request runs. |
| Media tile | Preview over a bounded caption with stable geometry. Use 16:9 for general media and 4:3 for the dedicated photo grid. Use the same frame throughout a section. |
| Primary action | Filled or emphasized within its group. Text names the verb. Use a secondary flat or outlined action for the next most useful choice. |
| Dialog | Title, short consequence, explicit choices. Initial focus goes to the safer action when confirmation can delete data or sign out. |
| Status pane | Short status, a useful explanation when needed and a relevant action. Keep it in the affected region. |

For media tiles, reserve the same caption height for all comparable items in a row. At
standard scale, use one line for the title and one line for optional metadata. Allow a second
title line at large text settings, reserving it for each comparable tile. Prioritize progress
or duration over secondary metadata when space is limited. Use a type icon in the same frame
for missing, restricted or hidden previews. The full title belongs in the details or viewer.
Inset the artwork inside the focus outline so a bright frame cannot wash out the outline.
Place viewing progress immediately below the artwork on a solid track and reserve the same
space on neighboring tiles. Keep the title and supporting line on the browsing canvas at rest.

## 5. Screen composition

### Home

Put **Continue Watching** first when there is progress, then recent media, then selected
channels. Use stable ordering and compact headings. Give resume cards visible progress and
keep channel cards in aligned rows. Omit empty sections. When the entire
page is empty, explain how to get started and offer Browse chats as the primary action.

In a multi-column layout, give the first media item a full-width card with the title and
action on the leading side and a 16:9 preview on the trailing side. The entire card is one
focus target. Show the existing progress and position when the item can be resumed. Use the
standard media tile in a single-column layout and keep the same item key at either width.

### Chats and Conversation

Place the chat title and search in the header. Present account-provided folders in account
order. Put chat-type and unread filters below the folder strip, and keep the result list
directly below. Show Archive as an explicit destination. Align avatar, title, metadata and
trailing unread count across the cards. Put pagination after the final card in the same column.
Down from a filter enters results before reaching pagination.
When the active filters yield no results, show a reset action in the empty panel. Keep the
selected folder or Archive, and return focus to that selection or the default filter.
Use the shared search bar for both chat search fields, with the trailing action separate.

In the first redesign pass, open the selected chat as a full-width typed detail route.
Back restores the previous folder, scroll position and row focus. The later wide layout
can retain the chat list beside the open conversation. Use it when the list can keep
260–320 dp and the conversation at least 560 dp after subtracting the rail and divider.
Keep the selected row in view and move focus into the conversation on OK. The first Back
from the conversation moves focus to the selected row. The next Back closes the conversation
and leaves the list active. The route and account identity stay explicit.

Conversation has a compact header with Back, chat title and search. Put Messages, Media and
Photos on one tab strip. Messages use a text-led timeline with sender and time secondary.
Media opens a grid or a compact type list. In the grid, show viewing progress below a video
preview and put a Watched badge on completed previews. Keep the tile size and focus target
stable as progress updates. Photos keeps a consistent grid and starts the photo viewer at
the selected item. A long message gets its own scrollable detail. Closing message
details or search restores the originating control, row or result.

### Library and Search

Library starts with Favorites and History. Offer appropriate media filters for the active tab
and put playback progress and remaining time on history items. Give completed items a Watched
badge on the preview. Offer recent, incomplete-first and least-time-left orders in the shared
bottom selector. Keep the active tab and filter visible. Restore
the originating tile and scroll position on return from a viewer. An empty tab offers the
next relevant destination.

Global Search starts with the query field focused. Keep the editable query visible, give
Clear its own focus target, and show results as chat cards below a compact results heading.
Rank exact and prefix matches before title fragments and matches across several query words.
Distinguish the idle hint, short query, loading, no results and a
failed request. Reset the result selection when a new query supersedes it and preserve the
originating result when returning from an opened chat. Use the Android TV IME for text input.

### Onboarding and authentication

Use one task per screen with a short welcome and privacy explanation. Prefer QR sign-in and
keep phone sign-in, language and proxy settings accessible with the remote. Give the QR code
a stable high-contrast frame with its quiet zone fully visible. Keep waiting and expired
states legible and explain the next available action. For phone, code and password, focus
the field first and explain why input is required before requesting it.
Keep the welcome actions in one column, with the primary QR action first. Place the
privacy summary beside them when the content pane fits both and below the actions at
narrower widths. On the QR screen, keep the status immediately below the code frame.

### Settings and accounts

Use one section title, a compact category list and one detail region. Use a split view when
the detail can keep at least 480 dp and all category labels fit. At narrower widths, open a
category on its own page. Keep category selection visible while focus is in the detail.
Use a shared tonal surface for the category list and a leading accent marker on the
active row. Represent themes as TV layout thumbnails using their actual color tokens.
Keep the detail heading and compact Back control above the scrollable choices.
Use bottom-aligned single-choice panels for language, theme, accent, interface scale and
focus animation. The opening row shows the applied value. On open focus the applied
option, confirm with OK, and return focus to the row after confirmation or Back.
Keep options scrollable and use a short upward transition when animations are enabled.
Changing appearance updates the screen immediately and preserves the focused logical option
when layout or density changes. Keep destructive account and cache actions apart from
ordinary preferences and confirm their scope explicitly.

## 6. Player and photo viewer

Give video the most screen space. Use a full-screen viewport with a dark matte as needed.
Show the media title and Back in a slim top band. Put the timeline and transport at the
bottom. Keep the middle clear during ordinary playback. Give the transport and photo
toolbar a dark rounded backing with a fine outline so the controls stay readable over
bright media. Use the same backing on choice panels, with a gap between the layers.
Use a filled play or pause control and a visible position marker on the timeline.

```text
┌─────────────────────────────────────────────────────────────────────┐
│  Back    Media title                                                │
│                                                                     │
│                             Video                                   │
│                                                                     │
│                                      ┌ Additional choices ─────┐   │
│                                      │       shown on demand    │   │
│  ━━━━━━━━━━━●────────────────────────┴──────────────────────────┴─  │
│  01:42  ·  −22:28                                                   │
│  −10 s   Play/Pause   +10 s                  Favorite  CC  1×  Fit  │
└─────────────────────────────────────────────────────────────────────┘
```

At 640 × 360 dp and standard text scale, target a top band up to 64 dp and a bottom
overlay up to 120 dp with choice panels closed. The transport row contains rewind,
play/pause and forward as one group. Put available secondary controls on the same baseline
at the trailing edge, with compact icons or current values. Track, speed and aspect
launchers open a separate panel above the controls. Open one choice panel at a time.
Apply a choice, including an audio or subtitle selection, close the panel and return
focus to its launcher. Long track lists scroll within the panel, with the transport
remaining reachable. If large text or a narrow viewport prevents the row from fitting,
keep the timeline and transport in place. Put secondary tools under one labeled options
launcher at the trailing edge. In this layout, applying a choice or pressing Back from
the outer panel restores focus to that launcher.

For video, put the check action with the secondary player tools. Keep focus on the
action when it records completion and show a Watched indicator in the title band.

| Situation | D-pad or playback behavior |
|---|---|
| Controls first shown | Focus Play/Pause when available. Put Back first for non-playable content and the retry action first for a retryable failure. |
| Controls hidden | A directional press reveals controls and restores Play/Pause focus. Hardware playback commands still reach the media session. |
| Transport row | Left/Right moves within the row and between groups. Up reaches the timeline if available, or Back in the title band if it is unavailable. |
| Timeline focused | Left/Right changes the pending target in 10-second steps. OK commits. Up reaches Back in the title band and Down returns to transport. Leaving the timeline clears an uncommitted target. Back cancels it and returns focus to transport. |
| Time display | Show elapsed and remaining time for known duration using a localized format that identifies remaining time. For unknown duration, show elapsed time alone when meaningful. |
| Timeline unavailable | Omit the seek interaction for unknown duration or non-seekable streams. |
| Additional panel | OK opens or applies. Back closes it and restores its launcher. |
| Auto-hide | After about four seconds without input during active playback, retract controls. Keep them visible during pause, buffering, focused timeline, pending seek or an open panel. |
| Resume prompt | Offer Resume from the saved time and Start over. Place the two actions in one clear group and focus Resume. |
| Error | Show a short explanation and Retry. Offer the supported download-and-play path when applicable. |

Follow the same layered Back behavior from the visible Back button and the remote. Close the
innermost state first, then leave the viewer and restore the originating tile or row.
Keep restricted media inside the supported playback surface and omit actions that would
save, export or share it against its access rules. [PLAN.md, sections 6–7](PLAN.md#6-media-playback-critical-technical-spike)

For photos, make left/right browse within the current gallery with consistent RTL behavior.
Show position when the collection size is known. A slim toolbar contains Back, the caption,
available navigation and Favorite. Preserve gallery position and photo focus on return.
OK on the image hides or reveals the count and toolbar. Arrow browsing continues while
the overlay is hidden. Down reveals the toolbar and moves focus to Back.
Use the same title and status treatment for audio and documents, with controls appropriate
to the media type.

## 7. App-wide remote behavior

- D-pad arrows move focus. OK applies a choice or opens a destination. Moving through
  navigation, folders or filters leaves the current selection in place until OK.
- Move toward the leading edge from the first reachable content target to the selected rail
  item. Moving back into content restores the last valid target. Mirror directions in RTL.
- Choose initial focus deliberately. Use the first available content action on Home, the
  active selector in lists or settings, and the query field in Search.
- Restore focus by stable item identity and scroll position. When a target disappears, use
  its nearest surviving neighbor, then the active filter or tab, then a visible page action.
- Back clears pending adjustments and closes dialogs, panels and search before leaving the
  route. Back from a main destination returns Home. Back from Home follows Android TV exit behavior.
- Keep focus on an available control while data loads. Disabled controls, dividers and
  decorative icons carry no D-pad stops. Users can reach every essential action without a
  touch screen, pointer, keyboard shortcut or long press.

[Navigation on TV](https://developer.android.com/design/ui/tv/guides/foundations/navigation-on-tv)

## 8. Accessibility and localization

- Target at least 4.5:1 for ordinary text and 3:1 for meaningful non-text features and focus
  indicators. Test the default and alternate themes, especially focus over artwork and selected
  text on tinted backgrounds. Give captions and controls on video a readable backing surface.
- Expose heading semantics for page and section headings, the selected and disabled states
  of controls, button names for icon-only actions, and a label and current value for seek.
  Keep composite rows and tiles a single navigable item.
- Keep titles and action labels readable at 100%, 110% and 120% interface scale and at large
  system font sizes. Wrap or reflow primary actions where needed. Keep dialogs reachable
  when the TV keyboard opens.
- Maintain English and Russian resource parity with the same placeholder types. Use full
  localized sentences and plurals. Test long Cyrillic titles, RTL, mixed-direction text and
  1, 2 and 5 item counts.
- Always communicate state with a visible cue and accessible semantics. Preserve a clear
  focus ring when motion is disabled. Cap animated work and avoid full-screen blur on TV sticks.

## 9. Delivery and acceptance

Start with the shell, typography, focus, rows and header. Apply those shared rules to Home,
Chats, Conversation, Search, Library and Settings. Deliver the player and photo viewer as a
separate end-to-end pass with media and D-pad checks. Use the same rules for onboarding,
authentication and any new screen.

| Review evidence | What to check |
|---|---|
| 720p and 1080p demo walkthrough | Main rail and header meet inside safe bounds. Titles fit. Chats, gallery and player have a visible hierarchy and consistent geometry. |
| 4K output and large text | Scale follows effective dp. Focus rings stay visible. Important labels wrap or reflow. Implemented split views keep both panes usable. |
| D-pad-only flows | Rail to content and back, folder to filter to row, search result restoration, viewer exit, settings category and nested Back. |
| Playback and gallery | Open a clip, hide and reveal controls, seek, cancel a seek, select an option, open a photo and return to its original tile. |
| Content variations | Empty/loading/error, long and short titles, missing artwork, protected media, long track lists and pagination. |
| Device and accessibility | TalkBack, RTL, animation disabled, target-device overscan, focus feedback and playback performance. |

Use synthetic or consented media for all screenshots and tests. Store screenshots and test
evidence outside the repository. Add or update D-pad regression tests when behavior changes.
Run the relevant checks from [AGENTS.md](AGENTS.md#6-commands) and use the
[manual TV checklist](docs/testing/manual-tv-checklist.md) for target-device evidence. Assess
each redesigned screen alongside an adjacent one so a local change preserves app-wide
consistency. As part of the player rollout, align the manual checklist with the horizontal
transport and options row described here.

Visual tokens and reusable interaction components belong in `core:designsystem`. The app
shell owns rail, pane and route relationships. Features own screen composition and use
their existing state and action boundaries. Keep module dependencies within the
[architecture rules](docs/architecture/module-boundaries.md).
