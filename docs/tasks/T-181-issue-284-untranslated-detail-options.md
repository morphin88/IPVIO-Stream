# T-181 – Untranslated playback options button on the detail page (issue #284)

Status: **IMPLEMENTED (10 Dec 2026), not compiled, tests not run, not device tested.** Plan approved by the maintainer, including all 15 languages.

## Goal
The button that opens the playback options on the movie and series detail page showed the German source text in the English UI, because its two labels had no dictionary row.

## Affected files
- New: `DictT181.kt` (two rows, 9 columns, plus nl, ar, pl, zh, pt, he blocks), `DictT181Test.kt`.
- `Lang.kt`: one line `loadT181Texts()`.
- `DetailScreen.kt` is **not** changed. The German keys stay as they are (protected, CLAUDE.md section 5).
- Docs: CHANGELOG, register entry B-182.

## Chosen English labels
- "Playback options" (same meaning as the existing row "Playback", `DictJ`).
- "Hide options" (same wording as the existing "Hide category" and "Hide broken titles").

## Acceptance criteria
- English UI: both states of the button show English text. Other languages show their translation.
- No existing row changed.

## Risks
- Translations are by the assistant, not checked by native speakers.
- Other untranslated literals may exist elsewhere. A scan of all literals was not added (needs an allow-list decision by the maintainer).

## Documentation
CHANGELOG, `docs/BEHAVIOUR-REGISTER.md` B-182.

## Test results
Not run: Gradle, JUnit (`DictT181Test`), device. Ran: behaviour-check, english-check, protected-check (see the report).
