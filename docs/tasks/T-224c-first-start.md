# T-224c - First start on touch (audit A1-A3, S1-S6)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` sections 2 and 5).
Depends on: T-224a (PR #319; helpers `touchMin`, `touchHeight`, `tapOrHold`, `isTouch`). Branch `claude/t-224c-first-start`, built on `claude/t-224a-touch-foundation`.

## Goal

Add playlist, cancelling a load and choosing content work completely by touch on phone and tablet (landscape), nothing is cut off. TV and Fire TV unchanged.

## Affected files

- `AddPlaylistScreen.kt`: no extra density on touch (A1, via `FirstStartTouchLogic.addPlaylistDensity`); the three button rows of the touch branch are `FlowRow` instead of `horizontalScroll` (A3). A2 follows from T-224a (`FocusButton`).
- `LoadingOverlay.kt`: loading column scrolls on touch (S2); visible "Cancel" (`PlaylistStore.cancel()`) (S1); language step: "Cancel" (intro) and "Back" (selection) buttons, intro scrolls.
- `ContentChoiceScreen.kt`: "Cancel" on the language step; "Back" / "Cancel" on the category step ("Back" closes an open folder) (S3); header is the first full-width grid item on touch (S4); wrapping button rows (`ChoiceButtonRow`); search field and tiles `touchHeight` (S6); long press on a folder tile (`tapOrHold`, S5).
- `FirstStartTouchLogic.kt` (new, pure): the touch decisions. Test `FirstStartTouchLogicTest`.
- Docs: `BEHAVIOUR-REGISTER.md` B-229 (pointers in B-099 and B-100), `TESTING.md` T53, `CHANGELOG.md`, audit statuses, `WORK_STATE.md`.

## Acceptance criteria

1. Touch: Add playlist fields and buttons are design size and at least 48 real dp; no button row scrolls sideways.
2. Touch: a load and the language step can be cancelled with a visible button; the loading column scrolls.
3. Touch: Choose content has Back / Cancel buttons; the header scrolls with the grid; a folder can be selected or dropped by long press.
4. TV: no visible or key change.

## Risks

- Header inside a lazy grid item: the search `Field` leaves composition when scrolled out (text is held outside, so it is kept; keyboard focus may close) - device check.
- Touch no longer shrinks Add playlist: on a narrow phone the column is longer (it scrolls).
- Not compiled (no Gradle here).

## Documentation

No new UI text: "Cancel" and "Back" are existing texts. The folder help text still mentions the OK key on touch (S5, minor, open).

## Test results

`FirstStartTouchLogicTest` 4/4 (kotlinc 2.0.21). `behaviour-check.sh` 543 markers, 0 missing. `ui-check.sh` 0 over baseline. `protected-check.sh` no change. `english-check.sh`: only German UI keys (translation keys) and one register marker. Not run: Gradle, device.

## Status

Implemented; waiting for the maintainer's device check (D3) and for PR #319 to be merged first.
