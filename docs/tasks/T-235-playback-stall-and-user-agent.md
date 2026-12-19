# T-235 – Playback: stalled movies really reconnect; the player uses the playlist's User-Agent

## Goal

Two causes behind the open playback reports (#104, #108), both reproduced on the emulator with the mock server
(T-236):

1. **Stall watchdog does nothing for movies and series.** On a throttled connection (data keeps trickling, so the
   15 s read timeout never fires) the player stays in buffering. After 30 s the watchdog shows "Connection stalled –
   trying again (1/2)", then "(2/2)", and calls `player.prepare()`. Media3 only acts on `prepare()` in the IDLE state,
   so nothing happens: no new request reaches the server and the picture stays frozen.
2. **The player sends a different User-Agent from the playlist.** Playlists and Xtream calls use
   `VLC/3.0.21 LibVLC/3.0.21` (or the app's own identifier when the playlist opted in, #90). The player's
   `DefaultHttpDataSource` sets none, so streams go out as `Dalvik/2.1.0 (…)`. A provider that accepts only the
   playlist's identifier loads the list but refuses every stream with HTTP 403, and the app then says "Access denied
   (403). Check username, password or subscription with your provider.", which sends the user to the wrong cause.

## Changes

- `StallReconnectLogic.kt` (new, pure): IDLE → `prepare()` only; otherwise stop and prepare again at the position.
- `PlayerScreen.kt` (protected, player core): the watchdog branch for movies, episodes and catch-up calls
  `reconnectStalled` (stop, seek to the position, prepare) instead of the no-op `prepare()`. The error-retry path
  (already IDLE) is unchanged.
- `PlayerUaLogic.kt` (new, pure): User-Agent for a stream from the shown playlists: the playlist on the same host decides
  (VLC value, or the app identifier when that playlist opted in, #90); a Stalker portal gets the MAG value; no match = VLC.
- `PlayerUaHttp.kt` (new): wraps a Media3 HTTP factory with a `ResolvingDataSource` that adds that header per request
  (a header already set is kept).
- Wrapped in every Media3 HTTP path, because all of them sent the Android default: `PlayerScreen.kt` (player),
  `DualView.kt` (picture in picture, split view), `LivePreview.kt` (home preview), `MediaProbe.kt` (format line on the
  detail page), `DownloadStore.kt` (downloads; playlists read per request, since the manager lives for the whole app).
- `LiveTap.kt`: the live rewind buffer and recordings used a fixed `IPVIOStream/1.0` (since 1.1); now the same value as the
  player. The constant `LiveTaps.UA` is removed (no other user).
- Code review (independent reviewer): no critical or high finding. One medium: after a failover (`HostFailover`) the
  stream runs on a backup host that no playlist address names, so it got the VLC value even when the playlist opted into
  the app identifier. Fixed: `PlayerUaLogic.withBackups` adds each group's backup servers with the identifier of the
  playlist on the group's main server; `HostFailover.groups()` exposes the groups (read only). Two tests added.
- Planned but dropped: `LiveTimeshift.reconnect` without buffer. It calls `seekToDefaultPosition()` before `prepare()`,
  and the seek already restarts loading, so it is not the same no-op. Not changed.

## Not changed

Playlist parsing, Xtream/Stalker/M3U loading, EPG, retry counts and messages (`PlaybackTuningLogic`,
`LiveRecoverLogic`), the error-retry path, SharedPreferences keys, Backup names, UI strings.

## Acceptance criteria

1. Mock `{"vod_stall_after_kb": 2048, "vod_trickle": true}`: after "Connection stalled – trying again (1/2)" the mock
   log shows a second request for the same URL with `Range: bytes=<position>-`, and playback continues from the same
   place (not from the start).
2. Mock `{"vod_stall_after_kb": 2048}` (hard stall): still recovers as today (read timeout → reconnect at position).
3. Mock `{"require_ua": "VLC/"}`: movie, series episode and live channel play; the log shows `VLC/3.0.21 LibVLC/3.0.21`.
4. A playlist that opted into the app identifier (#90): streams are sent with `IPVIOStream/<version>`.
5. Normal playback, zapping, catch-up, resume position, next episode: unchanged (behaviour register entries for the
   player).
6. JVM tests: `PlayerUaLogicTest` (host match, opt-in, Stalker, no match, malformed URL) and a test for the reconnect
   decision (IDLE → prepare only; otherwise stop + prepare again at the position; negative position → 0).

## Risks

- Player core (CLAUDE.md section 5/6): needs maintainer approval before implementation.
- A provider that today accepts only the Android default identifier and refuses VLC would start failing. Unlikely,
  because the same provider already serves the playlist to the VLC value; the opt-in per playlist (#90) still applies.
- `stop()` clears the buffer: the reconnect shows the loading circle for a moment. It only runs after 30 s of
  buffering, when playback is already stuck.

## Documentation

`CHANGELOG.md` (Unreleased), `docs/PLAYER.md` (watchdog and User-Agent), `docs/BEHAVIOUR-REGISTER.md` (new entry:
stalled movie reconnects at the same position; player User-Agent follows the playlist).

## Test results

Before the fix (12 Dec 2026, emulator API 34, `dev` `a1b4b37`, mock T-236): both problems reproduced as described in
the goal.

After the fix (12 Dec 2026, Android TV emulator API 34, 2 GB RAM, debug build of `dev` `06b5d43` + this change):
- JVM: `PlayerUaLogicTest` 11/11, `StallReconnectLogicTest` 3/3 (red first: did not compile without the code). Full suite
  257 suites, 1,717 tests, 0 failures.
- AC1 throttled movie: "Connection stalled – trying again (1/2)", then a new request for the same URL; the timecode went
  00:00:07.68 (frozen) → 08.44 → 16.68 → 25.0 → 33.6 → 50.4, then the end of the clip. Same place, not from the start.
- AC2 hard stall: reconnect after 15 s with `Range: bytes=2097152-`, played to the end (as before).
- AC3 `require_ua: "VLC/"`: movie, series episode, live channel, zapping two channels, live with "Rewind live TV" on
  (buffer filled), the detail page format line ("FHD · H.264 · Audio: AAC 1.0") and a download: all sent
  `VLC/3.0.21 LibVLC/3.0.21` and worked.
- AC4 playlist opted in ("Identifier: IPVIO"), `require_ua: "IPVIOStream/"`: live played, sent `IPVIOStream/1.5.7`.
- AC5: resume position of the episode kept (progress bar on the episode card). Catch-up, next episode, PiP/split view:
  not run on the emulator.
- `behaviour-check.sh` 719 markers, 0 missing; `protected-check.sh` no change in protected identifiers;
  `english-check.sh` no German word in added lines; `ui-check.sh` 0 over baseline. `lintDebug` totals unchanged
  (16 errors, 392 warnings, 27 hints, all existing); no finding on a changed line.
- Real device (Fire TV): not tested.

## Status

Approved by the maintainer (12 Dec 2026). Implemented; emulator tested, not device tested.
