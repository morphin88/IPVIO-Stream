# T-690 Live Sync for playlists, lists, hidden items, order, TV guide, profiles and settings (#576)

Status: implemented (D1 to D3 decided by the maintainer); not device tested.

## Goal

Live Sync carries more than favorites and history. Every new category has its own switch, off by default.
Changes from several devices are merged; no backup is restored automatically. Approved by the maintainer (issue #576),
including the authentication and storage changes.

## Today

- `LiveSync.kt` / `LiveMergeLogic.kt` / `LiveSyncLogic.kt`: one small file per device in Drive (`ipvio_live_<id>.json`,
  format 3), one merge log per list (id -> time and value, plus tombstones). Favorites and history of the active profile.
- Secrets travel only in the manual and daily backup, sealed with the sync password (`SyncLogic.seal`,
  `BackupPasswordLogic.block` since T-668).

## Design

- The same merge logs and rules, extended to record stores (`ExtSyncLogic`, no Android imports).
- The live file stays format 3. New data goes into two new fields: `ext` (readable logs) and `secure` (logs of
  playlists, API keys and the own guide address, sealed with the sync password by `BackupPasswordLogic.block`).
  Older app versions read only `logs` and ignore both.
- Without a valid sync password the secret parts are neither sent nor read. A wrong password reads nothing and changes
  nothing; it is never taken as "deleted".
- Merge bases of the new areas are kept in a separate file (`ipvio_livesync_ext`); secret bases are encrypted with the
  Android keystore. Without a keystore the secret areas are not synced.
- A device that joins an area keeps its own entries; where both devices have a value for the same entry, the devices
  that already sync win.
- Nothing of a new area is uploaded or applied before Drive was read once (offline: nothing happens).
- Changes are applied at the next app start, before the stores read their files (D1), after a safety copy.

## Categories

| Switch | Data | Profiles |
| --- | --- | --- |
| Playlists and logins | playlists, backup servers, expiry date, own identifier, own API keys (all sealed) | global |
| Own lists and groups | `ipvio_chlists`, `ipvio_vodcatfavs`, sublists | all |
| Hidden categories and channels | `ipvio_hidecats`, `ipvio_ignored`, `ipvio_lang`, `ipvio_browselang`, `ipvio_privatecats` | all |
| Order | `ipvio_catorder`, `ipvio_cat`, order of favorites | all |
| TV guide | `ipvio_epg` (own address sealed), `ipvio_epgmap`, `ipvio_fallbacks`, `ipvio_sportfix` | all / global |
| Profiles | profile numbers and names, without Kids profiles | global |
| App and playback settings | settings files without device-specific keys | all / global |

Never synced: parental PIN and its switches, TMDB consent, smart categories, VPN, DNS, TLS exceptions, Drive sign-in,
update state, downloads and recordings, screen fit, text size, cards per row, autostart, audio and subtitle delay,
sound and decoder settings, buffer learning.

## Affected files

`ExtSyncLogic.kt`, `ExtSync.kt` (new), `LiveSync.kt`, `DriveUi.kt`, `DriveSwitches.kt`, `Backup.kt` (restore keeps the
new bases right), `Profiles.kt` (reload, deleting a profile), `PlaylistStore.kt` (apply synced playlists),
`MainActivity.kt` (apply at start), one new dictionary, tests, docs.

## Stages

1. Merge logic and JVM tests.
2. Upload, download, sealed part.
3. Apply at start, playlists, profiles.
4. Switches, texts in all languages, documents.

## Decisions of the maintainer (2026-12-28)

- D1 Changes are applied at the next app start, with a "Restart now" button.
- D2 The sync never removes a playlist.
- D3 The sync never removes a profile.

D2 and D3 are also used for settings: a removed or reset setting stays on its device.

## Risks

- A wrong rule could delete data on all devices. Removals only travel for hidden items, own lists and guide choices; guards
  for unreadable playlists, the safety copy and tests.
- Known limits: numbers identify profiles (two profiles created independently with the same number become one); a process
  started by a background job may have read a store before the apply; undo does not cover playback engine settings and sublists.
- Kids profiles (T-688, own pull request) are left out by their mark `kids` in `ipvio_profiles`: a device without the mark would show
  one as a normal profile without limits. A normal profile of another device with the same number does not arrive then.
  Favorites and history (the older live sync) still go by the profile number.
- Stale data in memory would be written back; therefore changes are applied only at start.
- The device clocks are trusted (as today).
- Not device tested; the assistant cannot run Gradle.

## Acceptance

Behaviour entries B-1100 to B-1109, tests T660 to T669.

## Test results

- 2026-12-28: `ExtSyncLogicTest` and `LiveSyncLogicTest`, 53 tests, passed (kotlinc 2.0.21 and JUnit, small stubs for
  Android classes). `ui-check`, `focus-check`, `untranslated-check`, `behaviour-check` clean.
- 2026-12-28 CI on PR #608: the app compiled; 4,890 unit tests, 2 failed (the lists in `RestoreRunLogicTest` and `SettingsFilesBackupTest` needed the new restart button and settings file), fixed.
- Not run: any device test. Translations not checked by native speakers.
