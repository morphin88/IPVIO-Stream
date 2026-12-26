# T-638: lighter info panel in Live TV

## Goal

Maintainer, 25 Dec 2026, after a test build on a Fire TV stick: stepping through the channel list feels laggy, holding Down is
smooth because less is loaded. Change the panel on the right: no cross-fade; the list of coming shows appears a little later
than the rest, without a jump and never with the old channel's shows. Release 1.6. Follows T-635.

## Change

- `LiveNow.kt`: `Crossfade` removed. The programme state is separate per channel (`key(c.id)`), which the cross-fade did
  implicitly before; without it the old shows would stand under the new name for one frame. The list is composed only
  `UpcomingLogic.LIST_DELAY_MS` after the channel reached the panel.
- `UpcomingLogic.kt`: `LIST_DELAY_MS = 300`.
- `LiveTab.kt`: unchanged.

Delays: panel 200 ms rest (unchanged), list another 300 ms, so about 0.5 s after the last key press.

The layout cannot jump: the list takes the space left below the panel, nothing stands below it (the "no programme" text
only appears when there is no list).

## Work per step (read from the code, not profiled)

- Guide look-up: off the main thread (`Epg.now`, `Dispatchers.Default`); the waiting coroutine is cancelled when the panel
  changes channel. Cached answers are read with `Epg.peek`, a map look-up.
- Before, each step composed two panels for 400 ms (old and new), each with its own list and text measuring. Now one panel,
  whose nodes are reused, and the list only after a rest.
- Not changed: a portal request that has already started (`EpgNet.fetch`) runs to its end after the cursor moved on, because
  it is shared with other callers (T-515). Its answer is then not cached by the cancelled panel look-up.

## Affected files

`LiveNow.kt`, `UpcomingLogic.kt`, `UpcomingLogicTest.kt`, `docs/DESIGN.md` (4.6), `docs/BEHAVIOUR-REGISTER.md` (B-963, B-580,
B-848, B-960), `docs/TESTING.md` (T513), `CHANGELOG.md`. No website page is affected.

## Acceptance criteria

- [x] No cross-fade
- [x] Coming shows 300 ms after the panel
- [x] No layout jump, no shows of the channel before (by construction, not seen on a screen)
- [ ] Device check on the stick (B-963)

## Risks

The list is now visibly a second step. A gain in smoothness is expected but not measured.

## Test results

Cloud container, 25 Dec 2026:

- `testDebugUnitTest assembleDebug`: build successful, 4,738 tests, 0 failed, 3 skipped.
- `behaviour-check.sh` (2,302 markers, 0 missing), `ui-check.sh` (nothing over baseline), `focus-check.py` and
  `untranslated-check.py` (0 findings).
- The unit test covers the delay value only; the panel itself is Compose code.
- Not run: anything on a device or emulator, no screenshots.

## Status

Done in code, not device tested.
