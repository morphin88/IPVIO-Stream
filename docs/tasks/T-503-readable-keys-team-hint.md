# T-503 – Readable API keys, shorter Teams search hint

## Goal
Feedback round 3, H14 (decided by the maintainer): show the API keys as text, not dots; remove "(phone keyboard works)" from the Teams search field.

## Affected files
`SettingsHub.kt`, `ApiKeyLogic.kt`, `SportMine.kt`, `DictT321.kt`, `ApiKeyLogicTest.kt`, `docs/`, `CHANGELOG.md`.

## Changes
- `password = true` removed from the five key fields.
- The MDBList field, which was always empty, now holds the stored key. It is only written again when the text was changed.
- The dictionary key "Team suchen …" replaces the longer one in code and all language blocks.

## Acceptance criteria
B-770 and B-771 in `docs/BEHAVIOUR-REGISTER.md`.

## Risks
The keys can be read by anyone who sees the screen (wanted by the maintainer).

## Test results
`testDebugUnitTest` (copy of the project with a repository mirror): 3683 tests, 0 failures, 2 skipped. behaviour, UI, focus and translation checks: no findings. Pictures of the real code with invented keys (TV, largest text, phone in landscape) and of Sports Hub > Teams. Device: not run.

## Status
Implemented on `redesign`, not device tested.
