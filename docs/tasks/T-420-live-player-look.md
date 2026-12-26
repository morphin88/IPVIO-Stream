# T-420: Live TV player look and its own menu (feedback F13)

Status: implemented, checks run here, **not device tested**.

## Goal

`docs/redesign/FEEDBACK-1.md`, task F13, with the notes in `docs/redesign/PARALLEL.md`.

## Changes

- `PlayerControls.kt`: `PDiscButton`, the shared round key (black, fine edge, name below on focus). F12 uses it for films.
- `PlayerScreen.kt`: live only. Round keys at the left; `LiveInfoBlock` at the top left; smaller dimming at the bottom; messages
  and the loading circle moved so they do not cover the programme.
- `PlayerMenuLogic.live`: one level menu for a live channel. `PlayerPanels.kt`: the window "Audio" without subtitles.
- `PlayerButtonsLogic.kt`, `PlayerButtonPrefs.kt`: "Score overlay" off by default; new stored key `live2` in
  `ipvio_playerbtns`. The former key `live` is only read (without the score overlay) until a new choice is stored.
- `SettingsHub.kt`: search entry for "Player buttons (Live TV)".
- Playback, zapping, channel list, TV guide, time shift, recording, multi view and Back are unchanged.

## Decisions (no maintainer question, recommended option taken)

- The choice of keys and their order for Live TV already existed (T-062); it is kept, films have no such choice. So the new
  stored key holds the Live TV list: it lets "Score overlay" be off for everybody without losing the rest of an earlier choice.
- "Score overlay" follows only the chosen keys now (before: listed, but drawn only while an overlay was on or a game pinned).
- Live menu: playback speed only with time shift (or when not normal), seek step only with time shift or archive, video quality
  only with a choice. "Show end time" and "End time in the picture" are left to films: a channel has no end.
- Backup and reset needed no change: the whole file is in the backup, and the reset of the Live TV page removes both keys.
- No new text, so no `DictT420.kt`.

## Test results

- `testDebugUnitTest` (3303 tests, 0 failures, 2 skipped), `assembleDebug`, `behaviour-check` (0 missing), `ui-check`,
  `focus-check`, `untranslated-check`, `protected-check` against `origin/dev`: passed.
- Pictures (throwaway copy): bar over a white and a black picture, the three focus looks, menu, window "Audio", weak device,
  Arabic mirroring, phone in landscape, the settings section. Impeccable audit of the changed parts: no open finding.
- **Not run:** real playback, remote, touch, a stream with subtitles, several qualities, time shift or archive.
- Seen, not changed: in the mirrored layout the time span of the programme reads end first (as before this task).

## Device test steps

B-520 and B-521 in `docs/BEHAVIOUR-REGISTER.md`.
