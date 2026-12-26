# T-601: windows and the cursor

## Goal
Repair lost or wandering cursors (S19-02, S19-03, the reminder card, points from T-576, T-577, T-579, and S8-28). The windows look as
before, Back closes them as before. Phone and tablet: windows are drawn as before, no cursor, touch as before.

## Affected files
`RemoteUi.kt`, `EpgPicker.kt`, `LiveTab.kt`, `LiveQuality.kt`, `Profiles.kt`, `PlayerLive.kt`, `PlayerGuide.kt`, `LiveTimeshift.kt`,
`HomeScreen.kt`, `HomeParts.kt`; new `FavCardRowLogic.kt`, `FocusRetryLogic.kt`, `FavCursorLogic.kt`, `PausedReconnectLogic.kt` and their tests.

## Repairs (TV)

| Key press | Cursor was | Cursor is now |
|---|---|---|
| Arrows in "Phone search", "Choose TV guide", list name window | could move to the page behind, OK acted there | stays in the window |
| Arrows or OK while one of these is open over the player | the player could take the cursor back | stays in the window |
| Arrows in "Who's watching?" opened from the header | could move to the menu or page behind | stays in the picker |
| Back / "Close" / choice in those three windows | in the menu | on the element that opened the window |
| Back or a choice of the same profile in the picker | in the menu | on the "Profiles" button in the header |
| Back or "Close" on the reminder card, or its time running out, cursor on the card | in the menu | where it was when the card came |
| The same, cursor moved away from the card before | stays | stays |
| Reminder card appears while the page cannot give the cursor at once | card never got it (one try) | card gets it (repeated for 0.6 s) |
| "Move to top" of a favorite movie or series far down | on the old place (another title) | on the moved card, page at its row |
| Player channel list, favorites: "Remove from favorites" in the channel menu on the last row | pill "All" | row above (only row: pill "Favorites") |
| TV guide: OK on a category while the grid is scrolled away | nothing | on the channel row of the grid |
| Player: live channel paused, Home, back after more than 8 s (no cursor point) | playback started | stays paused |

S8-28: learned picture qualities are read in the background; rows on screen read theirs again when the values arrive. No limit on the list.

## How
- `PageWindow` (`LiveTab.kt`): on TV the shared `AppDialog` (no extra dim, no window animation), on touch the content in the page as before.
- The profile picker stays in the page (a window would cover the menu that is drawn over it, S19-04, which is not part of this task):
  its group refuses to let the cursor out.
- `CursorPlace` (`LiveTab.kt`): for the two cases without a window, remembers the focused element by its id and asks it again.

## Test results
- Robolectric on the real code (throwaway tests with `docs/redesign/tools/shots.sh`, not in the repository): "Phone search" and
  "Choose TV guide" from a Live TV card (cursor stays in the window under arrows, Back returns to the card); profile picker from the header
  (arrows stay, Back returns to "Profiles"); `ReminderCard` in a test page (Back, "Close", moved away); "Move to top" of the far favorite
  movie with the fix (cursor on the moved card) and without it (stays on the old place).
- Not run on the real screen: list name window, windows over the player, channel menu removal, guide OK, paused reconnect, S8-28, phone.
- Whole suite `testDebugUnitTest` with `assembleDebug`: 4442 tests, 0 failed, 2 skipped. `ui-check`, `focus-check`, `untranslated-check` clean; `protected-check` against `origin/dev`: no change.
- `behaviour-check`: one marker of an older entry changed on purpose (guide OK), see "Texts for the shared files".

## Risks
- A window on TV takes the keys: colour keys and other keys the activity handles do nothing while one is open.
- Over the player a window now takes the window focus. Not device tested.
- Portal channel whose new address is opened by `PlayerScreen.kt` itself (no buffer): a paused viewer can still be started (file not in this task).

## Left out
- S21-08 (unused code), as ordered.

## Texts for the shared files

### CHANGELOG.md
- TV: "Phone search", "Choose TV guide" and the list name window now keep the cursor; OK no longer acts on what is behind them. After closing, the cursor is back where it was (T-601, B-881). Not device tested.
- TV: the profile picker opened from the header keeps the cursor, and after the picker or a reminder card closes the cursor returns to its place (T-601, B-881).
- TV: "Move to top" of a far favorite movie or series takes the cursor with it; removing the last favorite through the channel menu keeps the cursor in the list; OK on a TV guide category works when the grid is scrolled away (T-601, B-881).
- Player: a paused live channel stays paused when it is reconnected, for example after a short visit to the home screen (T-601, B-881). Not device tested.
- Live TV: learned picture qualities are read in the background (T-601, B-881).

### docs/BEHAVIOUR-REGISTER.md
### B-881 Windows keep the cursor and give it back (T-601)

- Expected: on TV the cursor stays inside "Phone search", "Choose TV guide", the list name window and the profile picker; after closing, it is where it was before (also after the reminder card). Phone and tablet as before. A paused live channel stays paused after a reconnect.
- Marker: `internal fun PageWindow(onClose: () -> Unit` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `PageWindow(::close)` in `app/src/main/java/com/ipvio/stream/RemoteUi.kt`
- Marker: `PageWindow(::close)` in `app/src/main/java/com/ipvio/stream/EpgPicker.kt`
- Marker: `focusProperties { onExit = { cancelFocusChange() } }.focusGroup()` in `app/src/main/java/com/ipvio/stream/Profiles.kt`
- Marker: `if (held) place.giveBack()` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `FollowMovedCard(favLive.size, byId, states[tab])` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `keepingPlay({ player.playWhenReady }` in `app/src/main/java/com/ipvio/stream/LiveTimeshift.kt`
- Test steps (**not device tested**, Fire TV first): 1. Live TV, cursor on a channel: menu > "Phone search", press arrows and OK, then Back: only the window reacts, the cursor returns. 2. Channel menu > "Choose TV guide", Back: same channel. 3. "New channel list": keyboard, "Save" and "Cancel" work, Back closes with one press. 4. The same three over the player. 5. Two profiles, header > "Profiles": arrows stay in the picker, Back returns to the button; a profile with a PIN still asks. 6. Set a reminder, wait for the card: "Close" and Back return the cursor. 7. Favorites with many movies, a far one, long OK > "Move to top". 8. Player, live channel with "Rewind live TV", pause, Home, return after 20 s: still paused. 9. Phone: the windows open and close by touch as before.

Changed marker of an older entry, B-234 (the line `... else runCatching { focus.requestFocus() }` in `PlayerGuide.kt` is now two lines). Replace it with:
- Marker: `else jumpScope.launch { askAfterScroll({ focusGranted(focus) }` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`

### docs/TESTING.md
| T481 | Windows and cursor (T-601): `FavCardRowLogicTest`, `FocusRetryLogicTest`, `FavCursorLogicTest`, `PausedReconnectLogicTest`; windows, picker, reminder card and "Move to top" checked once with Robolectric on the real code. Device steps: B-881 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-601 (B-881, TESTING T481): windows keep the cursor and give it back, four smaller cursor points, paused reconnect, S8-28. Open: device test; DESIGN.md should name `PageWindow` (file not in this task); S21-08.

## Status
Done in code, not device tested.
