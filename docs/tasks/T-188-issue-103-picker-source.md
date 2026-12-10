# T-188 – Choose TV guide: show the guide address of each channel (issue #103)

## Goal
Closes the one open point of issues #103 and #246 found in T-187: with several guide addresses, the picker did not say which address a guide channel comes from. Requested by the maintainer.

## Changes
- `EpgOverrideLogic.kt`: `GuideChannel` has a new field `source` (host of the guide address, default empty); new `hostOf`, `mixesSources`, `subLine`.
- `EpgCacheLogic.kt`: the channel list file `xmltv_channels.bin` is written as version 3 (adds the source host). Version 2 (no source) is still read, so the picker keeps working after the update. The guide copy `xmltv_guide.bin` (version 2) is unchanged.
- `Epg.kt`: `parse` gets the source host of the file being read and puts it on each new guide channel.
- `EpgPicker.kt`: the second row line shows "id · host" only when the list mixes several hosts.
- Tests (`EpgOverrideLogicTest`): round trip with the source, a hand-written version 2 file, `hostOf`, `subLine`/`mixesSources`.
- `docs/BEHAVIOUR-REGISTER.md` B-187, `CHANGELOG.md`.

## Not changed
- Storage formats of user data: `ipvio_epg`, `ipvio_epgmap` and the backup are untouched. Only a cache file gets a new version (rebuilt from the network, old version still readable).
- Matching, guide order and the manual choice (T-153).
- When two files share a guide ID, the first file still wins (the row shows its host).

## Acceptance criteria
1. Two addresses from different hosts: rows show "id · host".
2. One address, or an old stored list: rows show the ID only.
3. The path and query of an address (tokens) never appear.

## Risks
- The host of a guide address appears on screen; it is the user's own address on their own TV.
- A host that is long is cut by the single-line ellipsis.

## Documentation
`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` B-187.

## Test results
- JVM tests: not run (no Gradle, no Kotlin compiler here). CI or the maintainer must run `EpgOverrideLogicTest`.
- `.claude/scripts/behaviour-check.sh`: see report.
- Device test: not run.

## Status
implemented, not compiled, not device tested
