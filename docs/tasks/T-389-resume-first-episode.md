# T-389 – "Continue watching" cannot resume the first episode of a series after a fresh start

## Goal

After a fresh app start, resuming S1E1 (or the first episode of a combined season) of an Xtream series showed
"The episodes could not be loaded. Check your connection or account." and stayed on the series page. A series that was not
opened yet has one stand-in episode numbered S01E01 whose address is not a stream; `WatchStore.target` found it and
`start` rejected the address.

## Changes

- `MainActivity.kt`: one function `resume` for the three places that used `WatchStore.target` then `start` (home screen
  `onResume`, Boomer home `onResume`, "Resume last movie / series on start"). It loads the episodes first when
  `LazySeries.loaded` is false, then starts, unless another playback started or the user left the page meanwhile.
- `EpisodeLogic.kt`: `ResumeLogic.startAfterLoad` (that decision).
- `ResumeStartLogicTest.kt`.

## Not changed

- `WatchStore.target`, `LazySeries`, the player, stored data, UI strings.
- The colour key "Continue watching" action goes through `RemoteHub.playReq`, which reads the episodes without loading
  them. It has the same kind of gap and is left for its own task.

## Acceptance criteria

1. After a fresh start, all three paths play S1E1 at the saved position.
2. Other episodes still resume, also when loading the episodes fails.
3. Back during loading does not start playback.

## Risks

- Resuming a series that is not loaded yet now waits for one episode request before it plays (before, episodes other than
  the first started at once from the stored address). With an unreachable provider that wait lasts until the request fails.
- The series page loads the episodes at the same time, so the provider gets that request twice (seen on the emulator).

## Documentation

- `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-448, `docs/TESTING.md` T253, `docs/tasks/WORK_STATE.md`.

## Test results

- `testDebugUnitTest assembleDebug`: 2829 tests, 0 failures, 2 skipped; APK built (2026-12-20).
- `.claude/scripts/behaviour-check.sh`: 1261 markers, 0 missing.
- Emulator (Android TV 34, read-only instance, mock Xtream provider on the host), 2026-12-20, each after a force-stop:
  S1E1 resumed at the saved position from the "Continue watching" row, from the Boomer Mode home screen and with
  "Resume last movie / series on start"; Back during "Loading episodes …" started nothing; with a failing episode
  request S1E1 showed the series page error with "Try again" and S1E2 played from the stored address.
- On the current `dev` (2026-12-21): 3122 tests, 0 failures, 2 skipped. The emulator run above was on an older base.
- Android TV 11 device with a real Xtream provider, build without the fix, 2026-12-21: first episode of a series, force
  stop, resume from "Continue watching": the error message and the series page; the second try played.
- Same Android TV 11 device and provider, build with the fix, 2026-12-22: first episode of a series, force stop,
  resume from the in-app "Continue watching" row: it played on the first press, no error message.
- Not tested: combined seasons, Stalker portal, the Boomer Mode home and "Resume last movie / series on start" paths on a real device.
- Seen on the way, not part of this task: one start of the app crashed in `Xmltv.getLogoVersion` ("state that was
  created after the snapshot was taken"). Branch feat/285-watch-next (T-359) has a fix for it.

## Status

Done. Tested on the emulator and, for the "Continue watching" row, on a real Android TV 11 device.
