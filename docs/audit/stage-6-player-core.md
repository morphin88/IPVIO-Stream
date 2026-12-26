# Stage 6: Player core and streams

- Commit read: `498b127` (app code as in `dev` at `20dc1bcd`).
- Files: all 43 files of `stage-files.py 6` (364 KB) were read completely. Files not read: none.
- Also read where a caller or a rule sits there: `HostFailover`, `BackgroundReleaseLogic`, `Mem`, `LiveRecoverLogic`, `MediaProbe`,
  `LiveBundle`, `StreamAccessLogic`, and parts of `Recorder`, `LivePreview`, `StalkerApi`, `Store` and `MainActivity`. Media3 behaviour was
  checked in the 1.11.1 source jars.
- Read only: no build, no test run, nothing tried on a device or with a provider. "Proven" below means proven in the code.
- Paths are relative to `app/src/main/java/com/ipvio/stream/`. "Limit?" says whether the fix fits a contained fix of the audit.
- Texts on screen are quoted from the English column.

## Findings

| ID | File:line | Category | Severity (critical/high/medium/low) | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S6-01 | DualView.kt:50-121; MultiView.kt:91; PlayerScreen.kt:1482, 1030-1034 | Not released, sound | high | The multi view and the second picture do not react to the background. After the Home key up to four players go on loading, and the tile with sound goes on playing. | Lifecycle observer in `SecondStream`: `stop()` on ON_STOP, `retryTick++` on ON_START. About 10 lines, one file. | Low. The tiles connect again on return. | No |
| S6-02 | PlayerScreen.kt:1083-1097 against 804, 863, 879, 894, 944, 1041, 1068; LiveTimeshift.kt:248-256; LiveTap.kt:126 | Retry, #504 | high | Stalker portals: every automatic reconnect reuses the address fetched when the channel was opened. The code itself calls that address valid only briefly. Only "Try again" fetches a new one. | One reconnect helper that resolves a `stalker://` address again before it opens the stream, without resetting `retries`. About 15 lines in `PlayerScreen.kt`. | Medium. One portal request more per try; after the answer `cur.url` must still be the same. | No |
| S6-03 | PlayerScreen.kt:881-903; PlayerLogic.kt:207-211; PlayerTuningLogic.kt:54-58; LiveRecoverLogic.kt:16, 25-30 | Retry, endless loading, #504 | high | A live channel that answers HTTP 5xx shows only the loading circle for about 48 s and offers the "Try again" buttons after about 21 minutes and about 350 requests. With "Rewind live TV" on, the buttons never come. | When the stream was never ready, set `msg` and `stuck` after the second or third round and keep retrying. 2 to 4 lines plus a rule in `LiveRecoverLogic`. | Low. The buttons come earlier; retries stay as they are. | Repairs an endless loading state; T-489 left the retry numbers unchanged on purpose, so do not lower them |
| S6-04 | PlayerScreen.kt:1021-1025; LiveTimeshift.kt:202-207; LiveTap.kt:114-170 | Not released, disk, network | high | With "Rewind live TV" on (default off), the live buffer goes on downloading and writing to the flash memory in the background. T-157 stops only the player. | Call `LiveTimeshift.stop()` in `releaseRun`; on return start the buffer again instead of `reconnect`. About 5 to 8 lines. A recording keeps its own reference. | Medium. What ran before Home can no longer be rewound. | Yes: this part of the rewind function changes, so it needs a decision (for example release after some minutes) |
| S6-05 | LiveTimeshift.kt:240 | Crash | high | Rewind or fast-forward shortly after a zap closes the app: `coerceIn` gets an upper bound below the lower one. Only with a live buffer (rewind on, or a recording). | Upper bound `maxOf(oldest, now - 1500)`, moved to `TapLogic` with a test. 1 to 3 lines. | Very low. | No |
| S6-06 | LiveTimeshift.kt:254; PlayerScreen.kt:804 | Retry | medium | The live watchdog reconnects nothing when the stream never became ready. "Connection stalled – retrying (n)" counts up, but no new request goes out (paragraph below). | `player.stop()` first when the state is BUFFERING, as T-235 does for movies. 1 to 2 lines. | Low. | No |
| S6-07 | PlayerScreen.kt:934-945, 746-758 | Retry, dead end | medium | After 30 ends in a row live gives up without saying so: `onEnded()` does nothing for live. "Stream ended – reconnecting …" stays on screen, with no reconnect and no buttons. Input: a channel whose server plays a short "offline" clip and closes. Missed by T-489. | In the last branch, for live: set the stalled text of T-489 and `stuck = true`. 2 lines. | Low. | No |
| S6-08 | DualView.kt:80-86 | Retry | medium | The second picture handles neither an end nor a later hiccup. When the server ends the stream (the main player calls that common with IPTV), the last picture stands still without a message. `retries` is never reset after READY, so the second fault of a long evening ends in "Extra picture can’t be played". | On STATE_ENDED count up `retryTick` within a limit; reset `retries` after a minute of clean playback (`LiveRecoverLogic.nextEnds`). About 5 lines. | Low. The limit must stay, or a one-connection account loops. | No |
| S6-09 | LiveTap.kt:142; LiveTimeshift.kt:253; PlayerScreen.kt:1778 | Retry, recording | medium | The buffer treats the first 401 or 403 as final. The player waits up to 28 s because providers free the old connection late (B-396). So on a one-connection account a zap can lose the buffer without a word, and a recording started while the direct connection is still open can end right after "Recording started". Provider behaviour **unverified**. | Use `LiveRecoverLogic.limitRetry` and `limitDelayMs` in `run()`. About 8 lines. | Low. A wrong login is reported up to 28 s later. | No |
| S6-10 | LiveRecoverLogic.kt:40-41; PlayerScreen.kt:881-882 | Retry, #478 | medium, **unverified** | A movie, an episode or a catch-up show ends at the first 401 or 403 with "Access denied", also when it was opened right after a live channel or the Home preview and the provider still counts the old connection. Live waits in that case. T-508 repeats once, at once, which does not help here. | Allow 1 or 2 tries with 3 and 5 s for the provider's own host. 2 lines and tests. | Low. A real refusal is reported 8 s later. | No |
| S6-11 | PlayerScreen.kt:863, 879, 894, 944 | Retry | low | Delayed retries check only `cur.url`. If the network callback (1064-1070) has already reconnected, or the viewer zaps away and back within 12 s, the old retry starts a stream that already plays again. PR #377 has this idea (`playerError === e`, state still ENDED). | Take the two conditions of PR #377 over. 4 short conditions. | Low. | No |
| S6-12 | PlayerScreen.kt:1095, 1113 | Zapping time | low | The loaded address has no header suffix, `playUrl` still has it. Channels with playlist headers (T-379a) taken from the Home preview, and such episodes, are opened a second time. | Compare with `StreamHeaderLogic.clean(playUrl)`. 1 line. | Low. | No |
| S6-13 | PlayerScreen.kt:1149-1160 | Playback | low | `hasNext` in `LaunchedEffect(Unit)` is the value of the first composition. Started on the second-last episode, the last one ends up to 0.7 s early; started on the last one, the time trigger never works after going back. | Read it through `rememberUpdatedState`. 1 to 2 lines. | Very low. | No |
| S6-14 | LiveTap.kt:146 | Retry | low | `backoff` is reset by every answer with status 200. A server that answers 200 and closes at once, or a full disk (write error), causes a new connection about every second, without limit. | Reset only after some data was written. 1 to 2 lines. | Very low. | No |
| S6-15 | PlayerScreen.kt:520-537 | Decoder | low | `audioFallbacks` counts to 3 for the whole player screen and is never reset, also not on a zap. After three sound track changes the next broken track ends the title. PR #377 resets it. | `audioFallbacks = 0` in the effect at 1083. 1 line. | Very low: the fallback itself does not restart that effect, so no loop. | No |
| S6-16 | PlayerScreen.kt:408, 930; Playback.kt:154-160 | Quality | low | A 4K movie that stutters because the line is slow counts for the learned device limit; after two times the automatic quality stays at Full HD. The settings show it and offer a reset. PR #377 counts only video decoder errors. | Take `learnVideoLimit` from PR #377, or do not count while `bufferLearned` has just gone up. About 5 lines. | Medium: boxes that are really too slow for 4K then learn nothing from stutter. | Yes: changes a rule on purpose, needs a decision |
| S6-17 | PlayerLogic.kt:182-184 | Message | low | Error 4004 (format exceeds the device) has no text and ends in "Playback not possible.", although `PlayerScreen.kt:851` treats it as a decoder error. PR #377 has the line. | Add 4004 to the decoder case ("This device cannot play this video format."). 2 lines and a test. | Very low, existing text. | No |
| S6-18 | PlayerScreen.kt:945, 746-758 | Dead end | low, **unverified** | A movie that ends before it was ever ready counts as watched to the end: the next episode starts or the page closes without a message. PR #377 shows an error instead. No provider answer that causes it is known here. | `prematureEnd` from PR #377. About 6 lines. | Low. | No |
| S6-19 | PlayerScreen.kt:686 | Zapping time | low | `playEpisode` opens a `stalker://` item address before the effect at 1097 has resolved it: a load that must fail first. | Skip `openStream` there for `StalkerLogic.isItem`. 1 line. | Low. | No |

Number of findings: critical 0, high 5, medium 5, low 9.

## Paragraphs on the high findings

### S6-01 Multi view and second picture play on after the Home key

- **Input:** Live TV, open the multi view (or a second picture in the player), press Home.
- **Path:** `MultiViewScreen` (opened in LiveTab.kt:171) shows two or four `SecondStream` tiles (MultiView.kt:91). Each one builds an own
  ExoPlayer (DualView.kt:58-90) and releases it only in `onDispose` (DualView.kt:93). `DualView.kt` and `MultiView.kt` contain no lifecycle
  observer. Home stops the activity but does not dispose the composition, so `playWhenReady` stays true. The tile with sound keeps volume 1
  (DualView.kt:117).
- **Why nothing else catches it:** the observer in PlayerScreen.kt:1026-1056 pauses and releases only the main `player`. `MainActivity.onStop`
  (289-299) releases only a kept player. The Home signal is raised in `onRestart` (308-311), so it acts on return, not on leaving.
- **Effect:** sound on the launcher, two to four provider connections and decoders in use until the system freezes or ends the process.
  On one-connection accounts another device is locked out. How long a given box lets it run is **unverified**.
- **Size:** about 10 lines in `SecondStream`, which covers both places. The restart belongs into the observer: a stopped activity does not
  recompose, so an effect alone would not stop anything.

### S6-02 A Stalker stream never gets a new address on reconnect

- **Input:** a live channel, movie or episode of a Stalker portal; the stream breaks, stalls, ends, or the app returns from the background.
- **Path:** `StalkerApi.resolve` is called only in `LaunchedEffect(cur.url, openTick)` (PlayerScreen.kt:1083-1097). The error retries (863, 879,
  894), the server end (944), the watchdog (804), the return from the background (1041) and the network callback (1068) call
  `LiveTimeshift.reconnect` or `player.prepare()`. Both load the media item that is already set. `LiveTap.run` also repeats its first
  address (LiveTap.kt:126).
- **Why nothing else catches it:** `cur.url` stays the `stalker://` item address, so the effect does not run again. Only `tryAgain()`
  (PlayerScreen.kt:390-396) counts `openTick` up. The queued copy of T-267 and the preview handover leave portals out for this very reason.
- **Effect:** with an expired address up to 50 live retries (3 for movies) run against an address that cannot work any more. This fits #504
  (Stalker, HTTP 520). That a new address ends the 520 there is **unverified**.
- **Size:** about 15 lines in one file. `retries` must not be reset, otherwise the limit is gone.

### S6-03 HTTP 5xx on a live channel: long wait without a message or a way out

- **Input:** a live channel whose server answers 500 to 599 to every request (#504: HTTP 520).
- **Path:** `IptvRetryRules.isFinalStatus` covers only 4xx, so `IptvLoadErrorPolicy` repeats a 5xx six times inside Media3 with pauses of 0, 1,
  2, 3, 4 and 5 s. The app hears of it after 7 requests and about 15 s. `onPlayerError` then allows 50 rounds for live
  (PlayerTuningLogic.kt:54-58), and the first two are silent (`SILENT_TRIES`).
- **Numbers (calculated, with 0.5 s per round for the answers):** first error after 15.5 s, "Server error (520) – retrying (3)" after about
  48 s, `stuck = true` (903) only after round 51, about 21 minutes and 350 requests. The times in the log of #504 fit the first 15 s.
- **With the live buffer it never ends:** `LiveTap` repeats a 5xx itself without limit (LiveTap.kt:143, 160-161), the player only sees
  BUFFERING, and the live watchdog has no limit either (PlayerRecoveryLogic.kt:18-22).
- **Why nothing else catches it:** T-489 shows the buttons only when `stuck` is set, and left the retry numbers alone on purpose. Changing
  to another source is off for live by default.
- **Size:** 2 to 4 lines plus one pure rule with a test. The retries can go on behind the buttons, so a channel that recovers still starts.
  For the live buffer, let the watchdog set `stuck` after a few reconnects without any data, without stopping them.

### S6-04 The live buffer keeps downloading in the background

- **Input:** "Rewind live TV" on, a `.ts` live channel, press Home.
- **Path:** 8 s later `releaseRun` (PlayerScreen.kt:1021-1025) calls `player.stop()`. The buffer is held by `LiveTimeshift.tap` and released only in
  `LiveTimeshift.stop()`, which runs on a channel change and in the dispose block (1009). Home does neither: MainActivity.kt:649 leaves a
  running player screen as it is. The thread in `LiveTap.run` reads and writes on.
- **Effect:** the provider connection stays in use, and at 8 Mbit/s about 3.6 GB per hour are written to the flash memory. The space used stays
  limited by the ring (default 512 MB), the wear does not.
- **Why nothing else catches it:** T-157 was made for the decoder, and nothing in `MainActivity.onStop` knows the buffer.
- **Size:** 5 to 8 lines. Careful on return: after a release, `LiveTimeshift.reconnect` has no `tap` and would prepare the old `tap://`
  address, which then fails with "buffer ended". The resume branch (1041) has to start the buffer again.

### S6-05 Crash when rewinding right after a zap

- **Input:** "Rewind live TV" on; press rewind or fast-forward (key, button or double tap) in the first 1.5 s after the buffer started, or
  up to 1.5 s after the first data came in.
- **Path:** PlayerScreen.kt:1355, 1356, 1513, 1744 and 1755 call `LiveTimeshift.seekBy`. Line 240 does `coerceIn(t.oldestMs(), now - 1500)`. With an
  empty index `oldestMs()` is 0 and `now - 1500` is negative; after the first sample `oldestMs()` is the time of that sample. Kotlin throws
  `IllegalArgumentException` when the maximum is below the minimum.
- **Why nothing else catches it:** `LiveTimeshift.active` is true as soon as the buffer exists. The calls run in the key, click and touch
  handlers on the main thread without a `try`, so the app closes.
- **Size:** one line. The result then lies within 3 s of live, and the next line goes to the live picture, as intended. No existing test
  covers `seekBy`.

## Paragraph on S6-06 (Media3 behaviour)

For a stream without a buffer `reconnect` calls `seekToDefaultPosition()` and `prepare()`. `prepare()` returns at once unless the player is
IDLE (ExoPlayerImpl 588-592). A seek to the position where the player already stands is dropped while it is buffering
(ExoPlayerImplInternal 1768-1774), and a period that was never prepared is not loaded again (1892-1895). A silent server still ends with the read
timeout of 15 s and then takes the error path. A server that only trickles, or sends data without a playable track, does not.

## Comparison with PR #377 (decoder failures)

Open, base `dev`, has conflicts with `dev`. Its text and code were read as data.

- Bugs that are still in `dev` and are solved there: S6-11, S6-15, S6-16, S6-17, S6-18.
- Not in `dev`, but a feature and not a bug: the decoder hint with codec and size, track lines in the diagnostics, "first video frame" note.
- Small extra: it also compares the track formats themselves when a sound track has no ID. Without that, a file whose tracks have no ID
  finds no other track. Whether such files occur is **unverified**.

## Checked, no finding

- **Position ticks:** `pos`, `dur`, `buffered` and `behindSec` are read through lambdas, `derivedStateOf` or own small scopes; a tick does not recompose
  the player screen.
- **Release of the main player:** listeners, analytics listener, handler callbacks, network callback and the player are removed on dispose.
- **Threads:** no access to a player from another thread was found.
- **Zapping:** the search for other qualities of a channel starts 800 ms after a zap, on a background dispatcher, and uses a name cache. It goes over the
  whole channel list once per zap and is not cancelled in the middle; with the cache filled this is map lookups only.
- **Memory:** boxes of tier 0 and 1 have byte limits (14 and 28 MB). Tier 2 has none of its own, so the Media3 default applies (about 138 MB
  for a combined stream); the app has `largeHeap`. The live buffer lies on disk, its index in memory is small.
- **`MediaProbe`:** its header holder has no host, so a Cookie from the playlist is left out. That is the safe direction.
- **Small writes** (diagnostics, resume points, live quality): skipped when nothing changed.

## Other points, one line each

- `openStream` always sets `playWhenReady = true`, so a reconnect through the buffer can start a paused channel.
- T-508 repeats only a 403 and leaves Stalker portals out, so it does nothing for #504.
- `LiveTaps.open` deletes leftovers on the main thread once per app start: known (T-054).

## Suggested order for a fix session

1. S6-05, S6-07, S6-06 (a few lines each, pure rules with tests).
2. S6-01 and S6-08 together (`DualView.kt` only).
3. S6-02 and S6-03 together (both change the retry path in `PlayerScreen.kt`), then S6-11.
4. S6-09, S6-14 (`LiveTap.kt` only).
5. S6-04 and S6-16 need a decision first.
