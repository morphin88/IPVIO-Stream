# T-134 – Fast test build, load timing lines, Diagnostics phone page

Status: **implemented on `claude/t108-database-performance-input-jsicf2`** (from `feature/T-108-playlist-database`), not built
locally, not device tested. Approved by the maintainer on 2026-12-05 ("do step 1", Gradle and CI change, CLAUDE.md section 6).
Depends on: T-108 (pull request #215). Replaces way 1 of T-133 for measuring (no signing secrets needed).

## Goal

1. Measure the real first-load time of a very large playlist on the Fire TV: the debug test build is not optimized (12.6 min
   on the Fire TV Stick 4K, T-108 task file). Target of the maintainer: at most 5 minutes.
2. Split the load time into its steps.
3. Fix the Diagnostics report page on the phone ("Input incomplete or invalid.", also in 1.5.5).

## Changes

| File | Change | Reason |
|---|---|---|
| `app/build.gradle.kts` | build type `fasttest`: `initWith(release)`, R8 on, debug key, `.test` app ID | optimized build without the release key; `BuildConfig.DEBUG` is false, so it behaves like the app for users |
| `.github/workflows/build.yml` | `assembleFasttest` and artifact `ipvio-stream-fasttest` | the maintainer downloads it like the debug APK |
| `PlaylistStore.kt` | timing lines "list downloaded" and "list checked (languages counted)" | the 12.6 min had no download or check time |
| `PhoneImport.kt`, `SettingsHub.kt` | `PhoneImportLogic.DIAG_PATH = "/crash"`; the Diagnostics address uses it | the address pointed to `/transfer`, which needs the backup callback; the Diagnostics server sets only `crash`, so `/transfer` answered 404 "bad" |
| `PhoneImportTest.kt` | `diagnosticsAddressOpensTheReportPage` | the address of a server with only the report set opens the report |

Not changed: the hint text below the QR code still names "Show the last crash report" (a link of the phone start page). The
phone now lands on the report page directly; the text is a little off. Changing it needs new translations in every language.

## Notes for the fast test build

- Same app ID as the debug test build (`com.ipvio.stream.test`). CI creates a new debug key per run, so an APK of another run
  may not install over the installed test app: uninstall the test app first (its data is lost; the normal app is not touched).
- No automatic device test (T-110) and no forced database mode: the database mode starts only when the list is too big for memory.
- Whether `initWith` copies the `optimization` block is **unverified**; it is set again explicitly.

## Test steps (maintainer)

1. CI run of this branch: artifact `ipvio-stream-fasttest`; install it (uninstall the old test app first if Android refuses).
2. Add the large playlist. Afterwards Settings > Diagnostics > Log: send every line starting with "Speed", "Database" and
   "Database mode" (or the report via "Open on phone").
3. Settings > Diagnostics > "Open on phone": scan the QR code, type the code, press "Show": the whole report is shown.

## Fast build measurement (maintainer, Fire TV Stick 4K, 2026-12-05, commit d025bce)

Same 563 MB Xtream list (297,656 titles, 1,428,867 episodes), heap 384 MB, first add:

| Step | Debug test build | Fast build |
|---|---|---|
| Download | about 1.5–2 min | 82 s |
| Xtream category names (between download and check) | – | 39 s |
| Check (languages counted) | not logged | 122 s |
| List read and parsed (without insert) | 387 s | 249 s |
| Insert | 91 s | 50 s |
| Ranks (sort passes / update / orders) | 66 s | 60 s (53 / 6.4 / 0.8) |
| Indexes | 12.5 s | 12.5 s |
| Stored list written | 31 s | 18 s |
| App start to first titles | 755 s | 693 s |

Result: the optimized build is only about 10 % faster in total; the debug build was not the main cause.

## Second round (same branch)

| File | Change | Reason |
|---|---|---|
| `CatalogCursorLogic.kt` (new, pure), `CatalogCursor.kt` (new) | large reads use one 64 MB cursor window (Android 9 and later) | Android fills a 2 MB window and runs the whole query again from the first row for every further window; the sorted passes re-sorted 240,000 rows about ten times each (53 s, under 1 s on a PC) |
| `CatalogWriter.kt` | title and merge passes through `CatalogCursor` | as above |
| `Catalog.kt` | window read, Browse id read, category counts through `CatalogCursor` | same pattern (category counts 8.8 s) |
| `CatalogModeLogic.kt`, `PlaylistStore.kt` | `skipCheck`: no counting pass when nobody asked for the language question and the uncompressed file is over 1.5 × the budget | the pass then only led to the database mode (122 s) |

Risks: a list file over 1.5 × the budget whose titles would still fit in memory now goes to the database mode (it works, with
the window); the 64 MB window is shared memory outside the Java heap, used only as far as rows are written (**unverified** on
Fire OS); if it cannot be created, Android's default window is kept. Expected (not measured): about 2 min less for the
check and most of the 53 s of sort passes. Still above the 5 min target: parse 249 s, insert 50 s, download 82 s; next
candidates are parsing while downloading and a profile of the parse.

## Measurement of the second round (maintainer, Fire TV Stick 4K, 2026-12-05, commit 66fb470)

Download 65 s, check skipped ("language count skipped"), list read and parsed 248 s, insert 49 s, ranks 96 s (sort passes
**89 s**, before 53 s), indexes 12.5 s, stored list 17.5 s; **app start to first titles 579 s** (before 693 s).

- Skipping the counting pass works: about 2 minutes less.
- The 64 MB cursor window made the sort passes slower (53 → 89 s), so the cursor explanation was wrong or the large window
  costs time on this device. **Reverted** (`CatalogCursor`, `CatalogCursorLogic` and their test removed; Rule 0: never slower).
- Instead `CatalogLogic.sortPassLine` splits the sort passes in the log (title read first row / all, the NEW and YEAR sorts in
  the app, merge read first row / all), so the next measurement shows where the time goes. Test `sortPassLineHasOnlyNumbers`.

Remaining toward the 5 min target (from the start of the download, about 8.9 min now): parse 248 s, ranks 60–96 s, insert
49 s, download 65 s, Xtream category names 39 s, stored list 17.5 s, indexes 12.5 s. The maintainer decided not to parse in
parallel (2026-12-05).

## Measurement of the third round (maintainer, Fire TV Stick 4K, 2026-12-05, commit 7529b0b)

App start to first titles 558 s. Sort passes 53.6 s: title first row 2.3 s, title all 20.9 s, memory sorts 0.4 s, merge
first row 2.1 s, merge all 32.3 s. Category counts when Movies opens 8.5 s. Continued in T-135 (sort passes once, parser
without per-entry regular expressions, load profile).

## Checks

- Behaviour check: 162 markers, 0 missing. Protected check: no change. English check: no finding.
- New JVM test `diagnosticsAddressOpensTheReportPage`: CI run 47502083657 green (unit tests and both APKs).
- Second round: `CatalogModeLogicTest` 15/15 here (kotlinc 2.0.21, pure files); CI run 47506428070 green.
- Third round: `CatalogLogicTest` and `CatalogModeLogicTest` 32/32 here (kotlinc 2.0.21, pure files, not Gradle).
