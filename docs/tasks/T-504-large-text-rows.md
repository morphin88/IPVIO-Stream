# T-504: Cards and rows grow with large text (feedback round 3, H15)

Status: built, checked in pictures, **not device tested**.

## Goal

With text size "Very large" channel cards and channel rows no longer cut their text.

## Affected files

- `TextGrowLogic.kt`, `TextGrow.kt` (new), `TextGrowLogicTest.kt` (new)
- `HomeParts.kt`, `LiveTab.kt`, `PlayerGuide.kt`, `SportAllChannels.kt`

## Acceptance criteria

- No cut lines in channel cards and rows with "Very large". Sizes with "Small" and "Normal" unchanged.

## Risks

- Fewer rows fit on one screen with large text.
- The narrow channel cards in grids are taller but not wider; with a 12-hour clock the end time there may still be cut.

## Test results

- `testDebugUnitTest`: 3703 tests, 0 failures, 2 skipped; `assembleDebug` passed (in a copy that uses a Maven mirror).
- behaviour-check 0 markers missing; ui-check 0 over baseline; focus-check and untranslated-check without findings.
- Pictures (Roborazzi, demo data): home, channel list, TV guide, player channel list with "Very large".

## Follow-up: header and remaining pages

- `Header.kt`: the two clock lines get more height with "Very large" (B-781).
- Pictures with "Very large", German: home, movies, search, film player, live player, live player controls, TV guide, simple mode, a question window, phone in landscape (home, Live TV, settings, simple mode, player).
- Fixed afterwards (B-782): phone player key names, phone Live TV category column.
- Seen and left open: search keyboard, the key "Alles" is not centred (not compared with "Normal").
- Not drawn here: Ukrainian.

## Device test steps

See behaviour register B-780.
