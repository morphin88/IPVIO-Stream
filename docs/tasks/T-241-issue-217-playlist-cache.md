# T-241: Whole playlist is re-read on every app start (issue #217)

**Status:** option B (diagnostics only) approved by the maintainer and implemented, not compiled, not device tested. The cause stays unconfirmed until the maintainer's device log shows which case it is. Option C (a real fix) needs that log first.
**Issue:** #217. Expected: the stored playlist is used at start and refreshed only on request or by the configured plan.
**Supersedes:** the analysis in T-166 (branch `claude/issue-217`, plan only). That file is not on `dev`; this task keeps its findings and adds the points marked NEW.
**Checked on:** `origin/dev`. Nothing built or run (no Android SDK, no device).

## Cause (analysis)

"Re-read" can mean two different things at start. Both are visible in Settings > Diagnostics (`PlaylistDiag.log`):

| Diagnostics line | Meaning |
|---|---|
| `cache` | stored list used, no download, no re-parse (expected case) |
| `stored list` (NEW) | the stored whole list (`.gz`) was parsed again, no network (`fromGz`) |
| `parsed` | the playlist was downloaded and parsed |

What the code does (`MainActivity.kt` ~l.375, `PlaylistStore.loadInner` / `fromLocal`):

1. Start computes `skip = !SettingsLogic.refreshDue(plan, last, now, zone)`. `PlaylistRefresh.markFor` runs only after a clean load with `skip == false` (`StartupLogic.shouldMarkRefreshed`). Plan, last-refresh and mark are consistent. Default is daily (mode 2); a user who chose "at every start" (mode 0) downloads at every start by design.
2. With `skip == true` the network is not used when `fromLocal` returns `Local.OK`. `fromLocal` leaves the cheap path (`cache`) and falls to the `.gz` re-parse or to a download when:
   - a. no cache file, or `readHeader` / `readCache` fails: both delete the cache file on any exception (`runCatching { f.delete() }`), and `writeCache` swallows every exception without a log line, so a cache that cannot be written or read is retried silently at every start (NEW);
   - b. `head.hidden != hidden`: the stored header is compared with `PlaylistMode.withMode(...)`, which adds tags (list mode, "merge seasons", content-choice cut). If the value written by `writeCache` differs from the value computed at start, the cache never matches and the `.gz` is parsed again at every start (NEW, plausible, unverified);
   - c. `legacyTooBig` (old header without language counts, big file);
   - d. database mode: `CatalogModeLogic.Start.DOWNLOAD` resets the marker and downloads.
3. `.gz` re-parse only happens with `allowGz == skip == true`; with `skip == false` (plan due) a download is expected anyway.

Not confirmed which case the reporter hits. No code path found that ignores the plan by itself.

## Options

- **A: no code change.** Reporter checks the refresh mode (mode 0 = by design). Zero risk. Fits only if the log shows `parsed` and mode 0.
- **B: diagnostics only (recommended first step).** Add Diagnostics notes for each exit of `fromLocal` that is not `cache` (reason: no file, header unreadable, hidden mismatch with both values, too big, db mode) and for `writeCache` failures. No change of file names, formats or keys. Touches `PlaylistStore.kt` (protected IPTV core area, so approval needed) plus a pure helper and a JVM test. Gives the reporter's log a definite answer.
- **C: fix the mismatch (b) once confirmed.** If the header's `hidden` is written differently from what `withMode` returns, either compare normalised sets (no format change) or write the full set into the header (format change: protected, needs approval and a migration for old headers: old files would count as mismatch once and be rewritten).

## Question for the maintainer

1. Approve option B (diagnostics only, no format change) as the next step?
2. Can the reporter send the Diagnostics start log (lines `cache`, `stored list`, `parsed`) and say which refresh mode is set, whether database mode is on, and whether a language choice, content choice or "merge seasons" is active?
3. If the log shows a hidden mismatch: allow option C without format change (compare normalised sets)? A format change (writing the full set into the header) only after a separate approval.

## Affected files (for B / C, not changed)

- `app/src/main/java/com/ipvio/stream/PlaylistStore.kt` (`fromLocal`, `writeCache`, `readCache`)
- `app/src/main/java/com/ipvio/stream/PlaylistCacheIO.kt` (header `hidden`, only for C with format change)
- New pure helper `*Logic.kt` and a JVM test under `app/src/test/java/com/ipvio/stream/`
- `docs/BEHAVIOUR-REGISTER.md` (new entry: start uses the stored list), `docs/TESTING.md`, `CHANGELOG.md`

## Risks

- Cache files and header layout are protected. B and the no-format variant of C keep them as they are.
- A looser match could show a list that does not fit the current language or content choice. The refresh plan must stay the rule for downloads.

## Device test steps (for the maintainer, existing build)

1. Settings > Playlist > refresh: note the mode. Use "daily" with a set hour before now.
2. Open the app, let the list load, close it fully, open it again.
3. Settings > Diagnostics: expect a `cache` line and no `parsed` line at the second start.
4. If a `stored list` or `parsed` line appears instead, copy the log lines and report the setting from step 1, the database mode switch, the language choice, the content choice and "merge seasons".
5. Mode "at every start": a `parsed` line at each start is expected.

## Implemented (option B)

- New `CacheStartLogic.kt` (pure text helpers, no Android) and `CacheStartLogicTest.kt`.
- `PlaylistStore.kt`: one settings line per start in `fromLocal`; a reason line at each exit that is not the cache hit; a line when `writeCache` fails, when the header cannot be read and when the cache read fails. No decision, file name or format changed.
- Docs: register B-259, TESTING T82, CHANGELOG.

## Test results

- Run: `behaviour-check.sh`, `protected-check.sh`, `english-check.sh` (see WORK_STATE).
- Not run: kotlinc syntax check and the JVM test (the Kotlin compiler download was refused by the permission check, so nothing was compiled), Gradle, device.
