> The newer and complete report is `FINAL-REPORT-2026-12-24.md` in this folder; this one covers the first run only.

# Night report of the audit, 2026-12-24

Branch: `audit/night-2026-12-24`, from `origin/dev`. Nothing went to `dev`, `main` or `gh-pages`; no pull request, no release.

**In short:** nine of the 18 code areas were read (203 findings, 34 of them high, none critical). 17 fix tasks are
merged. They are about crashes, lost lists and settings, loading that never ends, and work that was done several times. The look of
the app, its texts and its keys are unchanged. **No fix has been tested on a device.**

The run stood still from 00:50 to 05:00 because of the usage limit. After that a warning about the weekly limit came, so no new
sessions were started, and nine areas were not read.

## Checks on the final commit

| Check | Start (`dev`) | End |
|---|---|---|
| `testDebugUnitTest` | 3,781 tests, 0 failed, 2 skipped | 3,994 tests, 0 failed, 2 skipped |
| `assembleDebug` | debug APK built | debug APK built |
| behaviour-check | 1,808 markers, 0 missing | 1,885 markers, 0 missing |
| protected-check | no change | no change |
| ui-check | 0 over the baseline | 0 over the baseline |
| focus-check, untranslated-check | 0 findings | 0 findings |
| english-check | 0 findings | 0 findings in texts and comments; it lists 21 lines with existing German text keys |

All of them ran after every merge, on the merged state. `dev` did not change during the night (`20dc1bcd`). The release build and Android
Lint were not run. After the last merge the whole difference to `dev` was looked at once more where several tasks met in one file.

## Fixes

Every task has a file in `docs/tasks/` with the cause, the tests and what stays open. The register entry (B-) holds the device steps.

### Data and playlists

| Task | Commit | Cause | Now | Tests |
|---|---|---|---|---|
| T-547 (B-827) | f248aa8b | A stored list was deleted first and written afterwards; files of a deleted playlist stayed | Stored lists are replaced in one step; a deleted playlist takes its files along | `StoredFileLogicTest`, `SeriesModFilesTest`, `LoadLogicTest` |
| T-548 (B-828), candidate for #367 | acc90e97 | The hourly job and the start load blocked each other; the start gave up; after a failed download the stored list was not read; the keystore could be late after power on | The start load always gets its turn, the stored list is used, "Delete" always deletes | `LoadLockLogicTest`, `StartupLogicTest`, `PlaylistListLogicTest` |
| T-541 (B-821) | 68aec6ac | One failed request of a Stalker portal made the stored list shorter | The missing part is taken over from the stored list | `StalkerKeepTest` |
| T-540 (B-820) | bcf1fe56 | A playlist with a backup server: after a refusal of the main server the backup was never asked, and the rewind buffer could crash | The backup server is asked | `HostFailoverInterceptorTest` |
| T-554 (B-834) | bb2143d1 | A deleted profile left its live sync log; the next profile with the same number deleted lists on the other devices | The log goes with the profile | `ProfileStoredDataTest` (6 of 12 failed on the old code) |
| T-558 (B-838) | 33209e86 | A restore could stop half way; with live sync on it deleted data on the other devices; the first sync of a device won against newer data | A restore writes all or nothing and joins with live sync; the first sync uses the real times | `BackupCheckLogicTest`, `LiveSyncLogicTest` |
| T-570 (B-850) | 66610456 | The rebuild of the search keys and the database write shared temporary files | Each has its own; a failed rebuild is not repeated at every search | `KeysRebuildLogicTest`, `SearchKeysLogicTest` |

### Player

| Task | Commit | Cause | Now | Tests |
|---|---|---|---|---|
| T-543 (B-823), #504 | ea555f6e | Every automatic retry used the expired address of the portal; retries went on for about 20 minutes without a button | The portal is asked for a new address; "Try again" and the other buttons come after about 30 to 50 s (calculated) | `LiveRecoverLogicTest`, `PortalRetryLogicTest`, `PlayerRecoveryLogicTest` |
| T-542 (B-822), #504 | fd43693b | With a dead portal a channel start could load for 2 to 8 minutes (calculated); 401/403 never led to a new login for a title | It ends after about 30 to 100 s (calculated); one new login after 401/403; the log says how the address came about, without the address | `StalkerResolveTest` against a small local portal |
| T-556 (B-836) | 34f40d1f | **Crash:** rewind or fast-forward in the first seconds after a zap with "Rewind live TV" on | The jump goes to the live picture | `LiveSeekLogicTest` |
| T-557 (B-837) | c098c7d7 | Multi view and the second picture went on playing after Home and stood still when the server ended the stream | They pause, release decoder and connection after 8 s, and come back | `SecondStreamLogicTest` (9 of 13 failed on the old rules) |

### Live TV, guide and catalogue

| Task | Commit | Cause | Now | Tests |
|---|---|---|---|---|
| T-566 (B-846) | bd297de3 | A guide download that broke off threw away the rest of the stored guide; two loads could run at the same time | The rest is kept, one load at a time, no doubles | `EpgListingsTest`, `OneRunTest`, `EpgMergeLogicTest`, `EpgCacheLogicTest` |
| T-552 (B-832) | 69a3da9d | With titles shown only in the hub, the hub of the memory mode kept about one movie per language | All movies are there again | `HubMoviesLogicTest` |
| T-565 (B-845) | e0b67fa2 | **Crash:** the "Archive" page closed the app when the guide had two shows with the same start or the playlist a channel twice | Both rows are shown | `ArchiveLogicTest` (3 of 4 new tests failed on the old rules) |

### Home, Movies and Series

| Task | Commit | Cause | Now | Tests |
|---|---|---|---|---|
| T-550 (B-830) | 23638b63 | After another choice in the "Category" filter the cursor kept its old position; in a smaller category no title could be reached with Down | The list starts at its first title; in the cinema view also after another sort | `BrowseCursorLogicTest`, remote keys on the real screen (throwaway test) |
| T-551 (B-831), related to #479 | 5df6fa62 | "Last modified" looked the date up on every comparison; the filter read the metadata of every title twice even with no filter set | Each value is read once and only when needed: 60,000 look-ups instead of 1,751,556 for 60,000 series (counted in a JVM test, not a time) | `BrowseFilterLogicTest` (same titles for 360 combinations, same order) |
| T-574 (B-854) | c9b82fc4 | "Recently added" was chosen from all titles while the page was drawn; after each rebuild Home compared the whole title list with itself in up to six places | Chosen in the background; unchanged data keeps its objects. Not measured on a device | `HomeRowsKeepLogicTest` (30,000 titles, same rows and order) |

## Effects of the update that users can notice

- Every device downloads the TV guide once more after the update (T-566).
- A live channel that never starts shows its buttons after about 30 to 50 s instead of loading on; in Simple Mode the app goes back to
  the tiles with the friendly message (T-543).
- The second picture and the tiles of the multi view also pause when a system window covers the app, as the main picture does (T-557).
- Shows shortly after midnight stand on the right day of the "Archive" page after a clock change (T-565).

## Decisions taken in the night

You can change each of them; the reasons are in `docs/audit/AUDIT-STATE.md`.

1. **Buttons for every provider (T-543):** they come after about 30 to 50 s everywhere, not only with portals. The retries go on behind them.
2. **"Undo last restore" with live sync (T-558):** it joins the lists and deletes nothing on the other devices.
3. **Portal update with failed requests (T-541):** the missing part comes from the stored list, the load does not stop.
4. **Second picture (T-557):** a stream ended by the server is opened again two times, not 30 times like the main picture, because with one
   connection per login every try can interrupt the main picture.
5. **"Delete" on the TV (T-548):** it waits for a running load and then deletes; before, it could do nothing.
6. **"Archive" page (T-565):** doubled shows and channels keep both rows; only the crash is gone.
7. **Movies with "Last modified" as default sort (T-551):** they open with "Recently added", because movies have no such date and their sort list
   does not offer it. The category pages already did this.
8. #478 and #479 were left to [pull request 506](https://github.com/emrodev/ipvio-stream/pull/506).
9. The build container got its own Gradle init script (`.claude/skills/app-audit/maven-mirror.init.gradle.kts`). No Gradle file of the project changed.

## Plans that wait for your decision

`docs/tasks/T-564-plans-from-the-audit.md` lists 18 points with a recommendation each. First of all:

- **P-3:** continue watching stores the stream address with the login; it goes into backups without a password and into the live sync file.
- **P-1:** the daily Drive backup and the live sync share one stored switch.
- **P-9:** with "Rewind live TV" on, the live buffer goes on loading and writing after Home (about 3.6 GB per hour at 8 Mbit/s, calculated).
- **P-18:** search in decorative letters; decide before the next release, so that the search keys are rebuilt only once.

## Not finished

- **Areas not read:** stages 7 and 11 to 18 of the skill; the closing stages 19 to 21 were not done either.
- **Problems found but not fixed:** T-544, T-545, T-546, T-549, T-553, T-555, T-559 to T-563, T-567 to T-569, T-571 to T-573. Files and
  findings are in `docs/audit/AUDIT-STATE.md`. Highest first: T-555 and T-549 (work on the main thread at every change of a list), T-571 (Home
  row reads every card), T-561 (a broken Drive upload starts again at 0), T-546 (live buffer with portals).
- **Known limits of the fixes:**
  - T-558: a live sync that runs in the same moment as a restore can still mix with it (T-559).
  - T-547: a sync error of the storage now ends the download with an error; one raw file of up to about 200 MB may stay behind.
  - T-554: a new profile can still take over lists that another device keeps under the same number (P-2).
  - T-570: after a failed rebuild the search finds no movies and series for up to 5 minutes.
  - T-543: 401, 403, 404 and 410 on a portal **movie** stay final. Whether the new address ends the error 520 of #504 is not proven; the log
    line of T-542 will show it.
  - T-556: the help page address for error 4004 is still missing; S6-12 and S6-19 are open.
  - T-551: ignored categories are still checked with a list of one title (`PlaylistStore.shownFilter`, for T-549).
  - Seen by T-574, not checked on a device: the category rows of movies on Home probably do not follow the order of the category page.
  - Comments that are out of date: `HomeScreen.kt` near line 1021 and `PlaylistStore.writeHomeSnapshot` (profile change).

## Device tests, in order of importance

Fire TV first, then one other TV, then a phone. The full steps are in `docs/BEHAVIOUR-REGISTER.md` under the number given.

**Which build:** the debug build has its own app ID (`com.ipvio.stream.test`). It is installed next to the normal app and starts empty, so it is
fine for steps 2 to 9, but it cannot show whether an update keeps the data. Step 1 needs a build of this branch signed with the release key
(`keystore.properties`), installed over the released app. Make a backup in the app first.

1. **Start (B-828, B-827):** install the release-signed build over the current version. The playlists, favourites and history are there. Restart the device; the app loads
   without a tap. Pull the plug during an update of the playlist, start again: the old list is there.
2. **Rewind (B-836):** "Rewind live TV" on, zap, press rewind at once, several times: the app stays open.
3. **Portal or broken channel (B-823, B-822):** start a channel that does not work: buttons after about 30 to 50 s. Let a working portal channel run,
   interrupt the network for 20 s: it goes on. For #504 send the log.
4. **Backup (B-838):** with two devices and live sync on, restore a backup on one: nothing disappears on the other. **Make a backup first.**
5. **Archive page (B-845)** and **TV guide (B-846):** open both, scroll, change the day and the channel; interrupt the guide download once.
6. **Movies and Series (B-830, B-831), hubs (B-832):** change the category, sorting and filters with the remote; the cursor stays visible.
7. **Multi view (B-837):** four tiles, press Home: the sound stops at once; come back after 20 s: the pictures return.
8. **Profiles (B-834):** with live sync on delete a profile and add a new one: nothing disappears on the other device.
9. **Speed:** `docs/quality/` holds the earlier Fire TV runs. The fixes remove repeated work, but **nothing was measured on a device**, so this report
   makes no claim about speed.

## Branches

The branches `audit/night-2026-12-24-t540` to `-t570` (T-542, T-551, T-556 and T-574 are second commits on `-t541`, `-t550`, `-t543` and `-t552`) and the reading branches are merged and can be deleted. No branch of the night run is open.

[Pull request 506](https://github.com/emrodev/ipvio-stream/pull/506) changes `BrowseScreen.kt` and `SeriesModLogic.kt` too. A trial merge of the
branch for T-550 and T-551 had conflicts only in `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` and `docs/TESTING.md`; keep both sides there.
