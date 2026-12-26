# T-481 – Help on the phone by QR code

Was T-381 on the branch; `dev` uses T-381 for genre detection (PR #468), so the task got the next free ID. The branch keeps its name (`claude/t381-help-qr`).

## Goal
New users do not know what to do when something fails. The TV shows a QR code at the error, and the phone opens the matching page of the help website with the right answer open.

## Changes
- `HelpLinkLogic.kt` (new, pure): link format, error text to page and code, player error to code.
- `HelpUi.kt` (new): QR code beside an error, "Help" button with a window with a large QR code, Settings > Help.
- `DictT481.kt` (new), `Lang.kt`: texts in 16 languages.
- `HomeScreen.kt`: QR code or button at the playlist error.
- `AddPlaylistParts.kt`: "Help" button in the error box (`ProblemBox`).
- `PlayerScreen.kt` (protected, approved by the maintainer for this task): error box only. One state for the final error. Playback, retries and keys are unchanged.
- `PlayerOverlays.kt`: `PlayerMessage` has two optional places (below the text, beside it); without them it looks as before.
- `SettingsHub.kt`: page 24 "Help", first small button of the overview. `Donate.kt`: the link opener is shared.
- Website: branch `gh-pages` (own README there).

## Merge of the redesign (2026-12-23)
`origin/dev` merged into the branch. The redesigned add screen, player message, settings overview and windows replace the old ones; the help parts were fitted into them. Additional fixes in the link logic:
- A line number in an unexpected error text (`File.kt:512`) was read as an HTTP status.
- Errors of "Restore backup" now open the backup guide, input errors of the add screen the guide for adding a playlist, and a rejected portal login the portal answer.

## Not changed
Playback, playlist loading, stored data and keys, manifest, phone-remote routes, dependencies.

## Before the release
1. GitHub Pages must be on: Settings > Pages > Deploy from a branch > `gh-pages` / root. Without it the QR codes lead nowhere.
2. The same address serves `trakt-callback/`, the page the Trakt sign-in needs (`TraktLogic.REDIRECT_URI`).
3. The website address, page names and codes stay the same for good.

## Link contract, checked against `gh-pages` (2026-12-23)
- Every `t` the app sends (`playlist-not-loading`, `add-playlist`, `phone-page`, `backup-transfer`, `channel-not-playing`) is a page in `go/index.html`.
- Every word code the app can send (`memory`, `storage`, `portal`, `dns`, `timeout`, `tls`, `format`, `geo`) has an answer on its page; `refused` and `empty` are in the list but never sent.
- HTTP numbers are passed on as they are. The pages have an answer for 401, 403, 404, 429, 458, 509, 512 and 500 to 599 (on the player page also 410). Any other status (for example 400, or 410 on the playlist page) opens the page with no answer open; the number still prefills a problem report.

## Acceptance criteria
1. Every error text of the playlist screens leads to the fitting page; HTTP numbers are passed on.
2. The link never contains an address, a login or a channel name (test).
3. The player shows the code only for a final error, and no remote key behaves differently.
4. The code can be scanned from normal viewing distance (device test).

## Device test steps (Fire TV)
0. The website must be online.
1. Settings, "Help" at the bottom right: the QR code and the address are visible without cutting; scanning opens the overview in German (app in German) or English.
2. Add playlist, "Enter here", Xtream login with a wrong password, "Add": the error box has "Help" after "Change details" and "Try again". OK opens the window, the cursor is on "Close"; the phone opens "The playlist does not load" with the answer for 401 or 403 open. Back closes the window, the form is unchanged.
3. The same with a wrong server name: the answer for "server not found" is open.
4. Make the only playlist fail at start: Home shows the QR code to the right of the error, the cursor is on "Try again", text and buttons are not cut off.
5. Open a channel that fails for good: the message has the QR code beside it; Up and Down still change the channel, Back closes. While "retrying" is shown there is no code.
6. Set Design and color, display size and text size to the largest: repeat 2 and 5, nothing is cut off and the code still scans.
7. Boomer Mode: no QR code.

## Risks
- Not seen on a device. The size on Home (190 dp) and in the player (180 dp) may be too small for a large room.
- The help window uses a 320 dp code; with a very large display size the window may need more height than the screen has.
- Later step, not part of this task: help buttons at the empty TV guide and at a search without results.

## Documentation
`BEHAVIOUR-REGISTER.md` B-628 (B-425 updated), `TESTING.md` T279, `PRIVACY.md`, `SETTINGS.md`, `DESIGN.md` section 7, `CHANGELOG.md`.

## Test results
Before the merge: Gradle unit tests 3134, 0 failed, 2 skipped, debug APK built. After the merge (CI on pull request #482, commit `e7d51c11`): the app compiles; 3610 unit tests, 1 failed, 2 skipped. The failure was `SettingsSearchIndexTest.everyWordListIsTranslated`: the search words of the Help setting had no dictionary row. The row is added in `DictT481.kt` (16 languages). Outside Gradle, `SettingsSearchIndexTest` and `DictT481Test` pass 12/12 with it. The CI result for the fix is on the pull request. Device: not run.

## Status
Implemented; pull request #482 into `dev` is open. Waiting for the device test.
