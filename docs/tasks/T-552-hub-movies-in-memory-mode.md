# T-552 The Anime and Kids hub keep their movies in memory mode

Finding S10-02 (`docs/audit/stage-10-movies-series.md`).

## Goal
With "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on, the hub shows all its movies, also when the
titles are in memory (several playlists shown, a sublist, or no database).

## Cause (from the code, not reproduced on a device)
`buildHome` made the title key from the movies without the hidden ones (`movies0`) and then used it on all movies (`moviesEvery`).
`TitleYearLogic.keyFn` gave every entry it did not know the same empty key. The hidden movies are the ones the hub is made of, so all of
them in one language counted as one title and about one movie per language was left. Series and the database mode were not affected.

## Change
- New `HubMoviesLogic.movies`: the same steps as for the page Movies, with a title key made of every movie. It still runs only while
  something is hidden.
- `TitleYearLogic.keyFn`: an entry that is not in the list gets the key of its own name and year instead of one empty key for all.

The key of the page Movies and Home (register entry B-266) is unchanged.

## Affected files
`HomeScreen.kt` (one line in `buildHome` and a comment), `TitleYearLogic.kt`, `HubMoviesLogic.kt` (new); tests `HubMoviesLogicTest.kt`
(new), `TitleYearLogicTest.kt`.

## Acceptance criteria
Steps of B-832 pass.

## Risks
- Low. While something is hidden, one more title key is made over all movies, in the background, once per build of the Home data.
- One existing assertion was changed on purpose: `TitleYearLogicTest` expected the empty key for an unknown entry, which is the cause of
  this bug. It now expects the entry's own name and year.

## Test results
- Before the fix 2 of the 21 tests in the two test classes failed (`keyFnOfTheShownMovies_keepsTheHiddenOnesApart`,
  `keyFn_unknownEntry_getsItsOwnNameAndYear`).
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,847 tests, 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,829 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check clean.
- Not run: device. No pictures: look, layout and texts are unchanged, and no picture test shows a hub with this switch on.

---

# T-574 Home: "Recently added" in the background, no comparing of whole maps

Findings S9-01 and S9-02 (`docs/audit/stage-9-home.md`). Second commit on the same branch, because both are in `HomeScreen.kt`.

## Goal
Less work on the main thread while Home, Movies or Series is drawn. Same rows, same order.

## Cause (from the code, not measured)
- S9-01: the two rows "Recently added" were chosen while composing, over all movies and all series of every new list.
- S9-02: every rebuild of the Home data made a new, equal lookup by id and new, equal row maps. `remember` compares such keys title by
  title, and because it keeps the old key it did so again at every later recomposition, in up to six places for the lookup alone.

## Change
- S9-01: `buildHome` chooses both rows in the background with the same function and the same input. They arrive together with the other rows
  of the same build, so there is no moment without them.
- S9-02: the lookup by id is kept for the last list object (`ByIdCache`, freed together with the other Home caches). The row maps of a
  rebuild that changed nothing are the objects of the build before (`HomeRowsKeepLogic`, in the background). The remaining keys are
  compared by identity (`IdentityKey`).
- "Because you watched" used a new lookup by id as the sign of a new build (for example after "adult titles never on the home pages" was
  switched on). It now has a sign of its own (`HomeData.build`), so its kept result is dropped as before.

## Not done
- The "Recently added" row of the Anime and Kids hub is still chosen while composing. It covers only the titles of the hub, and in the
  background it would be missing for a frame when the hub opens from its kept result.
- In database mode the two rows are still made although the database lists replace them: they are what is shown until those arrive.

## Affected files
`HomeScreen.kt`, `HomeRowsKeepLogic.kt` (new), test `HomeRowsKeepLogicTest.kt` (new).

## Risks
- With new row maps of equal content (database lists read again) the rows are built once more; before, the old ones stayed.
- `buildHome` does a little more work in the background, and the choice of the two rows is part of the time until the first rows.

## Seen on the way, not changed
`orderedGroups` applies the user's category order and the ignored categories only when the rows are the same object as the provider
categories. For movies that is never so (`movieGlobalP` and `movieP` in `buildHome`), and for series not while adult titles are kept off the
home pages. So the Home rows by category probably do not follow the order of the category page there. From the code only, **unverified** on a
device.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,852 tests (5 new), 0 failed, 2 skipped; debug build ok.
- `HomeRowsKeepLogicTest` compares old and new result on a generated list of 30,000 titles. The two "Recently added" rows use the same
  function on the same list as before; that function has its own tests (`RecentSortLogicTest`).
- behaviour-check (1,829 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check clean.
- Pictures of Home (4 steps) and Movies (3 steps) in demo mode, before and after: same rows, order and cursor; Home differs only in clock
  and programme times. The first picture of Movies was taken during the cross-fade of the big picture: same title, another moment of the
  fade. A second run with the change gave another moment again, two runs without it gave the same one. The next two steps are the same
  except for the clock. The demo list is small and is not rebuilt, so the pictures do not show the kept maps at work.
- Not run: device. No speed was measured.

---

## Texts for the shared files

### CHANGELOG.md
- Anime and Kids hub: with "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on and several playlists shown (or a playlist without the database), the hub showed only about one movie per language. It now shows all its movies again (T-552, B-832). Not device tested.
- Home, Movies and Series: the rows "Recently added" are chosen in the background instead of while the page is drawn, and the page no longer compares the whole title list with itself after a rebuild. Same rows and order; not measured on a device (T-574, B-854).

### docs/BEHAVIOUR-REGISTER.md
### B-832 The hubs keep all their movies while they are hidden elsewhere (T-552)

- Expected: with "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on, the hub holds the same movies as with the switch off, also in memory mode (several playlists shown, a sublist, or no database). A movie in several languages is one card, remakes with different years are separate cards. Movies, Home and search still leave the titles out (B-632).
- Marker: `hubRows(HubMoviesLogic.movies(moviesEvery, { it.title }, { it.year }, { it.lang }, PrivateCats::filter, LangVersions::mergeByTitle))` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val key = TitleYearLogic.keyFn(every, title, year)` in `app/src/main/java/com/ipvio/stream/HubMoviesLogic.kt`
- Test steps (**not device tested**): 1. Two playlists shown together, TMDB key, Anime hub on, "Show anime only in the Anime hub" off: note the number of movies under "All Anime" with the switch on Movies. 2. Turn "Show anime only in the Anime hub" on: the hub shows the same movies, not one per language. 3. The same movies are missing from Movies, Home and search. 4. The same for the Kids hub. 5. One playlist in database mode: as before.

### B-854 Home rows after a rebuild: same rows, no work on the main thread (T-574)

- Expected: the rows "Recently added" of Home, Movies and Series hold the same titles in the same order as before (#125, #219) and are there together with the other rows, never later. A rebuild of the Home data for the same list (genre progress, trending, metadata index) keeps the unchanged row maps and the lookup by id. The provider rows keep following the user's category order where they did. "Because you watched" is looked up again after every rebuild, so a title that is now kept off the home pages does not stay in it.
- Marker: `if (liveCached) ByIdCache.get(all) else all.associateBy { it.id }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val newMovies = dbLists?.newM ?: data.newMovies` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `it.srcIds == becauseIds && it.build === data.build` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (new.rows === new.provider) return Groups(provider, provider)` in `app/src/main/java/com/ipvio/stream/HomeRowsKeepLogic.kt`
- Test steps (**not device tested**): 1. Open Home, Movies and Series: "Recently added" is there with the other rows, same titles as in the version before. 2. The same with an M3U list without dates and with several playlists shown. 3. Stay on Home for some minutes while genres are detected: rows, cursor and scroll position do not jump. 4. Add a favorite, a title to "My List", watch a title for a moment: each row is updated at once. 5. Switch adult titles on the home pages off and open Home again: none is left in any row, "Because you watched" included. 6. Change the category order and ignore a category for series: the rows follow as before.

### docs/TESTING.md
| T432 | Movies of the hubs while they are hidden elsewhere (T-552): `HubMoviesLogicTest` (500 movies, four of five hidden, all stay; the key of the shown movies keeps hidden ones apart; copies in several languages are one card; remakes stay two; private titles do not take the card), `TitleYearLogicTest` (key of an unknown entry). The hub on screen: device only, steps in B-832 | exists; run with Gradle in the cloud session; not device tested |
| T454 | Kept row maps of the Home data (T-574): `HomeRowsKeepLogicTest` (30,000 titles: a rebuild of the same list keeps the objects; old and new way show the same rows in the same order for every mix of changed, shared and separate maps; other titles or another order count as a change; the lookup by id is kept per list). The choice of "Recently added" has `RecentSortLogicTest`. Steps on the device: B-854 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-552 (B-832, TESTING T432): the Anime and Kids hub keep their movies in memory mode while they are hidden elsewhere. Open: every device step of B-832.
- T-574 (B-854, TESTING T454): "Recently added" is chosen in the background, unchanged Home data keeps its objects. Open: every device step of B-854, the effect is not measured; category order of the movie rows on Home (see the task file) needs a look.

## Status
Done in code, not device tested.
