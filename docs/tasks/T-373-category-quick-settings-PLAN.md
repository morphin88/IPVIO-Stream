# T-373 – Categories: choose the title sort, with a quick settings panel (issue #430)

Approved by the maintainer (D1 to D5 as proposed). Implemented, **not compiled, not device tested**.

## Goal
1. The user chooses the sort of the titles inside the categories of Movies and Series (auto genres and provider categories).
2. Default sort of categories is "Newly added" (today: auto genres "Rating: best first", provider categories "Newly added").
3. A quick settings button on the Categories screen, next to the playlist pill, opens a side panel like the Sports Hub quick settings (`SportQuick.kt`, T-321h), with sensible category settings.

Scope change against issue #430: the issue asked only for auto genres and "Rating: best first" as the default. The maintainer asked in chat for the whole Categories screen and "Newly added" as the default. The issue text needs a note after approval (no comment without approval).

## Findings (verified in the code)
- `CategoriesScreen.kt:309`: `val catSort = if (mode == 0) 2 else req.sort`. Auto genres are hard-coded to index 2 ("Rating: best first"). Provider categories use `req.sort`, which is `SORT_NEW` (0, "Newly added") from `HomeScreen.kt:228`. So provider categories are already newest first; only auto genres sort by rating.
- `sortFor` (`CategoriesScreen.kt:84`): the two top entries (recent, watch) always use index 8 ("Playlist"). Stays.
- The sort reaches the title list through `onPick` (`MainActivity.kt:1065`) into `BrowseReq(sort)`. `BrowseScreen.defaultSort(tabSort)` (line 128) returns the global "Default sort" (`AppSettings.browseSort`, key `browse_sort` in `ipvio_settings`, -1 = "As before (per tab)") when it is set, so the global setting already overrides both cases today. The hint under "Default sort" says it applies to categories, which is true when set. The issue text ("does not affect them") is therefore only right for the default state (-1).
- The Categories screen already has pills "Source", "Sorting" (order of the categories: Standard / A–Z / Own order, `CatOrder`, not the title sort), "View", "Columns" and `SectionPlaylistPill` (`SectionPlaylistUi.kt`). Do not confuse "Sorting" (category order) with the new title sort.
- Sports Hub pattern: `HubIconButton(AIcon.Sliders, ...)` opens `SportQuickSettings` (a `Dialog`, panel 352.5 dp at the right edge, dim 0.62, rows `QuickRow`, `QuickSwitchRow`, `QuickSelectRow`, last row opens the settings page). These row composables are `private` in `SportQuick.kt`.

## Options for the sort setting (compared)
| | A: reuse global "Default sort" | B: new category setting (recommended) |
|---|---|---|
| Maintainability | smallest code | one new key, one small `*Logic.kt` |
| Stability | no new storage | no change to `browse_sort`, no renames |
| Complexity | cannot give "Newly added" for categories only; changing it changes every list (Movies, Series, Search) | independent from the other lists |
| User-visible risk | users with a global choice see no change; the "Newly added" default for categories would need the global default changed for everyone | users with a global choice keep it (see migration) |
| Migration | none | none (new key, absent = derived value) |
Recommendation: B. The global setting stays as is.

## Design (proposal)
- New key `cat_sort` (Int) in the existing file `ipvio_cat` (`CatPrefs`, already in the backup list `Backup.kt` NAMES, per profile). No existing key is renamed. Because `ipvio_cat` is already in the backup list, the new key travels with the backup without changing `Backup.kt` (to verify in code before implementation).
- Values: 0 to 9 = index in `SORTS`; -1 = "Same as Default sort" (follow the global setting, else Newly added).
- Effective sort (pure function in new `CatSortLogic.kt`): key absent -> `if (global >= 0) global else 0`; so users with a global choice see no change, provider categories see no change, only auto genres change from rating to Newly added. Key present -> that value, -1 -> `if (global >= 0) global else 0`.
- Making an explicit choice win over the global setting: `BrowseReq` gets `sortFixed: Boolean = false`; `defaultSort` and its three reset call sites (`BrowseScreen.kt:695, 734, 745`) use `req.sort` when `sortFixed`. Check line 590/645 (`state.sort != req.sort` marks the pill active) so a fixed sort is not shown as changed. **unverified** until the code is edited.
- Top entries (recent, watch) keep index 8.
- Panel `CategoryQuickSettings` (new file, e.g. `CatQuick.kt`): move `QuickRow` / `QuickSwitchRow` / `QuickSelectRow` from private to `internal` in `SportQuick.kt` (no behaviour change) instead of copying them.
- Button: `HubIconButton(AIcon.Sliders)` placed right after `SectionPlaylistPill` in the pill row (`CategoriesScreen.kt` ~line 297). With one playlist the pill is hidden; the button then sits after "Columns". Focus order and the touch scroll row need a device check.
- Rows of the panel (proposal, order):
  1. Title sort (select: "Same as Default sort" + the 10 `SORTS`; default Newly added). New.
  2. Order of the categories (Standard / A–Z / Own order for provider categories, existing `CatOrder.setMode`). Existing setting, mirrored.
  3. View (List / Tiles, `CatPrefs`). Existing, mirrored.
  4. Columns (`General.setPerRow`, only in list view). Existing, mirrored.
  5. Source (Provider categories / Automatic genres, `AppSettings.set`). Existing, mirrored.
  6. "All view settings" opens Settings > View (existing page).
- The pills "Sorting", "View", "Columns" stay for now. Moving them out of the pill row is a visible change for users; decision D3.
- Hint text under "Default sort" in Settings > View: must say that the category sort setting wins for category lists. Text change = new string (D2).

## Decisions needed (maintainer)
- D1: Confirm "Newly added" as the new default for auto genres (visible change: today "Rating: best first").
- D2: Labels (English column), see strings below.
- D3: Keep the existing pills, or move View / Columns / Sorting into the panel only.
- D4: Rows 2 to 5 in the panel: which ones you want (proposal above).
- D5: Update issue #430 text to the new scope (needs your approval to comment).

## New strings (German key = translation key, English label proposed)
| German key | English |
|---|---|
| Schnelleinstellungen | already exists (Sports Hub title), reuse |
| Kategorie-Einstellungen | Category settings (panel title) |
| Sortierung der Titel | Title sort |
| Wie die Standardsortierung | Same as default sort |
| Für die Kategorien von Filmen und Serien · Zurück schließt | For the categories of movies and series · Back closes (sub line) |
| Neue Hinweis-Zeile bei „Standardsortierung“ | adjusted hint text (D2) |
Existing strings reused: the 10 `SORTS` labels, "Ansicht", "Spalten", "Quelle", "Sortierung", "Alle Ansichtseinstellungen" (check that this exact key exists; **unverified**).
Dictionary files: a new `DictT369.kt` with the main block (de, en, tr, bs, hr, sr, es, fr, it) plus the columns nl, ar, pl, zh, pt, he, uk (16 languages, pattern of `DictT321.kt`), a `loadT369Texts()` call next to `loadT321Texts()` in `Lang.kt`, and a `DictT369Test`. Run `.claude/scripts/untranslated-check.py`. Texts are written by the assistant, not checked by native speakers.

## Affected files
- `CategoriesScreen.kt` (`catSort`, button, panel call), `BrowseScreen.kt` (`BrowseReq.sortFixed`, `defaultSort`, three reset sites), `MainActivity.kt` (pass `sortFixed` in `onPick`), `CatPrefs` in `CategoriesScreen.kt` (new key), `SportQuick.kt` (rows `internal`), new `CatQuick.kt`, new `CatSortLogic.kt`, `ViewSettings.kt` (hint text), new `DictT369.kt`, `Lang.kt`.
- Docs: `docs/BEHAVIOUR-REGISTER.md` (new entry B-418), `docs/FEATURES.md`, `docs/TESTING.md` (T228), `CHANGELOG.md`.

## Not changed
`PlayerScreen.kt`, playlist sources, EPG, existing SharedPreferences names and keys (`browse_sort` stays), backup JSON keys, manifest, phone-remote routes, `CatOrder` storage.

## Tests (to write with the implementation)
- `CatSortLogicTest` (JVM): key absent and no global -> 0; absent and global 4 -> 4; explicit 2 with global 4 -> 2; -1 with global 4 -> 4; -1 without global -> 0; out-of-range value -> 0.
- `DictT369Test` (16 languages, no duplicate keys), `untranslated-check.py`, `behaviour-check.sh`, `ui-check.sh`, `protected-check`.
- Register entry B-418 with code markers and device test steps.

## Device test steps (draft)
1. Fresh state: open Movies > Categories > Auto genres: a genre opens newest first (was rating).
2. Provider category: still newest first.
3. Quick settings button next to the playlist pill: panel opens, focus on the first row, Back closes, focus returns to the button.
4. Choose "Rating: best first": the genre list opens by rating; restart the app: the choice is kept.
5. Set a global Default sort (Settings > View) to "A–Z", with the category sort untouched: categories open A–Z (no change for that user). Then set the category sort to "Newly added": categories open newest first, other lists stay A–Z.
6. Provider category order (Standard / A–Z / Own order) and the pills still work.
7. One playlist and several playlists (pill hidden or shown): button position and Left/Right focus order.
8. Backup and restore keeps the choice.

## Risks
- Visible change for auto genres (D1).
- Focus order in the pill row and in the panel dialog on a TV: **not testable here**.
- `sortFixed` touches the Browse reset logic (three places); regression risk for the "reset filters" button.
- Making the Sports Hub rows `internal` touches a file of another feature (no logic change).

## Documentation
`docs/BEHAVIOUR-REGISTER.md`, `docs/FEATURES.md`, `docs/TESTING.md`, `CHANGELOG.md` (under Unreleased).

## Test results
Ran: `behaviour-check.sh` (see WORK_STATE), `untranslated-check.py` 0 findings, `ui-check.sh` 0 over baseline. Not run: Gradle, JVM tests (`CatSortLogicTest`, `DictT369Test`), device tests.

## Status
implemented, not built, not device tested. Approved by the maintainer. Plan deviations: the panel rows are Title sort, Source, Sorting, View, Columns, All view settings (no description lines); "Sortierung der Titel" etc. are 6 new texts (see `DictT369.kt`). Open: D5 (update text of issue #430) not done, needs approval.
