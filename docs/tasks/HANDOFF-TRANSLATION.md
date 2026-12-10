# HANDOFF – translations (state 2026-12-09)

Read first: `CLAUDE.md` (sections 3, 4, 5, 17), this file, `docs/tasks/TRANSLATION-QUEUE.md` (old list from 8 Dec, mostly done, see below).

## Where it stands

**Update:** all errors below were fixed in T-161 (`docs/tasks/T-161-translations-t151-t153.md`); section 2 of the check has no ERROR. This list is kept as history.

- Branch `dev`, commit `6ca454d`. Nothing changed by this handoff except this file.
- Check run today: `PYTHONUTF8=1 python3 .claude/scripts/pre-release-check.py` → **24 errors, 5 warnings**. Section 2 (Translations) holds all 24 translation errors; sections 1 (versions: `versionCode 22` / `versionName 1.5.6` equal to `origin/main`) are release-prep items, not translation work.
- The queue of 614 texts from 8 Dec is no longer current: the script now reports only the groups below. `TRANSLATION-QUEUE.md` is stale and may be replaced by this list.
- Not compiled, no Gradle, no device test (CLAUDE.md section 3). The script checks that texts are present, not that they are good.

## Open errors (section 2)

### A. T-151 texts "never shown" (4 errors, `DictT151.kt`)

The 4 texts (alerts on/off for a game, "Muted", the muted list hint) are reported as "not in a main dictionary block". `Lang.kt` calls `loadT151Texts()` (line 40), which does `I18nCore.load(DictT151)` and `loadColumn` for nl, ar, pl, zh, pt, he. So the texts are probably loaded at runtime, and the script only looks at the big `I18nCore.load(...)` list in `Lang.kt` line 37. **Unverified** which of the two is right.

Proposed fix (smallest): add `DictT151` to the list in `Lang.kt` line 37 (like `DictT153` at its end) and remove the duplicate `I18nCore.load(DictT151)` from `loadT151Texts()`; keep the six `loadColumn` calls. Then re-run the script. Check that a row is not registered twice. `Lang.kt` is not a protected file, but ask the maintainer if unsure.

### B. T-153 own TV guide: English only in 13 languages (16 errors + 1 warning, `DictT153.kt`)

`DictT153` has only `German¦English` rows (file comment: "Other languages fall back to English"). The script wants real texts in tr, bs, hr, sr, es, fr, it (main columns) and nl, ar, pl, zh, pt, he (column blocks). 16 texts:

- "TV-Guide wählen …", "TV-Guide wählen (eigene Wahl) …", "TV-Guide wählen", "TV-Guide gespeichert, wird neu geladen …"
- the long text "Wähle den Sender aus deinem TV-Guide, …", "Sender im TV-Guide suchen"
- "tvg-id oder Name, wie bisher", "Kein TV-Guide", "Nur das Programm des Anbieters"
- "Noch keine Senderliste: …" (mentions Settings > Live TV), "Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen."
- "Eigenen TV-Guide zuerst verwenden" and its long explanation, "Logos aus dem TV-Guide bevorzugen" and its long explanation
- "Falsches oder fehlendes Programm? …" (mentions the long-press menu entry "Choose TV guide …")
- "Automatisch": German text in **nl** (error), English text in tr, bs, hr, sr, es, fr, it (warning, short word, may be correct; check each).

How: follow the pattern of `DictT151.kt` (read it, it has the working structure): one main block `DictT153` with 9 columns `de¦en¦tr¦bs¦hr¦sr¦es¦fr¦it`, plus one column block per language (`DictT153Nl`, `…Ar`, `…Pl`, `…Zh`, `…Pt`, `…He`) with `de¦translation`. Register the new column blocks in `Lang.kt` next to the existing `DictT160*` lines (53 to 59). Do not change the German keys: they are the translation keys and are used in `EpgPicker.kt`, `LiveTab.kt` and `SettingsHub.kt`. Keep `{0}`/`{#0}` placeholders unchanged if any appear. Quote menu names from the English column, not the German key, in docs and commit text.

Note: "Automatisch" exists elsewhere (`DictNl1.kt` line 93 maps it to "Automatisch"). The error says German in nl; the correct Dutch is probably "Automatisch" (same word). Decide whether the script needs an exception or the row can stay. **Unverified:** how the script treats identical words; read `.claude/scripts/pre-release-check.py` before changing anything.

## Rules for this work

- English only on GitHub (CLAUDE.md section 4). Comments in the Dict files in English.
- Row format and column counts matter: count the `¦` per row after each block (main rows have 8 separators, column rows 1).
- Mark ar, he and zh rows for review by a native speaker in the commit message. he is machine-translated already (`DictHe9`, `DictT109He`).
- One task, one problem: create the task with `/new-task` (next free is **T-161**, per WORK_STATE of 8 Dec; verify against `docs/tasks/`). Add a CHANGELOG line under `Unreleased` only if a visible text changes for users; the texts already exist in English.
- Every change needs a test (section 17): the existing `DictT*Test.kt` files in `app/src/test/java/com/ipvio/stream/` check dictionary shape; add a `DictT153Test` modelled on `DictT151Test` (exists per WORK_STATE). Not run here; report as not run.
- Run the check after each block; commit on a feature branch from `dev`, English message. Do not push to `main`.

## Validation steps for the maintainer

1. Build in Android Studio, run the `Dict*Test` unit tests.
2. Set the app language to each of the 13 languages, open Settings > Live TV and long-press a channel to see "Choose TV guide …": text must be in that language, not English.
3. Open a game page in Sports and check the alert on/off pills and the "Muted" list (T-151): no German or English in other languages.
4. Run `PYTHONUTF8=1 python3 .claude/scripts/pre-release-check.py`: section 2 must show no ERROR.

## Open after this

- Native-speaker review (ar, he, zh) stays open (queue D3).
- `DictHe9.kt`: 10 texts in no main block (WORK_STATE 8 Dec); decision still open.
- Release notes for 1.5.6 (`docs/release-notes/v1.5.6.md`) were missing on 8 Dec; check before release.
- WORK_STATE.md has an empty heading "HANDOFF 2026-12-08 (2) - translation errors of the pre-release check" whose body sits further down in the file. Not fixed here (one task, one problem).
