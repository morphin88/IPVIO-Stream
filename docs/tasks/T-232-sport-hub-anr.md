# T-232 – Sports Hub ANR with a very large playlist

Goal: no "App not responding" when the Sports Hub matches games with channels on a playlist of 220,345 items
(56,590 live channels). Same channels, same order, same hits as before. Branch `claude/t-232-sport-anr` from `dev`.

## Evidence (maintainer, device, test build, 12 Dec 2026)

- Playlist start: 220,345 items (56,590 live, 123,893 movies, 39,862 series), read in 15.4 s. Heap about 275 of 299 MB,
  many GC pauses over 1 s, CPU about 159 %.
- ANR 15:46:56 "Input dispatching timed out … Waited 5000ms for KeyEvent": main thread in `SportWatch.sportChannels()`.
- ANR 15:51:42: main thread running (state R) while drawing the home page, `LiveRecentRow` -> `ChannelNowCard`.
- The ANR trace files and logcat are not in the repository.

## Root cause (confirmed in code)

- `SportWatch.sportChannels()` (`SportWatch.kt`, before this change line ~100) ran
  `live.filter { SportLogic.isSportChannel(it) }` (two regular expressions per channel, `SportLogic.kt` line 26) **inside
  `synchronized(this)`**. The result was cached per live list, so the cost is the first call after a list change.
- That first call happened on the UI thread from composition: `HubCtx.chans()` (`SportHub.kt` line 85) for every game row
  (`groupedGames`, line ~388; Live tab, Schedule, league pages, Match Center) and `WatchPage`, through
  `SportWatch.resolve()`. It also happened inside a key event: `MainActivity.dispatchKeyEvent` calls
  `SportAlerts.jumpTarget()` -> `SportWatch.channels()` when OK is pressed while an alert shows, and `SportAlertHost`
  calls it in composition.
- The only background warm-up, `SportWatch.prewarm()` (`HomeScreen.kt` line ~406), runs 2.5 s after the home screen and
  only after the genre split and the quality bundling of all channels. While it ran, it held the same lock, so a UI thread
  call **waited** for the whole filter (blocked main thread). If it had not run yet, the UI thread did the filter itself.
  With 56,590 channels and GC pauses over 1 s either way can pass 5 s.
- Per game, `resolve()` is cached per (list, guide `version`, assigned channel); after the hub's once-a-minute `version`
  change it runs again, but then the sports channel list is already cached: the expensive part is only the first filter.
- `ChannelNowCard` (`HomeParts.kt` line 463): no heavy work found in code. `Epg.now()` switches to `Dispatchers.Default`,
  `LiveStills.init()` lists its folder on an IO scope. The second ANR is most likely the same memory pressure (GC pauses
  over 1 s while the main thread draws), not a separate bug; **unverified** without the trace. Not changed.

## Changes

| File | Change | Why |
|---|---|---|
| `SportWatchLogic.kt` (new) | `SigOnce<T>`: one result per input signature, a claim so only one job runs per list, no lock held while computing | pure logic, JVM-testable |
| `SportWatch.kt` | `sportChannels()` never filters on the UI thread: it returns the cached list, or starts one background job (`Dispatchers.Default`) and returns null. Other threads (phone remote, hub overview model) filter themselves without a lock. `prewarm()` uses the same claim, so the UI never waits for it. New state `sportReady` is raised on the UI thread when a list is ready. `resolve()`: when the list is not ready it returns the hub's TV-guide and hand-assigned hits without channel-name hits, **does not cache** that result, and reads `sportReady`, so the screen computes the full result again when the list is ready. `readySportChannels()` for the channel picker. | takes the 56k filter off the UI thread and removes the lock wait |
| `SportWatch.kt` (`ChannelPicker`) | uses the background list when ready (same filter, same order); filters itself only if it is not ready | the picker filtered all channels on the UI thread too |
| `SportAlerts.kt` | `remember` key of `canJump` includes `SportWatch.sportReady` | the alert recomputes its jump target when the list is ready |

Not changed: matching rules (`SportLogic`, `SportData.matchesAt`, `channelsFor`), channel order, cache keys of
`resolve()`, SharedPreferences, backup keys, player, manifest.

## Acceptance criteria

- No ANR when opening the Sports Hub, its tabs, a league page, Match Center or Watch live, or pressing OK on an alert,
  with the 220k playlist.
- After the background filter is done the game rows, "Watch live" buttons and the Watch live page show the same channels in
  the same order as before.

## Risks

- First seconds after a new list: a game whose only match is a channel name (event channels, "DAZN 3: Arsenal – Spurs")
  shows no channel until the filter is done; OK on such a game opens the Match Center or the Watch live page instead of
  playing; OK on an alert does not jump yet. Guide hits and hand-assigned channels are not affected.
- Stale result: none expected. Partial results are never cached; the cache key still includes the list identity and size.
- Two threads may filter the same list once each (background job and the phone remote or overview model): extra CPU, same result.
- Per-game name matching (`SportData.channelsFor`) still runs on the UI thread once per game and list; it scans only the
  sports channels (cached per game). Not measured on the 220k list.
- The memory pressure itself (275 of 299 MB) is not addressed; it is the likely cause of the home page ANR.

## Checks

- Ran: `SportWatchLogicTest` 7/7 (kotlin-compiler-embeddable 2.0.21, JUnit 4.13.2); syntax check of `SportWatch.kt`,
  `SportAlerts.kt`, `SportWatchLogic.kt` (0 syntax errors, only unresolved Android symbols); behaviour-check.
- Not run: Gradle build, Android Lint, device.

## Device test steps (maintainer)

1. Load the 220k playlist, wait for the home screen. Open the Sports Hub at once (within 10 s): tabs, Live, Schedule.
   Press Left/Right/Down quickly for 20 s: no ANR dialog, keys respond.
2. Wait 10 s: games with event channels show their channel marker; open "Watch live" on one: the channel list matches
   what the 30k list showed for the same game (same channels, same order, "Channel name matches" reasons).
3. Home page with the 220k list: scroll through "Recently watched · Live TV" and press keys for 20 s: note whether an ANR
   still happens (would point to memory, not this fix); send the trace if so.
4. Switch to the 30k list and back: the hub shows the right channels for each list (no channels of the other list).
5. With a goal or kick-off alert on screen, press OK: jumps to the channel (after the first seconds).
6. "Assign channel" on the Watch live page: the picker lists the sports channels as before.

Status: done, not device tested.
