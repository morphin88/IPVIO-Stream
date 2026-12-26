# T-568 Live TV follows the time and the guide, looks lists up once, keeps the cursor

Findings S8-14, S8-15, S8-17, S8-19, S8-24, S8-25, S8-26 (`docs/audit/stage-8-live-guide.md`).

## Goal
"Now" and "next" in Live TV are right while the cursor rests. Less work on the main thread. The cursor is on the last channel after the
player. Look, texts, order, focus path and keys stay as they are.

## Findings, checked in the code
| Finding | Holds | Decision |
|---|---|---|
| S8-14 stale programme | yes, reproduced with the real screen under Robolectric | fixed |
| S8-15 whole lists as key | yes, but with less effect since T-549: an equal list stays the same object | fixed in `LiveTab.kt` (3 places). `ArchivePage.kt` left out, see "Not done" |
| S8-17 refused focus counts as success | the code is wrong; a lost cursor could **not** be reproduced: the old code passed the same four steps under Robolectric | fixed as a safeguard |
| S8-19 recordings read while composing | yes | fixed |
| S8-24 lists of ids for a search | yes | fixed |
| S8-25 own lists resolved at every recomposition | yes, for the row and for the open list | fixed |
| S8-26 cursor after the player | yes, reproduced in three cases | fixed |

## Change
- **S8-14:** new `LiveClock.kt`, rules in new `LiveProgramLogic.kt`. One clock for the screen, not one per row: it ticks just after every
  full minute and when another guide is loaded, only while the app is in front. Rows on screen and the large panel look at each tick:
  - A row reads its programme again when the running show is over or the guide changed. In between nothing is read or asked for.
  - An empty row waits for a new guide; it does not ask every minute.
  - A failed query after the end of a show does not take away the coming shows that are already there.
  - A row with a programme works out the running show and its progress line once a minute. A row without one is not drawn again.
- **S8-15:** `IdentityKey` for the channel search, the row keys of own lists and "Recently watched" on the start page.
- **S8-17:** the request counts only when it was granted, in four places, see below.
- **S8-19:** folder and info files are read on `Dispatchers.IO`; the last result of the session shows meanwhile.
- **S8-24:** `seenAs` in new `LiveListLogic.kt`: the list is looked through without building a list of its ids.
- **S8-25:** `OwnListItems`: looked up once per own list and channel list, again after the list was changed. It no longer builds the index
  of all channels on the main thread when that is not ready: one pass that keeps only the wanted channels.
- **S8-26:** the last channel is looked for again when the list or the genre rows change, and as a quality version of a row. Only for 20 s,
  only without a key press since, not on touch. The first list is handled as before.

## Focus repairs
| Key press | Where the cursor was | Where it is now |
|---|---|---|
| Back in the player; the channel came from a genre row whose rows were not ready | on "Start", which also changed the category | on the channel in its genre row |
| Back in the player; another quality version of the row was played | on the quick settings button, list at the top | on the row that stands for the channel |
| Back in the player; category with more than 300 channels, versions not bundled yet | on the quick settings button, list scrolled to other channels | on the row that stands for the channel |
| Up on the first or Down on the last row: channels, categories, TV guide | could stay on a row that is no longer visible (**from the code, not reproduced**) | on the last or first row; a refused request is tried again for up to 0.6 s, as was intended |
| OK on "Now" in the TV guide | could stay on the button (**from the code, not reproduced**) | on the channel that plays |

## Affected files
`LiveTab.kt`, `LiveNow.kt`, `LiveSettingsUi.kt`, `PlayerGuide.kt`; new `LiveClock.kt`, `LiveProgramLogic.kt`, `LiveListLogic.kt`; new tests
`LiveProgramLogicTest.kt`, `LiveListLogicTest.kt`.

## Risks
- When a show ends, up to about ten rows ask the provider at the same time, if their programme does not come from a guide file. That is
  the same as opening a page of the list; at most 6 requests run at once (`EpgNet`).
- A show that ends between two full minutes changes on screen up to a minute late.
- The first time in a session the recordings in Settings appear a moment after the page. No "0" is shown meanwhile.
- After a deleted recording its row goes when the folder has been read again, not in the same frame.

## Not done
- `ArchivePage.kt:58` still has the whole list as key (S8-15). The file is not part of this task.
- The channel list of the player (`PlayerLive.kt:360`) loads the programme of a row once, too, as Live TV did. Not part of the finding.
- Back in the guide does nothing when the chosen category is scrolled out of its column (`PlayerGuide.kt`, `backStep`): the refused
  request counts as success there as well. Possible after "Now" chose another category. Seen in the code only; a repair would have to
  scroll the column, which is more than this finding.
- The storage choice in Settings > Live TV asks for the free space at every recomposition, on the main thread.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,117 tests (17 new), 0 failed, 2 skipped; debug build ok.
- **Real screens under Robolectric** (throwaway test on `docs/redesign/tools/shots.sh`, not in the repository), the same steps on the old
  and the new code. The programme is invented, nothing plays:

  | Step | Old | New |
  |---|---|---|
  | Guide data arrives while the cursor rests | rows and panel stay empty | filled |
  | The running show ends while the cursor rests | rows and panel keep the old show | next show, new times |
  | Back to a channel of a genre row, 30,020 channels, rows not ready | cursor and category "Start" | cursor on the channel |
  | Back after another quality version | quick settings button | row of the channel |
  | Back in a category with 1,200 entries | quick settings button, list at other channels | row of the channel |
  | Up on the first row, then Down: channels, categories, guide | works | the same |
  | Delete a recording in Settings | row goes, cursor on the next one | the same |

- **Pictures** old and new of Live TV (TV, phone, weak device, large text, 12-hour clock), the TV guide (TV, phone), its search and the
  recordings: apart from the repairs above only the clock, the programme times and the progress and now lines differ.
- protected-check, ui-check, focus-check, untranslated-check and english-check clean. behaviour-check: 1,937 markers, 2 missing, the
  changed markers of B-250 and B-409 (new text below).
- **Not run:** a device, the real player before the return to Live TV, a provider that answers over the network, a USB storage, times.

## Texts for the shared files

### CHANGELOG.md
- Fixed: Live TV keeps "now" and "next" up to date while the cursor rests: when a show ends, the rows on screen and the large panel move on, and rows that were empty fill as soon as the TV guide is loaded (T-568, B-848). Not device tested.
- Fixed: after the player the cursor is on the last channel again, also when it was started from a genre row of a large playlist or when another quality version was played (T-568, B-848). Not device tested.
- Fixed: the jump from the last row to the first and back, in Live TV and in the TV guide, tries again when the row is not ready yet (T-568, B-848). Not device tested.
- Speed: Live TV looks up own channel lists once instead of at every redraw, the way into the channel list and "Now" in the TV guide no longer copy the ids of all channels, and Settings > Live TV reads the recordings in the background (T-568, B-848). Not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
Changed marker of B-250 (`val ownKeys = remember(list, curList != null) ...`), new text:

- Marker: `val ownKeys = remember(IdentityKey(list), curList != null) { if (curList != null) FocusSwapLogic.uniqueKeys(list.map { it.id }) else emptyList() }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`

Changed marker of B-409 (`val back = LiveChanReturnLogic.target(...)`), new text:

- Marker: `val back = LiveChanReturnLogic.target(chanMemo, sel, list.seenAs { it.id })` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`

### B-848 Live TV follows the time and the guide; the cursor returns to the last channel (T-568)

- Expected: with the cursor resting in Live TV, the rows on screen and the large panel change to the next show within a minute after a show has ended, and the progress line moves on. Rows without a programme fill when the TV guide is loaded later or the channel is tied to a guide channel. While the app is in the background nothing is asked for. Back in the player leads to the last channel in the category it was started from, also from a genre row that is not ready yet and when another quality version of the row was played; a key pressed meanwhile keeps the cursor where the user moved it. Up on the first and Down on the last row lead to the other end (channels, categories, TV guide). The recordings in Settings > Live TV are read in the background.
- Marker: `val shows by liveShows(item, clock, restMs = 150)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `val shows by liveShows(c, clock)` in `app/src/main/java/com/ipvio/stream/LiveNow.kt`
- Marker: `owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED)` in `app/src/main/java/com/ipvio/stream/LiveClock.kt`
- Marker: `val i = LiveListLogic.rowOf(list, variantsOf, id) { it.id }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `if (restore.sel in names) { hot = restore.sel; sel = restore.sel }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `if (focusOk(req)) return@launch   // T-568` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `if (focusGranted(req)) return@launch` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `val ownItems = remember(IdentityKey(live))` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `value = withContext(Dispatchers.IO) { Recorder.list(ctx) }` in `app/src/main/java/com/ipvio/stream/LiveSettingsUi.kt`
- Test steps (**not device tested**, Fire TV first): 1. Live TV, cursor on a channel whose show ends in a few minutes, press nothing: rows and panel change to the next show. 2. Clear the app cache, start the app and open "All channels" at once: the rows fill when the guide is loaded, without a key. 3. Large playlist: start a channel from "Movies" or "Sports" in Live TV, press Back: the cursor is on that channel in that category. 4. Hold OK on a channel with several versions, start another quality, press Back: the cursor is on its row. 5. Up on the first channel, then Down; the same in the categories and in the TV guide. 6. TV guide, move far away, press "Now": the cursor is on the running channel. 7. Settings > Live TV with recordings: the list is there; delete one. 8. Press Home in Live TV, come back after a few minutes: the shows are right.

### docs/TESTING.md
| T448 | Live TV programme, lists and cursor (T-568): `LiveProgramLogicTest` (when a row reads its programme again, a failed query keeps the coming shows), `LiveListLogicTest` (row of another quality version, a search without a copy gives the same row and category as with one, own lists looked up once and again after a change, when the cursor may still be set after the player). The screens: device only, steps in B-848 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-568 (B-848, TESTING T448): Live TV follows the time and a guide that arrives later with one clock per screen, own lists are looked up once, the cursor returns to the last channel from genre rows and other quality versions, recordings in Settings are read in the background. Open: every device step of B-848; the points under "Not done" in the task file.

## Status
Done in code, not device tested.
