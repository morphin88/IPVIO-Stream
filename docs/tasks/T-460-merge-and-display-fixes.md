# T-460: Merge of F10 to F13 into redesign, two display fixes

Status: implemented, checks run here, **not device tested**.

## Goal

Merge `redesign-b` (F10 to F13) into `redesign` and fix two known display faults: input fields invisible on "OLED black", channel names cut on the start page in "Compact".

## Changes

- Merge commit; text conflicts in `docs/DESIGN.md` and `docs/redesign/STATUS.md`, both sides kept.
- Found where both sides meet without a text conflict: "Customize Sports Hub" (T-404) had no preview of a marked value (T-430). Added for "Density" and "Start tab"; `StudioValues.preview` now includes the hub.
- `FieldLogic.kt`, `DS.FieldEdge`: fine line at rest on `Field` and on the two search keys that open a field.
- `ChannelNowCard` (`HomeParts.kt`), `CardSizeLogic.stacksChannelName`: stacked layout on narrow cards.
- Checked, no change needed: "Reset all settings", backup and "Undo" know the new stored keys of both sides (`taborder` and the other keys of `ipvio_sportset`, `live2`); the dense measures of T-440 act on settings pages only, the studio rail is the same for all its pages; the settings search hit "Sports Hub anpassen" is unchanged.

## Decisions (no maintainer question, recommended option taken)

- A line on every background, not only on black: one rule, at the source.
- Narrow channel cards drop start and end time (the progress line stays); card height is unchanged.
- The default card size is not changed: a very long name can still end with "…" there.

## Test results

- `testDebugUnitTest`, `assembleDebug`, `behaviour-check`, `ui-check`, `focus-check`, `untranslated-check`, `protected-check` against the merge base with `dev`: see `docs/redesign/STATUS.md`.
- Pictures: all seven styles, long channel names, settings overview and API keys (also OLED black, phone), search on OLED black, studio style list, "Customize Sports Hub" with the size marked and dropped, film and live player, Sports Hub pages.
- **Not run:** any device.

## Device test steps

B-560 to B-562.
