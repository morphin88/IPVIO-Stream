# T-585 Discover and smart categories: ranking work once, memory given back

Findings S12-09, S12-10, S12-11, S12-16, S12-17, S12-22 (`docs/audit/stage-12-search-discover.md`).

## Goal
The same titles in the same order, with less work per request and per "Next", and no list of an earlier playlist or of a closed Discover page in memory. Look, texts, keys and focus path stay.

## Checked first

| Finding | Result | Change |
|---|---|---|
| S12-09 smart categories hold the Home data | Right, also after T-578 | The Home data is held weakly (`SmartCatKeepLogic.MadeFor`). A hub matched with another list goes when the rows or a hub are matched again. The short rows stay, so Home shows them at once during a reload (as in T-578) |
| S12-10 every title against every liked title | Right | The different genre lists of the liked titles are prepared once per ranking, the result is remembered per genre list (`LikedGenres`). The row on the TV home screen uses the same ranking |
| S12-11 `release()` frees nothing | Right | `DiscoverKeep` holds the pool and the running build: a finished build is forgotten, a build or top-up that ends after the release is not kept unless Discover was opened again |
| S12-16 title key of the whole ranking per "Next" | Right | The ranking of the session has no title twice already, so only the shown names decide. The name is asked last, only for a title that would be taken |
| S12-17 `focusSoon` never tries again | Right in the code, no case seen | `getOrDefault(false)` at all six places |
| S12-22 comments, unused functions | Right | Four comments corrected; `backToPicker` and `focusAfterRemove` removed with their six assertions (no caller in the app, no register marker; agreed with the coordinator) |

## Affected files
- `DiscoverFlow.kt`, `DiscoverFlowLogic.kt`, `DiscoverLogic.kt`, `DiscoverPool.kt`, `DiscoverPrefsLogic.kt` (comment), `DiscoverScreen.kt`, `DiscoverScreenLogic.kt`, `DiscoverStore.kt` (comment), `SmartCatLogic.kt` (comment), `SmartCatTitles.kt`
- new: `DiscoverKeepLogic.kt`, `DiscoverSimilarLogic.kt`, `SmartCatKeepLogic.kt`; tests `DiscoverRankingWorkTest.kt`, `DiscoverKeepLogicTest.kt`, `SmartCatKeepLogicTest.kt`
- `DiscoverScreenLogicTest.kt`: only the six assertions named above

## Acceptance criteria
- Ranking and "Next" give the same result as the old code, which is copied into the test.
- After `release()` neither a finished nor a late build holds the pool.
- A result of the smart categories does not keep its Home data alive.

## Risks
- Memory mode: Discover opened again after leaving walks the list again, because there is no cache file. That was so before for a pool that was ready when Discover was left; new is that a pool that got ready only afterwards is not kept either.
- A focus request can now be repeated for up to 0.3 s while its target is not there yet.

## Not done here
- After a change of playlist the titles of the smart rows, the last hubs and the titles read from the database for them (`read`) stay until Home, Movies, Series or a hub is shown again. Freeing them at once needs a call from `MainActivity.kt`.
- `PreviewRow.kt` asks for the pool while Discover is closed; it then stays in memory until the menu area changes. A `release()` there would need a check that Discover is not open.
- A request with a time choice still ranks twice (before and after the running times are asked).
- `docs/redesign/tools/DiscoverShotTest.kt.txt` no longer runs since T-587 (`MetaRepo.memPut` has a third parameter). The pictures below were made with a corrected copy outside the repository. Belongs to the repair of `AppShotTest` (T-582).

## Test results
`testDebugUnitTest assembleDebug`: 4,286 tests, 0 failed, 2 skipped, debug APK built. `protected-check.sh origin/dev`, `ui-check.sh`, `focus-check.py`,
`untranslated-check.py`, `english-check.sh`: clean. `behaviour-check.sh`: 2,031 markers, 1 missing, the one of T-275f that is replaced below.
Pictures of Discover before and after (20: results, "Next", "Not interested", "More like this", nothing found, welcome, trailer, phone): no pixel
differs. The questions, the intro and the hubs are not in the pictures.
On the JVM of the build machine, not on a device (12,000 generated titles, 500 liked ones): one ranking about 530 to 700 ms before, 90 to 130 ms
after; "Next" 6 to 18 ms before, at most 2 ms after.

## Status
Done in code, not device tested.

## Texts for the shared files

### CHANGELOG.md
- Discover (T-585, B-865): suggestions compare the genres of the liked titles once per different genre list instead of once per title, and "Next" no longer goes through the names of the whole ranking. The same titles in the same order. Not measured on a device.
- Discover (T-585, B-865): the candidate list is really freed when Discover is left; before, the finished build kept it in memory. Not measured on a device.
- Smart categories, Anime and Kids hub (T-585, B-865): they no longer keep all movies and series of an earlier playlist in memory. Not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
### B-865 Discover and smart categories do their work once and give memory back (T-585)

- Expected (same results): the suggestions, their order and the title that "Next" and "Not interested" bring are the same as before; a title shown in this visit does not come again, also not as another language version.
- Expected (memory): leaving Discover frees the candidate list, also when it is still being built then; coming back shows suggestions again. The results of the smart categories and hubs do not hold the movie and series lists of an earlier playlist; the short rows stay on Home during a reload.
- Expected (focus): when a page of Discover opens, its main button gets the cursor, also when it appears a moment later.
- Marker: `.map { score(it, req, taste, liked) }` in `app/src/main/java/com/ipvio/stream/DiscoverLogic.kt`
- Marker: `val s = S.replacement(ranked, cards, index, tried) { F.notShown(it, titles) } ?: return@withContext null` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Marker: `mem.get(visit, now.first) { keep -> load(app, now.first, now.second, keep) }` in `app/src/main/java/com/ipvio/stream/DiscoverPool.kt`
- Marker: `fun release() { mem.release() }` in `app/src/main/java/com/ipvio/stream/DiscoverPool.kt`
- Marker: `private class HubEntry(val madeFor: SmartCatKeepLogic.MadeFor` in `app/src/main/java/com/ipvio/stream/SmartCatTitles.kt`
- Marker: `private class Entry(val madeFor: SmartCatKeepLogic.MadeFor` in `app/src/main/java/com/ipvio/stream/SmartCatTitles.kt`
- Test steps (**not device tested**, Fire TV first): 1. Discover, "Let's go", four answers: five titles, the cursor is on "Play". 2. Press "Next" ten times: every time a new title, the cursor stays on "Next". 3. "Not interested" and "More like this": as before. 4. Start the questions, leave Discover while it is loading, come back: suggestions appear. 5. Smart categories on: open Home, Anime and Kids, change the playlist, open them again: rows and hubs show titles of the new playlist only. 6. Reload the playlist while a film is open, go back: the rows are there.
- Status: JVM `DiscoverRankingWorkTest`, `DiscoverKeepLogicTest`, `SmartCatKeepLogicTest`; **not device tested**.

**Older entry (T-275f, line 3263):** its marker is replaced, because the function got one more parameter. New line:

- Marker: `fun replacement(ranked: List<Scored>, cards: List<Scored>, index: Int, skip: Set<String>, fresh: (Scored) -> Boolean = { true }): Scored?` in `app/src/main/java/com/ipvio/stream/DiscoverScreenLogic.kt`

### docs/TESTING.md
| T465 | Ranking and memory of Discover and the smart categories (T-585): `DiscoverRankingWorkTest` (old and new ranking equal for every mood over 12,000 titles and with 500 liked titles; "Next" equal in 600 generated rounds; only a few names asked), `DiscoverKeepLogicTest` (released, late, joined, stopped and failed builds), `SmartCatKeepLogicTest` (the Home data can be freed; only results of another list go). Device steps: B-865 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-585 (B-865, TESTING T465): Discover ranks with prepared genre lists, "Next" asks only for the names it needs, the pool is freed on leaving; the smart categories hold no earlier Home data. Open: every device step of B-865, the effect is not measured on a device; memory left in `PreviewRow.kt` and after a playlist change until Home is shown (see the task file).
