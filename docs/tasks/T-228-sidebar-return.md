# T-228 – Right from the sidebar goes back to the element the cursor came from (focus audit A6)

Approved by the maintainer on 11 Dec 2026 ("do everything, bigger tasks in their own session"). Branch
`claude/t-228-sidebar-return`, from `claude/wonderful-tesla-y5i03c` (T-225, T-226). Numbers: register B-246, TESTING T71.

## Goal

Audit finding A6 (`docs/quality/focus-audit-2026-12.md`): from the sidebar, Right (Left for a sidebar on the right, Down for a
sidebar at the top) must put the cursor back on the content element it came from, on every screen with a sidebar: Home
(including the settings tab and its open pages), Movies / Series ("All Movies" grid and cinema view), the category pages,
Search (results, not only the search field) and the Downloads tab.

Before: `Sidebar.kt` sent the out key to `ContentMemory.restore()` (set only by elements with `trackFocus()`), then to
`ContentFocus.req`, else the normal geometric search. Settings rows, title grids, search results and downloads do not track,
so the cursor landed on the element next to the sidebar icon (or on a stale tracked element).

## What the Compose sources say (ui-android 1.12.1, foundation-android 1.12.1, BOM 2026.09.00)

Checked in `FocusRestorer.kt`, `FocusTransactions.kt`, `FocusTargetNode.kt`, `FocusRequester.kt`,
`FocusRequesterModifierNode.kt`, `TwoDimensionalFocusSearch.kt`, `FocusOwnerImpl.kt` (ui) and `Scrollable.kt`,
`ScrollableArea.kt`, `LazyList.kt` (foundation).

1. **`Modifier.focusRestorer(fallback)` stores one level only.** With the default `ComposeUiFlags.isFocusRestorationEnabled = false`
   its `onExit` calls `saveFocusedChild()`, which stores the `compositeKeyHash` of the *direct* focus-target child that has focus.
   `restoreFocusedChild()` finds that child and either asks it to restore its own stored child or, if the child is focusable,
   focuses it. Every scroll container is a focus target of its own (`scrollableArea` delegates a
   `FocusTargetModifierNode(Focusability.Never)`; `LazyColumn`, `LazyRow`, `LazyVerticalGrid`, `verticalScroll`,
   `horizontalScroll`). So one restorer on a screen's content area cannot reach a card inside a row inside a list: the chain
   breaks at the first container without its own stored child.
2. **A disposed lazy item cannot be restored.** `restoreFocusedChild` only visits attached children
   (`child.isAttached && compositeKeyHash == stored`). When the remembered item was scrolled out and disposed, the restore
   returns false (then `focusRestorer` uses its fallback). While the cursor is in the sidebar the lists do not scroll, so this is
   rare; a list rebuilt meanwhile (new data) can also miss.
3. **`focusRestorer` takes over programmatic `requestFocus`.** A request for an element inside the container runs the `onEnter`
   of every ancestor that does not have the focus yet (`performCustomRequestFocus`: Inactive parent ->
   `performCustomEnter`). The restorer's `onEnter` then calls `restoreFocusedChild()`, which moves the cursor to the remembered
   child and reports a redirect: the original request (for example `ContentFocus.req` after a menu pick, the Live TV category
   return B-003, `LastFocus` / `restoreFocus`, the cinema view's title request) would land on the remembered element instead.
   With `fallback = Cancel` a failed restore would even cancel the request.
4. **A new focus group would change Left.** The 2D search looks among the siblings inside the innermost focus group first
   (`twoDimensionalFocusSearch`). Wrapping a content area in a new group would make, for example, Left from a settings row
   prefer the page's Back arrow (up-left, inside the group) over the sidebar.
5. `FocusRequester.saveFocusedChild()` / `restoreFocusedChild()` are public and not experimental. `moveFocus` and
   `requestFocus` both run `onExit` on every focus target the cursor leaves, from the inside out
   (`performCustomClearFocus`), before the focus changes.

## Approach (chosen)

Not `focusRestorer`, because of points 1, 3 and 4. Instead the same mechanism, controlled by the app:

- `Modifier.returnLevel()` (`Nav.kt`): a `FocusRequester` plus an `onExit` rule on the focus target of an **existing** list, row,
  grid or scroll column. When the cursor leaves it, it stores its focused child (`saveFocusedChild`) and reports itself to
  `SidebarReturn.memory` with the number of the current key press. It never moves the cursor, so programmatic requests and the
  existing enter rules are untouched, and no new focus group is added.
- Levels are left from the inside out, so the last level reported is the outermost one; `restoreFocusedChild()` on it walks
  down the stored children of the nested levels to the exact element.
- `ReturnMemory` (`SidebarReturnLogic.kt`, pure): the level only counts when it was stored by the **same key press** that moved
  the cursor into the sidebar (`Sidebar` calls `sidebarEntered(Calm.keyCount)` when it gains the focus; `Calm.onKey` now counts
  the key presses). A level left earlier (grid -> header button without a level -> sidebar) is forgotten, and the old fallbacks
  apply. A menu pick and a disposed level clear it too.
- `Sidebar.kt`, out key: `SidebarReturnLogic.firstThatWorks(level, ContentMemory, ContentFocus)`. A way also counts as done when
  the cursor has left the sidebar although the request said false: the settings tab bar's enter rule (B-180) moves the cursor to
  the open tab and cancels the request.

Levels added (smallest set that covers A6):

| Screen | Level | File |
|---|---|---|
| Home, Recently watched, settings tab and its pages | main `LazyColumn` (settings rows are its direct children) | `HomeScreen.kt` |
| Settings pages with tabs | tab bar: its scroll target and its focus group | `SettingsTabs.kt` |
| Movies / Series | filter pill row, active-filter chip row, "All Movies" grid, cinema view title row | `BrowseScreen.kt` |
| Category pages | category list, title grid next to it, category tiles | `CategoriesScreen.kt` |
| Search | result list, the two result row types, the people row | `SearchScreen.kt` |
| Downloads tab | the page's scroll column | `DownloadUi.kt` |

Home rows keep working through `trackFocus()` (the chain stops at the row, then `ContentMemory` takes over, as before).

## Kept unchanged

`ContentMemory` / `trackFocus`, `ContentFocus.req` (now 2nd and 3rd way), the sidebar's own enter rule (`enterTo` the active
icon), `HeaderFocus`, `LastFocus` / `restoreFocus`, the settings tab bar rule (B-180) and Back arrow, the Live TV category return
(B-003, Live TV has no level), B-001 (Left from the grid to the category), the menu-pick loop in `onPick`.

## Known limits

- Elements outside every level and without `trackFocus()` (the search panel on the left, the search hero buttons and category
  tiles, the header buttons of Movies / Series, the category pills) keep the old behaviour (fallbacks).
- Rows with their own scroll inside a settings page (profile row) and the cinema view's detail part are not levels: there the
  old behaviour applies.
- If the remembered lazy item was disposed (point 2), the fallbacks apply.
- A move into the sidebar that is not caused by a key (a removed element, A5) never counts as "same key press" unless a level was
  left during that press; then the fallbacks apply.

## Affected files

`SidebarReturnLogic.kt` (new), `Nav.kt`, `Calm.kt`, `Sidebar.kt`, `HomeScreen.kt`, `SettingsTabs.kt`, `BrowseScreen.kt`,
`CategoriesScreen.kt`, `SearchScreen.kt`, `DownloadUi.kt`; test `SidebarReturnLogicTest.kt`; docs: this file, register B-246,
`docs/TESTING.md` T71, `CHANGELOG.md`, `docs/quality/focus-audit-2026-12.md` (A6), `docs/tasks/WORK_STATE.md`.

## Acceptance criteria

1. Each screen of the goal: move into the content, Left into the sidebar, Up / Down in the sidebar, Right: the cursor is on the
   element it came from.
2. No change for the special rules listed above; picking a sidebar entry still goes to the new screen's start element.

## Risks

- Visible on every screen with a sidebar (approved). Worst case for a broken chain: the old behaviour.
- `saveFocusedChild` registers its stored value in the saveable state registry (same as `focusRestorer`); harmless.
- Two `FocusRequester`s on the settings tab bar row sit on two different focus targets and are never used for `requestFocus`.

## Test results

- Ran: `SidebarReturnLogicTest` 7/7 (kotlinc 2.0.21, JUnit 4.13.2); kotlinc syntax check of the 10 changed Kotlin files:
  0 syntax errors (unresolved Android symbols only); `behaviour-check.sh` 641 markers, 0 missing (with B-246);
  `focus-check.py` 0 findings; `ui-check.sh` 0 over baseline; `protected-check.sh origin/dev` no change;
  `english-check.sh origin/dev` only German UI keys from T-225 / T-226.
- Not run: Gradle build, device. Device steps: `docs/BEHAVIOUR-REGISTER.md` B-246.

Status: done, not device tested.
