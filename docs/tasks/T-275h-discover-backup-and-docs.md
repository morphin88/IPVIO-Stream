# T-275h: Discover in the backup, documentation, release notes draft

- **Status:** implemented on branch `claude/t-275-discover` (own commit, no pull request, on request). **Not device tested.** Last subtask of T-275.
- **Parent:** T-275 IPVIO Discover. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`, sections 6, 7 (row h), 8, 9, 10, 11 (D1, D3, D5). Previous steps: T-275ab, T-275c, T-275d, T-275e, T-275f, T-275g.
- **Depends on:** T-275b (`ipvio_discover`), T-275c (`Profiles.SCOPED`, pool cache file), all visible steps (d to g) for the docs and the release notes.

## Goal

(a) Put `ipvio_discover` into `Backup.NAMES` (decision D5 = yes, approved by the maintainer on 14 Dec 2026). (b) Document Discover in FEATURES, ARCHITECTURE, DIAGRAMS, GOOGLE_DRIVE and a new ADR. (c) Register entry for backup / restore / Drive. (d) A draft of the user-facing release notes without a version change. (e) CHANGELOG, TESTING, WORK_STATE.

## Facts from the code (checked on the branch, 17 Dec 2026)

- `Backup.NAMES` (private) is the one list for every backup path: `fileNames` = `ipvio_profiles` meta file + every name for every profile through `Profiles.scopedName` (profile 0 plain, others `_p<ID>`). Used by `exportText` (file backup "Create backup", "Save to …", Wi-Fi transfer `TransferUi`), `exportSync` (Google Drive, manual in `DriveUi` and daily in `DriveAutoBackup`), and the safety copies before a restore or an automatic merge.
- Restore (`restoreText`) only writes names that `known()` accepts (`n == it || n.startsWith(it + "_p")`) and whose area was chosen (`SyncLogic.shouldRestore`). Each restored file is cleared and written again (device-only keys kept). After a restore the app restarts (`Profiles.restart`).
- **Older backup on this version:** no `ipvio_discover` in the JSON, so the file is not touched; Discover data stays as it is.
- **Newer backup on an older version:** `ipvio_discover` is unknown there, `known()` skips it, the rest restores. `summary` skips it too.
- **Area:** `SyncLogic.categoryOf` puts every name that is not a favorites or history file into SETTINGS ("Settings, profiles and hidden items"). `ipvio_discover` is not device-only (`travels`), and no Discover key is device-only. No change to `SyncLogic`.
- **Live sync** (`LiveSync.kt`) merges a fixed list of channels (`ipvio_lib`, `ipvio_catfavs`, `ipvio_hist`, `ipvio_watch`, `ipvio_eprog`); it does not use `NAMES`, so Discover is not part of it. Unchanged.
- **Undo:** the safety copy is made with `includeEmpty = true`, so an empty Discover file before a restore is cleared again by "Undo last restore".
- **Size:** at most 500 liked + 500 disliked signals, 50 history ids, a few mood counts per profile (`DiscoverPrefsLogic`); far below the 4 MB limit (`MAX_BYTES`). Not measured.
- **Pool cache** `files/discover/pool_<playlist key>.tsv` is a file, not SharedPreferences, so it can never be in `NAMES`; nothing to exclude.

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/Backup.kt` | `"ipvio_discover"` appended to `NAMES` with a comment. Protected list (CLAUDE.md section 5), change approved (D5). Nothing renamed, no other line changed |
| `app/src/test/java/com/ipvio/stream/DiscoverBackupTest.kt` | new, 6 tests |
| `docs/adr/0011-discover-storage.md`, `docs/adr/README.md` | new ADR (D1 and D5); 0010 is taken on `claude/pensive-feynman-4k6z11` |
| `docs/FEATURES.md` | new section "Discover"; backup row |
| `docs/ARCHITECTURE.md` | building block "Discover", runtime view "Discover", cross-cutting "Discover data", ADR 0011 |
| `docs/DIAGRAMS.md` | container "Discover" and its relations |
| `docs/GOOGLE_DRIVE.md` | what travels: Discover data, area, cache not uploaded, older backups |
| `docs/BEHAVIOUR-REGISTER.md` | B-362 (new); B-335 one sentence (backup) |
| `docs/release-notes/DRAFT-discover.md` | new, draft of the user-facing Discover notes |
| `docs/TESTING.md` (T181), `CHANGELOG.md`, `docs/tasks/WORK_STATE.md` | docs |

Not changed: `docs/SECURITY.md` (it does not list backup contents; Discover data holds no secret: switches, TMDB ids, playlist item ids, mood counts). `SyncLogic.kt`, `LiveSync.kt`, `DriveSync.kt`, `Profiles.kt`, `PlayerScreen.kt`, IPTV core, dictionaries, version.

## Why the test reads the source text

`NAMES` is private in `Backup.kt`, which imports `android.content.Context`, `android.util.Base64` and `org.json` (not usable in a plain JVM test without Robolectric, which the project does not use). Moving the list into a new `*Logic.kt` file would restructure a protected list for a one-line change. The smallest change is one entry; the test reads the list from the source text (Gradle runs unit tests in `app/`; a run from the repository root works too) and checks it against a frozen copy of the 42 earlier names. The rules that decide where the file goes (`SyncLogic`) are pure and tested directly.

## Release notes: why a separate draft file

The version is not raised in this task (no `## Unreleased` rename, no `versionCode`/`versionName` change). The release notes of the next version will also cover the other unreleased work on this line, so the Discover part is kept as a draft to merge then. A separate file (instead of a section in this task file) lets `check-release-notes.sh` run on it and can be copied as it is. No workflow or script reads any file in `docs/release-notes/` other than `v<versionName>.md` and `TEMPLATE.md` (checked: `release.yml`, `pre-release-check.py`, `check-release-notes.sh`). The file says it must be merged into `vX.Y.md` and deleted when the release is prepared. The instruction block is at the end of the file because the check reads the first four non-heading lines as the highlights.

## Acceptance criteria

1. `ipvio_discover` (and `_p<ID>`) is in every backup path: met in code (one list for all paths); `DiscoverBackupTest`. Not run on a device.
2. Existing names unchanged, in order: met (`existingNamesUnchanged_sameOrder`).
3. Older backups restore cleanly, newer backups do not break older versions: met by code reading (`known()`, restore loop over the JSON names only). Not run on a device.
4. Pool cache not backed up: met (it is a file outside SharedPreferences; test checks no `pool` name in the list).
5. Docs describe the code: FEATURES, ARCHITECTURE, DIAGRAMS, GOOGLE_DRIVE, ADR 0011. Unknowns named (timings, device tests).
6. Release notes draft: English, no task IDs, class names or paths in the user text, only English labels from the dictionaries, highlights 251 of 300 characters, limits stated (TMDB key, coverage, not measured, "Update automatically" not wired, translations not reviewed), visible change for existing users (D3) and data kept.

## Test results

- JVM (kotlinc 2.0.21, JUnit 4.13.2, scratch `Kind`/`Item` stub instead of `Models.kt`, `SyncLogic.kt` added to the compile set): `DiscoverBackupTest` 6/6; all Discover tests 89/89. Gradle not run.
- `behaviour-check.sh`: 925 markers, 0 missing.
- `english-check.sh origin/claude/t-275-discover` (new files included with `git add -N`): 0 findings.
- `protected-check.sh origin/claude/t-275-discover`: "No change in protected identifiers". The script compares names, not list membership: the name `ipvio_discover` existed before (T-275b), so the addition to `Backup.NAMES` does not show there. It is a change to a protected list, approved by D5. `pre-release-check.py` flags it as "backup file changed".
- `ui-check.sh`: 0 over baseline (no UI change).
- `pre-release-check.py --base origin/claude/t-275-discover`: section 2 (translations) PASS, no new dictionary rows. Section 1 ERRORs (version not raised) are expected: no version change in this task.
- `check-release-notes.sh docs/release-notes/DRAFT-discover.md`: highlights 251 of 300; no path or task ID; one ERROR expected for a draft ("CHANGELOG.md has no section '## DRAFT-discover'") and the WARN that `## Unreleased` is not empty; both go away when the release is prepared.
- CI `build.yml` run 50038520161 on a1b9d6b5 (unit tests, debug build): green.

## Risks

- Restoring the settings area replaces the whole Discover file of each profile in the backup, including "Not interested" titles; this is how every settings file behaves.
- A restored `on` = off hides Discover on the target device (as intended: the user's choice travels).
- The source-text test breaks if `Backup.kt` is reformatted so that `NAMES` no longer starts with `private val NAMES = listOf(` or ends with a line `    )`; it then fails loudly, not silently.

## Open (not decided here)

- D3 reading; place of "Discover" in the menu (in front of "Settings"); `autoUpdate` not wired; "Start genre detection" from the coverage note (Classifier, own task); native-speaker review. (T-275g decisions confirmed by the maintainer on 17 Dec 2026, see the T-275g task file.)
- Whether Discover data should belong to the history area on restore instead of settings (now: settings, no `SyncLogic` change).
