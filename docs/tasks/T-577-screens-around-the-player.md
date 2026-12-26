# T-577 Screens around the player: archive panel, TV guide, channel list, recent channels, multi view

Findings S7-11, S7-22 to S7-26 (`docs/audit/stage-7-player-screens.md`), the refused focus requests in `PlayerGuide.kt` (stage 12) and the stale
programme in the channel list of the player (left over from T-568).

## Goal
No dead key in the guide, no cursor that jumps away after a removal, a programme that follows the time, fewer requests next to the running stream.
Look, texts and keys stay as they are.

## Findings, checked in the code
| Finding | Holds | Result |
|---|---|---|
| Refused focus counted as success, `PlayerGuide.kt` (4 places) | yes, dead keys reproduced | fixed |
| S7-11 archive panel asks for every channel passed | yes, reproduced: 34 requests for a held key over about 30 channels | fixed: 4 |
| Stale programme in the player's channel list (cause of S8-14) | yes, reproduced | fixed, for the rows and the info window |
| S7-22 day text of every show | yes | fixed: formatted once per day |
| S7-23 guide cleans the programme while composing | yes | fixed for a loaded programme; a cached one is still cleaned there, once per row |
| S7-24 cursor after a removal | yes. The cursor is not gone, it jumps to the first chip or to the pill "All" | fixed for long OK; one case open, see "Not done" |
| S7-25 multi view gives no reason to keep the screen on | yes | fixed |
| S7-26 report never says "always" | yes | fixed |
| S7-26 `Sources.clearIndex()` leaves `dbAlts` | the fact holds, the proposed change would do harm | not changed, see "Decisions" |

## Change
1. **Guide, Back and Left to the categories.** The answer of the request counts. When the chosen category is scrolled out of its column, the column
   scrolls to it and the request is repeated for up to 0.6 s. The guide closes only when there is no such category.
2. **Guide, Right on a channel.** When the running show is not in the grid at that moment, the normal focus search runs instead of a dead key.
3. **Archive panel.** A cached programme shows at once. For any channel but the playing one the request waits 150 ms and while Up or Down is held.
   The panel reports the held key like the other lists; the key itself is not used up. The shows are grouped by day once.
4. **Guide rows.** A cached programme is looked up and cleaned once per row, no longer at every recomposition. A loaded one is cleaned on
   `Dispatchers.Default`.
5. **Channel list of the player.** Rows use `liveShows` and one `LiveClock` from T-568. The info window holds the whole table of the channel, so at each
   tick it only looks for the running show; it asks again after the last show or for a new guide.
6. **Removal.** The cursor goes to the neighbour first (rule of T-227): recent channels to the next chip, else the one before, else to the keys below;
   last favorite to the row above, the only one to the pill "Favorites".
7. **Multi view** keeps the screen on while it is open. **Report**: "off", "only seamless", "always".

## Affected files
`PlayerArchive.kt`, `PlayerGuide.kt`, `PlayerLive.kt`, `MultiView.kt`, `PlaybackSummary.kt`; new `ArchiveDaysLogic.kt`, `PlayerListLogic.kt`; new tests
`ArchiveDaysLogicTest.kt`, `PlayerListLogicTest.kt`, `PlaybackReportTextTest.kt`. `Playback.kt` is **not** changed, so pull request 508 is not affected in it.

## Decisions
- **`dbAlts` stays.** In the database mode it holds the sources of the open detail page for Play, which runs on the main thread and must not read the
  database (`MainActivity.kt:788`). The Home key trims the memory; with the list cleared, Play after the return would find only the sources in the
  in-memory window. At most about 100 short lists stay.
- **A cached guide row is still cleaned while composing.** In the background the row would show "loading" for a moment.
- **No pause for the playing channel** in the archive panel, so opening it is not slower.

## Risks
- When a show ends, up to a page of rows in the channel list asks the provider at once, as in Live TV (T-568); at most 6 requests at a time.
- The multi view keeps the screen on also when no tile gets a picture.
- Right pressed in the first moment after Back from a show hours away goes to a show that is visible then, not to the running one.

## Not done
- With own channel lists, long OK opens the menu. When the last favorite is removed there, the cursor still jumps to the pill "All", as before.
- OK on a category in the guide ignores a refused request, too (`PlayerGuide.kt`, `GuideCatRow`). Seen in the code only.

## Test results
- `testDebugUnitTest`: 4,342 tests, 0 failed, 2 skipped, 9 of them new. `assembleDebug`: successful.
- `behaviour-check` 2,056 markers, 0 missing; `protected-check` no change; `ui-check` 0 over baseline; `focus-check`, `untranslated-check` and
  `english-check` 0 findings.
- **Real screens under Robolectric** (throwaway test on `docs/redesign/tools/shots.sh`, not in the repository), same steps on old and new code:

  | Step | Old | New |
  |---|---|---|
  | Guide, category column scrolled away with a mouse wheel, Back or Left | nothing happens | chosen category |
  | Guide, twelve shows to the right, Back, Right at once | nothing happens | a visible show |
  | Archive, Down held over about 30 channels without a cached programme | 34 requests | 4 requests |
  | Channel list, the running show ends while the cursor rests | rows and info window keep the old show | next show |
  | Recent channels, long OK on the second, the last, the only chip | first chip, first chip, keys | next chip, chip before, keys |
  | Long OK on the last and on the only favorite | pill "All" | row above, pill "Favorites" |
  | Multi view open, general setting not active | screen not kept on | kept on until it closes |

- **Pictures** old and new of guide, archive panel, favorites and recent channels: only clock, programme times and progress differ.
- **Not proven:** a device, a real provider, speed. The category column was scrolled with a mouse wheel; no way to that state with a remote was found.
  A guide that arrives while the channel list is open was not tried on the screen.

## Status
Done in code, not device tested.

## Texts for the shared files

### CHANGELOG.md
- Player (T-577, B-857): the channel list moves on to the next show while the cursor rests, and fills when the TV guide is loaded later. Not device tested.
- Player (T-577, B-857): the archive panel no longer asks the provider for every channel the cursor passes. Not measured on a device.
- Fixed: in the TV guide, Back and Left always reach the chosen category, and Right on a channel is never a dead key (T-577, B-857). Not device tested.
- Fixed: after a channel is removed from "Recently watched" or from the favorites in the player with a long OK, the cursor stays next to it (T-577, B-857). Not device tested.
- Fixed: the multi view keeps the screen on, also when the general setting for browsing is off (T-577, B-857). Not device tested.
- The playback report names the frame rate setting "always" (T-577).

### docs/BEHAVIOUR-REGISTER.md
### B-857 Screens around the player: programme, archive requests, cursor, screen (T-577)

- Expected (channel list): rows and info window show the next show within a minute after the running one has ended; empty rows fill when the guide arrives.
- Expected (archive panel): a cached programme shows at once. While Up or Down is held no request starts; the channel the cursor rests on loads after a short pause. Days and shows are as before.
- Expected (guide): Back from the channels, and Left, go to the chosen category, also when it is scrolled out of view. Right on a channel moves to the running show, or to a visible one when that is not in the grid.
- Expected (removal by long OK): recent channels: next chip, else the one before, else the keys. Last favorite in the channel list: the row above; the only one: the pill "Favorites".
- Expected (multi view): the screen stays on while it is open.
- Marker: `val shows by liveShows(item, clock, restMs = 150)` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Marker: `if (ch != null && ch.id != current?.id && EpgFull.peek(ch) == null) {` in `app/src/main/java/com/ipvio/stream/PlayerArchive.kt`
- Marker: `ArchiveDaysLogic.group(progs.orEmpty(), epgZone())` in `app/src/main/java/com/ipvio/stream/PlayerArchive.kt`
- Marker: `!inCats -> if (!toCategories()) onClose()` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `r != null && focusGranted(r)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `.favKeys { if (f) beforeRemove(); removeRecent(ctx, item) }` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Marker: `if (!on && f) beforeUnfav()` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Marker: `KeepScreenOn("multi", true)` in `app/src/main/java/com/ipvio/stream/MultiView.kt`
- Test steps (**not device tested**, Fire TV first): 1. Live channel, Left: the channel list; rest on a channel whose show ends in a few minutes: row and info window change. 2. Channel with archive, player menu, Archive, Left twice, hold Down over many channels, release: days and shows of that channel load, the stream does not stutter. 3. TV guide: go far to the right in the shows, Back, Right at once: the cursor moves; Back twice: category, then closed. 4. Controls, Up to "Recently watched", hold OK on a chip in the middle and on the last one: the cursor stays beside it. 5. Channel list, "Favorites" (without own channel lists), hold OK on the last one: the cursor is on the row above. 6. General setting for keeping the screen on while browsing off, open the multi view, wait longer than the screensaver time: the screen stays on.
- Status: JVM tests for the rules, steps 1 to 5 passed on simulated screens; **not device tested**.

### docs/TESTING.md
| T457 | Screens around the player (T-577): `ArchiveDaysLogicTest` (same days and shows as before in nine time zones, also when the clocks change; day text once per day), `PlayerListLogicTest` (when the info window asks again), `PlaybackReportTextTest` (frame rate setting). Device steps: B-857 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-577 screens around the player: channel list follows the time, archive panel spares requests, cursor in guide, recent channels and favorites, multi view keeps the screen on (B-857, TESTING T457): done in code. Open: device test; last favorite removed through the menu when own channel lists exist.
