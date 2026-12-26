# T-557 Second picture and multi view: background and ended streams

Findings S6-01 and S6-08 (`docs/audit/stage-6-player-core.md`). Protected area: player.

## Goal
Home, standby or another app pauses the second picture and the tiles of the multi view like the main player. A stream that the server
ends is opened again instead of standing still.

## Cause
- `SecondStream` (`DualView.kt`) had no lifecycle observer. Only the main player pauses in the background, so the second picture and up to
  four tiles went on loading and playing, the one with sound also on the launcher.
- `STATE_ENDED` was not handled: the last picture stood still without a message.
- The one automatic retry was counted for the whole life of the picture. The second fault of a long evening ended in the message, and a
  channel chosen after a retry had no try left and started 1.5 s later.

## Change
- New `SecondStreamLogic.kt` (`SecondStreamState`, no Android): what to do in the background and on the return, and how often a broken
  stream is opened again.
- `DualView.kt` follows it. Background as in the main player (T-157, B-147): pause at `ON_PAUSE`, decoder and connection released 8 s after
  `ON_STOP`, on a return before that it plays on at the live picture. After a release the stream is opened anew: a portal address is
  fetched again and the tiles start one after the other, as when the multi view opens.
- While the app is in the background nothing is opened (a start or a retry that was already waiting); the return does it.
- Ended by the server: opened again after 1.5 s, at most twice in a row. Error: one more try, as before. After a minute of clean playback
  (`LiveRecoverLogic.STABLE_MS`), for another channel and after a release the counting starts again. Then the known message, with an
  existing hint text.
- An opening that was replaced while the portal still answered no longer shows the message over the new stream.
- `MultiView.kt` needs no change, its tiles are `SecondStream`.

Decision: two reopenings after an end, not 30 like the main player. With one connection per login the two pictures could end each other's
stream, and every try would interrupt the main picture.

System picture-in-picture, casting and background audio do not exist in the app (manifest and code searched).

## Affected files
`DualView.kt`, `SecondStreamLogic.kt` (new), `SecondStreamLogicTest.kt` (new).

## Acceptance criteria
Steps of B-837 pass.

## Risks
- A system window that only pauses the app (permission question, assistant) now pauses these pictures too, as it does the main player. On
  Android 7 to 9 this also holds for split screen with another app in use.
- A login with one connection: after an end the second picture tries up to two times more and can interrupt the main picture each time.
  Before, it stood still after the first end.
- After more than 8 s in the background a picture that already showed the message is tried once more, like a new start.

## Test results
- `SecondStreamLogicTest` (13 tests) was first run against a copy of today's rules: 9 failed. With the change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,813 tests (13 new), 0 failed, 2 skipped; debug build ok.
- The real `SecondStream` on Robolectric with a local server that counts connections (throwaway tests with `docs/redesign/tools/shots.sh`,
  not in the repository):

  | | Before | After |
  |---|---|---|
  | Open connections after 12 s in the background | 1 | 0 |
  | Back after that | the old one | 1, newly opened |
  | Back after 3 s | the same connection | the same connection |
  | A server that ends every stream (half a second of sound) | not run | opened 3 times in all, then the message |

- Picture of the multi view (two tiles, no stream) before and after: identical, pixel by pixel.
- behaviour-check (1,815 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check clean. english-check: nothing in
  the changed files.
- Not run: device, real channels and decoders, sound, a Stalker portal, four tiles at once. Pausing at once is not measured: in the
  Robolectric runs only the connections were counted.

## Texts for the shared files

### CHANGELOG.md
- Multi view and second picture (T-557, B-837, protected area): after the Home key or in standby they went on playing, with sound and with one connection per picture. They now pause at once like the main picture, free their connections after 8 seconds and start again when you come back. A picture whose stream the server ends is opened again by itself instead of standing still, and single hiccups over a long evening no longer add up to "Extra picture can’t be played". Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-837 Multi view and second picture pause in the background and come back after an ended stream (T-557)

- Expected: Home key, standby or another app: the second picture and all tiles of the multi view stop picture and sound at once; after 8 seconds in the background their decoders and connections are released. Back in the app: before that they play on at the live picture, after that they open again, the tiles one after the other. Nothing opens while the app is in the background. When the server ends the stream it is opened again after 1.5 s, at most twice in a row; an error is tried once more; then the message with a hint shows. After a minute of clean playback, for another channel and after a release the counting starts again.
- Marker: `state.onStop(); relH.postDelayed(releaseRun, BackgroundReleaseLogic.DELAY_MS)` in `app/src/main/java/com/ipvio/stream/DualView.kt`
- Marker: `if (!state.mayOpen()) return@LaunchedEffect` in `app/src/main/java/com/ipvio/stream/DualView.kt`
- Marker: `if (state.onFault(ended = true, SystemClock.elapsedRealtime())) openTick++` in `app/src/main/java/com/ipvio/stream/DualView.kt`
- Marker: `return if (ended) ++ends <= MAX_ENDS else ++errors <= MAX_ERRORS` in `app/src/main/java/com/ipvio/stream/SecondStreamLogic.kt`
- Test steps (**not device tested**, Fire TV first): 1. Live TV > Multi view, two channels, one with sound: press Home: the sound ends at once. Open the app again: it shows the home screen, as before. 2. Live channel with a second picture that has the sound: press Home: silent at once. Back within 5 s: both pictures go on. Home again, wait 20 s, back: both start again. 3. The same with a Stalker channel as second picture. 4. Phone or tablet: multi view with four tiles, switch to another app for 20 s with the app switcher, then back. 5. Provider with one connection: open a second picture: after a few seconds it shows its message and the main picture plays on without further breaks. 6. Second picture for an hour or more: it does not stand still.

### docs/TESTING.md
| T437 | Second picture and multi view in the background and after an ended stream (T-557): `SecondStreamLogicTest` (release after the delay, quick return, nothing opens in the background, tries in a row, a clean minute, one-connection login does not loop, another channel). Real decoders and providers: device only, steps in B-837 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-557 (B-837, TESTING T437): second picture and multi view pause and release in the background like the main player and open again after an ended stream, with few tries. Open: device steps of B-837.

## Status
Done in code, not device tested.
