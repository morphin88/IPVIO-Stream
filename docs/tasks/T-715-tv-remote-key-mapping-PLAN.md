# T-715 – Own functions for the keys of the TV remote (plan)

## Goal

The user decides in the app what a key of the real TV remote does, on press and on hold, for example OK held in Live TV.

## Today

- Red, green, yellow and blue have 8 free slots (`ColourKeyLogic`, `colour_keys`), but they can only be assigned on the phone page. `MainActivity.dispatchKeyEvent` runs them.
- OK held in Live TV jumps to the last channel (`LongOkLogic`, T-173). Up, Down, Left and Right are fixed (Up and Down can be swapped).
- Info, Guide, Subtitles, Audio, Record, Stop and similar keys do nothing.

## What other open-source apps do (read on 2026-12-29, ideas only, no code taken)

- Tiviate (GPL-3.0, `ui/player/RemoteButtons.kt`): each key has press, double press and hold; OK and the arrows only in an advanced mode with a warning; Back and digits never; holding Back for 5 seconds restores the normal keys.
- TiviBro (MIT, `docs/USER-GUIDE.md`): press and hold, separate for player and lists, "Learn a button" for unknown keys, a button tester; the mapping stays on the device.
- OpenTV (GPL-3.0, `core/PlayerButtons.kt`): only the four arrows in the live player.
- VesperTV has tests for remapped arrows and remote buttons (not read in detail). IPTVnator: no such setting found.

## Proposal

1. New page Settings > General > "Remote keys" on the TV: a list of keys, each with "Press" and "Hold". OK opens the actions in the groups of T-714 (`ColourKeyLogic.GROUPS`), the same on TV and phone.
2. Keys in the first step:
   - color keys (existing storage), Info, Guide, Menu, Subtitles, Audio, Last channel, Record, Stop, Bookmark: press and hold;
   - "Add key …": press any other key once, then it is in the list (keys the app does not know);
   - OK, Up, Down, Left, Right: **hold only**, only in the full-screen Live TV player with nothing open. "Standard" keeps today's function.
3. Never assignable: Back, digits, volume. Home, power and the assistant key do not reach the app.
4. Way back: "Reset all keys" on the page, and holding Back for 5 seconds in the player.
5. Inactive while a text field is open, in the Kids profile and in Boomer mode, as for the color keys today.
6. Later, not in this task: short press of the arrows, double press.

## Affected files

New `RemoteMapLogic.kt` (keys, parsing, hold; JVM tests) and `RemoteMapUi.kt`; `MainActivity.kt` (`dispatchKeyEvent`), `PlayerScreen.kt` (held OK and arrows; protected area), `General.kt` (new additive key `tv_keys`), `SettingsHub.kt`, reset, backup check, `Dict*`.

## Risks

- A key could lose its normal function: only additional keys and holds can be assigned, plus the way back.
- Held arrows are used in lists and for fast channel changes (B-783); the hold applies only in the player with nothing open.
- Remotes without key repeats: the hold is decided on release, as `ColourKeyLogic.Tracker` does.
- Which keys a remote sends differs per device; needs a device test.

## Acceptance criteria

1. Without a choice every key works as before. 2. OK held runs the chosen action, a short OK still opens the controls. 3. An unknown key can be added. 4. The way back works without a working mapping. 5. Kids profile and Boomer mode ignore the mapping.

## Status

Approved by the maintainer and implemented on 2026-12-29 (branch `claude/sweet-cerf-t8bdx8`). Register entry B-1132, not device tested.
