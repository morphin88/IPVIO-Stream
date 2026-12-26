# T-605: Category and browse pages: less work, small clean-ups

Status: done, not device tested.

Goal: same content, order and look. Findings S10-18, S10-16, S10-19, S8-15 (S4-23 left out).

Files: `CategoriesScreen.kt`, `StalkerMore.kt`, `BrowseLang.kt`, `LangMergeLogic.kt`, `ArchivePage.kt`, new `CategoryPageSpeedTest.kt`.

## Done

- S10-18: a category row or tile asks for the portal total and merges later titles only after a change (`StalkerMore.changes`), not at every recomposition.
- S10-16: the preview cards are filtered inside `remember`.
- S10-19 (part): `BrowseLangPrefs.available` removed; the doubled KDoc above `normKey` removed.
- S8-15: the archive page keys its channel list by identity.

## Left out

- S4-23: reading the portal file in the background would show the loaded count first and then jump to the total; it is read once per playlist.
- S10-19 (moving the filter and sort into a logic file): they read `MetaRepo`, `PlaylistStore` and `LangVersions`; a refactor of the browse path is not worth its risk here.

## Changed marker of an older entry

B-408: `CatStalkerLogic.count(countOf(e.first), StalkerMore.total(` in `CategoriesScreen.kt` is now `CatStalkerLogic.count(countOf(e.first), portal,`; add `StalkerMore.total(ctx, group, setOfNotNull(kind))` in the same file as a second marker.

## Test results

Run once for T-604, T-605 and T-606 together: `testDebugUnitTest` and `assembleDebug` successful, 585 classes, 4463 tests, 0 failures, 2 skipped. behaviour-check: 1 older marker moved (B-408, see T-605). protected-check against `origin/audit/night-2026-12-24`, ui-check, focus-check, untranslated-check and english-check: no finding. No device test, no pictures, no measurement.

## Texts for the shared files

### CHANGELOG.md

- Category pages do less work while scrolling.

### docs/BEHAVIOUR-REGISTER.md

### B-885 Category counts follow titles loaded later (T-605)
- Expected: with a Stalker portal the number beside a category and on a tile shows the portal total, and stays right after more titles were loaded or the playlist was loaded again.
- Marker: `var changes by mutableStateOf(0, CountUp)` in `app/src/main/java/com/ipvio/stream/StalkerMore.kt`
- Marker: `rememberPortalTotal(` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `remember(IdentityKey(live), version)` in `app/src/main/java/com/ipvio/stream/ArchivePage.kt`
- Device test: on a portal open Movies, stay on a large category until more titles load, compare the numbers in list and tile view, reload the playlist.
- **not device tested**

### docs/TESTING.md

| T485 | Category pages: change counter of the portal totals (`CategoryPageSpeedTest`) |

### docs/WEBSITE.md

No page affected.

### docs/tasks/WORK_STATE.md

T-605 done (branch `audit/night-2026-12-24-t604`), device test open (B-885).
