# T-122 Design stage C, package 1: Home, Detail, Search, Browse and Cast screens

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-1-screens` (from `ui/redesign`). Depends on T-113 to T-121. Approved by the maintainer ("do everything, also stage C"). These files were locked until now because the open playlist branches change them; the maintainer lifted the lock knowingly. Expect merge conflicts with `feature/T-108-playlist-database` and `feature/T-109-playlist-setup-choice` in these files (only single lines: colours, radii, focus modifiers).

## Goal
Move `HomeScreen.kt`, `DetailScreen.kt`, `SearchScreen.kt`, `BrowseScreen.kt` and `CastUi.kt` to the design tokens. Look only: no text, logic, focus order, focus requester, key handling or data changed.

## Affected files
| File | Change |
|---|---|
| `HomeScreen.kt` | `WideCard`: `RadiusCard`, white 4 dp frame on focus, 3 dp progress line without track, black alpha fade; hero button glass at rest; dots and skeleton on tokens |
| `DetailScreen.kt` | Episode row: white 4 dp frame on the picture, faint row surface, no shadow, `RadiusCard`, 3 dp progress line; season entry white on focus with dark ink, no glow; dialog `RadiusPanel` with hairline; IMDb badge `DS.ImdbYellow` |
| `SearchScreen.kt` | Window `RadiusPanel`; sport card `RadiusCard` with white 4 dp frame; keyboard key `RadiusField`; chips `RadiusPillPercent` |
| `BrowseScreen.kt` | Year popup, info panel and skeleton `RadiusCard`, hairline; chips and hint pill `RadiusPillPercent` |
| `CastUi.kt` | Facts card and missing-title picture `RadiusCard`; scrim as black alpha |

## Not in this package
- Home quick tiles keep their per-category colours (identity colours, not state colours).
- Detail seasons as "round numbers only" (DESIGN.md 4): changes the layout and focus order, own task.
- Posters without title, active tab dot: own tasks.

## Risks
- Visible change on the main screens (approved). No type check here; CI and Android Studio will show a compile error.
- Merge conflicts with the playlist branches (see above).

## Device test steps
1. Home: "Continue watching" cards have a white 4 dp frame on focus and a thin progress line; the big picture buttons are glass.
2. Detail (series): move through episodes: the picture gets the white frame, no shadow; the row only gets a faint surface. Seasons: the focused entry is white with dark text.
3. Search: sport hit cards have the white frame; keyboard keys and chips look as before but with the new corners.
4. Browse (Movies): year popup has small corners and a thin line; the loading skeleton has small corners.
5. Person page: cards have small corners.

## Test results
- Syntax check with kotlinc 2.0.21: 155 messages before and after, the same list, no new error.
- `.claude/scripts/ui-check.sh`: exit 0, baseline lowered.
- Not built, not device tested.
