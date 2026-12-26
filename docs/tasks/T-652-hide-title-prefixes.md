# T-652: Hide prefixes before titles

Status: implemented, **not device tested**. Approved by the maintainer on 26 Dec 2026 ("only the prefixes in front of titles").

## Goal

Names such as "NF - Title" or "DE-DV - Title" show without the prefix; the user can add prefixes the app does not recognise.

## Decisions

- Display only. The stored title stays, so ids, favorites, history, search and TMDB matching do not change. Sorting A-Z therefore
  still follows the stored name.
- Off by default. Letter case is not changed.
- Before a bar any tag is hidden; before ":", " - " or a bracket only known tags.

## Not covered

Player, TV guide, downloads, multi view labels and toasts show the stored name. The player is a protected area; changing it needs a
separate decision.

## Affected files

New: `TitlePrefixLogic.kt`, `TitlePrefix.kt`, `DictT652.kt`, two tests. Changed: `Store.kt`, `SettingsHub.kt`,
`SettingsResetLogic.kt`, `BackupCheckLogic.kt`, `Lang.kt` and the screens that draw a title.

## Manual test steps (Fire TV or Android TV)

1. Settings > Genres & categories > "Clean up titles": switch on.
2. Movies, Series, Live TV, Home, a title page, search: names without "DE |" or "NF -".
3. "CSI: Miami" and similar keep their name.
4. A prefix that is still shown: type it into the field (commas between several); it disappears.
5. Favorites, "Continue watching" and history are unchanged; switch off: full names again.
6. Settings search "prefix" finds the switch.

## Test results

- `testDebugUnitTest assembleDebug`: successful, 4,810 tests, 0 failed, 3 skipped, debug APK built.
- behaviour-check (0 missing), ui-check, focus-check, untranslated-check: clean.
- **Not device tested.**
