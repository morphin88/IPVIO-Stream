# T-634 Own channel list: the three buttons as one set

Reported by the maintainer on 25 December 2026 from a Fire TV, for release 1.6.

## Goal
"Add channels", "Rename" and the delete button above an own channel list look like one set, are sized like other buttons of the app, and the
third one says what it does.

## Cause
The list name and the three buttons shared one row in a narrow column. The row gave the first two buttons their full width, the list name got
none (it was invisible) and "Delete list" the few dp left: only its "×" icon in a squeezed key.

## Change
- `LiveTab.kt`: TV and touch use one layout: name on its own line, the buttons below in a `FlowRow` inside a `KeyGroup`, as `SmallPill`.
  "Delete list" keeps label, icon and its question, and is red.
- `Components.kt`: `SmallPill` has `danger`, as `PillButton` has.
- No new text. No change to stored data.

## Acceptance criteria
B-959.

## Risks
- With channels in the list, the header is one line higher, so about one channel row less fits on the TV.
- On an upright phone the column is narrow: the three buttons stand below each other and "Add channels" can be shortened with "…" in long
  languages (seen in German). Before, the row scrolled sideways.
- Existing, not changed here: Up on the first channel jumps to the last one, so the cursor does not go from the channels up to these buttons.

## Documentation
CHANGELOG, B-959, B-224 (point 4), TESTING T509, DESIGN.md section 7. No website page affected.

## Test results (25 December 2026)
- `testDebugUnitTest assembleDebug`: 4,737 tests, 0 failed, 3 skipped; debug build ok (throwaway copy with a Maven Central mirror).
- behaviour (2,298 markers), protected, ui, focus and untranslated checks: no finding. english-check lists only the German dictionary keys of the three buttons.
- Pictures of the real app under Robolectric (not a device): TV with empty and filled list, German, English and Arabic; phone sideways and upright; tablet.
  Remote keys on TV: all three buttons reachable, delete question with the cursor on "Cancel", back on the button afterwards.
- Not run: lint, emulator, device. No unit test (layout only).

## Status
Done in code on branch `claude/t634-channel-list-buttons`. Not tested on a device.
