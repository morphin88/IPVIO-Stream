# Audit stage 20: wording (English texts)

Read at commit `e06a529` (branch `audit/night-2026-12-24`). Proposals only: the texts are protected (CLAUDE.md section 5), nothing was changed.

## What was read

- The full output of `python3 .claude/skills/app-audit/stage-files.py wording` (all German keys with their English text, and all pattern texts).
- Call sites were opened only for the rows in the tables below. `I18nCore.kt` was read completely.
- **Not read:** the other language columns, the phone-remote pages that carry their own `t(German, English)` pairs (`RemoteLogic.kt` and others), and
  hard-coded strings that have no dictionary row.
- The wording script merges the dictionaries in order of their names, the app in registration order (`Lang.kt`). For texts with two English versions
  the winner named here follows `Lang.kt`.

## The note "For stage 20": "No Treffer for ..."

Confirmed (W-01). The English column of the row at `DictT391.kt:27` is right, but it is never used. `SearchScreen.kt:667` translates that
template as a whole. It is a pattern, and patterns are tried longest regular expression first (`I18nCore.kt:86`). The generic "No {0} for “{1}”"
pattern (`DictEn4.kt:19`) builds a slightly longer expression than the specific one, so it wins, with the German word for "results" as `{0}`.
That word has no row of its own and stays German: **No Treffer for “x”** (the text on screen). The same happens in every language except German.
Proven by reading the code and by a script that repeats the ordering over all patterns; not run on a device. The script found two more
shadowed pattern pairs (`({#0}/3)` and `({#0}/2)` behind `({#0}/{#1})`); their English output is the same, so nothing is visible.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| W-01 | `SearchScreen.kt:667`, `I18nCore.kt:86` | UI text | medium | Empty search shows "No Treffer for “x”" (all non-German UI languages) | Order patterns by the length of their fixed text instead of the regex length. No text or key changes. Test: the template of `DictT391.kt:27` translated into English | Low. A simulation of the new order changes no visible English output; check the other columns in the test | No |
| W-02 | `LoadingOverlay.kt:223` | wrong menu path | medium | The first-load language question says "Settings > Languages" (German too). There is no such page; content languages are under Settings > Playlists > "Content languages" (or Genres & categories) | "… under Settings > Playlists > Content languages." | Changes a German key: new rows in every language | Yes, UI string |
| W-03 | `DictE.kt:91` over `DictC.kt:25`; `SettingsHub.kt:68`, `:1047` | wrong term | medium | **Known (T-483, finding 3):** the storage settings page is called "Memory" in English. Added here: several texts send the user to "Settings > Storage" or "under Storage", which does not exist on screen | Change the English column in `DictE.kt` to "Storage". The diagnostics row (`:1047`, RAM) needs its own key that means working memory | English column only, plus one call site | Yes, UI string |
| W-04 | `SettingsHub.kt:1653`, `DictT071.kt:9` | label mismatch | low | The help text quotes “At every start”, the option is called "On every app start" | Use the label in the help text | None | Yes, UI string |
| W-05 | `LiveTab.kt:681` | wrong language | low | The key itself is English ("There are no live channels. If …"), so the German UI shows English here | German source text with an English column | New key | Yes, UI string |
| W-06 | `SettingsHub.kt:1341`, `:1368` | grammar | low | Count and word are joined: one title reads "1 Titles" | Separate key for one, as the channel count already has | New key | Yes, UI string |
| W-07 | `SearchScreen.kt:677` | grammar | low | The filter name is put into the sentence as it is: "No Movies for “x”", "No People for “x”", "No Sports for “x”" | English column "No results in {0} for “{1}”" | None | Yes, UI string |
| W-08 | `ListImportUi.kt:103`, `PlaylistEditDialog.kt:237` | consistency | low | The same option is "Only manually" on the Trakt page and "Manual only" for playlists | "Manual only" in both | None, English column | Yes, UI string |
| W-09 | `DictEn2.kt:13-15`, `SettingsHub.kt:1085`, `:1107`, `:1698` and others | punctuation | low | Ten English texts use German quote marks („…“), e.g. `Search „x“ · Movies`, `Current PIN for „name“`, "open „Show last crash report“" | “…” | None, English column | Yes, UI string |
| W-10 | all dictionaries | spelling | low | British and American spelling are mixed, partly side by side: "Color theme" next to "Colour 1 · Surfaces" (color 16, colour 21), favorite 65 / favourite 4, program 18 / programme 10, customize 5 / "Customise home screen (rows and widgets)". "user name" 2 / "username" 8 | Pick American English (the majority for favorite and customize) and change the English column in one pass | Wide but mechanical; website and docs quote labels | Yes, UI string |
| W-11 | several | terminology | low | One action has several names: "Hold OK", "OK held", "Long OK", "long OK"; on touch "Touch and hold", "Long press", "Press and hold", "Long-press". "Start page", "Home", "home screen" and "home page" name the same place | "Hold OK" on TV, "Touch and hold" on touch, "Home" for the app's start page | None, English column | Yes, UI string |
| W-12 | `DictA.kt:54`, `DictD.kt:47`, `DictJ.kt:90` | dead or outdated text | low | Rows with no literal in the code: the optional sublist field (its English column holds a German word), texts that send the user to `Config.kt` or `secrets.properties`, "Channels and movies are loaded (series not yet)" | Remove the rows after a check for built-up strings | Low | Yes, dictionary keys |

**W-01 is fixed** by T-596 (`docs/tasks/T-596-pattern-order-empty-search.md`), with a narrower ordering rule than the proposal above.

## Checked and fine

- The one-letter keys `S`, `U`, `N` (win, draw, loss → "W", "D", "L") do not reach the on-screen keyboard: its letters are lower case.
- The key that reads "Streak" is only used by the sports tables; search has its own key for "Series".

## Counts

0 critical, 0 high, 3 medium, 9 low.

## Device test for the maintainer (only needed if W-01 is fixed)

English UI > Search > type a word that finds nothing: the screen says "No results for …".
