# T-590 A held Menu key acts once; menus always have a cursor; less work while drawing

Findings S13-01, S13-04, S13-05, S13-07, S13-09, S13-10, S13-15, S13-16, S13-17 and S13-20 (`docs/audit/stage-13-shared-ui.md`).

## Goal
Holding the Menu key removes one title from "Continue watching", not one after the other. Look, texts and keys stay as they are.

## Findings, checked in the code
| ID | Holds? | Result |
|---|---|---|
| S13-01 the Menu key acts on every key repeat | yes, shown with the real modifier (see Test results). Whether a remote repeats Menu depends on the remote | fixed for all users of `favKeys` and `menuKeys` |
| S13-04 menu and PIN pad ask once for the cursor | yes for a choice past the end; the row that is not laid out yet is **unverified** | fixed in both; the reminder card is in `LiveTab.kt` (see Not done) |
| S13-05 the player's times go through the dictionary | yes, three places | fixed |
| S13-07 each screen measures the labels of the sidebar again | yes | fixed |
| S13-09 loading placeholders compose their page in every frame | yes, two callers | fixed |
| S13-10 the deep accent is worked out for each focused element | yes | fixed |
| S13-15 the marked header tab survives leaving the area | yes | fixed |
| S13-16 a language change reads the dictionary on the main thread | yes | fixed |
| S13-17 the playlist choice per section can be read half loaded | yes | fixed |
| S13-20 a constant pattern is built for each placeholder | yes | pattern fixed; `String.format` of the rating badge is in `Components.kt` (see Not done) |

## Change
1. **Menu key (S13-01).** Only the press itself (`repeatCount == 0`) acts. The repeats are still consumed, so nothing else reacts to them. A long OK is
   unchanged: it acted once, on release.
2. **Cursor (S13-04).** The menu and the PIN pad ask at once, as before, and when that fails again until the row is laid out (`focusSoon`). A choice
   past the end of the list puts the cursor on the last row; before, no row was asked for it.
3. **Times (S13-05).** `raw = true` at the elapsed time, the remaining time and the bubble of the timeline.
4. **Sidebar (S13-07).** The width of the longest label is kept for the last combination of density, font scale, text size, language and system font.
5. **Placeholders (S13-09).** `shimmerColor()` hands on the state of the pulse, and `SkeletonBox` reads it while drawing. The callers did not change.
6. **Deep accent (S13-10).** Worked out once per accent.
7. **Header tab (S13-15).** The mark knows its area. The sidebar, which every screen has, reports the area shown; another area drops the mark.
8. **Language (S13-16).** The choice is stored at once. The dictionary is read by a thread, then the texts change. The last of several choices wins.
   The language list of the phone remote shows the chosen language also while the dictionary is read.
9. **Playlists per section (S13-17).** One complete map is published; a second reader waits for the first read.

## Affected files
`Keys.kt`, `Dropdown.kt`, `KeyPad.kt`, `PlayerControls.kt`, `Sidebar.kt`, `Ui.kt`, `KeyLook.kt`, `Header.kt`, `General.kt`, `AreaSource.kt`,
`Visuals.kt`; one value in `RemoteMore.kt` (allowed by the coordinator; routes, parameters and answer format as before). New: `MenuKeyLogic.kt`,
`OptionMenuLogic.kt`, `HeaderReturnLogic.kt`, `LastValueLogic.kt`, `LangSwitchLogic.kt`, `SectionChoiceLogic.kt` and their tests, `PlayerTimeTextTest.kt`.
No stored key, no text.

## Risks
- After choosing a language the old texts stay for as long as the dictionary is read; before, the screen stood still for that time.
- Leaving "All movies" with a colour key straight to "Movies" still puts the cursor on the tab, like Back: the area is the same.

## Not done
- The reminder card asks for the cursor once (`LiveTab.kt:1026`), and `RatingBadge` formats its number each time (`Components.kt:188`): both files were not
  part of this task. `focusNowOrSoon` in `Dropdown.kt` can be used for the card.
- The labels of the sidebar are measured without the chosen font (S13-08): a visible change, for the maintainer.

## Test results
- `testDebugUnitTest`: 4,199 tests, 0 failed, 2 skipped, 22 of them new. `assembleDebug`: successful.
- Temporary Robolectric test with the real `favKeys` and `OptionPopup`, on the code before and after (not kept, Robolectric is no dependency of the project):
  Menu held for 21 key events on a row of six titles left none before, five after. A menu with choice 10 of 3 rows: cursor on row 1 before, on the
  last row after. A menu of 40 rows with choice 31: on its row in both. The finding expected no cursor at all in the second case; there the system
  put it on the first row.
- Pictures before and after (Home, Movies, Downloads, player, live, channel list, right to left, movie page, PIN pad, menu, empty title list): equal except for
  programme times, the clock and the angle of the loading circle. One picture was taken during a movement; taken again at rest it is equal.
- `behaviour-check` 0 missing, `protected-check` no change, `ui-check` 0 over baseline, `focus-check` 0, `untranslated-check` 0.
- Not proven: whether remotes repeat the Menu key; a row that is not laid out yet; the two ways out of an area with the real app (header tab); the language
  change on a device; any gain in speed (nothing was measured).

## Status
Done in code, device test open.

## Texts for the shared files

### CHANGELOG.md
- Remote (T-590, B-870): holding the Menu key acts once. Before, it could remove one title after the other from "Continue watching", the last searches or the recent channels, and switch a favorite or the "Watched" mark on and off. Not device tested.
- Menus (T-590, B-870): a menu and the PIN pad ask for the cursor again when their rows are not on screen yet, and a menu whose choice no longer exists starts on its last row. Not device tested.
- Header (T-590, B-870): after leaving "All movies" or "Categories" with the Home key, a colour key or the phone, a later visit of the area starts in the content, not on the tab used before. Not device tested.
- Speed (T-590): changing the language reads the texts in the background instead of holding the screen; the player's times, the loading placeholders, the sidebar and the focus colour do less work. Not measured on a device.
- Playlists per section (T-590): the choice can no longer be missed when two parts of the app read it at the same moment.

### docs/BEHAVIOUR-REGISTER.md
### B-870 Menu key held, cursor in menus, header tab, language change (T-590)

- Expected (Menu key): one press, however long, does one thing on cards and rows: one title leaves "Continue watching", one favorite changes, one menu opens. Its repeats do nothing.
- Expected (menus): every menu with rows and the PIN pad have a cursor as soon as they are on screen: on the chosen row, else on the first one; on the last one when the choice is past the end.
- Expected (header): Back from "All movies", "Top rated", "Recently added" or "Categories" puts the cursor on that tab. When another area was shown in between, the area starts in its content.
- Expected (language): the choice is stored at once; the texts change when the dictionary was read in the background. Several quick choices: the last one counts. The phone shows the chosen language.
- Marker: `if (MenuKeyLogic.acts(e.nativeKeyEvent.repeatCount)) onMenu()` in `app/src/main/java/com/ipvio/stream/Keys.kt`
- Marker: `val startRow = OptionMenuLogic.startRow(selected, options.size)` in `app/src/main/java/com/ipvio/stream/Dropdown.kt`
- Marker: `LaunchedEffect(Unit) { focusNowOrSoon(start) }` in `app/src/main/java/com/ipvio/stream/KeyPad.kt`
- Marker: `LaunchedEffect(tab) { HeaderFocus.mark.areaShown(tab) }` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `langSwitch.start(v, prepare = { I18nCore.prepare(li) })` in `app/src/main/java/com/ipvio/stream/General.kt`
- Test steps (**not device tested**, Fire TV first, with a remote that has a Menu key): 1. Home, "Continue watching" with at least four titles: hold Menu for three seconds. One title is gone, the cursor is on the next one. 2. Hold Menu on a movie card: it is a favorite once, not flickering. 3. Movies, "All movies", Back: the cursor is on the tab. Again "All movies", then the Home key, open the app, go to Movies with a colour key or the tile: the cursor is in the content. 4. Settings, "Language & region", "App language": choose another language, then a third one quickly: the third one is shown, the cursor stays on the row. 5. Open the sort menu and the PIN pad: the cursor is there at once.
- Status: JVM tests for the decisions; **not device tested**.

### docs/TESTING.md
| T470 | Menu key, menus and shared UI (T-590): `MenuKeyLogicTest` (a held key removes one title), `OptionMenuLogicTest` (start row, choice past the end, empty menu), `HeaderReturnLogicTest` (same area keeps the tab, another one drops it), `LangSwitchLogicTest` (read first, last choice wins, reset, failed read), `SectionChoiceLogicTest` (a second reader during the first read, read once), `LastValueLogicTest` (deep accent of 300 colours as before), `PlayerTimeTextTest` (no language changes a time). Device steps: B-870 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-590 Menu key, menus, header tab, language change (B-870, TESTING T470): done in code. Open: device test, first holding the Menu key in "Continue watching". Left over: cursor of the reminder card (`LiveTab.kt:1026`), number format in `RatingBadge` (`Components.kt:188`).
