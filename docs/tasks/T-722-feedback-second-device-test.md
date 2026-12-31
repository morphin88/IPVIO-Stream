# T-722 to T-726 - Feedback of the second device test

## Goal

The maintainer tested the build of 29 December 2026 and named seven points.

## Changes

- T-722: `RemoteMapUi.kt` (tabs), `RemoteMapLogic.kt` (`PressGate`), `RemoteNav.kt`, `MainActivity.kt`: a hold also for remotes that send press and release at once. Why the "Bookmark" key of the test device reports no hold was not measured.
- T-723: `SeriesLayoutLogic.kt`, `DetailScreen.kt`: name "TIVIM8", seasons as tabs. The cursor jumped because the card under it left the page with its season. `StudioLogic.kt`, `StudioPages.kt`, `StudioValues.kt`, `AppearanceStudio.kt`, `MainActivity.kt`: a series page as preview.
- T-724: `PlayerButtonPrefs.kt`, `PlayerScreen.kt`, `BackupCheckLogic.kt`: additive key `recent` in `ipvio_playerbtns`.
- T-725: `PlayerScreen.kt`, `Catchup.kt` (`ArchiveRef.fromLive`), `CatchupSeekLogic.kt`: rewinding through the archive keeps the Live TV player. Approved by the maintainer ("if possible, please do it").
- T-726: `KidsSettings.kt`, `DictT688.kt`: wording. A way to recover a forgotten PIN would be a security change and needs its own decision.

## Not changed

Stored keys and values, phone-remote routes, the archive player opened from the archive or the guide, the local live buffer.

## Risks

- A short press of a key with a "hold" answers 400 ms later.
- The archive of some providers cannot be wound inside a show; then the timeline has no length.

## Test results

Local JVM tests: see the report in `WORK_STATE.md`. Device: open (B-1128, B-1132, B-1137, B-1138).

## Status

Implemented, waiting for the device test.
