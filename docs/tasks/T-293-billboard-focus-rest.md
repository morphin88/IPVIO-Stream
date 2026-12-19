# T-293 – Billboard GPU load, stage 1: focus rest (300 ms)

Depends on T-292 (switch bit 1). Next: T-294.

## Goal

The billboard (picture and info) changes to a new title only after the focus rested `SETTLE_MS = 300` ms on one card, as a tested pure rule, switchable with bit 1 of the measurement mask. Approved visible change 1 of the maintainer's order.

## Finding (differs from the order)

The code already had a rest: `HomeScreen.kt` (`LaunchedEffect(Unit)` with `snapshotFlow { Billboard.focused }.collectLatest { f -> if (bbItemState.value != null) delay(280); bbItemState.value = f }`, T-069d). `bbItemState` is the "shown" value the order asks for. A held key therefore did not decode, upload or cross-fade per step before this task either. The step brings the rule into `BillboardSettleLogic` (300 ms instead of 280, no write when the shown title is already the focused one, switch bit), with tests. **It is not the big lever for the janky frames**: the cost is the static overdraw per frame, which T-294 to T-296 address. The maintainer's measurement with mask 1 will show how much this step changes.

## Changes

- `BillboardSettleLogic.kt` (new, pure): `SETTLE_MS`, `waitMs`, `fadeMs`.
- `HomeScreen.kt`: the collector uses `BillboardSettleLogic.waitMs`; trace section `bb.switch`.
- `BillboardSettleLogicTest.kt` (new, 8 tests): single step, fast sequence, held key, return within 300 ms, first title, rest off, 300 ms, motion off.
- Not added: `Billboard.shown`. The local `bbItemState` is the shown value and already is the only thing `BillboardLayer` hands to `BillboardBackdrop` and `BillboardInfo`; a second copy in the object would be two sources of truth.

## Readers of the focused title (`Billboard.focused`) and what they need

| Place | Reads | Needs |
|---|---|---|
| `HomeScreen` collector (`bbItemState`) | `Billboard.focused` | focused (source of the shown value) |
| `bbOnState` (`Billboard.active`) | `focused != null`, `cardFocus`, `focusCo` | focused (the billboard is "on" as soon as a card has the focus; unchanged) |
| calm rule (`calmWanted ... && focused?.kind != LIVE`) and Back handling | `Billboard.focused` | focused (trailer / calm / `trailerStopped`, as the order says) |
| edge of the faded rows (`Billboard.focused != null && co != null`) | `Billboard.focused` | focused |
| `Billboard.mark` | writes `focused`, resets `trailerStopped` | unchanged |
| `BillboardLayer` → `BillboardBackdrop`, `BillboardInfo`, `snapPlay` ("Watch now" in calm mode) | `bbItemState` | shown |
| trailer and live preview | inside `BillboardBackdrop`, so on the shown title | start after the shown title changed, so 2 s after the rest of this task (unchanged order: rest, then 2 s) |
| `HeldKeyLogic` | key events, not the title | unchanged |

## Not changed

Trailer delay (`TrailerLogic.PREVIEW_DELAY_MS`), live preview delay, calm mode, `Billboard.focused`, any prefs key.

## Acceptance criteria

1. Picture and info change together after 300 ms of rest; not while a key is held or keys come faster.
2. Back to the shown title within 300 ms: no change, no cross-fade.
3. `--ei bb_mask 1`: every step is followed at once (old measurement case).
4. `BillboardSettleLogicTest` passes; behaviour-check passes; register B-302.

## Risks

Visible: 20 ms longer rest than before (280 → 300), approved. Item identity is by `Item.id`.

## Documentation

CHANGELOG, register B-302, `docs/TESTING.md` T129.

## Test results

- `BillboardSettleLogicTest` 8/8 run here with kotlinc 2.0.21 and JUnit 4.13.2 (not Gradle).
- Not run: Gradle, device (register B-302 steps).

## Status

done in code (stage 1); CI and device test open.
