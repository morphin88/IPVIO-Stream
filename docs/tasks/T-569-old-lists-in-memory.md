# T-569 Lists of earlier playlists do not stay in memory

Findings S10-08 (`docs/audit/stage-10-movies-series.md`) and S8-07 (`docs/audit/stage-8-*.md`).

## Goal
The caches for language versions, Live TV genres, quality versions and the "Category" filter no longer keep the titles of an earlier
playlist or of the list before a refresh. No screen shows less than before.

## Findings, checked in the code (memory not measured, not reproduced on a device)
| Place | Holds | What stayed |
|---|---|---|
| `LangVersions.builtFor` | yes | The whole list the index was made from, until the next index was built; after the last playlist was deleted for good, because an empty list builds none |
| `LangVersions.index` | yes, for a shorter time than written | The titles with several versions. The index job does not wait for the end of a load, so the reduced list of a reload replaces it after a calm moment (3 s to about a minute), not after the reload |
| `LiveGenre`, `LiveBundleLogic` | yes | Up to 3 and 6 results with the full channel list each |
| `BrowseSiblings.entries` | yes | Every category list of the category page opened last |

## Change
A plain `clear()` in `ScreenCaches`, as proposed in S8-07, was not taken: `Mem.trim` calls it at every press of Home, and the genre rows
would be missing for a moment at the next visit of Live TV. Clearing `BrowseSiblings` there would lose the "Category" filter.

- New `OldListLogic.kt`:
  - `ListResults`: results found only with the same list object, which is held weakly. When nobody has the list any more, nobody can ask
    for the result, so dropping it cannot change what a screen shows. The limits 3 and 6 stay.
  - `ListIndex`: the index with the address of its playlist; its list is held weakly.
- `LiveGenre`, `LiveBundleLogic`: use `ListResults`. Results whose list is gone are dropped at the next look-up, at a list change and at
  `Mem.trim`. Once per new list, in the background job that builds the language versions, the results of lists that were not made
  from the shown titles are dropped too. The check asks last whether its list is still the shown one, so a result for a newer list is never dropped.
- `LangVersions`: the index goes when another playlist or none is shown. After a refresh of the same playlist the old index stays
  until the new one is ready, as before.
- `PlaylistStore.releaseCaches`, one line: when a reload in the database mode took movies and series out of memory, their index goes at once.
- `BrowseSiblings`: held weakly. The category page remembers the list while it is open; an opened category has it in its request.

## Affected files
`OldListLogic.kt` (new), `LiveGenre.kt`, `LiveBundle.kt`, `LangVersions.kt`, `Mem.kt`, `BrowseScreen.kt` (only `BrowseSiblings`),
`PlaylistStore.kt` (one line in `releaseCaches`), test `OldListLogicTest.kt` (new). `MainActivity.kt` is not touched; the change works with
the order before and after T-555.

## Acceptance criteria
Steps of B-849 pass.

## Risks
- Database mode, first seconds of a reload: the language versions held in memory are missing at once instead of after 3 s to about a
  minute. A series opened in that time can show the version that was opened instead of the one in the preferred language, and a language
  filter on a list that is not read from the database finds fewer versions. Both already happened for the rest of the reload.
- The same between "Reload playlist from scratch" and the next index: before, the index of the old list helped out there.
- A result whose list is gone is freed at the next look-up, list change or `Mem.trim` after a garbage collection, not in the moment of
  the collection itself.
- If a reload fails so fast that the root screen never saw the reduced list, and the restored list equals the one before, the index is not
  built again until the next list. The comparison by identity in T-555 removes this case.

## Not done
- `StalkerFind` results and the versions read for opened detail pages (`dbIndex`, at most 300) are small and are cleared as before.
- S10-07 (language filter before the index is ready) belongs to T-553.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,047 tests (10 new), 0 failed, 2 skipped; debug build ok.
- Counter-check: with the lists held strongly and nothing dropped by playlist, 8 of the 10 new tests failed; the other two test what did
  not change (same list object, limit).
- protected-check, ui-check, focus-check, untranslated-check, english-check clean. behaviour-check (1,904 markers): 1 missing, the marker of
  B-286 whose line changed, see below.
- Not run: device, memory measurement, screenshots (`BrowseScreen.kt` changed only in `BrowseSiblings`, no composable, look or text).

## Texts for the shared files

### CHANGELOG.md
- Memory: channel genres, quality versions, language versions and category lists of an earlier playlist, or of the list before a refresh, no longer stay in memory (T-569, B-849). Not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
Changed marker of B-286 (the line in `LiveBundle.kt` with `cache.firstOrNull`), new text:

- Marker: `fun cached(items: List<Item>): Result? = cache.get(items)` in `app/src/main/java/com/ipvio/stream/LiveBundle.kt`

### B-849 Lists of earlier playlists do not stay in memory, and no screen shows less for it (T-569)

- Expected: after a switch, a refresh or the deletion of a playlist the genres, quality versions, language versions and category lists of the former list are freed. The results of the list in use stay, also after Home was pressed or memory was short: Live TV opens with its genre rows and bundled channels at once. The "Category" filter of an opened category keeps its choices. After a refresh of the same playlist the language versions of the old list serve until the new ones are ready.
- Marker: `private class Entry<T, V>(list: List<T>, val value: V) { val list = WeakReference(list) }` in `app/src/main/java/com/ipvio/stream/OldListLogic.kt`
- Marker: `if (now.isEmpty() || !current()) return` in `app/src/main/java/com/ipvio/stream/OldListLogic.kt`
- Marker: `private val last = ListResults<Item, LinkedHashMap<String, List<Item>>>(max = 3)` in `app/src/main/java/com/ipvio/stream/LiveGenre.kt`
- Marker: `private val cache = ListResults<Item, Result>(max = 6)` in `app/src/main/java/com/ipvio/stream/LiveBundle.kt`
- Marker: `runCatching { ScreenCaches.dropOld(all) }` in `app/src/main/java/com/ipvio/stream/LangVersions.kt`
- Marker: `if (slimmed != null) LangVersions.dropUnlessFor(channels)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `set(v) { shown = java.lang.ref.WeakReference(v) }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps (**not device tested**, Fire TV first): 1. Large playlist, wait 10 s on Home, open Live TV: genre rows and bundled channels are there. Press Home, open the app again, open Live TV: they are there at once. 2. Movies > Categories, open a category, press Home, come back: the "Category" filter still lists all categories; choose another one: its titles show. 3. Back to the category page, open another category: the filter is there. 4. Switch between two playlists several times, each time open Live TV and a series with several languages: only channels and languages of the shown playlist. 5. Refresh a large playlist and meanwhile open Live TV, a category and a series: they work; after the refresh the series offers its languages again within about a minute. 6. Stop a refresh in the middle: as step 5. 7. Delete the last playlist, add one again: genre rows and languages come back.

### docs/TESTING.md
| T449 | Lists of earlier playlists (T-569): `OldListLogicTest` (10: a result only for the same list object, limits, lists nobody uses are freed with their result while the one in use stays, `LiveGenre` and `LiveBundleLogic` do not hold their list, results of another playlist go and those of a newer list never, index until the next one, index after a switch, deletion and reduced reload, categories of an open page), `LiveGenreBackgroundTest` for unchanged results. The callers in `LangVersions`, `ScreenCaches` and `PlaylistStore`: device only, steps in B-849 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-569 (B-849, TESTING T449): genres, quality versions, language versions and the categories of the "Category" filter no longer keep earlier lists in memory. Open: every device step of B-849; the gain in memory is not measured.

## Status
Done in code, not device tested.
