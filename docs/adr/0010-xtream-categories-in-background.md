# ADR 0010: Xtream categories filled in the background

## Status

Proposed (T-306, 16 Dec 2026). **Plan only, no code.** Not implemented: it needs measurements that do not exist yet and the maintainer's go (CLAUDE.md section 6: IPTV core, visible effect). Builds on ADR 0007 to 0009 and on T-273, T-274, T-300.

## Context

- Today one load (`XtreamApi.write`, read at this commit) verifies the login, then fetches live channels on the calling thread and movies and series on a pool of `workers - 1` threads (1 to 3 requests, `XtreamWorkersLogic`). Each kind is one whole-list request (`get_live_streams`, `get_vod_streams`, `get_series`) unless the user chose a few categories (`streamKind`: per-category requests only when at most `PER_CATEGORY_MAX` are kept). Everything is written to one text stream, parsed once, and the database is written at the end of the load. **The list is usable only after the whole load.** With T-300 (API first) a series is one entry, so the list is about 300,000 entries instead of 1.83 M on the reference list.
- Reference (VesperTV, read only, GPL-3.0-only, maintainer's notes in `T-298`): `_warmCategories` fills movie and series categories one by one with up to three workers (`_categoryConcurrency` = `max_connections` clamped to 1..3). `XtreamBulkList` downloads the whole list once and indexes it by byte range per category (445 categories in 5.3 s instead of about 20 min one by one). It keeps a per-category signature and a failure counter (`_maxCategoryFailures` = 2; the list path is off for 7 days after a failure). These figures are the reference app's, **not measured on IPVIO**.
- What the user waits for on a weak device is not known yet: the "database written" line and the timing lines after T-300 to T-303 have not been sent from the weak device (**unverified**). T-304 was skipped for the same reason.

## Options

| | A. Keep the single load (status quo plus T-300 to T-303) | B. Live channels first, movies and series as a second load step | C. Per-category background fill (VesperTV model) |
|---|---|---|---|
| Idea | One load, one parse, one database write | Same request kinds, but the database gets the live channels first (a first write), then movies and series (second write, merged) | Category names first, then each movie and series category on its own, up to 3 workers |
| Time to usable live TV | after the whole load | after the live request and one write | same as B |
| Time to first movies | after the whole load | after the second step | after the first category |
| Requests | as today | as today | one per category (hundreds); providers with low `max_connections` or request limits may refuse |
| Stored format | none | none (second write uses the existing writer); needs a "partial" state so a stopped load keeps the old list | per-category state and signature, **new stored values**; a stopped fill leaves a half list |
| Risk to user data | none | medium: the list in use must not shrink to "live only" when the second step fails | high: partial lists, merge rules (T-243), favorites and history point at titles that are not there yet |
| Code size | none | medium (`PlaylistStore.buildOnce`, `CatalogWriter`) | large (new loader, state, retry, UI for "still loading") |
| Weak-device effect | none beyond T-300 to T-303 | shorter wait for live TV; peak memory unchanged (two smaller parses) | lowest peak memory; longest total time; many small requests |

## Decision (proposed)

1. **Do not implement C.** The risk to stored lists, the number of requests against provider limits and the size of the change are not justified by measurements. The 20-minute figure comes from a different app and a different loading method.
2. **B is the only candidate, and only after a measurement.** The trigger is a weak-device log (after T-300 to T-303) in which the time until the list is usable is still above the maintainer's target (to be named by the maintainer) **and** live TV alone would be reached clearly earlier (the live request and its parse, from the existing timing lines). Without both, A stays.
3. **Rules B must keep if it is built:**
   - The previous list stays in use until a new list is complete; a first step never replaces a complete list with a partial one. A first load (no previous list) may show live channels first.
   - No change to preference names, stored file names, backup JSON keys or the database schema. A "partial" marker is a new key or a new column default only, documented in the task.
   - The step order and the 1-to-3 workers rule of T-273 stay; the semaphore gate is shared by both steps.
   - Cancel, `Pending.autoResume` and the lean mode (T-301, T-305) work for both steps; a low-memory end in step two leaves step one's list in place.
   - Every screen that needs movies or series says so while step two runs (behaviour register entry, English labels from the dictionaries).
4. **Bulk-by-byte-range indexing (`XtreamBulkList`) is a separate question.** IPVIO already parses one stream in one pass (T-274); a byte-range index would only help with per-category reads (C). Not planned.

## Consequences

- Nothing changes for users now. The chain row is documentation only.
- If B is approved later it becomes its own task with: a pure-Kotlin step planner (`*Logic.kt`) with JVM tests, a change in `PlaylistStore.buildOnce`, register and testing entries, and device tests on the weak device and a Fire TV.
- The measurement needed first: from the weak device after T-300 to T-303 the Diagnostics lines for download, parse and "database written", and the time of the live request alone.
