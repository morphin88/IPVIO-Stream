# T-632 "New" category in Live TV (issue #512)

## Goal
Live TV shows the channels the provider added. Decided by the maintainer on 25 Dec 2026, for release 1.6: a "New" entry in the category
list; only when there are new ones; new = not in the playlist as it was before the refresh; a channel stays new for 7 days, also across
several refreshes.

## What counts as new
- A channel is new when **neither its name nor its stream** was known. The name ignores case and spaces. The stream is the address without
  scheme, server and, for Xtream addresses, user and password. So these mark nothing: a changed password, server or backup server, a renamed
  channel, renumbered stream ids.
- Only 64-bit hashes are stored, never a name or an address. File `pl_<key>.newch` per playlist in the app's own files; not in any backup
  (`allowBackup="false"`, and `Backup.kt` takes no playlist files).
- The known channels add up over the loads and are forgotten after 90 days without them, so a channel that a partly failed update left out is
  not new when it comes back.
- Only a freshly downloaded list counts. Reading the stored list again (language change, database build) changes nothing.
- The parser reports every channel before the language filter, the content mode and the content choice of the parse.
- Nothing is marked: on the first load; when the content choice made before the download changed; when more than 20 names and more than
  half of the channels are unknown (another list under the same address).

## Affected files
- New: `NewChannelsLogic.kt`, `NewChannels.kt`, `DictT632.kt`, `NewChannelsLogicTest.kt`.
- Changed: `Models.kt` (parser reports channels), `PlaylistStore.kt` (the three download paths, delete, address change, `sourceUrls`),
  `LiveTab.kt`, `GroupIndexLogic.kt`, `LiveLogic.kt`, `Lang.kt`.

## Acceptance criteria
The steps of B-947 pass.

## Risks and limits
- Existing users: the first changed list after the update only records what is there. A list that does not change records nothing until it does.
- A new channel with the name of an existing one (another source of the same channel) is not marked.
- A channel renamed within its 7 days leaves the category.
- A channel that was gone for less than 90 days and comes back is not new.
- A real addition of more than half of the list at once is not marked.
- Cost per refresh: two hashes per channel while parsing, one file of about 12 bytes per name and per stream (about 1.2 MB for 50,000
  channels) read and written once. Not measured on a device.

## Documentation
CHANGELOG, BEHAVIOUR-REGISTER B-947, TESTING T502, WEBSITE.

## Test results (25 Dec 2026, cloud container)
- `testDebugUnitTest assembleDebug` (JDK 25; Maven Central answered 429, so a session-local init script used the Google mirror, not
  committed): successful, 4,652 tests, 0 failed, 3 skipped, debug APK built.
- behaviour-check (2248 markers, 0 missing), ui-check, focus-check, untranslated-check, protected-check and english-check against
  `origin/dev`: clean. The B-marker for the `buildStreamed` call line was updated to the new argument list.
- **Not device tested.**

## Status
Implemented, waiting for the device test.
