# Focus (D-pad cursor) audit – December 2026 (T-225)

Read-only review of the whole app for places where the cursor does not go where the user expects. Done on 11 Dec 2026 after
the four fixes of T-225 (`docs/tasks/T-225-focus-return.md`). Source: reading the code and the Compose 1.12.1 sources
(BOM 2026.09.00). **Nothing here is device tested.** "Confirmed in code" means the code path is clear; the visible effect still
needs a device check.

## How the cursor moves (facts the findings rely on)

1. **Geometric search.** A D-pad press picks the nearest element in that direction, first among the siblings inside the
   innermost focus group. Nothing remembers the last chosen element unless the code says so (`focusRestorer()`, an enter rule
   on a `focusGroup()`, or the app's own memory such as `DetailFocus`, `LastFocus`, `ContentMemory`).
2. **Removed focused element = sidebar.** When the focused element leaves the composition, Compose clears the focus
   (`FocusTargetNode.onDetach`, "clears focus from the entire hierarchy") and then clears the owner's focus. Android gives the
   focus back to the Compose view, which takes the first element from the top left: the sidebar, whose enter rule picks the
   active icon. A later `requestFocus` moves it back. This is the "sidebar icon lights up for a moment" effect (fixed for the
   cinema view in T-225). If nothing asks for the focus afterwards, the cursor **stays** in the sidebar.
3. **Zoom changes the search.** A card zoomed with `graphicsLayer` *before* its `clickable` / `focusable` is searched with its
   zoomed rectangle. Then a taller neighbour in the same row counts as "below" (Down goes sideways), and a wider element under a
   left-aligned element counts as "to the right" (Right goes down). Same-size neighbours are safe.

## Findings

Priority: **A** = confirmed in code, user-visible; **B** = likely, needs a device check; **C** = minor or a risk only.

### A – confirmed in code

| # | Where | What happens | Cause (fact) | Fix idea |
|---|---|---|---|---|
| A1 | Search > people row (`SearchScreen.kt` `PersonCard`, line ~1092) | Down from a person with a one-line name jumps to the neighbour with a two-line name instead of leaving the row | Same as the cast bug fixed in T-225: zoom before `clickable`, name up to 2 lines | Same fix as `CastUi.PersonCard` (zoom after `clickable`) |
| A2 | Downloads tab, series opened ("Back" button above the episodes, `DownloadUi.kt:324`) | After "Back" the cursor is in the sidebar and stays there | `openKey = null` removes the focused button; no focus request on the way back (the effect at line 328 only runs while the episodes are open) | Remember the series key; focus its button after closing (first move, then close) |
| A3 | Downloads tab, button that opens the episodes of a series (`DownloadUi.kt:317`, `:328`) | The sidebar lights up for ~150 ms, then the first episode is focused | The series rows are replaced at once; the first episode is focused after `delay(150)` | Focus the first episode as soon as it is laid out (`focusSoon`) |
| A4 | Detail page, "Remove from “Recently watched”" (`DetailScreen.kt:670`) | The button disappears under the cursor; the cursor goes to the sidebar | The button is shown only while the title is in the history (`History.ids` is a state list) | Move the focus to "Play" (or the neighbour button) before removing |
| A5 | **Done (T-227, B-245).** Buttons that delete their own row: Downloads "Delete" (`DownloadUi.kt:368`), profile "Delete" (`SettingsHub.kt:1891`), the remove button of an MDBList list (`SettingsHub.kt:2061`), the delete button of the VPN settings (`VpnSettings.kt:110`) | After the second press (confirm) the row is gone and the cursor is in the sidebar | Same mechanism (removed focused element, no new target) | A shared helper: focus the next row (or the previous, or the page's Back arrow) before deleting |
| A6 (done, T-228) | Sidebar, Right back into the content on: settings pages (rows), "All Movies" grid / any title list, Downloads, Search results | The cursor goes to the element next to the sidebar icon (Search: to the search field), not to the element it came from | `Sidebar` sends Right to `ContentMemory.last`, which is set only by elements with `trackFocus()` (settings tiles, header, home cards, sports hub, archive); settings rows, title grids, downloads and search results do not track | `Modifier.focusRestorer()` on the content area of each screen with a sidebar (Home, Browse, Categories, Search, Downloads); keeps `ContentMemory` as a fallback |

### B – likely, check on a device

| # | Where | Expected problem | Cause | Fix idea |
|---|---|---|---|---|
| B1 | **Done in T-230 (B-248).** Settings: open a page from a tile, Back to the overview (`SettingsHub.kt:201-203`) | One frame with the focus in the sidebar (the bar may start to open, then closes) | The tiles (or the page) are replaced first, the `LaunchedEffect(page)` focuses afterwards | Park the focus on a stable element of the settings tab, or focus the new target in the same frame |
| B2 | **Done in T-230 (B-248).** Movies / Series > Categories: open or close a folder (`CategoriesScreen.kt:165`, `:188`) | Same flash, up to 6 frames | Rows replaced, then `repeat(6) { withFrameNanos {}; firstFocus.requestFocus() }` | As B1 |
| B3 | **Done in T-230 (B-248).** Choose content: close a folder (`ContentChoiceScreen.kt:175`); Add playlist: switch between step 1 and 2 (`AddPlaylistScreen.kt:179`, `delay(120)`); View live bar (`ViewLive.kt:236`, `delay(250)` then `moveFocus(Next)`) | Short wrong focus (no sidebar on these screens: the top-left element) | Content replaced, focus set after a fixed delay | `focusSoon` instead of a fixed delay; focus before removing where possible |
| B4 | **Done (T-227, B-245).** "Remove from favorites" in the favourites menu (`FavReorder.kt`), long OK on the last card of "Continue watching" (`HomeScreen.kt:1183`) | Removing the **last** card of a row leaves the cursor in the sidebar; other cards keep the slot (lists without keys) | Removed focused element | Focus the neighbour card first |
| B5 | Zoomed components where neighbours differ in size (36 components zoom before their focus node, e.g. `PillButton`, `ListButton`, `FocusButton`, `HeroButton`, `DetailPill`, `ChoiceChip`, `SettingsCard`, `GameCard`, `ChannelNowCard`) | Right on a short left-aligned button jumps to a wider button below it when nothing is to the right (stacked buttons on settings pages); Down jumps sideways in rows of mixed heights | Fact 3 | One shared zoom helper placed after the focus node; the look stays the same (only the default 10 % focus overlay of `clickable` is drawn at the real size) **Done in T-229 (B-247)**: `Modifier.focusZoom` draws the zoom without moving the layout (the overlay keeps its zoomed shape, the scroll room stays); 37 + `BoomerTile` changed; player buttons done in T-231 (B-251) |
| B6 | **Done in T-230 (B-249).** Detail page: "Cast" ↔ "Similar titles in your playlist" | Up/Down between the two rows lands on the card above/below, not on the last chosen card | No memory per row | `focusRestorer()` on both `LazyRow`s |
| B7 | **Done in T-230 (B-249).** Person page tabs ("Overview", "Filmography"), Sports Hub top tabs (`SportHub.kt:188`), filter pills above a title grid (`BrowseScreen`), header tabs (Up from the home content) | Up from the content lands on the nearest tab or pill, not on the chosen one | No enter rule | Same pattern as `SettingsTabBar` (`focusGroup()` + enter rule to the chosen tab) or `focusRestorer()` |
| B8 | Downloads tab, series opened: the Back key | Back probably leaves the Downloads tab instead of closing the episode list (no `BackHandler` in `DownloadUi.kt`); B-025 says "Back returns" | No handler for `openKey` | `BackHandler(enabled = openKey != null)` that closes and focuses the series (with A2) |

### C – minor or risk only

| # | Where | Note |
|---|---|---|
| C1 | **Checked in T-230 (B-250):** own channel lists now keyed by channel id; categories were already keyed; "Continue watching" and the home card rows left as they are (a keyed row follows its first visible title). 48 lazy lists without `key =` (e.g. `CategoriesScreen.kt:508`, `:579`, `HomeParts.kt:673`, `HomeScreen.kt:1169`, Player lists) | When an item moves or is removed, the cursor stays on the slot and shows another item. Harmless for static lists; matters where items move (favourite categories, own channel lists) |
| C2 | **Done in T-230 (B-250):** `focusSoon` in every listed dialog. 15 dialogs and screens focus their first element after a fixed delay of 50 to 300 ms (`UpdatePrompt`, `WhatsNew`, `LoadingOverlay`, `TrailerDialog`, `EpgPicker`, …) | A key pressed in that time does nothing or lands elsewhere. `focusSoon` (T-069d) already solves this elsewhere |
| C3 | **Left as is in T-230** (works; no simple improvement without touching the Live TV channel focus logic). `LiveTab.enterChannels` / `backToCategory` retry with 30 ms steps | Works; a fast second key press during the retry can go elsewhere |

## Automatic checks

- `.claude/scripts/focus-check.py` (T-225): dead enter/exit rules. 0 findings.
- Could be added to the same script (read only, no device): a list of components that zoom before their focus node (B5, **added in T-229**), and
  buttons whose own condition hides them after the click (A4, A5) – the second needs judgement, so it would only list
  candidates.
- Real D-pad tests (key presses on a running screen) need Compose UI test dependencies and an emulator in CI: approval needed
  (CLAUDE.md section 6).

## Suggested order (step 2, needs the maintainer's approval)

1. A1, A2, A3, A4, B8 (small, local, same pattern as T-225). **Done in T-226 (B-244).**
2. A5 + B4 with one shared helper "move the focus before removing". **Done in T-227 (B-245).**
3. A6 (`focusRestorer` on the content area of the five screens with a sidebar) – changes how Right from the sidebar behaves everywhere. **Done in T-228 (B-246)**, not with `focusRestorer` but with an exit-only level per list (`returnLevel()`); reasons in `docs/tasks/T-228-sidebar-return.md`.
4. B5 (shared zoom helper, 36 components) – touches every focus look; no visual change intended. **Done in T-229 (B-247); player buttons done in T-231 (B-251).**
5. B1 to B3, B6, B7, then C items. **Done in T-230** (`docs/tasks/T-230-focus-swaps-memory.md`).
