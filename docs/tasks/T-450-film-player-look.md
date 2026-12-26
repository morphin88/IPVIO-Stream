# T-450: Movie and series player look and one menu level (feedback F12)

Status: implemented, checks run here, **not device tested**.

## Goal

`docs/redesign/FEEDBACK-1.md`, task F12, with the notes in `docs/redesign/PARALLEL.md`.

## Changes

- `PlayerScreen.kt`, film bar: the round black keys of T-420 (`PDiscButton`) in one centred row, the transport keys first, the
  other keys after a wider gap. On touch the row scrolls sideways when it does not fit (narrow phones).
- `PlayerControls.kt`: `PRoundButton` merged into `PDiscButton`, the only player button now (the square look had no user left).
- `PlayerMenuLogic.film`: the menu "Settings" of films, series and archive on one level. `top`, `more`, the entry "More
  settings", `Panel.MORE` and the unused dictionary row in `DictT393.kt` are gone.
- Loading in the player: nothing to change, it already is only the turning circle (T-397); checked in the pictures.
- Seeking, "Skip intro", next episode, the extra picture, all keys and playback are unchanged.

## Decisions (no maintainer question, recommended option taken)

- "Centred" = the whole row is centred, so Play / Pause sits a little left of the screen centre.
- Play / Pause stays the accent key (the rule for the main button).
- Order of the menu: the former first level, then the former "More settings".

## Test results

- `testDebugUnitTest` (3312 tests, 0 failures, 2 skipped), `assembleDebug`, `behaviour-check` (0 missing), `ui-check`,
  `focus-check`, `untranslated-check`: passed.
- `protected-check` against the merge base with `origin/dev` (d7834887): no change. Against the tip of `dev` it reports
  `ipvio_smartcat`, which `dev` added after the redesign branched; merge `dev` before the final check.
- Pictures (`PlayerShotTest.kt.txt` and a throwaway class): film and series bar over white and black, keys at both ends,
  menu (top, scrolled, last row, sub page and back), archive row, three focus looks, mirrored layout, weak device, phone at
  850x392 and 640x360.
- Impeccable: `audit` of the changed parts, one finding (row too wide on a 640 dp phone), fixed. No separate `critique` before
  the change: the feedback names what was wrong.
- **Not run:** real playback, remote, touch, scrolling the row with a finger.
- Seen, not changed: in the mirrored layout the transport keys run from right to left (as before); on a 360 dp high phone the
  messages reach the timeline (as before).

## Device test steps

B-550 and B-551 in `docs/BEHAVIOUR-REGISTER.md`.
