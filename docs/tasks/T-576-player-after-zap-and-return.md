# T-576 Player: record the right channel, no jump back in the live buffer, long source list, rest after Home

Findings S7-06, S7-07, S7-10, S7-18 and S7-21 (`docs/audit/stage-7-player-screens.md`).

## Goal
"Record" never records the channel before under the new name, a short return to the app does not jump back in the live buffer, every source can be
seen and chosen, and the player does not wake the device up after the Home key. Look, texts and keys stay as they are.

## Findings, checked in the code
| ID | Holds? | Result |
|---|---|---|
| S7-06 "Record" takes the channel before while the portal is asked | yes | fixed |
| S7-07 a short return jumps back in the live buffer | yes. Read in the byte code of Media3 1.11.1: a stream that cannot be sought always goes to position 0, and that is the place where the buffer was opened last. Not provoked with a real stream | fixed |
| S7-10 sources beyond the height of the screen | yes, shown in a picture of the real menu: 7 of 14 sources visible, and no cursor in sight when source 12 plays | fixed |
| S7-18 "Open externally" hands over the internal portal entry | yes | fixed |
| S7-21 the timers go on after the Home key | yes | fixed for the three timers of the finding |

## Change
1. **Record (S7-06).** The player remembers for which channel its address was fetched (`resolvedFor`). Until the portal has answered for the new
   channel, and when it gives no address, the button starts nothing. Stopping a recording works as before. The button stays where it is.
2. **Return (S7-07).** With the live buffer, a viewer who was at the live picture (up to 15 s behind) returns to it. A viewer who has rewound or paused
   before goes on where they were. After a player error the live picture is opened, the place is lost then. A reconnect that the return has started, or a
   portal request, is not disturbed. The same jump back is gone when the network returns after an error; paused stays paused there.
3. **"Video quality" (S7-10).** Sources and picture tracks scroll together, on a TV and on touch. The menu opens with the current source in view.
4. **"Open externally" (S7-18).** Button and menu entry use one rule: the address of the portal, but never the one of the channel before.
5. **Timers (S7-21).** They stand still when the app is in the background and the player has been stopped there (8 s after Home, B-147), and go on at once
   at the return. Until then they run as before, so the distance to the live picture counts the same.

## Affected files
`PlayerScreen.kt`, `PlayerControls.kt` (a panel may scroll on a TV, `PChoiceRows`, `shownAtStart`). New: `PlayedAddressLogic.kt`, `LiveReturnLogic.kt`,
`BackgroundRest.kt` and their tests. No stored key, no text.

## Decisions
- **Rewound viewers stay where they are.** The finding proposed the live picture for everybody. That would take the place from somebody who watches ten
  minutes behind when a system window opens for a second. B-147 says that a return within 8 s changes nothing.
- **The menu entry "Open externally" changed as well.** With the expression it had, it could open the channel before during a zap.
- **"Record" says nothing while it waits.** A message would be a new text; the loading circle or the portal's message is on screen.

## Risks
- "Record" pressed in the first moment after a zap on a portal does nothing and has to be pressed again.
- The programme shown right after a long time in the background can be the old one until the new one has loaded; before, it was up to a minute old.

## Not done
- Other timers of the player go on in the background: the check for stalls (5 s), the clock on the picture (10 s) and the small still picture of a channel.
  They were not part of the finding.
- `LiveTimeshift.reconnect` switches playback on, also for a viewer who had paused before the Home key and returns after more than 8 s. Known from reading, as before
  this change.

## Test results
- `testDebugUnitTest`: 4,265 tests, 0 failed, 2 skipped, 14 of them new. `assembleDebug`: successful.
- Pictures of the real player (tools in `docs/redesign/tools`, not kept) on the code before and after. 14 sources: before, only 7 could be seen, and with
  source 12 playing no cursor was in sight. After, the menu opens on source 12, and the cursor stays visible down to source 13 and up to source 1.
  With three sources the menu is equal, pixel by pixel. The track list with the new rows and with the old ones is equal.
- `behaviour-check` 0 missing, `protected-check` no change, `ui-check` 0 over baseline, `focus-check` 0, `untranslated-check` 0, `english-check` 0.
- Not proven: S7-06, S7-07 and S7-18 with a real portal, stream or player; the tests cover the decisions, not the wiring in `PlayerScreen.kt`. The return within 8 s on
  a device. A menu with sources and picture tracks together, and on touch. Fewer wakeups were not measured.

## Status
Done in code, device test open.

## Texts for the shared files

### CHANGELOG.md
- Recording (T-576, B-856): with a portal, "Record" pressed right after changing the channel no longer records the channel before under the new name. Until the portal has answered, the button does nothing. Not device tested.
- Live TV (T-576, B-856): with "Rewind live TV" on, a short return to the app (Home key, a system window) no longer jumps back to where the buffer was opened: at the live picture it stays live, a rewound picture goes on where it was. Not device tested.
- Player (T-576, B-856): "Video quality" scrolls when a title has many sources; before, the last ones could not be seen. "Open externally" works for channels and titles of a portal from the button as well. Not device tested.
- Player (T-576, B-856): after the Home key the timers of the player stand still once the player has stopped. Not measured.

### docs/BEHAVIOUR-REGISTER.md
### B-856 Player: recording after a zap, return to the live buffer, long source list, rest in the background (T-576)

- Expected (record): "Record" records the channel on screen. While a portal is asked for the address of the new channel, or gave none, the button starts nothing; a running recording can be stopped at any time.
- Expected (return): with the live buffer, a return within 8 s goes to the live picture when the viewer was at most 15 s behind it; otherwise playback goes on at the same place. Without the buffer as before (live picture). After more than 8 s: B-147.
- Expected (network back after an error): the live buffer opens at the live picture; paused stays paused.
- Expected ("Video quality"): sources and picture tracks scroll together, the cursor starts on the current source and is always visible. Short lists look as before.
- Expected ("Open externally"): button and menu hand over the address the portal gave, never `stalker://` once it is known and never the one of the channel before.
- Expected (background): 8 s after the Home key, when the player is stopped, the timers for the position, the distance to the live picture and the programme stand still; at the return they go on at once.
- Marker: `else if (!PlayedAddressLogic.fits(cur.url, resolvedFor)) {}` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `resolvedUrl = playUrl; resolvedFor = askedFor` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `LiveReturnLogic.Step.LIVE -> LiveTimeshift.goLive(player)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `else if (!touch && scrollTv) Column(` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `suspend fun rest() = BackgroundRest.await { BackgroundRest.works(foreground, pState) }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**, Fire TV first): 1. Portal playlist, "Rewind live TV" on: open the controls, change the channel with Channel up and press "Record" at once, then again when the picture is there: the recording in Settings > Live TV shows and plays the new channel. 2. "Rewind live TV" on, watch a channel for 5 minutes, press Home, return after 3 s: the picture is live, not 5 minutes old. 3. Rewind 2 minutes, press Home, return after 3 s: it goes on 2 minutes behind. 4. Pause, Home, return after 3 s: still paused at the same picture. 5. A movie with more than eight sources, "Settings" > "Video quality": move down to the last source, the cursor stays visible; OK plays it. 6. Portal channel with the button "Open externally" switched on: VLC plays the channel. 7. Movie, Home, wait 30 s, return: position and timeline go on.
- Status: JVM tests for the decisions; **not device tested**.

### docs/TESTING.md
| T456 | Player after a zap and a return (T-576): `PlayedAddressLogicTest` (channel before does not fit, address for another player), `LiveReturnLogicTest` (live, rewound, after an error, during a reconnect, without the buffer), `BackgroundRestTest` (a timer runs until the player is stopped, stands still, goes on at the return). Device steps: B-856 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-576 player: recording after a zap, return to the live buffer, long source list, "Open externally", timers after Home (B-856, TESTING T456): done in code. Open: device test, first "Record" right after a zap on a portal.
