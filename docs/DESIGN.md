# IPVIO Stream design rules

Status: **decided; stage A implemented** (T-112 rules, T-113 stage A, December 2026). The maintainer picked every rule below element by element from visual drafts. The "Today in code" columns describe the code before T-113; section 8 lists what T-113 already moved. The rest follows in later tasks, step by step. Each step has a visible effect on users, so each needs its own approved plan (CLAUDE.md section 6).

This file is the single source for how the UI looks. The skill `/ui-system` (`.claude/skills/ui-system/SKILL.md`) applies it, and `.claude/scripts/ui-check.sh` stops new hard-coded values from slipping in.

## 1. Character

IPVIO looks like a calm cinema remote, not a generic app template:

- Content first. Posters and pictures carry the colour; the chrome stays dark and quiet.
- Focus is **white**. Accent green is for the brand and small signals, never for the focus.
- Fast and plain motion: small scale-up, no bounce, no glow, no shadows on focus.
- Few shapes: small radius (6 dp) for pictures, full pills for anything you press, outlines for marks.
- Lines rather than filled boxes for secondary things (icons, marks, input fields, the guide).

What we avoid (the "generic AI app look"): coloured glows, big soft shadows, gradients on buttons, a gradient on every surface, many different corner radii, emoji icons, bouncy motion.

## 2. Tokens

The tokens live in `object DS` in `Ui.kt` and in `Look.kt`. New UI code uses the tokens, never raw numbers or `Color(0x…)`. Where a token is missing, add it to `DS` first.

### 2.1 Colours

| Token | Decided | Today in code |
|---|---|---|
| Background (default theme for new installs) | Deep blue `#070B14` | IPVIO Navy `#0B0F19` |
| Accent | Brand green `#4ADE80`, highlight `#86EFAC` (unchanged, user-selectable themes stay) | same |
| Brand gradient (logo only) | `#4ADE80` → `#2DD4BF` | green → blue in the 3D logo |
| Focus fill | White `#FFFFFF`, ink `#0B0F19` | `DS.FocusFill`, `DS.FocusInk` (same) |
| Error | `#FF4D4F` | `DS.Danger` `#FF6B6B` |
| Warning | `#FFB020` | `DS.Gold` `#FFD166` |
| Success | `#22C55E` | accent green |
| Surfaces | White overlays `DS.Overlay1`–`Overlay4`, `DS.Hairline` | same |

- Status colours are the same in every colour theme.
- Existing users keep the background they picked. Only the default for new installs changes (stored choice is user data, CLAUDE.md section 5).

### 2.2 Type

| Use | Decided | Today in code |
|---|---|---|
| Font pair | **Manrope** for titles and headings, **Inter** for everything else | Outfit + Inter |
| Page title (detail pages) | Manrope 44 bold | Inter 40 bold |
| Section header (above rows) | Manrope 26 bold, no mark on the left, item count on the right | Inter 22 bold, accent bar on the left |
| Body text (descriptions) | Inter 18 light, white | Inter 16 |
| Small text (meta, hints, times) | 15 sp semibold | mostly 13 sp grey |
| Technical values (player info) | monospace digits (tabular figures), compact | – |

- Manrope is not in `res/font` yet. Adding the font files is part of the font implementation task (a new asset, no new dependency).
- Every place where a draft said "Outfit" now means Manrope.

### 2.3 Corner radius

| Token | Value | Used for |
|---|---|---|
| `RadiusCard` | 6 dp | posters, live tiles, episode pictures, popups, settings tiles, notices |
| `RadiusField` | 12 dp | input fields, sidebar items |
| `RadiusPanel` | 22 dp | dialogs, toggle and select rows |
| `RadiusPill` | full (50 %) | buttons, tabs, filter pills, toasts, small pills |
| `RadiusBadge` | 6 dp | badges (LIVE, 4K, NEW, ARCHIVE, DEMO) |

Today `DS` has 8, 12, 16, 20 and 24 dp, and the code also uses 2, 4, 5, 6, 10 and 14 dp directly. The new scale replaces them.

### 2.4 Spacing and density

- Density: **compact**. Gap between cards in a row: 12 dp.
- Page margins stay as today: `DS.PageX` 48 dp, `DS.PageY` 28 dp (TV-safe area).
- Sizes are given in design units and scaled with `dpx()` / `spx()` (`DesignK.kt`), as today.

### 2.5 Lines

- Border at rest: 1 dp hairline (`DS.Hairline`).
- Focus border on pictures: 4 dp white.
- Icons: line icons, 2 dp stroke, round ends.

## 3. Focus and motion

These rules apply to every focusable element.

| Rule | Decided | Today in code |
|---|---|---|
| Focus colour | White everywhere (buttons, rows, tabs, cards, sidebar) | white on buttons, accent highlight on rows and cards |
| Focus on buttons, rows, tabs | White fill, dark ink | mixed |
| Focus on pictures (poster, live tile, episode) | 4 dp white border | 3 dp highlight border + shadow |
| Focus on input fields | White ring with a small gap around the field | highlight border |
| Scale | 1.04 | 1.07 |
| Duration | 160 ms, ease out, **no overshoot** | 200 ms |
| Shadow / glow | none | dark shadow (glow removed in round 14) |
| Screen change | hard cut, no animation | short settle (T-093) |

## 4. Components

"Accent" means the user's accent colour from `Look.kt`.

### 4.1 Buttons and controls

| Component | Rest | Focus |
|---|---|---|
| Primary button (e.g. "Play") | Pill, glass fill with 1 dp line | white fill, dark ink |
| Secondary button (Trailer, My list, small pills) | Pill, glass fill with 1 dp line | white fill, dark ink |
| Tabs in the header | Pill, glass; the active tab has a dot in front | white fill |
| Round header buttons | icon only, no surface | white fill |
| Toggle row (settings) | 22 dp, surface | white fill, dark ink, scale 1.04 |
| Select row (settings) | 6 dp, plain surface | white fill |
| Input field | 12 dp, line only | white ring with gap |
| Dangerous action (delete, reset) | red outline and red text (error colour) | white fill, red ink |
| Multiple choice | eye icon: visible / hidden | white fill |
| Colour choice (swatches) | small app preview per colour | 4 dp white border |
| PIN entry | dots plus a number pad of pills | white fill on the key |
| Filter | dropdown pills ("Genre: Thriller ▾") | white fill |

### 4.2 Cards and rows

| Component | Decided |
|---|---|
| Poster card | 6 dp, 2:3, **no title under the poster** (the title shows in the banner above the row) |
| Continue watching | poster 2:3 like every other row (as today) |
| Live tile | 6 dp, white focus border, progress of the current show |
| Progress | 3 dp hairline at the bottom edge, no track |
| Marks on posters | icons only, in a small dark circle |
| New episodes | outline badge "NEW" in accent |
| Locked content | blurred picture with a lock |
| Now playing | pulsing dot plus "Live" |
| Episodes | row with picture, text and progress |
| Seasons | round numbers only |
| Cast | round photos, name below |
| Rating | inside the meta text, with a divider (no badge) |
| Badges | 6 dp, outline only |
| Edge of a row with more content | small arrow at the edge |

### 4.3 Text blocks

| Component | Decided |
|---|---|
| Meta line under a title | text with dividers ("2019 \| 2 h 4 min \| 16+"), the year in accent |
| Section header | see 2.2 |
| Settings groups | heading plus one line of explanation |
| Key hints | grey text at the bottom with dividers |
| Notice | accent stripe on the left, no surface |
| Steps | numbers joined by a line (1 — 2 — 3) |

### 4.4 Overlays

| Component | Decided |
|---|---|
| Dialog | glass, 22 dp, centred |
| Popup (dropdown) | 6 dp, no border |
| Toast | glass pill at the bottom |
| Update prompt | dialog (glass, centred, with the news) |
| Sports alert | glass pill at the bottom, like a toast |
| Sports match | glass pill, one line |

### 4.5 States

| State | Decided |
|---|---|
| Loading | spinner only, in accent |
| Loading screen at start | logo with counters (channels, movies, series counting up) |
| Empty | ghost posters (dashed outlines) |
| Error | large text on the left, error code in grey |
| Downloads | ring that fills |

### 4.6 Screens

| Screen | Decided |
|---|---|
| Page background | vignette (edges slightly darker) on the theme colour |
| Home banner (billboard) | fade from the bottom only, picture free above |
| Sidebar | as today (12 dp, white focus) |
| Settings overview | tile grid, 6 dp tiles with icon |
| Search | own keyboard on the left, results on the right |
| Category list | plain list with counts on the right |
| Profiles | big circles with initial, name below |
| Phone pairing | QR code on the left, steps on the right |
| Sports table | striped rows |
| Multi view | names in a bar under each picture |
| Simple mode | big channel numbers, name below |
| TV guide | lines only, no blocks |
| Archive in the guide | outline badge "ARCHIVE" |
| Demo hint | outline badge "DEMO" in a corner |
| Picture size calibration | corners only |
| Phone pages | follow the phone's light or dark setting |

### 4.7 Player

The player is a protected area (CLAUDE.md section 5). These are design targets only; each needs an approved plan.

| Part | Decided |
|---|---|
| Controls | bar at the bottom on a dark gradient, free icons |
| Seek bar | thin bar with a preview picture above the knob |
| Channel info when zapping | as today: dark overlay with gradient |
| Next episode | glass card at the bottom right, picture and countdown, OK starts at once |
| Technical info | compact, monospace digits |
| Subtitle search | grouped by language |

## 5. Logo

Chosen mark: **a remote with a round hole and a white play sign**.

- Files: `docs/brand/ipvio-mark.svg` (colour) and `docs/brand/ipvio-mark-mono.svg` (one colour). The SVG is the master; app icons are made from it.
- Shape on a 100 × 100 grid: body 44 × 90, radius 22, centred. Gradient `#4ADE80` → `#2DD4BF`, top left to bottom right.
- Round hole r 14 at (50, 34), with a white play triangle inside. Two key slots 16 × 5.5 at y 57 and 67, and one dot r 3 at y 81. All three are cut out, so the background shows through.
- No other colours or gradients inside the mark.
- Wordmark: "IPVIO" in Manrope bold, white on dark, next to the mark.
- Monochrome (Android themed icon, small sizes): the body in one colour, the play stays a cut-out shape.
- In code since T-129: the chosen mark in `res/drawable/ic_brand_mark.png`, `banner.png`, `ic_logo_fg.png`, `ic_logo_mono.png` and the legacy launcher icons, all rendered by `docs/brand/make_assets.py`. The wordmark is not Manrope (no new font): the banner uses Inter Bold.

## 6. Rules for new code

1. Use `DS` / `Look` tokens and the shared components (`FocusButton`, `PillButton`, `SmallPill`, `Badge`, `PosterCard`, `LiveCard`, `SectionHeader`, `Field`). Do not copy their look into a screen.
2. No new `Color(0x…)` outside `Ui.kt`, `Look.kt` and `Brand.kt`.
3. No new `RoundedCornerShape(n.dp)` with a raw number. Use the radius tokens.
4. Focus is white, scale 1.04, 160 ms, no shadow, no glow.
5. Every new UI text goes through the dictionaries (German key, English column), as today.
6. Run `.claude/scripts/ui-check.sh` before reporting a UI change.

## 7. Implementation order (proposal, each step needs approval)

1. Tokens: add the new radius, colour and type tokens to `DS`; keep the old ones until no code uses them.
2. Focus and motion (scale, duration, white focus on rows and cards).
3. Buttons, tabs, rows, fields, badges.
4. Cards, section headers, meta line, poster without title.
5. Overlays, states, settings screens.
6. Font change to Manrope.
7. Default background for new installs, status colours.
8. Logo and app icons.
9. Player parts (protected area).

## 8. Implementation status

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

**Stage B, package 4 (T-117, View settings previews, not device tested):** `ViewSettings.kt`, `DesignPreview.kt`: the small pictures follow the new look (white focus frame, outline badge, glass pills, bottom-only fade). The real chips and swatches are in `SettingsHub.kt` (locked) and follow in stage C.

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

**Open:** Manrope font, posters without title, active tab dot, toggle and select rows, settings screens, dialogs, toasts, empty and error states, status colours, default background, logo, player parts, and the screens changed by the playlist branches (after those are merged into `dev`).

