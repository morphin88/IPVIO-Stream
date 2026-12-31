# T-703 Channel logos from open collections, and own logos (issue #619)

## Goal

Channels without a logo get a suitable one; an own logo per channel.

## Decisions

- One source: iptv-org (`api/channels.json`, `api/logos.json`). It has channel IDs that playlists often use as tvg-id.
- tv-logos and Worldwide TV Logos are not used: per-logo licences with attribution and non-commercial terms.
- Off by default. "Missing only" or "All known channels".
- Match: tvg-id, else cleaned name; a country tag must match; more than one candidate: no logo.
- Own logo by address in the channel menu (the phone keyboard works there). No file upload.
- A broken logo of the provider counts as present with "Missing only" (left open).

## Licence and terms (checked 2026-12-29)

- The API repository `iptv-org/api` is listed under the Unlicense. **The licence of the data repository `iptv-org/database` could not be verified** (web search gave no statement; the hosts are blocked in the build environment).
- The pictures are on third-party servers and are trademarks of their owners. The app hosts none.
- Data format taken from the public API description; **the download was never run**.

## Affected files

`LogoLogic.kt`, `ChannelLogos.kt`, `DictT703.kt` (new); `Epg.kt`, `LiveTab.kt`, `LiveSettingsUi.kt`, `SettingsHub.kt`,
`SettingsReset.kt`, `Backup.kt`, `BackupCheckLogic.kt`, `MainActivity.kt`, `Lang.kt`.

## Acceptance criteria

B-1113.

## Risks

Memory of the two lists on a weak device (parsed as a stream; not measured). Logos of screens that do not use `Xmltv.logoFor` stay the playlist's.

## Documentation

CHANGELOG, PRIVACY.md, SETTINGS.md, BEHAVIOUR-REGISTER B-1113, TESTING T703, WEBSITE.md.

## Test results

`LogoLogicTest` 6 of 6 locally. Rest in CI. Not device tested.

## Left open

Replace logos that fail to load; a credits entry on the About page.

## Status

Implemented; see the pull request.
