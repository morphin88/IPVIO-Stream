# T-178 – Archive page as its own sidebar entry

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Plan, mockup and the small player entry approved by the maintainer.

## Goal
Past shows (catch-up) without first opening a channel in the player: channels with archive, days, shows, description, OK plays.

## Affected files
- New: `ArchiveLogic.kt` (days, names, minutes), `ArchivePage.kt` (UI), `ArchiveLogicTest.kt`.
- `MenuLogic.kt` (`ARCHIVE = 12`, `COUNT = 13`, default order and hidden), `Store.kt` (`MENU_LABELS`, one-time step `menu_ver` 3 hides the entry for existing installs), `Sidebar.kt` (icon), `MainActivity.kt` (two more list states), `HomeScreen.kt` (page branch), `LiveTab.kt` (`ChannelLogo` internal).
- Player entry (protected area, smallest possible): `Nav.kt` (`AppNav.archiveShow`), `PlayerScreen.kt` (one `LaunchedEffect` that calls the existing `playArchive`). No change to the playback logic.
- Tests: `CoreLogicTest`, `Round17Test` (new menu size), `ArchiveLogicTest`.

## Storage
`menu_order` and `menu_hidden` gain the id 12; `menu_ver` becomes 3. Existing values stay valid (parse inserts new ids before Settings); the new id starts hidden.

## Risks (unverified)
- The player opens live first, then switches to the show (a short live picture).
- Focus behaviour of the page (landing from the sidebar, Right from channels, Up to the days) needs a device test.
- Channels without programme data show "Kein Programm bekannt".

## Tests
`ArchiveLogicTest`, `CoreLogicTest`; manual steps in B-179. Gradle not run.
