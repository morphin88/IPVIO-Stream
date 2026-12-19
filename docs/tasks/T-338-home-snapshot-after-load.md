# T-338 Home snapshot is written after a playlist load, on any tab

- **Status:** implemented, **not built here, not device tested**. Requested by the maintainer in chat on 18 Dec 2026.
- **Dependencies:** T-285c (home snapshot). Runs in parallel to T-337 (Sports Hub files untouched).

## Problem (measured on a Fire TV stick, debug CI build)

The first start after loading a playlist (about 61,600 titles, 56,600 live channels) took 35.1 s until the Home rows were visible in one run and 10.7 s in another run with the same playlist; later starts take about 9.5 to 10 s. The fast run logged "158 titles (snapshot)" (it had a stored Home snapshot, landed on Home). The slow run had none (landed on the Sports tab after the load).

## Cause (read from the code)

The snapshot is written only by the `LaunchedEffect` in `HomeScreen.kt` (T-285c). Its first line returned at once when `tab != 0`. It also waits `HomeSnapshotLogic.WRITE_DELAY_MS` and then for a calm moment. So when the app was left on another tab after a load (or closed before the delay and the calm moment passed), no snapshot existed at the next start, and Home was built from the whole list.

## Analysis of the inputs

`HomeScreen` hosts every tab (Sports too, `SportHub(...)` inside it), so it is composed on every tab. Values the snapshot needs, and whether they depend on the tab:

| Value | Depends on tab? |
|---|---|
| `candidates` (big picture) | **Yes**: tab 1 and 2 give movie-only / series-only lists, tab 0 and the others the home selection |
| `newMovies`, `newSeries`, `trendItems`, `topM`, `topS`, `dbLists`, `data`, `live` | no (from `data` and `dbLists`) |
| `nowChannels`, `histHome`, `watchHome`, `favLiveHome`, `favVod`, `resumeList` | no (from `byId` and the stores) |
| `all` / `areaK` | only on tabs 1 and 2 with several playlists (then `writeAllowed` is false anyway) |

## Options

1. Write when the load finishes, from a separate place: needs the same row inputs outside `HomeScreen` (they are composed there), so a second copy of the row logic. Higher risk of two snapshots that differ from what Home shows.
2. **Chosen:** the existing effect runs on every tab. The only tab-dependent input (`candidates`) is replaced for the snapshot by `homeCandidates`, built by the same pure function the home page uses (`HomeSnapshotLogic.heroCandidates`), so the snapshot holds the same entries Home would show. Smallest change: one guard line, one new value.

## Changes

| File | Change |
|---|---|
| `HomeSnapshotLogic.kt` | `writeWanted(listEmpty, partial, sources, sublist, areaFiltered)` (no tab condition; uses `writeAllowed`), `heroCandidates` (the home selection as a pure function) |
| `HomeScreen.kt` | the snapshot effect uses `writeWanted` and `homeCandidates`, `tab` removed from its keys, `areaK` added; `candidates` (tab 0 branch) calls `heroCandidates`, same result as before |
| `HomeSnapshotLogicTest.kt` | +6 tests |

Not changed: file name, file format, `PlaylistStore.writeHomeSnapshot` (profile rule `_p<ID>`, the `profile != Profiles.active` and `all !== channels` guards, the signature check that skips an unchanged write), the delay, the calm wait, `BgWork.io`, `writeAllowed`, the Sport files. Nothing visible changes on screen.

## Acceptance criteria

1. After a playlist load the snapshot file exists after about 5 s plus the calm wait (8 s without a key), whatever tab is open.
2. Its entries equal those written from Home (same big picture candidates, rows, personal rows).
3. Not written for several playlists, a sublist or an area filter, nor while only the snapshot is shown.
4. Each profile writes its own file.

## Risks

- The write can now run while the user browses another tab. It runs on `BgWork.io` after the calm wait (no key for 8 s), as before; the cost is one write of at most 1,500 entries, skipped when unchanged. Keys of the effect no longer include `tab`, so switching tabs does not restart it (fewer restarts than before).
- A profile switch during the wait: unchanged guard in `writeHomeSnapshot`.
- Compose code compiled by CI only.

## Test results

- `HomeSnapshotLogicTest` 35/35 (kotlinc 2.0.21 + JUnit 4.13.2, with `StartupLogic.kt` and `DevicePerfLogic.kt`). Not run: Gradle, device. Expected start times are **not measured**.

## Device test steps

See register entry B-385.
