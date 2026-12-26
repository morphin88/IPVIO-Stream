# T-382 Phone remote: now playing card, tracks, quick start bar, touchpad

Status: implemented on `dev`, CI build green (08458bb), not device tested. Requested by the maintainer (items chosen from a proposal in chat).

## Goal
1. "Now playing" card with logo or poster, current and next show with progress, seek bar for movies and series.
2. Audio and subtitle tracks on the phone.
3. Quick start bar with favorites and last watched channels.
4. Touchpad as an alternative to the arrow pad, switched with a small button.

## Affected files
`RemoteNowLogic.kt` (new, pure), `RemoteNow.kt` (new), `RemoteHub.kt`, `RemoteLogic.kt` (page), `PlayerScreen.kt` (player file: sets the running id, remembers a track picked on the phone), `DictT382.kt` (new), `Lang.kt`.

## Acceptance
See B-635 in the behaviour register.

## Risks
- Phone-to-TV control grows (seek, tracks); same access code and limits as before.
- A track index from an old list after a channel change picks the track at that position of the new title.
- Xtream and Stalker channels without XMLTV: the guide is requested when the phone asks, at most once a minute when there is no answer.

## Documentation
CHANGELOG, behaviour register B-635, FEATURES.md row, TESTING.md.

## Test results
`RemoteNowLogicTest` added. CI "Build APK" passed on 08458bb. Not device tested.
