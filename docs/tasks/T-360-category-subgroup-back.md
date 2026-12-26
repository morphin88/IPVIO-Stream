# T-360 – Movies and Series categories: Back from a subgroup list returns to the subgroup (issue #433)

## Goal

After opening a subgroup's title list (for example "EN | COMEDY" inside the folder "EN") and pressing Back, the Categories page shows the same folder with that subgroup focused, not the parent groups.

## Changes

- `app/src/main/java/com/ipvio/stream/CatFolderMemoryLogic.kt`: `folderToRestore` takes a `picked` flag; the remembered folder also opens when one of its subgroups was opened as a list.
- `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`: `CatMemory.pickedInFolder` (in memory) is set when a subgroup is opened from an open folder and read once when the page starts again; `CatMemory.reset()` clears it.
- `app/src/test/java/com/ipvio/stream/CatFolderMemoryLogicTest.kt`: 2 new tests.

## Not changed

- SharedPreferences, backup keys, stored files: the flag lives in memory only.
- The preview path of B-002b (title opened from the preview) is unchanged.

## Acceptance criteria

1. EN > EN | COMEDY (OK) > Back twice: "Movies · Categories · EN" with "EN | COMEDY" focused.
2. One more Back: the parent groups with "EN ›" focused.
3. A title opened from the preview, Back: the subgroup with the title focused (B-002b) still works.
4. `behaviour-check.sh` passes.

## Risks

- The flag is per page title and read once, so it cannot reopen a folder on a later, unrelated visit.

## Documentation

`CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-002b.

## Test results

- `CatFolderMemoryLogicTest`: 7 tests, 0 failures (run 2026-12-20).
- Emulator (Android TV, Xtream mock): criteria 1 to 3 pass in Movies. Before the fix criterion 1 failed (the parent groups showed).
- Series and real devices: not run.

## Status

done (emulator, Movies), not device tested
