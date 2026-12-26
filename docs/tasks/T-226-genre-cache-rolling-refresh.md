# T-226 – Genre cache: rolling refresh, nothing expires

## Goal

Replace the fixed 30-day expiry of the TMDB cache with a rolling refresh.

Today, `loadIndexLocked` (`Meta.kt:116`) and `load` (`Meta.kt:308`) drop every entry older than 30 days. The first pass stores almost the whole library within a few days, so about 30 days later:
- nearly everything drops out of genre rows, filters and "Top rated" at once;
- it is searched again from scratch, with search and details: about 19,000 requests for 10,725 titles (estimate);
- the new search overwrites the stored full entry, so the description, IMDb and Rotten Tomatoes ratings, the age rating and a correction made by `extended()` (rematch, `chk`) are lost.

New behaviour:
- Nothing expires for display. An entry older than 30 days stays visible and is only due.
- New playlist titles are handled first, as in T-225.
- Then a daily slice of the due entries, oldest first, is refreshed with one details request on the stored TMDB id. The slice is 1/20 of the list per day (one constant, `MetaRefreshLogic.DAYS`), so days on which the app is not started are still covered.

Depends on T-225 (Emrodev/IPVIO-Stream#329).

This plan replaces an earlier draft with a refresh cycle by release year (30 days for recent titles, about a year for older ones). It was reviewed on 11 Dec 2026 by two independent analyses, one of the code and one of cost and user impact, and agreed. The maintainer proposed 30 days for all titles, which keeps ratings as fresh as today.

## Changes

Files are under `app/src/main/java/com/ipvio/stream/`.

| File | Reason |
|---|---|
| `MetaRefreshLogic.kt` (new, pure) | The rules, with no Android imports: `AGE_MS` (found title due after 30 days), `MISS_AGE_MS` ("not found" after 90), `budget(total, fetchedToday)` = `max(0, ceil(total / 20) - fetchedToday)`, counted in **titles**, `plan(...)` (due entries, oldest first, within the budget), `wholeList(titles, dbTotal)` and `gone(stamps, present, now)` (not in the list and not fetched for 180 days). A retry of "not found" after a `MATCH_V` raise stays in `Meta.kt`. |
| `Meta.kt` (`memPut`, `basic`) | `ts` must mean "fetched from TMDB", not "touched". Today `memPut` (`Meta.kt:83`) sets `slimTs = now` on every call, including when `basic()` only reads the stored file (`Meta.kt:336`), and the same for misses (`Meta.kt:335`). So a title that is shown often would never come due. Add `fetched: Boolean` to `memPut`; the load path keeps the stored `ts`, which `load()` also returns. |
| `Meta.kt` (`loadIndexLocked`, `load`) | Nothing is dropped by age at load any more. Hits have no age check. A miss with `v < MATCH_V` is searched again at once (as today). `load()` returns the file's own `ts`, so a title restored from its file keeps its real fetch time (`Meta.kt:335` and `:336` must not set it to now). |
| `Meta.kt` (miss retry) | A due miss (older than 90 days) is retried with the normal search (1–2 requests, #218 retry without the year), bypassing the early return for known misses (`Meta.kt:333`). `misses` and `missTs` change only after a real TMDB answer; on a failed request both are left alone, and the request waits and is retried as in T-381. Otherwise a failure would remove the key from the index and reset its 90-day clock. |
| `Store.kt` (drop **before** each refresh) | After the new titles and before the refresh, `MetaRepo.dropGone` removes from the index the entries (hits and misses) that are not in the list and were not fetched for 180 days. Never at load. Skipped when the list is empty or is only a window of the database (`wholeList`). A failed or incomplete provider load keeps the previous list, and the 180 days protect other playlists and hidden content. **The per-title files stay** (decision on #477): a title that returns is read from its file without a search, then it is due and costs one details request. |
| `Meta.kt` (new `refresh`) | One details request on `/{movie\|tv}/{tmdbId}` with `&language=`, through the request gate. Fetch first, then read the newest entry (`memGet ?: load ?: slim`), then merge, so a parallel `extended()` is not overwritten. Merged into the entry as it is **after** the request (nothing is merged if the match changed meanwhile): rating, votes, genre ids, countries; genre names only when the entry's `uiLang` is the app language; poster and backdrop only when empty (no new image downloads). Kept: description, IMDb/RT, `ext`, age rating, `chk`, `uiLang`, rematch result. If the per-title file is missing: `extended = false`, so the description loads on open. Returns whether something visible changed (genres, countries, the `votes >= 300` threshold). |
| `Meta.kt` (`request`) | Status-aware variant of `httpGet`. 404 (title removed at TMDB): the slim entry and the per-title file are dropped, so the title is searched again as new (this is not the cleanup above). A refused key ends the pass. No answer, 429 and server errors wait and are retried as in T-381, and the title stays due. |
| `Store.kt` (`Classifier.run`) | After the new titles: take the list's titles with a due hit, oldest `ts` first, up to the daily budget. Due misses (older than 90 days) share the same budget, oldest first. They go through the same batch loop (low memory, playback pause, key-press wait, batch pause). `version++` once at the end, only if a refresh changed something visible. The Diagnostics line also counts the refreshed and due titles. |
| `app/src/test/java/com/ipvio/stream/` | `MetaRefreshLogicTest`: due rule, miss rule and `MATCH_V`, budget over 24 hours in requests (several starts a day add up to one slice), oldest first, the drop rule (in list, incomplete list, 180 days), and the merge (fields changed and kept, genre names by language, poster only when empty). |

## Not changed

- The line format of `_slim.idx` and of the per-title files. `ts` keeps its field and only changes meaning: last fetch instead of last touch. No new SharedPreferences, so CLAUDE.md section 5 is not touched.
- The cache key `Item.mk` and the file names in `meta3/`. Pruning of titles that left the playlist stays a later task; this task only drops them after 180 days.
- Request gate (6), batch size and pauses; B-035 stays true.
- Behaviour without a TMDB key (no requests).
- Player and IPTV core, UI strings, backup JSON keys, manifest components.

## Acceptance criteria

1. No title disappears from rows, filters or "Top rated" because its entry is 30 days old.
2. Every title of the active list is refreshed about every 30 days: at most `ceil(n / 20)` titles per 24 hours, whatever the number of starts.
3. A refresh of a found title sends one details request, never a search. A "not found" retry sends the normal search (1–2 requests) and counts as such in the budget.
4. After a refresh, a title keeps its description, IMDb/RT ratings, age rating and any earlier rematch. Its poster stays the same unless it was empty.
5. A title only read from the stored file is not counted as fetched: its `ts` does not change, for hits and for misses.
6. A "not found" title is retried after 90 days through the daily budget (no wave), or right away after a `MATCH_V` raise. A failed retry (401, 429, offline) leaves the miss and its date unchanged.
7. A 404 makes the title new (searched again); a refused key ends the pass; no answer and 429 wait and retry (T-381), without marking anything.
8. Nothing is dropped at load. Before a refresh, entries not in the list and not fetched for 180 days leave the index, their files stay; nothing is dropped when the list is empty or incomplete. A dropped title that returns is restored from its file without a search.
9. The home screen is rebuilt only when a refresh changed genres, countries or the "Top rated" threshold.
10. Without a TMDB key, nothing changes.
11. `MetaRefreshLogicTest` passes; `behaviour-check.sh` reports no missing marker. the register text on misses (B-253) is updated, and a new entry (B-798) describes the refresh.

## Risks

- **Visible behaviour:** ratings and vote counts now update every day for a slice of the library, so the order of "Top rated" can change slightly from day to day. Titles no longer vanish for days.
- **Traffic:** at most `n / 20` requests a day, and on average about `n / 30` when the app runs every day. For 10,725 titles that is at most about 540 a day, against about 19,000 in a wave today. For a 30,000-title list at most 1,500 a day. Estimated time on a weak Fire TV stick: about 80 s a day for 10,000 titles (estimate, not measured).
- **Data:** about 1.5–3 KB per gzipped details answer, about 20 MB a month for 10,000 titles (estimate). No poster downloads, because posters are kept.
- **Users who start rarely:** the backlog is worked off at the daily rate. Entries stay visible, so they are only a few days older.
- **Several playlists or profiles:** only the active list is refreshed. The cache is shared, so titles in several lists are refreshed once.
- **TMDB terms:** whether the terms limit how long data may be cached is **unverified**.
- **Revoked key:** today `basic()` retries new titles on every start when the key fails (existing behaviour, not changed here). The refresh stops at the first 401.

## Documentation

- `docs/ARCHITECTURE.md`: the refresh rule (step 5 of the start-up flow).
- `docs/BEHAVIOUR-REGISTER.md`: B-798 (the refresh); the text on misses in B-253 is updated.
- `docs/TESTING.md`: `MetaRefreshLogicTest` (T406).
- `CHANGELOG.md`: one line under Unreleased. Titles no longer disappear after 30 days; ratings are refreshed bit by bit.

## Test results

- See `T-511-metadata-rolling-refresh.md`.

## Status

Approved by the maintainer on issue #477 (2026-12-22): 1/20 as one constant, per-title files kept at the cleanup, budget in titles, retry as in T-381, drop before each refresh. Implemented in T-511.

Decided after a second review on 11 Dec 2026 (two independent analyses, cross-checked):
- "Not found" stays at 90 days, not 30: a retry is 1–2 searches and usually gives the same result (concerts, sport, provider titles, wrong years); a matcher improvement retries all misses at once through `MATCH_V`. Cost: 29 misses about 10–20 requests a month; 3,000 misses about 1,000–2,000 a month instead of 3,000–6,000. No earlier retry for recent releases until Diagnostics shows a need.
- The drop stays at 180 days, not 90: titles in the active list are refreshed every 30 days and never reach it. Only titles that left the list, or are only in a rarely used playlist, are affected; 90 days would hit users who switch playlists or start the app rarely.

implemented in T-511
