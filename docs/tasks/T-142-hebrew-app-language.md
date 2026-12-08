# T-142 – Hebrew as app language

Requested by a user in Israel (4 Dec 2026) who watches Israeli channels and wanted the interface in Hebrew.

## Goal
Hebrew as the 15th app language, right to left, the same way as Arabic.

## Change
| File | Change |
|---|---|
| `I18nCore.kt` | Code `"he"` and native name "עברית" appended at the end, so stored indices of the other languages do not move. `indexForSystem` maps the legacy Android code `"iw"` to Hebrew |
| `Lang.kt` | Registers `DictHe1`…`DictHe8` as the Hebrew column; TMDB language `he-IL` |
| `MainActivity.kt` | Right-to-left layout for `"he"` as for `"ar"` |
| `EpgMatchLogic.kt` | Guide IDs with country `il` fit Hebrew channels |
| `DictHe1.kt` … `DictHe8.kt` | New: 2,342 rows "German key¦Hebrew" |

## How the translation was made
Every German key of the main dictionaries was translated from its English text, in eight parts with one shared glossary (e.g. Playlist = פלייליסט, Live TV = שידור חי, TV guide = מדריך שידורים, Archive = ארכיון). Brand and technical names stay in English (IPVIO, TMDB, Trakt, Xtream, M3U, EPG). Machine-checked: every key present, the same placeholders (`{0}`, `{#0}`) and line breaks (`\n`) as the key, and no `¦`, `$` or triple quotes. **Not reviewed by a native speaker yet**: the wording needs a native review, as with the Arabic pilot.

## Risks
- UI strings are a protected area (CLAUDE.md section 5): needs the maintainer's decision.
- Wording: machine translation, so some short labels may be ambiguous out of context (e.g. "Crop", "Delay", sports abbreviations).
- The on-screen keyboard has no Hebrew letters, so Hebrew cannot be typed in search. Channel and title names from providers are mostly Latin; a Hebrew keyboard can follow as its own task.
- Not changed: audio and subtitle language lists (`Store.kt`), speech search.

## Tests
`HebrewLanguageTest` (JVM):
- "he" is appended last and "pt" keeps index 13;
- "iw" and "he" select Hebrew;
- a known text translates;
- every Hebrew row keeps the placeholders and line breaks of its key;
- `il` fits Hebrew in EPG matching.

All unit tests pass. Device: the language list, Settings, Language & region, search and home were checked in Hebrew (mirrored) on an NVIDIA SHIELD (Android 11) and an Android TV 14 emulator.

## Device test steps
1. Settings > Language & region > App language: "עברית" is the last entry; choose it.
2. The menus are Hebrew and mirrored (sidebar on the right); Left/Right navigation works in the mirrored layout.
3. Set the device language to Hebrew and the app language to "Automatic (device)": Hebrew.
4. Switch back to another language: unchanged texts, left to right.

## Added when merged into dev (2026-12-07)

The pull request was written before the content choice (T-109) and the sound levelling texts reached `dev`. When it was merged, two Hebrew blocks were added, machine-translated from the English column and **not reviewed by a native speaker**:

- `DictT109He.kt`: the 25 rows of the content choice texts (T-109c). `DictT109Test` now also checks the Hebrew column.
- `DictHe9.kt`: 14 rows (sound levelling, the wide-screen hint, update line fragments, "Playback:").
- `DictT070Test` and `DictT106Test` load the Hebrew column, so they check it as well.
- Task number T-110 and register entry B-047 were renumbered to T-142 and B-101, because both were already used on `dev`.

Test results: the JVM tests were **not run** (no Gradle here); CI or the maintainer must run them. Hebrew on the device was tested by the contributor on the pull request base only, not on the merged `dev`.
