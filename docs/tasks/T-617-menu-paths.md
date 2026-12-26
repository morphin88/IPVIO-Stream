# T-617: texts name menu paths that do not exist (audit W-02, W-03)

Status: done, not device tested. Approved by the maintainer in the coordinator session.

## Goal

Every menu path and page name in these texts exists on screen. Wording only.

## Checked in the code

- There is no settings page "Languages". "Content languages" is a section of Settings > Playlists (with a button that opens it) and the first
  tab of Settings > Genres & categories.
- The storage page (`StoragePage`, cache and history) has the tile key "Speicher". `DictE.kt` overrode its name with "Memory" (also in Turkish,
  Bosnian/Croatian/Serbian, Spanish, French and Italian). The diagnostics line about RAM used the same key.

## Changes

- `LoadingOverlay.kt`: the first-load language question ends with "Settings > Playlists > Content languages". New German key; the nine rows in
  `DictAr2`, `DictF`, `DictHe3`, `DictNl3`, `DictPl2`, `DictPt3`, `DictUk4`, `DictZh` use the labels of each language.
- `DictE.kt`: the "Speicher" row is removed, so the storage words of `DictC.kt` apply ("Storage"). The other languages already had storage words.
- `SettingsHub.kt`: the diagnostics line uses the new key "Arbeitsspeicher" (German screen: "Arbeitsspeicher", English: "Memory"), rows in
  `DictT617.kt`, registered in `Lang.kt`. The translations were written by the assistant and are not checked by native speakers.
- Test: `DictT617Test.kt`.

## Decisions (safer option, no question asked)

- Path via Playlists, as the audit proposes and as other texts already say.
- Not changed: the `WhatsNew.kt` entry of 1.4.2 naming "Settings > Storage" for Google Drive (release notes of an old version, never shown again).

## Open (seen, not part of W-02/W-03)

- Unused dictionary rows: `DictJ.kt` (crash report, "Settings > Storage > Start transfer over Wi-Fi") and `DictD.kt` (reset hint). No code uses them.
- `BackupFlowLogic.PHONE_STEPS` says "Einstellungen > Backup" in German, the tile is "Sicherung" there. Left to the backup work running in parallel.

## Test results

- `testDebugUnitTest assembleDebug`: build successful, 4570 tests, 0 failures, 0 errors, 3 skipped (3 new in `DictT617Test`).
- behaviour-check: 2164 markers, 0 missing. protected-check: only additions reported. ui-check: 0 over baseline.
  untranslated-check: 0 findings. english-check: only the changed German source text (translation key).

## CHANGELOG

- The language question for very large playlists names the real place to change the choice later: Settings > Playlists > Content languages.
- The storage page in Settings is called "Storage" again (it was "Memory"). The diagnostics line about working memory keeps "Memory".

## Behaviour register

- **B-928** Language question (very large playlist): the text names Settings > Playlists > Content languages, translated in every UI language.
  Marker: `Einstellungen > Playlists > Sprachen der Inhalte.` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`.
  Test steps (**not device tested**): load a very large playlist, read the question, then open the named path.
- **B-929** The storage settings tile is "Storage"; the diagnostics RAM line is "Memory" with its own key.
  Marker: `"Arbeitsspeicher" to (Mem.totalMb` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`.
  Test steps (**not device tested**): English UI > Settings: the tile is "Storage". Settings > Diagnostics: the RAM line is "Memory".

## Website

Check `gh-pages` for "Settings > Languages" and the tile name "Memory" (not checked). Row for `docs/WEBSITE.md`: "T-617: storage page is
named Storage; content languages are under Settings > Playlists > Content languages."

## Manual test steps

1. English UI > Settings: the storage tile is called "Storage" and opens cache and history.
2. Settings > Diagnostics: the RAM line is labelled "Memory"; German UI: "Arbeitsspeicher".
3. Settings > Playlists shows "Content languages" and the button "Open content languages".
4. If a very large playlist is at hand: add it and read the language question.
