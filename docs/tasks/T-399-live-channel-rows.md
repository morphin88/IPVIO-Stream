# T-399: Live TV channel rows (feedback F3)

Status: implemented and checked in pictures; **not device tested**.

## Goal

From the first device test: the logos sit too far from the menu; in "Normal" often not even the channel name is readable;
"Small" should be the default; channel and running show must be readable in the row without looking at the panel on the
right; the progress line thinner and at the bottom edge, like on the title cards.

## Where the room was (TV, 960 x 540 dp)

| Part | Before | After |
|---|---|---|
| Category column (with its start padding) | 270 dp, padding 24 | 228 dp (touch 204), padding 8; row padding 14 -> 10 |
| Channel list | about 290 dp (weight 0.9) | about 405 dp (weight 1.3) |
| Panel on the right | weight 1.1 | weight 0.85 (touch 0.75); channel search 1 : 1 |
| Logo field small / normal / large | 62 / 80 / 92 dp | 52 / 62 / 72 dp |
| Row height small / normal / large | 68 / 90 / 104 dp | 56 / 72 / 88 dp |
| Name line | shared with marks, icons beside the whole text block | alone |

About ten small rows fit on the screen instead of six; an invented name of 41 characters is complete in all three sizes.

## Changes

- `ChannelRowLogic.kt` (new): sizes, default small, time label, short quality mark; `ChannelRowLogicTest`.
- `LiveTab.kt`: `ChannelRowLines` (shared), column widths and weights. Keys, menus, focus handling and scrolling are unchanged.
- `PlayerLive.kt`: the channel list in the player uses the same lines and the edge line.
- `KeyLook.kt`: `Modifier.edgeProgress` (drawn, no extra layout node per row). `Ui.kt`: `DS.EdgeProgress`.
- `General.kt`: default of `channel_row_size` is small. Key, backup and reset are unchanged.
- `LiveNow.kt`: the title of the panel on the right is smaller (68 -> 48 design px), because the panel is narrower.

## Decisions

- 12-hour clock: only the start time stands behind the show, the range is too wide.
- Small rows show only the resolution of a quality mark ("FHD", not "FHD · 50 fps").
- The player list ignores the row size setting (it did before).
- Search results outside Live TV and the Favorites page are tiles, the archive and TV guide rows are other rows: unchanged.

## Impeccable

Critique (before): name cut after about 15 characters, the logo field larger than its content, marks competing with the
name, three thick bars stacked in every row. Audit of the changed code and the pictures: no open finding. Polish: progress
line inside the focus ring, one `Epg.current` per row.

## Test results

`testDebugUnitTest`: 3278 tests, 0 failures, 2 skipped. `assembleDebug`, `behaviour-check`, `ui-check`, `focus-check`,
`untranslated-check`, `protected-check` (base `origin/dev`): passed. Pictures (throwaway copy): TV small, normal, large with
focus, weak device, the three focus looks, 24-hour German, channel search, player channel list, phone landscape.
Scrolling speed with very long lists, the remote and touch are not tested on a device.

## Device test steps

See B-467 in `docs/BEHAVIOUR-REGISTER.md`.
