# Stage 21: tests, tech debt, build

Commit read: `e06a529e` (branch `audit/night-2026-12-24`). Findings only, no code change.

## What was read, and what was not

- **Read:** `app/build.gradle.kts`, the root Gradle files, the version catalog, `gradle.properties`, the wrapper settings, `keepRules/`,
  `_to_delete_keepRules/`, `baseline-prof.txt`, `.gitignore`, `build.yml`, `pr-checks.yml`, `release.yml`, `docs/TECH-DEBT.md`, ADR 0001 and 0005,
  `protected-check.sh` and `behaviour-check.sh`.
- **Not read completely:** the 849 Kotlin source files and 551 test files. This stage has no file list (`stage-files.py 21`: "no code stage 21"),
  so they were searched with scripts (declarations without a caller, repeated blocks, tests without a production name, source-reading tests,
  timed assertions) and only the places found were opened. The dead code and duplicate lists are therefore **not complete**.
- **Only in parts:** `docs/TESTING.md`, `docs/ARCHITECTURE.md`, `issue-helper.yml`.
- **Not done:** no Gradle build, no unit tests, no lint, no OSV scan, no APK was looked at.
- **Run on this commit:** behaviour-check 2,070 markers, 0 missing; ui-check 0 over baseline; focus-check 0; untranslated-check 0;
  `test_issue_helper.py` 18 tests OK. `protected-check.sh origin/dev` did not run (no `origin/dev` in this checkout).

## Findings

0 critical, 0 high, 3 medium, 12 low.

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S21-01 | `Epg.kt:109-134`, `Backup.kt:25-54`, `:78-81` | Data | medium | The own TV guide address (`ipvio_epg`, key `custom`) and the switches `own_first` and `guide_logos` are not in `NAMES`, so a backup does not carry them. The manual channel assignments made against that guide (`ipvio_epgmap`, `:47-48`) are carried (T-153). After a restore on a new device the assignments are back and the guide address is empty. The backup page says settings are backed up (`BackupUi.kt:119`). No task or earlier finding names it (the playlist choice per section is S13-11) | Plan: add `ipvio_epg` to `NAMES`. The address can contain a login: decide whether it goes into the encrypted part | Backup content changes; an older backup has no such file, so restore must leave the current value | **Yes** (backup keys, CLAUDE.md 5) |
| S21-02 | `Backup.kt:96-175`, `:224-358`, `BackupCheckLogicTest.kt:15-29` | Tests | medium | No test calls `Backup.exportText`, `restoreText`, `exportSync` or `undoLastRestore`. `BackupCheckLogicTest` writes its own copy of `Backup.known` and of the read call, so a change in `Backup.kt` outside the name list is not seen. Writing, the safety copy, keeping the child limits and the profile numbers are untested (T10 in `TESTING.md` is still open) | A round trip test on the real object: export, change, restore, compare. `ProfileStoredDataTest` already has a `Context` with stored files in memory; `android.util.Base64` needs a stub like `android/os/SystemClock.kt` | Test code only | No |
| S21-03 | `LoadLogic.kt:310-311`, `LoadLogicTest.kt:167-173`, `XtreamApi.kt:466-474` | Tests | medium | The test says a part loaded in parallel is fetched again only after a network error or an incomplete answer, and that a login error is final. The app no longer calls `retriesSequentially`: `take` fetches the part again after **every** error except a cancellation. The test stays green whatever the app does. Same pattern, without a difference found: `DiscoverLogic.recommend` (only tests call it; the app joins `rank`, `diverse` and `reason` itself) | Decide which rule is meant: call the function in `take`, or delete function and test | Using the function changes load behaviour (a login error would no longer get a second try) | Playlist source core: own commit with a test |
| S21-04 | `TrailerHoldTest.kt:34,43`, `PlayOptionsOpenTest.kt:30-57`, `SearchPortalNoteTest.kt:89-141`, and 10 more files | Tests | low | 24 test files read Kotlin sources as text. In 13 of them a missing file ends the test with `return`, so it passes (`src("DetailScreen.kt") ?: return`). All files exist today. A rename or the planned file split (P5) turns these tests into empty passes | Fail instead of return (`?: error("not found")`) | None; a wrong working folder then shows as red | No |
| S21-05 | `SportData.kt:223-420`, `SportLeague.kt:98`, `SportMatch.kt:80` | Tests | low | The parsers for the answers of the sports service (seven kinds of games, tables, match detail) have no test. A changed answer is caught in `load` and shows as "not reachable" or an empty list, so it would be noticed late | Tests with stored sample answers; `org.json` is already a test dependency | Test code only | No |
| S21-06 | `LiveTapRepeatTest.kt:54-68`, `SearchCacheLockTest.kt:34`, `LiveGenreBackgroundTest.kt:63` | Tests | low | These depend on the clock: a fixed sleep of 500 or 800 ms, then an exact result; "under 200 ms"; "200 calls under 500 ms". A slow or busy build machine can turn them red, and `release.yml` publishes only on green. **Unverified:** no failure of one of them is on record here | Wait for the condition with a long limit (as `PlaylistStoreWorkTest.kt:123-124` does); raise the limits | A weaker limit notices less | No |
| S21-07 | `protected-check.sh`, `PhoneImport.kt:718-722`, `TESTING.md` T6 and T7 | Tests | low | Nothing checks that a new settings file is either in the backup or on a list of files left out on purpose (the cause of S21-01). The protected check does not see the phone routes under `/api/<name>` (dispatched by the name after the prefix) nor stored key names (the script says the latter) | A unit test: every `ipvio_*` settings file is in `NAMES` or in a named exclusion list with a reason | Test code only | No |
| S21-08 | see "Code without a caller" below | Dead code | low | Functions, values and composables that neither the app nor a test uses | Delete in one commit per area; keep what is planned to return | A behaviour-register marker on a line (checked for the composables and top-level functions: none) | No |
| S21-09 | `SearchScreen.kt:904-970`, `TsSpliceExtractor.kt:77-92` and `CuelessMkvExtractor.kt:144-160`, `LoadLogic.kt:240-252` and `SublistLogic.kt:156-167`, `ContentChoiceStore.kt:12` / `PlaylistMode.kt:28` / `PlaylistRefresh.kt:11` | Duplicate | low | Two almost equal search rows; two equal forwarding factories; the same `key=value` encoding twice; the formula for the **stored** playlist settings key written three times (a change in one place loses the settings of the others) | Share the key formula first (its result must stay the same); the rest when the files are touched anyway | The key result must be identical: test with fixed values | No |
| S21-10 | `PlayerScreen.kt:107`, `HomeScreen.kt:422`, `DetailScreen.kt:179`, `MainActivity.kt:538`, `LiveTab.kt:112` | Debt | low | Single composables of about 2,200, 1,080, 1,070, 770 and 650 lines. Their state handling cannot be tested on the JVM. Whether Android precompiles a method of that size despite the baseline profile is **unverified** (check the method size in a release APK) | Keep the split order P5; move decisions into `*Logic.kt` when a part is touched | Large for the player and Home | Player core: needs a plan |
| S21-11 | `docs/TECH-DEBT.md` | Docs | low | Out of date: line counts (`PlaylistStore.kt` 4,020, not 2,051; `PlayerScreen.kt` 2,379; `SettingsHub.kt` 2,211), 849 files in the package, not 332; #1 is solved (`PlayerLogic.kt` imports no Media3); #5 is solved (the comment is gone); #13 is wrong (`DriveSync.kt:40-41` uses both Google fields); #15 is half done (actions are pinned; Java 21 against toolchain 25 stays) | Update in the closing documentation step | None | No |
| S21-12 | `docs/TESTING.md` T1 and line 253, `docs/ARCHITECTURE.md:3`, `CLAUDE.md` sections 5 and 12 | Docs | low | `TESTING.md` counts 358 tests in 46 files (now about 4,350 in 551 files) and still says `PlayerLogic.kt` imports Media3. `ARCHITECTURE.md` describes 1.4.2 (for example Compose BOM 2026.09.00, the build has 2026.12.00). `CLAUDE.md` 5 protects a phone route `/b/CODE` that no code handles; 12 says `build.yml` uses `@v4` tags | Update the documents; `CLAUDE.md` is the maintainer's | None | No |
| S21-13 | `.github/workflows/build.yml:1-12` | Security | low | No `permissions:` block, so pushes to `main` and `dev` run with the repository's default token rights (the other workflows say `contents: read`). The default of this repository is **unverified** | Add `permissions: contents: read` | None expected: the workflow only reads and uploads artifacts | **Yes** (workflow change needs approval) |
| S21-14 | `.gitignore` | Build | low | `.kotlin/` (written by the Kotlin build) and `__pycache__/` (written by the Python scripts and tests) are not ignored; `git add -A` would commit them | Two lines in `.gitignore` | None | No |
| S21-15 | `.claude/skills/app-audit/stage-files.py:35-106` | Tooling | low | The script exits with 1: 16 files have no stage and stages 6, 8, 9 and 12 are over its size limit. So no stage lists these files: `BackgroundRest`, `CallLogic`, `DamagedDbLogic`, `LastValueLogic`, `LazyCacheLogic`, `MenuKeyLogic`, `OmdbLogic`, `OptionMenuLogic`, `PlayedAddressLogic`, `PlaylistNumberLogic`, `ProgAskLogic`, `RecordLogic`, `SectionChoiceLogic`, `SeriesIndexLogic`, `ShowTitleKeysLogic`, `StoreWorkLogic`. `--since` cannot show them either | Stage 22 reads them with the diff against `origin/dev`; then add the patterns to `STAGES` | None | No |

## Code without a caller (S21-08)

No use in `app/src/main` and none in the tests, found by name search (comments left out). Before deleting, compile.

| File | Names |
|---|---|
| `PlaylistStore.kt` | `bySource`, `exportPlaylistInfo`, `playlistGroups`, `playlistLanguages`, `reloadAsync`, `shownIndex` |
| `SublistStore.kt` | `upsert`, `exportAll`, `exportFor`, `importAll`, `importFor` (left from the removed sublist tab, T-035) |
| `Epg.kt` | `fullDayLabel`, `weekdayLabel`, `headingDayLabel`, `Xmltv.forChannel` |
| `SportData.kt` | `normCached`, `keysCached` (with their two caches), `hasData` |
| Composables and UI | `Components.kt` `SectionHeader`, `HomeParts.kt` `CardGridRows`, `PlayerGuide.kt` `guideCategories`, `Dropdown.kt` `screenCenter`, `DetailScreen.kt` `bleedBottom`, `Ui.kt` `DS.GoldSoft`, `DS.SpaceXs`, `DS.TouchMin`, `Tok.Lift` |
| Others | `AppUpdate.autoCheck`, `BillboardSurface.attached`, `BrowseLangPrefs.available`, `DiscoverScreenLogic.SUGGESTIONS`, `DiscoverStore.isOn`, `General.FIT_STEPS`, `IgnoredGroups.isIgnored` and `setMany`, `LangTagLogic.PSEUDO`, `LiveTimeshift.spanMs`, `Mem.imageDecoders` (replaced by `DevicePerf`), `Parental.removePinFor`, `AppSettings.setCardW` and `styleValues`, `Langs.SUBS`, `StalkerLogic.X_UA`, `TlsFallback.downgradeUrl`, `TraktSignIn.cancel`, `LiveTab.kt:204` local `liveOrderKeys` |

Already known, not counted again: `Backup.undoLastAutoSync` and `autoUndoAvailableAt` (S3-25).

About 75 further members are used by tests only. Many are reference rules or constants. They were not judged one by one, except the two in S21-03.

## Known points, checked and not repeated

- R8: own code kept by `-keep class com.ipvio.**`, matching ADR 0005. `_to_delete_keepRules/` is still committed and used by no build
  (TECH-DEBT #6); `keepRules/rules.keep` holds only the template comment.
- `baseline-prof.txt` covers all app classes with one wildcard rule. Its effect is **not measured**; no change proposed.
- All declared libraries are referenced by the code or needed at run time (HLS, DASH).
- Release workflow: signing check, certificate guard and required secrets are in place.
- German test names and `Round17Test` to `Round25Test` (TECH-DEBT #2 and #7, plan P4); lint not blocking and no lint baseline (TESTING T2);
  `ipvio_plmode` (TECH-DEBT #4) and `ipvio_audio` (T-028) not in the backup.
