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

- [ ] D-pad Up/Down moves predictably through the rail and content.
- [ ] Focus ring is always visible and distinct from selection.
- [ ] Centre/Enter activates focused items.
- [ ] Back from a detail screen returns to the previous screen and restores focus/scroll.
- [ ] Back from a top-level destination exits or returns Home as designed.
- [ ] No focus traps or lost focus after async list changes.
- [ ] Play/Pause and media keys reach the MediaSession and control playback.
- [ ] Speed cycles 0.5×–2× and frame mode cycles fit/fill/zoom without losing audio sync.
- [ ] Player controls retreat after a few seconds of uninterrupted playback, any remote press
      brings them back with focus on play/pause, and Back still leaves the player.
- [ ] A saved position asks "Resume from …" or "Start over"; both start playback and the
      progress is recorded either way.
- [ ] Long labels in English and Russian do not clip at 720p/1080p/4K.
- [ ] Large system font setting keeps essential labels readable.
- [ ] TalkBack announces every card and control with a meaningful label.
- [ ] RTL layout direction keeps the rail, titles and cards on screen.
- [ ] English and Russian plurals read correctly for 1, 2 and 5 items.

## Language

- [ ] Selecting a language on the welcome screen re-renders every visible string without a
      restart, and the choice survives a cold start.
- [ ] The same switch from Settings applies to the shell, conversation, player and every
      confirmation dialog.
- [ ] Language names stay in their own language in both builds.
- [ ] TalkBack announces which language is selected, not only its name.

## Playback (Phases 2–3)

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
- [ ] Archived chats appear only in the Archive filter, and the main filters stay unaffected.
- [ ] Accounts section: OK on another slot switches to it, adding a slot opens sign-in, removal
      asks for confirmation, and the last account cannot be removed.
- [ ] Proxy modes connect/reconnect and display accurate errors.
- [ ] Changing the proxy in Settings applies to the current session and reports the tested
      latency.
- [ ] Release APK signature matches the published fingerprint (`apksigner verify`).

## Record

Record results outside the repository (for example in the PR description or maintainer
records). Do not commit device logs, screenshots or result tables.
