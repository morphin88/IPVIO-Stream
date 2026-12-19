# T-307b - TMDB cover index read lean

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 7; plan in `docs/tasks/T-307-home-start-memory.md`.

## Goal
Less heap and a shorter read of the stored cover index (`_slim.idx`) at every start.

## Files
- `SlimIndexLogic.kt` (new, pure Kotlin): `parse` (flat JSON line reader), `Row`, `Interner`.
- `Meta.kt`: `loadIndexLocked` uses it instead of `JSONObject` per line.
- `SlimIndexLogicTest.kt` (new): 8 tests.

## Decisions
1. **Own flat reader + shared strings: yes.** Reason: removes one `JSONObject` (a map with boxed values) per title and shares the repeated texts (genres, countries, language, year) between titles; same file, same writer, no data at risk.
2. **Keep only the shown playlist's entries in memory: no, not done.** Reasons: (a) `saveIndex` writes the whole in-memory map back, so a partial map would delete the entries of other playlists and profiles from the file (data loss in a cache that costs TMDB calls to rebuild); (b) the shown playlist's keys are not known while the index loads in parallel with the list read. Making it safe needs a merge-on-save design (copy unloaded lines), which is a larger change than this task; left for later if T-307a numbers show the index still dominates.
3. **Only the fields Home needs at the start: no.** The slim `Meta` already carries them in one object type used by genre sorting and Search; splitting it would touch many callers for a smaller gain than decision 1.
4. A line with a nested object or array is skipped (the writer never produces one). A blank `ui` reads as "de" (the old reader gave an empty text; the writer always writes a value).
5. No storage change: file name, format, writer unchanged. No new key, no UI string.

## Acceptance (device)
Same covers, ratings and genres as before after the update; "stored covers read" has the same entry count and a shorter time; no title is asked again at TMDB that was stored.

## Risks
A line shape the old reader accepted and this one rejects would lose that entry (it would be fetched again from TMDB, no user data). Unverified on device.
