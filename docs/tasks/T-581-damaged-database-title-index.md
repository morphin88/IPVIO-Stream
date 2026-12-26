# T-581 Damaged playlist database, portal title index

Findings S5-03, S5-09, S5-15 (`docs/audit/stage-5-parser-database.md`) and the state file of the title index that was written every
5 seconds while something plays (found by T-572). Register entry B-861, TESTING row T461.

## Goal
The portal title index needs less memory, reading and writing, with the same search results. A damaged playlist database is noticed and
built again while the app runs.

## Findings checked
| Finding | Right? | Cause in the code |
|---|---|---|
| S5-03 | yes | Opening reads only the version and the small tables, so damage in the title table shows at the first page. Android then closes and removes the file, and nothing builds a new one before the next start |
| S5-09 | yes | One text "type, category, id" per title of the portal stayed in memory from the first refresh on |
| S5-15 | yes | After 500 titles the search went on unpacking the file to its end |
| State file | yes | The waiting loop saved the state on every round, although nothing had changed |

## Change: title index (done)
- S5-09: the ids are kept per category as numbers (8 bytes each). An id that is not a plain number stays a text. The proposal of the finding
  (load only the ids of the category being refreshed) was not used: it reads the whole file once more for every category.
- S5-15: the search stops reading at the limit.
- State file: written only when its text differs from what was written last. A failed write is tried again as before.
- New `CatalogIndexReadLogic.kt` (no Android imports). File names and formats are the same.

## Change: damaged database (S5-03)
- `Catalog.kt`: an own error handler for the read connection. SQLite calls it for damage found while opening and on every later read. It
  notes the file, starts the repair and closes the connection. Android's own handler deleted the file at once; now it stays until
  the new one is complete. A damaged file is not opened again.
- `PlaylistStore.kt`: `repairDb` (new) and `writeDbFromStored` (new). No existing line was changed. Once per playlist and app run, in the background,
  it builds the database from the stored whole list with the writer and parser of a load. It waits while a load runs or the player is
  open, and a viewer's action stops it, as with the database build after an update (T-272).
- The list in memory, the stored window, the counts and the screens are not replaced. No download, no message on screen; lines in Diagnostics only.
- Not built (no stored list, too little storage, tight memory, stopped, second damage in the same run): the damaged file is removed, and the next
  start builds or loads the database. This is what happened before in every case.
- Why not the existing build (`build`): it would reduce the titles in memory during the work (`slimForReload`), just when they are the only ones
  the pages can show, and it reads a window nobody needs.
- New `DamagedDbLogic.kt` (no Android imports): which files are damaged, when to build, order of the steps.

**What the database holds** (checked in `CatalogLogic.TABLES` and `CatalogWriter`): titles, categories, episodes and orders from the provider's list. The only
values that come from the user are copies of the language choice and the preferred languages; the originals are in the settings. Favorites,
history and private marks are not in it, and nothing writes to it after it was put in place. The stored whole list is only read.

## Affected files
`CatalogIndex.kt`, `Catalog.kt`, `PlaylistStore.kt` (allowed by the coordinator for S5-03), `CatalogIndexReadLogic.kt` and `DamagedDbLogic.kt` (new); tests
`CatalogIndexReadLogicTest.kt`, `DamagedDbLogicTest.kt` (new).

## Risks
- The repair reads and writes the whole list once, at background priority. How long this takes on a Fire TV is not measured.
- While it waits or works, two databases can lie in the storage. With too little room nothing is built.
- When a load was stopped after it had written its database, the stored whole list is one load older. The rebuilt database then has that state until
  the next refresh, as with a build at the start.
- The app ends before the repair: the damaged file is still there, and its first failing read starts the repair again. Before, the next start built it.
- An open page keeps what it shows; it reads the new database when it is opened again.

## Test results
- `CatalogIndexReadLogicTest` (6): same hits as the old search on 30,000 generated titles, stops at the limit, ids compared with texts, state written once.
- `DamagedDbLogicTest` (6): built again from the stored list, failed or stopped build, one try per run, waits for load and player, a new database is left alone,
  nothing built without stored list or room. A text file stands in for the database.
- Six deliberate mistakes in the two new logic files were each found by a test.
- SQLite on the computer: with damaged pages in the title table the version and the small table read well, reading the titles gives "malformed". This is
  the case of the finding.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,241 tests (12 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check, protected-check against `origin/dev`, ui-check, focus-check, untranslated-check, english-check clean.
- **Not proven:** `repairDb`, `writeDbFromStored` and the error handler themselves (SQLite needs a device; read in the code only), the waiting loop of
  `CatalogIndex.run`, the device. **Not measured:** the memory saved. By the size of the entries it is 8 to 16 bytes per title instead of about 100
  (estimate of the finding: 20 MB at 200,000 titles). No pictures: no file with composables changed.

## Open, not part of this task
- `CatalogIndex.delete` followed at once by a new `start` of the same playlist: the old run can still save its state after the files were deleted. It was so
  before; since this task it does so only when something changed. Seen in the code, not reproduced.

## Texts for the shared files

### CHANGELOG.md
- A damaged playlist database is noticed and built again in the background from the stored list; before, search and category pages missed movies and series until the next start (T-581, B-861). Not device tested.
- Portal playlists: the title index keeps less in memory, a search with many hits stops reading earlier, and its state is no longer written every 5 seconds while something plays. Not measured on a device (T-581, B-861).

### docs/BEHAVIOUR-REGISTER.md
### B-861 A damaged playlist database is built again, portal title index with less work (T-581)

- Expected: when the database of the shown playlist turns out to be damaged, it is built again once in the background from the stored whole list, without a download or a message and not while something plays; after that, search and category pages show every title again. The titles in memory, favorites and history stay as they are, and the stored list is never deleted. When it cannot be built, the next start does it. The portal title index finds the same titles as before (at most 500 per search) and writes its state only when it changed.
- Marker: `DamagedDbLogic.repair(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `PlaylistStore.repairDb(c, key)` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `if (damaged.has(f)) { open.remove(f.path)?.catalog?.close(); return null }` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `!usable && shown && stored && storage && !tried` in `app/src/main/java/com/ipvio/stream/DamagedDbLogic.kt`
- Marker: `CatalogIndexReadLogic.StateFile { writeState(c, u, it) }` in `app/src/main/java/com/ipvio/stream/CatalogIndex.kt`
- Marker: `if (max > 0) read { l -> take(l); seen.size < max }` in `app/src/main/java/com/ipvio/stream/CatalogIndexReadLogic.kt`
- Test steps (**not device tested**): 1. Test build, large playlist: close the app, overwrite some pages in the middle of `pl_<key>.db` (`adb shell run-as`), start the app and open several movie categories. The log says "Playlist database is damaged" and, after a while without playback, "damaged database built again from the stored list". Search and categories then show every title; favorites and history are unchanged. 2. The same with the player open: the build starts after the player is closed. 3. The same, and switch the playlist during the build: the switch is not delayed for long, both playlists work afterwards. 4. Portal playlist with a finished title index: search for a short word (many hits) and for a rare title: same results as before. Restart the app while the index is unfinished: it goes on where it stopped.

### docs/TESTING.md
| T461 | Damaged playlist database and portal title index (T-581): `DamagedDbLogicTest` (built again from the stored list, failed or stopped build, one try per run, waits for load and player, new database left alone, no room or no stored list; a text file stands in for the database); `CatalogIndexReadLogicTest` (same hits as the old search on 30,000 titles, stops at 500, ids compared with texts, state written only on a change, failed write repeated). The build with real SQLite: device only, steps in B-861 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-581 (B-861, TESTING T461): a damaged playlist database is built again in the background from the stored list, the portal title index needs less memory, reading and writing. Open: every device step of B-861; nothing measured on a device.

## Status
Done in code, not device tested.
