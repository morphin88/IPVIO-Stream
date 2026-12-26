# T-494 Remove the page "Your playlist is ready"

- Goal: after a playlist has loaded the app goes straight on, without a page and without a key press (maintainer's request and approval, feedback round 3, H5).
- Affected files: `AddPlaylistScreen.kt`, `AddPlaylistParts.kt` (page removed), `AddPlaylistStepLogic.kt`, `ImportFlowLogic.kt` (helpers of the page removed), `MainActivity.kt`, `DictT392.kt` (five texts removed), tests, `docs/redesign/tools/SetupShotTest.kt.txt`.
- Behaviour: first playlist > start page; further playlist > the tab the add screen was opened from (the Settings overview when added from Settings > Playlists), as the removed button did; errors and empty playlists stay on the add screen. A failed update of a playlist that is already stored is shown as a short message. The Discover setup step for new users (B-361) is unchanged.
- Not moved anywhere: the number of chosen categories and of those without a clear country (only on the removed page), and the hint to Simple Mode (its tile is in Settings). The numbers per playlist and "Choose content" were already in Settings > Playlists.
- Acceptance criteria: no page after loading on any way; Back does not lead into the load; register B-455 and B-680.
- Risks: a load that answers "loaded" although nothing was saved would leave the screen; guarded by `AddPlaylistStepLogic.goesOn`. No stored data changes.
- Documentation: register, CHANGELOG, `docs/TESTING.md` (T255). HOW-TO and FAQ did not mention the page.
- Test results: `testDebugUnitTest` 3630 tests, 0 failures, 2 skipped; `assembleDebug` passed; `behaviour-check` 0 missing markers; `ui-check`, `focus-check`, `untranslated-check`, `english-check` clean; `protected-check` against `origin/dev` without changes. Flow drawn with the screenshot tool (throwaway test, invented playlist files): first playlist to the start page on TV and phone, further playlist to the Settings overview on TV and phone, failed load stays on the form. Phone login, Xtream and Stalker were not run; they use the same `loaded()` call.
- Status: done in code, not device tested.
