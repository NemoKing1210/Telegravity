# Manual TV checklist

Run this checklist on the target device (Xiaomi TV Stick 4K). Record OS version, ABI, RAM,
network and build type outside the repository — for example in the PR description or
maintainer records. A phase gate is not met without recorded results, but device logs,
screenshots and result tables must not be committed.

> **Focus on an emulator.** Compose `Modifier.clickable` nodes take focus only when the
> window is out of touch mode. A phone AVD starts in touch mode, so D-pad input first has to
> be delivered as a real key event (`adb shell input keyevent 20`, or
> `Instrumentation.sendKeyDownUpSync` in a test) before a focus ring appears. This is a test
> harness artifact, not a TV behaviour: a TV is never in touch mode.

## Launch

- [ ] App appears on the TV home screen with the Telegravity banner and original icon.
- [ ] Cold launch reaches the Home shell without a native crash.
- [ ] Launch after reboot and after process death.
- [ ] Suspend/resume via the TV home button preserves the current destination.
- [ ] Missing native TDLib produces a readable state, not a crash.

## Remote navigation

- [ ] Move from the content's leading edge to the selected rail item. Move back toward
      content and verify focus returns to the same control. Repeat with RTL layout direction.
- [ ] Open a Settings category and press Back. Focus returns to its category in both narrow
      and wide layouts. In Connection, the first Back from the proxy editor returns to its summary.
- [ ] Open a result in conversation search and press Back. Focus returns to the same result.
      The next Back returns to the search launcher. Editing a global search query keeps focus in the field.
- [ ] D-pad Up/Down moves predictably through the rail and content.
- [ ] Focus ring is always visible and distinct from selection.
- [ ] Centre/Enter activates focused items.
- [ ] Back from a detail screen returns to the previous screen and restores focus/scroll.
- [ ] Back from a top-level destination exits or returns Home as designed.
- [ ] No focus traps or lost focus after async list changes.
- [ ] Play/Pause and media keys reach the MediaSession and control playback.
- [ ] The welcome screen opens with focus on Sign in with QR, and phone sign-in and proxy setup
      stay reachable while a QR code is waiting for confirmation.
- [ ] Player controls retreat after a few seconds of uninterrupted playback, any remote press
      brings them back with focus on play/pause, and Back still leaves the player.
- [ ] Left/Right moves between transport and secondary actions on one bottom row. On a
      narrow layout or at large text scale, Playback options exposes available tools.
- [ ] Selecting an audio, subtitle, speed or aspect choice returns focus to its launcher.
      Back closes a panel before leaving the player.
- [ ] Up from transport reaches the timeline when seeking is available and the title-bar Back
      action otherwise. Time labels report elapsed and remaining for known duration.
- [ ] Left/Right on the timeline adjusts the target, OK commits it, and Back cancels an
      uncommitted target instead of leaving the player. Media without a known duration shows no
      seek target.
- [ ] After OK the timeline follows playback again (no frozen time label) and the overlay resumes
      hiding on its own.
- [ ] The visible Back control on the player and on a conversation does exactly what remote Back
      does: a pending seek, an open panel, open message details or open search close first.
- [ ] Speed options 0.5×–2× and frame modes fit/fill/zoom apply without losing audio sync.
- [ ] A saved position asks "Resume from …" or "Start over"; both start playback and the
      progress is recorded either way.
- [ ] Library tabs switch between Favorites and History with focus on the active tab, and each
      empty tab offers its own destination (Browse chats, Open Home).
- [ ] Open a channel on Home with the D-pad and return with Back. Focus returns to the
      channel even when recent media from that chat now appears above it.
- [ ] Select a Library filter with the D-pad. Focus stays on the filter, and Back from a
      filtered entry restores the same tile. Load the final page of favorites and verify
      focus goes back to the selected filter.
- [ ] Search focuses the query field on open, explains a one-character query, and never leaves a
      previous result selectable while a new query is pending.
- [ ] Opening message details lands focus inside them, a long message scrolls with Up/Down, and
      Up at the top returns to the details controls instead of trapping focus.
- [ ] Back from a conversation opened through Search returns to that result row, not the query
      field, and Library returns to the tile that was open.
- [ ] Settings opens on Accounts, Up/Down only moves focus between categories, OK enters the
      detail, and Back leaves a compact detail before the screen.
- [ ] Long labels in English and Russian do not clip at 720p/1080p/4K.
- [ ] Large system font setting keeps essential labels readable.
- [ ] TalkBack announces every card and control with a meaningful label.
- [ ] With TalkBack, focus the seek bar. Check that it announces elapsed and remaining time
      and that changing its value moves playback. Check that a non-seekable stream offers
      no seek action.
- [ ] RTL layout direction keeps the rail, titles and cards on screen.
- [ ] English and Russian plurals read correctly for 1, 2 and 5 items.

## Language

- [ ] Selecting a language on the welcome screen re-renders every visible string without a
      restart, and the choice survives a cold start.
- [ ] The same switch from Settings applies to the shell, conversation, player and every
      confirmation dialog.
- [ ] Language names stay in their own language in both builds.
- [ ] TalkBack announces which language is selected, not only its name.

## Appearance

- [ ] Use the D-pad to select each theme, accent and scale. Confirm the settings and the
      rest of the app update immediately, and the focused choice stays reachable at 120%.
- [ ] At 960 dp wide, open Appearance, press Back, and press Right to return to the
      detail pane. Select 120% with OK and check that focus stays on it when the screen
      switches to a single pane. Reset the appearance and check that focus stays on Reset
      when the screen returns to two panes.
- [ ] Disable focus animation. Moving focus leaves the ring visible without scaling the card.
- [ ] Restart the app and confirm the choices persist. Select Reset appearance and verify
      the original theme, accent, scale and focus animation return.

## Playback (Phases 2–3)

- [ ] In a mixed conversation, open Media and confirm photos and videos show available
      previews. Open Photos with the D-pad and confirm the grid only shows images.
- [ ] Open a photo in full screen, then press Back. Focus returns to the same photo tile.
- [ ] With two photos loaded, use Left and Right in the viewer. The position and image
      change together, the ends stop in place, and Back returns to the original tile.
- [ ] With unavailable, protected or spoiler previews, confirm the media tile retains
      its size, shows a type icon and can still be reached with the D-pad.

- [ ] Video starts and reports time to first frame.
- [ ] Seek forward/back 10 seconds and to arbitrary positions.
- [ ] MP4 with metadata at start and end; MKV if supported; large file.
- [ ] Slow network, network loss, recovery and retry.
- [ ] Back/seek while a read is waiting cancels the old source without a crash.
- [ ] Resume prompt after app restart; progress persists on pause/exit.
- [ ] Resume playback off opens media at the beginning while progress is still recorded.
- [ ] Audio/subtitle track selection if available.
- [ ] Protected-content media obeys restrictions and offers no export.
- [ ] Two-hour mixed browsing/playback soak: no OOM, ANR or native crash.

## Security and privacy

- [ ] No phone number, code, QR payload, session key or proxy secret in logcat at release
      verbosity.
- [ ] Backups and device transfer exclude app data.
- [ ] Logging out closes the session and removes local account data.
- [ ] Two accounts never show each other's chats, progress or favorites.
- [ ] Opening a chat clears its unread badge; opening a photo, a search result or a message
      detail alone never marks messages read.
- [ ] Cache limit choices apply without a crash and trimmed media can be downloaded again.
- [ ] Archived chats are absent from the main list and appear in Archive or in Telegram folders
      that include them.
- [ ] Telegram folders appear in account order. Use the D-pad to select a folder, filter by
      Channels or Unread, open a row and return to it with Back.
- [ ] Find a chat by its title inside the selected folder. Close search with Back and verify the
      full folder is visible again. On a long list, verify Load more remains available when the
      first pages have no matches.
- [ ] In a channel's Media tab, switch between All media, Video, Audio and Files with the D-pad.
      Open a result and press Back to restore its filter and focus. Verify loading older
      messages can populate a filter that was initially empty.
- [ ] Accounts section: OK on another slot switches to it, adding a slot opens sign-in, removal
      asks for confirmation, and the last account cannot be removed.
- [ ] Proxy modes connect/reconnect and display accurate errors.
- [ ] Changing the proxy in Settings applies to the current session and reports the tested
      latency.
- [ ] Release APK signature matches the published fingerprint (`apksigner verify`).

## Record

Record results outside the repository (for example in the PR description or maintainer
records). Do not commit device logs, screenshots or result tables.
