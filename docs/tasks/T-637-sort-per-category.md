# T-637 Title sort per category

Decided by the maintainer on 25 December 2026 for release 1.6.

## Goal
The sort button above the posters of the category page (Movies and Series) sorts only the shown category. The quick settings entry sets the
default for all categories without an own choice.

## Affected files
`CatSortLogic.kt`, `CategoriesScreen.kt`, `CatQuick.kt`, `BrowseScreen.kt`, `MainActivity.kt`, `SettingsReset.kt`, `DictT637.kt`, `Lang.kt`.

## Storage
`ipvio_cat` (per profile, already in the backup): `cat_sort` is unchanged and is now the default, so existing users see the same order.
New string key `cat_sort_own`: one line per category, "sort TAB scope TAB name". Scope: `movie`, `series`, `movie_auto`, `series_auto`,
`hub:<page title>`. Read once into memory; a category costs one map lookup, so large playlists are not slower by design (not measured).

## Decisions
| Point | Decision |
|---|---|
| Label | "This category: <sort>"; first entry of the list "Like everywhere" (new texts, not "Same as default sort", which means the global setting) |
| Opening a category from the page (list or tiles) | Its own sort, else the default |
| "Category" button of an opened list | The picked category opens in its sort; a sort changed by hand on that page stays |
| Remote colour key set to a category | Same sort as a pick on the page. Before, it ignored `cat_sort` |
| Sort button of an opened list | Unchanged: this view only, nothing stored |
| "All movies", "All series", home rows | Unchanged |
| "Recently watched", "My list" | Keep their own order, no button |
| Renamed or vanished category | Follows the default. The old entry stays, so the choice returns with the category (also after switching playlists) |
| Equal names in several playlists | One choice, as with category order and favorites |
| Settings reset | Removes the own choices too |
| Tile view, phone on its side | No button there before either; the quick settings set the default only |

## Acceptance criteria
B-962; B-422, B-787, B-788 adjusted.

## Risks
- Restoring an older backup removes the own choices, as for every setting stored after it.
- Entries of categories that no longer exist are never cleaned up; only choices made by hand create them.
- New texts not checked by native speakers.

## Documentation
CHANGELOG, behaviour register, TESTING T512, WEBSITE row.

## Test results
25 December 2026: `testDebugUnitTest` 4,749 tests, 0 failed, 3 skipped; `assembleDebug` ok; behaviour, ui, focus, untranslated and protected
(against `origin/dev`) checks clean. **Not device tested.**

## Status
Done in code. Open: device test (B-962).
