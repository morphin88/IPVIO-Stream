# T-519 – One channel index per list instead of scans on the main thread

## Goal
Zapping, Back, clicks and the player's channel list no longer walk the whole channel list several times on the main thread.

## Cause (performance audit, checked on `dev`)
`MainActivity` searched the list once per history entry (history × channels, on Back from the player, for the guide, for the colour
key), `PlayerLive`, `LiveTab`, the simple mode and the multi view each built their own maps while composing.

## Changes
`ChannelIndex` (id to channel, category to channels), one per list object (`ChannelIndexes`, last three), built in the background
after a new list once no load runs. Until it is there a look-up goes over the list once. Callers: `MainActivity`, `PlayerLive`,
`LiveTab`, `Boomer`, `MultiView`. `ChannelOverlayCache` and `LiveListCache.byId` are replaced by it.

## Not changed
What is found. One-time passes at the start (`MainActivity`, last channel) and single passes over all titles stay.

## Differences
None: where the first channel of an id was taken before it still is, where a map took the last one it still does.

## Risks
The index holds two maps of the live channels in memory (also when the player's list was never opened). Emptied by `ScreenCaches`.

## Documentation
`CHANGELOG.md`, B-800.

## Test results
Gradle unit tests and debug build (see the commit). Not run: device, no time was measured.

## Device measurement
None usable: the zapping figures in `docs/quality/fire-tv-gpu-sweep-2026-12-23-2114` (one run, Fire TV AFTKM, Android 11, against `dev`) have different frame counts in the two builds.

## Status
Done in code, not device tested.
