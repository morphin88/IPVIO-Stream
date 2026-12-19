# T-229 – Zoom drawn inside the focus node (focus audit B5)

Step 4 of the follow-up of T-225, from `docs/quality/focus-audit-2026-12.md` (finding B5, fact 3). Branch
`claude/t-229-focus-zoom`, from `claude/wonderful-tesla-y5i03c` (T-225, T-226). Maintainer go-ahead: 11 Dec 2026 ("do
everything, bigger tasks in their own session"). Register B-247, TESTING T72.

## Goal

Every focusable component that grows on focus must be searched by the D-pad at its real size. Before, 37 components zoomed with
`graphicsLayer { scaleX = s; scaleY = s }` before their `clickable` / `focusable`. The layer moves the layout coordinates, so the
focus search (`FocusTargetNode.fetchFocusRect` → `localBoundingBoxOf`) saw the zoomed rectangle: Down could jump to a taller
neighbour in the same row, Right to a wider element under a left-aligned button. The look must stay the same.

## Solution: `Modifier.focusZoom { s }` (`FocusZoom.kt`)

A shared modifier that replaces the `graphicsLayer` zoom **in the same place of the chain**, so nothing else moves:

- It scales only the drawing (`DrawModifierNode`, `scale(s, s, pivot) { drawContent() }`), not the layout. The focus search,
  touch and positions see the real size.
- Everything after it is drawn zoomed exactly as before: `clip`, `background`, `border`, `drawnBorder`, `focusGlow` (no-op), the
  padding inside the zoom, and the press / focus overlay of `clickable` (`DefaultDebugIndication`, the app sets no
  `LocalIndication`). So the overlay keeps its zoomed, clipped shape; it is **not** drawn at the real size (that was the cost of
  the T-225 / T-226 way, "graphicsLayer after clickable", and is now undone for the two person cards too).
- Bring-into-view room: it is also a `BringIntoViewModifierNode`. A scroll request from the focus node inside it is grown by the
  current zoom (`FocusZoomLogic.zoomedRect`) before it goes up to the list, as the layer did. So a list scrolls as far as before,
  including the edge cases (`FocusScrollMode.off` on detail pages, `edgeOnly` in the settings).
- `graphicsLayer {}` (no transform) behind it keeps the content in its own layer, so an animation frame redraws only the scaled
  layer, as before.
- `pivotX` (default 0.5) covers the two list rows that zoom from their left edge (`TransformOrigin(0f, 0.5f)`): `EpisodeRow`,
  `ChannelLine`.

Verified against Compose 1.12.1 sources (`BringIntoViewModifierNode` is public and stable in `androidx.compose.ui.relocation`;
`FocusableNode` asks the nearest ancestor `BringIntoView` node). `FocusZoom.kt` was compiled with kotlinc 2.0.21 against the
Compose 1.12.1 `ui`, `ui-graphics`, `ui-geometry`, `ui-unit` and `runtime` class jars (no errors).

Order-dependent things checked per component: the zoom keeps its place, so `clip`, `background`, borders, padding, key handlers
(`onPreviewKeyEvent`, `favKeys`, `menuKeys`, `tapOrHold`), `trackFocus`, `billboardFocus` and a `focusRequester` passed in by the
caller (inside `modifier`, before the zoom) stay in the same order and still reach the same focus node.

## Components changed (one modifier line each)

| File | Components |
|---|---|
| `Ui.kt` | `FocusButton`, `ListButton` |
| `Components.kt` | `PillButton`, `SmallPill` (zoom × pulse), `PosterCard`, `LiveCard` |
| `HomeParts.kt` | `HeroButton`, `DetailPill` (zoom × pulse), `QuickTileCard`, `ChannelNowCard`, `PosterTile`, `LandscapeCard`, `ChannelDetailCard` |
| `HomeScreen.kt` | `WideCard` |
| `Header.kt` | `NavTab` |
| `DetailScreen.kt` | `EpisodeRow` (left pivot) |
| `CastUi.kt` | `MissingCard` (its alpha stays in its own `graphicsLayer` after the zoom), `PersonCard` (T-225 way replaced) |
| `SearchScreen.kt` | `HeroButton`, `SportCard`, `KbKey`, `SketchKey`, `PersonCard` (T-226 way replaced) |
| `SettingsHub.kt` | `SettingsCard`, `ChoiceChip`, `Swatch` |
| `ThemeCard.kt` | `ThemeCard` |
| `Dropdown.kt` | `FilterPill`, `FilterTile`, `StepButton` |
| `AddPlaylistScreen.kt` | `ModeTab` |
| `CategoriesScreen.kt` | `CatTile`, `CatListRow` (lift while moving) |
| `LiveTab.kt` | `CatRow` (lift while moving), `ChannelLine` (left pivot) |
| `SportTab.kt` | `GameCard`, `SportCard`, `SportChannelTile` |
| `SportUi.kt` | `HubCardBox` |
| `Boomer.kt` | `BoomerTile` (its `clickable` is added in a second statement, so the script does not see it) |

Unused `graphicsLayer` imports removed in the files that no longer use it. No protected name changed, no new text, no new
dependency, no colour or radius change.

Not changed: zooms without a focus node behind them (`Hero` progress bar, `DesignPreview` sample card, the scene image of
`RowPosterCard`, whose focus sits on the poster slot).

## Open (on purpose)

- **Player**: `PlayerControls.kt` `PRoundButton`, `PSkipPill` still zoomed before their focus node (protected area).
  **Done in T-231 (B-251)** after the maintainer's approval; `focus-check.py` has no known open zoom any more.

## Automatic check

`.claude/scripts/focus-check.py` has a second check: a `graphicsLayer { ... }` that sets `scaleX` / `scaleY` followed in the
same modifier chain by a focus node (`clickable`, `combinedClickable`, `focusable`, `selectable`, `toggleable`,
`triStateToggleable`, `focusTarget`, `tapOrHold`) is a finding ("ZOOM BEFORE FOCUS NODE"). Escape: `focus-check: ok <reason>` on
the `graphicsLayer` line. Known open zooms are listed by file and function in `KNOWN_OPEN`. The first check (dead enter / exit
rules) and the exit code rules are unchanged. Before this task: 37 zoom findings; after: 0 findings, 2 known open.

Limit: the check follows one modifier chain; a chain continued in a second statement (`BoomerTile`'s `m = m.clickable(...)`) is
not seen.

## Pure logic and tests

`FocusZoomLogic.kt` (no Android imports): the zoomed rectangle for the bring-into-view room. `FocusZoomLogicTest` 5 tests.

## Checks

- Ran: `FocusZoomLogicTest` 5/5 (kotlinc 2.0.21, JUnit 4.13.2); `FocusZoom.kt` + `FocusZoomLogic.kt` compiled against the
  Compose 1.12.1 class jars (0 errors); kotlinc syntax check of all 20 changed or new Kotlin files (0 syntax errors; unresolved
  Android symbols only); `behaviour-check.sh` 634 markers, 0 missing; `focus-check.py` 0 findings, 2 known open (37 before);
  `ui-check.sh` 0 over baseline; `protected-check.sh origin/dev` no change; `english-check.sh origin/dev` no new finding from
  this task (the listed ones come from T-225 / T-226 German UI keys).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-247.
- Register markers changed: B-243 and B-244 pointed at the old `graphicsLayer` line of the two person cards; they now point at
  `focusZoom` (same purpose: the focus search sees the real size).

## Risks

- Draw-only zoom: hit testing for touch uses the real size (before: the zoomed size, a few dp more while focused). Not visible.
- `Billboard.focusCo` (position of the focused card) is now the real top instead of the zoomed top; it only picks the row of the
  card, the real top is the safer value.
- Not compiled with Gradle: the call sites were checked by syntax only; the helper itself compiled against the real classes.

Status: done, not device tested.
