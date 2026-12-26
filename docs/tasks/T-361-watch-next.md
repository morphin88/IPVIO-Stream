# T-361 – "Continue watching" on the Android TV home screen (issue #285)

## Goal

Show the started movies and series in the Watch Next row of the Android TV / Google TV home screen, and resume the selected
title in the app. Off by default, active profile only, same entries as the in-app "Continue watching" row.

## Changes

- `WatchNextLogic.kt` (new, no Android imports): which entries are shown (also used by the in-app row), the card data, the
  insert/update/delete plan and when to clear, publish or keep.
- `WatchNext.kt` (new): framework `TvContract.WatchNextPrograms` (API 26+, only with a leanback feature and a TV provider),
  writing on one background thread; reads the card selection from the intent. A card carries the title id, never a stream address.
- `MainActivity.kt`: publishes at `onStop` and, while nothing plays, when the list, the resume points or the switch change.
  A selected card is checked against the active profile's row (the activity is exported). A series that still has its
  placeholder episode is loaded before playback starts.
- `MainActivity.kt`, `onCreate`: the guide object (`Xmltv`) is created on the main thread before the first composition
  (crash below).
- `General.kt`, `SettingsHub.kt`: the switch and its search entry. `DictT361.kt`, `Lang.kt`: the two texts, 16 languages
  (assistant translations, not reviewed by native speakers).
- `HomeScreen.kt`: the in-app row takes its entries from `WatchNextLogic`.
- `AndroidManifest.xml`: `com.android.providers.tv.permission.WRITE_EPG_DATA`.
- `WatchNextLogicTest.kt` (new), CHANGELOG, BEHAVIOUR-REGISTER B-410, TESTING T226, FEATURES.

No new dependency, no version change.

## Card did nothing while the app was still open (found on a TV, 2026-12-20)

The launcher replaces the card intent's flags with `NEW_TASK`. Card intents differ only in their extra, so Android only
brought a running app to the front and never delivered the intent. `MainActivity` is now `singleTop`. The emulator tests
had missed it: they started the card with the app's own flags.

## Crash found while testing

`IllegalStateException: Reading a state that was created after the snapshot was taken` (`Xmltv.getLogoVersion`): the
guide object could be created by a loader thread during the first composition. It also happens without this change
(1 of 20 cold starts of the unchanged `dev` build), and was much more frequent when a card opened the app (5 of 16). After
the one-line fix: 0 of 20 card starts.

## Acceptance criteria

- Switch off (default): no cards. Switching it off removes the cards.
- A started movie or episode appears with its progress; selecting it resumes, with the app closed or open.
- After a finished episode the card stands for the next episode and starts it.
- A title removed from the in-app row disappears from the home screen.
- An old card intent from Recents does not start playback.

## Risks and limits

- How the row looks depends on the launcher. The tested third-party launcher did not show the "next episode" card, although
  the row is written: that launcher skips every row without a playback position (confirmed in its source), and it shows
  `https` artwork only. Google TV and the stock Android TV launcher
  were not tried.
- Artwork with an `http://` address stayed blank on the tested launcher.
- Database mode: titles outside the in-memory window join it a moment after the list is shown (`syncRefs`). A publish in
  between would drop their cards until the next one. The emulator ran in the database mode with a small list only.
- Fire TV has no Watch Next row in this form; the switch is meant to stay hidden there (not tried).

## Test results (2026-12-20)

- Android TV 34 emulator, fake provider: switch off/on, movie card with progress, resume with the app closed and open,
  series card (episode 1 after a fresh start), next episode after finishing one, removal in the app's row, Recents flag.
- `testDebugUnitTest` 2834 tests, 0 failed, 2 skipped; `assembleDebug`; behaviour-check 1263 markers, 0 missing.
- Android TV 11 (third-party launcher, about 2 GB RAM): the card appears; selecting it starts the movie with the app closed, in the background and during playback (see the section about `singleTop`). Which of the cases played was decided by whether the app was still running, not by free memory.
- Not tried: profile switch and adult filter on screen (covered by `WatchNextLogicTest`), phone, Fire TV, Google TV.

## Found, not changed here

In-app "Continue watching" row (this code path is unchanged on this branch, not run on a baseline build): after a fresh start, resuming the first episode of a series shows
"The episodes could not be loaded" and stays on the series page. The saved episode number matches the placeholder episode,
whose address is not a stream (`WatchStore.target`, `XtreamLogic`). The same `target` then `start` sequence is used by
"Resume last movie / series on start" and by both `onResume` handlers in `MainActivity.kt`. Separate change.

## Status

Implemented, emulator tested and tried on a TV (Android 11, third-party launcher, 2026-12-20/21): the card appears and starts the movie with the app closed, in the background and during playback.
