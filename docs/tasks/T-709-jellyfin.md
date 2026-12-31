# T-709 Jellyfin library as a source (issue #621)

## Goal

Watch movies and series of the own Jellyfin server in the app.

## Plan and decisions

- Step 1 (this task): sign in, browse movies, series and episodes, play directly. Read-only.
- A window of its own (Settings > Playlists), not a playlist type: the playlist core stays untouched.
- Password never stored; token encrypted with the Android keystore (no sign-in without one); file `ipvio_jellyfin` is in no backup or sync.
- The stream address carries the token, so no history, resume point or log line is written for these titles.
- Start position comes from the server (`UserData`); nothing is sent back.

## Affected files

`JellyfinLogic.kt`, `Jellyfin.kt`, `JellyfinUi.kt`, `DictT709.kt` (new); `Store.kt`, `SettingsHub.kt`, `MainActivity.kt`, `Lang.kt`.

## Acceptance criteria

B-1119.

## Risks

Never run against a server; API paths are from the public API. Files the device cannot decode fail (no conversion). The token travels unencrypted on plain HTTP in a home network, as with other sources.

## Documentation

CHANGELOG, IPTV.md, PRIVACY.md, BEHAVIOUR-REGISTER B-1119, TESTING T709, WEBSITE.md.

## Test results

Unit tests run in CI. No server, not device tested.

## Left open

Quick Connect, conversion by the server, progress and watched marks back to the server, next episode, search, an entry in Movies and Series.

## Status

Step 1 implemented; see the pull request.
