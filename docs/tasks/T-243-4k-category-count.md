# T-243 – 4K movie category shows fewer titles than Settings (issue #220)

**Status:** option B implemented: the in-memory path (`HomeScreen.kt`) and the database path (`BrowseDbLogic.kt`, `BrowseDb.kt`, same rule per category, no storage format change). "All movies" and the stored order of the whole kind keep the whole-playlist rule. Device test pending. Implemented: option A (in-memory path, in `HomeScreen.kt`) with the rule "the same title appears at most once per list". Option B (database mode) and Q3/Q4 as recommended (kept as they are) are not yet confirmed by the maintainer.

**Status:** in-memory path implemented (`HomeScreen.kt`, B-261, device test pending). Follow-up 12 Dec, steps 1 and 2 done in memory (`TitleYearLogic.kt`, B-262, T85); database mode still open (needs approval). Database mode (large playlists) not changed: follow-up, see Open questions. Implemented: option A (in-memory path, in `HomeScreen.kt`) with the rule "the same title appears at most once per list". Option B (database mode) and Q3/Q4 as recommended (kept as they are) are not yet confirmed by the maintainer.
**Branch:** `claude/issue-220-4k-count`, from `dev` (1ff60c7). No pull request.
**Issue:** #220 "Bug: 4K movie category shows 65 titles in Categories, but 619 in Settings".

## Goal

In Movies > Categories, a provider category shows the titles that Settings > Genres & categories > Show and hide categories counts for it. For the reported "4K" category: 619 titles, not 65.

## Which count is right

- **Settings (619)** counts every raw playlist entry of the category (`SettingsHub.kt`, `CategoryFilterSection`, from `PlaylistStore.unfilteredChannels()`). It includes HD and 4K copies of one title and titles that are also in other categories.
- **Categories (65)** counts what the list shows: one entry per title and language, dropped over the **whole playlist**. A title is kept only in the first category that lists it (playlist order). A 4K category usually repeats titles that earlier categories already list, so most of its entries are dropped there.
- **Reporter's evidence:** with all other categories disabled, all 619 titles become browsable; enabling all categories changes nothing. So inside the category there is no further duplicate, and the 619 are the titles the category holds. The mechanism below explains both numbers.
- **Conclusion:** per category, a title must be counted (and listed) in every category that holds it. Duplicates are dropped only inside one category. The global rule stays right for "All movies", home rows and Top lists (one card per title, T-099).

**Unverified:** the reporter's playlist is not available here. The numbers 65 and 619 are explained by the mechanism, but not checked against that data.

## Cause (read from the code)

1. `app/src/main/java/com/ipvio/stream/HomeScreen.kt:145`: `val moviesAll = PlaylistLogic.firstPerKey(movies0) { it.mk + "|" + it.lang }`. `firstPerKey` (`PlaylistLogic.kt:12`) runs over all movies, not per category.
2. `HomeScreen.kt:152`: `val movieP = mergeGroups(providerGroups(moviesAll))`. The provider categories (`movieP`) are built from that list. `CatReq` gets `imported + prov` (`HomeScreen.kt` `catReqOf`).
3. `CategoriesScreen.kt:448`: the count of a category row is `countOf(e.first) ?: ... ?: all.size`, where `all` is the category's list after step 1 and 2.
4. **Database mode** has the same rule: `BrowseDbLogic.kt:275` sets `dup` for a movie whose title and language already appeared earlier in its merge group (merge group = title, across categories). `BrowseDbLogic.kt:178` (`cardCounts`) and the list read skip such rows, so the per-category counts are also global.
5. Why it shows up on a 4K category: the provider lists the same titles in several categories, and the order decides which category keeps them. Ignoring other categories changes the order, so the same titles then appear in 4K (issue: "disabling all other categories makes all 619 titles browsable").
6. Settings counts raw entries (steps 1 and 2 are not applied there), so it shows 619.

No Android-specific cause. The 4K tag is not the filter: the quality words (`Models.kt` `levelOf`, `ParseFastLogic.qualityLevel`) only label the copies and do not drop titles.

## Affected files (plan)

Approval needed before any of these changes:

| File | Change | Reason |
|---|---|---|
| `app/src/main/java/com/ipvio/stream/CategoryTitlesLogic.kt` | new, pure (done) | per-category rule, no Android imports |
| `app/src/main/java/com/ipvio/stream/HomeScreen.kt` | done: `movieP` from the per-category rule; `movieGlobalP` keeps the old rule for the home rows (`rowMP`). Series are not changed: `seriesP` has no cross-category drop | category lists and counts |
| `app/src/main/java/com/ipvio/stream/BrowseDbLogic.kt` and `Catalog.kt` | database mode: duplicate flag per category, computed at query time from the category id (see option B) | same count and list in database mode |
| `docs/BEHAVIOUR-REGISTER.md` | done: entry B-261 with markers | CLAUDE.md 7a |
| `docs/TESTING.md`, `CHANGELOG.md` | T84 (done), entry for the change | CLAUDE.md 7, 17 |

Not changed: "All movies", home rows (by genre and by provider category), Top lists, Auto genres (`ipvioGroups`), Settings counts, stored data, cache and database format, preference keys, database mode (`BrowseDbLogic`, `Catalog`).

## Options

- **A (in memory only):** change `movieP` and `seriesP` in `HomeScreen.kt`. Small, no storage change. Database mode keeps the old count, so the bug stays on large playlists.
- **B (recommended):** A plus the database path. The flag is computed at query time per category, from the category id that `cardCounts` already receives. No storage format change, no database rebuild. Needs the test in `BrowseDbLogicTest`.
- **C:** change the database write pass to store a per-category flag. Storage format change: needs approval under section 6 and a rebuild of every stored database. Not recommended.

## Decisions for the maintainer

- **Q1 (required):** approve the visible change: a category lists every title it holds, so some categories grow and a title can appear in several categories.
- **Q2:** option A or B. Recommended: B, because large playlists use the database and would keep the bug.
- **Q3:** Auto genres (`ipvioGroups`) keep the global rule (one card per title per genre). Recommended: keep it in this task.
- **Q4:** Settings keeps raw entry counts. Recommended: keep them. A category with HD and 4K copies of one title can show fewer titles in Categories than the Settings count. Relabelling Settings is a separate task.

## Acceptance criteria (after approval)

- Movies > Categories > "4K" (and any category that repeats titles) shows every title it holds; the count equals the number of distinct titles in that category, per language.
- A title in two categories appears in both; a title twice inside one category appears once.
- "All movies", home rows and Top lists still show one card per title.
- Settings > Show and hide categories is unchanged.
- The same holds in database mode (option B).
- Register entry B-261 with markers; `behaviour-check.sh` 0 missing; CHANGELOG entry; TESTING T84 plus the database test.

## Tests

- **Done:** `app/src/test/java/com/ipvio/stream/CategoryTitlesLogicTest.kt`, 6 cases, including the issue case (3 titles in FR, 5 in 4K with 3 shared: old rule keeps 2 in 4K, per-category rule keeps 5). 6/6 run with kotlinc 2.0.21 and JUnit 4.13.2. `PlaylistLogic.kt` compiled with a compile-only `StalkerLogic` stub (outside the repository, scratchpad only). Not run with Gradle.
- **Database mode (follow-up):** a database-side test for the per-category flag, in the style of `BrowseDbLogicTest`.

## Risks

- More titles in some categories: users may see a longer list and new counts. This is the intended fix, but it is visible, so it is approved first.
- Database mode: wrong category id in `cardCounts` would shift counts. Test it with the database test before any device test.
- Performance: per-category dedupe is one pass with a set of (category, key) pairs, the same cost as today. **Not measured on a device.**
- Auto genres and "All movies" keep the old behaviour; they can still show a title once where its category shows it twice. This is intended.

## Device test steps (after approval, maintainer)

Use a playlist that has a 4K category repeating titles of other categories.

1. Settings > Genres & categories > Show and hide categories > Movies: write down the count of the 4K category (e.g. 619).
2. Movies > Categories (list view) > 4K: the count should now equal the number of distinct titles in that category. Titles that also appear in another category are listed here too.
3. Open the same title from the other category: the detail page and the source choice are unchanged.
4. Movies > All movies: each title once, as before. Home rows and "Top rated": unchanged.
5. Settings > Show and hide categories: the numbers are the same as in step 1.
6. Disable all other categories, then check the 4K count: it stays the same.
7. Repeat steps 2 and 4 with a large playlist in database mode (the app uses it above a size limit).
8. Series (unchanged by this task): Series > Categories: the counts match the earlier build.

Record: playlist size, database or not, counts before and after. Mark B-261 as device tested only after these steps pass.

## Not run

Gradle (no Gradle here), Android lint, the Android compile of the changed files, the database test, device tests (all steps above).

## Open questions

- **Database mode, option B: done** (maintainer approval, 12 Dec). Category lists, counts and previews use the first entry per title and language inside the category (`CategoryTitlesLogic.keepFirstPerLanguage`). Still open: `BrowseDbLogicTest` in CI, and the device test of step 7 below.
- **Same title, different years:** the merge key contains the year (`Item.mk`). If a provider gives one title two different years in one category, it stays twice, as it does in "All movies" today. Not verified on a real playlist.
- Q2 (option B for database mode) is open. Q1 is covered by the maintainer's request for the change. Q3 and Q4 are implemented as recommended (Auto genres global, Settings raw counts); the maintainer has not confirmed them yet.
- Whether the reporter's playlist gives 619 distinct titles in 4K (ask for: playlist type, device, category name, and a count of distinct titles per category).

## Follow-up 12 Dec: "All movies" must also show each title once

**Maintainer decision:** a title is the same title when its normalized name and its year are the same. An entry without a year counts as the same title as that title's entry with a year. Remakes with two known, different years stay separate.

**Found in the code (not yet changed):**
- "All movies" (`HomeScreen.kt`, `movies = LangVersions.merge(...)`) merges by `Item.mk` = kind + lowercased title + year. The same title with another or a missing year therefore appears twice. `LangMergeLogic.grouper` only normalizes dashes and spaces.
- The database mode has the same key (`merge_key`, `BrowseDbLogic` `MergePass`).
- `LangVersions` is also the index of the language versions on the detail page (`versionsOf`, `others`, `inLang`). Changing its key changes which languages a title offers. That is why this needs its own careful step.

**Scope for the next session:**
1. Pure key function: normalized title + resolved year (an entry without year joins the only known year of its title; with several known years it stays on its own). Test in `CategoryTitlesLogicTest` or a new `TitleYearLogicTest`.
2. Use it for the merge key of the movie lists (in memory first), keeping one entry per language inside each title, so detail-page language versions still work.
3. Database mode: same key in `merge_key` or at query time; this needs approval because it touches the stored format.
4. Device test: "All movies" and a provider category: search for the same title with a year and without a year; no title twice; remakes with different years both present; detail page language switch still works.

### Follow-up 12 Dec: result of steps 1 and 2 (branch `claude/issue-220-4k-count`)

- **Step 1 done:** `app/src/main/java/com/ipvio/stream/TitleYearLogic.kt`, pure. Key = normalized title (`LangMergeLogic.normKey` of the trimmed, lower-case name) + resolved year. Year 0 or null is "no year". A year-less entry takes the only known year of its title, found over the whole playlist. With several known years it keeps the key "no year" of its own. Test `app/src/test/java/com/ipvio/stream/TitleYearLogicTest.kt`, 14 cases, 14/14 with kotlinc 2.0.21 and JUnit 4.13.2.
- **Step 2 done (in memory):** `HomeScreen.kt` builds `titleKey` once over all movies. `moviesAll` (global list, "All movies", counts, home-row base) and `movieP` (per category, `CategoryTitlesLogic.firstPerKeyInGroup`) use it. The merge of the movie lists is `LangVersions.mergeByTitle` (new, `LangVersions.kt`), which calls `LangMergeLogic.merge` with the title key and keeps the TMDB identity grouping. `movieGlobalP` (home rows) uses the same merge. Series are unchanged.
- **Not changed:** `LangVersions` index (`others`, `inLang`, `langsOf`, `versionsOf`) and `LangMergeLogic` keys. Database mode (`merge_key`, `BrowseDbLogic`, `Catalog`), search (`SearchScreen.kt` still uses `Item.mk`), `HomeDb.kt`/`HomeDbLogic.kt` (database window).
- **Open: detail page (LangVersions).** A year-less copy and a copy with a year are one card now. The detail page finds other languages by `Item.mk`, so the other copy's language may not be offered when the shown copy has another year. Same-year versions work as before. Needs a decision: extend the `LangVersions` index to the title key (touches the index build, approval advisable) or accept the gap.
- **Side effect:** the count that gates automatic genres (`moviesAll.size`) can drop where titles were duplicated across years. Intended, not measured.
- **Checks run:** kotlinc 2.0.21 + JUnit 4.13.2: `TitleYearLogicTest` 14/14; `CategoryTitlesLogicTest` unchanged (6/6 earlier). Parse-level check of `HomeScreen.kt` and `LangVersions.kt`: no syntax error (type errors only, Android classes not on the classpath). `behaviour-check.sh`: see the report. **Not run:** Gradle, Android lint, device.
- **Device test steps (maintainer):** 1. Find a title that the playlist lists once with a year and once without (search for it in "All movies"). 2. "All movies": one card for it. 3. Movies > Categories > the category that holds both copies: one card. 4. Open the card: the source list shows the versions it has (check the open point above). 5. Two remakes with different years (e.g. "Dune" 1984 and 2021): both cards. 6. Home rows and Top rated: one card per title. 7. Settings > Show and hide categories: numbers unchanged (raw counts).
