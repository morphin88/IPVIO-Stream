# T-337 Sports Hub: background pool starvation, no final "no channel" text while searching, cut TV guide

- **Status:** A and B1 implemented, **not built here, not device tested**. C: analysis only, no change. Approved by the maintainer in chat on 18 Dec 2026 (one pull request into `dev`).
- **Dependencies:** T-336 (games before channels), T-322 (index, scan).

## Measurement that started it (maintainer, Fire TV stick AFTKM, debug CI APK of `4d18ecdd`, hub opened right after a cold start)

- First games after 3.1 s (was 15.9 s), 35 games after 5.7 s, the last 37 of 72 games only after 16.5 s, together with the channel match.
- Sports channel filter 7.9 s, channel name index 7.0 s (4.6 s before), one after the other. Channel icons after about 17 s.
- While the match runs the hero shows "No matching channel found" and "Coming up" rows show "No channel". It reads as final.
- Sports hits in the global search: 0 after 10 s (before: after 6 to 8 s).
- The stored TV guide was cut: 494 of 2,623 channels (2 MB instead of 20 MB, `cut=true`).

## A: background pool starvation (cause read from the code, **not proven on the device**)

`SportWatch.hitsShown` is called while composing (many rows and the hero, through `HubCtx.chansShown`). Each call without a stored result launched `resolve` on `sportScope` (`Dispatchers.Default`, 4 threads on the stick). Off the UI thread `resolve` waits in `sportOffMain` (`synchronized(sportLock)`, the sports channel filter) and then in `SportData.channelsFor` → `prepareIndex` (`synchronized(chanIndexLock)`). With the hero and a few rows on screen all Default threads were blocked, so the quick Overview builds of T-336, the guide scan and the search's sport part waited until filter and index were done.

### Change

- `SportWatch.hitsShown`: after the stored-result check, while `matchPending(live)` is true it launches **no** job, starts the filter once (`startFilter`: claim and launch, the same claim as `sportChannels` used) and returns null.
- `SportWatch.matchTick` (observable, raised on the UI thread) and `matchTried` (signature of the list whose index build ended): set at the end of `filterSport`, also when the index build failed (then `resolve` runs the full scan as before, so the rows never wait forever).
- `SportWatch.matchPending(live)` reads `matchTick`, so a composable that calls it is composed again when the match is settled, and the rows ask `hitsShown` again.
- `ChannelPendingLogic` (new, pure): `settled`, `showNone`.
- Not changed: matching rules, `resolve` results, `channelsFor`, the index, stored data, `HubOverview` and its `prepareChannelMatch`.

### Other off-main callers checked

| Caller | Thread before | Blocks? | Change |
|---|---|---|---|
| `SportHub.kt` `buildOverview` → `hub.chans` (full build) | Default | No: the full build starts only after `channelMatchReady` (T-336) | none |
| `SportHub.kt` `HubOverview` `prepareChannelMatch` | IO | Yes, on IO (elastic) | none |
| `SportHub.kt` `guideScan` | Default | No lock on the filter; CPU work | none |
| `SportTab.kt` `sportChannelsInBackground` | Default | **Yes** (filter lock, up to the whole filter) | `Dispatchers.IO` |
| `SportWatch.kt` `ChannelPicker` `sportChannelsInBackground` | Default | **Yes** | `Dispatchers.IO` |
| `SportArchive.kt` `hub.chans(g)` per game | Default | **Yes** (filter lock, then the index) | `Dispatchers.IO` |
| `HomeScreen.kt` `SportWatch.prewarm` (runs the whole filter inline) | Default | **Yes** | own `withContext(Dispatchers.IO)` after the genre and bundle work |
| `SportAlerts.jumpTarget` (in `remember`, UI thread) | Main | No: on the UI thread `resolve` leaves the channel names out and does not wait | none |
| `RemoteMore.kt` `swatch`, game list (`SportWatch.channels`) | phone-remote server thread | Yes, but not a Default thread | none |
| Global search, sport part | Not found: no `SportWatch`/`SportLogic` call in the search files (grep over `Search*`, `Global*`, `*Search*`). The 0 hits after 10 s are most likely the starved Default pool; **unverified** | | none |

## B1: no final-sounding text while the channel search runs (approved: no new text)

- `LocalMatchPending` (`SportHub.kt`): provided at the hub root (tab content and the pages above it) from `SportWatch.matchPending(live)`. Default `false`, so a screen outside the hub is unchanged.
- `SportUi.kt`: "No channel" in the Live row, the Schedule row and the Coming up row, the hero hint and `WatchLiveButton` ("No matching channel found") show only when `ChannelPendingLogic.showNone(count, pending)`. While pending, nothing shows in that place. After the match everything is as before.
- `SportWatch.kt` `WatchPage`: not changed; it already shows `HubLoading` while the hits are null, and "No matching channel found" only for a finished result.
- No new strings, no dictionary change.

## C: the cut TV guide (analysis, no code change)

Where it is cut (`Epg.kt`, object `Xmltv`):

1. **Network parse** (`parse`): every 5,000 programmes it asks `memGate().tight(0.70)`: after a forced garbage collection (at most every 5 s) the live heap is above 70% of `maxMemory`. Then `truncated = true` and the parse returns with what it has read. The same happens on an `OutOfMemoryError`.
2. **Stored copy read** (`EpgCacheLogic.read` with `stop = { g.tight(0.70) }`, every 2,000 shows): the read ends early, marked `stopped`. This is retried for about 15 minutes. A stopped read is never written to the file.
3. **What is stored:** after a cut network parse, `Xmltv` writes the cut guide with `truncated = true` and a fresh `savedAt`. `EpgCacheLogic.decide` looks only at the address key, the channel signature and the age (12 h, `MAX_AGE_MS`). A cut copy with a fitting signature is therefore `ONLY_CACHE` for up to 12 h; the retry loop covers only `stopped` reads, not a stored copy that is itself cut.

So a 2 MB file with `cut=true` (instead of 20 MB) is most likely a **cut network parse that was then stored** (a stopped read is never written; inferred from the code, not proven). The trigger is memory, not CPU: the live heap was above 70% after a forced collection at one of the checks. On a cold start the Sports Hub builds, at the same time, the 56,000-channel filter, the word index and the guide scan with folded show texts, which raises the live heap. CPU starvation (A) can only move **when** the heap is checked (a later check can fall into the hub's peak, or after its end); it does not change the limit. Whether this run's cut came from the parse at the start or from the heap peak of the hub is **unknown** (the log line "Guide: ..." with the cause was not part of the report).

Why no fix here: the possible fix is "treat a stored copy with `truncated = true` as not fresh and load again in a quiet moment". That would repeat a 20 MB download and parse on every start of a device that is really short of memory and could cut again each time, so it needs a decision about when to retry (and the header read would have to expose the `truncated` flag, which is already in the file). No stored format change is needed, but the behaviour change is visible to users, so it needs approval. Suggested follow-up (not started): **T-338**, "reload a cut guide once after the Sports Hub work is done (Calm), at most once per start".

Open for the maintainer: the `Diag` lines of that run ("Guide: ..." and the memory note) would show which of the two paths cut the guide.

## Acceptance criteria (all **not measured**)

1. After a cold start, with the hub opened at once: all games within about 4 to 6 s (the last 37 games no longer wait for filter and index).
2. While the channel search runs: no "No matching channel found" and no "No channel" in the hub; they appear (when true) after the match.
3. Filter and index faster than 7.9 s and 7.0 s (the Default pool is free for the other work).
4. Sports hits in the global search faster than 10 s.
5. After the match: same channels and counts as before.

## Risks

- Rows keep an empty channel area until the match settles (about as long as the "Loading" state before). If the filter job itself throws, `sport.release` lets the next `hitsShown` call claim it again, but no recomposition is triggered by itself (same as before this change).
- `LocalMatchPending` is read in the Live row, the Schedule row, the Coming up row, the hero and `WatchLiveButton`; the Match Center, League and Team pages sit inside the provider.
- Moving four callers to `Dispatchers.IO` adds blocked IO threads (elastic pool) instead of Default threads.

## Test results

- `ChannelPendingLogicTest` 4/4 (kotlinc 2.0.21, JUnit 4.13.2).
- Not run: Gradle, device. The Compose and `SportWatch` changes are compiled by CI only.
- Check scripts: see the pull request.

## Device test (maintainer)

B-384 steps. Then repeat the perf run (`perf-run.sh`) with the debug APK of the merge commit.

## Open (not part of this task)

- Home snapshot written only on the Home tab (`HomeScreen.kt` around l.908; first start after loading 35 s when the app lands on Sport): separate task.
- C follow-up (T-338, needs approval).
