# T-497 – More ready-made designs

## Goal
Feedback round 3, H8: more ready-made designs that differ clearly from each other.

## Changes
- `Look.kt`: eight complete designs, five backgrounds appended (numbers 10 to 14).
- `ReadyDesignLogic.kt` (new): what a complete design sets.
- `Store.kt`: `applyDesign`; `applyStyle` shares the same setters.
- `StudioPages.kt`: two groups in the list, change list below the preview, "chosen" mark. `StudioValues.preview` also previews the colour theme.
- `DictT497.kt` (new), `Lang.kt`.
- No colour theme was added: the number of the custom theme (12) is stored.

## Acceptance criteria
1. Eight to ten new designs, one for weak eyes. 2. Preview on mark, OK applies, Back drops, Undo works. 3. Text and focus contrast at least 4.5 : 1. 4. Stored values stay valid.

## Risks
- A colour design picked after a complete one keeps font, text size and style.
- A backup with one of the new backgrounds, restored in an older version, falls back to the last background that version knows.
- Existing design "Eisbär" (ice background): hint text on its surfaces is below 4.5 : 1 (about 4.1). Its colours were not changed.
- With text size "Very large" some tiles and channel rows cut text; "Clear view" therefore uses "Large".
- Translations are not checked by native speakers.

## Test results
Pictures (Roborazzi, demo data): every new design on Home, Live TV and Settings; studio list with preview, apply, back and undo; spot checks weak device and phone in landscape. Device: not run. Gradle and script results: see the final report.

## Status
Implemented.
