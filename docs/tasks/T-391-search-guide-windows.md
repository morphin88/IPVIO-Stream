# T-391 – Redesign: search, TV guide, windows, loading, PIN pad, downloads and the small pages

## Goal
Package 7a of the redesign. The layout of every page stays, every element gets the key look. Package 7b (first start, playlist import) follows in its own session.

## Critique before the change (impeccable critique, from code: 20 of 40)
- About twenty windows were drawn by hand in four variants (glass, plain surface, with and without a line, 6 to 22 dp corners) (P1).
- A dialog starts with the density and the text direction of the system: windows ignored the display size and were not mirrored in Arabic and Hebrew (P1).
- "Delete list" opened a menu with the cursor on "Delete"; from the long-press menu the list was deleted without a question. The question about an unencrypted connection had no cursor and named the risky answer first (P1).
- Several windows had no cursor at all: download notice, quality, episodes, "Watched", phone edit (P2).
- White focus with dark text in search, archive, Discover, guide search and downloads next to new pages; the title of a finished download could be focused without showing it (P1).
- The guide search and the filmography said "No results" while they were still searching or loading (P2). "No downloads." was a dead end (P2).
- PIN pad: digits, Delete and Cancel looked the same; an error had no fixed place (P2).
- Person page: the first tab filled the whole row, "Filmography" was off the screen (found on a picture, P1).
- Loading screen: turning emblem and running streak at once, the number of entries as small grey text (P2).

## Affected files
- New: `AppWindow.kt` (`AppDialog`, `AppPopup`, `WindowCard`, `AskDialog`), `PopupLogic.kt`, `KeyPad.kt`, `KeyPadLogic.kt`, `LoadKeys.kt`, `LoadKeysLogic.kt`, `DictT391.kt` (14 texts in 16 languages); tests `AppWindowSourceTest`, `PopupLogicTest`, `KeyPadLogicTest`, `LoadKeysLogicTest`, `DictT391Test`; `docs/redesign/tools/PartShotTest.kt.txt`.
- Pages: `SearchScreen.kt`, `GuideSearch.kt`, `PlayerGuide.kt` (drawing only), `DownloadUi.kt`, `ArchivePage.kt`, `CastUi.kt`, `DiscoverScreen.kt`, `DiscoverFlow.kt`, `Profiles.kt`, `EpgPicker.kt`, `LoadingOverlay.kt`, `SubSearchUi.kt` (loading and empty text).
- Windows: `Dropdown.kt`, `SectionPlaylistUi.kt`, `PlaylistEditDialog.kt`, `TlsConsentDialog.kt`, `TrailerDialog.kt`, `UpdatePrompt.kt`, `UpdateCard.kt`, `WhatsNew.kt`, `PhoneEdit.kt`, `RemoteUi.kt`, `AppToast.kt`, `LiveTab.kt` (name, delete, reminder), `DetailScreen.kt` ("Watched"), `SettingsHub.kt` (reset), `BrowseScreen.kt` (year), `QuickPanel.kt`.
- Only the shared window frame (density, direction): `Sport*.kt`, `BoomerSettings.kt`, `FitCalibration.kt`, `MultiView.kt`, `AddPlaylistScreen.kt` (big QR code).

## Decisions (maintainer away, recommended solution taken)
- One frame for windows: almost black, hairline, 14 dp corners; menus 9 dp. A window no longer opens with `Dialog` or `Popup` directly, a test guards that.
- Questions: the harmless answer stands first and has the cursor, the other one is red. Both keep their text. New: "Delete list" from the long-press menu asks too.
- No OK key on the PIN pad: four digits submit themselves, an OK key would do nothing. The accent colour of an OK key in the draft is therefore not used.
- The PIN pad is not mirrored in Arabic and Hebrew, like the keys of a remote.
- Loading: the emblem stands still, only the keys move, three steps per second at most. The bar stays where the server names the size. The player keeps its circle until package 8.
- Downloads: the buttons of a row keep their text next to an icon, because "Delete" changes to a confirmation in the same place.
- TV guide: "Search" and "Now" are icon keys with the name below, like the quick settings; date and time are plain text, because they are no button. Titles grew from 13 to 14 sp.
- Search, TV guide and windows look the same on TV and phone, like the Sports Hub.

## Data
No new stored keys, no change of the backup, no change to loading, keys or playback. PIN check and lock-out (`Parental`) untouched.

## Audit after the change (impeccable audit, native; from code and pictures, no device): 17 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Icon keys and PIN dots have a spoken name, the loading sign reports progress, state never by colour alone. Times in the TV guide are 13 sp. |
| Performance | 3/4 | TV guide: colours computed once per guide, one fill per field, no line and no gradient at rest. Loading sign redraws in steps without recomposition. Weak device: no picture behind search and Discover. Not measured on a device. |
| Theming | 4/4 | 16 raw colours fewer, baseline lowered. |
| Conformance | 4/4 | Back closes every window, 48 dp on touch, windows never taller than the screen. |
| Adaptivity | 3/4 | Phone in landscape drawn for search, TV guide, PIN, loading and question. Tablet, portrait and long languages not drawn. |

Harden: every empty or failed state of the pages above says what is the case and what to do next. Polish: clear key of the search fits the field on touch, no empty "Suggestions" heading, letters in place of a missing channel logo in the TV guide.

## Checks
See `docs/redesign/STATUS.md`, package 7a. Not run: device.
