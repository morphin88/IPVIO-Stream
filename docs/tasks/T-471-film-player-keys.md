# T-471: Film player keys centred, at the right and smaller (feedback 2, G2)

Status: implemented, checks run here, **not device tested**.

## Goal

`docs/redesign/FEEDBACK-2.md`, task G2: transport keys exactly in the middle, the other keys at the right, keys 30 to 40 % smaller.
Films, series and archived programmes only.

## Affected files

`PlayerScreen.kt` (film bar), `PlayerControls.kt` (`PDiscButton` with `compact`, new `PFilmKeys`), `PlayerMenuLogic.kt`
(`sideFits`, `contentScale`), `PlayerTheme.kt` (sizes), `PlayerFilmKeysTest.kt`.

## Changes

- Keys 34 dp (before 52), Play / Pause 42 dp (before 64), icons scaled with them. The Live TV bar uses the same button with
  its former default and is unchanged.
- `PFilmKeys`: the transport group is centred on the width, the other group ends at the right margin (mirrored in
  right-to-left). Where it does not fit beside the middle group, it takes a second line at the right.
- Lower bar: dimming above it 36 dp (56), gap under the times 8 dp (14), bottom margin on TV 24 dp (32); the skip button
  follows.
- Touch: target at least 48 real dp; the drawn key is about 31 real dp. No sideways scrolling any more.
- Down from the timeline returns to the key the focus came from (before: always Play / Pause).
- Playback, seeking and menus are unchanged.

## Risks

Keys may be small for some viewers; the sizes are two values in `PlayerTheme.kt`.

## Test results

- `testDebugUnitTest` (3366 tests, 0 failures, 2 skipped), `assembleDebug`: passed (run in a copy with a Maven mirror).
- `behaviour-check` (0 missing), `ui-check`, `focus-check`, `untranslated-check`: passed.
- `protected-check`: no change by this task.
- Pictures: film and series over white and black, archive (six keys at the sides and in the middle), focus on the rightmost
  key, Up and back down, weak device, mirrored (Arabic), phone 850x392 and 640x360.
- **Not run:** real playback, remote, touch.
- Seen, not changed: in these pictures without a stream the error messages lie over the timeline on a 360 dp high phone.

## Device test steps

B-575 and B-576 in `docs/BEHAVIOUR-REGISTER.md`.
