# Issue #300 – Modern UI themes and customizable app styles: plan and design proposal (T-212)

> **Superseded (December 2026):** the look described here is not current. [DESIGN.md](../DESIGN.md) is the binding design system.

Status: **approved as recommended (maintainer, 10 Dec 2026); in implementation.** T-212a (model and storage), T-212b (style tab), T-212c (treatments) and T-212d (docs, `docs/DESIGN.md` 2.6) are done, and so are the follow-up tasks T-213 to T-217 from decision D8 (findings F3, F4, F5, F9, F10, F11 resolved); not device tested; see section 7 for the decisions. Task file: `docs/tasks/T-212-issue-300-ui-styles-plan.md`.

Issue #300 asks for "several modern UI themes and styles the user can choose from", for example a clean minimalist style, a modern dark theme and a premium-looking interface for large screens, covering layout, colour scheme, menu style and home screen design.

Method: the `impeccable` skill (critique and shape, native Android path: design review only, no detector, no device). Its colour, radius, font and motion suggestions were checked against `docs/DESIGN.md`; every value below is an existing token or preset of `Look.kt` / `Ui.kt`. No new colour, radius, font or motion value is proposed.

Visual sketch (not pixel-exact, no real posters): `docs/design/issue-300-styles-sketch.jpg`, source `issue-300-styles-sketch.html` in the same folder.

![Four styles on the home screen](issue-300-styles-sketch.jpg)

---

## 1. What exists today (read in the code on `dev`, head `d8e6b56`)

The app already has most of the controls the issue asks for. They are spread over four settings pages and none of them changes the look in one step.

| Lever | Where (English label) | Stored as | Scope | Code |
|---|---|---|---|---|
| Ready designs (7: colour theme + background in one click, e.g. "Night owl", "Midnight snack") | Design and color > Color theme | computed from `look_accent` + `look_bg` (no own key) | per profile | `Look.DESIGNS`, `SettingsHub.kt` `DesignPage` |
| Colour theme (12 presets + "Custom colours" with two colours) | Design and color > Color theme | `look_accent`, `look_custom`, `look_custom2` in `ipvio_settings` | per profile | `Look.ACCENTS`, `Look.CUSTOM` |
| Background (10: "IPVIO Navy", "Midnight", "OLED black", "Graphite", "Deep blue", ...) | Design and color > Background | `look_bg` | per profile | `Look.BGS` |
| Animations (Off, Subtle, Normal) | Design and color > Animations | `look_motion` | per profile | `Look.MOTION` |
| Display size, font, text size, screen margins, clock | Design and color > other tabs | `look_scale`, `font2`, `text_scale`, `fit_x/y`, `show_clock` | mixed | `Look`, `General` |
| Menu position (Left, Right, Top) and "Always with text" | View > Menu | `pos`, `labels` in `ipvio_side` | per profile | `SidebarPrefs` (`Sidebar.kt`) |
| Home screen "Big preview" or "Classic" | View > Home | `home_classic` in `ipvio_general` | **device-wide** | `General`, `BillboardLogic` |
| "Banner changes" (never, 6, 9, 15 s) | View > Home | `hero_sec` | device-wide | `General` |
| Card "Picture" (Cover / Still image), "When highlighted" (Info on the poster / Wide scene image), card size | View, header quick menu | `card_art`, `preview_style`, `card_size` | device-wide | `General` |
| "Trailer on the home screen" | General | `trailer_home` | device-wide | `General` |
| Home rows: order, visibility, quick tiles | Customize home | `ipvio_homelayout`, `home_tiles` | per profile / device-wide | `HomeLayout.kt` |
| Menu entries and order | Menu | `menu_order`, `menu_hidden` | per profile | `MenuEditor.kt` |
| "Weak device" (switches off animations, background picture, poster preview) | General > Device performance | `device_perf` | device-wide | `DevicePerf` |

Facts that shape the plan:

- **Storage scopes differ.** `ipvio_settings` and `ipvio_side` go through `Profiles.sp` (suffix `_p<ID>` per profile). `ipvio_general` is opened with `getSharedPreferences` directly (`General.kt:132`), so home layout, banner, trailer and card picture apply to **all profiles**.
- **Backup and Drive sync** copy whole preference files (`Backup.kt` reads `.all` of every file in `NAMES`; `ipvio_settings`, `ipvio_general`, `ipvio_side` are in the list). A new key in `ipvio_settings` therefore travels in backups and Drive sync without a change to `Backup.kt`.
- **Colour preset indices are stored.** `Look.CUSTOM == ACCENTS.size` (12). Appending a colour preset would turn every "Custom colours" user into the new preset unless a `look_ver` migration moves index 12 to 13. Backgrounds (`BGS`) and ready designs (`DESIGNS`) can be appended safely (the comment in `Look.kt` says so for `BGS`; `DESIGNS` is not stored).
- **New installs** start on "Deep blue" (`LookDefaultsLogic`, T-126); older installs keep "IPVIO Navy" or their choice.
- **A light theme is out of reach** as a refactor: `Color.White` is hard-coded 381 times in 63 files (count on `dev`), and `Tok.TextHi/Mid/Low` and `Muted` are fixed light greys. A light theme would mean touching most screens, which conflicts with CLAUDE.md principle 1 (refactor, do not rewrite). It is also against the brand line in `PRODUCT.md` (dark and quiet, white focus).

---

## 2. Critique of the current screens (impeccable method)

Method: design review only (detector not applicable, native platform). Targets: home screen, sidebar, series detail page and the appearance settings, as the issue touches them. Evidence: the code on `dev` plus `docs/screenshots/homescreen.jpg`, `details_series.jpg` and `settings.jpg`. **The screenshots are from 4 Dec 2026, before redesign stage C and T-161/T-163**. Each finding below was checked against the current code. The settings tiles in `settings.jpg`, for example, are no longer coloured (they use `DS.Overlay1` now), so they are not a finding.

### Design health score (appearance and customization)

| # | Heuristic | Score | Key issue and what earns the next point |
|---|---|---|---|
| 1 | Visibility of system status | 3 | Live preview of colours on the Design page works well. A background task card covering the header buttons is **unverified** in current code (F11) |
| 2 | Match system / real world | 3 | Words are plain ("Big preview", "Classic"). F8 -> 4 (the user cannot tell which settings are per profile) |
| 3 | User control and freedom | 3 | Each settings page has its own reset; there is no way back to "the IPVIO look" in one step. F1 -> 4 |
| 4 | Consistency and standards | 2 | Two accent marks on the kicker (F3), filled yellow IMDb badge against DESIGN.md 4.2 (F4), theme-independent tile hues (F2). F2, F3 -> 3 |
| 5 | Error prevention | 3 | Custom colour 2 warns below 3:1. The "Slate" preset itself fails 3:1 for the active menu icon (F5). F5 -> 4 |
| 6 | Recognition rather than recall | 2 | The look is assembled from four pages; the default look is not one of the visible choices on a new install (F1, F6). F1, F6 -> 3 |
| 7 | Flexibility and efficiency | 3 | Many levers exist for power users; no shortcut for everyone else (F1) |
| 8 | Aesthetic and minimalist design | 3 | Calm, content-first chrome. The five saturated quick tiles and the yellow badge are the loudest things on screen after the posters (F2, F4) |
| 9 | Error recovery | 3 | Reset per page exists (`SettingsResetLogic`); no undo for a single change |
| 10 | Help and documentation | 3 | Every setting has a hint line; no overview of what the app's look consists of |
| **Total** | | **28/40** | **Good** (solid base; the weak spots are discoverability and consistency, not the visual language) |

### Design specificity verdict

The current look is authored for this product: white focus at 1.04, 6 dp pictures, pills for anything pressable, a dark vignette, posters carry the colour. It would not pass as a generic app template. The weakness is not the look but its **assembly**: issue #300 asks for things that mostly already exist (menu on top, classic or cinema home, still-image cards, OLED black, ten backgrounds, twelve colour themes), and the reporter did not find them. The biggest opportunity is a **named, one-step style** over the existing levers, not new visual languages.

### What works

- One focus language everywhere (white fill or 4 dp white frame, 1.04, 160 ms, no glow). It reads from 3 m and is cheap on weak boxes.
- The sidebar: icons only by default, active entry as an accent tint (`Sidebar.kt:353`), white on focus. Accent as a small signal, as DESIGN.md asks.
- The Design page previews a colour before OK (`DesignPreview`), so trying is free.

### Findings

| ID | P | H | Where | What | Fix |
|---|---|---|---|---|---|
| F1 | P1 | 6, 3, 7 | Design and color, View, Customize home, Menu | The look is spread over four pages and 15+ controls; there is no one-step style and no way back to the default look in one step. Issue #300 is mostly this problem | A "Style" choice as the first tab of Design and color (this plan) |
| F2 | P2 | 4, 8 | `HomeParts.kt` `QuickTileCard`, tokens `DS.TileLive` … `DS.TileMyList` (`Ui.kt`) | Five fixed hue gradients (orange, blue, violet, red, teal) that ignore the colour theme. They compete with poster art and clash with most themes (red "Favorites" tile next to a "Rosé" accent) | A neutral tile tone (theme surface + accent icon) for the new styles; the IPVIO style keeps the hues |
| F3 | P2 | 4 | `Billboard.kt:224` `Kicker` | Accent bar plus accent text on one small label; DESIGN.md 2.2 removed the accent bar from section headers | No bar in the Minimal style; the global decision stays with the maintainer (see D8) **Resolved by T-213 (bar removed in every style).** |
| F4 | P2 | 4, 8 | `HomeParts.kt:167`, `DetailScreen.kt:898` (`DS.ImdbYellow`) | Filled yellow IMDb badge; DESIGN.md 4.2 says "rating inside the meta text, no badge". The largest saturated block on screen after the picture | Out of scope for #300 (a global rule, not a style). Own task (D8) **Resolved by T-214.** |
| F5 | P2 | 5 | `Look.ACCENTS` "Slate" (`#475569` / `#E2E8F0`), `Sidebar.kt:353` | Colour 1 on the "Graphite" background is 2.45:1, so the active menu icon and the kicker bar fall below 3:1. Colour 2 against the white focus is 1.23:1, so highlight text looks like focus | Styles do not change the accent (this plan). Own task: active menu ink from colour 2, or lift colour 1 to 3:1 (D8) **Resolved by T-215 (mark rule for every theme; "Slate" now #7C8BA1 / #B8C2D0).** |
| F6 | P2 | 6 | `Look.DESIGNS` "Night owl" (IPVIO green on "IPVIO Navy") | A new install starts on "Deep blue", so no ready design is ticked; the default look is not visible as a choice | The IPVIO style is ticked when no style is stored |
| F7 | P2 | 6 (cognitive load) | Design and color > Color theme | 7 ready designs, 12 themes and "Custom colours" on one tab: 20 cards, far over the four-option working-memory limit | Style tab first; most users stop there |
| F8 | P2 | 2 | `General.kt:132` vs `Profiles.sp` | Colours and menu are per profile, home layout and card picture are device-wide. A style that spans both changes other profiles silently | Say it in the style tab; decision D4 |
| F9 | P3 | 4 | `DetailScreen.kt:697` | "applies to all episodes" stands alone under the action row; it is unclear which button it belongs to | Out of scope; note for a detail-page task **Resolved by T-216.** |
| F10 | P3 | 4 | Detail page, season column | The key hint "Right = next season · Left = seasons" sits in the content; DESIGN.md 4.3 puts key hints at the bottom | Out of scope; note for a detail-page task **Resolved by T-216 (the hint is no longer in the code).** |
| F11 | P3 | 1 | Home header, top right (`homescreen.jpg`, 4 Dec) | The "Detecting genres" card covers the bell and profile buttons. **Unverified** on the current build | Check on device; own task if it still happens **Resolved by T-217.** |

P0 0, P1 1, P2 7, P3 3.

### Persona red flags

- **Jordan (first-timer, has just added a playlist):** wants "a modern dark look". Opens Settings, sees "Design and color", gets 20 colour cards. Moving the menu to the top is on a different page ("View"). Gives up or changes only the colour.
- **Alex (power user):** fine today; every lever exists. Risk in this plan: a style must never wipe the hand-tuned settings without saying what changes. The plan shows the list of changes before OK.
- **Sam (low vision, 3 m):** "Slate" makes the active menu icon nearly invisible (F5). A style must not pick an accent; it keeps the user's.
- **Family member in Simple mode (PRODUCT.md users):** Simple mode is its own screen (`Boomer.kt`) and is **not touched** by any style. The person who sets up the TV for others picks the style once.

### Questions to consider

- Is #300 a request for new looks, or for finding the existing ones? The code says the second; the plan answers both with the least new code.
- Does a "premium" style earn its place when the default "Big preview" home already is the cinema look? (See style D.)

---

## 3. The proposal: styles as named presets over existing settings

**Idea.** A style is a **named bundle of existing settings** (layout, menu, home screen, background) plus at most **two style treatments** that settings cannot express today (quick tile tone, kicker bar). The colour theme (accent) is **not** part of a style: it stays the user's personal choice, so "Custom colours" users lose nothing and no colour preset index moves.

**Selection.** A new first tab "Style" in Settings > Design and color, with one card per style (a `ThemeCard`-like miniature that also shows where the menu sits). Highlighting a card shows, under the cards, the list of what will change ("Menu: Top · Home: Big preview · Background: OLED black"). OK applies the style; a toast confirms. The other tabs stay as they are, and every setting can still be changed by hand afterwards.

**Storage.** One new key, `look_style` (Int) in `ipvio_settings` (per profile, like the colours): 0 IPVIO, 1 Minimal, 2 Modern dark, 3 Cinema. **Missing key = 0 = today's look**, so no migration and no `look_ver` step. The key is added to the Design reset group (`SettingsResetLogic`, `DESIGN` set). Backup and Drive sync carry it without change (section 1).

**What a style writes** (all existing keys; values are existing options):

| Setting (English label) | Key (file) | Scope | A IPVIO (default) | B Minimal | C Modern dark | D Cinema |
|---|---|---|---|---|---|---|
| Background | `look_bg` (`ipvio_settings`) | profile | 4 "Deep blue" | 3 "Graphite" | 2 "OLED black" | 1 "Midnight" |
| Colour theme | `look_accent` | profile | unchanged | unchanged | unchanged | unchanged |
| Menu position | `pos` (`ipvio_side`) | profile | Left | Left | Top | Left |
| Menu "Always with text" | `labels` (`ipvio_side`) | profile | off | off | off | on |
| Home screen | `home_classic` (`ipvio_general`) | device | Big preview | Classic | Big preview | Big preview |
| Banner changes | `hero_sec` | device | every 9 s | never | every 9 s | every 15 s |
| Trailer on the home screen | `trailer_home` | device | on | off | on | on |
| Card picture | `card_art` | device | Cover | Cover | Still image | Cover |
| When highlighted | `preview_style` | device | Info on the poster | Info on the poster | Wide scene image | Wide scene image |
| Quick tile tone (new treatment) | from `look_style` | profile | hues (today) | neutral | neutral | hues |
| Kicker accent bar (new treatment) | from `look_style` | profile | yes (today) | no | yes | yes |

Not written by any style: colour theme, animations, display size, font, text size, screen margins, home row order and visibility, menu entries, card size, Simple mode, player settings. Those stay as the user set them.

### Style A – IPVIO (default, today's look)

- **Look:** IPVIO green on deep blue, calm cinema chrome, hued quick tiles (when shown), green kicker with bar. Exactly what new installs see today.
- **Tokens:** background `BGS[4]` `#070B14`, surface `#101828`, surface 2 `#1A2540`; text `Tok.TextHi` `#F4F6FB`; muted `Tok.TextLow`/`Muted` `#A0A6B8`; focus `DS.FocusFill` `#FFFFFF` with `DS.FocusInk` `#0B0F19`; accent `Look.accent1/2` (user's, default `#4ADE80` / `#86EFAC`); status `DS.Error` `#FF4D4F`, `DS.Warning` `#FFB020`, `DS.Success` `#22C55E`, `DS.LiveRed` `#FF3B5C`.
- **Changes vs today:** none. For an existing install no key is written until the user picks a style. Picking "IPVIO" later resets the layout keys to the defaults in the table (and the background to "Deep blue"; users of "IPVIO Navy" can pick it again on the Background tab).
- **Sketch:** top left panel.

### Style B – Minimal

- **Look:** "posters and nothing else". Graphite ground, no moving banner, no trailer, no colour except posters, the accent and status colours. Quick tiles neutral, kicker as plain text. Lightest on weak boxes (no banner rotation, no trailer, classic home without live preview).
- **Tokens:** background `BGS[3]` `#121316`, surface `#1C1E24`, surface 2 `#272A32`; text, muted, focus and status as in A; accent the user's. Contrast checked: white on ground 17.2:1, `Muted` on surface 6.9:1, IPVIO colour 2 on ground 15.1:1.
- **Layout and menu:** Classic home (as "Classic" today), menu left, icons only. **Stays:** row order, posters with titles (classic), focus, every component.
- **Reuses:** `PosterCard`, `SectionHeader`, `PillButton`, `FocusButton`, `Kicker` (without bar), `QuickTiles` (neutral tone).
- **Sketch:** top right panel.

### Style C – Modern dark

- **Look:** true black for OLED TVs, menu as a row of pills at the top (like Google TV), wide still-image cards, neutral quick tiles. The "modern dark theme" of the issue.
- **Tokens:** background `BGS[2]` `#000000`, surface `#0B0C10`, surface 2 `#15171E`; rest as in A. White on ground 19.4:1, `Muted` on surface 8.0:1.
- **Layout and menu:** Menu on top (`SidebarPrefs.TOP`, exists since round 20), Big preview home, cards as still images (`card_art` 1), wide scene preview on highlight. **Stays:** focus, rows, header, detail pages.
- **Reuses:** the existing top bar of `Sidebar.kt` (`TopBarH`), `PosterCard` landscape mode (`CARD_LAND`), `Billboard`.
- **Sketch:** bottom left panel.

### Style D – Cinema (premium, large screens) – optional

- **Look:** near-black ground so pictures glow, menu with labels (easier from 3 m), slower banner with trailers, wide scene preview when highlighting a card.
- **Tokens:** background `BGS[1]` `#07080C`, surface `#12141C`, surface 2 `#1B1E2A`; rest as in A.
- **Honest note:** this is close to style A. The difference is the menu text, the slower banner, the wide preview and a slightly darker ground (see the sketch, bottom right vs top left). Today's "Big preview" home already is the cinema look. **Recommendation:** leave D out of the first version, or ship it only if the maintainer wants the word "premium" from the issue covered by name.

### Style treatments (the only new visual code)

1. **Neutral quick tile tone.** New computed token in `Ui.kt` (for example `DS.TileNeutral`: surface `DS.Overlay1`, line `DS.Hairline`, icon `Accent1`). It is built from existing tokens and adds no colour value. `QuickTileCard` uses it when the active style says "neutral". The five hue tokens stay for style A and D.
2. **Kicker without bar.** `Kicker` (`Billboard.kt`) skips the 5 × 24 bar when the style says so. Text colour stays `Accent2`.

Focus, motion, radius, type, components and the player are the same in every style (DESIGN.md sections 2 to 4 unchanged). That keeps one focus language, which is the strongest part of today's design.

---

## 4. Options compared

| | Option 1: colour only | **Option 2: styles over existing settings (recommended)** | Option 3: theme engine |
|---|---|---|---|
| What | Two more ready designs ("OLED" = IPVIO green on OLED black, "Graphite"), neutral tile token | Section 3: style tab, one key, two treatments | Theme object via `CompositionLocal`, component variants per theme (shapes, type, nav patterns), light theme |
| Covers the issue | colours only; layout, menu, home not addressed | colours (background), layout, menu, home screen | all, plus light theme |
| New storage | none (ready designs are computed) | `look_style` (Int, per profile), missing = today | many keys, migration |
| Files | `Look.kt`, `Ui.kt`, `HomeParts.kt`, dictionaries | see section 5 (about 10 app files plus one dictionary file) | most of the 63 files with hard white, `Ui.kt`, every screen |
| Size | ~40 lines + texts | ~300 to 400 lines + texts + 1 test file | thousands of lines |
| Maintainability | high | high: a style is a data row; no new rendering path except two small branches | low: every new screen needs per-theme work |
| Stability / migration risk | none | low: existing installs keep everything; only an explicit OK writes keys | high |
| 2 GB boxes | no effect | none added; Minimal lowers the load; "Weak device" still wins | risk (theme lookups, more recomposition) |
| Security | none | none (no network, no permission, no secret) | none |
| DESIGN.md | fits | fits (no new values, one focus language) | conflicts (several focus and shape languages) |

**Recommendation: option 2 with styles A, B and C first** (IPVIO, Minimal, Modern dark), D only on request. Reasons: it answers every part of #300 with settings that are already built, stored and backed up, and that have shipped in earlier releases. It adds one key with a safe default and two small visual branches. It keeps DESIGN.md intact and costs nothing at runtime. Option 1 is a cheap first step if the maintainer wants to ship something before deciding on option 2, and its tile token is reused by option 2.

---

## 5. Implementation steps (each its own subtask, after approval; device test between steps)

Branch: pull requests into `dev` (decision D6; `ui/redesign` no longer exists on the remote, it was merged into `dev` through PR #235).

| Step | Content | Files | Tests |
|---|---|---|---|
| T-212a | Pure model: style table (values per setting), `changes(current, style)` (the list shown before OK), `matches(current)` | new `StyleLogic.kt` (no Android imports); `Look.kt` (`styleIdx` state); `Store.kt` (`AppSettings` load/save `look_style`); `SettingsResetLogic.kt` (key in the `DESIGN` set) | new `StyleLogicTest.kt`: missing key = IPVIO; each style's values; accent never in the change list; IPVIO on a default install lists no change; index out of range falls back to IPVIO |
| T-212b | Style tab and apply | `SettingsHub.kt` (`DesignPage`: tab "Style" first), `ThemeCard.kt` (style card with menu position in the miniature), `DesignPreview.kt` (background preview on highlight), new dictionary file for the texts (all 15 languages, translation queue) | device steps 1 to 6 below |
| T-212c | Treatments | `Ui.kt` (neutral tile token from existing tokens), `HomeParts.kt` (`QuickTileCard`), `Billboard.kt` (`Kicker`) | `StyleLogicTest` cases for the treatment flags; device steps 7 and 8 |
| T-212d | Docs | `docs/DESIGN.md` (new section "Styles", section 8 status), `docs/SETTINGS.md`, `docs/FEATURES.md`, `docs/BEHAVIOUR-REGISTER.md` (B-209 style choice, B-210 treatments), `docs/TESTING.md`, `CHANGELOG.md` | `behaviour-check.sh`, `ui-check.sh`, `english-check.sh`, `protected-check.sh` |

Rough size: 300 to 400 lines of Kotlin, one test file, about 12 new texts (style names, one description per style, "Style", the change-list labels, "applies to all profiles"). No dependency, no new font, no Gradle change, no player or IPTV core file.

Not touched: `PlayerScreen.kt`, playlist sources, EPG, `Backup.kt` (`NAMES` unchanged), manifest, phone routes, existing preference keys and their meaning, existing dictionary keys.

## 6. Risks

| Risk | Mitigation |
|---|---|
| A style overwrites hand-tuned settings (menu position, home mode, banner) | The change list is shown on highlight, before OK; nothing is written on highlight. Accent and everything not in the table stay |
| Device-wide keys change other profiles (F8) | Decision D4. Recommended: say "Home screen settings apply to all profiles" in the change list |
| Menu on top (style C) is less tested than left | It exists since round 20; device test step 4 covers focus in and out of the top bar on every main tab |
| Neutral tiles lose the colour cue some users navigate by | Only in B and C; A keeps hues |
| Translations: 12 new texts in 15 languages | Same flow as earlier tasks (dictionary file, `TRANSLATION-QUEUE.md`, pre-release check) |
| Users expect a style to change colours too | The tab says "Your colour theme stays"; the background does change |

## 7. Decisions

**Taken on 10 Dec 2026: "approved as recommended, PRs into dev".** So: D1 styles A IPVIO, B Minimal, C Modern dark (D Cinema not in the first version); D2 no key written for existing installs, IPVIO shows as selected; D3 a style covers layout, menu, home and background, never the colour theme; D4 a style also writes the device-wide home keys, and the change list says they apply to all profiles; D5 no snapshot, picking IPVIO restores the defaults; D6 pull requests into `dev`; D7 the English labels below, the German keys still to be given by the maintainer (needed for T-212b). D8 had no recommendation and stays open.

The questions as asked:


- **D1 – Which styles?** Recommended: A IPVIO, B Minimal, C Modern dark. D Cinema optional (close to A).
- **D2 – Default for existing users.** Recommended: no key written; "IPVIO" shows as the selected style; nothing changes on update. (Alternative: none.)
- **D3 – What a style covers.** Recommended: layout + menu + home + background, never the colour theme. Alternatives: colour only (option 1), or layout only (background stays too).
- **D4 – Device-wide settings.** Recommended: a style also writes the device-wide home keys, and the change list says they apply to all profiles. Alternatives: styles write only per-profile keys (B loses "Classic home" and the static banner), or move the home keys to per-profile storage (a storage change, CLAUDE.md section 6, not recommended).
- **D5 – Undo.** Recommended: no snapshot; picking "IPVIO" restores the defaults; the change list before OK prevents surprises. Alternative: a stored snapshot of the previous values (second new key).
- **D6 – Branch.** `ui/redesign` is gone from the remote (merged into `dev` by PR #235). Recreate it from `dev` for this work, or open the pull requests into `dev` directly?
- **D7 – Names.** English labels "Style", "IPVIO", "Minimal", "Modern dark", "Cinema"; the maintainer provides the German dictionary keys.
- **D8 – Separate tasks for findings outside #300:** F4 (IMDb badge into the meta text), F5 ("Slate" contrast), F3 (kicker bar everywhere), F9/F10 (detail page hints), F11 (genre card over header buttons). Open them as tasks, or leave them?

## 8. Manual test steps (for the implementation; nothing to test for this plan)

Device: Android TV / Google TV and a Fire TV; one 2 GB box if available. Start with an install that has a custom colour, menu on the right and "Classic" home, and a second profile.

1. Update to the build: the look is unchanged on every screen; Settings > Design and color > Style shows "IPVIO" ticked. The colour theme, menu position and home mode are unchanged.
2. Highlight "Minimal": the background preview shows Graphite, and the change list names menu, home, banner, trailer, card picture and background. Press Back: nothing changed.
3. Press OK on "Minimal": Graphite ground, Classic home, static banner, no trailer, neutral quick tiles (if shown), kicker without bar. The accent (custom colour) is unchanged.
4. Pick "Modern dark": menu at the top. On Home, Live TV, Movies, Series, Settings: Up from the content reaches the menu, Down leaves it, Back returns to the menu. Black ground, still-image cards, wide preview on highlight.
5. Switch to the second profile: its colours and menu are its own; the home mode, banner and card picture follow the device-wide choice (per D4).
6. Pick "IPVIO": the defaults in the table return; the custom colour stays.
7. With "Weak device" on: Modern dark and Cinema show no trailer, no animation, no background picture (DevicePerf wins).
8. Back up, reset Design and color, restore: the style and its settings return. With Drive sync, the second device shows the same style after sync.
9. Simple mode: unchanged in every style.
10. Player: unchanged in every style (open a channel, a movie, the guide).
