# T-475 Settings: texts in their boxes, equal tiles, search with X (feedback 2, G6)

## Goal
`docs/redesign/FEEDBACK-2.md`, G6: it must be clear which field or setting a text belongs to; all overview tiles the same size with a better place for "Reset all", "Donate" and "About"; the settings search can be left with an X or Back.

## Affected files
`SettingsHub.kt`, `SettingBox.kt` (new), `SettingsSearchLogic.kt` (new), `SettingsExtra.kt`, `LiveSettingsUi.kt`, `NetSettings.kt`, `VpnSettings.kt`, `BackupUi.kt`, `DriveUi.kt`, `DownloadUi.kt`, `DiscoverSettingsPage.kt`; tests `SettingsGroupsTest.kt`, `SettingsSearchLogicTest.kt`; register B-595 to B-598, DESIGN.md, CHANGELOG.

No new text, no new translation, no stored key changed, page numbers unchanged.

## Button placement (short shape)
Header beside the search: crowds the title line and puts a destructive button next to the field the user types in. Bottom right in the last row: takes no extra height (the row exists for "Diagnostics"), is away from the daily tiles, and "Reset all" keeps its red outline and its question. Chosen: bottom right.

## `Hint(` calls
| Where | Before | Now |
|---|---|---|
| Language & region: language, time zone | under the row | inside the row |
| Parental: PIN | under the buttons | box with state and buttons |
| General: autostart permission | under the buttons | box with the permission row |
| General: start page, device performance | under the row | inside the row |
| General: start channel | loose text | inside the switch "Play last channel"; a chosen channel has a box with its remove button |
| Memory: cache note / history note | under rows / buttons | under the tab bar / box with the buttons; each cache area is a box |
| Player: intro database note | on the network tab | top of "Intro and next episode" |
| Player: clock, buffer, retries, frame rate, sources, sound output, dead links | under the row | inside the row |
| Player: extra picture | under the rows | under the tab bar |
| Audio: subtitles, sound levelling | under the group | inside "Subtitles" / "Sound levelling" |
| Subtitle style | loose chips and text | one box per chip group, the edge text in "Edge" |
| Genres: automatic genres | under the switch | inside the switch |
| Live TV: preview, channel rows, buffer, recordings, reminders | under the row | inside the row |
| Live TV: guide address, guide fix, favorites, channel lists, archive | loose | boxes |
| Profiles: PIN and switching notes | under buttons / switch | under the heading |
| API keys | loose columns | one box per service; save note in a box with the buttons |
| MDBList lists | under the field | box with field, lists and buttons |
| Diagnostics, VPN phone import, backup buttons, undo, Drive password | under buttons / field | box |
| Discover: missing key, reset profile, clear history | under rows / buttons | inside the switch / one box per action |
| About, update, reset all, "Reset this page" | loose | box or under the heading |
| Unchanged: group texts directly under a heading or tab bar (DNS moved into its row), Sports Hub settings, filter tabs, import list, donate, player buttons, restore from Drive (already a panel), studio pages, dialogs, setup | | |
| Playlists (after G7 was done): login note, key store warning | at the end / above the heading | under "My playlists" |
| Playlists: reload from scratch, content languages | under the button / loose | box with its button ("Open content languages" moved up from below "Series") |
| Playlists: update plan, last and next update | under the last row | inside the row "Update playlist" |

## Acceptance criteria
As G6.

## Risks
- The overview measures all rows to one height (intrinsic height); only on this page.
- A box scrolls itself into view when it has the cursor, only up to half the screen height.
- The cursor moves over new positions (small buttons, X): check with the remote.

## Test results
See the report of the session: `testDebugUnitTest`, `assembleDebug`, behaviour-check, ui-check, focus-check, untranslated-check, protected-check.
Drawn (Robolectric): overview, search with hits and every key path to and from the X, all sub pages, player tabs, large text, German, Ukrainian, weak device, phone landscape.
**Not checked:** device (Fire TV, phone), on-screen keyboard with Back, Google Drive tab (no credentials in this build), phone held upright, tablet.

## Status
Done, not device tested.

## Found, not changed
The settings search compares only the German labels and keywords; in other languages "Card size" finds nothing (already so before).
