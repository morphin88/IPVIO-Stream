# T-472: Live TV coming shows one below the other, less work while scrolling (feedback 2, G3)

Status: implemented and checked in pictures and by counting; **not device tested**, smoothness **not measured**.

## Goal

From the second device test: "we have 2 cards on the right that show what follows; they stand side by side. Stack them and
stretch them, then there is room for more shows." And: "Live TV and TV guide do not scroll quite smoothly."

## Coming shows

- `LiveNow.kt`: flat rows over the width of the panel (time, title, "Danach" on the first). A small layout places only rows
  that fit completely. Day heading above the first show of another day. One measured width for the times (12-hour clock,
  large text). Data: the programme already loaded for the panel (`Epg.now`, at most 8 entries), no request of its own.
  Not focusable, like the cards before. Channel search: unchanged (no list).
- `UpcomingLogic.kt` (new) with `UpcomingLogicTest`.

## Work while scrolling

Found:

- **Fixed:** a channel row read its animated focus colour while composing, so the content of the row that loses and the row
  that gets the focus was composed again on every frame of the fade. The colour is now read while drawing (`LiveTab.kt`).
- **Fixed (small):** clock times of a channel row and of a guide field are formatted once per show, not on every focus change.

Looked at, no change needed: the Live TV tab is not composed again by a step (0); only the two rows concerned and rows that
come into view are; backdrop, panel and guide detail follow only after the cursor rests (200 / 120 ms); logos are decoded at
view size; rows have a content type; the only shadow is that of the focused row.

Seen, not changed:

- The category column of Live TV still composes its two concerned rows on every frame of the colour fade (text colour fades too).
- The channel list has row keys only in own lists (unchanged from DEV; index keys are enough while the list stands still).
- The guide composes its frame once after the cursor rests (the detail field); the other rows are skipped.

Compared with `origin/dev`: a DEV channel row animated five colours and was composed on every frame as well; the redesign did
not make the rows more expensive in composition. New since DEV is a shadow under the focused row (kept, it is the look).
The pulsing LIVE dot of the panel is gone.

## Counts

`docs/redesign/tools/ScrollCountTest.kt.txt` (Robolectric, Compose tracer, TV 960 x 540 dp). Executions of composable
functions per press of Down, half a second apart, list scrolling. Held keys and frame times are not measured.

| Channel list (10 steps) | before | after |
|---|---|---|
| All functions of the app per step | 274 | 160 (now with the new rows of the panel) |
| Content of a channel row (lambda with the row modifiers) | 26 | 6 |
| `ChannelLine` per step (most in one frame) | 4 (2) | 4 (2) |
| `LiveTab` | 0 | 0 |

Before: the state after F14, measured before any change.

| TV guide (3 steps, 14 channels; fewer than in the list, the picture tool is too slow for more) | before | after |
|---|---|---|
| All functions of the app per step | 100 | 103 (same; the difference comes from the clock of the run) |
| `GuideRow` (two concerned rows and the one coming into view) | 3 | 3 |
| `Guide` | 1 | 1 |

The guide only comes to rest in this tool when it is driven like `PartGuideTest` (layout by drawing), and with some start
channels it did not come to rest before the first layout. The same effect is described in `AppShotTest.kt.txt` for frames
without layouts; it was not seen with layouts and is **not verified** on a device.

## Test results

After the merge of `origin/redesign` (bc5c2d2): `testDebugUnitTest` 3446 tests, 0 failures, 2 skipped; `assembleDebug`
built; `behaviour-check` 1600 markers, 0 missing; `ui-check`, `focus-check` 0 findings; `untranslated-check` 0 findings.
`protected-check` against `origin/dev` lists three preference files (`ipvio_previewrow`, `ipvio_recommended`,
`ipvio_smartcat`); this task does not touch them.

Pictures (`UpcomingShotTest.kt.txt`, `PartShotTest`): TV with many, one and no coming show, no guide, long title, midnight,
12-hour clock, large text, weak device, phone landscape; TV guide on TV and phone.

## Device test steps

See B-580 and B-581 in `docs/BEHAVIOUR-REGISTER.md`.
