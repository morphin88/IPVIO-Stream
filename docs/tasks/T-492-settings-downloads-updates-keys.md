# T-492 – Settings: Downloads, Updates, delete an API key

## Goal
Feedback round 3, H3 (approved by the maintainer): own settings entries for downloads and updates, and a delete button per API key with confirmation.

## Affected files
`SettingsHub.kt`, `DownloadUi.kt`, `ApiKeyLogic.kt` (new), `DictT492.kt` (new), `Lang.kt`, `AppUpdate.kt` and `AndroidManifest.xml` (comments only), tests, `docs/`.

## Changes
- New pages 25 (Downloads) and 26 (Updates), appended to `CATS`. Import & Trakt moved to "Account" and Memory to "Content", so the groups have 5, 5, 5, 4, 4 tiles. The small buttons moved below the grid.
- API keys: red X per stored key, question, cursor to the field. Key fields are masked (undone by T-503). "Remove MDBList key" is replaced by the X; "Remove keys" stays.
- No stored name, key or file changed.

## Acceptance criteria
B-660 and B-661 in `docs/BEHAVIOUR-REGISTER.md`.

## Risks
Two tiles moved to another group. Masked fields: a typed key can no longer be read back. At the largest text size the overview needs scrolling.

## Test results
`testDebugUnitTest`: passed. Pictures of the real code (TV, large text, Dutch, Ukrainian, phone in landscape). Scripts: see the final report. Device: not run.

## Status
Implemented on `redesign`, not device tested.
