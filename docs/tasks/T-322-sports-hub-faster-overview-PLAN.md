# T-322 – Sports Hub: the Overview appears faster (PLAN, awaiting approval)

Status: **steps 0, A, B, E, C measured; F done in code (not device tested); D only if needed.** Base: `claude/t-321b-bars` (T-321b). Not measured on a device: every
cause below is read from the code; how much each one costs on the stick is **unverified** (step 0 measures it).

## Goal

Opening the Sports Hub shows the Overview (featured game, "Your games today", live, coming up, results) within about
one second when data is available, instead of a long "Loading games" wait. Same games, same channel hits, same order
once everything has loaded. No change to stored user data, matching rules or the player.

## Analysis: what happens between "open hub" and "Overview visible"

Read path: `SportHub` (`SportHub.kt` ~l.151) → `SportFeed.State` → `HubOverview` (`produceState` →
`buildOverview` on `Dispatchers.Default`) → `HubOverviewBody`. Until `buildOverview` returns, the screen shows
"Loading games" (`m == null`, `SportHub.kt` ~l.327).

| # | Cause | Where | Effect |
|---|---|---|---|
| C1 | **The Overview waits for channel matching.** `buildOverview` calls `hub.chans(g)` (synchronous `SportWatch.resolve`) for every live game, the first 30 upcoming games and the featured candidates. Off the UI thread `resolve` calls `sportOffMain`, which **waits for the full sports channel filter** (`isSportChannel`, two regexes per channel, 56,590 live channels on the maintainer's list) and then `SportData.channelsFor` per game (scan of all sports channels). Nothing is shown before all of this is done. | `SportHub.kt` `buildOverview`, `SportWatch.kt` `resolve`/`sportOffMain`, `SportData.kt` `channelsFor` | Most likely the main delay on big playlists. |
| C2 | **The sports channel filter starts late.** The only warm-up (`SportWatch.prewarm`) runs 2.5 s after Home and only after `LiveGenre.split` and `LiveBundleLogic.bundle` of all channels in the same job. Opening the hub before that means the overview starts the filter itself. | `HomeScreen.kt` ~l.545 | Adds the full filter time to the first opening. |
| C3 | **One overview rebuild per league answer, not cancellable.** The feed sets a new `value` for each league (about 22 default leagues, more if switched on). Each new `feed.games` restarts `produceState`; the old `withContext(Default)` block is CPU-only without cancellation points, so it runs to the end anyway. Up to ~22 builds compete for 4 slow cores during the first seconds. | `SportHub.kt` feed `produceState`, `HubOverview` | CPU contention; the first visible model comes later. |
| C4 | **No data after a cold app start.** `SportData.peek` reads an in-memory cache only. After the app restarts the hub always waits for the network (8 s connect / 12 s read timeout per league). | `SportData.kt` `load`/`peek` | Every first opening of the day/session waits for ESPN. |
| C5 | **The filter repeats the regex per channel although groups repeat.** `isSportChannel` runs `CHANNEL` on `i.group` for every item; a playlist has a few hundred to a few thousand distinct groups. | `SportLogic.kt` l.26 | Part of the filter time in C1/C2 (regex per group could run once). |
| C6 | The TV-guide sports slot scan (`SportLogic.collect` over all live channels) starts at the same time on `Default`. | `SportHub.kt` ~l.178 | Competes for CPU with C1/C3; not on the overview's path itself. |

Not a cause: OkHttp (one shared client, synchronous calls on IO, all leagues in parallel), JSON parsing (small answers).

## Plan (steps in order of benefit and risk; each step is its own commit, one PR into `dev`)

### Step 0 – measure (no behaviour change)
- Debug-only timing log lines (`Log.d`, tag `SportPerf`, only in debug/test builds): hub opened, first peek result,
  first league answer, all leagues answered, sports channel filter start/end and count, each `buildOverview` duration
  and the number of `resolve` calls, first model shown.
- The maintainer opens the hub on the stick (cold app start, and second opening) and sends the log lines.
- Purpose: confirm C1/C2 as the main cost before touching behaviour. Files: `SportHub.kt`, `SportWatch.kt`.

### Step 1 – Overview first, channel hints second (fixes C1, largest gain)
- Split `buildOverview` into two passes:
  1. **Fast model** without any channel match: games, live, coming up, results, counts, "Your games today",
     leagues, featured game chosen by the existing order *without* the channel condition. Shown at once.
  2. **Channel pass** in the background: `withCh`, `liveMine` and the channel-preferring featured choice, only when
     `SportWatch.readySportChannels(live)` is ready (no waiting on the lock); re-run when `SportWatch.sportReady`
     or `SportWatch.hitsReady` changes.
- Rows already show their play icon through `chansShown` (T-279), so they fill in the same way as on other tabs.
- **Visible change (needs approval, section 6):** for a moment the featured game may be one without a channel and the
  "Live on your channels" part may fill in a moment later. Option 1b to avoid a jump: keep the fast featured game for
  the session unless it ends, and only use the channel pass for the next build. Recommendation: **1b** (calmer screen).
- Logic into a new pure `SportOverviewLogic.kt` (featured order, sections) with a JVM test; `SportHub.kt` calls it.

### Step 2 – start the sports channel filter early and on its own (fixes C2)
- Run `SportWatch.prewarm(live)` in its own background job right after the live list is ready (no 2.5 s wait, not
  behind genre split and bundling), at low priority (`BgWork.io`-style dispatcher) so Home stays smooth.
- Also start it when the hub opens if it has not run (already happens through `sportChannels` on the UI thread).
- Risk: CPU on Home start on weak sticks. Mitigation: low priority; measure with step 0 logs and the T-320 sweep.

### Step 3 – fewer, cancellable overview builds (fixes C3)
- Feed: publish the first wave once when the cached/peeked games are in and then at most every ~400 ms
  (conflate league answers), instead of once per league.
- `buildOverview`: `ensureActive()` between sections so a stale build stops when a newer one starts.
- Test: pure throttle helper in `SportOverviewLogic.kt` with a JVM test.

### Step 4 – faster sports channel filter (fixes C5)
- In `SportLogic.isSportChannel`, remember the group result per distinct group string for one pass
  (`HashMap<String, Boolean>` local to the filter, so no global state). Title check unchanged. Same result, same order.
- JVM test: same output as the old filter on a mixed list (extends `SportBackgroundTest`).

### Step 5 – last games on disk (fixes C4) – **needs approval: new cache file**
- Store the last successful ESPN answer per league and day as a file under `cacheDir/sport_feed/` (cache dir, not in
  the backup, not a SharedPreferences key, no existing format changes). `peek` falls back to it after a cold start, so
  the overview shows today's last known games at once and the network refresh replaces them as today.
- Only today's key is read; files older than 2 days are deleted. If the file is damaged it is ignored.
- Visible change: after a cold start scores can be a few seconds old until the refresh arrives (same as today's warm
  reopen). Optional small "updating" hint — recommendation: no new text (would need translations).
- Alternative if a new file is not wanted: skip step 5; steps 1 to 4 still help every opening after the first league answer.

### Not planned (unless step 0 shows it matters)
- An index for `channelsFor` (team key → channels) instead of scanning all sports channels per game.
- Fewer ESPN requests (one request for several leagues is not offered by the scoreboard API; **unverified**).
- Moving the guide slot scan (C6) later.

## Affected files

`SportHub.kt` (feed, `buildOverview`, `HubOverview`), new `SportOverviewLogic.kt`, `SportWatch.kt` (prewarm entry,
debug timings), `HomeScreen.kt` (prewarm job), `SportLogic.kt` (group cache), `SportData.kt` (step 5 only),
tests `SportOverviewLogicTest.kt`, `SportBackgroundTest.kt`. Docs: `BEHAVIOUR-REGISTER.md` (new entry; check B-017,
B-040, B-252, B-286, B-366, B-367), `TESTING.md`, `CHANGELOG.md`, `ARCHITECTURE.md` (step 5: new cache file), `WORK_STATE.md`.

Protected areas: no SharedPreferences key, backup key, manifest component or player code changes. `PlayerScreen.kt`
untouched. Channel matching rules (`SportMatchLogic`, `matchesAt`, `channelsFor`) unchanged.

## Acceptance criteria

1. With cached games (second opening, or step 5 after a cold start) the Overview is visible in < 1 s (step 0 log).
2. The Overview never waits for the sports channel filter (no `sportOffMain` call on its first build).
3. After everything has loaded: same games, same channel hits, same featured choice rules as before.
4. No ANR or stutter on Home with the 220k playlist (B-252, B-286 steps).
5. JVM tests for `SportOverviewLogic` and the filter equality pass.

## Risks

- Featured game or "Live on your channels" changes a moment after opening (step 1; reduced by option 1b).
- Earlier prewarm costs CPU during Home start (step 2).
- Old scores for a few seconds after a cold start (step 5).
- None of this can be measured here: device timings come from the maintainer (step 0 and after each step).

## Decisions needed from the maintainer

- D1: Approve steps 0 to 4? (recommended)
- D2: Step 1 variant: 1b (featured game stays) or 1a (featured game may switch to one with a channel).
- D3: Step 5 (new cache file under `cacheDir`): yes / no.
- D4: One PR with step commits, or one PR per step (recommended: step 0 alone first, then 1 to 4, then 5).

## Decisions recorded (maintainer, 17 Dec 2026)

- Step 0 approved and built first. The maintainer works on the hub UI (T-321 chain) at the same time, on another branch.
- Order agreed in chat: steps 2 and 4 can run in parallel with the UI work (no Overview code); steps 1 and 3 change
  `buildOverview`/`HubOverview` and wait until T-321d (Overview redo) is in `dev`.
- D2, D3 and D4 still open.

## Step 0 – result in code

- New `SportPerfLogic.kt` (pure: line format, time since start, slowest league) and `SportPerf.kt` (test builds only,
  `TestBuildLogic.allowed`; logcat tag `SportPerf` and Settings > Diagnostics through `Diag.note`).
- Hooks: `SportHub.kt` (feed start, each league's first answer, guide slot scan, each Overview build with the channel
  match time and count, first model shown; `HubOverviewModel` got two measurement fields `checked`, `chMs` with defaults),
  `SportWatch.kt` (`filterSport` duration and counts). No behaviour change in any build.
- Lines per opening: `feed`, `first-league`, `all-leagues`, `build#1..30`, `shown`, `sport-filter` (once per live list),
  `guide-slots` (once per 30 minutes). Example: `SportPerf build#3 +2140ms ms=1810 games=48 checked=31 chMs=1760 sportCh=false`
  would mean that build 3 spent almost all its time on channel matching while the sports channels were not ready (C1).
- How to read them: `shown` minus `first-league` is the time lost after data was there (C1, C3); `sport-filter ms` is C2/C5;
  `first-league` itself is the network (C4).
- Checks: `SportPerfLogicTest` 5/5 (kotlinc 2.0.21, JUnit 4.13.2); behaviour-check 1091/0 missing; ui-check 0 over
  baseline; focus-check 0; untranslated-check 0; english-check and protected-check (base HEAD) clean. Not run: Gradle, device.
- Register B-375, TESTING T195, CHANGELOG line.
- Maintainer test: B-375 steps 1 to 4, then send the `SportPerf` lines of both openings (cold and warm).
- Device script (added the same day): `tools/device-test/t322-sport-perf.cmd` (`.ps1`): starts `build.yml` on the branch
  (workflow_dispatch) and waits, installs the debug APK with `adb install -r` (playlist kept; when the test app is missing
  or signed differently it calls `weak1-autotest.ps1 -Quick` to add the playlist), cold start + `-HomeSeconds` wait, opens
  the hub with the new test-build extra `autotest_sport` (`AutoTest.keyTestExtras` -> `AppNav.testSportSignal` -> App
  effect in `MainActivity.kt`, same as choosing the menu entry), reads `SportPerf` from logcat until `shown`, then two warm
  openings; writes `t322-sport-perf-<date>-<HHmm>/SUMMARY-sport.txt`; `-Push` copies it to `docs/quality/` and pushes.
  Checks: PowerShell 7.4 parse 0 errors, dry run with stand-in adb and gh (summary rows correct, padded logcat tag handled);
  `AutoLogLogicTest` 20/20. Not run on Windows or the stick.

## Result of step 0 on the stick (17 Dec 2026, AFTKM, Android 11, CI run 50073021469)

Files: `docs/quality/t322-sport-perf-20261217-1656/` (complete) and `docs/quality/t322-sport-perf-20261217-1559/` (cold
opening cut off by the old 20 s reading). 21 leagues, 48 games today.

| Opening | first model ("shown", empty) | all leagues | Overview with all 48 games | longest build | of it channel matching | guide scan |
|---|---|---|---|---|---|---|
| cold | 491 ms | 3.7 s | **25.4 s** | 17.3 s | 17.2 s | 11.8 s |
| warm 1 | 288 ms | 1.3 s | 0.4 s | 84 ms | 18 ms | 8.1 s |
| warm 2 | 227 ms | 1.1 s | 0.3 s | 116 ms | 30 ms | 7.7 s |

What the lines show:

- **"shown" is misleading**: it is the first model, built from 0 games. The real wait is the first build with all games
  ("full" column of the script since this update).
- **The sports channel filter is not the cause here**: `sportCh=true` at the feed start of every opening (the Home
  prewarm had finished, the hub opened 60 s after the start). C2 and C5 do not apply to this run; they only matter when
  the hub opens soon after the app start (not measured).
- **The network is not the cause**: all 21 leagues answer within 3.7 s cold, 1.1 to 1.3 s warm (C4 small).
- **The cost is the per-game channel name matching on the first pass after the app start** (`SportData.channelsFor`:
  every game scans every sports channel, `SportMatchLogic.matches` per channel). Cold: build#2 1 game 6.9 s, build#3
  4 games 7.7 s, build#4 12 games 8.5 s, build#5 38 games 17.2 s. Warm it is under 30 ms, because `chanCache` keeps the
  result per game and list. Rough cost cold: about 0.5 s per game while other work runs (**unverified** split between
  text folding of each channel name on first use, `matchNorm`, and the per-channel key checks).
- **C3 confirmed**: builds #2, #3 and #4 started within 0.6 s of each other and ran at the same time, each matching the
  same games (nothing shares a running match); build #5 then ran alone.
- **C6 is larger than thought**: the TV guide sports scan (`SportLogic.collect`, about 33,600 shows) runs **at every
  opening of the hub**, 11.8 s cold and 7.7 to 8.1 s warm, on the same CPU. Its end calls `SportWatch.setSlots`, which
  raises `version` and so drops every stored `resolve` result (`hitSig` includes `version`); the rows then resolve again
  (cheap only because `chanCache` still holds the name matches).
- The 15 s builds of warm 1 in the 15:59 run started at +0.4 s while the cut-off cold builds of that run had most likely
  not finished; consistent with the lines, **not proven**.

## Revised plan (replaces the order of steps 1 to 5)

### Step A – word index for the channel name match (largest gain, no UI code)
- Build once per sports channel list (same signature as today) an index: folded word -> positions of the sports channels
  whose folded name contains that word. `channelsFor(g)` takes as candidates the channels that contain the first word of
  any home-team key (a key can only match as whole words, so a channel without that word can never match), runs the
  **unchanged** `matches` on the candidates only, and returns them in the old order (sorted by position).
- Same result by construction; a JVM test compares it with the full scan on a generated list (aliases, accents, short
  names, field sports). Pure logic in a new `SportChannelIndexLogic.kt`; `SportData.kt` uses it.
- Expected: per game from hundreds of ms to a few ms; the cold Overview limited by the slowest league (about 4 s) and
  the one-time folding of the names. Files: `SportData.kt`, new logic file, test. Does not touch the Overview UI, so it
  can go in while T-321d is open.

### Step B – TV guide scan once, not at every opening (C6)
- Keep the result of `SportLogic.collect` in `SportWatch`, keyed by the live list and the guide (`Xmltv.channelCount`
  and the guide's own version, **to check**), and reuse it when the hub opens again; rescan after 30 minutes as today.
- `setSlots` raises `version` only when the slots really changed, so stored channel hits survive a reopening.
- Files: `SportWatch.kt`, the `LaunchedEffect` in `SportHub.kt` (a few lines, outside the Overview composables).

### Step C – one overview build at a time (C3) – after T-321d
- Conflate the league answers (at most one build every ~400 ms) and stop a stale build (`ensureActive()` between
  sections). Files: `SportHub.kt` (`HubOverview`, feed). Waits for T-321d.

### Step D – Overview first, channel hints second (old step 1) – only if A is not enough
- After step A a new measurement decides; the visible change (featured game may switch) is then probably not needed.

### Dropped or postponed (from the measurement)
- Old step 2 (filter earlier) and 4 (faster filter): not the cause in this run; postponed until a run opens the hub
  right after the start (`-HomeSeconds 5`).
- Old step 5 (games on disk): the network is fast enough (D3 answered by the data: not needed now).

### Measurement changes in this update
- `t322-sport-perf.ps1`: an opening is read until `all-leagues` is there and no new line came for `-AfterSeconds`
  (max `-HubSeconds` 180), so late cold builds are no longer cut off. New summary columns: `full` (end of the first build
  with the most games), `games`, `guide` (scan ms). Parsed with PowerShell 7.4 (0 errors), dry run with stand-in adb.

## Decisions needed (revised)

- E1: Step A now (recommended, no UI code, parallel to T-321d)?
- E2: Step B now as well (small change in `SportHub.kt` outside the Overview; recommended) or after T-321d?
- E3: Step C after T-321d, step D only after a new measurement (recommended).

## Decisions recorded (maintainer, 17 Dec 2026, second round)

- E1 and E2: steps A and B approved and built now. E3: C after T-321d, D only after a new measurement.

## Steps A and B – result in code

- **A:** new `SportChannelIndexLogic.kt` (`SportChannelIndex`: names folded once with `SportMatchLogic.norm`, word ->
  ascending positions; `matching(home, away)` = positions that hold a first word of a home key and of an away key, then the
  unchanged `SportMatchLogic.both`). `SportData.prepareIndex` builds it once per sports channel list (identity and size, one
  list at a time; the only caller of `channelsFor` passes the sports channels); `SportWatch.filterSport` builds it in the
  background right after the filter. `channelsFor` uses it; on the UI thread it never builds it and falls back to the old
  full scan. The `matchNorm` cache is no longer filled by channel names (it held up to 60,000 texts together with the guide
  texts and was cleared when full; **unverified** whether that cost time before).
- **B:** `GuideScanLogic` (pure: scan signature = live list identity and size, `Xmltv.channelCount`, `Xmltv.logoVersion`
  as the guide load counter, raised by every guide publish; reuse for 30 minutes). `SportWatch.guideScan` stores one scan;
  the hub's `LaunchedEffect` asks it every minute (new scan only when the signature changed or 30 minutes passed, as
  before while the hub stayed open). `setSlots` returns early when the list is unchanged, so `version` and every stored
  `resolve` result survive a reopening.
- Behaviour: same channels and order (JVM-proven for the name match); guide changes are picked up by a new guide load or
  after 30 minutes, as before while the hub was open (before, leaving and reopening the hub also rescanned).
- Memory: the index holds the folded names of the sports channels only (no `Item`); the stored scan holds the slots
  (references to existing guide entries and to the channels with sports shows) between openings.
- Checks: `SportChannelIndexLogicTest` 6/6, `SportWatchLogicTest` 10/10, with `SportMatchLogicTest`, `SportPerfLogicTest`,
  `SportFilterLogicTest` 94/94 (kotlinc 2.0.21, JUnit 4.13.2); behaviour-check, ui-check, focus-check, english-check,
  protected-check clean. Not run: Gradle, device.
- Register B-376, TESTING T196, CHANGELOG.
- Next measurement: `t322-sport-perf.cmd -Push`; expected `full` cold well below 25 s, no `guide-slots` in warm openings.

## Result of steps A and B on the stick (17 Dec 2026, CI run 50109520032, `docs/quality/t322-sport-perf-20261217-1806/`)

| Opening | Overview complete ("full") | before A/B | longest channel match | before A/B | guide scan |
|---|---|---|---|---|---|
| cold | 3.0 s | 25.4 s | 0.9 s | 17.2 s | 10.4 s (once) |
| warm 1 | 4.0 s | 0.4 s | 18.4 s | 18 ms | reused |
| warm 2 | 0.3 s | 0.3 s | 3 ms | 30 ms | reused |

- A works: index of 23,377 sports channels, 6,074 words, built once in 5.7 s in the background (before the hub opened).
- B works: no `guide-slots` line in the warm openings.
- **Why warm 1 is slow (read from the lines and the code, not proven on the device):** the cold Overview builds all ran
  **before** the guide scan was done (+10.4 s), so their `resolve` had no guide shows to compare: they were cheap. When the
  scan was set (`setSlots`, `version` + 1) every stored hit became stale, and the next builds (league refresh after about
  30 s, then warm 1) ran the **guide part of `resolve`** for every game: each show in the ±3 h window plus the running
  ones (thousands of the 34,280 shows) through `SportWatch.showMatches` -> `SportData.matchesAt`: the text "title + desc" is
  folded once per text (`matchNorm`), and `SportMatchLogic.has` builds two new strings (`" $text "`, `" $key "`) for every
  key of both teams, for every show, for every game: with long descriptions that is several hundred MB of short-lived
  strings for 36 games on a 2 GB stick, which fits 13 to 18 s with GC. The same cost existed before A/B; it was hidden
  inside the 17 s and behind the old rescan at every opening.
- build#3 of warm 1 finished at +4.0 s after running 18.4 s, so it started 14 s **before** warm 1 opened: a build of the
  cold opening (league refresh) that kept running after the hub was left, because `buildOverview` has no cancellation point.
  Confirmed by the timing; which refresh started it is not in the lines.

## Proposed next steps (awaiting approval)

### Step E – guide text match without garbage (the warm 1 cost)
- `SportMatchLogic.has`: the same whole-word test without building strings (search `key` in `text`, accept a hit only
  with a space or the text edge on both sides). Same result; JVM test against the old form on many generated texts.
- Fold each show's "title + desc" once in the background when the scan is made (`SportWatch.guideScan`), stored with the
  scan, so `resolve` never folds guide text while the Overview builds. `matchesAt` gets an overload that takes the folded
  text. Same rule, same hits.
- Files: `SportMatchLogic.kt`, `SportData.kt`, `SportWatch.kt`, tests. No Overview UI code.

### Step C (narrowed) – stop builds of a closed or replaced Overview
- `buildOverview` checks for cancellation between games (`ensureActive` of the producing coroutine), so leaving the hub
  or a newer build stops the old one. Two lines in `HubOverview`/`buildOverview` (overlap with T-321d is small; can wait).

### CI debug signing key (maintainer finding)
- `build.yml` builds without a fixed debug key, so every CI run signs with a new one and the device script must uninstall
  the test app and add the playlist again (about 10 minutes). Fix: a fixed debug keystore from a GitHub secret in
  `build.yml`. CI workflow and signing change: needs approval (CLAUDE.md sections 6 and 12); key files are never committed.

## Steps E and C – result in code (approved 17 Dec 2026)

- **E:** `SportMatchLogic.has` finds the key with `indexOf` and checks a space or the text edge on both sides (proven equal to
  the old `(" $text ").contains(" $key ")` on fixed and 20,000 generated cases). `SportLogic.Slot.folded()` keeps
  `SportMatchLogic.norm(title + " " + desc)` once per show (copied by `current` when only the live flag changes);
  `SportWatch.guideScan` folds every show in the background right after the scan (`guide-slots ... fold=<ms>`).
  `resolve` uses `slotMatches` (team match on the folded text through the new `SportData.matchesFolded`, race, golf and
  fight patterns on the raw text as before). Other callers of `showMatches` (archive) are unchanged and profit from `has`.
- **C (narrowed):** `buildOverview` takes `alive`, called before each game's channel check; `HubOverview` passes
  `job.ensureActive()` of its `produceState` coroutine and logs `build-stopped` in test builds. Two small spots in
  `SportHub.kt` (signature and the `produceState` block): the only overlap with T-321d.
- Register: B-377 new; markers of B-040 (`slotMatches`) and of the Overview entry (`buildOverview` signature) updated,
  same behaviour. TESTING T197, CHANGELOG.
- Checks: 96/96 pure sport tests, `SportSlotsTest` 4/4 (kotlinc 2.0.21, JUnit 4.13.2, `Item` stub); behaviour-check,
  ui-check, focus-check, english-check, protected-check clean. Not run: Gradle, device.

## Result of E, C and T-323 build on the stick (17 Dec 2026, CI run 50117674480, `docs/quality/t322-sport-perf-20261217-1900/`)

Playlist with English only this time (fewer channels; 16,685 guide shows instead of about 34,000): channel times are not
directly comparable with the runs before.

| Opening | Overview complete | longest channel match | stopped builds |
|---|---|---|---|
| cold | 3.9 s | 0.7 s | 2 |
| warm 1 | 12.5 s | 11.5 s | 2 |
| warm 2 | 0.3 s | 2 ms | 1 |

- C works: stale builds stop (`build-stopped`), no build of an earlier opening runs on.
- **Why warm 1 is slow (lines plus code, not proven):** the same pattern as in the 18:06 run, now without the leftover
  build. The cold builds all end before the guide scan (`guide-slots` +10.4 s), so they compare no guide shows. When the scan
  is set, `version` rises and every stored hit is stale. The first build after that (warm 1, build#2, started at +0.9 s)
  is the **first one that runs the guide part of `resolve` for all 36 games**: 11.5 s, about 0.3 s per game. Warm 2 reuses
  those hits (2 ms). So it is not the reopening as such but the first full match after the guide arrived; it would hit
  the cold opening as well if the hub stayed open past the scan.
- After E the per-game cost is the work itself: every show in the ±3 h window plus all running shows (a few thousand) is
  checked with every team key (`indexOf` over the folded title and description); per show also `kindOf` (linear search
  of the league list) and the key lookup (`matchKeysOf`, string concatenation). Not split further without a profiler.
- Folding the show texts costs 5.2 s of the 10.4 s scan (background).

## Proposed step F – word index for the guide shows (same idea as A)

- When the scan is made (background), build a word index over the folded show texts (`SportChannelIndex` already does
  this for names; the same class over `Slot.folded()`).
- In `resolve`, for team sports: candidates are only the shows in the time window that hold the first word of some key
  (home or away, normal or strong keys: `both` needs a home key, the same-start rule needs a strong key of either team).
  The unchanged rule then runs on those. Race, golf and fight games keep the full window (their patterns read the raw text).
- Same hits by the same argument as A, proven by a JVM test against the full window.
- Also: `kindOf` and `matchKeysOf` once per game instead of once per show.
- Expected: the first full match after the guide arrives drops from about 0.3 s to a few ms per game.

## Step F – result in code (approved 17 Dec 2026)

- `GuideWordIndex<T>` (pure, in `SportChannelIndexLogic.kt`): `SportChannelIndex.ofFolded` over the folded show texts of
  one scan plus an identity map show -> position; `gate(keys)` lets a show through when its text holds the first word of one
  of the keys, and always for a show that is not in this scan.
- `SportWatch.guideScan` builds it right after folding (`guide-slots ... index=<ms>`), replaced together with the scan.
- `resolve`: `kind` and `SportData.gameKeys(g)` once per game; for team games the gate (all four key lists: `both` needs a
  home key, the same-start rule a strong key of either team); race, golf and fight games keep the full window.
  `slotMatches(kind, keys, …)` with `SportData.matchesKeys` (same rule as `matchesFolded`).
- Register: B-377 extended (two markers, step F text); markers of B-040 and B-376 updated (same behaviour). TESTING T199,
  CHANGELOG.
- Checks: 116/116 pure sport tests, `SportSlotsTest` 4/4 (kotlinc 2.0.21, JUnit 4.13.2); behaviour-check, ui-check,
  focus-check, english-check, protected-check clean. Not run: Gradle, device.
