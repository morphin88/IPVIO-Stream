# T-285g – Start-up focus: sidebar closed until the first key

## Goal

At a cold start the focus landed in the sidebar before anything on the content side could take it; the sidebar opened wide
over the big picture and closed again when the start-up step moved the focus to "Watch now", with no key pressed. The step
could also move the focus within the first 3 s after the viewer had pressed keys. Plan step 3 of the start flow; approved by
the maintainer ("yes do step 3"). Reviewed by two agents (correctness, viewer flow) before implementation.

## Changes

- `StartKeysLogic.kt` (new, pure): D-pad, OK/Enter, Back (and game pad A) count as the first key; volume, media and colour
  keys do not.
- `Nav.kt`: `StartKeys` (Compose state `pressed`, `onKey`, `reset`).
- `MainActivity.kt`: `dispatchKeyEvent` calls `StartKeys.onKey`; the start-up profile picker resets it when a profile is picked.
- `Sidebar.kt`: opens (and darkens the content) only when focused **and** a start key was pressed; "always show labels" is
  unchanged. A closed entry has a content description for screen readers.
- `HomeScreen.kt`:
  - start-up focus effect keyed on the big picture as drawn (`heroItems`, read through `rememberUpdatedState`), first try
    after the next frame, stops for good at the first start key (`heroDone`), not on touch; the 3 s / `inSidebar` rule is gone;
  - T-285f follow-up: the rows built from the home snapshot wait at most `HomeSnapshotLogic.INDEX_WAIT_MS` (0.3 s) for the
    stored cover index.
- `HomeSnapshotLogic.kt`: `INDEX_WAIT_MS`.
- Tests: `StartKeysLogicTest` (2), `HomeSnapshotLogicTest` (+1).

## Review outcome

Both agents agreed with the plan. Taken: a process-wide key flag set in the activity (not a sidebar-local flag: the
sidebar's own key handler does not see the Left key that moves the focus into it), only D-pad/OK/Back keys, reset after the
start-up picker, gate the dark shade too, `rememberUpdatedState` for the effect, `heroDone` on the first key, no automatic
focus on touch, content description, first try after a frame. Not taken: a focus target on tab 0 when there is no big
picture (an existing gap, unchanged; open item), parking the focus on a skeleton placeholder (rejected by both).

## Found while testing (T-285f race)

On the TV the cached rows were built 30–60 ms before the stored cover index was ready in about half of the starts; then
the early big picture was empty and the first frame of the rows kept the screen busy for about 0.7 s, so the picture came
at about 1.8 s. Fixed with the 0.3 s wait above.

## Not changed

Playlist sources, player, EPG, preference names and keys, files and formats, backup, phone-remote routes, UI strings.

## Acceptance criteria

1. Cold start without a key: the sidebar never opens; the focus ends on "Watch now".
2. A key within the first second: the sidebar opens and the focus is not moved afterwards.
3. The big picture is drawn with the cached rows in every start.
4. No crash.

## Risks

- A remote that sends an unusual key code for OK would not count until an arrow key is pressed (the bar then opens one key later).
- Without a big picture (no TMDB key) the focus stays on the closed bar's Home entry (visible, white); before, the bar was open.
- The cached rows can come up to 0.3 s later on a device with a slow cover index.

## Documentation

CHANGELOG (T-285g), BEHAVIOUR-REGISTER B-293 (and the calm-key marker of an older entry), TESTING T118.

## Test results

- Gradle `testDebugUnitTest assembleDebug`: 1827 tests, 0 failures, 0 errors; build OK (13 Dec 2026). behaviour-check 783 markers, 0 missing; ui-check and protected-check clean.
- Smart TV Pro (192.168.68.125, Main profile, TMDB on), temporary log build:
  - before the cover wait: 5 starts, the early big picture drawn in 1 of 5 (the rows came 30–60 ms before the index);
  - with it: 8 starts, drawn in 8 of 8 at 1.22–1.34 s (one slow start at 1.63 s); focus on "Watch now" at 2.0–2.4 s,
    without a key in between;
  - screenshot burst without a key: skeleton with the closed bar, rows and picture with the closed bar, then "Watch now"
    focused; the bar never opened (before: it opened over the picture);
  - screenshot burst with Up at 1 s: the bar opened and kept the focus for the whole burst.
- Not tested: "always show labels", start-up profile picker, back from the player, no TMDB key, touch, Fire TV.

## Status

Done, not committed.
