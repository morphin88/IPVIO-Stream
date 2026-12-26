# T-595 List import: a wrong file keeps the lists, private titles stay hidden; team games on the phone

Findings S16-03 (= S15-03), S16-12, S16-11 (= S15-10), S16-16, S16-17 (`docs/audit/stage-16-playlists-downloads.md`, `stage-15-remote-updater-vpn.md`)
and S17-02, S17-04 (`docs/audit/stage-17-sports-data.md`).

## Goal
An import never empties lists because of a wrong file. Titles of private categories do not show outside their category. No other visible change.

## Findings, checked in the code
All seven hold.

## Change
1. **Wrong file (S16-03).** Nothing is stored when the file has no readable title, or when nothing was found and there was no playlist to compare with.
   The message is an existing text. A file with titles that finds nothing in a loaded playlist replaces the lists as before.
2. **Private titles (S16-12).** `ImportedLists.groups` leaves them out. A title that is in a private and in a normal category is matched to the
   normal one. A title that is only in a private category stays in the stored list (the audit proposed to leave it out before the comparison; the
   next sync or import would then have dropped it from the stored list). It gets no watched mark and is not counted in the messages.
   With permission of the coordinator one line each in `MdbListLists.kt` (in-memory comparison) and `HomeScreen.kt` (`importedTabs` is made again
   after a category was made private).
3. **Main thread (S16-11, S15-10).** Reading, unpacking, parsing and matching run in the background, one import after the other, for all three callers.
   A picked file is read up to 16 MB, the lists of a ZIP together up to 16 MB unpacked; above that nothing is stored. MyAnimeList expressions
   are compiled once.
4. **Trakt page (S16-16).** Connected or not is decided from the stored sign-in; the keystore check runs in the background.
5. **File name (S16-17).** The provider is asked for the display name; the last part of the address is the fallback.
6. **Phone sports (S17-02, S17-04).** One live list object per playlist state instead of one per request. "Today" and "Mine" ask team leagues for
   today's games. A league that does not answer in time no longer empties the list.

## Affected files
`ListImport.kt`, `ListImportApply.kt`, `ListImportUi.kt`, `ImportFiles.kt`, `HomeDb.kt`, `TraktSync.kt`, `RemoteMore.kt`, one line each in
`MdbListLists.kt` and `HomeScreen.kt`. New: `ListImportSafetyTest.kt`. `RemoteHub.kt` needed no change.

## Risks
- A Letterboxd or MyAnimeList export that is really empty no longer clears the lists.
- When the stored Trakt sign-in cannot be decrypted, the page shows "Connected to Trakt" for a moment before the button to connect appears.
- The phone's "Today" sends one request per switched-on team league and shows more games.

## Not done
- S17-02: the phone still has another list object than the TV, so the two replace each other's result once per change of side. Sharing it needs
  `MainActivity.kt` or the Sports Hub files (T-593).
- Watched marks that private titles got from earlier syncs stay stored.

## Test results
- `testDebugUnitTest`: 4,359 tests, 0 failed, 2 skipped, 7 of them new. `assembleDebug`: successful.
- `behaviour-check` 0 missing; `protected-check` no change; `ui-check` 0 over baseline; `focus-check` 0; `untranslated-check` 0.
- Not proven: anything on a device; the Android parts (file picker name, background import, Trakt page, phone sports list) are only compiled and
  read. No pictures taken. Times not measured.

## Status
Done in code, device test open.

## Texts for the shared files

### CHANGELOG.md
- List import (T-595, B-875): a wrong or broken file, or an import before a playlist is loaded, no longer empties the lists imported before. Not device tested.
- Private categories (T-595, B-875): their titles no longer show in the lists of Trakt, Letterboxd, MyAnimeList and MDBList, and Trakt gives them no watched mark. The stored lists keep them. Not device tested.
- List import (T-595, B-875): the file is read and compared in the background; a picked file keeps its real name, so a single watchlist lands in the watchlist. Not device tested.
- Phone page (T-595, B-875): "Today" and "Mine" show the games of team sports too. Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-875 List import keeps the lists after a wrong file, private titles stay out of imported lists, team games on the phone (T-595)

- Expected (wrong file): a file without a readable title, or an import while no playlist is loaded, changes no imported list and shows why.
- Expected (private): titles of private categories do not show in the imported lists or behind their header buttons, and get no watched mark from Trakt. They come back when the category is no longer private. A title that also exists in a normal category shows there.
- Expected (import): the app stays usable while a list is imported. A picked file is known by its shown name.
- Expected (phone): "Today" on the phone lists today's games of the switched-on team leagues and the events of the other sports.
- Marker: `when (ListImportLogic.outcome(rows.size, hits.size, compared))` in `app/src/main/java/com/ipvio/stream/ListImportApply.kt`
- Marker: `.filter { it.kind == kind }.let(PrivateCats::filter)` in `app/src/main/java/com/ipvio/stream/ListImportApply.kt`
- Marker: `val marks = plan.marks.filterKeys { it !in hidden }` in `app/src/main/java/com/ipvio/stream/TraktSync.kt`
- Marker: `if (PrivateCats.active) PrivateCats::isPrivate else null` in `app/src/main/java/com/ipvio/stream/MdbListLists.kt`
- Marker: `remember(tab, byIdKey, PrivateCats.version)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (l.kind == SportData.KIND_TEAM) SportData.fetch(l, SportData.ymd(0, zone)) else SportData.fetchCurrent(l)` in `app/src/main/java/com/ipvio/stream/RemoteMore.kt`
- Test steps (**not device tested**, Fire TV first): 1. Import a Letterboxd ZIP, then import a photo: a message, the lists are still there. 2. Make a category private that holds a title of an imported list: the title is gone from the list and the header button; make it public: it is back. 3. "Sync now" for Trakt with a private category: the title has no check mark and is not in the list. 4. Pick a single `watchlist.csv` from Downloads: it lands in the watchlist. 5. Open "Import & Trakt" while connected: "Sync now" is there at once. 6. Phone page, Sports, "Today" on a match day: football games are listed.
- Status: JVM tests of the logic; **not device tested**.

### docs/TESTING.md
| T475 | List import and private titles (T-595): `ListImportSafetyTest` (wrong and cut files, no playlist, size of a ZIP, normal copy before the private one in any split of the database, same result without private titles, MyAnimeList, file name). Device steps: B-875 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no new message and no changed operation.

### docs/tasks/WORK_STATE.md
- T-595 list import, private titles in imported lists, phone sports list (B-875, TESTING T475): done in code. Open: device test, first a wrong file after a good import. The phone and the TV still use two live list objects (S17-02).
