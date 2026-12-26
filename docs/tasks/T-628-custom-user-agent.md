# T-628: own User-Agent per playlist (issue #507)

## Goal

Some providers answer only to one certain User-Agent (example from the issue: `qqlive`). Every playlist can get its own
text, used to load the playlist and for its stream requests. Maintainer decision (25 Dec 2026): ships in 1.6.

## Behaviour

- Add playlist > Advanced: the identifier button cycles VLC, IPVIO, custom; custom shows a text field.
- Edit playlist: a text field (not for Stalker portals). Empty = the identifier chosen when the playlist was added.
- Stored as `ua_custom_<key>` in the `ipvio` preferences (new key; nothing renamed). Printable ASCII, at most 200 signs.
- It moves with a changed address (already for the check of the new address), goes away with the playlist, and travels as
  the optional entry `ua` of a playlist in the Wi-Fi transfer and in the encrypted part of a Google Drive backup. Older
  versions ignore it. The plain backup file holds no playlists, so it does not hold the identifier either.
- Streams on a host that belongs to no shown playlist get it only when every shown playlist has the same one, so another
  provider never receives it.
- Where it is sent, the automatic other identifiers after a 403 (T-379b browser, T-508 Android) are not tried.

## Affected files

`PlaylistUaLogic.kt`, `PlayerUaLogic.kt`, `ProviderUaLogic.kt`, `DeviceUaLogic.kt`, `PlayerUaHttp.kt`, `Epg.kt`,
`PlaylistStore.kt`, `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt`, `PlayerScreen.kt`, `DictT628.kt`, `Lang.kt`,
`CustomUaTest.kt`.

## Risks and limits

- With several playlists shown at once that do not share the identifier, streams on other hosts (CDN) go out with VLC.
- Two playlists on the same server: the first one decides for streams (as for VLC / IPVIO before).
- The "Edit with phone" page has no identifier field.
- Found, not changed (outside this task): the VLC / IPVIO choice does not travel in transfers or backups, and a changed
  address is checked with VLC even when the playlist uses IPVIO.

## Manual test steps (not device tested)

1. Add an M3U playlist that needs a certain User-Agent: Advanced, identifier "custom", type it, Add. It loads and plays.
2. Edit the playlist: the field shows the text. Change the address: it still loads and keeps the text.
3. Clear the field, Apply, reload: the normal identifier is sent again.
4. Transfer the playlists to a second device (or Drive sync with passphrase): the field is filled there.
5. A portal (Stalker) playlist shows no field.

## Test results

`testDebugUnitTest assembleDebug` run in the cloud session (25 Dec 2026): 4645 tests, 0 failures, 0 errors, 3 skipped
(`CustomUaTest`: 8 of 8); debug APK built. behaviour, ui, focus and untranslated checks: no finding. Not device tested.

## Status

Implemented. Device test open.
