# T-713 – Automatic reminders, own servers tab, football field switch

## Goal

Feedback of the maintainer's first test: the term "reminder word" is not understood, the functions for own servers are hard to find, and the football field needs a switch of its own.

## Changes

- Wording "Automatic reminders" and "Remind automatically …" (`DictT713.kt`, `SettingsExtra.kt`, `LiveSettingsUi.kt`). Holding OK now asks: the name of the programme or an own one.
- `WatchListLogic.kt`: a title longer than 60 characters is cut between words. Before, half a word was saved and nothing was found.
- Tab "Own servers" under Settings > Playlists (`SettingsTabLogic.kt`, `SettingsHub.kt`), with search entries.
- Switch "Football field", on by default, new key `field` in `ipvio_sportset` (`SportHubPrefs.kt`, `SportSettings.kt`, `PlayerMenuLogic.kt`, `PlayerScreen.kt`, `SportMatch.kt`, reset and backup).

## Not changed

Stored reminder names (`ipvio_watchlist`), "Hide results", the player apart from one menu row, manifest.

## Acceptance criteria

B-1111 and B-1123.

## Risks

The replaced German keys were never released, so no user has them.

## Documentation

CHANGELOG, BEHAVIOUR-REGISTER, SETTINGS, IPTV, PRIVACY, TESTING, WEBSITE.

## Test results

`WatchListLogicTest` locally; the rest in CI. Not device tested.

## Status

Open decision: the quick settings of the Sports Hub already hold the maximum of 7 rows (DESIGN.md, T-387); the field switch needs either the place of another row or a changed rule.

Implemented on the maintainer's request; device test open.
