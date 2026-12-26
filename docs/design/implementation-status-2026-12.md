# Design implementation status, first redesign stages (history)

Superseded: moved out of [../DESIGN.md](../DESIGN.md) (T-480). Kept as a record; it does not describe the current look or workflow.

## Implementation order (proposal, each step needs approval)

1. Tokens: add the new radius, colour and type tokens to `DS`; keep the old ones until no code uses them.
2. Focus and motion (scale, duration, white focus on rows and cards).
3. Buttons, tabs, rows, fields, badges.
4. Cards, section headers, meta line, poster without title.
5. Overlays, states, settings screens.
6. Font change to Manrope.
7. Default background for new installs, status colours.
8. Logo and app icons.
9. Player parts (protected area).

## Implementation status

**Branch `ui/redesign` (maintainer decision, 3 Dec 2026):** all redesign work collects on its own integration branch, so `dev` and the playlist database work stay free of UI changes until the redesign is ready.
- `ui/redesign` starts from `dev` and holds T-112 and T-113.
- Every design package: branch from `ui/redesign`, pull request into `ui/redesign` (not into `dev`). CI (`build.yml`) runs on these pull requests.
- Before each package and after every merge into `dev`: merge `origin/dev` into `ui/redesign` (a merge commit, no rebase, no force push). Conflicts then stay small and are solved on the UI side.
- Do not change the files of the open playlist branches (check with `git diff --name-only origin/dev...origin/<branch>`).
- `ui/redesign` goes into `dev` by one pull request when the maintainer says so (after the playlist branches are merged and stage C is done, or earlier as a milestone).
- A separate branch does not remove conflicts, it moves them to the regular merge of `dev` into `ui/redesign`.


**Stage A (T-113, not device tested):** focus scale capped at 1.04 everywhere (also the player buttons), 160 ms, no shadow, no bounce; radius, line and progress tokens in `DS`; buttons, small pills and header tabs as glass with a 1 dp line and white focus; round header buttons without a surface; posters and live tiles 6 dp with a 4 dp white focus frame and a progress hairline; badges as outlines (on pictures with a dark scrim underneath for readability); section headers 26 sp without the accent bar; input fields with a line and a white focus ring; dropdown popups 6 dp without border, white focused row.

**Stage B, package 1 (T-114, Live TV, not device tested):** `LiveTab.kt`, `ViewLive.kt`, `LiveNow.kt` moved to the tokens: white focused rows with dark ink, 22 dp channel rows, outline marks, 3 dp progress line without track, outline LIVE badge, glass reminder card.

**Stage B, package 2 (T-115, home parts, not device tested):** `HomeParts.kt`, `HomeLayout.kt`, `Billboard.kt`: cards with a 4 dp white frame and 6 dp corners, outline LIVE/NOW marks, 3 dp progress line, glass hero buttons, billboard fade from the bottom only, `Kicker` without glow.

**Stage B, package 3 (T-116, Sports Hub, not device tested):** `SportTab.kt`, `SportUi.kt`, `SportTable.kt`, `SportAlerts.kt`: cards with a 4 dp white frame, outline LIVE badge, striped table rows, glass pill alerts at the bottom. List rows (`FRow`) lose the accent frame but are not white yet (row contents set their own colours; later step).

**Stage B, package 4 (T-117, View settings previews; replaced by the Appearance studio in T-388):** `ViewSettings.kt`, `DesignPreview.kt`: the small pictures follow the new look (white focus frame, outline badge, glass pills, bottom-only fade). The real chips and swatches are in `SettingsHub.kt` (locked) and follow in stage C.

**Stage B, package 5 (T-118, simple mode and downloads, not device tested):** `Boomer.kt`, `DownloadUi.kt`: white focused rows, `DS.Success` for chosen items, glass pill for the channel name, dialogs 22 dp. The simple-mode tile highlight stays the user's setting (colour, thickness, 1.06 enlargement). Not done: big channel numbers, download ring.

**Stage B, package 6 (T-119, playlist and import, not device tested):** `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt`, `ListImportUi.kt`: vignette background, notice with an accent stripe, steps joined by a line, 22 dp edit dialog, gold warnings and standard error red. Not done: phone pairing layout with the QR on the left.

**Stage B, package 7a (T-120, dialogs, not device tested):** `UpdatePrompt.kt`, `WhatsNew.kt`, `PhoneEdit.kt`, `RemoteUi.kt`, `LoadingOverlay.kt`, `DriveUi.kt`, `VpnSettings.kt`, `TransferUi.kt`, `LiveSettingsUi.kt`: 22 dp windows with a hairline, white language rows, info boxes on the overlay token, gold warnings, standard error red. Not done: loading screen counters.

**Stage B, package 7b (T-121, overlays, not device tested):** `GuideSearch.kt`, `FitCalibration.kt`, `MultiView.kt`, `DualView.kt`, `Sidebar.kt`: 22 dp search window with white focus rows, status colours as tokens, glass stream label, sidebar on tokens. Not done: calibration corners only.

**Stage C, package 1 (T-122, screens, not device tested):** `HomeScreen.kt`, `DetailScreen.kt`, `SearchScreen.kt`, `BrowseScreen.kt`, `CastUi.kt`: white 4 dp frame on wide cards, episode pictures and sport cards, no shadow on the episode row, white season entry. Not done: seasons as round numbers, quick tile colours stay.

**Stage C, package 2 (T-123, settings, not device tested):** `SettingsHub.kt`: toggle rows 22 dp and select rows 6 dp white with dark ink on focus, chips and swatches with white focus, tiles 6 dp.

**Stage C, package 3 (T-124, toasts and empty states, not device tested):** `AppToast.kt` (glass pill at the bottom, falls back to the system toast without a host), 20 call sites moved, `EmptyState` with ghost posters. Not done: player toasts (protected), error state with large text.

**Stage C, package 4 (T-125, errors and status colours, not device tested):** `DS.Error`, `DS.Warning` added, 22 files moved to them, `DS.Success` for good states, `ErrorState` for failed loads. Not done: the grey error code (no site has one), player error texts.

**Stage C, package 5 (T-126, default background, not device tested):** new installs start with "Tiefblau" (`Look.DEFAULT_BG`), stored choices are kept (`LookDefaultsLogic`). Not done: active tab dot (no active tab exists on the Home screen), logo and app icons (protected, own task).

**Stage C, package 6 (T-127, seasons and download ring, not device tested):** `DetailScreen.kt` seasons as round numbers, `ProgressRing` in `Visuals.kt`, used in the download list. Not done: loading screen counters (no live counts in the playlist core), posters without title (titles stay, maintainer brief).

**Stage C, package 7 (T-128, calibration and pairing, not device tested):** `FitCalibration.kt` corner marks, `AddPlaylistScreen.kt` QR on the left. Not done: big channel numbers in simple mode (no channel number in the data), loading screen counters (playlist core).

**Stage C, package 8 (T-129, logo, not device tested):** the chosen mark in the in-app mark, adaptive and themed icon, TV banner and legacy icons (`docs/brand/make_assets.py`). Not done: Manrope wordmark (no new font).

**Stage C, package 9 (T-130, leftovers, not device tested):** `Header.kt`, `Dropdown.kt`, `SportWatch.kt`, `UpdateCard.kt` on the tokens.

**Stage C, package 10 (T-131, open points, not device tested):** simple mode channel numbers (position in the row), grey error code in `ErrorState` (sports). Not done: loading screen counters (playlist core, wait for the database branches), active tab dot (no active tab exists).

**Styles (T-212a to T-212c, issue #300, not device tested):** section 2.6. Style tab first on Design and color (`SettingsHub.kt`), `StyleLogic.kt`, `AppSettings.applyStyle`, preview with the menu position (`DesignPreview.kt`), neutral quick tiles (`DS.TileNeutral`, `HomeScreen.kt`). Register B-209, B-210.

**Kicker without bar (T-213, not device tested):** `Kicker` (`Billboard.kt`) shows its text only, in every style; the row keeps the old bar height, so titles do not move. Register B-211.

**IMDb rating as text (T-214, not device tested):** `ScoreRow` (`HomeParts.kt`, banner meta line, poster info, expanded card) and the episode rows (`DetailScreen.kt`) show "IMDb 7.4" as text; `DS.ImdbYellow` is removed. The TMDB fallback in episode rows stays a badge. Register B-212.

**Accent marks (T-215, not device tested):** `AccentMark` (`Ui.kt`, `Look.accentMark`, `ThemeMath.markRgb`) for marks in 18 screen files (sidebar, settings tiles, header popup, quick menu editor, live list, playlist steps and notices, loading lines, progress lines, season and choice borders, sports, archive). Not changed: protected player and guide files (`PlayerControls.kt`, `PlayerGuide.kt`, `PlayerArchive.kt`) and fills. Register B-213. The "Slate" preset is lighter (#7C8BA1 / #B8C2D0, was #475569 / #E2E8F0), register B-216.

**Detail page hints and genre card (T-216, T-217, not device tested):** the options row of a series page shows only with a choice (`DetailOptionsLogic`); the home header keeps room for the genre detection card (`HeaderRoomLogic`). Register B-214, B-215. All follow-up tasks of the styles critique (T-213 to T-217) are done.

**Open:** Manrope font, posters without title, active tab dot, toggle and select rows, settings screens, dialogs, toasts, empty and error states, status colours, default background, logo, player parts, and the screens changed by the playlist branches (after those are merged into `dev`).

