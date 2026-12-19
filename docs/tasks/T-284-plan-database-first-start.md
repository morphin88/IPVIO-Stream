# T-284 – Plan: database-first start, usable within 2 s (orchestration of T-285 to T-290)

## Goal

After a cold start on the Fire TV (AFTKM, Android 11) with a playlist of about 56,600 channels, 188,000 movies and 54,000 series, the app is **usable within 2 s**. Decision record: [ADR 0009](../adr/0009-database-first-start.md) (Proposed). This file is the plan only; it changes no code.

## Targets (measured by the maintainer's local session, median of 5 cold starts, `am force-stop` then `am start -W`)

| Id | Measured from process start to … | Today | Target |
|---|---|---|---|
| U1 | Home shows real rows (not the skeleton) | 34.6 s / 38.0 s ("Home visible", definition in `benchlib.py`, **unverified**) | ≤ 2 s |
| U2 | OK on the first Home card opens its detail page | not measured | ≤ 2 s (+ the key press) |
| U3 | Live TV shows the channels of the last group | not measured | ≤ 2 s after the tab key |
| U4 | Search accepts input and shows hits for "news" | 10.5 s / 10.6 s (first open) | ≤ 2 s after the tab key, hits ≤ 1 s after typing |
| S1 | `S1 app start to first titles` (existing line) | 17.9 s / 18.3 s | may stay in the background, must not block U1 to U4 |

U2 to U4 get their own timing lines in T-286, so the bench script can read them from the log instead of screenshots.

## Facts this plan rests on (code at `181a419e`, device log of 14 Dec 2026)

- Start reads the whole stored window: `PlaylistStore.fromLocal` → `takePreread`/`readCache` → `PlaylistCacheIO.read`, 220,394 titles in 16,451 ms. Window size: `CatalogModeLogic.holdsAll` + `windowBudgetFor` (`WHOLE_FACTOR = 5`), `PlaylistStore.windowBudgetFor`.
- `PlaylistStore.channels` is read 57 times in 19 files; most screens wait for it.
- The database holds every title, live channels included, with page and category queries: `Catalog.page`, `pageAt`, `categories`, `byId`, `byIds`, `byIdsShown`, `live`, `search`, `cardCounts`.
- Movies and series already have database screens: `BrowseDb.kt`, `HomeDb.kt` (`HomeDb.lists`, `DbCats.shown`), `SearchDb` (**unverified** name of the search path, check `SearchScreen.kt`).
- `Catalog.openFile` opens read-only without WAL: one connection, queries run one after another.
- `CatCounts.prefetch` (in `BrowseDb.kt`) starts 8 s after the list is shown (`PlaylistStore.kt` about line 2189) and took 8,880 ms for 447 movie categories.
- Search in the database mode builds an in-memory index of the live channels only (`SearchCache`, `SearchScreen.kt`); the 5 s frame block on the first open is **unverified** after T-281.
- PR #385 (head `1c7e8ce0`, base `dev`, CI green, author frod73): Home snapshot `pl_<key>.home` per profile, stored trending list, steady big picture, sidebar closed until the first key. Conflicts with this branch in `HomeScreen.kt`, `CHANGELOG.md`, `ARCHITECTURE.md`, `BEHAVIOUR-REGISTER.md`, `TESTING.md`. Its numbers T-275 to T-281, B-281 to B-287 and TESTING T99 to T105 are already used on this branch.

## Tasks (one session each, in this order)

| Task | Title | Depends on | Approval before start | Expected effect |
|---|---|---|---|---|
| [T-285](T-285-port-home-snapshot.md) | Take PR #385 into this branch, renumbered | – | yes (new cache file `pl_<key>.home`, `trending_v1.txt`) | U1 about 1–2 s (Home rows), clicks still wait |
| [T-286](T-286-start-timing-and-db-queue.md) | Timing lines U1 to U4; category counts after Home; no foreground read behind a long background read | T-285 | no (no visible change except later card counts) | measurable U1 to U4; Home database lists not delayed |
| **Gate G0** | Maintainer measures U1 to U4 and S1 on the Fire TV with the head after T-286 | T-286 | – | baseline for the next steps |
| [T-287](T-287-home-clicks-from-db.md) | Home usable during the snapshot: clicks, "Show all" and categories read the database | T-286, G0 | yes (behaviour during the first seconds) | U2 ≤ 2 s |
| [T-288](T-288-small-start-window.md) | Small start window in the database mode | T-287 | **yes, decision needed** (database merge rules become visible, T-243) | S1 about 4–5 s instead of 17 s (**estimate**, linear in titles) |
| **Gate G1** | Maintainer measures again; T-289 and T-290 are re-planned from the result | T-288 | – | decide whether the live list itself is the next block |
| [T-289](T-289-live-tv-from-db.md) | Live TV from the database until the live list is in memory | G1 | yes (Live TV, zapping, protected player area) | U3 ≤ 2 s |
| [T-290](T-290-search-from-db.md) | Search usable at once: live channels found in the database, no index wait | G1, S6 trace | yes | U4 ≤ 2 s |

Tasks run one after another: T-285 to T-289 all touch `PlaylistStore.kt` or `HomeScreen.kt` (CLAUDE.md section 9: no parallel edits to the same file).

## Orchestration rules

- **One cloud session per task**, model Sonnet, effort medium, started by the orchestrating session with the handoff text of the task file (section "Handoff").
- The orchestrating session starts the next task only after the previous one reports: pushed commit SHA, green `build.yml` run, updated task file and `WORK_STATE.md`. At a gate it waits for the maintainer's measurement.
- Branch: `claude/vesper-refactor` only. Before every push: `git fetch origin claude/vesper-refactor` and `git merge --no-edit FETCH_HEAD` (no rebase, no force push; others push to this branch).
- CI: `build.yml` has `workflow_dispatch`; a session starts it with `gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/vesper-refactor` and waits for the run of its own head SHA. Red: fix and run again; after 3 failed attempts revert, write the reason into the task file and stop.
- Stop rule: a task that finds it needs a storage format change, a renamed file or key, a new dependency, a change in `PlayerScreen.kt` beyond what its file allows, or a visible change not named in its file stops and reports to the orchestrating session instead of going on.
- No pull request, no push to `dev` or `main`, no release.

## Numbering (checked on all remote branches, 14 Dec 2026)

- Tasks: T-284 (this plan) to T-290. PR #385's T-275 to T-281 become T-285a to T-285g (mapping in T-285).
- Behaviour register: B-287 to B-293 for PR #385's B-281 to B-287 (same order); new entries from B-294.
- TESTING: T112 to T118 for PR #385's T99 to T105 (same order); new rows from T119.
- ADR: 0009 (this plan).

## Measurement protocol for the maintainer's local session

- Builds: the local `bench` build type of the earlier measurement (release with R8, debug key, profileable, suffix), never committed.
- Same playlist, same profile, the database migration finished, `cmd package compile -f -m speed-profile` before the runs.
- Per gate: U1 to U4 and S1, 5 cold starts each, median; the Diagnostics lines "Start: …", "Category counts …", "Home (database) …" and the new U lines with their times.
- Results go into `docs/quality/perf-fire-tv-<date>.md` (no raw data, no credentials, no playlist addresses).

## Risks

- Database screens and memory screens can show a title differently (merge rules, T-243). T-288 must list every difference before it changes the window.
- Users whose database is missing or not valid still get the old path (full read); the fallback stays.
- PR #385 was tested on a Smart TV Pro with 14,124 entries, not on a Fire TV with 300,000.
- Gains are estimates until the gates are measured.

## Documentation needed

ADR 0009; task files T-285 to T-290; per task: CHANGELOG, BEHAVIOUR-REGISTER, TESTING, WORK_STATE; `docs/ARCHITECTURE.md` when the start path changes (T-288).

## Test results

None (plan only, no code change).

## Status

Planned. Waiting for the maintainer's go on ADR 0009 and on T-285.
