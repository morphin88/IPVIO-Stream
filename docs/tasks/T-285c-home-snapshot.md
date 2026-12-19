# T-285c – Home snapshot: home rows before the whole list is read

## Goal

At a cold start with a saved playlist, the home page shows real rows as early as possible instead of the loading skeleton. Idea and approval of the new cache file: maintainer, 13 Dec 2026 ("the cache part is dynamic and is rebuilt on playlist reload, so it is always part of the playlist").

Measured before (Smart TV Pro, Android 14, release-like build, playlist with 14,124 entries): skeleton until the home rows were built at 2.8–3.4 s after launch.

## Changes

- `HomeSnapshotLogic.kt` (new, pure logic): file name per profile, the stored entries (`subset`: order of the shown list, entries missing from it first, capped at 1,500), signature, when the snapshot is shown (`use`) and written (`writeAllowed`), the skeleton rule on other tabs (`computing`), the held click (`Pending`).
- `PlaylistStore.kt`:
  - `homeSnap` (Compose state, never part of `channels`), cleared by `setItems` with a non-empty list and by `deleteFiles`.
  - `readHomeSnapshot` on the list-preread thread before the stored list: same url, language choice and content mode (file header), one playlist, no sublist; parental control applied again.
  - `writeHomeSnapshot` (tmp + rename, only when the entries changed).
  - `deleteFiles` removes the snapshot files of every profile.
- `HomeScreen.kt`:
  - On the home tab, while the start-up load is pending, the rows are built from the snapshot (`HomeData.partial`). Not used while the loading screen, a language or content question or a load error has to be shown.
  - While partial:
    - no database lists, Live TV warm-up, "Because you watched", new-episode check or genre rows;
    - tile counts from the saved type counts;
    - item clicks wait for the full list and are resolved by id;
    - "Show all" and the categories do nothing;
    - other tabs show the skeleton;
    - partial data never goes into `HomeCache`.
  - The snapshot is written 5 s after the home rows (or the personal rows) changed and the user is idle: hero candidates, new, trending and Top rows, live channels of the live rows, Continue watching, history, My list, favorites.
- `HomeSnapshotLogicTest.kt`: 15 tests.

## Plan and review

- Two planning agents (implementation plan; risks and huge playlists), one independent code review after the build.
- Found on the device and fixed:
  - The first version applied every list filter to the snapshot on the preread thread. That set up the "hide broken links" object, which keeps Compose state, while the first frame was composed. Result: "Reading a state that was created after the snapshot was taken"; the app ended at about 1 start in 4.
  - Now only parental control is applied there (set up on the main thread before the thread starts). The snapshot is written from the already filtered list.

- Fixed after the code review:
  - A held click on a "Continue watching" card now resumes the chosen card. Before, it took the first entry of the title, which could be another episode.
  - The snapshot is freed when the start-up load returns, also when it failed. Before, up to 1,500 entries could stay in memory.
- Left as is (cosmetic):
  - The tile counts from the saved type counts can differ slightly from the filtered full list. The tiles are off by default on the new home.
  - Tile images picked from snapshot titles can stay.

## Dependencies

T-285a (`startupPending`) and T-285b (`homeComputing`), same branch, uncommitted.

## Not changed

- No preference keys, no existing stored file, no backup names (`Backup.kt NAMES` lists preferences only; the `.home` file is a cache and is not backed up).
- No UI string.
- Player and playlist loading unchanged.

## Acceptance criteria

1. Home rows show at a cold start before the whole list is read (target: under 2 s after launch on the test TV).
2. No crash over 25 cold starts.
3. The full home replaces the snapshot without a page change.
4. A title chosen on a snapshot row opens once the full list is there.
5. The snapshot is never used for another playlist, another profile's history, other languages, a content mode, a sublist, several playlists, or after the start-up.
6. Parental control hides adult titles of the snapshot.

## Risks

- **Clicks wait longer.** A title chosen on a snapshot row opens when the full rows are built: 3.5–3.7 s after launch. Before, the rows came at 2.8–3.4 s and opened at once.
- **The full home comes slightly later.** It is built 0.3–0.5 s later than before, because the first frame now draws real rows.
- **Filters applied late.** A category ignored, or a broken link hidden, after the snapshot was written stays visible on it for about 2 s.
- **Removed titles.** After a playlist refresh that removed titles, those titles can show on the snapshot until the swap. A click on one does nothing (it is resolved by id).
- **Big-picture jump.** The big picture still arrives after the rows and pushes them down, as before, but now at about 2.2 s instead of about 3.5 s.
- **Huge playlists in database mode:**
  - Not measured.
  - At the start the database lists are not used, so the new rows come from the snapshot's own order.
  - When the start rebuilds the database from the stored whole list, the loading screen wins, as before.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` B-289 (and the B-288 marker), `docs/TESTING.md` T114, `docs/ARCHITECTURE.md` (persistence).

## Test results

- Gradle `testDebugUnitTest`: 1811 tests, 0 failures, 0 errors (`HomeSnapshotLogicTest` 15/15); `assembleDebug` OK (13 Dec 2026).
- `behaviour-check.sh` 765 markers, 0 missing; `protected-check.sh` no change; `ui-check.sh` 0 over baseline. `english-check.sh`: only existing German UI keys on lines where a callback was renamed.
- Device (Smart TV Pro, release-like build signed with the debug key, built locally only, temporary timing log lines):
  - Snapshot: 149 entries, 62 KB, read in about 10–30 ms.
  - 25 cold starts: no crash, full home every time.
  - 5 recorded starts:

    | | Before (T-285b) | With snapshot |
    |---|---|---|
    | First frame | 1.1–1.5 s | 1.0–1.4 s |
    | Home rows | 2.8–3.4 s | **1.3–1.6 s** |
    | Big picture | about 3.5 s | about 2.2 s |
    | Full home (clicks act at once) | 2.8–3.4 s | 3.5–3.7 s |

- After the review fixes: Gradle 1811/0/0 again; 12 more cold starts on the TV, each with snapshot rows then the full home, no crash.
- Second TV (Smart TV Pro, Android 14, TMDB and other keys set; same 14,124-entry playlist), same build, 13 Dec 2026:
  - Snapshot: 328 entries, 527 KB (rich metadata), read about 130 ms after the start; rows at about 1.0 s, full list in at about 3.6 s. 8 cold starts, no crash.
  - OK pressed during the snapshot phase (4 times, timed with device log lines): the press was held and the title played once the full home was in. Every time focus was on the big picture's "Watch now", so the held PLAY path is verified; the held OPEN and RESUME paths were not reached.
  - Movies opened from the menu during the snapshot phase: skeleton until the full list was in, then the normal page.
  - Finding (existing rule, more visible now): the start-up focus step in `HomeScreen.kt` moves focus to "Watch now" when the big picture appears within the first 3 s, even after the user has moved. With snapshot rows on screen from about 1.3 s, a user who moves in that window is pulled back.
  - Finding (existing, not caused by T-285a to T-285c): after a reinstall the hourly playlist job (`UpdateWorker` → `refreshCacheOnly`) ran at process start and held the load lock; the start load returned early and the home showed "No channels yet" until the next start.
- Second TV, remaining steps (13 Dec 2026):
  - Parental control: the list has 364 adult entries, but "Never show adult content on the home pages" was already on, so the snapshot held none (no adult title was played to put one there). With "Hide adult content" on: 6 cold starts, snapshot used each time, full list filtered to 13,760, no crash. Setting switched back off afterwards.
  - Profiles: a second profile wrote its own snapshot (296 entries; main profile 328) and each profile read only its own (3 + 2 starts).
  - Bug found and fixed: deleting a profile kept its snapshot file, and the next new profile gets the same id, so it showed the deleted profile's rows (296 entries, its Live TV order) at its first start. Fix: `Profiles.remove` calls `PlaylistStore.deleteProfileHomeFiles` (`HomeSnapshotLogic.isProfileFile`, 2 new JVM tests). After the fix the new profile showed its own rows (293 entries); the build is not debuggable, so the file removal itself was not seen on the device.
  - With "Ask at start: who's watching?" on, the preread is skipped, so the snapshot is never used at a start with the profile picker. The first start after a profile switch (app restart) also used no preread and no snapshot (6.4 s to the list). Both are existing start paths; not changed.
  - Playlist delete: not run on the device. The TV has one playlist; deleting it would need the login typed in again. Covered by code: `deleteFiles` removes `homeFiles` and resets the memory state.
- After the profile fix: Gradle 1813 tests, 0 failures, 0 errors; `assembleDebug` OK; `behaviour-check.sh` 766 markers, 0 missing.
- Bug found from the maintainer's phone video (main profile showed the other profile's rows at a start): `Profiles.switchTo` makes the new profile active, then restarts through a separate process; the old process could still run its pending snapshot write, which took its file name from the active profile, so the old profile's rows were written into the new profile's file. Fix: the write effect keeps the profile its rows belong to, and `writeHomeSnapshot` writes that profile's file only while it is still the active one (checked before writing and before the rename). Device test pending (timing race; JVM test not possible).
- Not device tested: playlist delete, held OPEN and RESUME, parental control with an adult title on a home row, the database mode with a huge playlist, Fire TV.

## Status

Implemented and device tested (criteria 1–3), uncommitted.
