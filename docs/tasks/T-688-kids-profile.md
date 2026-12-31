# T-688 Kids profile (issue #581)

Status: **approved by the maintainer ("build it now"), relayed to the implementing session**. Behaviour: B-1090 to B-1099. TESTING: T650 to T659.

## Goal

A Kids profile next to the normal profiles. It shows only kids movies and series up to the chosen age, Live TV only with channels the
parent picked, search limited to kids titles. TV, phone and tablet. Choosing it needs no PIN. Leaving or disabling it needs the main
profile's PIN, also after a restart. No way out without the PIN (no 10-second hold). Optional setting, off by default: a profile with a
PIN asks for it at start even if it was used last.

## Design

- **A Kids profile is a new profile with a mark.** The mark is stored in `ipvio_profiles` (key `kids`, "2,3"). Existing profiles are
  never converted; the main profile can never be marked.
- **Own root screen** (`KidsRoot`) instead of the normal app (`AppContent`). The normal app is not composed, so reminders, phone remote
  requests, colour keys, home screen cards, "Continue watching" cards and sports alerts have no handler.
- **Titles:** the existing Kids hub matching (`SmartCatTitles.hub`, `KidsHubLogic.allows`): age rating within the setting, adult titles
  out. It needs a TMDB key and the parent's consent, both stored per profile in `ipvio_smartcat_p<id>`.
- **Live TV:** ids in the new per-profile file `ipvio_kidslive` (key `ids`), picked from the main profile.
- **Player:** the existing player with the restrictions of Simple Mode (no menus, no guide, no channel list). The control bar is
  never shown.
- **PIN:** the main profile's PIN check value (`ipvio_general`). The Kids flow sets only the PIN and does not switch on "Hide adult
  content" for the main profile.
- **Restore:** the PIN is never in a backup. A restore never makes a Kids profile the active one of the device. Without a main PIN the
  lock does nothing, so a restore on a new device locks nobody out.

## Exit paths checked

| Path | Handling |
|---|---|
| "Who's watching?" | leaving a Kids profile asks for the main PIN |
| Kids screen "Leave" | main PIN |
| Back / Home | leaves the app, not the profile; next start opens the Kids profile or the picker |
| Process or device restart, autostart | the stored active profile stays the Kids profile |
| Phone remote | the server is not started; no handler for its requests |
| Colour keys | swallowed |
| Watch Next, recommendation cards | rows cleared; no handler |
| Reminder, new episode, expiry, upload notifications | open the app, which shows the Kids screen |
| Scheduled recordings | keep running; no recordings list in the Kids profile |
| Update dialog | not shown |
| Backup restore | see above |

Not covered: the TV itself (Home button, other apps, clearing app data).

## Affected files

New: `KidsLogic.kt`, `Kids.kt`, `KidsScreen.kt`, `KidsSettings.kt`, `DictT688.kt`, tests.
Changed: `Profiles.kt`, `Parental.kt`, `MainActivity.kt`, `PlayerScreen.kt` (protected: only the simple-player condition),
`SettingsHub.kt`, `Backup.kt`, `BackupCheckLogic.kt`, `WatchNext.kt`, `PreviewRow.kt`, `Lang.kt`.

## Data

New: `ipvio_profiles` keys `kids` (text) and `strict` (boolean); file `ipvio_kidslive` (suffix `_p<id>`). All are in the file backup and
Drive sync. No existing key or file changes. An older app version ignores the mark and shows a Kids profile as a normal profile.

## Risks

- A Kids profile is empty until age ratings are loaded (first run, or after a restore on a new device where the consent is missing).
- `PlayerScreen.kt` change is not compiled here (no Android SDK); CI is the check.
- The PIN lock-out counter is in memory only, so an app restart resets the one-minute lock (existing behaviour).

## Open choices (defaults taken, maintainer may change)

1. The start-up PIN setting covers every profile with a PIN, not only the main one.
2. It acts at app start only, not when the app comes back from the background (open point of the issue).
3. Several Kids profiles are possible (up to the profile limit), each with its own age.
4. Recommendation: keep "Continue watching" in the Kids profile, filtered to allowed titles (implemented).

## Documentation

CHANGELOG, `docs/FEATURES.md`, `docs/SECURITY.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`, `docs/WEBSITE.md`, `WORK_STATE.md`.

## Test results

- `./gradlew testDebugUnitTest assembleDebug` in the cloud session (Android SDK installed there for this): 4,885 tests, 0 failed,
  3 skipped; debug APK built.
- `behaviour-check.sh`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`: no findings.
- **Not device tested** (no emulator: no hardware virtualisation). Device steps: B-1090 to B-1096.
- Translations not checked by native speakers.
