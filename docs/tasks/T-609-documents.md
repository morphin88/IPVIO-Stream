# T-609: Bring TECH-DEBT and ARCHITECTURE up to date

## Goal

Findings S21-11 and the `docs/ARCHITECTURE.md` part of S21-12: the two documents describe the code as it is.

## Affected files

- `docs/TECH-DEBT.md`
- `docs/ARCHITECTURE.md`

No code changed.

## Acceptance criteria

- Line, file and object counts and versions are the measured ones, with the date.
- Solved rows are no longer listed as open; a wrong row is corrected.
- What was not re-checked says so.

## What changed

- TECH-DEBT: new line-count table; rows 1 (PlayerLogic and Media3), 5 ("9 languages" comment in `PhoneImport.kt`) and 13
  (Google BuildConfig fields, used by `DriveSync.kt`) moved to "Resolved"; row 15 keeps only Java 21 against toolchain 25;
  rows 3, 7, 8, 9 and 14 with current figures or a note. Row numbers of the other rows are unchanged.
- ARCHITECTURE: version 1.5.8 (versionCode 24); toolchain, SDK and library versions; Google Drive is in the code; SQLite
  is used; `VodDownloadService`; WorkManager uses; counts and line references.

## Risks

None for the app. Line references age again with the next change.

## Not done

- The other rows of TECH-DEBT, the building-block table, the runtime view and the TODOs of ARCHITECTURE were not
  re-checked against the code.
- `docs/TESTING.md` belongs to the coordinator and `CLAUDE.md` to the maintainer (rest of S21-12): not edited.
- Seen on the way, not touched: a file `kotlin-0.0.1.tar.gz` is tracked in the repository root (a Python package
  archive, not used by the build as far as seen; added in commit `adc54ad`). Removing it is the coordinator's call.

## Test results

Documents only. The suite, `assembleDebug` and the check scripts ran on this branch after the last code change (T-608).

## Status

Done.

## Texts for the shared files

### CHANGELOG.md

None (documents for developers only).

### docs/tasks/WORK_STATE.md

T-609: TECH-DEBT and ARCHITECTURE updated (S21-11, part of S21-12).
