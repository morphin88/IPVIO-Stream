# T-161 – translations of T-151 and T-153 and registration fix

Status: implemented, not compiled, tests not run, not device tested. Task ID chosen as the next free one after T-160 in this checkout; renumber if it clashes with an open pull request.

## Goal
Clear the 24 translation errors that `.claude/scripts/pre-release-check.py` section 2 reported on `dev` (6ca454d).

## Affected files
- `DictT153.kt`: the 16 own-TV-guide texts now have real translations in tr, bs, hr, sr, es, fr, it (main block) and nl, ar, pl, zh, pt, he (column blocks). The duplicate row "Automatisch" was removed (the key already has full rows in the main dictionaries; the English-only copy overrode them).
- `DictT151.kt`: removed `loadT151Texts()`; registration moved to `Lang.kt` so the script and the app agree.
- `Lang.kt`: `DictT151` added to the main `I18nCore.load` list; `loadColumn` lines for `DictT151*` and `DictT153*` next to the T-160 lines; call of `loadT151Texts()` removed.
- `DictT153Test.kt` (new, modelled on `DictT151Test`).
- `docs/BEHAVIOUR-REGISTER.md`: marker of the T-151 entry changed from the removed function to the registration in `Lang.kt`.
- `CHANGELOG.md`, `docs/tasks/WORK_STATE.md`.

## Acceptance criteria
- Script section 2: no ERROR (checked: "all 56 new texts have a translation in every language").
- `behaviour-check.sh`: 358 markers, 0 missing. `protected-check.sh HEAD`: no change in protected identifiers.
- The German keys are unchanged.

## Risks
- Translations written by the assistant, presence only checked. Native review needed, especially ar, he, zh (queue D3).
- Existing T-151 row "Stummgeschaltet" shows "Isključeno" (= "off") for bs, hr, sr. This looks like a wrong meaning for "Muted"; not changed here (unverified, ask a speaker).
- Not compiled: a typo in `Lang.kt` would only show in Android Studio.

## Test results
Run: pre-release-check section 2, behaviour-check, protected-check. Not run: Gradle, `DictT153Test`, `DictT151Test`, device.

## Test steps for the maintainer
1. Build, run `DictT151Test` and `DictT153Test`.
2. In each language, open Settings > Live TV, long-press a channel and check "Choose TV guide …" and the hint texts.
3. Open a game in Sports: alert pills and the muted list show the language text.
