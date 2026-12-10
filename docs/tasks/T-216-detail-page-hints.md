# T-216 – Detail page: lone "applies to all episodes" hint, old season key hint (findings F9 and F10 of the T-212 plan)

## Goal
On a series detail page the line "applies to all episodes" can stand alone under the action row, with nothing it applies to. The old key hint "Right = next season · Left = seasons" was seen in the content area in the 4 Dec screenshot. Fix the first, and confirm that the second is gone. Source: `docs/design/issue-300-themes-plan.md`, section 2, F9 and F10.

## Changes
- `app/src/main/java/com/ipvio/stream/DetailScreen.kt` (lines 680 to 700): the options row is shown when `multi` is true (`DetailScreen.kt:202`, some episode has more than one version), but each dropdown ("Quality", language, "Source") only appears when it has more than one choice. With none of them shown, only the hint is left. Show the row (and the hint) only when at least one dropdown is shown. The condition can go into a small pure function in a `*Logic.kt` file with a JVM test.
- F10: the key hint text is no longer used in the code on `dev` (only its dictionary rows remain; seasons are round numbers since T-127). No code change expected; confirm on a device and close F10. The unused dictionary rows stay (UI strings are protected).

## Not changed
SharedPreferences names and keys, stored files, backup keys, manifest, phone routes, UI strings and dictionary keys (the hint text stays as it is), player and IPTV core. The version, quality and source choice and its storage are unchanged.

## Acceptance criteria
1. A series whose episodes have several versions but only one choice in each dropdown shows no options row and no hint.
2. A series with at least one dropdown shows the dropdowns followed by "applies to all episodes", as today.
3. JVM test for the visibility rule passes.
4. On a device, no detail page shows "Right = next season · Left = seasons".

## Risks
- Low. The row's focus order changes only when the row disappears; check that Down from the action row reaches the seasons.

## Documentation
`CHANGELOG.md` line under Unreleased, `docs/BEHAVIOUR-REGISTER.md` only if the options row has an entry (check), `docs/TESTING.md` (new test), `docs/design/issue-300-themes-plan.md` (F9, F10 resolved).

## Test results
- JVM tests: `DetailOptionsLogicTest` 3/3 passed with kotlinc 2.0.21 (no Gradle).
- Gradle build / CI: runs on PR #303.
- behaviour-check: no new missing marker.
- Device test (TV, Fire TV): not run; steps in register B-214.

## Implementation (10 Dec 2026, maintainer: "finish it all in one go")
- `DetailOptionsLogic.kt` (pure): `showOptionsRow(multi, qualityCount, langCount, sourceCount)`.
- `DetailScreen.kt`: the options row uses it; dropdowns, hint and storage unchanged.
- F10: the key hint text is used nowhere in the code (only dictionary rows remain); closed, with a device check in B-214 step 4.
- Docs: register B-214, TESTING T45, CHANGELOG, DESIGN.md section 8, plan (F9, F10 resolved).

## Status
Approved by the maintainer (10 Dec 2026) and implemented. Not device tested.
