# T-738 – Stalker portals: send empty serial number and device IDs

## Goal

A user wants empty fields to reach the portal empty. Until now the app always replaced them with values made from the MAC address. Each Stalker playlist gets the choice "Empty fields": "Automatic" (default, as before) or "Send empty". No random values, no button that makes values.

## Changes

- `StalkerLogic.kt`: `Source.sendEmpty`, `#ids=empty` at the end of the stored login, `profileExtra`, the key without the choice, `sourceOf`.
- `StalkerApi.kt`: a session is only used again for exactly the same login; with a portal stored twice the main playlist goes first.
- `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt`: the choice with a help text.
- `PhoneEditLogic.kt`, `PhoneImport.kt`: optional field `ids` on both phone pages; missing = "Automatic".
- `DictT738.kt` (new), `Lang.kt`: texts in all languages.
- `StalkerSendEmptyTest.kt` (new), `StalkerResolveTest.kt`.

## Data check

- Ids of channels and movies are the hash of the play address, which holds `Source.key`. With a new key favorites, watchlist, history and resume points of channels and movies would no longer find their titles; this happens today when the serial number is changed. Decision of the maintainer (variant A): the key leaves the choice out, so nothing is lost, also when switching back.
- Series ids come from the name. Portal titles cannot be downloaded. The cache is loaded again; the old one is deleted after the new address has loaded.
- Content choice, new channels, types, refresh plan, end date and sublists move along (`replaceAddress`, `PlaylistFormLogic.samePlaylist`).
- Backup and sync carry the address. Older versions drop the suffix and use the automatic values; the key is the same there.

## Not changed

- Stored addresses of existing playlists, preference names, backup keys, phone routes and existing form fields, existing translation keys, the player.

## Acceptance criteria

1. "Automatic": stored address, key and request are the same as before, character by character.
2. "Send empty": empty fields go out as `sn=`, `device_id=`, `device_id2=`, each looked at on its own; filled ones unchanged.
3. Old addresses and unknown values of `#ids=` mean "Automatic".
4. Both phone pages work with and without the field `ids`.
5. Changing the choice keeps favorites, history and "Continue watching".

## Risks

- The live sync never removes a playlist: on a second device the changed playlist can appear next to the old one, as with a changed serial number today.
- The same portal and MAC stored twice, once per choice: play addresses use the login of the main playlist, otherwise the first one. Shown together, each channel and movie appears once.
- Whether a portal accepts empty values depends on the provider. **Unverified** with a real portal.

## Documentation

`docs/IPTV.md`, `docs/TROUBLESHOOTING.md`, `docs/WEBSITE.md`, `docs/TESTING.md`, B-1150, `CHANGELOG.md`.

## Device test steps

1. Existing portal playlist: update the app and start it. Channels, movies, favorites and "Continue watching" are as before. Settings > Playlists > Edit shows "Empty fields: Automatic"; press "Apply" without a change: nothing is loaded again.
2. New playlist: Add playlist > Stalker > "Advanced". Press "Empty fields: Automatic" once, it says "Empty fields: Send empty" and the text about own values is gone. Add. The list loads, a channel and a movie play. Edit shows "Send empty".
3. During a load of step 2 cut the power or force-stop the app, open it again: "Advanced" is open and "Send empty" is still chosen.
4. Switch an existing playlist: mark a channel and a movie as favorite, start a movie and stop after some minutes. Edit > "Empty fields" > "Send empty" > "Apply". After the load: favorites, history and "Continue watching" are there, the movie resumes, a channel plays. Switch back to "Automatic": the same.
5. Provider that rejects empty values: after "Apply" a message appears and the playlist stays as it was.
6. Phone: add a portal with "Send empty" from the phone page; open Edit with phone: the list shows "Send empty"; save unchanged, it stays.
7. Cursor: in the edit window and under "Advanced" the choice is reached with Up and Down, in all three focus looks.

## Test results

- Check scripts (behaviour, ui, focus, untranslated, protected, english): run, no findings.
- B-023 and B-186: markers checked, their device steps not run.
- `testDebugUnitTest` in the cloud session: 5,253 tests, 0 failed, 3 skipped. The app sources compile (debug); no APK built.
- Android Lint: not run. Device: not run.

## Status

implemented, **not device tested**. Plan approved by the maintainer on 2026-12-30 (variant A).
