# T-224 – Phone usability audit and fixes (every element visible and usable on a phone)

## Goal

On a phone (`SizeClass.PHONE`, touch, no remote) the main features must work and every element on every screen must be visible and usable by touch. TV and Fire TV behaviour must not change.

**Maintainer decision (11 Dec 2026), replaces the T-146 rule "best effort, no extra effort for tablet and phone":** the phone version is now a target. The most important features must work, and all elements must be visible and usable in the phone version. The audit must be thorough: every screen, dialog, tab and panel, not a sample.

Work in phases. Phase 1 (audit) is read-only. Fixes start only after the maintainer approves the plan (CLAUDE.md section 7; the player is a protected area, section 5).

## Facts already known (verified by reading, 11 Dec 2026)

- `MobilePrefs.isMobile(ctx)` (`MobilePrefs.kt`): no Leanback, no Fire TV feature, touchscreen present. Phones default to landscape (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`). Settings > General can switch that off (pref file `ipvio_mobile`, key `landscape`; protected, do not rename).
- `SizeClassLogic` (T-140): `TV`, `TABLET` (smallest width >= 600 dp), `PHONE`; `isTouch()`, `touchMinDp()` = 48 dp. Compose helper `currentSizeClass()` in `Ui.kt:243`, token `DS.TouchMin`.
- Only a few places use the size class yet: `AddPlaylistScreen.kt` (TV vs touch composition), `HeroButton` in `HomeParts.kt:209` (48 dp on touch), `HomeLayout.kt`, `MenuEditor.kt`, `SettingsHub.kt:696` (mobile branch), `SettingsReset.kt`. Everything else is built for a 16:9 TV screen and the remote.
- 27 files use `onKeyEvent` / `onPreviewKeyEvent`; the player alone has 11. `PlayerScreen.kt` already has `detectTapGestures` (line ~1315) and a `BackHandler`.
- Earlier phone work: T-140 (size classes, Add playlist pilot), T-146 (Add playlist tablet and phone, plan only), T-147 (Home, step 1 done). Read their task files, do not repeat their analysis.
- Small pills: 48 dp by default (B-131); Settings 48 dp targets (B-120); some screens 48 dp (B-123).

## Phase 1 – Audit (read-only)

### 1a. Inventory

List every reachable screen, tab, dialog, overlay and panel with the file that draws it and how it is reached (start from `MainActivity.kt`, `Nav.kt`, `Sidebar.kt`, `TopTab.kt`, `SettingsTabs.kt`). The Composable files to cover (from `grep -l @Composable`, without `*Logic.kt` and `Dict*.kt`):

AddPlaylistScreen, ArchivePage, Billboard, Boomer, BrowseScreen, CastUi, CategoriesScreen, Components, ContentChoiceScreen, DemoMode, DesignPreview, DetailScreen, Donate, DownloadUi, DriveUi, Dropdown, DualView, EpgPicker, FavReorder, FitCalibration, GuideSearch, Header, HomeLayout, HomeParts, HomeScreen, ListImportUi, LiveNow, LivePreview, LiveSettingsUi, LiveTab, LoadingOverlay, MenuEditor, MultiView, NetSettings, PhoneEdit, PlayerArchive, PlayerButtonPrefs, PlayerControls, PlayerGuide, PlayerLive, PlayerPanels, PlayerScreen, PlayerTech, PlaylistEditDialog, Profiles, RemoteUi, SearchScreen, SectionPlaylistUi, SettingsExtra, SettingsHub, SettingsTabs, Sidebar, SportAlerts, SportHub, SportLeague, SportMatch, SportSettings, SportTab, SportTable, SportUi, SportWatch, SubSearchUi, ThemeCard, TlsConsentDialog, TopTab, TrailerDialog, TrailerPreview, TransferUi, UpdateCard, UpdatePrompt, ViewLive, ViewSettings, Visuals, VpnSettings, WhatsNew (plus `Ui.kt`, `Keys.kt`, `Nav.kt`, `MainActivity.kt`).

### 1b. Checklist per screen (phone: about 360 x 640 dp in landscape = 640 x 360 dp; also check 320 dp smallest width, font scale 1.3)

1. **Reachable by touch:** every action that works with OK / D-pad (`onKeyEvent`, `onPreviewKeyEvent`, `Keys.kt`) also has a tap (`clickable`, `Button`, `pointerInput`). List every key-only action: Left/Right to switch, long OK, colour keys, Menu key, number keys, channel up/down.
2. **Visible without focus:** nothing that only appears while focused (buttons on tiles, details, hints, scroll arrows). On a phone nothing is focused.
3. **Fits the screen:** fixed widths and heights (`.width(…dp)`, `.height(…dp)`, `dpx(…)`, `requiredSize`, 1920/1080 assumptions) that overflow 640 x 360 dp; rows without `horizontalScroll`; columns without `verticalScroll` / `LazyColumn`; text without `maxLines` / ellipsis that pushes buttons off the screen; dialogs taller than 360 dp.
4. **Scrolls by touch:** lists and pages that only scroll by moving focus (e.g. `bringIntoView`, `scrollToItem` on focus) must also scroll by swiping.
5. **Touch target size:** at least 48 dp (`DS.TouchMin`) for every tappable element on touch.
6. **System areas:** status bar, navigation bar, gesture area and display cut-out (`WindowInsets`, `systemBarsPadding`, `safeDrawing`); content or buttons under the bars.
7. **Keyboard:** text fields (search, add playlist, playlist edit, API keys, PIN) are not hidden by the on-screen keyboard (`imePadding`), the keyboard opens on tap and closes on done.
8. **Back:** the system back gesture / back button does the same as the remote Back on every screen and dialog (`BackHandler`), and never leaves the app by surprise.
9. **Player (protected area, plan only):** tap shows / hides the controls; every control is tappable (play/pause, seek, audio, subtitles, channel list, EPG, aspect, speed, next episode); seek by tap or drag; channel switching without channel keys; the guide and panels fit and scroll; rotating the device keeps playback.
10. **Orientation:** landscape (default) must be fully usable. Portrait is out of scope (D1).
11. **Text input on TV-style pickers:** number pads, on-screen keyboards or pickers built for the remote are usable by touch.

### 1c. Output of phase 1

- `docs/quality/mobile-audit-2026-12.md`: one section per screen, every finding with file:line, which checklist point, severity (**blocker** = feature not usable on the phone, **major** = element hidden / clipped / hard to hit, **minor** = cosmetic), and a proposed fix that only applies on touch (guarded by `currentSizeClass()` / `isTouch`).
- A priority list: first the main flow (first start and add playlist, Home, Live TV with channel switching, Movies and Series browse, Detail, player, search, favourites, settings needed to set up the app), then the rest.
- A split into subtasks T-224a, T-224b, … (one screen group each), each with files, acceptance criteria and the register entries it touches.
- A short device checklist for the maintainer (phone, landscape) for the main flow only.

## Phase 2 – Fixes (after approval, one subtask at a time)

- Every fix is guarded so the TV path is unchanged (`SizeClass.TV` keeps today's code). Prefer a shared fix in `Components.kt` / `Ui.kt` (e.g. a touch-aware clickable modifier, a scroll wrapper) over the same fix in 40 files, but only where the shared component already exists (do not invent architecture; CLAUDE.md section 2.4).
- Testable decisions go into `*Logic.kt` with JVM tests (CLAUDE.md section 17), e.g. layout choices per size class.
- Each subtask: register entry (`docs/BEHAVIOUR-REGISTER.md`), `behaviour-check.sh`, `ui-check.sh`, `/ui-system` rules (`docs/DESIGN.md`), CHANGELOG, TESTING.md, WORK_STATE.

## Not changed

- TV and Fire TV behaviour, focus order and key handling (every register entry with key steps must still pass).
- SharedPreferences names and keys (`ipvio_mobile` / `landscape` included), stored file names, backup JSON keys.
- Manifest components; phone-remote routes (`/r`, `/b/CODE`, `/edit`).
- German UI source strings (translation keys); new texts go through a `Dict*` file with all languages.
- Player and IPTV core: only after an approved plan.
- No new dependencies, no Gradle changes.

## Acceptance criteria

1. The audit file lists every screen from 1a; none is marked "not checked" without a reason.
2. Every blocker and major finding in the main flow is fixed or has an approved reason to stay.
3. On a phone in landscape every element of the main flow is visible (nothing clipped or off screen at font scale 1.0 and 1.3) and every action is possible by touch.
4. Touch targets on touch devices are at least 48 dp.
5. System back works on every screen and dialog.
6. TV: `behaviour-check.sh` 0 missing, the TV test steps of the touched register entries pass (maintainer).
7. JVM tests for every new `*Logic.kt` decision.

## Risks

- Large change spread over many files; risk of TV regressions (see B-register history). Mitigation: size-class guards, small subtasks, register check each time.
- Player changes touch a protected area.
- Cannot be compiled or tested here; phone layout problems are found by reading only. The maintainer's device check (or Firebase Test Lab Robo test) is the real test.

## Decisions (maintainer, 11 Dec 2026)

- **D1 Portrait:** landscape is enough. Landscape is the required target; portrait is not audited (only nothing may crash when the landscape setting is off).
- **D2 Tablet:** the same rules apply to tablets. Fixes are guarded by `isTouch` (phone and tablet), TV unchanged.
- **D3 Device check:** once, after all main-flow subtasks are done (maintainer, 11 Dec 2026). Each subtask still lists its short landscape test steps; the maintainer runs them together at the end of the main flow.

- **Plan approved (maintainer, 11 Dec 2026):** subtasks T-224a to T-224l as in `docs/quality/mobile-audit-2026-12.md` section 13, including the player subtask T-224h (protected area approved within that scope). Each subtask runs in its own session (Sonnet or Opus, effort at most medium).
- **D4 System bars:** immersive mode on phone and tablet (bars come back with a swipe).
- **D5 Home calm trailer on touch:** off.
- **D6 Detail trailer autoplay on touch:** off.
- **D7 Live TV:** one tap starts the channel (unchanged).
- **D8 Donate links:** a tap opens the existing link in the browser on touch.
- **D9 Search on touch:** system keyboard by default; the app keyboard stays the TV default.

## Documentation

`docs/quality/mobile-audit-2026-12.md` (new), `docs/BEHAVIOUR-REGISTER.md`, `docs/DESIGN.md` (touch rules section if one is added), `docs/TESTING.md`, `docs/FEATURES.md` (phone support), `CHANGELOG.md`, `docs/tasks/WORK_STATE.md`.

## Test results

Phase 1 (11 Dec 2026): audit written to `docs/quality/mobile-audit-2026-12.md` (read only; not compiled, not device tested). 5 blockers, about 60 majors, about 45 minors; subtasks T-224a to T-224l; open decisions D4 to D9 and the player plan. No app code changed.

## Status

Needs maintainer approval before implementation (player is a protected area; visible effect for phone users).

Phase 1 done (11 Dec 2026). Plan and D4 to D9 approved (11 Dec 2026); phase 2 starts with T-224a.
