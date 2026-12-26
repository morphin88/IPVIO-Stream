# T-511 – Titles found on a portal stay in "Continue watching"

## Goal
A title found on a Stalker portal after the first load stays in the viewer's lists after a restart.

## Cause
A big portal is loaded only in part. What the search, the language look-up or scrolling finds later is added in memory (`appendItems`). Favorites, history and resume points store only the id. After a restart the id is looked up in the list and the playlist database, where such a title never was, so its card is left out. The stored entry itself was not lost.

## Changes
- `app/src/main/java/com/ipvio/stream/KeptTitles.kt` (new): one small file per playlist, `stalker_kept_<key>.bin`, in the existing format of the stored list; at most 500 titles.
- `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`: a found title is kept when it becomes a favorite, a My list or a history entry; the kept titles join the list again when it is shown; the file is deleted with the playlist.

## Not changed
Existing files, preference keys, the backup, other playlist types.

## Acceptance criteria
1. A title found by the portal search and played is in "Continue watching" after a restart.
2. No extra request to the portal.

## Risks
A new stored file. Like the stored list, its header holds the playlist address, and it is in the app's private storage. Titles lost before the update come back only when they are opened again. The file is not in the backup, so another device does not show such a title until it is found there.

## Documentation
`CHANGELOG.md`, B-793 in `docs/BEHAVIOUR-REGISTER.md`.

## Test results
- Unit tests: 3,742 run, 0 failed (`KeptTitlesTest`: 4 new).
- Emulator (Android TV, mock portal): the title is missing after a restart in `dev` and present here; a normal movie is present in both.
- Not run: favorites, My list, second profile, removing the playlist, a real portal, a real TV.

## Status
Needs maintainer approval (new stored file). Done in code.
