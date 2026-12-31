# IPVIO Stream design rules

**Status: binding. The redesign is the standard of the app** (maintainer decision, December 2026). These rules apply to **every new and every changed element** on screen, on TV, phone and tablet. A new element has to fit them. If it cannot, do not deviate: ask the maintainer first (section 8).

This file is the single source for how the UI looks and behaves. Sources of the rules: the maintainer's picks (`docs/redesign/STATUS.md`) and both rounds of device feedback (`docs/redesign/FEEDBACK-1.md`, `FEEDBACK-2.md`), checked against the code of the `redesign` branch. Where the code still differs, section 9 says so; do not copy those places.

The skill `/ui-system` applies this file. `.claude/scripts/ui-check.sh` and `focus-check.py` catch part of it. Older design documents are superseded.

Quick links: [which component for what](#7-which-component-for-what) · [adding a new element](#8-adding-a-new-element) · [button colours and focus](#3-focus-and-motion)

## 1. Character

IPVIO looks like a calm cinema remote, not a generic app template:

- Content first. Posters and pictures carry the colour; the chrome stays dark and quiet.
- Solid surfaces: **no glass** anywhere, no blur. One exception: the round pill of the header icons (T-501, section 3).
- Buttons are **keys**: solid, with small corners (9 dp in the IPVIO style) and a darker lower edge. Not pills (the header icons stand in one, T-501).
- Focus is **white with dark text** unless the user picks another look (accent colour, outline only); pictures get a white frame (section 3).
- **Compact:** more content at a glance matters more than large surfaces (exception: Simple mode).
- Fast and plain motion: a small scale-up, no bounce. An animation that does not run smoothly is left out.
- Lines rather than filled boxes for secondary things (icons, marks).

What we avoid (the "generic AI app look"): coloured glows, big soft shadows, gradients on buttons, a gradient on every surface, many different corner radii, emoji icons, bouncy motion.

## 2. Tokens

The tokens live in `object DS` and `object Tok` in `Ui.kt` and in `Look.kt`. New UI code uses them, never raw numbers or `Color(0x…)`. Where a token is missing, add it to `DS` first.

### 2.1 Colours

| Use | Value | Token |
|---|---|---|
| Background of new installs | "Deep blue" `#070B14` (a stored choice is kept) | `Look.bg`, `Look.DEFAULT_BG` |
| Surfaces | the theme's surface and key colour | `Surf`, `Surf2`, `KeyWell`, `DS.Overlay1`–`Overlay4`, `DS.Hairline` |
| Accent | brand green `#4ADE80` / `#86EFAC` by default; the user can pick another theme | `Accent1`, `Accent2`, `OnAccent` |
| Text | | `Tok.TextHi`, `Tok.TextMid`, `Tok.TextLow`, `Muted` |
| Focus fill | by the user's focus look | `focusFill`, `DS.FocusFill`, `DS.FocusInk` |
| Black title button | `#07080A` with a fine light edge | `DS.KeyBlack`, `DS.KeyBlackLine` |
| Error / warning / success | `#FF4D4F` / `#FFB020` / `#22C55E` | `DS.Error`, `DS.Warning`, `DS.Success` |
| LIVE label | red with white text | `DS.SignLive` (on a surface), `DS.LiveRed` (outline badge) |
| Stars, 4K | gold | `DS.Gold` |

- Status colours are the same in every colour theme.
- Accent marks (T-215): icons, progress lines, stripes, dots and selected borders in the accent use `AccentMark` (colour 1 where it reaches 3:1 against the page, otherwise colour 2). Fills behind text stay colour 1 with `OnAccent` text.

### 2.2 Type

- Fonts: **Outfit** (default) and **Inter** are built in; the user can pick another font and four text sizes. Code never sets a font family of its own.
- Sizes come from `DS.TextCaption` … `DS.TextSection` or `spx()`. Section heading: 26 sp bold, no bar on the left (`SectionHeader`). Settings sub pages are denser and never below 15 sp.
- The first decision named Manrope for headings. It is **not in the app** (section 9).

### 2.3 Corner radius

The corners follow the chosen style (2.6); the values are those of the IPVIO style. Use the token, never the number.

| Token | IPVIO | Used for |
|---|---|---|
| `DS.RadiusCard` | 6 dp | posters, pictures, episode pictures, notices |
| `DS.RadiusKey` | 9 dp | buttons, chips, filters, tiles, rows, menus, input fields, toast |
| `DS.RadiusField` | 12 dp | sidebar entries |
| `DS.RadiusCapsule` | 14 dp | windows, panels, player surfaces |
| `DS.RadiusBadge` | 6 dp | badges |
| `DS.RadiusSign` | 4 dp | small light labels on pictures (`KeySign`) |
| `DS.RadiusPillPercent` | round | progress bars and round play marks, **not buttons**. Exception (maintainer, 23.12.2026, T-501: the earlier shape looked better): the pill of the header icons and the four round keys in it |

`RadiusXs` to `RadiusXl` are the old scale: do not use them in new code.

### 2.4 Spacing and density

- Compact: about 12 dp between cards in a row.
- Page margins: `DS.PageX` (48 dp, 20 dp on an upright phone), `DS.PageY` 28 dp (TV-safe area).
- Sizes in design units through `dpx()` / `spx()` (`DesignK.kt`).

### 2.5 Lines

- Border at rest: 1 dp (`DS.Line`); input fields always have it (`DS.FieldEdge`).
- Focus frame on pictures: 4 dp white (`DS.PictureFocusBorder`).
- Icons: line icons from `AppIcons.kt` (`AppIcon`), round ends. No emoji.

### 2.6 Styles

Decided with issue #300 (T-212), extended with T-430 (feedback after the first device test: more styles that look clearly different). A style is a named set of **existing settings** plus treatments only the style carries: corner shape, header search as a magnifier, flat (no motion, no key edge) and the quick tile tone. Focus, type, components, status colours and the player layout are the same in every style; the corners of `DS.Radius*` follow the style, so 6 dp / 9 dp elsewhere in this file mean the IPVIO style.

| Style | Background | Menu | Start page | Banner changes | Trailer | Card picture | When highlighted | Card size | Corners card / key (dp) | Header search |
|---|---|---|---|---|---|---|---|---|---|---|
| IPVIO (default) | Deep blue | left, icons | Big preview | 9 s | on | Cover | Info on the poster | Normal | 6 / 9 | field |
| Minimal | Graphite | left, icons | Classic | never | off | Cover | Info on the poster | Normal | 2 / 3 | magnifier |
| Modern dark | OLED black | top | Big preview | 9 s | on | Still image | Wide scene image | Normal | 12 / 14 | field |
| Cinema | Embers | left, icons | Big preview | 15 s | on | Still image | Wide scene image | Large | 4 / 24 | magnifier |
| Compact | Ice box | top | Classic | 6 s | off | Cover | Info on the poster | Small | 3 / 5 | magnifier |
| Soft | Vampire | left, with text | Big preview | 9 s | on | Cover | Info on the poster | Normal | 18 / 24 | field |
| Weak device (flat, motion off) | OLED black | left, icons | Classic | never | off | Cover | Info on the poster | Large | 0 / 0 | field |

Quick tiles use their own hues in IPVIO, Compact and Soft; the others are neutral.

Rules:

- A style never changes the colour theme (accent). The accent stays the user's choice in every style.
- Picked on Settings > "Design and color" > "Style" (the first tab). Marking a style shows it in the preview without storing it and lists what will change; OK applies it, Back drops it. Every setting can still be changed by hand afterwards.
- Stored as `look_style` in `ipvio_settings` (per profile). A missing value means IPVIO, so an install that never picks a style keeps its look. Start page, banner, trailer and card settings (also card size) live in `ipvio_general` and apply to all profiles; the style tab says so when there is more than one profile.
- New styles are appended at the end of `StyleLogic.STYLES` (the stored value is the position). A new style or a new treatment needs an approved plan.
- Treatments use existing tokens only: `DS.TileNeutral` is `Tok.Card` to `Look.bg` with the icon in `Look.accent2`. The kicker has no bar in any style (4.3, T-213).
- In code: `StyleLogic.kt` (the table above), `AppSettings.applyStyle` / `styleValues` (`Store.kt`), `Look.style`, `DS.tileTone` (`Ui.kt`).

### 2.6 Ready-made designs (T-497)

Settings > "Design and color" > "Ready-made designs" (`Look.DESIGNS`) has two groups. A **colour design** sets colour theme and background; there are 15 (T-714). A **complete design** (`ReadyDesignLogic.Full`) sets colour theme, background, style, font, text size and focus look, and may adjust the style's settings (menu, start page, cards). It never touches animations, display size or custom colours.

| Design | Colour theme / background | Style | Font, text | Focus |
|---|---|---|---|---|
| Clear view (weak eyes) | Ice blue / OLED black | Minimal, large cards | Inter, large | White |
| Neon night | Purple / OLED black | Modern dark | Outfit, normal | Accent |
| Velvet hall | Gold / Burgundy | Cinema | Serif, normal | Outline |
| Floodlight | Orange / Royal blue | IPVIO, still images | Condensed, large | White |
| Terminal | Emerald / OLED black | Minimal, menu on top, small cards | Monospace, small | Outline |
| Sage | Lime / Moss | Minimal | Light, normal | Accent |
| Candy | Rose / Aubergine | Soft, large cards | Outfit, normal | White |
| Cockpit | Ocean / Steel | Compact | Inter, small | Accent |

Rules: only existing settings and fonts; no names or looks of other services; text on page, rows and surfaces and every focus look reach 4.5 : 1 (`ReadyDesignLogicTest`). Designs, colour themes and backgrounds are only appended. Colour themes are not appended at all without moving the stored number of the custom theme (12).

## 3. Focus and motion

The key look (T-385 to T-478) is on every page, window and menu on TV, phone and tablet. There is no switch and no second look. The focused element takes the focus look the user chose (below); keys have a darker lower edge; a focused key may be lifted by a shadow (`Modifier.keyClip`, off with "Motion: Off", on a weak device and in flat styles). Pictures keep the white frame. Secondary buttons of the detail pages show only the icon on TV, the name appears below on focus.

Parts of the key look (all in `KeyLook.kt` unless named). A new page gets it by using these parts.

| Part | Rule | Code |
|---|---|---|
| Buttons, chips, filters | solid `Surf2` with the darker edge (title buttons black, see "Button colours" below); chosen = accent line and accent text; main action = accent | `keyButtonColors`, `FilterPill`, `FilterTile`, `PillButton`, `SmallPill`, `FocusButton` |
| Tiles and rows that are a surface | solid `Surf`, no line, focus fills the whole surface | `keySurface`, `Modifier.keyClip`, `Modifier.focusOutline` |
| No glass (T-398) | every surface is opaque; no translucent capsule or pill anywhere. **Exception (maintainer, 23.12.2026, T-501):** the pill of the header icons is see-through, because the shape and look from before the redesign were preferred. Nothing else, and never a blur | |
| Header icons (T-501, maintainer, 23.12.2026) | one round pill: see-through (`DS.PillFill`, 3 : 1 for white icons even on a white picture) with a fine light edge (`DS.GlassLine`), no lower key edge, no blur, the same on a weak device. In it reload, notifications, profile and, last, quick settings: white icons, round, filled by the focus look only with the cursor | `HeaderBar`, `QuickSettings(grouped = true)`, `HeaderPillLogic.kt` |
| Title lists (T-474) | the quick settings button is the last element of the filter row. Detail pages: "Play" (with several languages the "Language" button beside it, T-633), then the black title buttons together, then the blue ones | `BrowseScreen.kt`, `DetailButtonLogic` |
| Grid of title lists (T-665) | details strip above the posters on TV: title, `HeroMetaLine`, two lines of description, picture at the end fading into `Bg`; fixed height, no focus, follows the cursor after 0.3 s | `GridInfo.kt` |
| Tabs in the header, "Show all" | each a solid key of its own; "Show all" small and calm | `Modifier.solidKey` |
| Clock | plain text without a container, with a shade behind the letters (`DS.TextShade`) | `ClockPill` |
| Menu (sidebar) | no logo; on TV only as wide as the icon and its focus fill | `TouchLayoutLogic.RAIL_TV`, `SidebarWidthLogic` |
| Menu entries | the group sits in the middle of the screen (top bar: centred), phone search at the bottom | `SidebarFitLogic.topSpace` |
| Reload of a list | a 3 dp line at the top of every page; a share only when the size is known | `ReloadLine` |
| Categories | plain text; chosen = accent and bold | `keyCategoryInk` |
| Progress of a running show | 5 dp bar with a track; on the focus dark (white look) or white (accent look) | `KeyProgress` |
| Marks on pictures | light label with dark ink, LIVE red, warning amber; without a surface the mark stays an outline | `Badge`, `KeySign` (`Components.kt`) |
| Channel rows (T-399) | fixed height, logo to the left edge. Line 1 = the channel name alone; line 2 = running show and time; normal and large add the next show; marks and icons at the end of the last line; progress = 3 dp line along the bottom edge. Small is the default | `ChannelRowLogic`, `ChannelRowLines` (`LiveTab.kt`), `Modifier.edgeProgress` (`KeyLook.kt`) |
| Menus | almost black with a hairline | `OptionPopup` |
| Quick settings (T-387) | one button (`QuickSettings`), always last in the header, name below on focus; one solid panel at the right edge (`QuickPanel`), 35 percent dim, no motion; only existing settings of the page behind, at most 7 rows, the last row opens the settings page. A page passes a list of `QuickEntry` (`Switch`, `Choice`, `Menu`); which rows show is decided in `QuickPanelLogic` with a test | `QuickPanel.kt`, `QuickPages.kt`, `QuickPanelLogic.kt` |
| Filter windows (T-400; only the year since T-474, rating is a `DropdownTile` list) | a window with the number of matching titles at the top, keys for the usual choices (chosen = accent line), a value changed with Left and Right where a range is needed, "Reset" for this filter and "Done". Every choice acts at once | `FilterWindows.kt`, `FilterRangeLogic.kt` |
| Search button that opens a field (T-400) | button and field have one size, icon and text in the same place; nothing moves when it opens | `CategoriesScreen.kt` |
| Card sizes (T-400) | three clearly different numbers per row for every card type, from one table | `CardSizeLogic.kt` |
| Settings pages (T-388) | solid `Surf` rows without a line, value in the accent colour, focus fills the row; chosen chip and tab = accent line or underline and accent text; groups on a solid surface | `ToggleRow`, `SelectRow`, `ChoiceChip`, `SettingsTabBar`, `ListButton`, `Modifier.settingsPanel` |
| Customize Sports Hub (T-404) | the same studio: rail with the tabs and overview parts as pick-up rows with an eye, preview = the real hub with invented games and no requests; the marked row's tab or part has the ring of the start page editor | `SportCustomize.kt` |
| Settings density (T-440) | only the settings sub pages are dense: their shared rows, chips, tabs, buttons and fields read `LocalDenseSettings` and take the measures from `SettingsDensityLogic`; a new settings part uses the shared components and gets them by itself. Touch targets stay at 48 dp, no text below 15 sp. Overview tiles: icon and name on one line, the description below over the full width, never cut off; all tiles have one height (T-475) | `SettingsDensity.kt`, `SettingsDensityLogic.kt`, `SettingsHub.kt` |
| Rows wider than the screen (T-633, T-656) | a small arrow beside the row, never on it, on the side where more follows; the place stays while the row scrolls; not a button, takes no cursor. Settings tab bars (arrows on both sides, the open tab is scrolled into view) and the season row of a series. Long settings pages are split into tabs instead of one long scroll | `MoreArrow`, `SettingsTabBar` (`SettingsTabs.kt`), `SettingsTabLogic.kt` |
| Settings boxes (T-475) | a text always belongs to a surface: a switch or selection carries it inside its own row (`desc`, `more`, `help`), chips, buttons, fields and lists share a `SettingBox` with their text; a text for a whole group stands directly under the heading. Never a `Hint` loose below a control. Actions that are not settings pages of a group (Reset all, Donate, About) are small buttons, not tiles | `SettingBox.kt`, `SettingsHub.kt` |
| Appearance studio (T-388) | settings that change the look sit in a rail of 380 app dp at the end; the real app is drawn smaller next to it and never covered; the explanation of the marked row stands below it. Row = title above, value below; Left and Right step the value, OK opens the list; colours are a list one level deeper with a trial while highlighted; every change goes through `StudioState.change`, so Undo knows it. A new look setting gets a row with a `Spot` (where it is seen), never its own preview picture | `AppearanceStudio.kt`, `StudioRows.kt`, `StudioPages.kt`, `StudioLogic.kt` |
| Simple mode (T-389) | own scale for three metres: text 22 to 40 sp, two or three tiles per row, buttons at least 68 dp; **every button shows icon and text**; focus = the chosen focus look plus a 5 dp white frame, no motion on any device; sizes from `BoomerLogic.grid` only; one question per screen, the safe answer has the focus | `BoomerButton`, `BoomerTile` (`Boomer.kt`), `BoomerExit.kt`, `BoomerLogic.kt` |
| Sports Hub (T-390, sizes T-403) | every element is a `HubKey` (surface, focus, press, menu, on TV and touch); texts inside read their ink from `hubHi`, `hubLow`, `hubMark`. Dense: eight tabs in one row (`HubTab`, 14.5 sp), lists of games and channels in two columns (`hubCells`, `hubColumns`), one compact game cell `HubGameCell` (names 14 sp, second line 12 sp), keys 30 dp on TV (`touchHeight` on touch), section headings 16 sp. Nothing in the hub goes below 11.5 sp. One sport filter for all tabs, several sports at once (`HubFilterButton`; `HubSportChips` where every sport is a key). Every number that changes or stands in a column is a `HubNum`. A game names its channel, not a count; only where one line stands for several channels (Channels tab, calendar; T-473) it names their number and OK offers them (`ChannelChoiceDialog`). Every state is a `HubEmpty` (what, why, next step) or a `HubNotice` above usable content | `SportBar.kt`, `SportUi.kt`, `SportStateLogic.kt` |
| Delete one stored value (T-492) | a small key with a red X behind its field, only while there is something to delete (never for a built-in value); OK asks in an `AskDialog` that names it; afterwards the cursor is on the field | `DeleteKeyButton` (`SettingsHub.kt`) |
| Windows and menus (T-391) | every window goes through `AppDialog`, every menu through `AppPopup` (display size, text size, mirrored, key look); almost black with a hairline, 14 dp corners (menu 9 dp), no shadow, no blur; content in `WindowCard` with `WindowTitle`, `WindowText`, `WindowButtons`; the cursor starts on `rememberStartFocus`. A question that removes something is an `AskDialog`: harmless answer first and with the cursor, the other one red, both with text | `AppWindow.kt`, `PopupLogic.kt` |
| Number pad and keyboard (T-391) | solid keys like a remote; special keys (delete, cancel, layer) darker with a hairline; never mirrored for numbers | `InputKey`, `NumberKeys`, `PinPad` (`KeyPad.kt`) |
| Loading (T-391, T-397) | only while a playlist is added: `KeyLoader`, four keys. Everywhere else `LoadingCircle` / `LoadingLine` (a small turning circle, shown after 350 ms, player 500 ms); both stand still with motion off and on a weak device; a bar only when the size is known. In the player on a solid plate (`PlayerLoading`), with one word where the keys stand still | `LoadKeys.kt`, `LoadKeysLogic.kt` |
| TV guide (T-391) | solid fields without a line; running = tinted, past = darker, focus = accent fill with a line; colours from one `GuideInk` per guide | `PlayerGuide.kt` |
| Icon key in a header (T-391) | `HeaderKey`: icon, name below on focus, next to the icon on touch | `QuickPanel.kt` |
| Setup pages (T-392) | same layout and look on TV and touch: `Modifier.setupPage` (plain colour on a weak device), `aboveKeyboard` on touch. A way to go on is a `WayRow`: icon, name, one line that says who needs it; exactly one is the main action. An error is a `ProblemBox` above the form: message, next step, buttons that do it (cursor on the first). A choice of many things uses `CheckTile`: check box (all, some, none), chosen = accent line, no animation | `AddPlaylistParts.kt`, `LoadingOverlay.kt`, `ImportFlowLogic.kt` |
| Player (T-393, T-420) | All player keys are round, black with a fine edge, icon only, the name below on focus (`PDiscButton`), on touch a short name below. Live TV: at the left, channel and programme at the top left. Films and series (T-450, T-471): smaller keys (34 dp, Play / Pause 42 dp, `compact`), transport keys centred, the rest at the right of the same line (`PFilmKeys`), one menu level. Key hints (T-495, remote only): `PKeyHints`, one solid plate in the bottom start corner, never centred under the keys; films: one line per part, left of the transport keys; Live TV: one line below the keys. Play / Pause = the one accent key, filled only with the cursor ("Buttons that stand together" below); on = icon and edge in the accent colour, recording = red dot and accent edge. Text on the picture only on the dimming that belongs to it (`playerHead`, `playerFoot`), everything else on `playerSurface` (solid, hairline). Menu row `PPanelRow`: setting = solid row with the value in the accent colour or a switch, entry of a list = no surface. No blur, no glow | `PlayerControls.kt`, `PlayerOverlays.kt`, `PlayerTheme.kt`, `PlayerMenuLogic.kt` |
| Input field | sunken (`KeyWell`) on a page, `Surf` in a window; a fine line at rest (`DS.FieldEdge`, T-460: on "OLED black" the fill alone is invisible), also on a button that opens a field; white ring on focus; TV only, while no phone is connected: a quiet phone hint at the right end of a wide, empty field with the cursor (T-502). Every field is offered to the phone keyboard; pass `phone = SHARED` only for search texts, names and numbers, never for addresses, logins or keys | `Field` (`Ui.kt`), `FieldLogic.kt` |
| Short message | light label with dark ink at the bottom | `AppToast.kt` |
| Phone and tablet (T-394) | the same parts; the only question left is text or icon: `DetailTouchLogic.iconOnly` (a name on focus needs a cursor, so touch keeps the text). Pressed look = `KeyPress`, given to every `clickable` by `App()` | `KeyPress.kt`, `DetailTouchLogic.kt` |
| Right-to-left (T-396) | a horizontal shade behind text is a `sideGradient`, never `Brush.horizontalGradient`; `AppIcon` mirrors arrows by itself; a zero-size label is placed with `layoutDirection`, because `placeRelative` does not mirror there | `KeyLook.kt`, `AppIcons.kt` |
| Empty page (T-396) | a page of the menu without content shows `EmptyState` (dashed posters, title, reason, next step) in the middle; an empty part of a page that goes on below shows `HubEmpty` at the start | `Visuals.kt`, `SportUi.kt` |
| Very dark own colour (T-396) | `Accent1` is lifted until it stands out from the page (`ThemeMath.visibleFillRgb`); built-in themes never change | `Look.kt` |
| Weak device | plain strip under captions, no dimmed neighbours, no page pictures | `captionShade`, `dimsRow` |
| Buttons of a series (T-402) | one line that never wraps and scrolls sideways when it does not fit; no "more" button; one "Download" with a small menu | `KeyRow`, `KeyRowLogic`, `SeriesDownloadButton` |
| Growing row (T-402, T-474) | only the focused episode is big, at once and without animation or zoom; small while Up or Down is held. The list stands still around the cursor (second place) | `EpisodeNavLogic` |
| Key hint (T-402) | one short line of small text in the top right corner of the series page, TV only, not a button | `KeyHint` |
| Series in the cinema view (T-496) | the same series page as the full one, fitted to the height under the filter row; the closed strip already has the look of its left column and loads no episodes. No second layout | `DetailScreen(embedded = true, viewHeight = …)`, `DetailTouchLogic.wideSeries` |
| Layouts of the series page (T-717, maintainer decision, December 2026) | the user chooses between "Two columns" (default), "Classic" and "TIVIM8" (seasons as tabs above the cards, T-723); TV only. Colours, keys, focus and buttons are the same in all three. Full page only, the cinema view opens it | `SeriesLayoutLogic`, `EpisodeCard` |
| Row of Live TV player buttons (T-716) | one row and one set of icons for the player and the page that arranges them; never copy the row | `LiveKeyRow`, `PlayerButtonIcon`, `PlayerButtonEditor` |

**Button colours (T-401, the maintainer's rule).** A button's colour says what it acts on. Every screen uses these roles (`KeyRole`, `keyRest` in `KeyLook.kt`); no screen picks a button colour of its own.

| Role | Colour at rest | Which buttons | Code |
|---|---|---|---|
| Main | accent | the one main action: Play, Resume, Watch now | `KeyRole.MAIN` (`HeroButton(primary = true)`) |
| Title | black (`DS.KeyBlack`) with a fine light edge (`DS.KeyBlackLine`), so it reads as a button on dark and bright pictures | everything about the title itself: My list, Favorite, Trailer, Stop / Resume trailer, Watched, Hide / Show episode pictures (T-631) | `KeyRole.TITLE` (`HeroButton(title = true)`) |
| Action | the theme's key colour `Surf2` (blue in the standard design) | every other button, also the entries of the Trailer menu (`OptionPopup(rest = Surf2)`) | `KeyRole.ACTION` |

A switched-on button (in My list, favorite, watched, reminder set) keeps its colour and gets an accent icon and edge. Focus is the chosen focus look for all roles.

**Buttons that stand together (T-491, maintainer decision, December 2026).** Only one button at a time looks filled and strong: the one with the cursor.

- A group is made with `KeyGroup` (`KeyLook.kt`). `WindowCard` and `WindowButtons` (every window), `KeyRow`, `PillRow`, `SettingBox` and the Sports Hub pages (`HubPageFrame`) are groups already; put buttons that stand together anywhere else into one `KeyGroup`. A group inside a group joins the outer one.
- While the cursor is in the group but not on the main button, the main button steps back: surface `Surf2`, text and 1 dp edge in `AccentMark` (`keyButtonColors(…, back = true)`, `keyStepsBack`). With no cursor (touch) it stays filled.
- The button with the cursor is also told apart by shape and size: a white ring with a gap (`Modifier.keyRing`; 2 dp, 3 dp with "Outline only", where it replaces the outline) and the usual small scale-up. The ring is drawn outside, so nothing moves; leave it room inside scroll areas.
- A button that removes something is never drawn as the main button and keeps red text and edge, also on the white focus.
- A button of your own takes these from `keyInGroup`, `keyStepsBack` and `KeyGroupLogic`.
- Player (T-500, `PDiscButton`): the round keys follow the same rule, but without the ring (T-653, maintainer decision, 26 December 2026): the focused key is only filled, white in the standard look. The ring stays with "Outline only", where it is the focus look. Play / Pause is filled only with the cursor; on a remote it steps back wherever else the cursor is, the timeline too (`KeyGroupLogic.playerStepsBack`); on touch without a cursor it stays filled. A switched-on key has the accent edge without fill or ring.

**Trailer view (T-401).** While a trailer is on the screen only two buttons are left, at the bottom start: "Play" (main) and "Stop trailer" (title): `TrailerControls` (`TrailerView.kt`), keys in `TrailerViewLogic`. Trailers are played by `TrailerPreview` under the page only; a WebView inside Compose or in a window stays black on TV devices.

**The three focus looks (T-397, `look_focus`, `FocusLogic`).** White is the default; "Accent colour" is the deep accent fill with light text; "Outline only" keeps the surface and draws a 3 dp white ring. A new focusable element needs three things:

1. fill: `focusFill(focused, rest)` (never a colour of its own), then `focusOutline(focused, shape)`;
2. content inside `FocusInkScope(focused)`: on white, `Text`, `AppIcon`, `PlayerIcon`, `MenuIcon`, `FilterIcon` and `KeyProgress` turn their colour into a readable dark one by themselves. Do not choose dark colours per screen;
3. surfaces with their own fill inside it (a label, a chip) get `FocusInkScope(false)`, faint surfaces `focusTint`, channel logos `LogoPlate`. Windows and menus start without the scope.

These rules apply to every focusable element.

| Rule | Value |
|---|---|
| Focus colour | The user's choice "Focus" for everything that is a surface; white frame or ring for pictures and input fields |
| Focus on buttons, rows, tabs | `focusFill` + `focusOutline` + `FocusInkScope`, or the ready colours of `focusColors` and `keyButtonColors` |
| Focus on pictures | 4 dp white frame |
| Focus on input fields | white ring with a small gap (`focusRing`) |
| Scale | at most 1.04 (`focusScale` caps it) |
| Cursor among several buttons | filled only where the cursor is; ring with a gap and scale; the main button steps back (`KeyGroup`, see above) |
| Zoom and the focus node | draw the zoom inside the focus node with `Modifier.focusZoom { s }`, never a `graphicsLayer` scale before `clickable` / `focusable` (`focus-check.py`) |
| Duration | 160 ms, ease out, no overshoot (`focusTween()`) |
| Shadow / glow | no glow; only the lift of a focused key |

## 4. Components

"Accent" means the user's accent colour from `Look.kt`. Which function draws what: section 7.

### 4.1 Buttons and controls

| Component | Rest | Focus |
|---|---|---|
| Main action (e.g. "Play") | solid key in the accent colour, icon and text; dark with accent text and edge while the cursor is on another button of its group | the focus look with a white ring; with "Accent colour" or "Outline only" it keeps the accent |
| Title buttons ("My list", "Favorite", "Trailer", "Watched") | black key, icon only on TV | the focus look, name below |
| Other buttons | solid key `Surf2` | the focus look |
| Tabs in the header | text and icon, each a solid key | the focus look |
| Header icons | white icons in one see-through round pill (T-501) | the focus look, a round fill |
| Setting rows (switch, selection) | solid `Surf`, value in the accent colour | the focus look |
| Input field | sunken (`KeyWell`) on a page, `Surf` in a window, fine line | white ring |
| Dangerous action (delete, reset) | red | the focus look |
| Multiple choice | eye icon or check box | the focus look |
| Colour choice | round swatch, the app shows the colour | white ring |
| PIN entry | dots plus a number pad of keys | the focus look |
| Filter | keys that open a menu; active = accent line and text | the focus look |

A button that exists for touch or TV only is an exception, not the rule: same parts, same colours (4.8).

### 4.2 Cards and rows

| Component | Rule |
|---|---|
| Row posters (home, movies, series) | 2:3, **no title under the poster**; the highlighted card shows its info on the poster or grows into a wide picture (user setting) |
| Poster cards in grids and lists (`PosterCard`) | 2:3 with title and one line below |
| Live tile | solid surface; focus fills the tile; progress of the current show |
| Card sizes | three clearly different numbers per row, only from `CardSizeLogic` |
| Channel rows | fixed height, the channel name alone on line 1, running show on line 2; small is the default |
| Progress | 3 dp line at the bottom edge of a picture or channel row; 5 dp bar with a track on a surface (`KeyProgress`) |
| Marks on pictures | light label with dark ink (`KeySign`), LIVE red, warning amber; without a surface an outline badge |
| Episodes | row with picture and text; the focused row is big at once, without animation |
| Seasons | keys, black like the title buttons |
| Cast | tile with the round photo at the start, name and role next to it; all tiles equally high |
| Rating | text in the meta line with dividers, IMDb as "IMDb 7.4" (T-214); grid posters show a star mark |

### 4.3 Text blocks

| Component | Rule |
|---|---|
| Kicker (small label above banner and detail titles) | text only, in `Accent2`, no bar (T-213) |
| Meta line | text with dividers, the year in accent |
| Rating row on the detail page | all ratings as text with their English brand labels, no brand logos (T-240) |
| Settings texts | **a text always belongs to a surface**: inside its setting row or in a `SettingBox` with its control; a text for a whole group stands directly under the heading (T-475) |
| Key hints | one short line of small text, TV only, not a button |
| Notice | accent stripe on the left, no surface |
| Steps | numbers joined by a line |

### 4.4 Overlays

| Component | Rule |
|---|---|
| Window (dialog) | opaque, almost black with a hairline, 14 dp corners, centred, no shadow, no blur |
| Menu (dropdown) | opaque, 9 dp, hairline |
| Short message (toast) | light label with dark ink at the bottom, takes no focus |
| Update prompt | a window |
| Quick settings | one solid panel at the end of the screen, page dimmed by 35 percent, no motion |

### 4.5 States

| State | Rule |
|---|---|
| Loading | small turning circle after 350 ms (player 500 ms); a bar only when the size is known; the four keys (`KeyLoader`) **only while a playlist is added** |
| Reload of a list | 3 dp line at the top of the page |
| Empty page | dashed posters, title, reason, next step (`EmptyState`); an empty part of a page `HubEmpty` |
| Error | what happened, the next step, a button that does it (`ProblemBox`, `HubEmpty`, `HubNotice`) |

### 4.6 Screens

| Screen | Rule |
|---|---|
| Home banner | fade from the bottom plus a reading shade behind the text (`sideGradient`, T-220); the far side of the picture stays free |
| Live TV | plain page; the panel of the highlighted channel changes without a fade, its list of coming shows follows 300 ms later (T-638) |
| Sidebar | entries centred vertically, no logo, focus look; the open page has a faint accent tint |
| Settings overview | tiles of equal height: icon and name on one line, description below, never cut off |
| Appearance and "customize" pages | the studio: a rail with the settings, the real app next to it |
| Search | keyboard at the start, the focused hit beside it |
| Phone pairing | QR code on the left, steps on the right |
| Sports Hub | dense; see section 3 |
| Simple mode | its own larger scale; every button shows icon and text |
| Phone pages (in the browser) | follow the phone's light or dark setting |

### 4.7 Player

The player is a protected area (CLAUDE.md section 5): a change needs an approved plan. The look is the "Player" row in section 3: round black keys with a fine edge, one accent key (Play / Pause), one menu level, no blur and no glow, text on the picture only on its own dimming.

### 4.8 Touch (tablet and phone, T-224a)

On tablet and phone nothing is focused and the remote is missing, so two rules apply. TV layouts and keys never change:
every helper below returns the TV value on TV.

**Size.** Every tappable control is at least 48 *real* dp on touch. `App()` scales the density by `ThemeMath.uiFactor`
(phone in landscape: 0.72), so 48 app dp would be only about 35 real dp. Use these helpers (`Ui.kt`), never `48.dp`:

| Helper | Use |
|---|---|
| `touchMin(): Dp` | 48 real dp in app dp (`SizeClassLogic.touchMinAppDp`, phone about 67 dp), `0.dp` on TV |
| `touchHeight(h): Dp` | a fixed height that grows to `touchMin()` on touch: `Modifier.height(touchHeight(dpx(42)))` |
| `Modifier.touchTarget()` | `defaultMinSize(touchMin())` for controls sized by padding and text; put it before the padding |
| `isTouch(): Boolean` | tablet or phone |

The shared controls already use them: `PillButton`, `SmallPill` (also `compact`), `FocusButton`, `ListButton`, `HeroButton`,
`DetailPill`, `FilterPill`, `FilterTile`, `ActiveChip`, `OptionRow`, `TopTab`, the header buttons and tabs,
`SideItem`. The player controls follow too (T-224h: `PDiscButton`, `PSkipPill`, `PSeekBar`). On touch `App()` also sets Compose's
`minimumTouchTargetSize` to the same value, so taps just outside a small target still hit it (**unverified**, device test).

**Look (T-394).** Same shapes, colours and surfaces as on TV, no second set of components. Do not write `if (isTouch())` for a colour or a corner. Differences:

| Topic | Rule | Code |
|---|---|---|
| Buttons | the text stays; icon keys that everybody knows (reload, bell, profile, back) have a spoken name | `KeyButton`, `HeaderKey` |
| Pressed | focus colour at 60 percent behind the content, a light film above it for pictures, no motion; nothing at rest. Comes from `App()`, so a new element needs only `clickable` after its `clip` and background | `KeyPress` |
| Text | design sizes (`spx`) never below 11 real sp; a label designed smaller keeps its design value | `TouchLayoutLogic.textFloor` |
| Icons | at least 18 real dp in a button | `touchIcon`, `touchDp` |
| Sidebar | names below the icons, width follows the longest name | `TouchLayoutLogic.railWidth` |
| Upright | a design pixel is as large as in landscape; where `Design.narrow` is true columns become fewer or stand below each other | `cardCols`, `SidePanes`, `TouchLayoutLogic` |
| Tablet sideways | Sports Hub: list left, page of the game right | `SportTouchLogic.split`, `LocalHubPane` |
| Hints | say "touch and hold" or "tap", never "OK"; hints about Back or arrow keys are left out | `DictT394.kt` |

**Long press.** Long OK and the Menu key have a touch twin: `Modifier.tapOrHold(onLong, onClick)` (`Keys.kt`). Use it in place
of `clickable(onClick)` wherever an element has `favKeys` or `menuKeys`, and pass the same action:

```kotlin
Modifier.favKeys { toggle() }.tapOrHold(onLong = { toggle() }, onClick = open)
```

On touch a long press runs `onLong` (`combinedClickable`); on TV, or with `onLong = null`, it is the plain `clickable`, and the
long OK stays with `favKeys` / `menuKeys`.

## 5. Logo

Chosen mark: **a remote with a round hole and a white play sign**.

- Files: `docs/brand/ipvio-mark.svg` (colour) and `docs/brand/ipvio-mark-mono.svg` (one colour). The SVG is the master; app icons are made from it.
- Shape on a 100 × 100 grid: body 44 × 90, radius 22, centred. Gradient `#4ADE80` → `#2DD4BF`, top left to bottom right.
- Round hole r 14 at (50, 34), with a white play triangle inside. Two key slots 16 × 5.5 at y 57 and 67, and one dot r 3 at y 81. All three are cut out, so the background shows through.
- No other colours or gradients inside the mark.
- Wordmark: "IPVIO" in Manrope bold, white on dark, next to the mark.
- Monochrome (Android themed icon, small sizes): the body in one colour, the play stays a cut-out shape.
- In code since T-129: the chosen mark in `res/drawable/ic_brand_mark.png`, `banner.png`, `ic_logo_fg.png`, `ic_logo_mono.png` and the legacy launcher icons, all rendered by `docs/brand/make_assets.py`. The wordmark is not Manrope (no new font): the banner uses Inter Bold.

App icons to choose from (T-740, maintainer, December 2026): the original plus Gold, Platinum, Red, Ice blue and White (the neon emblem in other colours) and Soft and Night. They are used only on the home screen of the device and in the settings list, never as the logo inside the app. Pictures in `docs/brand/icons/`, resources built by `docs/brand/make_launcher_icons.py`.

## 6. Rules for new code

1. Look for the shared component first (section 7). Do not copy its look into a screen, and do not call `Dialog` or `Popup` directly.
2. No new `Color(0x…)` outside `Ui.kt`, `Look.kt` and `Brand.kt`.
3. No new corner radius as a raw number: use the tokens of 2.3.
4. Focus comes from the shared parts of section 3. Never an own focus colour.
5. Logic that decides something (which rows show, sizes, order) goes into a `*Logic.kt` file with a test.
6. Every text goes through the dictionaries (German key), with a translation in **all 16 languages** of `I18nCore.CODES`.
7. Run `ui-check.sh`, `focus-check.py` and `untranslated-check.py` before reporting a UI change.

## 7. Which component for what

All files are in `app/src/main/java/com/ipvio/stream/`.

| Purpose | Use | File |
|---|---|---|
| Main action of a page | `HeroButton(…, primary = true)` (`KeyRole.MAIN`) | `HomeParts.kt`, `KeyLook.kt` |
| Rating of a suggestion (Discover, T-739) | its own row above the other buttons: two large `HeroButton(…, showText = true)` with `AIcon.ThumbUp` / `AIcon.ThumbDown`, in one `KeyGroup` with the row below; Play stays the one accent key | `DiscoverScreen.kt` |
| Black and blue buttons of a title page | `HeroButton(…, title = true)` (black) or plain `HeroButton` (blue): `KeyButton`, `KeyRole`, `keyRest` | `HomeParts.kt`, `KeyLook.kt` |
| Buttons in one line that never wraps | `KeyRow` | `KeyLook.kt` |
| Ordinary button, small button | `PillButton`, `SmallPill` (keys despite the names); a button that removes something passes `danger = true` | `Components.kt` |
| Button on older pages, list button | `FocusButton`, `ListButton` | `Ui.kt` |
| Small solid key of your own | `Modifier.solidKey` | `KeyLook.kt` |
| Header, header icon key | `HeaderBar`, `HeaderKey` | `Header.kt`, `QuickPanel.kt` |
| Tabs | `TopTab` (header), `SettingsTabBar` (inside settings) | `TopTab.kt`, `SettingsTabs.kt` |
| Switch in the header (Anime hub: all, movies, series) | `HeaderTab` with `selected`: the chosen key has the accent outline and accent text, and its label stays in a narrow header | `Header.kt` |
| Filters | `FilterPill`, `FilterTile`, `DropdownTile`, `ActiveChip`; Sports Hub `HubFilterButton` | `Dropdown.kt`, `SportBar.kt` |
| List of choices (menu); a second action on a row is long OK / long press (`onHold`), named by the line below the list (`hint`) | `OptionPopup`, `OptionRow` | `Dropdown.kt` |
| Window | `AppDialog` with `WindowCard`, `WindowTitle`, `WindowText`, `WindowButtons`, `rememberStartFocus` | `AppWindow.kt` |
| Window hosted by a page or the player that brings its own scrim (phone search, TV guide choice, list name) | `PageWindow` (T-601): on TV an `AppDialog` without extra dimming or animation, so the cursor cannot leave it; on touch the content stays in the page | `LiveTab.kt` |
| Yes / no question | `AskDialog`; when "no" is an action of its own, `onDismiss` says what Back does (T-737: Back never chooses it) | `AppWindow.kt` |
| Menu on an element | `AppPopup` | `AppWindow.kt` |
| Quick settings of a page | `QuickSettings`, `QuickPanel`; rows decided in `QuickPanelLogic` | `QuickPanel.kt`, `QuickPanelLogic.kt` |
| Row poster | `RowPosterCard` | `HomeParts.kt` |
| Other home cards | `PosterTile`, `LandscapeCard`, `ChannelNowCard`, `ChannelDetailCard` | `HomeParts.kt` |
| Poster card with title, live tile | `PosterCard`, `LiveCard`; the live tile has the card style "Colored" (T-682, maintainer, 28.12.2026): a still gradient in the channel's colour (`colorFor` to `Surf2`) on the logo field only, off by default, never a page background or an animation | `Components.kt` |
| Cards per row (small, normal, large) | `CardSizeLogic.perRow` | `CardSizeLogic.kt` |
| Channel row | `ChannelRowLines` + `Modifier.edgeProgress`, measures in `ChannelRowLogic` | `LiveTab.kt`, `KeyLook.kt`, `ChannelRowLogic.kt` |
| Episode row | `EpisodeRow` (private: extend it there) | `DetailScreen.kt` |
| Row heading | `SectionHeader` | `Components.kt` |
| Input field | `Field` | `Ui.kt` |
| Setting: switch, selection, chip | `ToggleRow`, `SelectRow`, `ChoiceChip` | `SettingsHub.kt` |
| Box for a control with its text; group surface | `SettingBox`, `Modifier.settingsPanel` | `SettingBox.kt`, `SettingsTabs.kt` |
| Setting that changes the look (studio page) | `StudioChoice`, `StudioSwitch`, `StudioLink`, `StudioPick` (list one level deeper; with `picture` for the app icons, T-740) | `StudioRows.kt`, `StudioPages.kt`, `AppearanceStudio.kt` |
| Live rewind bar (player, T-527) | `TimeshiftSection`: the film timeline `PSeekTrack` with a preview, one jump on OK or after a pause | `TimeshiftBar.kt` |
| Loading | `LoadingCircle`, `LoadingLine`; list reload `ReloadLine`; `KeyLoader` only when adding a playlist | `LoadKeys.kt`, `LoadingOverlay.kt` |
| Empty page | `EmptyState`; in the Sports Hub `HubEmpty` | `Visuals.kt`, `SportUi.kt` |
| Problem with a next step | `ProblemBox` (setup), `HubNotice` (Sports Hub) | `AddPlaylistParts.kt`, `SportUi.kt` |
| Short message | `AppToast.show` | `AppToast.kt` |
| Badge or mark | `Badge`, `KeySign` | `Components.kt` |
| Player keys and menu | `PDiscButton`, `PSkipPill`, `PSeekBar`, `PPanelRow` | `PlayerControls.kt` |
| Player surfaces and messages | `playerSurface`, `playerHead`, `playerFoot`; `PlayerLoading`, `PlayerMessage`, `PlayerFlash` | `PlayerTheme.kt`, `PlayerOverlays.kt` |
| Trailer | `TrailerPreview` under the page with `TrailerControls`; pages without automatic trailer `PageTrailer`, `PageTrailerPlayer`, `PageTrailerControls`. Never a WebView in a window | `TrailerPreview.kt`, `TrailerView.kt`, `PageTrailer.kt` |
| Person page | `PersonScreen`, `PersonCard` | `CastUi.kt` |
| Sports Hub element | `HubKey`, `HubGameCell`, `HubNum` | `SportBar.kt`, `SportUi.kt` |
| Simple mode button | `BoomerButton` | `Boomer.kt` |
| Help on the phone (T-481): QR code beside an error; "Help" button in an error box | `HelpQr`, `HelpButton`, `openHelp` | `HelpUi.kt` |
| Number pad, keys | `PinPad`, `NumberKeys`, `InputKey` | `KeyPad.kt` |
| Setup page | `Modifier.setupPage`, `aboveKeyboard`, `WayRow`, `CheckTile` | `AddPlaylistParts.kt`, `LoadingOverlay.kt` |

## 8. Adding a new element

1. Search section 7 and the code for a component that does the job. Use it.
2. Only if none fits: build **one shared component** (not a copy inside a screen) from the tokens and focus parts, and add it to section 7 (and to section 3 or 4 if it has rules) in the same change.
3. Check every item:
   - [ ] Focus in all three looks: "White", "Accent colour", "Outline only".
   - [ ] Buttons that stand together are a `KeyGroup`: only the one with the cursor is filled, and it has the ring (section 3). Check with the cursor on each.
   - [ ] All seven styles (2.6), also the flat "Weak device" style with 0 dp corners.
   - [ ] A weak device (`DevicePerf.reduceVisuals`): no motion, no lift, plain surfaces.
   - [ ] Phone in landscape (and upright, `Design.narrow`); touch targets (4.8).
   - [ ] Large and very large text: nothing cut off.
   - [ ] Mirrored languages (Arabic, Hebrew).
   - [ ] Remote control: reachable with the arrow keys, where the cursor starts, where Back leads, where the cursor is after the action.
   - [ ] An explanation text sits in the same container as its setting.
   - [ ] No bad animation: if it does not run smoothly, no animation.
   - [ ] A new setting is in backup, reset and settings search; who chose nothing gets the default.
   - [ ] Texts in all 16 languages.
   - [ ] `ui-check.sh`, `focus-check.py`, `untranslated-check.py`, `behaviour-check.sh` clean; screenshots or device steps.
4. **Does it not fit the system? Do not deviate. Ask the maintainer.** A new rule exists only after their decision, and it is written here in the same change.

## 9. Where the code still differs

Known gaps, found in December 2026. They are not permission to repeat them; fixing one is its own task with approval (CLAUDE.md section 6).

| Rule | Code today |
|---|---|
| Manrope for headings (first decision) | not added; Outfit is the default |
| Corner radius from the style tokens | `RadiusM` / `RadiusL` / `RadiusXl` still in `Boomer.kt`, `Profiles.kt`, `CategoriesScreen.kt`, `BrowseScreen.kt`, `PlayerScreen.kt`, `PlayerGuide.kt`, `HomeScreen.kt`, `MetaBadge.kt`; they do not follow the style |
| 160 ms, no overshoot | `FilterPill`, `FilterTile` (`Dropdown.kt`), `PersonCard` (`SearchScreen.kt`) and missing titles (`CastUi.kt`) zoom with Compose's default animation |
| No glow | radial colour gradients behind the game header (`SportUi.kt`) |
| One status colour per state | the old `DS.Danger` is still used next to `DS.Error` |
| Screen change as a hard cut (first decision) | a short settle animation on screen change (T-093) |
| Not found in the code (first decisions) | item count on section headings, blurred picture for locked content, preview picture above the seek bar, arrow at the edge of a row |

History of the first redesign stages: [design/implementation-status-2026-12.md](design/implementation-status-2026-12.md).
