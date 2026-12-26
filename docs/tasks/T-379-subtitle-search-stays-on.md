# T-379 – A subtitle from the online search is loaded but not shown

## Goal
After "Search subtitles online" a chosen subtitle must show at once and be on again the next time the title plays, without picking it again in the track menu.

## Cause (from the code)
1. `SubSearch.attach` switches subtitles on and sets the stream again with the subtitle (`setMediaItem`). The player at once reports empty tracks (`onTracksChanged`). With "Subtitles: only for a foreign audio track" and no remembered choice for the title, `autoSubs()` treated the unknown audio language as "no subtitles" and switched them off again. With a foreign audio track the later real tracks switched them on again; with audio in the user's language they stayed off. This is why it worked only sometimes.
2. The choice was stored 1.5 s later by reading the tracks back (`rememberTracks()`). The reloading stream often had no tracks yet (nothing stored) or the subtitle had already been switched off (stored as "off"). On the next start the saved subtitle was attached but switched off.

## Change
- `TrackLogic.autoSubsMayDecide` (`PlaybackLogic.kt`): the automatic rule waits for known tracks. Used in `autoSubs()` (`PlayerScreen.kt`).
- `TrackLogic.afterSubAttach` (`PlaybackLogic.kt`): the remembered pair after an attach (subtitle language on, remembered audio kept). The `SubSearchPanel` callback in `PlayerScreen.kt` sets `manualTracks` and stores it at once instead of the delayed `rememberTracks()`.

## Affected files
- `PlaybackLogic.kt`, `PlayerScreen.kt` (protected player core; small bug fix asked for by the maintainer)
- `PlaybackLogicTest.kt`, `docs/BEHAVIOUR-REGISTER.md` (B-432), `docs/TESTING.md` (T242), `CHANGELOG.md`

## Not changed
`SubSearch.kt`, the track menu, subtitle settings, stored format of `ipvio_tracks` and `ipvio_subs`.

## Risks
- After an attach the remembered audio is the one remembered before (or none: then the settings decide), not read from the stream.
- An embedded subtitle of the same language with the "default" flag can still win over the downloaded one (Media3 track scoring). Not seen, not changed.

## Test results
`PlaybackLogicTest.subtitleFromSearchStaysOn` and `untertitelAutomatik` run as a standalone copy against `PlaybackLogic.kt` with kotlinc 2.0.21: OK (2 tests). The full test file needs Gradle (depends on `Models.kt`). Not run: Gradle, Android Lint, device test.

## Status
Implemented, not compiled as an app, not device tested.
