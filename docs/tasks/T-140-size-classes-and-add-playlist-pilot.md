# T-140 – Size classes (TV, tablet, phone) and the Add Playlist screen as pilot

Status: **steps 1 to 3 written, pilot only, not compiled, not device tested** (updated 7 Dec 2026). Step 4 (tablet and phone layouts of Add playlist) is **not done** and moved to T-146. Needs a maintainer device test (B-099, B-100) before anything builds on it.

**Cleanup 7 Dec 2026 (docs only):** T-140 had grown into four jobs. They are now split so that each screen has its own task and plan, as in `docs/UI-WORKFLOW.md`:
- T-144: Back during a load also cancels Xtream interface requests (`PlaylistStore`, protected area, needs approval; was part of T-140 by mistake).
- T-145: `ListButton` correction (white focus, `OnAccent`, `RadiusPanel` instead of `RadiusButton`; findings F1 to F3).
- T-146: Add playlist on tablet and phone (T-140 step 4, 48 dp targets).
- T-147 Home, T-148 Detail, T-149 Live TV, T-150 Settings; the player only with its own plan.
- T-143 is reserved for the open pull request 228 (HLS non-IDR keyframes, renumbered from its T-109).
What T-140 itself delivered (code on this branch): size class token and 48 dp minimum (`SizeClassLogic.kt`), Add playlist on TV in two steps with the phone first, the list button look, the first-start update card unmounted, the loading screen (larger texts, one total count, no quotes). The Back fix is listed under T-144.

Source: critique of `AddPlaylistScreen.kt` (score 27/40, findings F1–F14, archive `.impeccable/critique/2026-12-06T12-31-39Z__ava-com-ipvio-stream-addplaylistscreen-kt-b9a773f1.md`) and the maintainer request to go through the whole app and adapt the phone and tablet views at the same time as the TV view.

## Goal

1. One shared **size class** for the whole app (TV, tablet, phone) as a token in `DS`, so every screen decides its layout the same way.
2. The Add Playlist screen (first screen of the app) becomes the pilot: one composition per size class, readable text, big QR on TV, touch targets of at least 48 dp on tablet and phone.
3. Afterwards: the rest of the app screen by screen, one task each (T-141 ff.), each with its own plan.

## Facts found in the code (verified by reading)

- `AddPlaylistScreen.kt` knows two classes only: `compact = widthDp < 900 || heightDp > widthDp`; everything else is drawn like a TV.
- The whole screen is drawn with `Density × 0.85` (TV) or `× 0.92` (compact). Text is `12/14/16/17 sp`, so it renders smaller than `docs/DESIGN.md` small text (15 sp) and body text (18 sp).
- On compact the phone card (QR, steps) is not drawn at all.
- `FocusButton(compact = true)` is about 36 dp high (9 dp padding, 16 sp text), below the 48 dp touch minimum.
- A tablet in landscape (width at least 900 dp) gets the TV composition.
- How the app detects TV versus tablet versus phone: see "Step 1 result" below (read, verified).

## Step 1 result: how the app tells the device classes apart (read only, 6 Dec 2026)

Verified in the code:

- **One device test only:** `MobilePrefs.isMobile(ctx)` = no leanback and no Fire TV feature, touchscreen present. It does not tell phone from tablet. Only `SettingsHub.kt` and `SettingsReset.kt` call it. Screens never ask it.
- **Phone and tablet run landscape by default.** `MobilePrefs.apply` sets `SCREEN_ORIENTATION_SENSOR_LANDSCAPE` (switch "landscape", default on, Settings > General). `docs/FAQ.md` says the same. Portrait exists only when the user turns that switch off. The manifest sets no orientation and handles `screenSize`, `orientation`, `density` and `uiMode` itself.
- **The whole UI is the TV design, scaled.** `App()` (`MainActivity.kt`) multiplies the density by `ThemeMath.uiFactor` (design width 960 dp; above 1000 dp scaled up to 2.0, below that scaled down to at least 0.72, so a 780 × 360 dp phone in landscape runs at about 0.72–0.8). On top of this a second scale exists: `Design.k = maxWidth / 1658`, used by `dpx()` / `spx()` on Home, movies, series, sidebar and header.
- **Add Playlist uses neither of the two helper functions.** It writes plain `dp` / `sp` and applies its own density (0.85 TV, 0.92 compact) on top of `uiFactor`. Relative to the 960 dp design basis a 12 sp hint is therefore drawn at about 10 sp; on a landscape phone it ends up smaller still (about 0.72 × 0.92 × 12 ≈ 8 sp). This corrects the critique wording: F1 is a relative size problem, absolute pixels depend on the device.
- **Only a few screens know a phone layout:** `compact` or a portrait test appears in `AddPlaylistScreen.kt` (20 times), `LiveNow.kt` (9), `ContentChoiceScreen.kt` (6) and in single places in `LiveTab`, `SportUi` and `Ui`. Every other screen assumes landscape.
- **Tablets** get the TV composition in landscape, with the uiFactor between 1 and 2 and no touch-size rule.
- **Touch:** 66 `clickable` modifiers; gestures (`pointerInput`, tap and drag) only in the player, `MultiView`, `Boomer`, `SportTab`, `SportUi`.

Consequence for the plan: a size-class token is not enough. Phone in portrait is today an unsupported, user-switched mode, so making phone and tablet "look good" means deciding **whether portrait becomes supported** (a product decision) and then reviewing every screen against the two scaling systems.

## Proposed steps (each step needs its own approval and test)

1. **Analyse (read only):** where the app already tells TV, tablet and phone apart (search for `screenWidthDp`, `isTv`, `UiModeManager`, `compact`); list the screens that already have a phone layout.
2. **Size class token:** `DS.SizeClass` (TV, TABLET, PHONE) from one function, pure logic in a `*Logic.kt` file with JVM tests. Touch target minimum 48 dp as `DS.TouchMin`.
3. **Add Playlist, TV:** remove the density override, text at the DESIGN.md sizes, QR at 220 dp or more, expert controls (user agent, box model, backup servers) behind one "Advanced" entry, one clear primary action.
4. **Add Playlist, tablet and phone:** tablet in two columns for touch and remote; phone in one column with Paste, File and Backup first (sending from a phone makes no sense on a phone).
5. **Behaviour register and CHANGELOG** entries, test steps for Fire TV, tablet and phone.

## Affected files (expected)

`Ui.kt` (new tokens only), new `SizeClassLogic.kt` and test, `AddPlaylistScreen.kt`. No change to `PlaylistStore`, `PhoneImport`, the phone-remote routes, stored names or the dictionaries' German keys. New UI texts go through the dictionaries in every language.

## Acceptance criteria

- On TV: no text below the DESIGN.md small size; the QR is readable from 3 m; focus order starts on the primary route; all existing ways to add a playlist still work (M3U, Xtream, Stalker, clipboard, file, backup, phone send, resume after interruption, demo mode).
- On tablet and phone: every touch target at least 48 dp; no text clipped at font scale 1.3; both orientations work.
- `ui-check.sh` stays at baseline; `behaviour-check.sh` reports 0 missing markers.

## Risks

- Visible change for every user on the first screen and on every device class (CLAUDE.md section 6).
- The phone-remote receiver (`PhoneImport`) is started from this screen; the layout change must not change when it starts or stops.
- Focus and scrolling on the D-pad cannot be checked here (no device, no emulator).
- Phone and tablet rendering is **not verifiable** from this session; only the maintainer can confirm it.
- Open decisions are listed below; nothing is implemented until they are answered.

## Decisions (maintainer, 6 Dec 2026)

1. TV direction: **phone-first in two steps** (step 1: big QR plus "Enter manually"; step 2: only the fields of the chosen mode).
2. Stays as visible as today: **Stalker and Xtream** as equal choices next to M3U. Backup restore and "Continue without playlist" were not marked, so they may move into a quiet footer line (F12) and out of the scrolling row (F11).
3. Scope: **all 14 findings** (F1–F14), split into subtasks (steps 3 and 4 above, plus the P2/P3 items as step 4b).
4. Order after the pilot: **loading screen and start**, then Home (T-141 ff.).
5. Phone and tablet are adapted in the same pass as the TV view (maintainer request, same day).
6. **Landscape stays** the default on phone and tablet (decided after step 1). Portrait support is not part of this task; the phone and tablet work is about touch size, legibility and the use of tablet space in landscape. Revisit portrait later as its own task.

Still awaiting approval: this plan as a whole. No code is written until the maintainer says so.

## Step 2 result (6 Dec 2026, written, not compiled, not run)

- New `SizeClassLogic.kt` (pure Kotlin): `SizeClass` TV / TABLET / PHONE; `of(isMobile, smallestWidthDp)` (not mobile = TV; mobile from 600 dp = tablet, else phone); `touchMinDp`, `isTouch`.
- `Ui.kt`: `DS.TouchMin` (48 dp) and `@Composable currentSizeClass()` (reads `MobilePrefs.isMobile` and `smallestScreenWidthDp`). Nothing calls them yet, so nothing on screen changes.
- Test `SizeClassLogicTest.kt`, row T38 in `docs/TESTING.md`, CHANGELOG line.
- Checks that ran: `ui-check.sh` at baseline, `behaviour-check.sh` 227 markers 0 missing. Not run: Gradle, JVM tests, any compile (no Android SDK or Kotlin compiler here). The 600 dp border is the Android tablet convention, not measured on the maintainer's devices.
- No behaviour register entry: no visible behaviour yet.

## Step 3 result (6 Dec 2026, TV only, written, not compiled, not run)

- `AddPlaylistScreen.kt`: on TV (`currentSizeClass() == TV`) two steps. Step 1: the other ways on the left ("Enter manually", restore backup, continue without playlist / cancel, error text, the unchanged notice), the phone card on the right (`PhoneCardTv`: QR 220 dp, "Waiting for your phone …", WLAN line, address and code). Step 2: `ModeTab` choices (a dot marks the chosen mode, so a chosen mode no longer looks like the "Add" action: F4), only the fields of the chosen mode, "Advanced" for the user agent, box model and backup servers (F3), "Add", "Back". No density override on TV (F1), hint text at 15 sp and body at 18 sp (`DS.TextHint`, `DS.TextSection`, new). No buttons in horizontal scroll rows on TV (F11), demo exit and cancel stand in the column. Tablet and phone: old layout unchanged (step 4).
- Kept as before: all load paths, `startLoad` (hoisted, same code), the phone receiver (a login sent from the phone now also switches to step 2), the German keys of all existing texts (the error texts still say "right": the phone card stays on the right), the notice text (not shortened, F6 is solved by its place and size, not by copy).
- New files: `AddPlaylistStepLogic.kt` and `AddPlaylistStepLogicTest.kt` (start step, Back rule). New texts in `DictPhone.kt` (German and English only; the other 12 languages show English until translated, `pre-release-check` will report this). Register entry B-099, CHANGELOG, TESTING T39.
- Findings covered on TV: F1, F2, F3, F4, F6 (position), F7, F8 (static status line only: the card cannot see a phone connect), F9 partly, F11, F12 (footer buttons, still buttons), F14 (error shown in both steps, not yet space reserved). Not done: F13 (the step line is gone with the numbered steps on TV, still in the old layout), F14 reserved space.
- Checks that ran: `behaviour-check.sh` 230 markers 0 missing, `ui-check.sh` at baseline, `protected-check.sh` (against the last commit) no change in protected identifiers, brace check of the edited file. Not run: Gradle, compile, JVM tests, device. **Compile errors are possible** (Compose code written without a compiler).

## Step 3 follow-up (6 Dec 2026, maintainer feedback on the first build)

Done in the same branch, not compiled, not run: one size for all buttons; the phone card starts at the height of the left column; the first-start update card is no longer mounted; step 2 keeps the phone card on the right; eye in the password field (`Field(trailing = …)`); "Advanced" reads "Simple" when open; serial number and device IDs of a portal moved behind "Advanced"; no file picker: a window with the phone page address; new phone-remote page `GET /restore` (restore only, same code check as `POST /restore`) that is linked from the phone page only when no full transfer page exists. The phone-remote route is new, existing routes and parameters are unchanged (CLAUDE.md section 5); requested by the maintainer (section 6, transfer). Test `PhoneImportTest.restoreOnlyPage_linkedOnlyWithoutTransfer`. The background stays the theme colour with the vignette (DESIGN.md 4.6): depth comes from the phone card; a lighter default background would be a separate decision.

## Button look (6 Dec 2026, maintainer pick)

Drafts A to F were compared on a private page; the maintainer chose **D** (dark list row with an arrow) and asked that the main action is marked like the green "Add" of draft C. Implemented as `ListButton` (`Ui.kt`) with `DS.RadiusButton` (8 dp) and `DS.ButtonHeight` (52 dp), used on the TV Add playlist screen only. Proposed text for `docs/DESIGN.md` (the maintainer edits that file): section 4.1 "Buttons": list row (white overlay fill, 8 dp, minimum 52 dp, label left, arrow right); the main action of a screen is filled with the accent colour with dark ink and keeps it on focus (white ring, 2 dp, 3 dp gap); every other button turns white with dark ink on focus; side-by-side buttons are centred without arrows. Next: the rest of the app, screen by screen, after the maintainer has seen this screen on the device. `FocusButton`, `PillButton` and `SmallPill` stay until then.

## Documentation needed

`docs/BEHAVIOUR-REGISTER.md` (new entry for the Add Playlist screen per size class), `CHANGELOG.md`, `docs/DESIGN.md` (size classes; maintainer edits it), `docs/TESTING.md` (new JVM tests).

## Test results

Not run (no Gradle, no Android SDK, no device here). `behaviour-check.sh` (239 markers, 0 missing) and `ui-check.sh` (at baseline) run on 7 Dec 2026 after merging `dev`. The maintainer's device tests of B-099 and B-100 are open.
