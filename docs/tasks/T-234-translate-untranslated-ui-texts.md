# T-234 – Translate German UI texts left untranslated (port from fork branch fix/open-issues-2026-11-13)

First drafted as T-132 on 4 Dec 2026; renumbered because upstream used T-132 to T-233 in the meantime.

## Goal

Port the translation fixes of the fork branch `fix/open-issues-2026-11-13` (commits `c9df4a6`, `345ca60`, `2c2fcf0`, `eafe344` and WIP `a83a946`) to `dev`, but only where a text still shows German on `dev`.

Result of the check against `dev` (`c5707f3`, 4 Dec 2026). Every dictionary file was searched, not only `DictJ`/`DictNl5`:

| Text from the fork branch | State on `dev` |
|---|---|
| Stalker loading texts (categories, channels with count, retry) | already translated (`DictEn1`, `DictEnLang`, `DictPt7`, `DictZh`; count rows as `{0}` patterns) |
| Live TV search hint | already translated (`DictO` and the language columns) |
| Content-mode labels (Settings > Playlists) | already translated (`DictO` and the language columns) |
| Continue-watching log words ("skipped", "finished") | already translated: `ResumeLog.display` plus the `übergangen: {0}` / `fertig: {0}` rows |
| Settings > Diagnostics "Screen" line with the density | **still German**, fixed here |
| Look design names | deferred: the upstream branch `ui/redesign` changes `Look.kt` |

The "Screen" line: `diagReportLines` builds `"<w> × <h> dp · Dichte <value>"`. The older row `{0} × {1} dp · Dichte` (`DictD`) has no value at the end, so it no longer matches, and the line stayed German in every language.

## Changes

- `app/src/main/java/com/ipvio/stream/DictT234.kt` (new): the row `{#0} × {#1} dp · Dichte {#2}` for all 16 languages (Hebrew and Ukrainian added on 12 Dec 2026), using the same words as the older row. Per-task file, as `DictT160.kt`.
- `app/src/main/java/com/ipvio/stream/Lang.kt`: register `DictT234` and its five language columns after the MDBList columns.
- `app/src/test/java/com/ipvio/stream/DictT234Test.kt` (new): row count per language; the older row alone does not match the line; with `DictD` and `DictT234` loaded the line is translated into every language.
- `CHANGELOG.md`: one entry under "Unreleased".

## Not changed

- No German key is renamed or reworded; `DictD` and the language columns are unchanged (`CLAUDE.md` section 5, UI strings).
- `SettingsHub.kt` (the code that builds the line) is unchanged.
- SharedPreferences, stored files, backup keys, manifest, phone-remote routes, player and IPTV core.

## Acceptance criteria

1. With the UI in English, Settings > Diagnostics shows "Screen: <w> × <h> dp · density <value>".
2. Every other UI language shows the density word of that language (from the older row), not "Dichte".
3. `DictT234Test` passes; the whole unit test suite stays green.
4. `git diff` changes no existing dictionary row.

## Risks

- Low: one dictionary row. If the code that builds the line changes again, the row stops matching (the text falls back to German, no crash).
- Translations are copied from the older row; that row was drafted without a native speaker.

## Documentation

- `CHANGELOG.md`: entry under "Unreleased".
- `docs/tasks/WORK_STATE.md`: to be updated by the maintainer's session when T-234 is merged (not changed here, so that it does not conflict with open upstream branches).

## Test results

Re-run on 12 Dec 2026 on upstream `dev` `a1b4b37`: `:app:testDebugUnitTest` 255 suites, 1,699 tests, 0 failures, 0 errors; `DictT234Test` 3/3.

First run (4 Dec 2026, on `c5707f3`, as T-132):

Run on 4 Dec 2026 on the maintainer's Mac (JDK from Android Studio, `./gradlew --no-configuration-cache`):

- `DictT234Test` before `DictT234.kt` existed: compile error, as expected (red).
- `:app:testDebugUnitTest` (all): 145 suites, 927 tests, 0 failures, 0 errors. `DictT234Test` 3/3, `DictConsistencyTest` 5/5, `I18nCoreTest` 14/14.
- `:app:assembleDebug`: successful (`app-debug.apk`).
- `.claude/scripts/behaviour-check.sh`: 92 markers, 0 missing.
- `.claude/scripts/protected-check.sh origin/dev`: no change in protected identifiers.
- `.claude/scripts/english-check.sh origin/dev`: findings only in this task file (it quotes German keys).
- `.claude/scripts/i18n-lookup.py`: shows the line as German on `dev`, which confirms the bug. The script reads only `Dict[A-P].kt` and `DictEn*.kt`, not per-task files, so it cannot show the fix.
- `/pre-release-check`: not run (not a release).
- Device test: reported done by the maintainer on 4 Dec 2026 with the mock IPTV server (`docs/testing/mock/` from the fork branch). Not observed by the assistant.

## Status

Approved by the maintainer on 4 Dec 2026. Implemented and tested; open for review.
