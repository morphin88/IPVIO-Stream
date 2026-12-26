# T-482 - Leave the parental PIN out of every backup

## Goal
The backup file and the Wi-Fi transfer contained the salted check value of the parental PIN. With only 10,000 possible PINs it can be found by trying. A restore ignored the value, so it had no use. Approved by the maintainer.

## Affected files
`Backup.kt` (`exportText`, `exportSync`), `SyncLogic.kt` (`exportable`), `SyncLogicTest.kt`.

## Not changed
Backup format, file names and key names. Restore already kept the local PIN and still does, so old backups work.

## Acceptance criteria
1. No backup contains `parental_hash`, `parental_salt` or `parental_hide`, for no profile.
2. All other settings are still in the backup.
3. Old backups can be restored; the PIN of the device stays.

## Risks
Backup files that already exist still contain the value. The app cannot change copies elsewhere; the CHANGELOG tells users. If such a file was shared, change the PIN.


## Test results
Gradle, on `dev` with the redesign: `:app:testDebugUnitTest` 3593 tests, 0 failed, 2 skipped; `:app:assembleDebug` built. `behaviour-check.sh`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`: clean. Device: not run (steps in B-629).

## Status
Implemented, waiting for review.
