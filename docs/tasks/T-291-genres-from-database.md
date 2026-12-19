# T-291 – Automatic genres and genre rows read from the database (plan first)

Follow-up of [T-288](T-288-small-start-window.md), decision 2 of the maintainer (14 Dec 2026).

## Goal

Automatic genres and the genre rows work for lists with more than 60,000 movies and series (today off above `Classifier.MAX_TITLES`, `HomeDbLogic.genresAllowed`), by reading them from the playlist database. For a list that fits memory the genre results equal the in-memory path (JVM test).

## Affected files (expected; verify)

`HomeScreen.kt` (`buildHome`, `genresOk`, `ipvioGroups`), `HomeDbLogic.kt`, `HomeDb.kt`, `Store.kt` (`Classifier`), `Catalog.kt`, `CategoriesScreen.kt` (message about the limit), possibly `BrowseDb.kt`.

## Rules

- **Plan first, no implementation before the maintainer's approval** (CLAUDE.md section 7).
- No storage format change without asking first: if the database needs a new column or index for genres, stop and ask.
- Same genre results as the in-memory path for a list that fits memory (JVM test with a generated list).
- Depends on T-288. Own session (Sonnet, effort medium).

## Plan (14 Dec 2026, read in the code at `dfc6c331`; no code changed)

### What the code does today (verified)

- The automatic genres are **not in the playlist database**. They come from TMDB metadata per title: `Genres.categoriesOf(MetaRepo.cached(item))` (`Store.kt`), grouped by `ipvioGroups(list)` (`HomeScreen.kt:98`); a title without metadata falls into "Sonstige". The metadata is stored per title key (`Item.mk`) in the metadata index (`Meta.kt`, `loadIndex` / `saveIndex`, in memory as `slim` / `mem`), not in `pl_<key>.db`. So "read the genres from the database" cannot mean a genre column that exists: **the playlist database has no genre data**.
- The 60,000 limit (`Classifier.MAX_TITLES`) has two reasons, named in its KDoc: (1) `Classifier.run` asks TMDB for every title (hours, `MetaRepo.basic` + `fillCountry`, one batch after the other), (2) `ipvioGroups` and `buildHome` work on the whole in-memory list. The limit is checked in four places: `Classifier.restart` (`dbVodTotal`), `Classifier.run`, `HomeScreen.buildHome` (`genresOk`, `HomeDbLogic.genresAllowed`) and the explanation page `AutoGenresOff` (`CategoriesScreen.kt:703`).
- The database mode already has the tool for "titles with metadata over the whole database": `MetaRepo.knownKeys()` (every title key that has metadata) and `Catalog.byMks(keys)` (every entry of those titles by `merge_key`, existing index `item_mk`), used for the Top lists (`HomeDb.lists`, E22). The Top lists run on the same rule: only titles with metadata can be in them.
- Consequence: (2) is solvable without a storage change by the same pattern; (1) is not solved by reading from the database, because a title gets a genre only after TMDB was asked about it. For a list above 60,000 titles the detection would take hours (T-233) unless it works on a bounded set.

### Design (recommended)

1. **Pure logic, shared by both paths** (new `GenreLogic.kt`, no Android imports): `groups(items, categoriesOf)` = today's `ipvioGroups` (order: Anime, Animation, then by size, "Sonstige" last). `ipvioGroups` calls it. JVM test: a generated list (titles with a fake metadata map) gives the same groups through the memory call and through the database call (complete groups of the known keys, in playlist order), for a list that fits memory. This is the acceptance test of the task.
2. **Detection target in the database mode** (`Classifier.restart` / `run`): above 60,000 not "every title", but a bounded set: the titles of the window (newest per kind + the user's titles), newest first, at most a limit (`GENRE_TARGET`, proposal 6,000; **the number of TMDB requests per title and the daily limit are unverified**, to be read from T-233's Diagnostics line "genre detection end" on the Fire TV). Lists up to 60,000 keep "every title" as today. The detection stays a background pass with the existing calm rules (`CalmLogic`, `DevicePerf`).
3. **Genre groups from the database** (above 60,000 only): `HomeDb`-style background step: `MetaRepo.knownKeys()` → `Catalog.byMks` → filter as the in-memory list (`shownFilter`, private categories, parental control) → `GenreLogic.groups`. Result as a state like `dbLists` in `HomeScreen`; `buildHome` takes `genresOk = true` for the database mode when the pass has a target; the genre rows (`mg:` / `sg:`, first three) and the categories page "Auto genres" use the result. Titles without metadata are **left out** of the groups (no "Sonstige" over a list that was never fully detected); "Sonstige" stays as today for lists up to 60,000.
4. **Genre list pages** (`BrowseReq` for a genre): the titles of the group as a list (bounded by the target, so by `GENRE_TARGET` plus the user's titles), no paging from the database. No change to `BrowseDb`.
5. **Texts:** `AutoGenresOff` no longer says "limit 60,000" for the database mode; it says that genres cover the newest titles. New or changed UI texts are German keys with translations in every `Dict*.kt` (CLAUDE.md section 5 and the pre-release check): a maintainer decision.
6. **Memory:** the group lists hold at most about `GENRE_TARGET` items (about 3.6 MB at 600 B each); the whole-list work of `ipvioGroups` over 220,000 titles never runs.

### Subtasks (one session each, after approval; depend on T-288)

| Id | Content | Approval |
|---|---|---|
| T-291a | `GenreLogic.kt` (extracted from `ipvioGroups`) and the equality test | no (no visible change) |
| T-291b | `Classifier` target set above 60,000 (`GENRE_TARGET`), Diagnostics line with target and requests | yes (TMDB request volume) |
| T-291c | genre groups from the database for Home rows and the categories page, `genresOk` rule | yes (visible: genres appear for large lists) |
| T-291d | texts of `AutoGenresOff`, translations, register, CHANGELOG | yes (new UI text) |

### Not needed / not planned

- No storage format change, no new column, no new file, no new key: the plan uses existing data (metadata index, `item_mk`). **If a later step finds that it needs one (for example a genre column to page genre lists from the database), it stops and asks first.**
- No change to the provider categories, to Live TV genres (T-277) or to the 60,000 rule for lists that fit memory.

### Risks

- The genre rows of a very large list show only the detected part (newest titles first); a title the user knows may be missing until its turn. Honest wording on the page is part of T-291d.
- TMDB request volume: bounded by `GENRE_TARGET`; the rate and the key's daily limit are **unverified**.
- A title is grouped by its first matching entry (`merge_key` group); movie dedupe rules differ in the database path (T-243): the equality test covers the rule that `HomeDbLogic.rows` already applies.
- `knownKeys()` also returns provider info keys (`P|`): they carry genres of the provider, not TMDB; the in-memory path groups them the same way (`MetaRepo.cached` returns them). Same result; noted so the test covers it.

### Decisions for the maintainer

1. **Coverage above 60,000:** newest titles only, bounded by `GENRE_TARGET` (recommended, proposal 6,000), or every title in the background over days (not recommended: hours of TMDB requests, battery and network on a TV box).
2. **"Sonstige":** left out above 60,000 (recommended) or shown with the undetected titles.
3. **UI text** of the explanation page and its translations (T-291d).
4. Go for T-291a now (no visible change), the others after the Fire TV measurement of the genre pass (G1).

## Maintainer's answers (14 Dec 2026: "recommended, all")

1. Above 60,000: the newest titles only, bounded by `GENRE_TARGET` (proposal 6,000). 2. "Sonstige" is left out above 60,000. 3. The new text of the explanation page and its translations: as proposed in T-291d. 4. T-291a now; T-291b to T-291d after the Fire TV measurement of the genre pass (G1).

## T-291a done (14 Dec 2026)

- New `GenreLogic.kt` (pure, generic over the title type): `groups` is the rule `ipvioGroups` had (Anime, Animation first, then by size, "Sonstige" last), `groupsOfDetected` is the same without undetected titles (for T-291c). `ipvioGroups` in `HomeScreen.kt` now calls `GenreLogic.groups`; its result is unchanged, so no visible change and no register entry (B-261/B-262-style genre entries are untouched; the markers still exist).
- `GenreLogicTest` 6/6 with kotlinc 2.0.21 and JUnit 4.13.2: groups, order, list order kept, the equality test (2,000 generated titles: memory path equals the database path of complete groups of the detected titles, also the key order), undetected titles left out, empty list. The `HomeScreen` call is compiled by CI: `build.yml` run 49398693517 on `e514ddc6` green.
- Next: T-291b (needs the maintainer's go and the G1 measurement).

## T-291b done (14 Dec 2026)

- The maintainer asked to continue before the Fire TV measurement G1; `GENRE_TARGET` is therefore a constant with the proposed value 6,000 (`ClassifierLogic.GENRE_TARGET`). The TMDB request rate and the key's daily limit stay **unverified**; the new Diagnostics line and the existing "end" line give the numbers for G1.
- `ClassifierLogic.target` (pure, generic): up to `MAX_TITLES` (or unknown total) the list is returned unchanged; above it the target is every title whose id is a user reference (`PlaylistStore.userRefIds`, the existing `userRefs`, only made `internal`) plus the newest 6,000 others (`added` descending, 0 last, stable), sorted per kind (series before movies as before) newest first. `Classifier.restart` no longer returns above 60,000 and passes the target to `run`; `run` is unchanged (its own `supported(items.size)` check holds for the bounded target). The target is taken from the titles in memory, which for a list above 60,000 is the small start window (T-288: newest 3,000 movies, 2,000 series, user titles), so in practice it is at most about that window; the limit 6,000 only bites if the window is larger.
- Diagnostics line "Genre detection target: n of total titles, r TMDB requests so far" (numbers only).
- Visible: the badge "Detecting genres" and TMDB requests now also run for these lists. Genres are stored but not shown (`genresOk` unchanged, T-291c). Register B-297.
- Not done (other subtasks): genre groups from the database, `genresOk`, texts.
- Tests: `ClassifierLogicTest` 13/13 (7 new) with kotlinc 2.0.21 and JUnit 4.13.2. CI: `build.yml` run 49400259701 on `6fb6238c` green.

## T-291c done (14 Dec 2026)

- `HomeDbLogic.genresFromDatabase(dbTotal, max)` (true only for a database list above `Classifier.MAX_TITLES`) and `HomeDbLogic.genreGroups` (the Top lists' steps `rows`, then `GenreLogic.groupsOfDetected`: titles without a genre left out, no "Sonstige"). `HomeDb.lists` gets the parameter `genres` and reads the groups from the same `MetaRepo.knownKeys()` -> `Catalog.byMks` -> `shownFilter` result as the Top lists (one database read for both), so the genre groups are built in the background step `dbLists` of `HomeScreen`. `HomeDb.genres(kind, noAdult)` gives the groups for the categories page when the Home lists are not at hand.
- `buildHome`: `genresDb` (new `HomeData.genresDb`) is set for that case and `genresOk` is true for it; the in-memory `ipvioGroups` is not run over the small window for it. Home rows (`mg` / `sg`, the first three) and the Movies / Series tab rows take the database groups when `dbLists` holds non-empty ones, else the provider rows as before. `catReqOf` (categories page "Auto genres") uses the cached Home lists or `HomeDb.genres`. A genre list page is `BrowseReq(group, titles, ...)` without `db`, as before: the group's titles as a list.
- Lists up to 60,000 are unchanged (same code path; `genresDb` false). No storage change, no new file or key, no new dependency, no UI text, no composition work that depends on the list size (the work is in the `produceState` background step and in the suspend function of the categories click).
- **Text of the page (for T-291d, not changed):** `AutoGenresOff` (`CategoriesScreen.kt`) is shown when no genre group exists. For a list above 60,000 it still says "the limit for automatic genres is 60,000" (and counts only the titles in memory); that is wrong for these lists. The key text and its translations stay for T-291d.
- Known limits: the groups hold every detected title, not only the 6,000 of the target (the metadata index may also hold titles of earlier detections); the movie rule is the database rule (`merge_key`, T-243), the same as the Top lists; a title without metadata is not in any group until its turn.
- Tests: `HomeDbLogicTest` 3 new (limit rule; database groups equal the memory groups of the detected titles for movies and series, adult filter on and off, 8 generated lists, group order included; empty without detected titles), run 3/3 with kotlinc 2.0.21 and JUnit 4.13.2 against a scratch `Item` stub. CI: `build.yml` run 49402054316 on `c05c3156` green (compiles the `HomeDb` / `HomeScreen` wiring and runs all unit tests). Check scripts: behaviour-check 878 markers, 0 missing; protected-check no change; english-check no German word; ui-check 0 over baseline.
- Measurement for the Fire TV session (G1): the Diagnostics line "Home (database): Top lists from ..." (time of the combined read; compare with the time before this change), time from Home to the first genre row, the heap after the genre rows.

## T-291d done (14 Dec 2026)

- `AutoGenresOff` (`CategoriesScreen.kt`): for a database list above `Classifier.MAX_TITLES` with a TMDB key (`HomeDbLogic.genresFromDatabase`) the page shows the existing heading "Genres werden erkannt" (already translated) and a new text: genres are detected first for the newest titles and the user's titles (about `ClassifierLogic.GENRE_TARGET`), in the background, appearing gradually. Everything else (memory mode, up to 60,000, no key) is unchanged.
- One new German key with translations in all 15 columns: `DictF` (en, tr, bs, hr, sr, es, fr, it), `DictNl3`, `DictAr2`, `DictPl2`, `DictZh`, `DictPt3`, `DictHe3`, `DictUk4`. Translation check of `/pre-release-check` (section 2): all new texts translated. Quality not reviewed by a native speaker.
- Register B-299, TESTING T125, CHANGELOG. Text only, so no JVM test; the rule itself is covered by `HomeDbLogicTest`.
- Checks: behaviour-check 878 markers, 0 missing; protected-check no change; english-check shows only the German UI keys (as always for keys); ui-check 0 over baseline.

## Test results

Plan and T-291a, T-291b see above; T-291c: JVM tests as listed there; CI see above.

## Status

T-291a done. T-291b done in code (CI green, not device tested). T-291c done in code (not device tested; CI green). T-291d done in code (text, not device tested).
