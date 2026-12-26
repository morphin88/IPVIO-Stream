# T-537 – No "Download" on a series that cannot be downloaded

## Goal

A Stalker portal gives no lasting address for its titles, so the app cannot download them (`DownloadLogic.supported`). The movie page hides "Download" in that case, but the series page showed it, and every choice in it failed.

## Changes

- `DownloadLogic.kt`: `anySupported`.
- `DetailScreen.kt`: the button of a series shows only when at least one episode of the shown season can be downloaded.

## Not changed

Downloads from Xtream and M3U playlists, downloads already stored, the Downloads page.

## Acceptance criteria

1. A series of a Stalker portal has no "Download" button.
2. A series of an Xtream or M3U playlist has it as before.

## Risks

- None known. Downloading from Stalker portals would be a new feature and is not part of this.

## Documentation

CHANGELOG, B-819, T496.

## Test results

See the pull request.

## Status

Done, waits for the maintainer (visible change).
