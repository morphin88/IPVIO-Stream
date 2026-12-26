# Final review B: screens and player

Reviewed: `git diff origin/dev...origin/audit/night-2026-12-24 -- app/src/main`, head `63a19da`, screens and player half.

## Result

**No confirmed defect** in the first pass. One low note was then fixed on request of the coordinator (league page reload,
see below).

Looked for: duplicate lazy keys, index errors, use after release, players or connections left open or opened twice,
endless loading, lost or jumping cursor, wrong remembered keys, heavy work while composing, unintended visible changes,
and two tasks changing the same function.

## Files read (diffs, with more of the file where needed)

- Player: PlayerScreen, PlayerLive, PlayerGuide, PlayerControls, PlayerArchive, the player and live `*Logic` files,
  PlayerStream, PlayerUaHttp, LiveSync, LiveMerge/LiveSync logic, LiveTap, LiveTimeshift.
- Screens: MainActivity, HomeScreen, HomeParts and Home logic, SearchScreen and search logic, BrowseScreen and browse
  logic, CategoriesScreen, Dropdown, Header, Sidebar, Ui, SettingsHub, SettingsReset.
- Live TV: LiveTab, Live, LiveBundle, LiveGenre, LiveNow, LivePreview, LiveSettingsUi, list logic, MultiView, DualView.
- Detail: DetailScreen, CastUi, PreviewRow, TrailerPreview and their logic. Discover and smart categories.
- Sports screens, watching, alerts and their logic.
- Billboard*, Look, KeyLook, KeyPad, Visuals, Components, EpgPicker, ChannelSearch, GuideSearch.
- DownloadUi, DriveUi, BackupUi, ListImportUi, VpnSettings, AddPlaylistScreen, AddPlaylistRestoreUi.

## Fixed afterwards

**Low: league page reloaded scores while unseen** (`SportLeague.kt`). With a running game the page asked the score service
again while it lay under another page or the app was in the background. The next reload now waits until the page is on top
and the app is visible; the first load is as before. Rule `SportGamePageLogic.reloadNow`, test in
`SportGamePageLogicTest`, register B-874. The schedule page reload and the hub feed are older than this audit and unchanged.

## Second look: the code around the diff

| File | Looked for | Result |
|---|---|---|
| `PlayerScreen.kt`, `PlayerLive.kt` | every way out releases player and connection, no second stream | Exit stops, keeps or releases the player and lets go of the live buffer; a pending portal request ends with the page. `PlayerLive.kt` holds no player (banner and channel list only). Second picture releases its player. One older point below. |
| `LiveTap.kt` with `LiveTimeshift.kt` | one connection per channel, closing | A channel change releases the old buffer before the new one; the same portal channel reuses its buffer; closing cancels the call. No defect. |
| `LiveSync.kt` | (Google Drive list sync, holds no player) stuck or lost merge | A cancelled or failed merge stays marked and is tried again; writing happens only on unchanged lists. No defect. |
| `SportWatch.kt` | stuck "searching", stale channels after a playlist change | No defect. |
| `HomeScreen.kt` | empty for ever after a cancelled build | No: a cancelled build frees the lock, the new inputs start their own build, and the previous rows stay until it is done. |
| `SearchScreen.kt` | endless "Searching …", wrong kept index | No defect from this audit. If the index cannot be built for lack of memory in memory mode, the text stays at searching, as on `dev`. |

**Older than this audit, not changed:** with the live buffer on, going to the background releases the player after 8 s,
but the buffer keeps its provider connection until the player page is left (`PlayerScreen.kt`, `releaseRun`; same on `dev`).
At a provider with one stream another device cannot play meanwhile. Stopping it would change what rewind offers after the
return, so it needs a decision of the maintainer.

## Notes (no change made)

| Severity | Note |
|---|---|
| Low | If building the sports word index fails for lack of memory, the on-screen channel lookup may show no name matches (`SportWatch.kt`). Theoretical, not reproduced. |

## Differences a user can notice against `dev`

All read as intended repairs.

- Live: a channel that never gets ready offers "Try again", "Previous channel" and "Back" from the third round while it
  keeps retrying (B-823); Simple Mode then shows its "channel not available" screen. After many ended streams the buttons
  appear with "The provider has stopped sending data." Portal channels get a new address on reconnect.
- Player: the video quality panel scrolls on TV; "Open externally" uses the resolved address; record is ignored until the
  portal has answered after a channel change; returning to the app goes live, or stays put when rewound.
- Second picture and multi view pause in the background and reopen ended streams; multi view keeps the screen on.
- Home and history: private titles are hidden from history, continue watching, startup and colour keys.
- Favorite channel cards are one list entry per row; the running programme on cards, banner and panels updates every minute.
- Search: Up from the number row with nothing above stays; Down from category tiles goes to results; the cursor stays on a
  result row when hits are added.
- Movies and Series: another category starts at its first title; language choices are recounted when the index arrives.
- Settings: category counts come from the whole database; category rows appear in steps; the cursor leaves a button that
  disappears; "Reset" of the design also resets the background; the recordings section appears after the folder is read;
  the app language shows the chosen value at once.
- Sports: channel buttons stay on game cells while the guide changes; channel names can appear a moment later; open league
  and game pages update running games; the cursor stays on a game when the list shifts.
- Downloads and backup: a move or restore finishes and restarts the app even after the page is left; a batch of episodes
  that was fully refused shows the reason instead of a count.
- Add playlist: a saved address keeps its backup servers and identifier unless they are changed.
- Detail and person pages: cursor handling while loading; ratings are asked once.
- Trailers: no crash without WebView; automatic trailers pause for 10 minutes after a failure.

## Not judged without a device

Focus and cursor behaviour, reconnect and buffer timing, provider connection limits, TV performance and memory,
background behaviour of the second picture and multi view.

## Checks run

After the league page fix: `testDebugUnitTest` 4490 tests, 0 failures, 0 errors, 2 skipped; `assembleDebug` successful;
behaviour-check (2155 markers, 0 missing), ui-check (0 over baseline), focus-check (0 findings), untranslated-check
(0 findings). No device test.
