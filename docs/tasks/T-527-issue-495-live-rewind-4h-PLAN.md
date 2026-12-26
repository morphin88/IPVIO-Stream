# T-527 – Live TV: rewind up to 4 hours (issue #495)

Plan approved by the maintainer on 23 Dec 2026.

## Goal
The user chooses how far back live TV can be rewound (up to 4 hours) on the channel being watched, sees how far back it reaches, and
can move there quickly. The buffer never fills the device.

## Decisions
- Local buffer only. No server, no database, no accounts.
- **No live buffer on Google Drive.** Finished recordings can already be copied there (T-206). A recording started late begins at the
  start of the programme if that is still in the buffer (`Recorder.start`), so a long buffer plus a recording covers "keep this show".
- Time is a new, additive setting. Nothing changes for users who do not choose a time.
- HLS (`.m3u8`) and DASH stay without a buffer (`TapLogic.tappable`). That would be a separate issue.
- The buffer still starts when a channel is opened and is deleted when the channel changes or the player closes.

## Facts from the code (`dev`, 232e44e1)
- `LiveTap` writes the stream in 16 MB pieces to `cacheDir/livetap` and deletes the oldest ones (`trim`, `TapLogic.keepFrom`).
- The size comes from `LiveSettings.bufferMb` (256 to 2048 MB, key `mb`); free space is read **once**, in `LiveTaps.open`.
- A failed write (disk full) is an `IOException` in `LiveTap.run` and is handled like a lost connection: endless reconnects.
- After a channel change the old buffer is deleted in the background, so the free space read at open can be too low.
- `LiveTap.read` returns 0 when a piece is missing and jumps to `start`. If that piece is missing too (system cleared the cache),
  `TapDataSource.read` can loop without pause.
- Position, distance and span exist: `LiveTimeshift.posMs`, `behindMs`, `spanMs`. The player shows only the distance (`LiveChipSlot`).

Storage: Mbit/s x 0.45 = GB per hour.

| Stream | 1 h | 2 h | 4 h |
|---|---|---|---|
| 4 Mbit/s | 1.8 GB | 3.6 GB | 7.2 GB |
| 8 Mbit/s | 3.6 GB | 7.2 GB | 14.4 GB |
| 16 Mbit/s | 7.2 GB | 14.4 GB | 28.8 GB |

## T-527a – time limit and storage guard (B-802, TESTING T409)
Files: `TapLogic.kt`, `LiveTap.kt`, `LiveTimeshift.kt`, `LiveSettingsUi.kt`, `SettingsReset.kt`, new `DictT527a.kt`, tests.

1. `LiveSettings.rewindMin`: new key `ts_min` in `ipvio_livetv`; values 0 (by size, default), 30, 60, 120, 180, 240. Unknown value = 0.
   Keys `ts` and `mb` keep name and meaning.
2. Settings: row for the rewind time below the "Rewind live TV" switch. The size row shows only with "by size". The help text says
   what an hour needs and that the real time depends on the free space.
3. Trim by time: pieces older than the chosen time are dropped (whole pieces, via `TimeIndex`), in addition to the size limit.
4. Free space is read again at every new piece, on the buffer's thread. Allowed size = bytes held + usable space - reserve.
   By size: at most the setting, reserve 400 MB as today. By time: reserve 1 GB, but never less than "by size" with 512 MB would give.
5. Disk full while writing: delete the oldest pieces and write the same bytes again, never a reconnect. If nothing can be deleted:
   set `failure`, so `LiveTimeshift.reconnect` goes on without a buffer.
6. Missing pieces: `read` goes on at the next piece that exists and never spins.
7. For T-527c: `LiveTimeshift.limitMs(): Long` (chosen time in ms, 0 = by size) and `LiveTimeshift.spaceLimited: Boolean`
   (true when space, not the chosen time, cuts the buffer).

Accept: with no time chosen, size, reserve and behaviour are as before; the rules of 3 to 6 have JVM tests.

## T-527b – buffer on USB or SD card (B-803, TESTING T410), after T-527a, same session
Files: `LiveTap.kt`, `LiveTimeshift.kt`, `LiveSettingsUi.kt`, `DictT527a.kt`, tests.

1. New key `ts_dir` (index, default 0 = internal `cacheDir`, as today); others from `getExternalCacheDirs()`, labels as
   `Recorder.dirLabel`. The row shows only when there is more than one place.
2. Chosen place missing or not writable when a channel opens: use internal storage. Pulled out while playing: `failure`, play on
   without a buffer. No crash.
3. Leftovers of a crash are deleted in every place, once per app start, not on the main thread.

## T-527c – rewind bar in the player (B-804, TESTING T411), parallel session
Files: new `TimeshiftBar.kt`, new `TimeshiftBarLogic.kt`, `PlayerScreen.kt` (as few lines as possible), new `DictT527c.kt`, tests.

1. In the live controls, only while `LiveTimeshift.active`: a bar with the rewindable span, the position, and text such as
   "1:20 of 4:00 h" (only "1:20" without a time limit).
2. The bar can take the focus with the remote. Left and Right move a preview position with growing steps (hours must be reachable in
   a few seconds); the jump happens once, on OK or after a short pause, through `LiveTimeshift.seekBy`, because every seek reopens the
   stream. Right end = `goLive`. On touch: tap or drag. Reuse the patterns of the film timeline.
3. The first focus stays on the first button; Up, Down, Left and Right outside the bar work as before. Not in Simple mode (`Boomer`).
4. Programme starts from the TV guide as marks on the bar when known.
5. State that changes every second is read only inside the bar (as `LiveChipSlot`), so the player is not recomposed.
6. Parameters `limitMs: Long` and `spaceLimited: Boolean` (shows a short hint). `PlayerScreen` passes `0L` and `false` until T-527a is
   merged in.

## Integration (planning session)
Branches: `claude/t526a-live-rewind-engine` (a, b) and `claude/t526c-live-rewind-bar` (c), both from this plan's branch. File ownership as
listed; neither edits the other's files. Then: merge both, pass `limitMs()` and `spaceLimited`, run all checks. Pull request into
`dev` only when the maintainer asks.

## Risks
- Many sticks do not have the space for 4 hours; the buffer is then shorter and says so.
- Slow USB storage can stall writing. Not measurable here.
- Android can clear `cacheDir` when space is low (reserve in a.4, missing pieces in a.6).
- `PlayerScreen.kt` is a protected area; only c touches it, additively.

## Device tests (maintainer, Fire TV and Android TV)
1. No time chosen: rewind works as before the update.
2. 4 hours, long run: no stutter, the bar grows, old content disappears.
3. Fill the storage while a channel plays: the buffer gets shorter, the picture goes on.
4. Change channels 20 times quickly; then check that the storage is free again.
5. Pause for 30 minutes, resume, go back to live.
6. Record a show that began an hour ago: the recording starts at its beginning.
7. USB: buffer there, pull the stick while playing.

## Status
Built on 23 Dec 2026, merged with `dev` and reviewed again on 25 Dec 2026 on `claude/t527-live-rewind-4h` (maintainer: build it now, for 1.6).
The register and test numbers above are the old ones; current: B-948 to B-952, TESTING T503 to T507. **Not device tested.**

## Decisions taken in the review (25 Dec 2026), safer or smaller option each
- Default stays "By buffer size" (512 MB) in internal storage. With no time chosen the size limit is the code of `dev` (T-575).
- "Rewind time" shows and counts only while "Rewind live TV" is on; a buffer for a recording alone never grows by time.
- Jumps use `LiveSeekLogic` of `dev` (T-556); the second copy of the same rule in this branch is removed.
- Full disk: delete the oldest pieces and retry; not when the folder is gone. Then stop with the message of `dev`, no reconnect loop.
- A full stick does not fall back to the internal storage the user chose to spare; the channel plays without a buffer.
- A stay in the background still gives the buffer up (T-623), also with a 4 hour time.
- No speed test for slow sticks and no automatic choice of a time.

## Open
- While a recording runs without the player, its buffer still follows the chosen time (it gives way to the recording as space gets short).
- Slow USB sticks, weak Fire TV sticks, flash wear and pulling a stick while playing can only be checked on a device.
