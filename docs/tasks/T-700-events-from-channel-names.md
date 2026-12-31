# T-700 Events and start times from channel names (issue #613)

## Goal

Event channels often have no guide; the provider writes the game and the time into the name. The app shows this as a programme.

## Decisions (made by the implementing session, on the maintainer's instruction)

- Off by default: existing users see no change (CLAUDE.md section 6).
- Names without a zone: a setting "Time zone of channel names", default the app's time zone.
- Ambiguous numeric dates: month first with AM/PM or a US zone, else day first.
- A time alone is not enough: a date, AM/PM, a zone or "@"/"vs" must be there too.
- Assumed length 3 hours. Events older than 6 hours after their end or more than 45 days ahead are ignored.
- The channel name, id and favorites stay. Showing a shortened channel name was left out.
- A real guide entry (XMLTV or Xtream) always wins.
- Original code. The TiviBro reference could not be read in this session (access refused), so nothing is taken from it.

## Affected files

`EventNameLogic.kt` (new), `EventNames.kt` (new), `DictT700.kt` (new), `Epg.kt`, `EpgFull.kt`, `LiveTab.kt`, `LiveLogic.kt`,
`GroupIndexLogic.kt`, `LiveSettingsUi.kt`, `SettingsHub.kt`, `SettingsReset.kt`, `BackupCheckLogic.kt`, `ExtSyncLogic.kt`, `Lang.kt`.

New keys in `ipvio_livetv`: `names_events`, `names_zone` (in the backup and in live sync of settings).

## Acceptance criteria

B-1110.

## Risks

- Unusual name formats are not recognised, or a date is read the other way round.
- "Events by time" walks all channel names in the background; speed on a Fire TV Stick is not measured.
- The phone remote's programme search and the global search list event titles only where they read the guide cache.

## Documentation

CHANGELOG, SETTINGS.md, BEHAVIOUR-REGISTER B-1110, TESTING T700, WEBSITE.md.

## Test results

`EventNameLogicTest`: 8 of 8 passed locally (kotlinc 2.0.21 and JUnit). All other tests and the build run in CI. Not device tested.

## Left open

- Optional "hide event channels with nothing on": not built.

## Status

Implemented; see the pull request.
