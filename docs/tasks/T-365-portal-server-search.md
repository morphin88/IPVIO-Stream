# T-365 – Search on Stalker portals uses the portal's own search, category by category, in parallel

## Goal

A user asked why the search does not find every title, for example 100 "Harry" titles of which only a few were loaded.
A Stalker portal loads only the first page of each movie and series category (`StalkerApi.write`). Until now the search
found the other titles only by paging through names in A-to-Z order (T-356, T-363): names that **start** with the text
(or with "the " + text), only in the categories of the preferred languages, within 60 requests per 2 minutes. "Dirty
Harry" or "When Harry Met Sally" were never found unless they were loaded.

T-356 recorded that the portal ignores `search=`. That rested on one request (`get_ordered_list&search=Michael`). The
user reports that the portal's own web page (as shown by STBEmu, which runs the portal's STB page) searches **inside a
category** and pages through the matches. So the server can search; the earlier test missed the parameters the page sends.
A full title index loaded in the background (about 14,200 pages for the portal copy's 198,000 movies, 4 to 8 hours) is
not needed.

## Changes

- `app/src/main/java/com/ipvio/stream/StalkerApi.kt` (additions only, plus one parameter):
  - `searchCategory`: the portal's own search in one category, with the request of the portal's STB page
    (`category`, `search`, `genre=*`, `abc=*`, `sortby=added`, `fav=0`, `hd=0`, `not_ended=0`), up to 3 pages of matches.
    Tells whether the portal ignored `search=` (first page), whether more matches exist, and whether the portal answered
    "429 Too Many Requests". Only a call that runs alone may log in again after a failed page: parallel logins would push
    each other's token out on a portal that allows one device.
  - `searchRequest`: one request that returns the HTTP code itself (not the shared `note`, which parallel requests overwrite).
  - `call` gets `retry429` (default true, so every other caller is unchanged); the search passes false, because it slows
    all its parallel requests down instead of retrying one by itself.
- `app/src/main/java/com/ipvio/stream/StalkerFind.kt`: `search` first tries the portal's own search (`serverSearch`):
  - one probe category alone; if the portal ignored `search=`, this is remembered per portal and the search falls back to
    the name paging of T-356/T-363 (one request lost, once per session);
  - otherwise every movie and series category that is not fully loaded is searched, the preferred languages first, 4 at a
    time (`SERVER_SEARCH_PARALLEL`), at most one request start every 100 ms (10 per second), within its own budget of 200
    requests per 2 minutes;
  - a 429 answer widens the gap (100, 250, 625, 1000 ms), pauses 2 s (`delay`, not on the main thread) and puts the refused
    categories back into the queue (at most twice each); after 4 slow-downs the search stops and retries later;
  - found titles are added after every 20 categories, so hits appear while the search runs;
  - leaving Search or typing another text stops it before the next request; a stopped or cancelled search can run again;
    a search is "searched to the end" only when every category finished.
  - `progress` (text, categories searched, categories in all) for the screen.
- `app/src/main/java/com/ipvio/stream/StalkerFindLogic.kt`: pure helpers and constants: `serverSearched` (did the portal
  really search), `searchOrder`, `searchPages`, `slowerGap`, `retryInMs`, `progressFraction`, `PROGRESS_NOTE`.
- `app/src/main/java/com/ipvio/stream/SearchScreen.kt`: while the portal search runs, the hit count line shows
  "Portal 40/120" and a thin bar under it (`DS.ProgressHeight`, `Accent2` on `Surf2`); the line keeps its height.
- `app/src/main/java/com/ipvio/stream/DictT365.kt` (new) and `Lang.kt`: the note "Portal {0}/{1}" in 16 languages.
- Tests: `PortalServerSearchTest` (15).
- Mock (`docs/testing/mock`): `replica_plant` puts given titles deep inside every third category (load tests); the log
  line shows the API requests being answered at once (`inflight=`).

## Not changed

- The name paging of T-356/T-363 (`StalkerApi.findTitle`) and the detail-page look-up (`StalkerFind.lookup`).
- Login, the first load, `loadChunk`, Xtream and M3U sources, EPG, player, SharedPreferences keys, backup keys, stored files.

Protected area: `StalkerApi.kt` is a playlist source (CLAUDE.md section 5). The change adds functions and one defaulted
parameter; existing behaviour of the other callers is unchanged. **Needs the maintainer's review.**

## Acceptance criteria

1. On a portal that searches, "harry" finds titles that contain the word anywhere in the name ("Dirty Harry", "When Harry
   Met Sally") in every category, also when they were never loaded.
2. At most 4 requests run at once and at most 10 start per second.
3. A portal that answers 429 is slowed down to its limit and the search still finishes.
4. A portal that ignores `search=` costs one extra request, then the old name paging runs as before.
5. Typing another text or leaving Search stops the search within a few seconds; the same text can search again later.
6. While it runs, the line shows "Portal n/total" and a bar; the keyboard does not move.

## Risks

- The request of the portal's STB page is taken from Ministra's open-source client from memory and checked only against
  the mock. **Not tested on the real portal.** If the real portal needs other parameters, the probe sees the normal list and
  falls back to name paging (criterion 4), so nothing gets worse than before.
- `serverSearched` judges from the first page: a portal that filters by other fields (original name, actors) is accepted
  when its total is below the category's total.
- 120+ requests per search on a real portal. They are spread out (10 per second at most) and slowed down on 429, but a
  portal may lock an account for a burst without answering 429. Not measured on the real portal.
- Known limits left from the review (not blocking): a category other than the probe that looks "ignored" counts as not
  searched; a category without an answer is queued again without a pause; `login` without `force` is check-then-act (two
  threads can both log in when the session expires exactly then; the first request of a search runs alone, so a search
  normally starts with a fresh session).
- Matches beyond 3 pages per category (about 42 to 60) are not read; the search is then not marked "searched to the end".

## Documentation

- `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-414, `docs/FEATURES.md` (Stalker row),
  `docs/testing/mock/replica.py` header.

## Test results

- `testDebugUnitTest`: 2864 tests, 0 failures, 2 skipped (2026-12-20). `PortalServerSearchTest` 15/15.
- `.claude/scripts/behaviour-check.sh`: 1269 markers, 0 missing. `.claude/scripts/ui-check.sh`: 0 entries over baseline.
- `assembleDebug`: built.
- Emulator (Android TV, replica mock with `replica_search` and two titles planted in 26 of 124 categories, volume 0),
  2026-12-20, "harry":

  | Test | Portal | Result |
  |---|---|---|
  | 1 | normal | 52 of 52 planted titles, 120 requests in 11 to 13 s, at most 4 at once, 10 per second |
  | 2 | every answer 1.5 s late | 52 of 52 in 63 s (one at a time would take over 3 minutes) |
  | 3 | at most 4 requests per second, the rest 429 | 52 of 52 in 34 s, 124 requests, settled at 4 per second |
  | 4 | ignores `search=` | 1 probe request, then 102 name-page requests as before |
  | 5 | text changed during the search | the old text's requests stop within seconds; the new text searches |
  | 6 | Search left during the search | requests stop about 4 s later; back in Search the same text searches again |
  | 7 | progress | "Portal 0/120" to "Portal 113/120" with the bar, then "52 more titles from the portal" |
  | 8 | portal down after the list loaded | 16 login attempts in 90 s (first search and one retry), no search request; "Portal search continues shortly …" |

- Independent code review (subagent), three rounds. Round 1: 4 blocking findings (429 read from the shared note and
  retried inside `call`; categories dropped without a trace; a sleep on the main thread; a cancelled search never running
  again). Round 2: 3 more ways a category could get lost (an unanswered probe, an exception in a pool task, state writes
  from 4 threads in nested snapshots). All fixed; load tests 1, 3, 5, 6 and 8 run again after the fixes. While fixing, a
  bug of this change was found by load test 3: with its retry switched off, `call` returned "no connection" for a 429, so
  the search never slowed down (fixed, test 3 then settled at 4 requests per second).
- Real device and real portal: **not tested** (the user asked not to use the Shield now).

## Status

Done on the emulator. Needs the maintainer's review (protected area) and one test on the real portal.
