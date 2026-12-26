# Audit stage 19: UX across screens (D-pad paths, Back, lost focus, empty and error states, phone and tablet)

Commit read: `755d389` (branch `audit/night-2026-12-24`). Reading session: no code change, no build, no tests run,
nothing device tested. Every statement about what a device does is therefore **unverified** on a device.

All paths are under `app/src/main/java/com/ipvio/stream/`.

## Scope

This stage has no file list in `stage-files.py`. It was read across screens: Back handlers, pages and overlays drawn
above other screens, what happens to the cursor when they open and close, empty and error states, and whether
every long-OK or Menu action has a touch counterpart.

Read in the parts that matter for these questions: `MainActivity.kt`, `HomeScreen.kt`, `HomeKeepLogic.kt`,
`HomeTouchLogic.kt`, `Sidebar.kt`, `DownloadUi.kt`, `DiscoverScreen.kt`, `DiscoverFlowLogic.kt`, `DiscoverIntro.kt`,
`Profiles.kt`, `RemoteUi.kt`, `EpgPicker.kt`, `LiveTab.kt`, `BrowseScreen.kt`, `CategoriesScreen.kt`,
`SearchScreen.kt`, `DetailScreen.kt`, `ContentChoiceScreen.kt`, `AddPlaylistScreen.kt`, `ArchivePage.kt`,
`SportUi.kt`, `SportHub.kt`, `SportBar.kt`, `MultiView.kt`, `Boomer.kt`, `HomeParts.kt`, `PlayerLive.kt`,
`PlayerScreen.kt` (focus guard only), `Components.kt`, `Keys.kt`, `AppWindow.kt`, `LoadingOverlay.kt`.

**Not read:** every other Kotlin file of the app, and most of each file above. Single screens belong to stages
2 to 18; their findings are not repeated here.

## Findings

0 critical, 1 high, 2 medium, 3 low.

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S19-01 | `DownloadUi.kt:475`; `DiscoverScreen.kt:319-322`; `DiscoverFlowLogic.kt:27-34`; `MainActivity.kt:1129-1130` | Back | high | Back on the Downloads page, and on several states of Discover, leaves the app at once, without "Press Back again to quit" | Back handler on both pages, as on the other pages: content to the menu, menu to Home | low | yes (changes what Back does) |
| S19-02 | `RemoteUi.kt:46-105`; `EpgPicker.kt:44-105`; `LiveTab.kt:802-830`; `Profiles.kt:292` (in-app call `HomeScreen.kt:1491-1494`) | D-pad | medium (**unverified** on device) | Four windows are drawn inside the page and do not hold the cursor: "Phone search", "Choose TV guide", the list name dialog and the in-app profile picker. The D-pad can move to something behind the dimmed or opaque layer, and OK then acts on it unseen | Use the shared window (`AppDialog`, `AppWindow.kt`), or cancel the focus exit of the overlay | medium: Back and start focus of each window must be retested | no, if the look stays |
| S19-03 | `EpgPicker.kt:48`; `LiveTab.kt:780`; `RemoteUi.kt:51`; `LiveTab.kt:1021-1055` | Lost focus | medium (**unverified** on device) | Closing these windows (and the reminder card outside the player) removes the focused element, and nothing puts the cursor back. It falls into the menu; after "Choose TV guide" or a rename the place in Live TV is lost | Remember the element that had the cursor and focus it again on close (a real window does this itself) | low to medium | no (lost cursor) |
| S19-04 | `HomeScreen.kt:1491-1500` | Layout | low (**unverified** on device) | The profile picker is composed before the menu in the same box, so the menu rail (and the calm-trailer buttons) is drawn over "Who's watching?" | Compose the picker as the last child, or as a window (same fix as S19-02) | low | yes (visible) |
| S19-05 | `HomeScreen.kt:1238-1281` | Error state | low | The page for a failed or empty playlist gives no button the cursor. On TV the user has to find "Try again" from the menu | Focus the first button when the page appears | low; must not take the cursor from the open Settings page | yes (focus path) |
| S19-06 | `LiveTab.kt:681` | Empty state | low | The text for a playlist without live channels uses an English sentence as its dictionary key, so the German UI shows English | German key with the English column in the dictionary | low | yes (UI string key) |

## S19-01: Back leaves the app from Downloads and Discover

**Input.** Open "Downloads" in the menu (no series opened) and press Back, or use the back gesture on a phone. The
same on "Discover" on the welcome screen, on the results with the mood choice switched off, and in the states
without an API key, switched off, or showing the intro.

**Path.**

- `MainActivity.kt:1129-1130`: with `tab` on Downloads or Discover, `HomeKeepLogic.homeIsBase(...)` is false, so
  `HomeScreen` is not composed. Its Back handlers (`HomeScreen.kt:1040-1079`, among them the double-press exit) do
  not exist.
- `DownloadsTab` (`DownloadUi.kt:475-493`) has no `BackHandler`. The only one in the file (`:328`) is enabled only
  while the episodes of a series are open.
- `DiscoverScreen.kt:319-322`: `BackHandler(enabled = back != null && ...)`. `DiscoverFlowLogic.back` returns null on
  the welcome screen and on results without the picker; its comment says "the app handles it as before".
- `MainActivity.kt` has no `BackHandler` and no `onBackPressed` of its own, and neither has `Sidebar.kt`.

So the system default runs and the app is left, also with "Confirm exit" on, and also while the cursor is in the menu.

**Why nothing else catches it.** Every other page drawn in place of the home screen has its own handler (Search,
Browse, Categories, Add playlist, Boomer mode). B-230 describes "Back on Movies or Series goes to Home", and the test
step of B-244 reads "Back again leaves the tab as before"; neither covers that nothing is there to leave the tab.
On Android 12 and newer the system may keep the task in the background instead of closing it; on Fire OS the activity
is finished. **Not device tested.**

## Already known, not counted here

- A focus request that fails silently (S8-17, S12-03, S12-04, S12-17, T-577).
- Single-screen focus and Back findings in stages 1 to 18 (for example S8-26, S11-17, S14-06), and the items of T-582.
- The focus audit (`docs/quality/focus-audit-2026-12.md`, A1 to A6, B1 to B8) and the mobile audit with its T-224
  subtasks.

## Checked, no finding

- Long OK and Menu actions have a long press on touch in the places found (`HomeParts.kt`, `LiveTab.kt`,
  `PlayerLive.kt`, `SearchScreen.kt`, `SportBar.kt`, `CategoriesScreen.kt`, `DetailScreen.kt`,
  `ContentChoiceScreen.kt`, `MultiView.kt`).
- Back is handled on Search, Browse, Categories, Add playlist, Choose content, Boomer mode, the loading overlay and
  the Sports Hub menus.
- The Sports Hub pages (outside the split pane), the game menu, the update, certificate and "What's new" windows use real
  windows.
- In the player the cursor is taken back when it leaves (`PlayerScreen.kt:1373`), so S19-03 does not apply there.
- The profile picker at app start stands alone on the screen; S19-02 and S19-04 concern only the one opened from
  the header.

## Seen, not proven (not findings)

- The empty page of Browse always blames the filters; whether it can appear without a filter was not traced.
- While a sport alert card with a game is shown, OK jumps to the game whatever is focused. This reads as intended
  ("OK: to the game").
