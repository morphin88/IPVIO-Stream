# T-556 Crash when rewinding right after a zap, and three small player faults (audit findings S6-05, S6-13, S6-15, S6-17)

## Goal
Rewind and fast-forward with "Rewind live TV" on never close the app, also in the first seconds of a channel.

## Cause
- **S6-05:** a jump was limited to the range from the oldest data to 1.5 s before the newest. While the buffer holds less than 1.5 s, the
  upper limit lies below the lower one and `coerceIn` throws. Keys, buttons and double tap call it on the main thread, so the app closes.
- **S6-13:** the loop that starts the next episode shortly before the end kept the "there is a next episode" of the moment the player opened.
- **S6-15:** the player may change a broken sound track three times. The counter was never reset, so it counted for all titles together.
- **S6-17:** error 4004 (format above the limits of the device) had no text of its own.

## Change
- S6-05: the upper limit is never below the oldest data. In a young buffer every jump goes to the live picture. The rule moved to
  `LiveSeekLogic` with a test; a filled buffer jumps as before.
- S6-13: the loop reads the current value (`rememberUpdatedState`, as `onEnded` does).
- S6-15: the counter starts again with each new title, next to the other sound track counters.
- S6-17: 4004 shows "This device cannot play this video format.", an existing text.

## Affected files
`LiveTimeshift.kt`, `PlayerScreen.kt`, `PlayerLogic.kt`, `LiveSeekLogic.kt` (new); tests `LiveSeekLogicTest` (new), `CoreLogicTest`,
`Media3ContractTest`. No stored data, no new texts, no layout.

## Left out
- **S6-12** (streams with playlist headers taken from the Home preview open twice): depends on the handover from the preview, not
  provable without a run.
- **S6-19** (the next episode of a portal opens its item address first, which fails): not as proposed. Without that load the episode before
  keeps playing until the portal answers, and the 5-second tick would save its position to the new episode. The player has to be stopped
  and emptied there instead; needs a run with a portal.
- `HelpLinkLogic.FORMAT_ERRORS` does not know 4004 yet, so the QR code opens the general page instead of "format". One word, another file.

## Acceptance criteria
Tests below pass; device steps of B-836.

## Risks
Very low. After a series of broken sound tracks each new title may again change the track up to three times.

## Test results
- `LiveSeekLogicTest` with the old rule: 2 of 3 tests failed with `IllegalArgumentException`, the crash of S6-05. All 3 pass with the fix.
- `testDebugUnitTest assembleDebug`: 3,909 tests, 0 failed, 2 skipped (before: 3,905); debug APK built.
- behaviour-check 1845 markers, 0 missing; protected-check no change; ui-check 0 over baseline; focus-check 0; untranslated-check 0;
  english-check 0.
- Not proven: any device or emulator. S6-13 and S6-15 are read in the code only, no test covers them.

## Status
Done in code, waiting for device test.

## Texts for the shared files

### CHANGELOG.md
- Live TV (T-556, B-836, protected area): with "Rewind live TV" on, rewinding or fast-forwarding in the first seconds after switching the channel closed the app. It now goes to the live picture. Not device tested.
- Player (T-556): the automatic start of the next episode no longer uses the state from the moment the player was opened, the limit for replacing a broken sound track counts per title, and a video above the limits of the device says so. Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-836 Rewind and fast-forward right after a zap (T-556)

- Expected: with "Rewind live TV" on (or while the channel is recorded), rewind and fast-forward by key, button or double tap work from the first moment of a channel. While the buffer holds less than 1.5 s, a jump goes to the live picture; the app stays open. With more data a jump goes by the chosen step, not before the oldest data and not beyond 1.5 s before the newest.
- Expected (episodes): the next episode also starts by itself when the server never reports the end, for every episode watched in one go; the last episode plays to its end. A broken sound track is replaced up to three times per title.
- Marker: `val target = LiveSeekLogic.target(posMs(player), deltaMs, t.oldestMs(), now)` in `app/src/main/java/com/ipvio/stream/LiveTimeshift.kt`
- Marker: `coerceIn(oldestMs, maxOf(oldestMs, nowMs - LIVE_GAP_MS))` in `app/src/main/java/com/ipvio/stream/LiveSeekLogic.kt`
- Marker: `val nextNow by rememberUpdatedState(hasNext)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `audioFixTries = 0; audioFallbacks = 0;` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps: 1. "Rewind live TV" on, zap and press rewind at once, several times, also on a channel that starts slowly: the app stays open and shows the live picture. 2. Same with fast-forward. 3. Wait 30 s, rewind: the picture goes back by the step. 4. Start the second-last episode, let the last one start by itself: it plays to its end.
- Status: rule tested on the JVM (`LiveSeekLogicTest`); the points for episodes checked by reading the code; **not device tested**.

### docs/TESTING.md
| T436 | Jump in a live buffer that has just started (T-556): `LiveSeekLogicTest` (empty buffer, late first data, filled buffer); text for error 4004: `CoreLogicTest`, `Media3ContractTest`. Device steps: B-836 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no page describes the old behaviour, no new message.

### docs/tasks/WORK_STATE.md
- T-556 crash when rewinding right after a zap (B-836, TESTING T436): done in code. Open: device test; S6-12, S6-19 and 4004 in `HelpLinkLogic`.
