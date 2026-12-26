# T-500: Where is the cursor among the round keys of the player (feedback round 3, H11)

Status: built, checked in pictures, **not device tested**. Follow-up to T-491; the change to the player was ordered by the maintainer.

## Goal

Play / Pause was filled in the accent colour while the white cursor stood on another key. It must be clear at once where the cursor is.

## Affected files

- `PlayerControls.kt` (`PDiscButton`, look only)
- `KeyGroupLogic.kt` (`playerStepsBack`)
- `PlayerScreen.kt`: the bottom bar is one `KeyGroup`; the recording key is marked as switched on while it records
- `KeyGroupLogicTest.kt`, register B-740, CHANGELOG, DESIGN.md

## Acceptance criteria

- Only the key with the cursor is filled, with a ring (gap) and the small scale-up. "Outline only" keeps its look: the thick ring, Play / Pause with its accent fill when it has the cursor.
- Play / Pause without the cursor: dark, accent icon and edge, still the larger middle key; also with the cursor on the timeline.
- Switched-on keys (recording, extra picture) stay recognisable and differ from the cursor.
- Place and size of keys, playback, remote keys, focus paths, hint plate (B-690) and touch without a cursor are unchanged.

## Risks

- `PlayerScreen.kt` is protected: only the group around the bar and the look of the recording key were changed.
- A very dark own accent colour: the accent icon on the dark key is weaker than the built-in ones (same rule as T-491).

## Test results

See the report of the session; JVM `KeyGroupLogicTest` covers the rule.

- `testDebugUnitTest`: 3680 tests after merging `origin/redesign` (with T-490), 0 failures, 2 skipped; `assembleDebug` passed. behaviour-check: 0 missing; ui-check, focus-check, untranslated-check, protected-check without findings.
- Pictures (Roborazzi, throwaway test): film with the cursor on Pause, on a side key and on the timeline; live with the cursor on the recording key, idle and recording; the three focus looks; yellow and dark blue accent; white and black picture; weak device; phone in landscape.

## Device test steps

1. A movie: open the bar. Pause is filled and has the ring. Move to "next episode": Pause turns dark with an accent edge. Up to the timeline: no key is filled.
2. Live TV with time shift: record, move away from the recording key and back.
3. Repeat 1 with Settings > Design and color > Focus "Accent colour" and "Outline only".
4. Phone: Play / Pause stays filled.
