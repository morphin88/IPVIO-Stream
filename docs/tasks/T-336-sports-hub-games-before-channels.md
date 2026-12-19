# T-336 Sports Hub: games at once after a cold start (follow-up of T-322)

- **Status:** implemented, **not built here, not device tested**. Approved by the maintainer on 18 Dec 2026 ("Alle drei umsetzen": points 1, 2 in variant 1b, and 3 of the analysis below).
- **Dependencies:** T-322 (steps A, B, C, E, F in `dev`). Old T-322 plan items covered here: step D (Overview first, channel hints second, variant 1b) and step 4 (group cache in the sports channel filter).

## Measurement that started it (maintainer, `dev`, 18 Dec 2026, debug CI build)

| Situation | First picture | Games visible (35) |
|---|---|---|
| Hub right after the app start | 1.2 s | 16.2 s |
| App running about 2 min, 1st opening | 0.9 s | 2.8 s |
| 2nd opening | 0.7 s | 1.6 s |
| 3rd opening | 0.6 s | 0.6 s |

Right after the start the hub showed "No games found today" for about 15 s although 35 games existed. Log: sports channel filter over 56,632 live channels 7.4 s, then the channel name index 5.7 s, then the Overview. The games themselves were loaded after 3.6 s.

## Cause (read from the code)

1. **Wrong message:** `HubOverviewBody` got the first model (built from 0 games, no featured game) together with the newer feed (games present, so `feed.loading` is false) and fell into the "No games found today" branch while the next build was waiting.
2. **The Overview waited for the channel match:** `buildOverview` calls `hub.chans` → `SportWatch.resolve` → `SportData.channelsFor`. Off the UI thread this waits for `sportOffMain` (filter) and then for `SportData.prepareIndex` (index lock).
3. **Filter cost:** `SportLogic.isSportChannel` ran the category regex on the group of every channel although groups repeat.

## Changes

| File | Change |
|---|---|
| `SportOverviewLogic.kt` (new, pure) | `waitingForBuild`, `keptTop` (variant 1b), `filterByGroup` |
| `SportHub.kt` | `HubOverviewModel.source`; `buildOverview(quick, keepTop)`; `HubOverview`: when the channel match is not ready, a quick build without channel checks is shown at once, then (IO thread) the filter and index are awaited and the full build follows, keeping the quick build's featured game; `HubOverviewBody` shows "Loading games" while `waitingForBuild` |
| `SportWatch.kt` | `filterSport` uses `SportLogic.sportChannels`; `channelMatchReady`, `prepareChannelMatch` |
| `SportData.kt` | `indexReady` (never builds) |
| `SportLogic.kt` | `sportChannels` (same result and order as `filter { isSportChannel(it) }`) |

Not changed: matching rules, `channelsFor`, the index, the guide scan, stored data, texts, protected areas.

## Acceptance criteria

1. After a cold start the Overview shows the games as soon as the feed has them (expected about 4 s instead of 16 s, **not measured**).
2. "No games found today" never shows while the feed has games.
3. After the channel match: same games, same channel hits as before; the featured game from the quick build stays while listed and not ended.
4. Same sports channels as before (JVM-proven).

## Visible change (approved)

- After a cold start "Live now" (only games with a channel) and the play icons appear a few seconds after the games.
- The featured game may be one without a channel on your list (it was chosen before the channel match could run); it stays for this opening of the hub.

## Risks

- The wait for the channel match blocks one IO thread per started build until the filter is done (as the Default threads did before; IO is elastic).
- Filter speed-up on the stick **not measured** (desktop JVM: 297 ms → 139 ms on 80,001 generated channels).

## Test results

- `SportOverviewLogicTest` 5/5 (kotlinc 2.0.21, JUnit 4.13.2).
- Equality of `SportLogic.sportChannels` and the old filter on 80,001 generated channels (scratch check with a stub `Item`): equal, 36,307 channels.
- `SportBackgroundTest`: new case written, runs in CI only.
- behaviour-check 1172 markers, 0 missing; ui-check 0 over baseline; protected-check clean; untranslated-check 0; focus-check 1 existing finding (`SettingsTabs.kt`, unchanged). english-check: only the existing German translation key "Lade Spiele …".
- Not run: Gradle, device. Register B-383 (new), markers of B-377 and B-351 updated (same behaviour). TESTING T202.

## Device test (maintainer)

B-383 steps 1 to 5. Best with `tools\device-test\t322-sport-perf.cmd -HomeSeconds 5` so the hub opens right after the start.

## Open (not part of this task)

- App start 6.5 s to the first picture: measure with the `bench` build first (the CI debug APK is debuggable and not optimized), then a trace or timing per step in `MainActivity.onCreate`.
- Index build 5.7 s and the late start of `SportWatch.prewarm` (2.5 s delay, behind `LiveGenre.split` and bundling): old T-322 step 2, not approved yet.
- Optional: sports channels and index stored under `cacheDir` (new cache file, needs approval).
