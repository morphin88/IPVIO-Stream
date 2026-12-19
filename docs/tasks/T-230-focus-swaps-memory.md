# T-230 – No focus gap on content swaps, row and tab memory

Step 5 of the focus audit `docs/quality/focus-audit-2026-12.md` (findings B1, B2, B3, B6, B7, C1, C2, C3). Branch
`claude/t-230-focus-swaps-memory`, from `claude/wonderful-tesla-y5i03c` (T-225, T-226). Maintainer approval: 11 Dec 2026
("do everything, bigger tasks in their own session"). Parallel tasks on other branches: T-227 (move the focus before removing),
T-228 (sidebar Right returns to the content), T-229 (shared zoom helper). Their parts were not touched.

## Goal

1. When content under the cursor is replaced, the cursor goes straight to the new content (no sidebar flash, B1 to B3).
2. Rows remember the chosen element when the focus comes back from below or above (B6, B7).
3. Stable keys where items move while focused (C1); dialogs without a fixed focus delay (C2); C3 documented.

## Mechanism (checked in the Compose 1.12.1 sources)

`ui-android-1.12.1-sources.jar`:

- `FocusTargetNode.onDetach` (Active / Captured): `focusOwner.clearFocus(force = true, clearOwnerFocus = false)` and
  `scheduleInvalidationForOwner()`.
- `FocusInvalidationManager.invalidateNodes` runs after the changes are applied; `invalidateOwnerFocusState` calls
  `focusOwner.clearOwnerFocus()` when `activeFocusTargetNode == null`. Android then gives the focus back to the Compose view,
  whose default focus is the top-left element (the sidebar).
- So a request *after* the change (next frame, fixed delay, `focusSoon`) always comes too late for one frame or more. The only
  way to avoid the gap is that the removed element is **not** focused when it is detached.

Chosen: **park the focus before the change** (`FocusPark.kt`). `park()` requests the focus for an invisible anchor of the same
screen (a size-0 `focusTarget` whose `focusProperties { canFocus }` is true only while parked). The removed element is then
Inactive, its `onDetach` does nothing, the owner keeps the focus. `land()` focuses the new target at once, then with
`focusSoon` until it is laid out, with an optional fallback so the cursor is not left on the invisible anchor. The park ends
when the focus leaves the anchor (`onFocusChanged`). A `focusTarget` has no bring-into-view, so parking scrolls nothing.

Rejected: focusing a visible stable element (a tab) during the swap (it would light up for a frame); making a container the
anchor (a focus target with `canFocus = false` acts as a focus group and changes the geometric search inside it); requesting the
new target in the same frame (it is not attached yet).

Row memory: `Modifier.focusRestorer()` (stable in 1.12) where a plain "last focused child" is right and no direct request into
the row must keep its own target (cast and similar rows; the LazyRow's scrollable node is the focus group it needs, see
`Scrollable.kt` in foundation 1.12.1). Where direct requests must keep their target ("Back = Filters", `HeaderFocus.returnTo`,
sidebar Right): own rule `Modifier.enterRemembered(FocusChoice)`, a `focusGroup()` with `onEnter` that acts only for Up and
Down (`FocusTransactions.performCustomRequestFocus` runs the enter rule of an Inactive group for every request into it, also
`requestFocus()` with `Enter`; `focusRestorer` would redirect those too).

## Subtasks

| # | Finding | Change | Files |
|---|---|---|---|
| T-230a | B1, B2, B3 | `FocusPark` helper + `FocusSwapLogic`; park/land on: settings page open/close (all `page` changes go through `go()`), category folder open/close, content choice folder open/close (key, tile, touch "Back"), Add playlist step 1/2 (TV), Downloads episodes open/close (replaces the T-226 "request at once"); ViewLive bar: `focusSoon` instead of `delay(250)`. The old retry loops in CategoriesScreen and ContentChoiceScreen stopped after the first try, because `runCatching { requestFocus() }.isSuccess` is true also when nothing was focused | `FocusPark.kt` (new), `FocusSwapLogic.kt` (new), `SettingsHub.kt`, `CategoriesScreen.kt`, `ContentChoiceScreen.kt`, `AddPlaylistScreen.kt`, `DownloadUi.kt`, `ViewLive.kt` |
| T-230b | B6 | `focusRestorer()` on the cast row and the similar titles row; DetailFocus ("c:", "s:", "d:") unchanged | `CastUi.kt` |
| T-230c | B7 | `enterRemembered`: person page tabs (open tab), Sports Hub top tabs (chosen tab; `down = sportReq` unchanged), filter pills above title grids (last used pill; `filterFocus` / Back / Menu rules unchanged), header tabs (last focused tab; `HeaderFocus.returnTo` unchanged) | `FocusPark.kt`, `CastUi.kt`, `SportHub.kt`, `BrowseScreen.kt`, `Header.kt` |
| T-230d | C1 | Own channel lists keyed by channel id (`FocusSwapLogic.uniqueKeys`; the old "id#index" changed on every move); name dialog `focusSoon` | `LiveTab.kt` |
| T-230e | C2 | `focusSoon(FocusSwapLogic.waitMs(old delay))` in UpdatePrompt, WhatsNew, LoadingOverlay (3), TrailerDialog, EpgPicker, PlaylistEditDialog, SectionPlaylistUi, RemoteUi, FitCalibration, SportAlerts, Boomer (2); ContentChoiceScreen (2), SettingsHub reset dialog, LiveTab name dialog, AddPlaylistScreen QR dialog in T-230a / T-230d | 11 files |
| T-230f | docs | Register B-244 (marker), B-248, B-249, B-250; TESTING T73, T74; CHANGELOG; audit marked; this file; WORK_STATE | `docs/` |

### C1: lists checked and left alone

- Categories list (`CategoriesScreen.ListMode`): already keyed by name (`rowKeys`), the selection follows a moved category.
- "Continue watching" (`HomeScreen.ResumeRow`) and the home card rows (`HomeParts.CardRow`, favourites row): **no keys on
  purpose.** A keyed lazy row follows the key of its first visible item (`LazyListScrollPosition.updateScrollPositionIfTheFirstItemWasMoved`),
  so a title that moves to the front (after playing it) would be hidden to the left of the row on the way back. Removing a card
  already keeps the slot focused (the next card takes it); the last card is T-227. Favourites are moved in the Favorites tab,
  whose cards follow with `followFav`.
- Static lists (48 in the audit): unchanged.

### C3

`LiveTab.enterChannels` / `backToCategory` (retry in 30 ms steps) left as is: it works, and a change would touch the Live TV
channel focus logic (B-003 and related entries) for a rare double key press. No simple improvement found.

## Not changed

- `PlayerScreen.kt` and the player files (protected area). Player findings stay open: the player lists without keys (audit C1)
  and the player's own fixed-delay focus requests were not reviewed in this task.
- `LiveTab.kt` line ~187 (`delay(300)` before the keyboard's first key after "Add"): not in the C2 list, left.
- T-227, T-228, T-229 parts (delete rows, sidebar return, zoom helper).

## Risks

- A park whose swap does not happen would leave the cursor on the invisible anchor until the next key press (the press then moves
  from the top-left of the content). Guarded by `FocusSwapLogic.swapParks` (settings, category folder) and by parking only in the
  handlers that always change the state; `land()` has a fallback in settings, categories and content choice.
- `enterRemembered` adds a focus group around four rows. Inside a group the geometric search looks at the siblings first; for a
  single row this gives the same result (checked by reading, not on a device).
- Dialogs: the first request comes one frame after composition instead of after a fixed wait. `focusSoon` keeps trying for at least
  300 ms, so a dialog window that needs longer is still focused.
- "Continue watching" keyed rows would interact with T-227; left unkeyed (see C1).

## Checks

- Ran: `FocusSwapLogicTest` 8/8 (kotlinc 2.0.21, JUnit 4.13.2); kotlinc syntax check of every changed Kotlin file (0 syntax
  errors, unresolved Android symbols only); `behaviour-check.sh` (0 missing); `focus-check.py` (0 findings);
  `ui-check.sh` (0 over baseline); `protected-check.sh origin/dev` (no change); `english-check.sh origin/dev` (see commit).
- Not run: Gradle build, Android unit tests in Gradle, device. Device steps: `docs/BEHAVIOUR-REGISTER.md` B-248, B-249, B-250
  (and B-244, B-243, B-180 for the touched screens).
- Status: done, not device tested.
