# T-358 – Stalker portal in the database mode: category counts, preview and search miss the titles loaded later

## Goal

With a Stalker portal the first load writes only the first portal page (14 titles) of each movie and series category.
Further titles come later and stay in memory: loaded on demand when a category is opened or previewed
(`StalkerMore`), or found on the portal by the search and the detail page (`StalkerFind`, T-356). Since the database mode
became the default (T-272, ADR 0008), the Categories page and the search read only the database, so:

- every category showed "14" (or 13), also after all its titles were loaded (user report: "in movies categories when I
  scroll I can only go till 14 movies", "categories is not scrollable");
- the preview grid of the selected category stopped after 13 or 14 cards;
- titles found on the portal after the first load (for example the English "Michael 4K") did not appear in the search.

Opening a category was not affected: the category view leaves the database for Stalker categories that are not fully
loaded and pages through the portal (emulator: 41 / 43 reached).

## Changes

- `app/src/main/java/com/ipvio/stream/CatStalkerLogic.kt` (new, no Android imports): `count` (database count, portal
  total, titles loaded later) and `preview` (database preview plus the titles loaded later, up to the limit).
- `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`: the list row and the tile use `CatStalkerLogic.count`; the
  preview uses `CatStalkerLogic.preview` on top of the database preview.
- `app/src/main/java/com/ipvio/stream/StalkerFindLogic.kt`: `laterHits` matches the search text against the titles that
  came from the portal later, with the same `SearchIndex` matching (in the database mode the in-memory index holds only
  live channels, so it never had them); `withLater` puts those hits after the database's hits without repeating one.
- `app/src/main/java/com/ipvio/stream/SearchScreen.kt`: movies and series hits use `laterHits` and `withLater`.
- `app/src/main/java/com/ipvio/stream/LangVersions.kt`: `foundIds()` (ids of the titles found on the portal).
- `app/src/main/java/com/ipvio/stream/StalkerMore.kt`: `addedIds()` (ids of the titles loaded on demand). Read-only
  helpers; loading itself is unchanged.
- Tests: `CatStalkerLogicTest` (8), `StalkerFindLogicTest` (+6).

## Not changed

- `PlaylistStore` and the database itself (the titles loaded later are still not written to the database; a separate
  decision, it touches the storage format).
- Player, Xtream and M3U sources, EPG, SharedPreferences keys, backup keys, UI strings.

## Acceptance criteria

1. Database mode, Stalker portal: the Categories page shows the portal's total for a category that is not fully loaded.
2. After a category was loaded completely, its count is not lower than the number of titles loaded.
3. The preview grid of a category shows more than the first page once further titles are loaded (up to 40).
4. Search in the database mode shows titles found on the portal after the first load.
5. Without the database, and for Xtream and M3U lists, counts, preview and search are unchanged (JVM tests for the
   null-database branch).

## Risks

- A count is the portal's total, which can include titles in languages the user hid; the old in-memory path showed the
  same total (`StalkerMore.total`), so this restores the earlier behaviour.
- After a full load the count is first page plus loaded titles; a title the portal lists twice can make it one lower than
  the portal's own total.

## Documentation

- `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-408, `docs/tasks/WORK_STATE.md`.

## Test results

- `testDebugUnitTest`: 2826 tests, 0 failures, 2 skipped (2026-12-19). `CatStalkerLogicTest` 8/8.
- Search, root cause found with temporary log lines on the emulator (removed again): the portal look-up found and added
  the English "Michael 4K" (list 7242 to 7243 titles), but the in-memory search index of the database mode holds only live
  channels, so the first fix (merging in-memory hits) still showed no Michael. Fixed with `laterHits`.
- `assembleDebug`: built.
- `.claude/scripts/behaviour-check.sh`: 1257 markers, 0 missing.
- Emulator (Android TV, replica mock, volume 0), 2026-12-19: before the fix every category showed 14 or 13 and the preview
  stopped at 13 cards, also after "HINDI DUB | ENG MOVIES 4K" was scrolled to 43 / 43. After the fix: counts are the
  portal totals (for example 1150, 16818, 1152), the preview grid scrolls through 8 rows (40 cards).
- Search on the emulator: see the set L run below.
- Real device: **not device tested**.

## Status

Done (emulator). Device test on the NVIDIA Shield open.
