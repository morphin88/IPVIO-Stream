# T-708 Tvheadend as a Live TV source (issue #622)

## Goal

Use a Tvheadend server at home as a playlist.

## Plan and decisions

- Checked first: Tvheadend's M3U export is an ordinary playlist the app reads; its guide is a separate XMLTV address the playlist does not name (from Tvheadend's documented exports, not tried on a server).
- Step 1 (this task): derive the guide address from the playlist address. Nothing else changes.
- Login with user name and password is not included: the players use an HTTP client that does not send a login from the address, so it needs changes to all playback paths and encrypted storage. That is a plan of its own with a test server.
- Channel tags as categories and server recordings are later steps.

## Affected files

`TvheadendLogic.kt` (new), `PlaylistStore.kt` (`epgFor`).

## Acceptance criteria

B-1118.

## Risks

The export paths differ between Tvheadend versions (unverified).

## Documentation

CHANGELOG, IPTV.md, BEHAVIOUR-REGISTER B-1118, TESTING T708, WEBSITE.md.

## Test results

`TvheadendLogicTest` locally. Rest in CI. No server.

## Status

Step 1 implemented; see the pull request.
