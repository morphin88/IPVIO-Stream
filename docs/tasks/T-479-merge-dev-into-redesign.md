# T-479 Merge `dev` into `redesign`

Status: implemented on `redesign`, checked on the build machine, **not device tested**. No pull request, nothing pushed to `dev`.

## Goal

Bring `dev` (`bf14d3a4`, merge base `d7834887`) into `redesign`, so that `redesign` can go into `dev` without conflicts.
While this ran, T-480 (design standard, new CI design checks) arrived on `redesign`; it is merged too and the new checks were run. Look and handling come from the redesign, new functions and fixes from `dev`.

## What came from `dev` and where it is now

"Tests" = the JVM tests of that change, all part of the full run below. "Picture" = drawn with invented data (`docs/redesign/tools`), not on a device.

| Contribution | What it does | Where after the merge | Checked |
|---|---|---|---|
| T-276a to c smart categories: rules, storage, loading | 53 collections, `smartcat.db`, TMDB lists with consent | `CollectionRules`, `SmartCat*`, unchanged; starts in `MainActivity` with the genre detection | Tests |
| T-276d rows, categories page, settings | Rows on Home, Movies, Series; in "Categories" under "Auto genres"; settings tab | `HomeScreen` (with the redesign's "Show all" count), block "Collections" in the studio page "Customize home", settings tab in `SettingBox`es, question in the shared `AskDialog` | Tests, pictures (Home, Movies, settings TV and phone) |
| T-276e rows of Movies and Series in one function | `vodPage` | `HomeScreen.vodPage`, with the redesign's counts | Tests, picture |
| T-276f Anime hub | Menu entry 14, switch All / Movies / Series, own categories | `HomeScreen`, `Header` (switch as keys, the chosen one with accent outline and label), `Sidebar`, studio page "Menu", quick settings button | Tests, pictures (hub TV and phone, its categories, sidebar, menu page) |
| T-381 genre detection counts answered titles only | | `Classifier`, `Meta`, `MainActivity` (saved in `onStop`), no conflict | Tests |
| T-383 Android TV recommendations | Preview channel, switch in General, card opens the title | `PreviewRow*` unchanged; `MainActivity` (also closes an open studio), `SettingsHub`; own entry in the settings search | Tests; the channel needs a device |
| T-384 portal search speed, progress and wait | | `StalkerFind*`; `PortalLine` in `SearchScreen` with the redesign's track colour and its "Results: n" line for one kind | Tests; needs a portal |
| T-385 title index of a Stalker portal | | `CatalogIndex*`, `PlaylistStore`, line on the playlist page (redesign track colour) | Tests; needs a portal |
| T-387 episode details from Xtream | | `XtreamEpisodeInfoLogic`, `DetailScreen.metaOf` | Tests; needs an Xtream account |
| T-389 first episode resumes on a series not opened yet | | `MainActivity.resume`; the simple mode keeps its own path with the same load step (T-395) | Tests; needs an Xtream account |

## Conflicts and decisions

| File | Decision |
|---|---|
| `CatQuick.kt` | Redesign panel (`QuickPanel`); `dev`'s `source = false` for the Anime hub |
| `CategoriesScreen.kt` | Redesign's focus wait with `dev`'s first target of a fixed list; redesign panel |
| `Header.kt` | Redesign keys and narrow layout; `dev`'s chosen state and the labels that never collapse |
| `HomeLayout.kt` | `BlockLayoutPage` stays removed (studio); `BlockLayout.available` and `BlockOrderLogic` kept and used by the studio |
| `HomeScreen.kt` | `dev`'s `vodPage` with the redesign's totals |
| `MainActivity.kt` | Redesign's simple mode call (it loads episodes itself) |
| `MenuEditor.kt` | Stays removed. Its changes (Anime entry hidden while the hub is off, a step jumps over it) are in the studio page "Menu" |
| `SearchScreen.kt` | `dev`'s `PortalLine` with the redesign's wording |
| `Sidebar.kt` | Redesign's visible entries (Downloads always) plus the Anime gate |
| `Store.kt` | Redesign's `setMenu` and `dev`'s `moveMenu(absent)` |
| Docs | Both sides kept |

## Added while merging

- Settings search: "Anime section" and "Recommendations on the TV home screen"; a hit for the smart categories opens its tab (B-616). Words in all languages (`DictT479.kt`).
- Anime hub: the quick settings button of Movies and Series, without "straight to categories" (B-617).

## Numbers

- `dev` had already published B-442, B-444, B-446, B-448 and B-450 to B-453 for other behaviour. The redesign's entries are now B-620, B-621, B-622, B-623 and B-624 to B-627. TESTING: the redesign's T252 and T253 are now T276 and T277.
- Task numbers T-384, T-385, T-387 and T-389 are used by both sides for different work; the task files have different names and are unchanged.
- Stored values: no menu number, page number, preference name or key is used twice (`protected-check` against `origin/dev`: no change).

## Test results (build machine)

`testDebugUnitTest`, `assembleDebug`, `behaviour-check.sh`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`, `protected-check.sh origin/dev`, `english-check.sh origin/dev`. No existing test was changed or removed; two got extra assertions.

## Open

- Nothing device tested.
- `dev` added no backup entry for `ipvio_smartcat` (planned with T-276h) and the merge adds none.
- Device steps: B-615 to B-617 and `dev`'s B-440, B-442, B-444, B-446, B-448, B-450 to B-453.
