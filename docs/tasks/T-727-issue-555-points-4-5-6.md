# T-727 to T-729 - Points 4, 5 and 6 of issue #555

## Goal

"Still watching?" (point 5), guide time offset per channel (point 4), DVB subtitles with wrong timestamps (point 6). Points 1 to 3 are done (T-707, T-674).

## Plan

- **T-727:** count the automatic episode starts without input (`StillWatchingLogic`); all automatic starts of the player go through one function (`autoEpisode`: end of the episode, shortly before the end, start of the credits). Pause and ask; no timer, no new connection. On by default, as the issue describes it ("possible to switch it off").
- **T-728:** move the shows where they are read, not where they are stored: `Xmltv.realForItem`, the provider's short guide and full table. The stored guide and its cache format stay. New key `shift` in `ipvio_epgmap`; the file is in the backup already.
- **T-729:** extend the wrapper of T-268, which knows the newest picture and sound time, by one clock per subtitle track. Media3 itself is not changed.

## Affected files

`StillWatchingLogic.kt`, `EpgOffsetLogic.kt`, `DictT727.kt` (new); `PlayerScreen.kt`, `PlayerOverlays.kt`, `Calm.kt`, `MainActivity.kt`, `Store.kt`, `SettingsHub.kt`, `Epg.kt`, `EpgFull.kt`, `EpgShift.kt`, `EpgPicker.kt`, `LiveTab.kt`, `TsSpliceLogic.kt`, `TsSpliceExtractor.kt`, `ExtSyncLogic.kt`, `BackupCheckLogic.kt`, `SettingsResetLogic.kt`, `Lang.kt`.

## Not changed

Existing keys and formats, the guide cache, the manual subtitle delay, movies and archive (point 6).

## Risks

- A viewer who never presses a key sees a question that did not exist before.
- A subtitle that belongs more than 10 seconds away from the picture would be moved; not expected for DVB.
- Older app versions ignore the new key.

## Test results

Logic run locally with the Kotlin compiler; the full suite and the build run in CI. Device: open (B-1139, B-1140, B-1141).

## Status

Implemented, waiting for the device test.
