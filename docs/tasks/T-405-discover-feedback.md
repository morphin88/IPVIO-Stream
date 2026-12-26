# T-405: Discover after the first device test (feedback F9)

Status: implemented, checks run here, **not device tested**.

## Goal

From the first device test (`docs/redesign/FEEDBACK-1.md`, task F9, approved by the maintainer): smaller keys of its own
for profile and settings, a row without the title shown large and with readable marks, a "Trailer" button that stays, a
cursor that stays, a trailer that shows a picture.

## Causes

- **Cursor on "Play" after "More like this":** every finished request raised `focusTick`, which focuses "Play".
- **Trailer button vanishing:** it only existed once the TMDB details of the new title had arrived.
- **Huge keys:** `SmallPill` has a 48 dp minimum height, twice the header keys on TV.
- **Phone:** the results column never scrolled; the wrapped buttons and the poster row overlapped.

## Changes

- `DiscoverViewLogic.kt` (new, `DiscoverViewLogicTest`), `DictT405.kt` (new, 4 texts).
- `DiscoverScreen.kt`: header keys (`HeaderKey`), first card = shown title, row = the rest, "Info" button, trailer state per
  title with lookahead, cursor rules, scrolling on touch.
- `DiscoverFlowLogic.kt`: hero height 256, poster width 176. `Components.kt`: `PosterCard(smallKind)`.
- `docs/redesign/tools/DiscoverShotTest.kt.txt`: pictures of the results with invented titles.

## Decisions

- Focusing a poster no longer changes the large title (the shown title may not be in the row). OK swaps them; because OK
  used to open the detail page, the button "More info" does that now.
- With nothing left to widen, the "Nothing found" page offers "Change choice", so the cursor does not drop into the menu.
- There is no "Watched" button in Discover; none was added.
- Trailer lookahead: at most the five cards and the next replacement, one after the other. The shown title can be asked
  twice (page and lookahead at the same time).

## Test results

See the commit; unit tests, debug build and the check scripts were run after the last merge. Pictures (TV rest and focus,
after "Next", "Not interested", "More like this", long title, one title, weak device, welcome screen, trailer view with a
plain colour as video, phone landscape with scrolling) were looked at. **Not run:** real video and sound, remote, touch
on a device. Impeccable: own audit of the diff; the detector was not run.

## Device test steps

B-500 to B-503 in `docs/BEHAVIOUR-REGISTER.md`.
