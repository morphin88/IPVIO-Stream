# T-565 "Archive" page: no crash on doubled shows or channels, right day before a clock change

Findings S8-01, S8-02 and S8-29 (`docs/audit/stage-8-live-guide.md`).

## Goal
The "Archive" page opens whatever the guide or the playlist lists twice. Rows, order and look stay as they are.

## Cause
- S8-01: the row key of a show was its start time. Two shows of a channel with the same start (a table that lists a show twice, two
  guide files with the same channel) gave the same key. A lazy list throws "Key ... was already used" for that.
- S8-02: the row key of a channel was its id, a hash of the address. With one playlist an address in two categories gives the id twice.
- S8-29: the day of every show was worked out with today's offset to UTC. Before a clock change it was wrong by one hour, so a show
  shortly after midnight stood on the day before.

## Change
- `ArchiveLogic.channelKeys` and `ArchiveLogic.Day.keys`: keys from `FocusSwapLogic.uniqueKeys` (as in Live TV, T-230). Without
  doubles the keys are the id and the start time as before. A doubled show or channel keeps its own row; nothing is filtered.
- The chosen channel is remembered by its row key instead of its id, so exactly one of two equal rows has the mark and the focus
  target. The same goes for the first show of a day (by position, not by object).
- `ArchiveLogic.days` asks for the offset at the start of each show.

Decision: the audit proposed to drop doubled shows. The brief says that the rows stay, so they are kept. Dropping them would also have
to decide which of two different titles is right.

## Affected files
`ArchivePage.kt`, `ArchiveLogic.kt`, `ArchiveLogicTest.kt`.

## Acceptance criteria
Steps of B-845 pass.

## Risks
- When the second row of a doubled channel was chosen and the double is gone after a reload, the page starts at the first channel
  instead of the same one. Session memory only, nothing is stored.
- Shows between midnight and 1:00 before a clock change move to the right day. This is the only visible difference.

## Test results
- Test first: with the old rules 3 of the 4 new tests failed (same start, channel twice, clock change). With the change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,804 tests (4 new), 0 failed, 2 skipped; debug build ok.
- The real page drawn on the JVM (Robolectric, throwaway test) with doubled data: the old code stops with "Key ... was already used" for
  the shows and for the channels; the new code shows all rows, the cursor moves through them, and never more than one of two
  equal channels is marked.
- The page without doubled data before and after: the pictures differ only in the programme times.
- behaviour-check (1,815 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: device, Fire TV. Sidebar and back, and Back from the player, are not covered by a test.


## Texts for the shared files

### CHANGELOG.md
- Fixed: the "Archive" page no longer crashes when the guide lists two shows of a channel with the same start time, or when the playlist lists a channel twice. Both rows stay visible (T-565, B-845). Not device tested.
- Fixed: "Archive" page: shows shortly after midnight are listed on the right day again when the clocks have changed since then (T-565, B-845). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-845 "Archive" page opens with doubled shows and channels (T-565)

- Expected: two shows of a channel with the same start, and a channel address that the playlist lists twice, each keep their own row on the "Archive" page; the page does not crash. Only one of two equal channel rows is marked as chosen and gets the cursor back from the sidebar. The day of a show follows the time zone offset at its start, so shows shortly after midnight before a clock change stand on their own day.
- Marker: `val keys: List<String> = FocusSwapLogic.uniqueKeys(shows.map { it.start.toString() })` in `app/src/main/java/com/ipvio/stream/ArchiveLogic.kt`
- Marker: `itemsIndexed(channels, key = { i, _ -> keys[i] })` in `app/src/main/java/com/ipvio/stream/ArchivePage.kt`
- Marker: `itemsIndexed(shows, key = { i, _ -> day.keys[i] })` in `app/src/main/java/com/ipvio/stream/ArchivePage.kt`
- Marker: `.groupBy { dayIndex(it.start, offsetAt(it.start)) }` in `app/src/main/java/com/ipvio/stream/ArchiveLogic.kt`
- Test steps (**not device tested**): 1. A single M3U playlist in which a channel with archive stands in two categories: open "Archive", scroll through all channels: no crash, both rows are there, and after a short pause only the one under the cursor is marked. 2. Go to the sidebar with Left and back with Right: the cursor is on the same row. 3. Two guide addresses that both contain a channel with archive: choose it and scroll through its days: no crash. 4. Right goes to the first show, Up reaches the days, OK plays the show, Back returns to the page. 5. In the week after a clock change: a show at 0:30 before the change stands on its own day.

### docs/TESTING.md
| T445 | "Archive" page with doubled data (T-565): `ArchiveLogicTest` (same show twice and same start with another title keep their rows and get different keys, a channel listed twice gets two keys and one chosen row, keys without doubles stay the id, day before a clock change in Vienna) | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-565 (B-845, TESTING T445): the "Archive" page uses unique row keys for shows and channels and the offset of each show for its day. Open: device test.

## Status
Done in code, not device tested.
