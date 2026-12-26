# T-507: Title sort also in the category list

**Goal:** in Movies and Series > Categories (list view) the posters beside the list follow the title sort of the opened category, and it can be chosen on that page (feedback round 3, H16).

**Changes**
- `CategoriesScreen.kt`: posters sorted by `categoryPreview`; pill "Titles: …" above them; the category sort pill reads "Categories: …"; on TV the top pills wrap to a second line when they do not fit.
- `BrowseScreen.kt`: `categoryPreview` uses the functions of the opened list (`filterAndSort`, `BrowseDb.open` with `passOf`).
- `CatPreviewLogic.kt`: sorted posters are kept (24 categories, emptied with the screen caches), when a stored result is stale.
- `CatQuick.kt`: the choices of the title sort are shared by the quick settings and the pill.
- No new setting and no new key (`cat_sort` as before), no new text.

**Decisions**
- Title sort above the posters, not in the top row: it sorts exactly what is below it, and the top row has no room for another pill with large text or long languages.
- Low screen (phone on its side): no pill, quick settings only.
- A category is sorted 120 ms after the cursor reached it (not at all while passing by); until then the grid is empty, never the posters of another category. Right waits for the posters.
- "Recently watched" and "My list" keep their own order, as when opened.

**Risks / limits**
- An active language filter of the opened list is not applied to the posters (order is the same, the opened list can show fewer titles), as before.
- Database mode with a popularity, rating or year sort reads all cards of the selected category, as opening it does. Speed there is not measured.
- Stalker portal in the database mode: the posters are the database preview plus titles loaded later (B-408), sorted; with more than 40 titles this can differ from the opened list.

**Test results**
- `testDebugUnitTest`: 3720 tests, 0 failed, 2 skipped (`CatPreviewLogicTest` new); `assembleDebug` built.
- behaviour-check (0 missing), ui-check, focus-check, untranslated-check passed.
- Pictures (Robolectric, invented titles, one category with 5,000): TV default, A–Z and year, same order in the opened category, return from a film to the same poster, cursor path, very large text, phone on its side, tile view.
- Not driven in the pictures: choosing inside the popup menu; database mode; portal; a real device.

**Status:** built, not device tested.
