# T-701 Reminders set by words (issue #614)

## Goal

Enter a word once and get the existing reminders for matching programmes.

## Decisions

- Shown as "Reminders by word": "Watchlist" already names something else in the app.
- Searched only while the app is open (the guide is only loaded then): after a guide load, a change and every 30 minutes, 20 s delayed, in the background. No network requests.
- Look ahead 6, 12, 24 (default) or 48 hours; at most 5 waiting reminders per word (fixed).
- One reminder per broadcast (title and start), favorite channels first. A deleted one never comes back.
- Hidden categories, private and adult channels are left out. Not in the Kids profile.
- Words per profile, in the backup (`ipvio_watchlist`). Reminders stay shared, as before. Not in live sync.
- Adding from the guide: hold OK on a programme. Short OK is unchanged.

## Affected files

`WatchListLogic.kt`, `WatchList.kt`, `DictT701.kt` (new); `MainActivity.kt`, `SettingsExtra.kt`, `PlayerGuide.kt`, `LiveTab.kt`
(`NameDialog` internal), `Profiles.kt`, `Backup.kt`, `BackupCheckLogic.kt`, `SettingsReset.kt`, `Lang.kt`.

## Acceptance criteria

B-1111.

## Risks

Cost of the search on a weak device with a large guide is not measured.

## Documentation

CHANGELOG, SETTINGS.md, BEHAVIOUR-REGISTER B-1111, TESTING T701, WEBSITE.md.

## Test results

`WatchListLogicTest` 8 of 8 locally. Rest in CI. Not device tested.

## Left open

Adding a word from the search screen.

## Status

Implemented; see the pull request.
