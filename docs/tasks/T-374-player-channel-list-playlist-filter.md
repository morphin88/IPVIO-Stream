# T-374 – Live player channel list ignores the Live TV playlist choice (issue #390)

## Goal
Left in a running live stream opens the channel list. It listed the categories and channels of every playlist, also those unticked for Live TV. It must show only the chosen playlists, like the Live TV tab.

## Cause (from the code)
`MainActivity` hands `liveOf(all)` (all playlists) to `PlayerScreen` as `liveAll`; `ChannelOverlay` builds categories, "All channels" and channels from it. `AreaSource.sources(ctx, SECTION_LIVE)` was only applied in `LiveTab`.

## Affected files
- `PlayerOverlayFilterLogic.kt` (new, pure Kotlin)
- `PlayerScreen.kt` (call site of `ChannelOverlay`: filtered list; protected area, approved by the maintainer)
- `PlayerOverlayFilterLogicTest.kt`, `docs/BEHAVIOUR-REGISTER.md` (B-417), `docs/TESTING.md` (T228), `CHANGELOG.md`

## Not changed
Channel variants (`liveAlts`), recent channels row, zapping list, private categories.

## Acceptance criteria
See B-417.

## Risks
The running channel is not in the list when its playlist is unticked. Private categories are not filtered here (separate topic).

## Test results
Not run: Gradle, JVM tests, device tests. Syntax only.

## Status
Implemented, not device tested.
