# T-496 – Cinema view: series with the new series page

Feedback round 3, H7. Status: **built, checked in pictures, not device tested**.

## Goal

In the cinema view a series still showed the old one-column page. It shows and behaves like the two-column series page now.

## Cause

`BrowseScreen` opens `DetailScreen(embedded = true)`, and `DetailTouchLogic.twoColumn` returned false for `embedded`.

## Affected files

- `DetailTouchLogic.kt`: `wideSeries` (look of the left column, also in the closed strip); `twoColumn` no longer depends on `embedded`.
- `DetailScreen.kt`: same building blocks for the cinema view, fitted to the height under the filter row (`viewHeight`); closed strip without episode list; arrows stay on the page.
- `BrowseScreen.kt`: passes the height; Right from the menu returns to the element of the open series page.
- `DetailTouchLogicTest.kt`.

## Fixed on the way (found in the pictures, cinema view)

- Down pressed at once after paging: the page opened, but the cursor stayed on the covered title.
- Right at the end of the button row left the page.
- The field of "Jump to episode" did not get the cursor.
- "Try again" (episodes could not be loaded) could not be reached (read in the code, not drawn).

## Acceptance criteria

Behaviour register B-700; B-139 and B-473 updated.

## Risks

- Focus behaviour is only checked on Robolectric.
- The cinema view is lower than the screen, so fewer episodes are visible at once than on the full page; at the largest display size the page scrolls.

## Documentation

`CHANGELOG.md`, register, `DESIGN.md` (component table), `FEEDBACK-3.md`.

## Test results

- After merging `origin/redesign`: `testDebugUnitTest` (3673 tests, 0 failures, 2 skipped) and `assembleDebug` passed.
- `behaviour-check` 0 missing markers, `ui-check`, `focus-check`, `untranslated-check`: no findings. `protected-check` against `origin/dev`: the only lines are two manifest additions of another task.
- Pictures (Roborazzi): closed, open, buttons, season, episode, jump, watched dialog, trailer menu, menu and back, person return, long title, 12 seasons, largest display size, weak device, movie for comparison.
- Not drawn: running trailer, download of real files, lazy series loading, phone.
- `impeccable` critique/audit: not run; only existing components are reused.

## Device test steps

See B-700.
