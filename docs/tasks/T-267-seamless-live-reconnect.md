# T-267: Seamless live reconnect with a queued copy (P1)

- **Status:** implemented, not device tested (CI result: see the end of this file)
- **Depends on:** none (player series start).

## Goal
After the reference `queueLiveCopy` / `LiveReconnectDataSource`: once a live channel plays, queue a second copy of the same channel as the next media item. When the server ends the connection, ExoPlayer moves to the next item without dropping the buffer; then remove the old item and queue a new copy. Never for movies, episodes, catch-up or active timeshift (`LiveTimeshift.active`). The existing path (`STATE_ENDED` -> 800 ms -> `LiveTimeshift.reconnect`/`prepare`, `LiveRecoverLogic`, `switchSource`, T-222 same-URL check) stays as fallback. At most one extra connection per channel switch, so one-connection accounts keep working: the copy must open only when the old one ends (verify in the reference).

## Acceptance criteria
- Decision logic (when to queue, when to drop) in a `*Logic.kt` with JVM tests. Register entry (not device tested).

## Risks
Second connection rejected by one-connection accounts; playlist index confusion in channel up/down.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## Reference studied (VesperTV, read only)
- `VideoPlayer.queueLiveCopy`: on `STATE_READY`, when `liveCopiesWanted()` (progressive, not on-demand, not finite, `isCurrentMediaItemLive`) and no next item, add a copy of the current item. `onMediaItemTransition` (AUTO or SEEK): `removeMediaItems(0, index)`, count the reconnect. `liveStallCheck`: 2.5 s after `STATE_BUFFERING` with a next item and nothing loading, `seekToNextMediaItem()`. `dropLiveCopies` for movies, episodes and catch-up.
- `LiveReconnectDataSource`: lets the connection end cleanly (end of input) so the item ends; retries the open of a reconnect copy (0/0.5/1/2/3/3 s); a live retry reopened at position > 0 is reopened from 0; `TsResend` drops the resent seconds. Only the first part is the base of T-267.
- **One connection at a time** (checked in the Media3 1.11.1 sources, `media3-exoplayer` sources jar): `MediaPeriodQueue.shouldLoadNextMediaPeriod()` requires `!loading.info.isFinal && loading.isFullyBuffered() && loading.info.durationUs != C.TIME_UNSET`. A live MPEG-TS has an unknown duration until `ProgressiveMediaPeriod.onLoadCompleted` sets it after the end of the input. So the copy's period (which opens the connection) is created only after the old connection ended. The reference uses no lazy data source and no load control for this; it is ExoPlayer's own rule. IPVIO sets no `PreloadConfiguration` (grep), so the default (no preload) applies. A `MediaSource` of a playlist item opens no connection by itself.

## What was done
- `LiveCopyLogic.kt` (new, pure): `wanted` (live, not archive, not `LiveTimeshift.active`, not a Stalker portal address, content type "other", Media3 live item, not too fast), `onState` (QUEUE / DROP / WATCH_STALL), `skipToCopy`, `movedOn`, `finishedItems`, `queueAfterMove`, `dropFrom`, `tooFast` (three moves in 30 s stop copies: protects the provider and keeps the old limit of 30 ends in a row working), log lines.
- `LiveCopy.kt` (new, `Player.Listener`): queues the copy on READY, removes finished items and queues a new copy on AUTO/SEEK transitions, drops a waiting copy when it is not wanted, the stall push (`seekToNextMediaItem`). Ideas of the reference re-implemented; no code copied, so no origin line is needed.
- `PlayerScreen.kt`: adds the listener next to the main listener and removes it on dispose (5 lines). `openStream`, `switchSource`, `LiveTimeshift`, `LiveRecoverLogic` and the `STATE_ENDED` path (800 ms, same-URL check) are unchanged and stay the fallback.
- `Media3ContractTest`: `liveCopyConstants_matchMedia3` guards the mirrored constants.
- Docs: CHANGELOG, B-276, TESTING T94, PLAYER.md, ARCHITECTURE.md, TECH-DEBT row 21.

## Checked for side effects (read in the code)
- Channel up/down, list, guide, quality switch, rewind, recording, "Back to live": all go through `openStream` / `setMediaItem`, which replaces the playlist, so the copy is gone with it and never connects.
- `LaunchedEffect(cur.url)` same-address check (`currentMediaItem.uri`): the copy has the same address, so nothing reopens after a continue.
- Nothing reads the item index. `mediaItemCount > 0` (`BackgroundReleaseLogic`) is still true. Phone remote and the position code read `duration` / `currentPosition` only for movies or guard `TIME_UNSET`.
- Background and network-back paths call `prepare()` / `LiveTimeshift.reconnect`: they keep the playlist, so the copy stays waiting.
- Error on the copy: Media3 retries through `IptvLoadErrorPolicy` while the old buffer plays; after the last retry `onPlayerError` runs the old path (`LiveTimeshift.reconnect`).

## Limits (honest)
- Not compiled and not run on a device here. The Media3 behaviour is read from the sources, not measured.
- Stalker portals get no copy (their address is valid only briefly; the copy would reuse a stale one). Follow-up in TECH-DEBT row 21.
- The reference's open retries (0/0.5/1/2/3/3 s) are not ported; `IptvLoadErrorPolicy` (6 tries, up to 5 s) is used instead. A device log decides.
- A continue is counted by the stutter logic as a short rebuffering when the copy was not ready in time (same as the old reconnect).

## For T-268 (TS timestamp splice)
- Each copy is a new `MediaPeriod` with its own `TsExtractor`, so the timestamp jump between two connections is absorbed by the period boundary. T-268 is only needed for jumps inside one connection (encoder restart, source switch behind the provider).
- IPVIO has no `LiveReconnectDataSource`. The reference's reopen-from-position-0 and `TsResend` part belongs to T-268 if wanted: the place is the data source chain in `PlayerScreen.kt` (`TapAwareDataSource.Factory(DownloadStore.playbackFactory(... HostFailover.DataSourceWrapper.Factory(DefaultDataSource.Factory(ctx, http))))`), the extractor factory is `DefaultMediaSourceFactory(ctx, CuelessMkvExtractor.Factory())` in the same builder. HLS goes to `NonIdrHlsMediaSourceFactory`; T-268 must leave it alone.
- The playlist may hold two items of the same channel; the one that plays is index 0 after each move. `LiveCopy` removes the finished item, so a wrapper must not keep state per `MediaItem`.
- A wrapped extractor or data source must not open anything before the old connection ended, or the one-connection guarantee of T-267 breaks (a copy's source is created only then).

## Test results
- `LiveCopyLogicTest` 24/24: run with the Kotlin 2.0.21 compiler from the Gradle install (`K2JVMCompiler`, classes of `LiveCopyLogic.kt` and the test) and JUnit 4.13.2.
- Not run: `Media3ContractTest` (needs Gradle), Gradle build, device. `LiveCopy.kt` and the `PlayerScreen.kt` wiring: reviewed against the Media3 API only (no compile here); CI is the check.
- `behaviour-check.sh`: 764 markers, 0 missing. `english-check.sh`: no German word in added lines. `protected-check.sh`: no change in protected identifiers. `ui-check.sh`: 0 entries over baseline (no UI change).

## Device test steps (Fire TV / Android TV)
See B-276 in `docs/BEHAVIOUR-REGISTER.md`. Main case: a live `.ts` channel for 30 minutes on a provider that ends streams now and then, with "Rewind live TV" off; one-connection account: ten quick Up/Down presses, then watch the provider panel for a second connection.

## Review fix R-05 (review of 14 Dec 2026)

- Confirmed in code (Media3 1.11.1 `ExoPlayerImplInternal.maybeThrowPeriodPrepareError`): the prepare error of the next period reaches `onPlayerError` once the renderers have read the first period to its end. Fixed: `LiveCopyLogic.errorIsLiveEnd` (live channel, a copy waits, I/O error code 2000..2999) makes `onPlayerError` count an end, log a line and reconnect after 800 ms (old path). A real permanent error comes back from that reconnect without a copy and takes the old path (dead link, other source). `LiveCopyLogicTest` 27/27, `Media3ContractTest` extended (CI only). Device step: B-276 step 8.
