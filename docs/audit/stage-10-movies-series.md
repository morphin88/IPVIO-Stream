# Stage 10: Movies, series, categories, language versions

- Read at commit `498b127f` (`audit/night-2026-12-24`). Pull request #506 read at `ef3614ca`.
- All 32 files of the stage were read completely. Not read: none. Of other files only the callers and the parts named below.
- Findings only: no build, no device, no unit test was run. "Runs" and "passes" are counted from the code. The one measured number is marked.
- Line numbers are those of the commit above; files are in `app/src/main/java/com/ipvio/stream/`.

Result: 0 critical, 3 high, 10 medium, 6 low.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S10-01 | `BrowseScreen.kt:529-532`, `406-415`, `463-475`, `655`, `712`, `799` | Bug, focus | high | The "Category" filter replaces the list but not the cursor position. `filterSig` does not contain the category, so `state.focused`, `restoreIdx` and `cur` keep the old index. When the new category has fewer titles than that index, no card carries the focus request and Down on the filters is consumed without effect: the titles cannot be reached with Down. When it is larger, the cursor lands on a title in the middle. The same uncoerced index is used when a list became shorter while a detail page was open (grid view, line 301). | Put `req.category` into `filterSig` (or do its reset in the pick), and coerce `restoreIdx` / `state.focused` to the list size. | Low. Stalker "load more" also replaces `state.req`; it must not reset the cursor, so key on the category name, not on `req`. | No (lost cursor) |
| S10-02 | `HomeScreen.kt:170`, `204-205`; `TitleYearLogic.kt:51` | Bug | high | Memory mode with "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on: the hub loses nearly all its hidden movies. The key function is built from `movies0` (without hidden titles) and then used on `moviesEvery` (with them). An unknown entry gets the key `""`, so all hidden movies of one language count as one title. | Build a second key function from `moviesEvery` for this branch only (line 170 is a register marker, B-266). `keyFn` should also fall back to the entry's own "title\|year" instead of `""`. | Low. Runs only while something is hidden. | No |
| S10-03 | `SeriesModLogic.kt:42-43`, `BrowseScreen.kt:228`, `SeriesMod.kt:44-49` | Speed, #479 | high | "Last modified" in memory looks the date up on every comparison, not once per title. One lookup runs up to three regular expressions and builds a map key. For 60,000 series in no date order that is about 1.75 million lookups. #506 does not change this. | Compute the date once per title, as `sortedByCached` does for the other sorts. | Very low: same order, stable sort. Test: old and new give the same list for a large generated one. | No |
| S10-04 | `BrowseScreen.kt:228`, `250`; `XtreamLogic.kt:155`; `SeriesModLogic.kt:42` | #479, UX | medium | #506 gives the right order in the database mode, but for a playlist loaded through the API "Last modified" and "Recently added" are then the same order, because #434 stores `last_modified` as the added date. A user who sits on "Recently added" and picks "Last modified" still sees no change. See "Issue #479" below. | Merge #506. Tell the reporter that both sorts now show updated series first. Whether the two should differ is a decision for the maintainer. | None (text) | Decision |
| S10-05 | `PlaylistStore.kt:1080-1094`, `SeriesMod.kt:27-49` | Data | medium | The date files `smod_<key>.tsv` are not deleted with the playlist, and all of them are read into one map. A `#name` file of another or a deleted playlist therefore gives its date to a series of the same name in the shown playlist. With #506 such a foreign date also wins over the right date stored with the title (`sortDate` prefers `mod`). | Delete the file in `deleteFiles`; read only the files of the shown playlists. | Low. Several playlists at once need all of theirs. | No format change |
| S10-06 | `BrowseScreen.kt:529-530`, `CategoriesScreen.kt:92`, `262`; `BrowseDb.kt:114`; `MainActivity.kt:1178` | Bug | medium | Database mode: the choices of the "Category" filter come from the category page and contain folder rows ("FR ›"). Picking one asks the database for a category of that name, which does not exist, and falls back to the titles in memory: a part of the folder, or "No results" when none of its categories is in the window. | Leave folder rows out of `siblings`, or replace a folder by its categories. | Low. The first removes entries from a menu, so it is visible. | Ask: visible |
| S10-07 | `MainActivity.kt:701`, `LangVersions.kt:87-103`, `121`; `BrowseScreen.kt:179-183`, `209`, `337-346` | Bug | medium | Memory mode: until the language index is built, a language filter drops every title whose shown version is in another language, although it has a version in the chosen one. The index is built after Home, the source index, the search index and the genre start, each followed by a calm moment (up to 60 s). The filter is saved, so it applies at once on opening. Nothing recomputes the open list afterwards, and the language choices of that visit stay incomplete (`lastLangs`). | Raise a state counter when the index is ready and use it as a key of the list and of the language choices; or build the index on demand before a language filter is applied. | Medium: the list must not be reordered under the cursor. Recompute only when a language filter is on. | No |
| S10-08 | `LangVersions.kt:13-14`, `BrowseScreen.kt:65-67`, `PlaylistStore.kt:1263-1273`, `1408-1415`; `Mem.kt:92-101` | Memory | medium | The previous list stays in memory during a reload. `LangVersions.builtFor` and `index` hold it until the next index build (queued, see S10-07); `BrowseSiblings.entries` holds every category list until the category page is opened again. `slimForReload` drops the old list exactly to make room, but these two are not in `releaseCaches` or `ScreenCaches.clear`. | Hold `builtFor` weakly and clear the index in `releaseCaches`; clear `BrowseSiblings` when the playlist changes. | Low. `Mem.trim` also calls `ScreenCaches.clear`: clearing `BrowseSiblings` there would lose the filter while the page is open. | No |
| S10-09 | `BrowseScreen.kt:382-383` | Speed | medium | On TV the whole Browse screen is recomposed at every cursor step. `readRange` reads `state.focused` in the body of `BrowseScreen`. `FocusCounter` was split off to avoid exactly this (comment at line 679). Header, chips, filter row and the `BoxWithConstraints` content run again per step; the cards themselves can skip. | Move `readRange` and its two effects unchanged into a small composable of their own. The register markers (B-232 and the paging entry) then stay as text. | Low | No |
| S10-10 | `BrowseScreen.kt:313-320`, `BrowseDb.kt:245-264` | Speed | medium | The filter choices are computed again at every return from a detail page. `lastFacets` is only the first value; the pass always runs, unlike the language choices below it, which return early. Memory mode: one pass over all titles of the list. Database mode: every title with metadata is read from the database again when the last read is older than 10 s. | Return early when `lastFacets` belongs to the same `req` and `ver`. Keep the request with it: today only `ver` is stored. | Low | No |
| S10-11 | `BrowseScreen.kt:200-211`, `168-169`, `242`; `PlaylistStore.kt:252-254` | Speed | medium | The filter test runs in full for every title when no filter is set: two metadata lookups and the year key split and parsed twice (four short strings) per title. In a database pass the ignored and private categories are also checked with a list of one title, so `IgnoredGroups.filter` makes a map per title and loses its "once per category". 60,000 times per opened list or changed sort. | Parse the range once in `keepOf`; skip the tests that are off; use `IgnoredGroups.isIgnored` or keep the category result across titles. | Low; compare old and new on a generated list. | No |
| S10-12 | `BrowseScreen.kt:352-366`, `487` | UX, speed | medium | While a new sort or filter is computed, the old list and its count stay with no sign of work ("Loading …" shows only on the first load). The computation does not check for cancellation, so each further choice starts another one beside it. With S10-03 this is the "nothing happens, even after waiting" of #479. | Check for cancellation inside the passes (database pass: per block of 500). A sign of work is a visible change. | Low for the cancellation | Sign of work: ask |
| S10-13 | `LangFilter.kt:76-87`, `PlaylistStore.kt:3514-3516` | Bug | medium | A language choice made while a playlist loads is tried 60 times at 0.5 s, then dropped without a message. If the load takes longer than about 30 s after the choice and has already read the old choice, the setting shows the new languages and the lists the old ones until the next load. | Wait for the end of the load instead of counting tries. | Low. Keep the check that the playlist still exists. | No |
| S10-14 | `BrowseScreen.kt:123-127`, `Store.kt:135`, `StudioPages.kt:143` | Bug | low | "Last modified" can be the global default sort and is then used for movies too, although the sort list hides it there (the first entry is marked instead). Database mode: every card of "All movies" is read for an order the index already has. Memory mode: a movie with the name of a series takes that series' date. The category pages handle this (`CatSortLogic.effective`); `defaultSort` does not. | Fall back to "Recently added" for movies in `defaultSort`, as `CatSortLogic` does. | Low | No |
| S10-15 | `SeriesMod.kt:11`, `18-36` | Memory, race | low | The date map (one text key per series, server address included) is kept for the whole run and is not freed on low memory. A read that overlaps with `save` can store the old map after `cache = null`; it then stays until the next save. | Free it in `Mem.trim`; use a counter to drop a stale read. | Low | No |
| S10-16 | `CategoriesScreen.kt:455-460` | Speed | low | `prev` ends with `filterNot` outside `remember`, so every recomposition of the category list creates a new poster list and the grid content is set up again. At most 40 titles. | Move the filter into the `remember`. | Very low | No |
| S10-17 | `CategoriesScreen.kt:83-96`, `193`, `210` | Speed | low | The folder view (pattern pass over all category names, copy of the title lists of all folders) is built while composing, on the main thread, on the first visit after every rebuild of the Home data. Kept afterwards (T-069). | Build it together with the page's data in `catReqOf`. | Medium: folder restore (T-329, T-360) reads it on the first frame. | No |
| S10-18 | `CategoriesScreen.kt:551-556`, `StalkerMore.kt:57-73`, `102-107` | Speed | low | Every visible category row scans all open portal categories under a lock at each recomposition, and copies its ids once titles were loaded later. The first call reads the state file on the main thread. Stalker only. | Compute totals once per state of `StalkerMore`; read the file in the background. | Low | No |
| S10-19 | `BrowseLang.kt:20`, `LangMergeLogic.kt:14-19`, `BrowseScreen.kt:141`, `172-213` | Tech debt | low | `BrowseLangPrefs.available` has no caller. The KDoc of `grouper` stands twice, once above `normKey`. `yearOf`, `inLanguage`, `ofSource` and `filterAndSort` are pure but private in the screen file, so no JVM test covers them. | Remove, move, and take the filter into a `*Logic.kt` file together with S10-03 and S10-11. | Very low | No |

## High findings in detail

### S10-01 Down is dead after a change of category

Input: open a category with many titles from the category page, move to title 40, press Back (focus goes to the filters), choose a category with 30 titles in the "Category" filter.

1. The pick sets `state.req` and `state.genre = null` (`BrowseScreen.kt:529-532`). `state.focused` stays 40.
2. `filterSig` (line 406) lists sort, rating, years, genre, country, source and language. None changed, so the effect that sets `state.focused = 0` and scrolls to the start (408-415) returns at once. `ready` stays true, because `produceState` keeps the old list until the new one is there; the focus effect (386) does not run either.
3. The focus request sits on the card with `idx == state.focused` (grid, line 655) or `idx == cur` (cinema view, line 799). `cur` is limited to the list size only when it is created, and that happens again only when `jumpTick` changes (line 712). With 30 titles no card has the index 40.
4. Down runs `toTitle()` (463-469): the request fails, the list scrolls to its end, and it tries for another 600 ms on the same missing index. `downKey` returns `true` in every case (473), so the normal focus search does not run.

Nothing else catches it: another sort or filter resets the index, and Back leaves the screen. Whether the way through the sidebar (Left, then Right) reaches a title was not checked: **unverified**. In the cinema view (the default) the part below the row also keeps showing the title of the previous category, because `list.getOrNull(40)` is null.

### S10-02 The Anime and Kids hub lose their movies

Input: memory mode (several playlists shown, a sublist, or no database), TMDB key, the hub on, "Show anime only in the Anime hub" on.

1. `buildHome` takes the hidden titles out: `movies0 = HubHide.filter(moviesEvery)`.
2. `titleKey` is `TitleYearLogic.keyFn(movies0, …)` (line 170). It looks entries up by identity and returns `""` for one it does not know (`TitleYearLogic.kt:51`).
3. Because something is hidden, the sizes differ and `hm` is built from `moviesEvery` (204-205): `firstPerKey(moviesEvery) { titleKey(it) + "|" + it.lang }`. Every hidden movie has the key `"|<language>"`, so one per language is left. `mergeMovies` then merges by the same empty key.
4. `hm` becomes `hubMovies` and goes to `SmartCatTitles.hub` (536). In memory mode `buildAnime` and `buildKids` match only this list.

The hidden movies are the titles the hub is made of, so its movie part shrinks to about one title per language, contrary to B-632 ("The hubs still show them"). Series are not affected (`LangVersions.merge` uses `Item.mk`). In the database mode the hub reads its titles from the database and is correct. The register says that the filtering has no test and was not tried on a device.

### S10-03 The sort looks up the date on every comparison

`sortNewestFirst` ends with `sortedByDescending(modOf)`. The Kotlin function calls the selector for both sides of every comparison. `modOf` is `SeriesMod.of(item)`: for a series with a placeholder address `lazyUrls` matches the address pattern and `of` matches it again; otherwise, or when the ID is unknown, `nameKey` runs two replacements and a tag check over the title.

How often, counted with a plain Java program that uses the same sort algorithm (host, not a device):

| Series | Lookups, dates in no order | Lookups, already in date order | Needed |
|---|---|---|---|
| 5,000 | 110,298 | 9,998 | 5,000 |
| 10,000 | 240,646 | 19,998 | 10,000 |
| 60,000 | 1,751,454 | 119,998 | 60,000 |

- The right column applies to API lists since #434, because the first sort by added date already gives the final order.
- The full cost applies to lists from `get.php`, which carry no added date. #506 sends logins whose API answers 401 or 403 back to `get.php`, so it makes this case more common.
- The database mode is not affected: `runPass` computes the key once per title.

The reporter of #479 describes the older version as working, "although the loading time was quite long". That fits this cost, but it is not proven for that playlist.

## Issue #479: is the fix in #506 complete?

The date on its way, checked step by step:

| Step | Code | Result |
|---|---|---|
| Answer of `get_series` | `XtreamLogic.seriesOf`, field `last_modified` | read as seconds, 0 when missing or no number |
| Date file | `XtreamApi.writeSeries` to `SeriesMod.save` (`PlaylistStore.kt:1770`, `2020`) | by series ID, both ways of loading |
| List text | `XtreamLogic.lazyEntry`, `added="…"` (#434, in `dev` since 21 Dec, not in 1.5.8) | present |
| Parser | `Models.kt:796`, `852` | newest value of the series' entries |
| Cache and database | `PlaylistCacheIO.kt:150`, `187`; `CatalogWriter.kt:133` | stored and read back |
| Sort in memory | `filterAndSort`, `SeriesMod.of` by ID | right before and after #506 |
| Sort in the database mode | `runPass` with `Catalog.cardsByRow`: cards without episodes | **cause of #479**: no episode, no address, no ID, so every date is 0 and the start order stays |
| The same with #506 | `sortDate(SeriesMod.of(it), it.added)` | right: the date comes from the row |
| Lists from `get.php` | `SeriesMod.fetchByName`, match by title | right in both modes; the title is in the row |

**Verdict: the cause is found and the order is right with #506, also for a large list in the database mode. As an answer to the report it is not complete:**

1. The playlist must be loaded once with the new version. A database written by 1.5.8 holds 0 for every series. #506 and the answer in the issue say so.
2. For API lists the result is the same order as "Recently added" (S10-04). Going from one to the other still changes nothing on screen, which is what the reporter described. Both show updated series first.
3. The slow lookup in memory mode stays (S10-03), and so does the missing sign of work (S10-12).
4. A leftover date file of another playlist can override the right date (S10-05).
5. The new test covers `sortDate` alone. No test runs the database pass with cards that have no episodes, which is the case that failed.

Recommendation: merge #506 as it is, then S10-03 and S10-05 as one small follow-up in `SeriesModLogic.kt`, `SeriesMod.kt` and `PlaylistStore.deleteFiles`.

## Checked, no finding

- **Duplicate keys in lazy lists:** category rows, tiles, category posters and filter chips have unique keys. The Browse grid and the cinema row have none on purpose (TECH-DEBT 26).
- **Filters and sorts while composing:** the Browse list, filter choices, language choices and category posters are computed in the background. Exceptions: S10-16 and S10-17.
- **Language merge** (`LangMergeLogic.merge`, `versions`, `BrowseDbLogic.select`, `cardCounts`): one language per title, preferred language first, order kept, and the same list object when nothing is merged. The only wrong result found comes from the caller (S10-02).
- **Limits of kept lists:** `CatFolderCache` 2, `CatPreviewCache` 24 lists of 40 titles, database pages 12, `LangVersions.dbIndex` 300. Without a limit: S10-08 and S10-15.
- **Year, rating and category order logic, season merge, series keys, country tags, collection rules:** no wrong result found.

## Known, not reported again

- A new list object restarts all list jobs (T-520); Home is rebuilt for genre progress (T-521).
- Database mode: a film with and without a year shows twice, and one TMDB id under two names shows as two cards, because `merge_key` is title and year (TECH-DEBT 27).
- The category column does not slow down a held key (TECH-DEBT 25e).
