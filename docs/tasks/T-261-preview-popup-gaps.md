# T-261: Gaps of the long OK preview popup (T-260)

- **Status:** item 1 (focus after Back) implemented on branch claude/t-261-preview-popup-gaps, not device tested. Items 2 and 3 are not needed (maintainer decision) and are not started.
- **Depends on:** T-260 (merged into dev, PR #371). Register B-268.

## Goal

Close the three known gaps of the preview popup in the Movies and Series category grid:

1. **Focus after closing:** Back closes the popup, but focus does not return to the same card. Expected: focus goes back to the card that was opened (same index), so the remote can continue from there.
2. **Download in the popup:** the detail page has a download button for a movie or episode (`VodDownloadButton`, `DownloadStore`). The popup does not show it yet.
3. **Remove from "Recently watched" in the popup:** the detail page offers "Aus „Zuletzt geschaut“ entfernen" when a resume point exists. The popup does not show it yet.

## Facts from the code (origin/dev)

- `CategoriesScreen.kt`, function `ListMode`: the grid is a `LazyVerticalGrid` with `RowPosterCard` per item. The popup is `TitlePreview(...)`, opened with `previewIdx` (index into `prev`). Closing sets `previewIdx = null`.
- The grid already has `restoreReq` (for the remembered index `restoreIdx`) and `firstPreview` (index 0). A card can carry only one focus requester, so a third one for the popup return needs a different approach.
- `TitlePreview.kt`: Play, Trailer, Favourite, My list, Watched (movies), Extern (movies), Details, Back.
- Download: `DetailScreen.kt` uses `VodDownloadButton(item, url, bh)` for movies and `startEpisodeDownload(ctx, item, ep, url)` for episodes. Both are in `DetailScreen.kt` (check visibility before reuse).
- "Remove from Recently watched": `DetailScreen.kt` (line about `"Aus „Zuletzt geschaut“ entfernen"`), `dropResume(...)` and `WatchStore`.

## Implemented (item 1)

- `CategoriesScreen.kt`, `ListMode`: `returnIdx` remembers the card whose popup was opened; that card carries a `popupReturn` focus requester. Back sets `returnNow`, and a `LaunchedEffect` requests focus on it after the popup is removed.
- No change to `restoreReq` or `firstPreview`. Register B-268 (markers updated), CHANGELOG line.

## Options (for the plan)

- **Focus:** (a) keep a `FocusRequester` per grid index in a `remember` list and attach it to the card at `previewIdx` when the popup closes; (b) request focus on the card by `restoreIdx` after the popup is removed. Option (a) is cleaner but must not clash with the existing `restoreReq` / `firstPreview`. Recommended: (a), with the existing requesters merged into one per index.
- **Download and remove:** move the logic out of `DetailScreen.kt` into a shared helper, or call the same functions. Recommended: call the existing functions and do not change the detail page.

## Acceptance criteria

- Back closes the popup and focus is on the same card (device test).
- Download in the popup starts the same download as on the detail page (device test).
- "Remove from Recently watched" removes the title from the row, same as on the detail page (device test).
- Pure logic, if any, has a JVM test (`*Logic.kt` without Android imports).
- Behaviour register: new or changed entry, markers checked with `.claude/scripts/behaviour-check.sh`.

## Risks

- Focus: an extra requester on the grid can break the existing D-pad restore (`restoreIdx`, `firstPreview`).
- Download: starts network and storage work, must not run twice when pressed twice.
- Not device tested here. Build and device check by the maintainer.

## Test steps (after implementation)

1. Movies > Categories > a category: move to the 4th card, long OK, Back. Focus is on the 4th card.
2. Same for a series card.
3. A movie in the popup: Download starts; the file appears in the download list.
4. A title with a resume point: "Aus „Zuletzt geschaut“ entfernen" in the popup removes it from the Recently watched row.
