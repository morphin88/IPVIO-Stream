# T-208 – Translations of the texts added in the issue pass (10 Dec 2026)

## Goal
The pre-release check (CLAUDE.md section 16) wants every new German UI text translated into all app languages. Texts added in the issue pass of T-184 to T-207 had only their German key. This task adds the rows.

## Texts (15 rows in `DictT208.kt`, 15 languages: de, en, tr, bs, hr, sr, es, fr, it, nl, ar, pl, zh, pt, he)
- T-198 (start channel, #210): "Als Startsender festlegen", "Startsender entfernen", "Startsender: {0}", the two hints.
- T-201 (subscription end, #286): "Abo bis {0} (noch {1} Tage)", "Abo abgelaufen", "Abo ohne Ablaufdatum".
- T-204 (aspect modes, #285): "Originalgröße" ("16:9" needs no translation).
- T-205 (daily Drive backup, #279): "Täglich automatisch sichern" and its description.
- T-206 (recordings to Drive, #280): "Aufnahmen in Google Drive kopieren" and its description, "In Drive kopieren", "In Drive".

## Changes
- `DictT208.kt` (new): the nine-column block and six column blocks (nl, ar, pl, zh, pt, he); `loadT208Texts()` registered in `Lang.kt` next to the other task dictionaries. Keys are the exact German strings of the code.
- `DictT208Test.kt` (new): nine columns per row, every column block covers every key once, the same placeholders in every language, no German letters in the English column, the keys of the code are present.
- CHANGELOG line.

## Quality
Written by the assistant, like the other task dictionaries (`DictT181` and others): **not checked by native speakers** (queue D3 / maintainer review). The informal "you" of the existing texts is kept (du, tu, ti, jij). Right-to-left texts (Arabic, Hebrew) are plain text; the layout direction is handled by the app.

## Not covered (still English or German in the code, outside the dictionary)
- English log and error lines that are shown as they are (for example "Last automatic backup failed: …", "Last recording upload failed: …"), like the neighbouring Drive lines.
- The phone pages (their own German/English helper `t(...)`): the aria label of the box model list.

## About the pre-release check
`.claude/scripts/pre-release-check.py` reports DictT151, DictT168, DictT169 and DictT181 as "not registered in Lang.kt" and "not in a main dictionary block". They are registered, through `loadT151Texts()`, `loadT168Texts()`, `loadT169Texts()` and `loadT181Texts()`; the script only looks for the block names. The same reason makes `behaviour-check.sh` miss the marker `DictT153, DictT151)`: the registration line changed. Both are script or marker problems, not missing texts. Not fixed here.

## Status
implemented; the dictionary test has not run yet (CI on a branch without a pull request does not start by itself).
