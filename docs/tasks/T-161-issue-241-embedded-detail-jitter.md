# T-161: Series detail inside the category list jitters (issue #241)

**Status:** implemented with option A (maintainer approved). Not compiled, not device tested.
**Issue:** #241, "Series detail inside the category list jumps while moving the cursor (back after 1.5.6)".
**Behaviour entry:** B-139 (`docs/BEHAVIOUR-REGISTER.md`), status not device tested. No new ID is needed when the fix is decided.

## Goal

In Categories > Series, a series with several seasons opened inside the category list (embedded detail) must not move the picture while the cursor moves through the header, the season list and the episodes.

## Checked on origin/dev (6ca454d)

- B-139 is in `dev` and in tag `v1.5.6`: `if (heroFocused && !embedded)` (`DetailScreen.kt:156`) and `if (it.hasFocus && !embedded)` (`DetailScreen.kt:718`). Those two own scrolls are gone for the embedded case, but the issue is still reported. So the issue is **not** fixed on `dev`.
- Probable cause (read in the code, **unverified on a Fire TV**): every focus step is scrolled with `SmoothSpec` (`MainActivity.kt:176-184`). The T-074 rule `FocusCenterLogic.scrollDistance` keeps the focused item in the middle of the scroll container. `FocusScrollMode.off` (which switches to `stockDistance`, no centring) is set only for full detail pages (`DetailScreen.kt:96-98`, `if (!embedded)`). In the embedded case the flag stays off, so the centring rule runs on the enclosing list (the category list, `BrowseScreen.kt:839`) for every focus step. That moves the picture on each step, which is the reported symptom.
- The B-139 fix removed only the detail page's own scrolls. It did not touch this centring rule, so the jitter can come back as seen.
- The 1.5.6 rework (B-135) is a second suspect but not needed to explain the symptom. It is not verified.

## Affected files (for the options below)

- `app/src/main/java/com/ipvio/stream/DetailScreen.kt`: `DisposableEffect(embedded)` at lines 96-98; the two B-139 checks.
- `app/src/main/java/com/ipvio/stream/MainActivity.kt`: `FocusScrollMode` (lines 168-173) and `SmoothSpec` (lines 176-184). Shared by all screens.
- `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`: the embedded detail (line 839) and the list above it.
- `app/src/main/java/com/ipvio/stream/FocusCenterLogic.kt`: no change expected; its pure functions can be tested on the JVM.

## Options

**A (recommended): stock distance while an embedded detail is open.** Set `FocusScrollMode.off` for the embedded case as well, so the enclosing list moves only as far as needed. Change: `DetailScreen.kt` about 2 lines in the `DisposableEffect`. Small, same mechanism the full detail pages already use. Risk: while the detail is open, the rows of the category list above also stop being centred. This is a visible change for the list and needs the device check below.

**B: a local scroll spec on the category list.** Give the list in `BrowseScreen.kt` its own `BringIntoViewSpec` that uses the stock distance only while an embedded detail is open. Keeps the global flag unchanged. Larger change (new code in a shared screen), more risk, not preferred unless A changes the list in a way the maintainer does not want.

**C: do nothing more, test first.** Confirm the cause on the device with a temporary log of the scroll distance (not in the release). No code change until the result is known. Cheapest, but the issue stays open.

## Acceptance criteria

- Series with several seasons, opened from Categories > Series: no jumping through header, season list and episodes on Fire TV.
- Series tab (not embedded): unchanged.
- Movie and series detail pages opened from the category list: unchanged.
- The category list still scrolls to the next row at the edge of the screen (no stuck focus).

## Risks

- The global `FocusScrollMode` is process-wide: the flag must be reset when the embedded detail closes, also on back and on a crash path (the `DisposableEffect` onDispose handles the normal path).
- Option A changes focus scrolling in the category list while a detail is open (visible to existing users).
- Protected areas (CLAUDE.md section 5): none of the files above is a player or IPTV core file, but the change is visible to existing users, so it is in section 6.

## Questions for the maintainer

1. Should the category list keep centring the focused row while an embedded detail is open (B), or is the stock scroll there acceptable (A)?
2. Can you confirm on a Fire TV that the jitter is the list moving (not the detail page)? A quick check: move the cursor in the embedded detail and see whether the category list's top row changes position.
3. Approval to implement option A (or B) as a small change under T-161, with a JVM test only if logic is added (the pure logic already exists in `FocusCenterLogic`).

## Test steps for the maintainer (for the current build, before any change)

1. Categories > Series > open a series with several seasons (embedded detail).
2. Move Up and Down through the header, the season list and the episodes. Note whether the list above jumps.
3. Series tab > open the same series: no jump expected (this is the full page).

## Documentation needed after a decision

- `docs/BEHAVIOUR-REGISTER.md`: update B-139 (marker, test result); CHANGELOG line under Unreleased.

## Implementation

- Option A: `DetailScreen.kt` sets `FocusScrollMode.off = true` for the embedded detail too (was: full pages only). Reset in `onDispose` as before.
- No new logic, so no JVM test. Covered by the device steps in B-139.
- CHANGELOG line under Unreleased; B-139 updated (marker, test steps, status).

## Test results

- Checks run: read of the diff; `grep` for `FocusScrollMode.off` (only `DetailScreen.kt` sets it, `MainActivity.kt` reads it).
- Not run: Gradle, JVM tests, device tests (no Android SDK or device here).
