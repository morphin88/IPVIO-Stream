# T-113 Design stage A: tokens, focus and shared controls

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `claude/youthful-volta-v2p1ef`. Depends on T-112 (`docs/DESIGN.md`). Approved by the maintainer on 3 Dec 2026 ("stage A approved, Manrope everywhere, 1.04 is fine").

## Goal
Move the shared, central UI code to the design rules in `docs/DESIGN.md` (sections 2 to 4) without touching the screens that the open playlist branches change (`feature/T-108-playlist-database`, `feature/T-109-playlist-setup-choice`). Because every screen uses these shared pieces, most of the app changes its look at once.

## Affected files
| File | Change |
|---|---|
| `ThemeMath.kt` | `FOCUS_SCALE_MAX` 1.04 caps every focus scale (before: 1.02 to 1.18 per element, also the two player buttons); `FOCUS_MS` 160 |
| `Ui.kt` | New `DS` tokens (`RadiusCard` 6, `RadiusField` 12, `RadiusPanel` 22, `RadiusBadge` 6, `RadiusPillPercent`, `PictureFocusBorder` 4, `Line` 1, `FieldRing`, `FieldRingGap`, `ProgressHeight` 3, `LiveRed`, `GlassLine`); `buttonColors` without the accent tint plus a line colour; `focusTween()`; `focusGlow` no longer draws a shadow; `FocusButton` glass with line; `Field` 12 dp, line only, white ring with gap on focus |
| `Components.kt` | `PillButton`, `SmallPill`: line at rest, 160 ms; `Badge`: outline, 6 dp, no default fill; `QualityBadge`: 4K gold outline instead of gold surface; `SectionHeader`: 26 sp, no accent bar; `PosterCard`, `LiveCard`: 6 dp, 4 dp white focus frame, progress hairline without track; LIVE as outline badge |
| `Header.kt` | Tabs: glass with line; round and text header buttons: no surface at rest |
| `Dropdown.kt` | `OptionPopup`: 6 dp, no border; `OptionRow`: white focus with dark ink |
| `Visuals.kt` | Click pulse without bounce |
| `CoreLogicTest.kt` | Focus scale expectations updated, new test for the cap |
| `docs/BEHAVIOUR-REGISTER.md` | B-070 |
| `docs/DESIGN.md`, `CHANGELOG.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | Status, internal line, handoff, lower baseline |

## Not in this stage (and why)
- Manrope font: the font is a user setting (Settings > View, list "Outfit, Inter, …", stored index). Manrope for headings and Inter for text needs new font files, a heading style used by the screens, and a decision how the stored font choice maps. Own task (DESIGN.md section 7, step 6).
- Poster cards without a title: needs the title in a banner on every screen that shows posters (search, grids). Own task.
- Active tab with a dot: the header tabs have no active state in the code today; adding one is new behaviour.
- Toggle and select rows, settings screens, dialogs, empty and error states, status colours, default background, logo, player parts: later stages.
- Screens changed by the playlist branches (`HomeScreen`, `BrowseScreen`, `CategoriesScreen`, `SearchScreen`, `DetailScreen`, `SettingsHub`, `CastUi`): untouched, they get the look through the shared components.

## Interpretations (tell the maintainer)
- Badges on pictures keep the dark scrim under the outline, otherwise LIVE, 4K and rating are not readable on bright posters.
- Input fields keep a very faint surface (white 8 %) under the line, so the field is visible on every background.

## Risks
- Visible change for every user (approved).
- The player play button and skip button now grow by 4 % instead of 12 % and 5 % (central cap, the maintainer approved 1.04 everywhere). `PlayerControls.kt` itself is unchanged.
- Without a type check here, a compile error is possible; CI (`build.yml`) and Android Studio will show it.

## Device test steps
1. Home, Movies, Series: move through a poster row. The focused poster grows a little (no jump, no bounce), has a white frame with small corners and no dark shadow. Progress in "Continue watching" is a thin line at the bottom.
2. Live TV cards (Home row, search): white frame on focus; LIVE is a red outline; 4K is a gold outline.
3. Detail page: "Play" and the other buttons look the same at rest (glass, thin line); the focused one is white with dark text.
4. Header: tabs are glass pills with a thin line; the round buttons (search, profile, settings) show only the icon until focused.
5. Any dropdown (e.g. a filter in Movies): the list has small corners and no border; the focused row is white with dark text, the check mark of the chosen row is visible on white.
6. A text field (search, add playlist): thin line at rest; on focus a white ring with a small gap; OK still opens the keyboard, Up/Down leave the field.
7. Settings > "Design and color", "Motion": "Subtle" makes the focus growth smaller, "Off" removes it.
8. Settings > General > Device performance "Weak device": no focus growth, no shadow.
9. Player: the play button and the skip button still react to focus (smaller growth).

## Test results
- JVM: `animation_stufen` and the new `focusScaleIsCappedAtTheDesignValue` (`CoreLogicTest`) run here with kotlinc 2.0.21 and JUnit 4: 2/2 passed. The rest of `CoreLogicTest` was not run here.
- Syntax check of `Ui.kt`, `Components.kt`, `Header.kt`, `Dropdown.kt`, `Visuals.kt` with kotlinc (no Android classes, so no type check): the same error list as the unchanged files (all from the missing Compose classpath), no new error.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 333 → 325, raw radii 89 → 82; baseline lowered.
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing (new B-070). Entries touched: B-070 (new); the search badge marker (`kindBadge`) is still there and the badge still shows, now as an outline.
- Not built, not device tested.
