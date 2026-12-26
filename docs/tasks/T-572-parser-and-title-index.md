# T-572 Portal title index after a failed write, byte order mark, small parser points

Findings S5-06, S5-07, S5-10, S5-14 (`docs/audit/stage-5-parser-database.md`). Register entry B-852, TESTING row T452. One commit per finding.

## Goal
No title is lost in the search of a portal because a write failed, a playlist file with a byte order mark keeps its header, and reading a
list needs a little less memory. Everything else the parser gives stays the same.

## Cause and change

| Finding | Cause (from the code) | Change |
|---|---|---|
| S5-06 | `CatalogIndex.append` swallowed a failed write, but the pages were stored as read. A half-written block hid every title written after it | New `CatalogIndexFileLogic`: a failed write cuts the file back to its old length. The titles stay in memory, the state is not saved, and no further page is read until the write works (next try after one minute, not while something plays). One line in the log at the first failure |
| S5-07 | A byte order mark (U+FEFF) stood before `#EXTM3U`, so the line was not taken as header. Without a header line the first channel was lost | The mark is removed from the very first line only |
| S5-10 | Every series started with eight arrays for four episodes; a series of an Xtream or portal list has one placeholder | Such a series starts with room for one entry and grows as needed. Lists with episode lines start as before. The empty arrays after a series is built are shared instead of eight new ones |
| S5-14 | Cancel was checked only every 2,000 complete entries | Also after 20,000 lines without a check. A list with up to nine lines per entry is checked exactly as often as before |

File format of the index, title ids, names, order and grouping are not changed.

## What changes for the user
- S5-07: a plain M3U list with a byte order mark gets its guide address and archive defaults at the next load; without a header line its
  first channel appears.
- S5-06: while the storage is full, Settings shows the existing note that the title index is paused.
- Nothing else.

## Affected files
`CatalogIndex.kt`, `CatalogIndexFileLogic.kt` (new), `Models.kt`; tests `CatalogIndexFileLogicTest.kt`, `ParserSameOutputTest.kt`, `OldM3uParser.kt`
(copy of the parser before this task, only for the comparison), `ParserByteOrderMarkTest.kt`, `ParserSeriesRoomTest.kt`, `ParserCancelTest.kt` (all new).

## Risks
Low. `OldM3uParser.kt` must be changed together with the parser, or deleted with its test, when the parser changes on purpose later.

## Test results
- The two tests for the byte order mark failed on the old parser and pass now. `ParserSameOutputTest` passed on the old parser too.
- `ParserSameOutputTest`: 12 playlists of 12,000 entries in four ways each (all languages, hidden languages with "Combine seasons", database mode,
  database mode with episodes moved to storage) and one of 100,000 entries. Titles, order, episodes, sources, guide addresses, archive details,
  counts and load report are equal, and the check runs as often as before. Three deliberate mistakes in the parser were each found by at
  least one of the new tests.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,113 tests (13 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,937 markers, 0 missing; the new ones come with the register entry), protected-check, ui-check, focus-check,
  untranslated-check, english-check clean.
- Memory in a JVM test, not on a device, 60,000 series with one placeholder each: 36.2 MB instead of 40.5 MB held at the end of the list, 12 MB less
  allocated during the whole parse. The 20 MB of the finding were an estimate.
- Not run: device. Not covered by a test: the loop in `CatalogIndex.run` that waits and tries again (needs Android); it was only read.
  No pictures: no file with composables changed.

## Open, not part of this task
- While something plays, `CatalogIndex.run` writes its state file every 5 seconds although nothing changed (it was so before). Proposal: save there
  only when titles are waiting or a page was read since the last save.
- A web page that is one single huge line is still read as a whole before a cancel is noticed (`LinePump` reads by line).

## Texts for the shared files

### CHANGELOG.md
- Portal playlists: when the storage is full, the title index for the search keeps the titles it could not write and tries again. Before, they stayed missing in search, and a half-written block could hide later ones (T-572, B-852).
- A playlist file that begins with a byte order mark keeps its guide address and archive settings; without a header line its first channel is no longer lost (T-572, B-852).
- Reading an Xtream or portal list needs less memory per series, and a large file that is no playlist can be cancelled while it is read; not measured on a device (T-572, B-852).

### docs/BEHAVIOUR-REGISTER.md
### B-852 Title index survives a full storage, byte order mark, cancel while reading (T-572)

- Expected: when a write of the portal title index fails, the index file stays readable, no page counts as read whose titles are not in the file, and the index goes on once there is space (Settings shows it as paused until then). A playlist file that begins with a byte order mark gives the same channels, guide address and archive settings as without it. A large file without channels can be cancelled while it is read. Every other playlist gives exactly the same titles, ids, order and groups as before.
- Marker: `if (out.stuck && !save()) { show(true); delay(CatalogIndexLogic.BACKOFF_MS); continue }` in `app/src/main/java/com/ipvio/stream/CatalogIndex.kt`
- Marker: `if (!ok) runCatching { cut(from) }` in `app/src/main/java/com/ipvio/stream/CatalogIndexFileLogic.kt`
- Marker: `line.removePrefix("\uFEFF").trim()` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `if (++unchecked >= CHECK_LINES) { unchecked = 0; check?.invoke() }` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Test steps (**not device tested**): 1. Save an M3U file with a guide address in its first line as "UTF-8 with BOM" and add it: channels and guide appear. 2. Refresh an Xtream and a portal playlist: series, seasons, favourites and resume points are as before. 3. Portal playlist with an unfinished title index: fill the storage, wait a few minutes: Settings shows the index as paused, the log has one line "title index not written". Free the storage: the index goes on, and the search finds titles from that time. 4. Start a refresh of a large playlist and cancel it: it stops, the old list stays.

### docs/TESTING.md
| T452 | Parser and portal title index (T-572): `ParserSameOutputTest` compares with a copy of the old parser (12 generated playlists of 12,000 entries in four ways, one of 100,000; also the quick passes and how often the check runs); `ParserByteOrderMarkTest` (header, list without header, mark inside the list); `ParserSeriesRoomTest` (1 to 70 episodes per series, joined seasons, long addresses, episodes moved to storage); `ParserCancelTest` (files without entries); `CatalogIndexFileLogicTest` (storage full at different places, repeat, leftover of a write). The waiting loop of the index: device only, steps in B-852 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-572 (B-852, TESTING T452): the portal title index keeps titles whose write failed, a byte order mark no longer hides the header of a playlist, series of Xtream and portal lists start with room for one entry, a file without entries can be cancelled. Open: every device step of B-852; the index still writes its state file every 5 seconds while something plays.

## Status
Done in code, not device tested.
