# T-247 – UI texts without an English row, and a check that finds them (issue #284)

Branch `claude/issue-284-untranslated`. Status: implemented and translated; device test open. Q1 to Q3 decided and done (13 Dec 2026: logs and diagnostics are English too).

## Goal

The German text of a screen is the translation key (CLAUDE.md section 5). A text without a row in the dictionaries is shown as
written, so it is German in the English UI, and nothing noticed it. This task (1) lists every such text, (2) adds the missing English
rows without changing any key, and (3) adds a check that finds new ones.

The two labels named in the issue (the playback options button and the same button when open, now shown as "Playback options" and
"Hide options") already have rows since T-181; they are not among the findings.

## Method

`.claude/scripts/untranslated-check.py` (new) reads the dictionary blocks that the app registers with `I18nCore.load(...)`
(2,560 rows before this task), ports the lookup of `I18nCore` (exact rows, `{0}` and `{#0}` patterns, "A · B", "Name: value"),
tokenises every string literal of the non-dictionary Kotlin files (comments skipped, `"a" + "b"` joined, `$` templates marked) and
reports each German-looking literal without an English result, with the call it sits in. German-looking = umlaut, ß or a word of
the script's word list. Pieces of a built text (`"Your library has " + n + " ..."`) count as covered when a row key contains them.
Not text and not checked: arguments of `replace`, `Regex`, `mapOf`, preference getters, `SettingHit` keywords, HTML and JavaScript
strings, and the German first argument of `t("de", "en")`.

First run on `origin/dev` (72576b3): 154 raw hits. After the call filter, the join of split literals and the "covered by a longer
row" rule: 35 hits. Hand check of all 35 (code read at each place): 21 need a row (below), 14 are not UI text and went to the
allow-list (`.claude/scripts/untranslated-allow.txt`, each with its reason). After the follow-up below: 0 findings, 8 allow-listed.

## Findings

Each text below was checked in the code; the English column is the new row in `DictT247.kt`.

| # | Where | English text now shown | What was wrong |
|---|---|---|---|
| 1 | `ArchivePage.kt:76` | "Watch shows after they aired" | no row |
| 2 | `ArchivePage.kt:76` | "channels with archive" (after the number) | only the pattern "{#0} channels with archive" existed; the code translates the word alone |
| 3 | `ArchivePage.kt:81` | "No channel with archive" | no row |
| 4 | `ArchivePage.kt:82` | "Whether there is an archive, ..." (explanation of the empty archive list) | no row |
| 5 | `ArchivePage.kt:126` | "days" (plural, after the number) | row for the singular existed, not for the plural |
| 6 | `Boomer.kt:498` | "Turn rows on or off and set their order. ..." | rows exist for a different wording of this text |
| 7 | `BrowseScreen.kt:659` | "Category" (dropdown label) | no row (the plural has one) |
| 8 | `HomeLayout.kt:153` | "OK: pick up or drop a row. Up and Down move it. ..." | only the touch wording had a row |
| 9 | `HomeLayout.kt:269` | "Turn rows and widgets of the home page on or off ..." | rows exist for a different wording |
| 10 | `MenuEditor.kt:43` | "OK: pick up or drop an entry. ..." | only the touch wording had a row |
| 11 | `ListImportUi.kt:82` | "Sign in to your Trakt account on your phone with the same code:" | no row |
| 12 | `PlayerSettingsPanels.kt:100` | "Applies only while the control bar is closed. ..." | no row |
| 13 | `SettingsHub.kt:167` | "Account" (settings group heading) | no row; the other four group headings have rows |
| 14 | `SettingsHub.kt:960` | "Shows the time at which the movie ends, ..." | rows exist for the older "clock" wording |
| 15 | `SettingsHub.kt:976` | "Dark box behind the end time. Off = numbers only." | rows exist for the older "clock" wording |
| 16 | `SettingsHub.kt:1427` | "1. What is loaded at all: ..." (Genres & categories page) | no row |
| 17 | `SettingsHub.kt:1431` | "2. Hide whole bundles at once, ..." | no row |
| 18 | `SettingsHub.kt:1435` | "3. Hide single categories, ..." | no row |
| 19 | `SettingsHub.kt:1795` | "Discards everything stored for the active playlist ..." | no row |
| 20 | `SettingsHub.kt:1800` | "You set which languages are loaded ..." | no row |
| 21 | `ViewSettings.kt:307` | "As before (per tab)" (default sort choice) | no row |

Allow-listed (not UI text, or decision pending): a sample broadcaster name in the Boomer preview, a league name, keyboard and
search character lists, a sports search keyword, the ISO language code for "undetermined", a piece of a row that exists as a whole
("at {#0} min"), and six diagnostic texts (questions Q1 to Q3). The German literals themselves are listed in `untranslated-allow.txt`.

Texts that looked untranslated in the raw scan but are translated at runtime by a longer pattern row (library size, content
choice, loading dialog, Google Drive backup, resume button, "Because you watched ...") are not findings.

## Changes

| File | Change |
|---|---|
| `DictT247.kt` (new) | 23 rows `German key ¦ English ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it` plus column blocks for nl, ar, pl, zh, pt, he, uk (pattern of `DictT224l.kt`), `loadT247Texts()`. Keys copied unchanged from the code. |
| `Lang.kt` | one line: `loadT247Texts()` after `loadT224lTexts()` |
| `.claude/scripts/untranslated-check.py` (new) | the check; exit 1 on a finding. `--all` shows allow-listed entries, `--list` prints plain lines |
| `.claude/scripts/untranslated-allow.txt` (new) | allow-list with a reason per line |
| `DictT247Test.kt` (new) | 7 JVM tests: nine columns per main row, column blocks match the keys, unique keys, no German letters in the English column, placeholders equal in every language, long texts are no English copies, lookup in English / Dutch / German |
| docs | this file, register B-265, TESTING T88, CHANGELOG, WORK_STATE |

No key, no code text, no stored value changed. `english-check.sh` was not reused for this: it only scans added lines for German
words and cannot tell whether a row exists.

## Acceptance criteria

1. English UI: none of the 21 texts shows German.
2. `.claude/scripts/untranslated-check.py` reports 0 findings on the tree; a new German literal in a `Text(...)` call without a row makes it exit 1.
3. German UI unchanged (the key is the German text).

## Risks and limits

- The check finds German by word list; German text without a listed word is not found. It reads rows statically: a text that is built from several parts and translated by one pattern row is judged by its pieces, so a piece that happens to appear in an unrelated row is missed.
- Translated on 13 Dec 2026 into all 14 other languages (Turkish, Bosnian, Croatian, Serbian, Spanish, French, Italian, Dutch, Arabic, Polish, Chinese, Portuguese, Hebrew, Ukrainian). Written by the assistant, **not checked by native speakers**. Terms follow the existing rows ("Up", "Down", "Shown", "Hidden", playlist, Genres & categories, the portal error). The pre-release check section 2 does not list any T-247 text.
- Not run in CI: a CI step needs the maintainer's approval (CLAUDE.md sections 6 and 12). Proposal: add `python3 .claude/scripts/untranslated-check.py` to `build.yml` as a non-blocking warning first.

## Follow-up: logs and diagnostics in English (maintainer, 13 Dec 2026)

The three open questions were answered: logs and diagnostic texts must be English, and the subtitle error is shown text.

| Place | Change |
|---|---|
| `StalkerApi.kt` notes ("no connection", "no valid response") | now English at the source; they feed the diagnostics log and the bracket in the "no channels" error. Nothing compares them with the old text (checked) |
| `DictT247.kt` | row for the "no channels" error with the reason in brackets (`({0})`), so the message with an appended note is translated; row for the SubDL error "Invalid response" (shown in the subtitle search, `SubSearchLogic.kt:125`) |
| `Store.kt` resume log | new lines are written in English ("saved", "finished", "skipped", "Resume #...: entry ... plays ..."). Lines stored by older versions stay German in the stored list and are still translated by `ResumeLog.display` through the old rows; they age out (the log keeps 25 lines) |
| `untranslated-check.py` | no longer skips `Log.*` calls, so German log text is reported too; scan of all `Log`, `Diag.note`, `trace.add` and `ResumeLog.add` calls: no German left |

Not changed: the keys of the existing rows for the old log lines (kept so old stored lines still display).

## Test results

- `DictT247Test` 7/7 (also the portal error with a bracket and "Invalid response") (kotlinc 2.0.21 from the Gradle distribution, with `I18nCore.kt` and `DictT247.kt`, JUnit 4.13.2).
- `untranslated-check.py`: tree 0 findings, 14 allow-listed; a test file with a new German `Text(...)` literal: 1 finding, exit 1; German first argument of `t("de", "en")` skipped.
- `behaviour-check.sh`: 705 markers, 0 missing. `protected-check.sh origin/dev`: no change in protected identifiers. `ui-check.sh`: 0 over baseline. `english-check.sh origin/dev`: no German in added lines.
- Not run: Gradle, compile of `Lang.kt`, `Store.kt` and `StalkerApi.kt` (string changes only), device.

## Device test (maintainer)

Language English. Open: Settings (group "Account"), Settings > Genres & categories (three numbered hints), Settings > Playlists (reset hint), Settings > View (default sort "As before (per tab)"), Settings > Player (end time hint, "Applies only while the control bar is closed"), Settings > Home layout and Menu (hints, with a remote; with touch the touch wording), Live TV catch-up page with and without channels (also "days"), Movies list category dropdown ("Category"), Settings > Import (Trakt sign-in line). Each text is English. Switch to German: unchanged.
