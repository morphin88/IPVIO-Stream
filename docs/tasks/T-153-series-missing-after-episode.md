# T-153 – Series disappears from "Continue watching" after an episode is finished (issue #250)

Status: implemented, not compiled, not device tested.

## Goal

When an episode is watched to the end, "Continue watching" (Home, Series page) offers the next episode. Before, the series could vanish without a trace.

## Cause (analysed in the code, **unverified on a device**)

`WatchStore.save` replaces a finished episode by the next one only when the player passes `next`. The player computes `next` from the episode list of `seriesItem`. `MainActivity` took `seriesItem` only from `PlaylistStore.channels` (the in-memory list). In the database mode that list holds only a window of the playlist, so a series opened from a database list (search, Top lists, categories) is not in it. Then `seriesItem` is null: no next episode is computed, no per-episode progress is stored, and a finished episode deletes the entry ("otherwise the entry disappears" in `WatchStore.save`). An unfinished episode is still stored, so it showed up in "Continue watching" (after the title is in memory again), as the reporter describes.

Not the cause (read and ruled out): `ResumeLogic.shouldSave` / `finished`, the 5-second save tick, the auto-next switch, `ResumeRow` and the Series page row, live sync merge (per id).

Other places where the entry is dropped on purpose: finishing the last episode in the list, and marking an episode, season or series as watched by hand on the detail page (no next episode is offered there; unchanged, can follow as a separate task).

## Changes

| File | Change |
|---|---|
| `SeriesLookupLogic.kt` | New, no Android imports: `needsDatabaseLookup` decides when the series must come from the database |
| `MainActivity.kt` | `seriesItem` falls back to `DbMatch.byId` (background thread) when the series is not in the in-memory list |
| `SeriesLookupLogicTest.kt` | New JVM test |

Unchanged: `PlayerScreen.kt` (protected), `WatchStore`, stored keys and formats (`ipvio_watch`, `ipvio_eprog`), playlist sources.

## Risks

- `DbMatch.byId` returns the series in a shown language with its episodes; a series with an empty episode list is ignored (old behaviour).
- Per-episode progress (check marks and bars in the episode list) is now also stored for such series.
- With the series known, the player offers the next-episode card and auto-next for them, as it already did for series in memory.
- The read runs once per playback start, on a background thread. Cost not measured.

## Tests

`SeriesLookupLogicTest` (7 tests): written, **not run** (no Gradle here). CI or the maintainer must run `testDebugUnitTest`.
Checks run: `.claude/scripts/behaviour-check.sh` (see report).

## Device test steps

See B-146 in `docs/BEHAVIOUR-REGISTER.md`.
