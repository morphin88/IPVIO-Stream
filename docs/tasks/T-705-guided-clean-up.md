# T-705 Guided clean-up of a playlist (issue #620)

## Goal

Reduce a large playlist to what the user wants to see, with a preview and undo.

## Decisions

- Built on what exists: hidden categories, quality bundling, hiding of title prefixes, event names (T-700), logos (T-703). No second filter system.
- Live TV only. Countries are read from category names (`CountryTagLogic`); in doubt a category stays.
- "Empty or divider groups": categories that hold only divider lines are hidden. Single divider entries are not touched.
- Started from Settings > Playlists. It is not opened by itself after adding a playlist (the add flow already asks which content to load).
- No public guides page: countries are chosen in the guide settings.
- Undo record per profile (`ipvio_tour`), not in the backup.

## Affected files

`TidyLogic.kt`, `TidyUi.kt`, `DictT705.kt` (new); `SettingsHub.kt`, `Profiles.kt`, `ContentChoiceScreen.kt` (`countryName` internal), `Lang.kt`.

## Acceptance criteria

B-1115.

## Risks

Undo turns a switch off even if the user changed it again in between. Country detection can be wrong; the summary shows the numbers first.

## Documentation

CHANGELOG, SETTINGS.md, BEHAVIOUR-REGISTER B-1115, TESTING T705, WEBSITE.md.

## Test results

`TidyLogicTest` 4 of 4 locally. Rest in CI. Not device tested.

## Left open

Offer after adding a playlist; a page for public guides.

## Status

Implemented; see the pull request.
