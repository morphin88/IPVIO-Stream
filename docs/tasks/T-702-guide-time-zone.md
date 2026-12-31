# T-702 Detect and correct a wrong time zone of the provider's guide (issue #615)

## Goal

Some Xtream providers write XMLTV in server local time but mark it as UTC.

## Decisions

- Compared: XMLTV of the provider against `get_short_epg` of up to 8 of its channels (these are API calls, not streams), once in 12 hours.
- A channel says a shift only when two shows of the short guide agree; the correction needs two such channels and a majority.
- Whole quarter hours, at most 14 h. Kept per provider host in `ipvio_epg` (`tz_shift`), switch `tz_auto` (default on: it only acts on a clear finding). `tz_shift` stays on the device (no backup).
- What the stored guide was moved by stands beside it in the cache folder (`xmltv_shift.txt`). A new finding adds to that value, not to `tz_shift`: a reload that failed no longer doubles the correction.
- Applied while reading the provider's `xmltv.php`, so guide, reminders, archive and recordings all see corrected times. The guide is loaded once more after a change.
- Not applied to own guides; no detection while an own guide comes first.
- A later manual offset per channel (#555 point 4) would be added on top.

## Affected files

`EpgShiftLogic.kt`, `EpgShift.kt`, `DictT702.kt` (new); `Epg.kt`, `LiveSettingsUi.kt`, `SettingsHub.kt`, `SettingsReset.kt`, `BackupCheckLogic.kt`, `Lang.kt`.

## Acceptance criteria

B-1112.

## Risks

A provider whose short guide is itself wrong would pull the full guide with it; the switch turns it off. Reminders set before keep the old time.

## Documentation

CHANGELOG, SETTINGS.md, BEHAVIOUR-REGISTER B-1112, TESTING T702, WEBSITE.md.

## Test results

`EpgShiftLogicTest` 6 of 6 locally. Rest in CI. Not device tested.

## Status

Implemented; see the pull request.
