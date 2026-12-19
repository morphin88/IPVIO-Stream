# Mobile audit, December 2026 (T-224 phase 1)

Read-only audit of every screen for phones and tablets in landscape (task `docs/tasks/T-224-phone-usability-audit.md`).
Nothing in the app was changed for this file. Found by reading the code only: **not compiled, not device tested**.

**Scope:** phone and tablet (`SizeClass.PHONE`, `SizeClass.TABLET`), landscape. Portrait is out of scope (D1).
**Rule for every fix:** it applies only when `currentSizeClass()` is not `SizeClass.TV` (D2). TV and Fire TV keep today's code path.
**Device check:** once, after the main-flow subtasks (D3).

Severity: **blocker** = a feature cannot be used on a phone; **major** = an element is hidden, clipped or hard to hit, or an action needs a key; **minor** = cosmetic or a detour exists.
Checklist points (task file 1b): 1 touch path, 2 visible without focus, 3 fits, 4 touch scroll, 5 target size, 6 system areas, 7 keyboard, 8 Back, 9 player, 10 orientation, 11 TV-style pickers.

Sources of the findings: the global part, Add playlist, Home and the app shell were read by the main agent. The other screen groups were swept by read-only search agents with one brief; every finding taken over below was checked against the code by the main agent (file and line opened). Findings that could not be confirmed were dropped.

## 0. How a phone draws this app (facts behind the findings)

- `App()` (`MainActivity.kt:194-196`) multiplies the density by `ThemeMath.uiFactor` (`ThemeMath.kt:177-185`). A phone in landscape (for example 800 x 360 dp) gets `min(800/960, 360/540, 1)` clamped to **0.72**. The app lays out on about 1110 x 500 "app dp", and every size and text is drawn at 0.72 of its value.
- Home, Movies, Series, sidebar, header and the sports hub use a second scale, `dpx(n) = n * Design.k` with `Design.k = width / 1658` (`DesignK.kt`, set at `MainActivity.kt:629`). On a phone 1 design px is about 0.67 app dp = **0.48 real dp**. A tap target needs 100 design px to reach 48 real dp.
- Height of a phone screen in design px: about 746 at 20:9 or 19.5:9 (TV: 932). Everything built for the TV height is about 20 % too tall for a phone.
- On touch nothing is focused: Compose `clickable` does not move the focus on a tap. Anything that follows focus does not follow a tap.
- `targetSdk = 37` (`app/build.gradle.kts:37`). From Android 15 the app is drawn edge to edge. The code has no `WindowInsets`, `systemBarsPadding`, `safeDrawing` or immersive mode (searched: no match).
- Text fields use `Field` (`Ui.kt:318`): a tap starts editing (`Ui.kt:366`), so typing works by touch. No `imePadding` anywhere.

## 1. Global findings (every screen)

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| G1 (**done in T-224a**, B-227, not device tested; player controls left for T-224h) | `ThemeMath.kt:183-184`, `Ui.kt:188` `DS.TouchMin`, `Components.kt:122` (B-131), `HomeParts.kt:209` | 5 | major | The 48 dp minimum is in app dp. On a phone it is drawn at 0.72, so about **35 real dp**. `PillButton` (12 dp padding + 17 sp, `Components.kt:107-108`) is about 32 real dp, `FocusButton(compact)` about 24, every `dpx(48)` to `dpx(56)` button (header, sidebar) 23 to 27 real dp, `FilterPill` (`Dropdown.kt:55`, `dpx(42)`) about 20 real dp. | One helper `touchMin()` = 48 real dp expressed in app dp (`48 / uiFactor`, pure function in `SizeClassLogic` with a JVM test), 0 on TV. Apply it in the shared components (`PillButton`, `SmallPill`, `FocusButton`, `ListButton`, `HeroButton`, `FilterPill`, header buttons, `SideItem`, `TopTab`) with `defaultMinSize`/`heightIn`. Also provide `LocalViewConfiguration` with `minimumTouchTargetSize = touchMin()` on touch, so Compose's own near-miss hit test helps small targets (**unverified**, device check). |
| G2 | **Status 11 Dec 2026: fixed in T-224b (immersive + cut-out padding, B-228, not device tested).** `MainActivity.kt` (no insets), `AndroidManifest.xml:38` theme `Theme.Material.NoActionBar` | 6 | major | Edge to edge without insets: the status bar covers the header (clock, profile, bell); in landscape the navigation bar (3-button mode) and the camera cut-out cover the sidebar or the right edge. Player controls at the bottom can sit under the gesture area. | On touch: immersive mode (hide status and navigation bars, they come back with a swipe), set in `MobilePrefs.apply` or `MainActivity.onCreate`, and `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` with a safe padding for the cut-out. Alternative: `safeDrawingPadding()` on the root box. Recommendation: immersive (media app, landscape); needs approval because it changes what phone users see. |
| G3 (**done in T-224a** for `Components.kt`, `HomeParts.kt`, `HomeScreen.kt`, B-227, not device tested; `LiveTab` in T-224e) | `Keys.kt:64-72` (`favKeys`, `menuKeys`) | 1 | major | Long OK and the Menu key are the only way to: toggle a favourite on any card (`HomeParts.kt:477, 958`, `LiveTab.kt:685`), remove from "Continue watching" (`HomeScreen.kt:1173`), open the reorder menu of favourites (`HomeParts.kt:551, 590, 958`), open the channel menu in Live TV (`LiveTab.kt:744`). No `combinedClickable` with `onLongClick` on these elements. | Shared touch variant: `Modifier.tapOrHold(onClick, onLong)` next to `favKeys`/`menuKeys` that uses `combinedClickable(onLongClick = onLong)` when touch and plain `clickable` on TV. The sports hub already does this (`SportTab.kt:414`, `SportUi.kt:233`). |
| G4 (**accepted, no change**) | everywhere `onFocusChanged` drives content | 2 | minor | Home backdrop and info follow the focused card only (`Billboard.kt:77-83`); on touch they stay on the first title. | Accept on touch (a tap opens the title). No fix proposed. |
| G5 (**done in T-224d, B-230, not device tested**) | `HomeScreen.kt:673-701` and the other root `BackHandler`s | 8 | minor | Back on the main screens moves the focus (to the top tabs, then the sidebar) before it changes the area or quits. On touch this shows a focus ring and needs two or three Back gestures to leave. Nothing leaves the app by surprise (confirm exit). | Touch: Back on Home with nothing open goes straight to the "press Back again to quit" step; Movies/Series Back goes to Home. |
| G6 | `MobilePrefs.kt` | 10 | minor | Landscape is the default; portrait (switch off) is not audited (D1). Nothing found that would crash in portrait. | none |
| G7 | `Field` (`Ui.kt:318-398`), no `imePadding` | 7 | minor | In landscape most keyboards open full screen (extract mode), so fields are not hidden; with a keyboard that does not, a field low on the screen can be covered. **Unverified**, device check. | If the device check shows it: `imePadding()` on the scrolling column of the affected screen, touch only. |

## 2. First start: Add playlist (`AddPlaylistScreen.kt`)

Reached: first start without a playlist, Settings > Playlists > add, Home "add" (`MainActivity.kt` `adding`). Touch already has its own branch (`tv == false`, line 68).

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| A1 (**done in T-224c**, B-229, not device tested) | `AddPlaylistScreen.kt:184-189` | 3, 5 | major | On touch the screen is drawn a second time smaller: density x0.92 (`compact`, width < 900 dp) or x0.85. With the app factor a phone draws at about 0.66: 16 sp text is about 10.6 real sp, `Field` (62 dp) about 41 real dp. | Touch: no extra density (keep `d0`, as TV already does since T-140). Check after the change that the column still scrolls (it does: line 334). |
| A2 (**done in T-224a/T-224c**: `FocusButton` 48 real dp, no extra density; B-229, not device tested) | `AddPlaylistScreen.kt:356-358, 374, 379, 391, 395, 401-413` | 5 | major | Every button is `FocusButton(compact = true)` (`Ui.kt:275`: 9 dp padding + 16 sp), about 23 real dp high on a phone. | `FocusButton` gets `touchMin()` (G1); with A1 this reaches 48 real dp. |
| A3 (**done in T-224c**: `FlowRow`, B-229, not device tested) | `AddPlaylistScreen.kt:400-413` | 3 | minor | The action row ("Add", "Cancel", "Continue without playlist", backup) is a `horizontalScroll` row; on a narrow phone the last buttons start off screen with no hint. | Touch: wrap into two rows (`FlowRow` is in foundation) or put "Add" first in its own full-width row. |
| A4 | `AddPlaylistScreen.kt:420` | 1 | minor | The phone card (QR code, send from the phone) is not shown on compact screens. On a phone that is right (the user types on the phone itself); on a tablet in landscape it is shown. | none |
| A5 | `AddPlaylistScreen.kt:139` | 8 | ok | `BackHandler` cancels when a playlist exists; on the first start Back is not handled here (the activity closes, expected). | none |

Text fields: `Field` (tap starts editing). Paste, file picker and backup picker are buttons (system pickers work by touch). Loading screen and "Choose content": see section 7.

## 3. Home, Movies, Series (`HomeScreen.kt`, `HomeParts.kt`, `Header.kt`, `Sidebar.kt`, `Billboard.kt`)

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| H1 (**done in T-224d, B-230, not device tested**) | `HomeScreen.kt:766-776, 1069-1105`, `BillboardLogic.kt:107` | 1, 2 | **blocker** | The trailer is on by default (`General.kt:36`). After 3 s without a key press (`CALM_IDLE_MS`) the list, the sidebar and the info fade to alpha 0 and only "Watch now" / "Stop trailer" stay. Only a key press brings everything back (`Billboard.keyTick`, line 796); the two buttons have no tap handler (comment line 1069 "not focusable"). The faded cards still take taps, so a tap opens an invisible title. | Touch: no calm mode at all (`calmWanted` false when touch), or any pointer event (`pointerInput` on the outer box, initial pass) counts like a key and the two buttons get `clickable`. Recommendation: no calm mode on touch (simplest, nothing hidden). |
| H2 (**done in T-224d, B-230, not device tested**) | `Sidebar.kt:300-319`, `MenuLogic.kt:25, 32` | 3, 4 | major | The sidebar column has no scroll. Default 10 entries: 22 + 48 + 34 + 10 x 66 + 56 + 22 = about 832 design px, a phone has about 746. "Settings" (last entry) is cut at the bottom, the phone remote entry is off screen; with more entries shown (Settings > Menu) Settings disappears. | Touch: `verticalScroll` on the entry column and no phone-search entry (`PhoneSearchItem`, lines 318 and 326) on touch. |
| H3 (**done in T-224a/T-224d, B-227/B-230, not device tested**) | `Sidebar.kt:293, 348-355` | 2, 5 | major | Labels appear only while the sidebar has focus (`focusIn`); on touch the user sees icons only. Entries are `dpx(56)` high, about 27 real dp. | Touch: entries at `touchMin()`; labels: keep icons (labels need the width), or show labels when `SidebarPrefs.labels` is on (it exists). No new behaviour proposed beyond the size. |
| H4 (**done in T-224a/T-224d, B-227/B-230, not device tested**) | `Header.kt:143, 176, 196, 214, 285` | 5 | major | Search pill `dpx(50)`, tabs `dpx(44)`, round buttons (bell, reload, profile) `dpx(48)`, text buttons `dpx(48)`, view chips `dpx(42)`: 20 to 25 real dp. | Header elements at `touchMin()` on touch (G1). The header row has room for the taller buttons (52 design px row grows). |
| H5 (**done in T-224a/T-224d, B-227/B-230, not device tested**) | `HomeParts.kt:477, 551, 590, 958`, `HomeScreen.kt:1173` | 1 | major | Favourite toggle, favourites reorder menu and "remove from Continue watching" are key-only (G3). Detail page has its own favourite and watchlist buttons (see section 5), so favourites have a detour; "remove from Continue watching" has none. | G3 helper on these cards. |
| H6 (covered by T-224a) | `HomeParts.kt:209` | 5 | ok | `HeroButton` already gets `DS.TouchMin` on touch (T-147); with G1 it reaches real 48 dp. | covered by G1 |
| H7 (**done in T-224d, B-230, not device tested**) | `HomeScreen.kt:673-701` | 8 | minor | See G5. | G5 |
| H8 | `BillboardLogic.kt:91-92`, `HomeScreen.kt:824-827` | 3 | minor | The big picture keeps at least 540 design px of the 746 on a phone; the Live TV row starts at the bottom edge. Usable (the list scrolls by swipe). | none |

Rows (`LazyRow`/`LazyColumn`) scroll by swipe; cards (`PosterCard`, `LiveCard`, `RowPosterCard`, `LandscapeCard`, `ChannelNowCard`) are `clickable` and large enough (poster about 90 real dp wide).

## 4. Live TV (`LiveTab.kt`, `LiveNow.kt`, `LivePreview.kt`, `EpgPicker.kt`, `SectionPlaylistUi.kt`, `FavReorder.kt`)

Picking a category (tap on a row, `LiveTab.kt:476`) and starting a channel (tap, `LiveTab.kt:745` -> 598-605) work by touch. Lists scroll by swipe.

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| L1 (**done in T-224e, B-231**, not device tested) | `LiveTab.kt:744`, menu `LiveTab.kt:808-836` | 1 | major | The channel menu opens only with the Menu key or a long OK (G3). Key-only on touch: "Add to favorites" / "Remove from favorites", move up/down in favourites and own lists, add to / remove from other lists, "New channel list", quality, start channel, choose TV guide. The empty-state texts tell the user to hold OK (`LiveTab.kt:564-565`). Adding to an own list also works by tap ("Add channels", line 540), favourites do not. | G3 helper (long press opens the same menu) on `ChannelLine`; empty-state text on touch: "press and hold" wording (new texts through a `Dict*` file). |
| L2 (**done in T-224e, B-231**, not device tested) | `LiveTab.kt:685`, menus 480-513 | 1 | major | Category menu (favourite category, hide, private, move, sort) only by long OK / Menu. Moving a floating category is Up/Down only (`LiveTab.kt:460-470`). Un-hiding works by tap (line 408). | G3 helper on `CatRow`; on touch the move uses the "Up" / "Down" pills the menu already offers (lines 493-513: up, down, top, bottom), no floating mode. |
| L3 | `LiveTab.kt:316-321, 594, 613, 634` | 2 | major | The big now/next panel and the backdrop follow the focused channel. On touch they show the first channel of the list, so the programme of any other channel is visible only in its row (`LiveTab.kt:780-788`). | Touch: a tap on a channel row first selects it (panel shows it) and a second tap, or a "Watch" button in the panel, starts it. **Needs a decision** (it changes the one-tap start). Alternative: keep one-tap start and accept. Recommendation: keep one-tap start (main action), no change. |
| L4 (**done in T-224e, B-231**, not device tested) | `LiveTab.kt:533-549` | 3 | major | Own-list header: icon, name and three `PillButton`s ("Add channels", "Rename", "Delete list") in a row without scroll, inside the channel column (about 350 app dp). The last button is cut off. | Touch: `horizontalScroll` on that row, or icon-only pills. |
| L5 | `LiveTab.kt:610-634`, `LiveNow.kt:116-119` | 3 | minor | The right panel (2-line 68 sp title, description, timeline, next cards) has no scroll and can be cut at the bottom on a 500 dp high screen. Information only. | Touch: compact panel (`compact` exists in `LiveNow`). |
| L6 (**done in T-224e, B-231**, not device tested) | `LiveTab.kt:611-633` | 3, 11 | major | The Live TV search column shows a TV on-screen keyboard (5 rows, about 264 dp) plus a field; the result panel gets about 70 dp. A tap on the field also opens the system keyboard. | Touch: no on-screen TV keyboard (the system keyboard is used), results get the space. |
| L7 (**done in T-224e, B-231**, not device tested) | `LiveTab.kt:650`, `EpgPicker.kt:65-67` | 3, 8 | minor | Name dialog and guide picker draw a dark scrim that does not take taps: a tap next to the card reaches the list below. The guide picker has no close button (Back only) and is 720 dp wide. | Touch: scrim consumes taps and closes (`clickable` without indication), a close pill. |
| L8 (**done in T-224e, B-231**, not device tested) | `LiveTab.kt:281` | 8 | minor | After a tap on a category `inChannels` is true, so the first Back only moves the focus to the category column (no visible change on touch); the second Back leaves. | Touch: Back on Live TV with no dialog goes to Home directly (as G5). |
| L9 (**done in T-224a (LiveCard long press), B-227**, not device tested) | `LiveTab.kt:894`, `Components.kt:274` | 1 | major | Live home "recent channels" cards: remove from recent / favourite only by long OK. | G3 helper. |
| L10 | `SectionPlaylistUi.kt:85` | 3 | minor | Playlist switch popup `heightIn(max = 400.dp)` below its anchor; can run past the bottom on a 500 dp screen. | Touch: max height from the space below the anchor. |
| L11 (**done in T-224e: reached through the channel menu, B-231**, not device tested) | `FavReorder.kt:56-78` | 1 | major | Favourites reorder menu is reached only through `menuKeys` (Home cards, Live channel menu). | G3 helper. |

## 5. Start, loading and content choice (`LoadingOverlay.kt`, `ContentChoiceScreen.kt`)

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| S1 (**done in T-224c**: Cancel button on the loading screen and the language step, B-229, not device tested) | `LoadingOverlay.kt:85-88, 218-221, 264` | 8, 1 | major | Cancelling a load or the language step works only with Back pressed twice; no visible "Cancel" button. On a phone with gesture navigation this is not discoverable. | Touch: a "Cancel" pill (existing text) that does what the double Back does. |
| S2 (**done in T-224c**: scrolling column, B-229, not device tested) | `LoadingOverlay.kt:109-163` | 3 | major | The centred column (emblem, texts, progress, slow-load hint with language buttons, footer) has no scroll, about 570 app dp on a 500 dp screen: the hint buttons can be pushed off screen. | Touch: `verticalScroll` on the column. |
| S3 (**done in T-224c**: Back / Cancel buttons, B-229, not device tested) | `ContentChoiceScreen.kt:64-68, 168` | 8 | major | "Choose content" has no visible back/cancel button on either step and no "close folder" button; only Back. | Touch: "Back" pill in the header (existing text). |
| S4 (**done in T-224c**: the header is the first grid item on touch, B-229, not device tested) | `ContentChoiceScreen.kt:202-241` | 3 | major | A header that does not scroll (title, three-line help, notice, buttons, field, filter row, about 300 app dp) leaves the grid about 200 dp. | Touch: header scrolls with the grid (one `LazyVerticalGrid` with full-span header items), or a shorter help text. |
| S5 (**partly done in T-224c**: long press on a folder tile selects or drops it; the help text still names OK (touch wording needs a new dictionary file, left open)) | `ContentChoiceScreen.kt:255, 214` | 1 | minor | Long OK selects a whole folder; tap path exists (open folder, "Select all"). Help text names the key. | Touch wording only. |
| S6 (**done in T-224a/T-224c**: 48 real dp for buttons, search field and tiles, B-229, not device tested) | `ContentChoiceScreen.kt:222-238` | 5 | major | `FocusButton(compact)` and a 40 dp field: below 48 real dp (G1). | G1 |

## 6. Settings (`SettingsHub.kt`, `SettingsTabs.kt`, `SettingsExtra.kt`, `ViewSettings.kt`, `ViewLive.kt`, `LiveSettingsUi.kt`, `NetSettings.kt`, `VpnSettings.kt`, `DriveUi.kt`, `TransferUi.kt`, `ListImportUi.kt`, `PlaylistEditDialog.kt`, `PhoneEdit.kt`, `Profiles.kt`, `RemoteUi.kt`, `ThemeCard.kt`, `DesignPreview.kt`, `Donate.kt`, `UpdateCard.kt`, `UpdatePrompt.kt`, `WhatsNew.kt`, `TlsConsentDialog.kt`, `PlayerButtonPrefs.kt`, `SportSettings.kt`, `MenuEditor.kt`, `HomeLayout.kt`, `DownloadUi.kt`)

What works by touch: the settings page scrolls (one item of the home list, `HomeScreen.kt:1057`); overview cards, tabs (`SettingsTabs.kt:65-88`, 48 dp, tab bar scrolls), `ToggleRow` (tap toggles), `SelectRow` (tap opens `OptionPopup`, which scrolls and closes on a tap outside), chips, swatches, theme cards, step buttons, the PIN pad (tappable 3 x 4 grid, `SettingsHub.kt:508-555`; used for parental PIN, profile lock and Boomer), Back on sub pages (`SettingsHub.kt:201`, plus a back arrow). There is no slider.

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| P1 (**done in T-224j**, B-236, not device tested) | `SettingsHub.kt:1141-1143`, `FitCalibration.kt:45-56` | 1, 11 | major | "Adjust screen" (edge calibration) changes the margin only with the arrow keys and saves with OK; no button on screen. It is a TV overscan tool. | Touch: hide the entry (a phone has no overscan). Alternative: four +/- buttons and "Done". Recommendation: hide. |
| P2 (**done in T-224j**, B-236, card scrolls; the sidebar entry stays, see H2) | `RemoteUi.kt:61-87` | 3 | major | Phone search / phone remote card: about 620 app dp high with a 280 dp QR, no scroll; "Close" can be below the screen. The card asks to scan with the phone camera, which the same phone cannot do. Opened from the sidebar (`Sidebar.kt:334`, see H2). | Touch: hide the sidebar entry (H2); the card itself gets `verticalScroll` for tablets. |
| P3 (**done in T-224j**, B-236, not device tested) | `SettingsHub.kt:673, 1646, 1667, 1670, 2209`, `SettingsExtra.kt:116-119` | 1 | major | Hints send the user to long OK / Menu (start channel, channel menu, choose TV guide, favourites, private category, channel lists). These actions are key-only today (G3, L1, L2). | Fixed by G3/L1/L2; touch wording of the hints (new texts in a `Dict*` file). |
| P4 (**done in T-224j**, B-236, not device tested; update card row left open) | `SettingsHub.kt:787-791, 846-859, 1747-1751`, `SettingsExtra.kt:76-79, 136-139`, `DownloadUi.kt:347-368`, `UpdateCard.kt:82-92` | 3 | major | Rows of two to four long pills without scroll or wrap (backup "Save backup with playlists …", "Save backup as …", "Load backup from file …"; reset pills; playlist actions; download row with a fixed 420 dp title). The last pill is cut off in the settings column. | Touch: `FlowRow` (wraps) for these rows; download title `weight(1f)` instead of 420 dp. |
| P5 | `SettingsHub.kt:1009-1028, 1038-1128, 1336-1340`, `ViewSettings.kt:94-96`, `ThemeCard.kt:45-48`, `DesignPreview.kt:161` | 2 | minor | Design, view and subtitle choices show their preview or "what changes" on focus; on touch a tap applies at once (undo by another tap). The preview text says "OK applies". | Accept (a tap applies and the preview shows the result); touch wording only. |
| P6 (**done in T-224j**, B-236, not device tested) | `ViewLive.kt:68, 101, 118, 134` | 5 | major | Live view panel chips, segments, "Done" and +/- are 32 dp (about 23 real dp). | G1 on touch. |
| P7 (**done in T-224a**, B-227) | `Dropdown.kt:206-226` (StepButton 38 dp), `Dropdown.kt:184` (OptionRow about 44 dp) | 5 | major | Below 48 real dp after the 0.72 scale. | G1. |
| P8 | `SettingsHub.kt:1087, 1651, 1870, 1951-2029, 2200`, `NetSettings.kt:33`, `DriveUi.kt:85`, `PlaylistEditDialog.kt:103-120` | 7 | minor | Text fields in the middle or at the end of long pages (API keys, XMLTV address, DNS, update address, colour hex, playlist edit). **Unverified** whether the keyboard covers them (see G7). | G7 after the device check. |
| P9 (**done in T-224l**, B-238, not device tested) | `UpdatePrompt.kt:42-67` | 3 | minor | Release notes have no length limit and no scroll; long notes push the buttons down. The highlights are limited to 300 characters (CLAUDE.md 18), so in practice short. | Touch: `verticalScroll` on the notes. |
| P10 (**done in T-224l**: key hint hidden on touch, B-238, not device tested) | `WhatsNew.kt:211-219` | 1 | minor | Up/Down scroll the notes; touch drag works (`verticalScroll` line 204). Hint names the keys. | Touch wording only. |
| P11 (**done in T-224l**, D8, B-238, not device tested) | `Donate.kt:29-33` | 1 | minor | PayPal and Ko-fi links are plain text with a QR; on a phone the link cannot be opened by tap. | **Decision needed:** tap opens the link in the browser on touch (SECURITY: an existing, fixed link, no new link). |
| P12 | `PhoneEdit.kt:83-98`, `VpnSettings.kt:114-134`, `TransferUi.kt` | 1 | minor | Pages built for "send from your phone" (QR plus address) also show on a phone; they work as a target for another device, the address is not tappable. | none (still useful as a target). |
| P13 (**done in T-224j**, B-236, not device tested) | `SettingsHub.kt:708-726` | 1 | minor | Colour key settings mean nothing without a remote. | Touch: hide the section. |
| P14 (**done in T-224l**: hint wording and no miniature on touch, B-238, not device tested) | `MenuEditor.kt:46-63`, `HomeLayout.kt:157-222` | 3 | minor | Menu editor and Home layout: list next to a fixed 300-320 dp preview; each row has three pills (about 360 dp) next to the title, the title can collapse. Moving works by tap ("Up" / "Down" pills are already there on mobile, `HomeLayout.kt:217-220`). | Touch: hide the preview on phones. |
| P15 (**done in T-224l**, B-238, not device tested) | `SettingsHub.kt:1275` | 3 | minor | Diagnostics log box 380 dp high (scrolls inside). | Touch: `heightIn(max = 300.dp)`. |
| P16 (**no change**: dialogs fit in landscape) | `PlaylistEditDialog.kt:93-95`, `TlsConsentDialog.kt:32`, `EpgPicker.kt:67`, `DownloadUi.kt:188` | 3 | minor | Dialogs 720-760 dp wide; the app width on a phone is about 1110 app dp, so they fit in landscape. | none |
| P17 | `Profiles.kt:203` | 8 | ok | Profile picker at start has no Back handling of its own (the app closes, expected); in Home the caller handles Back. | none |

## 7. Sports (`SportHub.kt`, `SportTab.kt`, `SportLeague.kt`, `SportMatch.kt`, `SportTable.kt`, `SportUi.kt`, `SportWatch.kt`, `SportAlerts.kt`, `Visuals.kt`, `Billboard.kt`, `AppToast.kt`, `MetaBadge.kt`, `Brand.kt`)

What works by touch: hub tabs (`TopTab`, tap), every hub page (full-screen dialog with Back and a "Back" pill, `SportUi.kt:142-153`), long press to fix a game's channel (`combinedClickable`, `SportTab.kt:414`, `SportUi.kt:233`), all lists scroll.

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| T1 (**done in T-224k, B-237**, not device tested) | `SportAlerts.kt:212-225`, `MainActivity.kt:96-100` | 1 | major | A goal or kick-off alert jumps to the game only with OK; the card has no tap handler and says "OK: to the game". Gone after 9 s. | Touch: the card is `clickable` and calls `SportAlerts.jump()`; touch label "Tap: to the game" (new text). |
| T2 (**done in T-224a**, `FilterPill`, B-227) | `Dropdown.kt:55` (`FilterPill`, `dpx(42)`), used for "Back" (`SportUi.kt:153`), page tabs, date steppers, section pills | 5 | major | About 20 real dp high: the only visible way back from a hub page is hard to hit. | G1 (`FilterPill` at `touchMin()`). |
| T3 (**done in T-224k, B-237**, not device tested) | `SportMatch.kt:279-313` | 3 | major | Match page action row with up to nine buttons ("Watch live", channel, both teams, league, score overlay, alerts on/off, two team mutes) without scroll; the last ones are cut off. | Touch: `horizontalScroll` (or `FlowRow`). |
| T4 (**done in T-224k, B-237**, not device tested) | `SportLeague.kt:845-854` | 3 | major | News dialog: image, headline and body without scroll; a long text pushes "Close" off the screen (Back still works). | `verticalScroll` on the text column. |
| T5 (**done in T-224k, B-237**, not device tested) | `SportUi.kt:234`, `SportTab.kt:385, 545`, `SportWatch.kt:200`, `SportTable.kt:137` | 5 | major | Rows (`FRow`) about 30 app dp, table close button about 25 app dp: below 48 real dp. | G1 in `FRow` and the close button. |
| T6 | `SportMatch.kt:277-278, 366-374` | 3 | minor | Match header, actions and tabs do not scroll and leave little room for the list on a phone; per-period score columns (baseball) can be squeezed. | Touch: header inside the list (scrolls away). |
| T7 | `SportLeague.kt:786-797` | 3 | minor | Player page left column has no scroll (about 250 app dp, fits). | none |
| T8 | `SportTab.kt:308`, `SportLeague.kt:697-807`, `SportMatch.kt:364-467`, `SportUi.kt:221` | 3 | minor | Info rows and calendar cards look tappable but do nothing (also on TV). | none |
| T9 | `SportHub.kt` (no `BackHandler`) | 8 | minor | Back on the hub falls to the Home handler (focus to the sidebar, see G5). | G5. |

## 8. Simple mode (Boomer) and downloads (`Boomer.kt`, `DownloadUi.kt`)

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| B1 | `Boomer.kt:296-312` | 1 | ok | Leaving simple mode: holding Back for 10 s (key) or a long press on the title (`detectTapGestures`, line 312), then the tappable PIN pad. | none |
| B2 (**done in T-224l**, B-238, not device tested) | `Boomer.kt:354` | 3 | minor | The PIN overlay box has a background but takes no taps; a tap next to the pad reaches the tiles below and can start a channel. | Touch: the overlay consumes taps. |
| B3 (**done in T-224l**: preview hidden on touch, B-238, not device tested; the label rows already scroll or wrap) | `Boomer.kt:480-488, 514-529` | 3 | minor | Settings rows of simple mode: label plus pills without scroll; a fixed 560 design px preview next to the chips. | Touch: `FlowRow`, preview hidden on phones. |
| B4 (**done in T-224l**: touch only, TV keeps today's Back, B-238, not device tested) | `DownloadUi.kt:306-332` | 8 | minor | Opened series inside Downloads: Back leaves the tab instead of closing the series; a visible "Back" pill exists. | `BackHandler` for the open series (also correct on TV; needs the TV check). |
| B5 (**done in T-224j** as P4, B-236) | `DownloadUi.kt:347-368` | 3 | major | See P4. | P4 |

## 9. Movies and series lists, detail, search (`BrowseScreen.kt`, `CategoriesScreen.kt`, `DetailScreen.kt`, `SearchScreen.kt`, `ArchivePage.kt`, `CastUi.kt`, `GuideSearch.kt`, `Dropdown.kt`, `Components.kt`, `HomeParts.kt`, `TopTab.kt`, `TrailerPreview.kt`)

What works by touch: grid and rows scroll, cards open on tap, the year pad is tappable, the detail page has buttons for watchlist (`DetailScreen.kt:581`), favourite (584), watched (630, 639, 644), season (933), section pills (770-774), "Go to episode" (759) and play by tap on an episode (874). Search has a tappable app keyboard (`SearchScreen.kt:929-983`), and a tap on its field opens the system keyboard.

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| M1 (**done in T-224f, B-232**, not device tested) | `BrowseScreen.kt:519, 537-539, 766, 870-872`, `BrowseDbLogic.kt:334` | 4, 2 | **blocker** (database mode, Stalker) | Pages of a large list (database mode) and Stalker "load more" are requested only around the **focused** index (`state.focused`). Touch scrolling past the read-ahead leaves cards as skeletons that never load and are not tappable. | Touch: drive `want()` / `wantMore()` from the visible range of the grid/row state (`firstVisibleItemIndex` + visible count), pure helper in `BrowseDbLogic` with a JVM test. TV unchanged. |
| M2 (**done in T-224f, B-232**, not device tested) | `BrowseScreen.kt:817-835, 846-853` | 2, 1 | major | Cinema view: the big preview follows the focused poster; on touch it stays on the first. "Down for details and play" is a key hint and looks like a button (no tap). A tap on a poster opens the detail directly (885), which works. | Touch: tapping the hint pill opens the detail of the shown title; hint text for touch. |
| M3 (**done in T-224f, B-232**, not device tested) | `BrowseScreen.kt:321, 303-345` | 3 | major | Year popup: the newest-years grid is 64 dp high but holds two rows of 48 dp chips (second row cut); in "Older" mode the column is about 480 dp without scroll. | `height(112.dp)` on touch, `verticalScroll` on the popup column. |
| M4 (**done in T-224a**: `FilterPill`, `DropdownPill`, `FilterTile`, `ActiveChip`, `StepButton` use `touchHeight`, B-227, not device tested) | `Dropdown.kt:55, 85, 122, 211` | 5 | major | `FilterPill`/`DropdownPill` 28 app dp, `FilterTile` 36, `ActiveChip` 21, `StepButton` 38: all well below 48 real dp. These carry sort, filters, category switch and source choice. | G1. |
| M5 (**done in T-224f, B-232**, not device tested) | `BrowseScreen.kt:459-460`, `CategoriesScreen.kt:158-162` | 8 | minor | First Back only moves the focus to the filter / "Source" pill; the second leaves. | Touch: Back leaves at once (G5 pattern). |
| M6 (**done in T-224f, B-232**, not device tested) | `CategoriesScreen.kt:536, 443-452, 231` | 1 | major | Category menu (favourite category, move, "Make private") only by long OK / Menu; moving a floating category only with Up/Down. | G3 helper; on touch the menu's own up/down entries, no floating mode (as L2). |
| M7 (**accepted, no change**) | `CategoriesScreen.kt:333-337, 541` | 2 | minor | The right-hand preview grid follows the focused category; a tap opens the category (works). | Accept. |
| M8 (**done in T-224f, B-232**, not device tested) | `CategoriesScreen.kt:235-266` | 3 | major | Pill row (search, Source, Sort, View, Columns, playlist, count) without scroll: the last pills can be cut. | Touch: `horizontalScroll`. |
| M9 (**done in T-224g, B-233**, not device tested) | `DetailScreen.kt:454-462, 579, 598` | 2 | minor | On touch the trailer starts after 2 s at the top and hides the button rows (My list, Favorite, Watched, episode picker, downloads). "Stop trailer" (556) is tappable. Usable but surprising. | Touch: no autoplay of the header trailer (the "Trailer" button stays). **Decision**: recommend no autoplay on touch. |
| M10 (**done in T-224g, B-233**, not device tested) | `DetailScreen.kt:555, 579, 598, 660, 681, 702, 708` | 3 | major | Button rows (up to five `HeroButton`s each) and option rows without scroll inside a 656 dp column: the last buttons ("Extern", "Remove from Continue watching", downloads) can be cut off. | Touch: `FlowRow` (wrap). |
| M11 (**done in T-224g, B-233**, not device tested) | `DetailScreen.kt:871-873, 887-889, 911` | 1, 2 | major | Episode: mark one episode watched (long OK) and download one episode (Menu key) are key-only; the play circle and the "hold OK" hint show only on focus. Whole season watched/download exist by tap. | G3 helper on `EpisodeRow` opens a small menu (watched / download) on touch. |
| M12 (**no change**: Back works) | `DetailScreen.kt:482-495` | 1 | minor | Embedded detail (cinema): "Up" at the top collapses it; on touch only Back. | none (Back works). |
| M13 (**done in T-224d, B-230, not device tested**) | `HomeParts.kt:236` (`DetailPill` `dpx(44)`), `HomeParts.kt:326` ("Show all" link about 20 app dp), `TopTab.kt:42` (about 31 app dp) | 5 | major | Below 48 real dp. | G1. |
| M14 (**done in T-224d, B-230, not device tested**) | `HomeParts.kt:687-690` | 3 | minor | Arrow circle at the row edge looks like a button, no tap. | Touch: hide, or tap scrolls the row. |
| M15 (**accepted, no change**) | `HomeParts.kt:746-807` | 2 | minor | Card info overlay / scene picture after 1.3 s of focus; lost on touch. | Accept. |
| M16 (**done in T-224i**, B-235, not device tested) | `SearchScreen.kt:327-442, 977` | 3, 11 | major | The search panel (field, fixed area, app keyboard with keys about 33 app dp) is about 527 app dp high on a 500 dp screen: the bottom keyboard row (space, phone, mic, "Clear all") is cut. The app keyboard is the default (`AppSettings.systemKeyboard` false). | Touch: system keyboard by default on touch (the app keyboard stays on TV), so the panel shrinks; the voice button stays reachable through the system keyboard's own mic. |
| M17 (**accepted, no change**) | `SearchScreen.kt:447-453, 476, 752, 791` | 2 | minor | The search hero ("Details", "Watchlist") follows the focused hit; on touch it always shows the first hit. Tapping a hit opens it. | Accept. |
| M18 (**done in T-224i**, B-235, not device tested) | `SearchScreen.kt:402` | 1 | minor | Removing one recent search: long OK only; "Clear history" removes all. | G3 helper. |
| M19 (**done in T-224i**, B-235, not device tested) | `SearchScreen.kt:633, 660, 676, 1048, 356` | 5 | major | Suggestion rows (about 31 app dp), "Clear history"/"Show all" links (about 19), mini chips (28), clear X (28). | G1 on these elements. |
| M20 (**done in T-224i**, B-235, not device tested) | `SearchScreen.kt:227, 281-284` | 8 | minor | Three Back presses to leave search on touch. | G5 pattern. |
| M21 (**done in T-224i**, B-235, not device tested) | `GuideSearch.kt:79-87` | 3 | major | Guide search dialog 1180 dp wide (screen about 1110) and up to 640 dp high; no close button; the hits list is covered by the system keyboard. | Touch: `fillMaxSize` with padding, no app keyboard (system keyboard), a close pill. |
| M22 (**done in T-224l**, B-238, not device tested) | `ArchivePage.kt:64-70, 112-118, 142-166` | 1, 2 | major (area hidden by default) | Archive page: the shown channel changes only on focus; a tap on a channel jumps to the shows of the **old** channel. The show description shows only the focused show. | Touch: a tap on a channel row selects it (`selId = id`) and then moves on. |
| M23 (**done in T-224g, B-233**, not device tested) | `CastUi.kt:150-181` | 3 | major | Person page left column (photo, name, facts, bio, "Read more") is fixed 380 dp wide without scroll, more than 500 dp high: the bio and "Read more" are cut. No back button (Back works). | `verticalScroll` on the column. |
| M24 (**done in T-224d, B-230, not device tested**) | `Header.kt:86-94` | 3 | major | The header tabs sit in a `clipToBounds` row without scroll; with the playlist pill or the genre-detection space the last tab is cut off and cannot be tapped. | Touch: `horizontalScroll` on the tab row. |
| M25 | `Header.kt:237-320, 385` | 8 | ok | Header popups close by Back or a tap outside. | none |

## 10. Player (`PlayerScreen.kt`, `PlayerControls.kt`, `PlayerLive.kt`, `PlayerGuide.kt`, `PlayerPanels.kt`, `PlayerArchive.kt`, `PlayerTech.kt`, `SubSearchUi.kt`, `DualView.kt`, `MultiView.kt`, `TrailerDialog.kt`)

**Protected area (CLAUDE.md section 5).** Findings only; fixes need the maintainer's approval of a player plan.

What works by touch (`PlayerScreen.kt:1313-1334`): a tap shows or hides the controls; a double tap in the middle third pauses / plays, in the left or right third seeks (VOD, live buffer) or switches the channel (live without buffer). Every control button is tappable (`PRoundButton`, `PlayerControls.kt:83`); the VOD seek bar takes a tap and a drag (`PlayerControls.kt:217-218`); skip intro, next episode and the recent-channel chips are tappable. Rotation keeps playback (the activity handles the configuration change itself, `AndroidManifest.xml:42`).

| ID | Where | Point | Severity | Finding | Proposed fix (touch only) |
|---|---|---|---|---|---|
| V1 (**done in T-224h, B-234**, not device tested) | `PlayerScreen.kt:1209`, `PlayerButtonsLogic.kt` (no channel or guide button) | 1, 9 | **blocker** | The channel list opens only with Left; the only tap path ("Second picture", line 1624, menu 2017) opens it in pick-second mode, where a tap sets the second picture instead of switching. Channel switching by list is not possible by touch. | Touch: a "Channels" button in the live control bar (opens `ChannelOverlay` in normal mode). |
| V2 (**done in T-224h, B-234**, not device tested) | `PlayerScreen.kt:1210` | 1, 9 | **blocker** | The TV guide opens only with Right (or from outside the player). | Touch: a "TV guide" button in the live control bar. |
| V3 (**done in T-224h, B-234**, not device tested) | `PlayerScreen.kt:306, 1314, 1329` | 9 | major (**probable**, device check) | The tap gesture is keyed only on `cur.live`; `zap()` reads `curIdx` (a plain value from the first composition). Repeated double-tap zaps probably start from the first channel every time, and the seek step does not follow a changed jump size. | Touch: key the `pointerInput` on the current item and step, or read them through `rememberUpdatedState`. |
| V4 (**done in T-224h, B-234**, not device tested) | `PlayerScreen.kt:1052-1059, 1130, 1317` | 9 | major | The hide timer restarts only on keys and on taps on the video. Taps on control buttons, the seek bar and chips do not count, so the bar hides while the user is using it. The channel list closes 15 s after opening even while it is being scrolled (1081-1083). | Touch: every pointer event inside the player (initial pass on the root) sets `interact`. |
| V5 (**done in T-224h, B-234**, not device tested) | `PlayerScreen.kt:1318` | 8, 9 | major | A tap outside a panel, the channel list or the guide does nothing; panels, list, guide and archive have no close button. Only the Back gesture closes them. | Touch: a tap on the video closes the open panel/list/guide. |
| V6 (**done in T-224h, B-234**, not device tested) | `PlayerControls.kt:351`, `PlayerArchive.kt:126-127` | 3, 9 | major | Panel height is taken from the real screen height (`screenHeightDp - 64`, about 296) but used as app dp (the screen is about 500 app dp). Panels without scroll are cut: subtitle style (1789-1805), clock (1887-1915), end of video (1917-1944), subtitle/audio delay (1946-1954, `PlayerPanels.kt:245-253`), quality list (1813-1829). | Touch: height from the composition's own size (`BoxWithConstraints`) and `verticalScroll` in `PPanelFrame`. (Also wrong on TV in principle, but harmless there; the fix stays touch-only.) |
| V7 (**done in T-224h, B-234**, not device tested) | `PlayerLive.kt:209-214, 239-268` | 1 | major | In the channel list the category column opens only with Left; the header pills offer "All", favourites and own lists, not the provider categories. | Touch: a "Categories" pill in the list header. |
| V8 (**done in T-224m, B-239**, not device tested) | `PlayerLive.kt:344, 384-390, 458` | 1 | major | Favourite category, channel menu / favourite in the list, remove recent chip: long OK / Menu only. The favourite button of the control bar works for the current channel. | G3 helper. |
| V9 (**done in T-224h, B-234**, not device tested) | `PlayerGuide.kt:335-337, 479` | 1 | **blocker** (in the guide) | Tapping a guide category does not switch it (`onClick` only moves the focus; the category follows focus). | Touch: `onClick` sets `catIdx = ci`. |
| V10 (**done in T-224h, B-234**, not device tested) | `PlayerGuide.kt:665-722` | 4, 1 | major | The time window moves only with Left/Right on a show; no horizontal swipe. Day change only with Rewind/FF. Only "Now" is tappable. | Touch: horizontal drag on the grid shifts `winStart`; "earlier"/"later" and day pills. |
| V11 (**done in T-224m, B-239**, not device tested) | `PlayerGuide.kt:261, 240, 326` | 3 | major | The top part (preview 400 x 225 and details) is 238 dp of a 500 dp screen; about three channel rows remain. | Touch: smaller preview or none on phones. |
| V12 | `PlayerGuide.kt:669, 727-740` | 5, 2 | minor | Short shows can be 3 dp wide; a tap acts at once (reminder, archive, switch) with no detail shown first. | Touch: minimum block width for hit testing; tap shows details, second tap acts. |
| V13 (**done in T-224h, B-234**, not device tested) | `PlayerArchive.kt:168-171, 203-204` | 1 | major | Archive panel: channel and day follow focus; a tap moves focus into the day column of the old channel. Only the current channel and day are reachable. | Touch: `onClick` selects the channel / day. |
| V14 | `PlayerScreen.kt:1192-1206` | 1 | minor | Channel numbers only with number keys. | Accept (the list replaces it on touch). |
| V15 (**done in T-224h, B-234**, not device tested) | live controls (`PlayerScreen.kt:1553-1632`) | 1 | major | Live has no pause button (pause only with the media key or a double tap in the middle). | Touch: play/pause button in the live bar when timeshift is possible. |
| V16 | `PlayerControls.kt:82, 213, 232` | 2 | minor | Button labels show only on focus (icon-only on touch); the time bubble does not show while dragging the seek bar. | Touch: show the bubble while dragging. |
| V17 (**done in T-224h, B-234**, not device tested) | `PlayerControls.kt:79, 126, 215` | 5 | major | Round buttons 52 app dp (about 37 real), skip pill 38, seek bar 32. | G1 in `PRoundButton`, `PSkipPill`, seek bar touch height. |
| V18 | `PlayerScreen.kt:1341-1356`, `TrailerDialog.kt:72-73` | 8 | minor | Error box and trailer dialog: no close button ("Back key" text). | Touch: "Close" pill. |
| V19 | `PlayerScreen.kt:1061-1079` | 2 | minor | Opening the bar focuses the first button, which then looks selected on touch. | Touch: no programmatic focus. |
| V20 | `PlayerScreen.kt:1641`, `PlayerLive.kt:218, 271`, `PlayerGuide.kt:431-503`, `PlayerArchive.kt:148`, `MultiView.kt:76` | 3 | minor | Key hints ("Left: channel list …"). | Touch wording (new texts). |
| V21 | `MultiView.kt:74-85` | 5 | minor | Multi view works by tap and long press (`combinedClickable`); header pills compact (about 34 app dp). | G1. |
| V22 | `DualView.kt:111` | 1 | ok | Second picture managed through the menu, tappable. | none |

## 11. Coverage

Every file of the task list (1a) was read: by the main agent (`MainActivity.kt`, `Ui.kt`, `Keys.kt`, `Nav.kt`, `DesignK.kt`, `ThemeMath.kt`, `MobilePrefs.kt`, `SizeClassLogic.kt`, `AddPlaylistScreen.kt`, `HomeScreen.kt`, `Sidebar.kt`, `Header.kt`, `Components.kt`) or by one of five search sweeps (player; lists, detail and search; Live TV and start; settings; sports), whose findings were checked in the code before they were taken over. Files without UI or without findings: `DemoMode.kt` (image helper only), `Nav.kt` (focus helpers), `PlayerTech.kt` (display only), `TrailerPreview.kt` (start/stop by the detail page), `LiveSettingsUi.kt`, `PlayerButtonPrefs.kt`, `SportSettings.kt`, `TransferUi.kt`, `ListImportUi.kt`, `DriveUi.kt` (only G1/G7), `AppToast.kt`, `MetaBadge.kt`, `Brand.kt`. Not checked: font scale 1.3 and the 320 dp smallest width were judged from the code, not measured (no device); portrait (out of scope, D1).

Counts: 5 blockers, all in the main flow (H1, M1, V1, V2, V9); about 60 majors; about 45 minors.

## 12. Priority list

Main flow first (task order), then the rest. "Fix" names the subtask.

| # | Flow step | Findings | Subtask |
|---|---|---|---|
| 1 | Everything (tap size, long press) | G1, G3 | T-224a |
| 2 | Everything (status bar, cut-out) | G2 | T-224b |
| 3 | First start, add playlist, loading, choose content | A1-A3, S1-S6 | T-224c |
| 4 | Home, sidebar, header, favourites on cards, Back | H1, H2, H4, H5, M24, M13, M14, G5 | T-224d |
| 5 | Live TV with channel switching | L1, L2, L4, L6-L9, L11 | T-224e |
| 6 | Movies and series lists, categories | M1, M2, M3, M5, M6, M8 | T-224f |
| 7 | Detail page, person page | M9, M10, M11, M23 | T-224g |
| 8 | Player (protected, plan first) | V1-V11, V13, V15-V19 | T-224h |
| 9 | Search | M16, M18-M21 | T-224i |
| 10 | Favourites | covered by G3 (T-224a) and H5 (T-224d); the favourites area is a Home tab | – |
| 11 | Settings needed to set up the app | P1-P4, P6, P7, P13, P3 wording | T-224j |
| 12 | Rest | sports T1-T6, archive page M22, simple mode B2-B4, downloads B4, P5, P8-P16, V12, V14, V20-V22, L5, L10, G4, G6, G7 | T-224k, T-224l |

## 13. Subtasks

Every subtask: TV path unchanged (`isTouch` guard), register entry, `behaviour-check.sh`, `ui-check.sh`, JVM tests for new `*Logic.kt` decisions, CHANGELOG, TESTING.md, WORK_STATE, short phone test steps (landscape). New UI texts only through a `Dict*` file with all languages.

| ID | Content | Files (expected) | Acceptance | Register entries touched |
|---|---|---|---|---|
| T-224a | Touch foundation: `touchMin()` = 48 real dp (`SizeClassLogic.touchMinAppDp(class, uiFactor)`, JVM test), used in the shared controls; `LocalViewConfiguration` touch target on touch; `tapOrHold` (long press = long OK / Menu) next to `favKeys`/`menuKeys` and used where those are used. | `SizeClassLogic.kt`, `Ui.kt`, `Keys.kt`, `MainActivity.kt` (provide the factor), `Components.kt`, `Dropdown.kt`, `HomeParts.kt`, `Header.kt`, `Sidebar.kt`, `TopTab.kt`, `PlayerControls.kt` (**only after player approval**) | Every shared control at least 48 real dp on touch; long press on cards, channel rows and category rows opens what long OK opens; TV sizes and keys unchanged | B-131, B-120, B-123, new B-227 |
| T-224b | System bars: immersive on touch (or safe padding, decision D4), cut-out handled | `MainActivity.kt`, `MobilePrefs.kt` | No content under status bar, navigation bar or cut-out; bars come back with a swipe | new |
| T-224c | First start: no extra density on touch, wrapping action row, visible "Cancel" on loading and content choice, scrolling loading column, content-choice header scrolls | `AddPlaylistScreen.kt`, `LoadingOverlay.kt`, `ContentChoiceScreen.kt` | A playlist can be added, the load cancelled and content chosen by touch only | B-099, B-100 |
| T-224d | Home shell: no calm trailer on touch (D5), sidebar scrolls and has no phone-search entry on touch, header tabs scroll, Back on touch (G5), long press on Home cards (via T-224a) | `HomeScreen.kt`, `Sidebar.kt`, `Header.kt`, `HomeParts.kt` | Home never fades out on touch; Settings reachable in the sidebar; every header tab tappable; Back leaves in at most two steps | B-006, B-008, B-041-B-043, B-045 (calm trailer), B-215 |
| T-224e | Live TV: channel and category menus by long press, own-list header scrolls, no TV keyboard in Live search on touch, scrims close on tap, Back | `LiveTab.kt`, `EpgPicker.kt`, `FavReorder.kt` | Favourite, move, lists, guide choice by touch | Live TV entries (category memory, channel menu) |
| T-224f | Lists: database pages and Stalker paging from the visible range on touch (`BrowseDbLogic`, JVM test), year popup, cinema hint, category menu by long press, pill row scroll, Back | `BrowseScreen.kt`, `BrowseDbLogic.kt`, `CategoriesScreen.kt` | A large list scrolls to the end by touch and every card loads | B-123, database-mode entries |
| T-224g | Detail: no trailer autoplay on touch (D6), wrapping button rows, episode menu by long press, person page scrolls | `DetailScreen.kt`, `CastUi.kt` | Every detail action reachable by touch | B-207, B-212, B-214 |
| T-224h | Player (**own plan, maintainer approval first**): channels and guide buttons, gesture fix (V3), hide timer, tap closes panels, panel height and scroll, categories pill, guide category tap, time-window drag, archive tap selection, live pause, touch sizes | `PlayerScreen.kt`, `PlayerControls.kt`, `PlayerLive.kt`, `PlayerGuide.kt`, `PlayerPanels.kt`, `PlayerArchive.kt`, `PlayerButtonsLogic.kt` | Channel switch, guide, audio, subtitles, seek, next episode by touch | player entries |
| T-224i | Search: system keyboard by default on touch (D9), touch sizes, guide search dialog fits, Back | `SearchScreen.kt`, `GuideSearch.kt` | Search, open a hit and clear by touch; nothing cut | search entries |
| T-224j | Settings for setup: hide edge calibration and colour keys on touch, wrapping pill rows, touch wording of the long-OK hints, live view panel sizes | `SettingsHub.kt`, `SettingsExtra.kt`, `ViewLive.kt`, `DownloadUi.kt`, `RemoteUi.kt` | Every setting reachable and every row fully visible | B-120, B-209, B-217 |
| T-224k | Sports: alert tap, action row scroll, news scroll, row sizes | `SportAlerts.kt`, `SportMatch.kt`, `SportLeague.kt`, `SportUi.kt` | Hub usable by touch | sports entries |
| T-224l | Rest: archive page tap selection, simple-mode overlay, downloads Back, dialog scrolls, wording, Donate (D8) | `ArchivePage.kt`, `Boomer.kt`, `DownloadUi.kt`, `UpdatePrompt.kt`, `Donate.kt` and others from the rest list | every remaining major fixed or reasoned | as touched |

Dependencies: T-224a before every other subtask (shared sizes and long press). T-224h needs its own plan and approval. T-224c to T-224i are the main flow; the device check (D3) follows T-224i plus the setup part of T-224j.

## 14. Decisions (answered by the maintainer on 11 Dec 2026: all as recommended, D8 = tap opens the link, player plan approved)

- **D4 System bars:** immersive mode on phone and tablet (recommended) or keep the bars and pad the content.
- **D5 Home calm trailer on touch:** off (recommended) or keep with tap-to-wake.
- **D6 Detail trailer autoplay on touch:** off (recommended) or keep.
- **D7 Live TV tap:** keep one tap = start (recommended) or tap = select, second tap = start.
- **D8 Donate links:** tap opens the browser on touch, or keep text only.
- **D9 Search keyboard on touch:** system keyboard by default (recommended), app keyboard stays the TV default.
- **Player:** approval of T-224h as a plan (protected area).

## 15. Device checklist for the maintainer (phone, landscape, main flow only)

1. Fresh install: add a playlist (M3U and Xtream) by touch; cancel a load once; choose content.
2. Home: stay 10 s on the start page while the trailer plays; tap a card; long press a card (favourite); open Settings from the sidebar.
3. Header: tap every tab and button; nothing under the status bar or the cut-out.
4. Live TV: pick a category, start a channel, long press a channel (menu), add a favourite.
5. Movies / series: scroll a large category to the end; every card loads; open the year filter.
6. Detail: every button visible; play; mark watched.
7. Player: show/hide controls; open channel list and guide by buttons; switch channel twice in a row; audio, subtitles, seek by drag; panels fully visible; rotate the phone 180°.
8. Search: type with the keyboard, open a hit.
9. Back gesture on every screen above: never leaves the app without the "press again" message.
10. Repeat 2-4 on a TV or Fire TV: nothing changed.
