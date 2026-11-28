# Manual TV checklist

Run this checklist on the target device (Xiaomi TV Stick 4K) and record OS version, ABI,
RAM, network and build type. A phase gate is not met without recorded results.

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
- [ ] Play/Pause and media keys reach MediaSession once playback exists.
- [ ] Long labels in English and Russian do not clip at 720p/1080p/4K.
- [ ] Large system font setting keeps essential labels readable.

## Playback (Phases 2–3)

- [ ] Video starts and reports time to first frame.
- [ ] Seek forward/back 10 seconds and to arbitrary positions.
- [ ] MP4 with metadata at start and end; MKV if supported; large file.
- [ ] Slow network, network loss, recovery and retry.
- [ ] Resume prompt after app restart; progress persists on pause/exit.
- [ ] Audio/subtitle track selection if available.
- [ ] Protected-content media obeys restrictions and offers no export.
- [ ] Two-hour mixed browsing/playback soak: no OOM, ANR or native crash.

## Security and privacy

- [ ] No phone number, code, QR payload, session key or proxy secret in logcat at release
      verbosity.
- [ ] Backups and device transfer exclude app data.
- [ ] Logging out closes the session and removes local account data.
- [ ] Two accounts never show each other's chats, progress or favorites.
- [ ] Proxy modes connect/reconnect and display accurate errors.

## Record

| Date | Device / OS | ABI | Build | Result | Evidence |
|---|---|---|---|---|---|
| | | | | | |
