# T-570 A search and a database write no longer share their temporary files

Findings S5-01 and S5-12 (`docs/audit/stage-5-parser-database.md`), plan for S5-08 below. The rebuild came with T-368, which is
not released yet, so this cannot be the cause of #473 on a released version.

## Goal
A search can make the key file of the shown database again while a load writes the next database of the same playlist, and both
results are right. This has to be in before the next release: T-368 raised the key version, so every playlist rebuilds its keys once.

## Cause (from the code, reproduced in a JVM test with the key files, not on a device)
- `Catalog.rebuildKeys` and `CatalogWriter` both used `pl_<key>.keys.tmp`, `.keys.tmp.1.tmp` and `.keys.tmp.2.tmp`. The writer keeps the
  two parts open during the whole parse. The rebuild emptied, renamed and deleted them. The writer then found no part file, and the
  finished database was thrown away and the list parsed again on the memory path. In the other order the start of a load deleted the
  files of a running rebuild.
- A rebuild that ended after the load replaced the new key file with keys of the old database, and gave a deleted playlist its key file back.
- A failed rebuild was tried again by every search, which means every pause while typing: each time all titles were read.
- Two `Catalog` objects of one playlist (the replaced one and the new one) could rebuild at the same time.
- S5-12: when preparing a statement failed, the database that was already open stayed open (`CatalogWriter`, `EpisodeSpillDb`).

## Change
- New `KeysRebuildLogic` (no Android imports): own names (`pl_<key>.keys.rebuild.tmp` and two parts), one rebuild at a time in the
  process, written through before the rename, `StoredFileLogic.replace`, and the rename only while the database is still open. A second
  rebuild that waited uses the file of the first.
- After a failed rebuild searches do not try again for 5 minutes (`RETRY_MS`), or until the playlist is loaded again or the app
  starts again. One line in Diagnostics names the kind of error. In this time the search finds no movies or series, as before.
- `CatalogWriter.start` deletes only the files of a writer. `finish` closes the old database a second time after the rename, because a
  search could open the old file again between the first closing and the rename.
- `SearchKeysLogic.Writer.finish` also compares the length of a part with what was written, so a part with foreign text is an error and not a
  key file with a valid stamp.
- `Writer.partsOf`, the list `PlaylistStore.deleteFiles` uses, also names the files of a rebuild. `PlaylistStore.kt` is not changed.
  `cleanupStale` knows the new names through `StoredFileLogic.isLeftover`.
- S5-12: the database is closed when preparing fails, in both places.

The final file names, the formats and the key version are the same.

## Affected files
`KeysRebuildLogic.kt` (new), `Catalog.kt`, `CatalogWriter.kt`, `SearchKeysLogic.kt`, `EpisodeSpillDb.kt`; test `KeysRebuildLogicTest.kt` (new).

## Acceptance criteria
Steps of B-850 pass.

## Risks
- A rebuild that failed for a short-lived reason (storage full for a moment) is repeated after 5 minutes at the earliest; before, the next
  search repeated it.
- A load that ends during a rebuild still waits until the titles are read, as before (`Catalog.drop` waits for the reader). Deleting a
  playlist waits in the same way. How long this takes on a Fire TV is not measured.
- While a rebuild runs, further searches wait for it, as before.

## Test results
- `KeysRebuildLogicTest`, 9 tests. With the old names (`rebuildTmp` set to the name of the load) 5 of them fail for the shared names, among
  them "both at the same time in two threads" and "a search rebuilds the keys while a load is writing" (`FileNotFoundException`, the case of
  the finding). With the change all pass. The load is played by the same calls as in `CatalogWriter`.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,809 tests (9 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,815 markers, 0 missing), protected-check against `origin/dev`, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: device. No JVM test covers `Catalog`, `CatalogWriter` and `EpisodeSpillDb` themselves (SQLite needs a device), so the closing of
  the database after a failed preparation (S5-12) and the second closing in `finish` are checked by reading only.

## Plan: decorative letters in search (S5-08, needs approval, nothing built)

**Cause.** `SearchIndex.norm` takes letters apart with NFD. That removes accents, but keeps letters that only look different. Checked with
a small Java program outside the repository:

| Written as | NFD (today) | NFKD |
|---|---|---|
| Full-width, mathematical bold or italic, superscript letters, ligatures such as "fi" | stays, not found | plain letters |
| Letters in a circle or a square | stays or is dropped, not found | plain letters |
| Small capitals (U+1D18 and others), white letters on a dark square (U+1F17F) | stays, not found | stays, not found |
| Cyrillic letter inside a Latin word | stays, not found | stays, not found |
| Trademark sign, ellipsis, numero sign | dropped | becomes "TM", "...", "No" |

**Change.**
1. In `norm`, for texts that are not plain ASCII: first leave out symbols as today, then NFKD, then lower case **again** (bold capitals have no
   lower case of their own and come out of NFKD as capitals), then remove the marks.
2. The order matters: NFKD on the whole text would turn the trademark sign into "tm", and "Title 2" would no longer find a title with that sign
   in the middle. Letters in a circle or a square count as symbols in Java, so their ranges must be let through by name.
3. A small table for the small capitals and the white letters on a dark square.
4. `SearchKeysLogic.VERSION` 2 to 3. The marker `const val VERSION = 2` in B-417 changes with it.

Look-alike letters of other alphabets stay as they are: folding them would damage real Cyrillic and Greek titles.

**Files.** `SearchLogic.kt`, `SearchKeysLogic.kt`, `SearchLogicTest`, `SearchKeysLogicTest`, register B-417, CHANGELOG.

**Risks.** Keys are rebuilt once. Superscript digits ("Alien" with a small 3) are left out today; NFKD would make them digits, so
"alien 1992" could miss a title written that way. Recommendation: leave them out as today. Plain ASCII titles keep their fast path and their keys.

**Tests.** The samples above; a generated list on which every title found with the old folding is still found; `norm(norm(x)) == norm(x)`;
time over a large list in `SearchKeysMeasureTest`.

**Recommendation.** Decide before the next release. Version 2 (T-368) is not released yet; when version 3 is in the same release, every playlist
rebuilds its keys once instead of twice. Ask the reporter of #473 first whether the title is found when its name is copied into the search:
if so, this is the cause.

## Texts for the shared files

### CHANGELOG.md
- Search: searching while the playlist is being refreshed no longer disturbs the refresh. After an update the first search makes the stored search keys again; if a refresh ran at the same moment, the new list could be thrown away and read a second time, or the search keys could belong to the old list (T-570, B-850). Not device tested.
- Search: when the stored search keys cannot be made again (for example because the storage is full), the app waits 5 minutes before the next try instead of reading the whole playlist at every search. Settings > Diagnostics shows a line (T-570, B-850). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-850 A search during a refresh disturbs neither the refresh nor the search keys (T-570)

- Expected: when the stored search keys have to be made again (first search after an update that changed them, missing or damaged file), a refresh of the same playlist can run at the same time. The refresh ends normally and its database is used; the search finds the titles of the shown list, and after the refresh those of the new list. Only one rebuild runs at a time. After a failed rebuild there is one line in Settings > Diagnostics ("Search keys not made again: ...") and no new try for 5 minutes. A deleted playlist gets no key file back.
- Marker: `fun rebuildTmp(keys: File): File = File(keys.path + ".rebuild.tmp")` in `app/src/main/java/com/ipvio/stream/SearchKeysLogic.kt`
- Marker: `whileOpen { StoredFileLogic.replace(tmp, keys, sync = false) }` in `app/src/main/java/com/ipvio/stream/KeysRebuildLogic.kt`
- Marker: `if (!KeysRebuildLogic.mayTry(rebuildFailed, SystemClock.elapsedRealtime())) return null` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `for (f in SearchKeysLogic.Writer.filesOf(keysTmp)) f.delete()` in `app/src/main/java/com/ipvio/stream/CatalogWriter.kt`
- Test steps (**not device tested**): 1. Large playlist. Install the new version over 1.5.8, start it and reload the playlist; while it loads, search for a movie: it is found, the first search may take a few seconds. 2. Wait until the reload has ended: Settings > Diagnostics has no "Database test write stopped" line. 3. Search again for an old title and for one that is new in the list: both are found. 4. Debug build: delete `pl_<key>.keys` with `run-as` during a reload and search at once; same result, and no `pl_<key>.keys*.tmp` is left at the end. 5. Delete the playlist right after a first search: no `pl_<key>*` file is left.

### docs/TESTING.md
| T450 | A search rebuilds the search keys while a load writes the next database (T-570): `KeysRebuildLogicTest` (load first, search first, both in two threads 40 times, the result byte for byte as when written alone, load ends before the rebuild, failed rebuild, one rebuild at a time, pause after a failure, temporary names known to the clean-up and to the deletion, part file with foreign text). The database itself: device only, steps in B-850 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-570 (B-850, TESTING T450): the rebuild of the search keys has its own temporary files, runs once at a time, never replaces newer keys and is not repeated at every search after a failure; databases are closed when preparing fails. Plan in the task file: decorative letters in search (S5-08, key version 3), to be decided before the next release. Open: device test.

## Status
Done in code, not device tested.
