# T-526 Profiles share Continue watching and My list (issue #500)

## Goal
A profile never shows or saves another profile's watch data.

## Cause (from the code, not reproduced on a device)
The files are separate per profile, but the stores (`Library`, `History`, `WatchStore` and others) are process-wide and only
read their file when empty. The start picker changed the profile without a restart. If memory already held the previous
profile's data (process kept after Back, or `WatchNext.publish` in `onStop` while the picker was open), the chosen profile
showed it and wrote it into its own files. On every start the menu, home layout and Simple Mode were also read for the previous
profile before the picker (the menu settings were not read again afterwards).

## Change
The start picker uses `Profiles.switchTo` (restart) for a profile other than the last one, like Settings and Home do.
`Profiles.select` had no other caller and is removed.

Second fix: deleting a profile cleared only 16 of its files. The next profile gets the same id and inherited the rest (imported
lists, resume log, private categories, sports favorites, menu and layout). `SCOPED` now lists all of them.

Third fix (approved by the maintainer in chat, 23 Dec 2026): Trakt sign-in, sync time and interval are per profile
(`ipvio_trakt`, `_p<ID>`). Before, the automatic sync wrote one account's lists into whichever profile was active. Profile 0
keeps the existing file. Trakt categories and watched marks already written into other profiles stay; connecting and
disconnecting Trakt there removes the categories, not the marks. MDBList lists stay app-wide (T-211, by design).

## Affected files
`MainActivity.kt`, `Profiles.kt`, `ProfileScopedFilesTest.kt`, `TraktAuth.kt`, `TraktSync.kt`, `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`.

## Acceptance criteria
Steps of B-801 pass.

## Risks
- Picking a profile other than the last one takes a few seconds longer (restart).
- A reminder or home screen card that started the app is dropped if another profile is then picked.
- Data already mixed is not separated; with live sync it may also be on other devices.
- Files left by a profile deleted before this fix stay; a new profile with that id still sees them until it is deleted again.
- Downloads of a deleted profile are not removed (not changed here).

## Open, needs a decision (not changed)
- Live sync matches profiles between devices by number, not by name.
- General settings (`General.kt`) are read without the profile suffix, so they are shared; reminders are shared too.

## Test results
`ProfileScopedFilesTest` added (not run; its rule was checked with a script: 0 files missing). The restart has no JVM test.
Device steps: B-801. Not compiled, not device tested.

## Status
Done in code, waiting for device test.
