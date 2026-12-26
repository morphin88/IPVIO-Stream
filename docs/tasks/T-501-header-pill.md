# T-501: Header icons in a round pill (feedback round 3, H12)

Status: built, checked in pictures, **not device tested**. Ordered by the maintainer (23.12.2026), including the exception from "no glass".

## Goal

The four header icons stand in a round, see-through pill with a fine light edge, as before the redesign. Only the shape and look change.

## Affected files

- `Header.kt` (pill, round keys, white icons), `QuickPanel.kt` (`HeaderKey` when grouped: round, white icon)
- `Ui.kt` (`DS.PillFill`), `HeaderPillLogic.kt` and its test
- `docs/DESIGN.md`, behaviour register B-109 and B-750, CHANGELOG, `docs/redesign/FEEDBACK-3.md`

## Acceptance criteria

- One round pill with reload, notifications, profile, quick settings, in this order; functions, focus paths, bell dot, name below quick settings and spoken names unchanged.
- The key with the cursor is round, inside the pill, in the chosen focus look.
- White icons reach 3 : 1 even on a white picture; no blur; the ui-check baseline is not raised.

## Scope

The pill is part of `HeaderBar` (Home, Movies, Series, hubs shown there, Settings). Live TV, Categories, TV guide and Sports Hub do not use this bar, only single header keys (`HeaderKey` with its own solid surface); they are unchanged, because the exception covers the pill only.

## Risks

- The fill is a little darker than before the redesign, so that icons stay readable on bright pictures.

## Test results

- `testDebugUnitTest`: 3683 tests, 0 failures, 2 skipped; `assembleDebug` passed (both in a copy that uses a Maven mirror, because Maven Central answered 429).
- After merging `origin/redesign` (T-502, T-503): 3700 tests, 0 failures, 2 skipped; `assembleDebug` passed; checks below run again.
- behaviour-check: 0 markers missing; ui-check, focus-check, untranslated-check without findings; protected-check reports nothing removed.
- Pictures (Roborazzi, throwaway test): Home with a normal and a white banner, cursor on each of the four keys, the three focus looks, Settings, Movies with very large text on a weak device, Arabic, phone in landscape, Live TV. Taken before the fill was made about 2 percent darker.

## Device test steps

See behaviour register B-750.
