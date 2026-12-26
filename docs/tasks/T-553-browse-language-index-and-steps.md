# T-553 Browse list: language filter complete, no recomposition per step, filter choices kept

Findings S10-07, S10-09, S10-10 in `docs/audit/stage-10-movies-series.md`. All three were still right in the code of 24 December.

## Goal
- A language filter in Movies and Series shows every title that has a version in that language, also right after the start.
- A step of the cursor no longer composes the whole title list screen again.
- Coming back from a detail page does not make the same filter choices again.
Look, text, order, focus path and keys stay.

## Cause
- S10-07: the index of the language versions is built last after the start (behind Home, search and the genres). A saved language filter
  was applied without it. Nothing computed the open list again, and the language choices of that visit stayed incomplete.
- S10-09: `readRange` read the cursor position in the body of `BrowseScreen`.
- S10-10: the kept choices were only the first value; the pass over all titles (database mode: a read of every title with metadata) always ran.

## Change
- S10-07: `LangVersions.ensure()` builds the index at once when a list with a language filter needs it and none is there. The list is
  complete when it appears, so it is **never rebuilt under the cursor**; the later background build finds the index done. Builds run one
  at a time. Without a language filter nothing is built earlier and the list is not touched.
- The language choices are counted once more when the index arrives (`LangVersions.ready`). While the cursor is in the filter row
  they wait, because a new pill would move the pills behind it. Not in the database mode, which counts them from the database.
- S10-09: reading ahead (`readRange` and its two effects) moved unchanged into the small composable `ReadAhead`.
- S10-10: the choices are kept with everything they are made from (`FacetsMade`) and made again only when that changed.

## Decision: more than "same request and version" (S10-10)
The early return proposed in the finding would have lost something: a detail page can load genres or countries that were not known
before, and on return the "Genre" and "Country" filters offer them, while the genre version of the list stays the same. So the metadata map in
`MetaRepo` counts changes of genres and countries (`MetaMap`; no lock, no allocation, no Compose state). The coordinator agreed to this
change in `Meta.kt`. Only the declaration of `slim` was needed: provider info has neither genre numbers nor countries.
`BrowseFacetsDb` has the counter in its key too, otherwise a result up to 10 s old could have been kept for good.

## Affected files
`BrowseScreen.kt`, `LangVersions.kt`, `BrowseDb.kt` (one key), `Meta.kt` (one declaration, one getter), new `BrowseLangLogic.kt`,
`BrowseFacetsLogic.kt`, tests `BrowseLangLogicTest.kt`, `BrowseFacetsLogicTest.kt`.
Pull request #506 changes two other lines of `BrowseScreen.kt` (`SeriesMod.of`).

## Acceptance criteria
Steps of B-833 pass.

## Risks
- The first list with a language filter after a start waits for the index (the loading state stays longer). It is the same work as before, only
  earlier. Time on a device not measured.
- After a refresh of the same playlist the index of the old list serves until the new one is ready, as before: a version that is new in this
  refresh can be missing in a filtered list opened in that time.

## Not done
- At the first opening in the database mode the filter choices and the language choices both read the database at the same time; the kept
  result of `BrowseFacetsDb` comes too late for the second one. Existed before; a lock in `read` would halve it.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,084 tests (7 new), 0 failed, 2 skipped; debug build ok.
- Real `BrowseScreen` with remote keys (Robolectric, scratch copy, 40 invented titles in two languages, memory mode):

  | | Before | After |
  |---|---|---|
  | Saved filter for the second language, index not built | 0 titles, also after the index was built | 40 titles; the background build changes neither list nor cursor |
  | Index arrives, cursor on "Reset" | the "Language" filter never comes | filters stay in place; "Language" is there after Down |
  | `BrowseScreen` composed in 5 steps, cinema view / grid | 5 / 4 times | 0 / 0 times |
  | All app composables in 5 steps, cinema view / grid | 245 / 144 | 225 / 104 |

- Grouping 60,000 titles into versions, the main part of the index: 87 to 146 ms the first time, then mostly 15 to 40 ms, in a JVM on the
  build machine. Not measured on a device; a stick is much slower.
- Pictures before and after (30, with keys): 22 identical. The other 8 (grid, phone, first picture after "Reset filter") depend on the
  timing of the test: in four runs each, the old code alone varies between the same pictures (where the cursor starts, size of the posters before
  the next layout). One picture of the new code differed from them only in a poster at the edge that had loaded earlier. With a layout after
  every frame, as on a device, the pictures after "Reset filter" are identical (2 runs, 3 pictures each).
- behaviour-check, protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: a device, the database mode with a real playlist, a portal, the return from a detail page on the real screen (S10-10 is covered by
  JVM tests of its two classes only).

## Texts for the shared files

### CHANGELOG.md
- Movies and Series: a language filter now shows every title that exists in that language, also right after the start. Before, titles whose shown version is in another language were missing until the app had indexed the language versions, and the open list was never completed. The first filtered list after a start can take a moment longer (T-553, B-833). Not device tested.
- Movies and Series: the "Language" filter offers all languages as soon as they are known, without leaving the list (T-553, B-833). Not device tested.
- Movies and Series: a step with the remote no longer draws up the whole page again, and the filter choices are not worked out again after a detail page when nothing has changed (T-553, B-833). Not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
### B-833 A language filter is complete from the start; the title list does no extra work per step or on return (T-553)

- Expected: with a saved language filter a list in Movies or Series that is opened right after the start shows every title that has a version in that language; it does not change afterwards under the cursor. Without a filter the "Language" filter gets its missing languages while the list is open, but never while the cursor is in the filter row. After a detail page the "Genre" and "Country" filters also offer what that page has loaded.
- Marker: `if (key.lang != null) LangVersions.ensure()` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `if (kept != null && counted != kept.second) snapshotFlow { inFilters }.first { !it }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `ReadAhead(state, list, ready, gridState, listState)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `if (kept != null && kept.made.sameAs(made)) return@withContext kept` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `fun build(all: List<Item>) = synchronized(buildLock) { buildNow(all) }` in `app/src/main/java/com/ipvio/stream/LangVersions.kt`
- Marker: `private val slim = MetaMap()` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Test steps (**not device tested**, Fire TV first; a playlist with titles in several languages): 1. Movies, open a large category, set "Language" to a language that is not the preferred one, note the number of titles. Close the app completely, start it, open the same category at once: the same number, the cursor on the first title. Wait two minutes: number and cursor stay. 2. "Language" back to all, close the app, start it, open the category at once and put the cursor on "Reset": the filters do not move under it. Go down to the titles, wait two minutes, go up: "Language" offers all languages. 3. Hold Right in the cinema view and Down in the grid through a long list: posters load ahead as before. 4. Portal playlist: go to the end of a category, more titles load. 5. Open a title, go back: cursor on the title, all filters there; a genre or country that only this title has is offered.

### docs/TESTING.md
| T433 | Title list: language index, filter choices, steps (T-553): `BrowseLangLogicTest` (choices counted again only when the index arrives, a language filter with and without the index), `BrowseFacetsLogicTest` (5: only genres, countries and the original language count, removals, 5,000 random changes give the same choices as a new pass, four threads lose no change, same request and inputs). The screen itself: device only, steps in B-833 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-553 (B-833, TESTING T433): language filter complete right after the start, no recomposition of the title list per step, filter choices kept on return. Open: every device step of B-833; the waiting time for the first filtered list is not measured on a device.

## Status
Done in code, not device tested.
