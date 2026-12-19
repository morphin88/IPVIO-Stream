# T-273: Xtream categories in parallel up to the account limit (T-271 package P5)

- **Status:** implemented 2026-12-14, not device tested, CI green
- **Depends on:** T-272.

## Goal
Read `max_connections` from the `user_info` already fetched in `XtreamApi.verify`. Workers = max_connections clamped to 1..3, 3 if unknown (reference `_categoryConcurrency`, `_warmCategories`). Apply it to the per-category path and to the three parallel kind requests (an account with 1 connection must not get 3 parallel requests). Failed category: retry at most twice. Logic in a `*Logic.kt` with JVM tests. Diag counters: number of workers, max_connections (number only), refused requests. No login data in logs.

## Approval and decisions (maintainer, 2026-12-13)

- The maintainer approved the database rebuild after T-271 and delegated the decisions: "decide everything important", copying VesperTV code is allowed where needed (keep a KDoc origin line for verbatim ports, GPL-3.0-only).
- Decisions taken from the T-271 open questions: (1) the baseline is measured by the maintainer on device with the existing Diag start/load lines, before and after this update; (2) a one-time background database build on first start is acceptable for existing users; (3) the Xtream direct write (T-274) is done in this series, last, and only if T-272 and T-273 are green; otherwise it is left open.
- Still not allowed: deleting or renaming any existing user file (`pl_<key>.bin`, `pl_<key>.m3u.gz` stay; cleanup P7 stays off for at least one release), new or upgraded dependencies (framework SQLiteOpenHelper only), backup JSON changes, renaming SharedPreferences names or keys. A new preference key only if unavoidable, documented in the task file and in docs/ (protected area).
- The runtime fallback to the memory path (`DbFailed`) and the rollback switch `CatalogSwitch.DB_MODE` stay.
- Plan and facts: docs/tasks/T-271-playlist-database-plan.md, ADR docs/adr/0008-playlist-database-default.md (set to Accepted by T-272).

## What was done (2026-12-14)

- `XtreamWorkersLogic.kt` (new, pure Kotlin): `parseMaxConnections`, `workers` (1..3, 3 unknown), `retry` (at most 2 retries, not after entries arrived), `backoffMs`, `round`, `note` (Diagnostics text).
- `XtreamApi.kt`: `verify` stores `maxConnections`; `write` derives the worker count, a fair `Semaphore(workers)` gates every list request (`stream`), the kind pool has `workers - 1` threads (none with one connection: movies and series follow the channels, through the existing "fetch on its own" path), per-category requests run in rounds with a buffer per helper category and ordered hand-over, `ask` retries a failed category twice. "A part that fails in parallel is asked again alone" is kept. One Diagnostics line per load; no address or login data.
- Playback check: `refreshOthersDue` returns while `AppNav.playing`; a refresh of the main list has no such check, so it can run during playback. It then uses up to the account limit in connections (unchanged from today, now at most as many as allowed). A one-connection account can drop a playing stream on such a refresh. Noted in TECH-DEBT row 29; playback not changed.
- Reference file `lib/services/playlist_session.dart` was not available in this session; the rule follows the task text (clamp 1..3, 3 unknown). Nothing was ported, no origin line needed.
- No new key, no storage or backup change, no dependency.

## Test results

- `XtreamWorkersLogicTest` 9/9: run with kotlinc 2.0.21 and JUnit 4.13.2 against the real `XtreamWorkersLogic.kt`. Not run with Gradle here.
- `XtreamApi.kt`: not compiled here (no Android classpath), **unverified** until CI.
- Checks: see the report below (behaviour, english, protected, ui scripts).
- CI: build.yml run 49229790122 on 6c80940 (unit tests + assembleDebug): success. https://github.com/Emrodev/IPVIO-Stream/actions/runs/49229790122

## Device test steps (maintainer)

1. Refresh an Xtream playlist on an account with one connection, Settings > Diagnostics open: "Xtream: 1 parallel requests, max_connections 1, ..." and a complete list; note the load time.
2. Same on an account with several connections: 3 (or the limit) parallel requests, complete list; compare the load time with step 1 and the old build.
3. With a content choice (few categories per kind): all chosen titles present, same order as before.
4. A provider without `max_connections`: "max_connections unknown", 3 requests.

## Review fix R-15 (review of 14 Dec 2026)

- Confirmed in code: only `stream()` took a permit; `text()` (category lists, login check) ran outside the gate. Fixed: `XtreamWorkersLogic.withPermit(gate)` is used by `text()` and `stream()`; no thread holds a permit while it calls `text()` (checked: the category calls run before `stream`, not inside its callback), so no deadlock. `XtreamWorkersLogicTest` 12/12 (3 new, real threads). Device step: B-283 step 6.

## Review fix R-17 (review of 14 Dec 2026)

- Fixed: `PlaylistError` got an optional `status` (HTTP code, default 0); `XtreamApi` sets it for non-successful answers; `XtreamWorkersLogic.retry(failures, delivered, status)` stops for 401, 403, 404, 410, 451 (same set as `isPermanentHttp`). `XtreamWorkersLogicTest` 15/15. Device step: B-283 step 7.
