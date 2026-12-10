# T-173: Long-press OK jumps to the last watched channel in Live TV (issue #239)

**Status:** option A approved by the maintainer and implemented (not compiled, not device tested). Earlier: analysed, plan only. The change is in the player key handling (`PlayerScreen.kt`, protected, CLAUDE.md section 5) and changes a visible key behaviour (section 6). Needs approval.
**Issue:** #239, "Live TV: long-press OK to jump to the last watched channel".
**Behaviour entries:** B entries for the player keys exist (search `OK` and `last channel` in `docs/BEHAVIOUR-REGISTER.md`); the key entries must be checked before any change.

## Goal

While a Live TV channel plays, a long press on OK jumps to the last watched channel, and a second long press returns (toggle between the two). A short press keeps its behaviour.

## Checked on origin/dev (a791ba3)

- The player already has a "last channel" action: the digit 0 (`PlayerScreen.kt`, `lastChannel()`, line 378, and the digit handling near line 1159) and a menu entry.
- Key handling of the player is in `PlayerScreen.kt` (`onPreviewKeyEvent`, OK handling). The OK short press opens the overlay.
- `RemoteNav.kt` and `ColourKeyLogic.kt` already map keys for the remote page and colour keys; they show that long-press handling exists in the app (hold).

## Options

**A (recommended): long press on OK = `lastChannel()`, fired when the key is released after the threshold.** The issue suggests release, which avoids accidental jumps. Pure decision (threshold, release, state of menus) in a new `*Logic.kt` with a JVM test; `PlayerScreen.kt` only calls it. Smallest change to the protected player.
**B: fire at the threshold.** Faster, more accidental jumps. Not recommended.
**C: a key setting.** Matches the planned "configurable remote shortcuts" (#240); better done there.

## Risks

- Protected player core: the OK handling is shared by overlays, menus and the guide; a wrong branch changes the short press.
- Long-press time differs between remotes (Fire TV, Google TV).
- Must not fire while a panel or dialog is open.

## Open questions

1. Approve option A (release after the threshold)?
2. Should the feature wait for #240 (configurable shortcuts)? Proposal: no, a separate small change is fine.

## Test steps (once implemented)

1. Live TV, channel X playing, then channel Y. Long press OK on Y: channel X plays. Long press OK again: Y plays.
2. Short press OK: the overlay opens as before.
3. No previous channel: nothing happens.
4. With the channel list or a menu open: the long press does nothing.

## Test results

- Checks run: code read on `origin/dev` (a791ba3). No build, no JVM test, no device test.

## Implementation

- `LongOkLogic.kt` (new, no Android imports): `armed`, `isLongPress`, `jumpOnRelease`. `LongOkLogicTest.kt`: 6 tests, not run.
- `PlayerScreen.kt`: two state flags and a block at the start of the root `onKeyEvent`. OK key down with nothing open arms the press; the first repeat event is the long press and closes the controls that the key down opened; the jump (`lastChannel()`, which also toggles via `lastChId`) runs on release. Short press path is untouched.
- Behaviour entry B-164, CHANGELOG.
- Unverified on a device: whether the focused control button swallows the repeat or release events (the root handler might not see them), and whether the controls flash briefly before closing. Step 6 of B-164 checks this. Option C (configurable key) stays with #240.
