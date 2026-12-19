# T-279 – "Watch live" and game rows: channel matching once, in the background (ANR 02, 04, 06)

## Goal

ANR 02, 06 and 04 (Main app) show `SportData.matchKeysOf` / `SportLogic.isSportChannel` under `SportWatch.resolve`. `WatchPage` called `SportWatch.resolve(g, hub.live)` directly in the composable, so every recomposition compared the game with the guide shows and, once the sports channels were ready, with every sports channel's name. The game rows (`MatchRow`), the featured panel and the Match Center page did the same through `HubCtx.chans`.

## Changes

- `SportWatch.kt`: `hitsShown(g, live)` returns the stored hits when they belong to this list, guide version and hand-picked channel; otherwise null, and `resolve` runs once in the background (one job per game and signature), `hitsReady` makes the screen read again. `WatchPage` uses it; while null the hub's existing loading text (`HubLoading`) shows instead of "No matching channel found", and the "Watch live" button appears with the hits. The sports channel filter off the UI thread runs one pass at a time (`sportOffMain`, lock never taken by the UI thread), so many rows resolving at once do not each filter every channel.
- `SportHub.kt`: `HubCtx.chansShown(g)` for composing; `chans(g)` stays for OK actions and the overview job (already in the background). Featured panel and game rows use `chansShown`.
- `SportLeague.kt`, `SportMatch.kt`: game rows, upcoming rows and the Match Center page use `chansShown`.
- Thread safety checked: `SportData.matchKeys` and `matchNorm` are `ConcurrentHashMap` (a parallel `getOrPut` may compute a key twice, the value is the same); `chanCache` and `SportWatch.cache` are used under `synchronized`; the guide index (`byStart`, `starts`, `running`) is `@Volatile` and replaced as a whole.

## Not changed

The matching rules (guide window ±3 h, team names, hand-picked channel first), `SportFix` storage, `SportAlerts.jumpTarget` (still resolves in `remember`, keyed by the guide version; T-232 already returns early while the sports channels are filtered), the phone remote (not on the UI thread).

## Acceptance criteria

1. No `resolve` call while composing `WatchPage`, the game rows, the featured panel or the Match Center page.
2. One background resolve per game and signature (list, guide version, hand-picked channel); the result is reused from the cache.
3. Pressing OK on a game or "Watch live" works as before (synchronous `chans`, normally a cache hit).

## Risks

- A row's play icon and the Match Center's "Channels (n)" may appear a moment after the row.
- Not covered by a JVM test: `SportWatch` needs Android (`Looper`, `Handler`, Compose state). CI compiles it; the logic it calls (cache by signature) is unchanged.

## Documentation

B-286 (marker, step), `docs/TESTING.md` T109, CHANGELOG, WORK_STATE.

## Test results

- No new JVM test (see Risks). `SportBackgroundTest`, `SportWatchLogicTest` still pass (kotlinc 2.0.21, JUnit 4.13.2).
- CI and checks: see WORK_STATE. Device: not tested.

## Status

Done in code, not device tested.
