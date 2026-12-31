## UPDATE 2026-12-30 - release 1.7 prepared (branch claude/kind-johnson-93rnvq, pull request 661)

- `versionName` 1.7, `versionCode` 26, CHANGELOG `## 1.7`, `docs/release-notes/v1.7.md` (highlights 254 of 300 characters).
- Pre-release check: 12 errors. 11 are words that are the same in the target language; the secret hit is the prose "Wrong password" of a test step. Judged false positives, the maintainer decides.
- Open: most changes since 1.6 are not device tested, first the update over 1.6 and the app icon; 100 website rows; native speakers have not read the new texts; Android Lint not run.
- Next: merge into `dev`, then the pull request `dev` into `main`; its merge publishes the release (maintainer).

## UPDATE 2026-12-30 - T-740 app icon to choose from (branch claude/kind-johnson-93rnvq)

- Implemented: Settings > Design and color > "App icon", eight icons with TV banner. `.MainActivity` is now an alias of `.AppActivity` (start entry unchanged for everyone). B-1152, TESTING T740, task file `T-740-selectable-app-icon.md`.
- Run here: `testDebugUnitTest` 5,295 tests, 0 failed, 3 skipped; `assembleDebug`; check scripts clean. Android Lint not run. **Not device tested.** No pull request.
- Next: device steps of the task file, first the update over 1.6. Next free: T-741, B-1153, TESTING T741.

## UPDATE 2026-12-30 - T-739 Discover rating row (branch claude/pensive-thompson-r581uq)

- Two rows of keys on the Discover results, "Like" / "Dislike" on top. B-1151, TESTING T739, task file `T-739-discover-rating-row.md`.
- Run here: `testDebugUnitTest` 5,289 tests, 0 failed, 3 skipped (debug Kotlin compiled); behaviour-check, ui-check, focus-check, untranslated-check clean. **Not device tested**, layout height only calculated.
- Next: device steps of the task file. Next free: T-740, B-1152, TESTING T740.

## UPDATE 2026-12-30 - T-737 VPN kill switch (branch claude/t737-vpn-kill-switch)

- Implemented: `docs/tasks/T-737-vpn-kill-switch.md` (network paths, deviations, limits, device steps), B-1149.
- After review: no http/https to private addresses for Media3 while blocked (redirects); warning line for a file that does not route everything; `dev` merged (CHANGELOG).
- Run here: `testDebugUnitTest` 5,276 tests, 0 failed, 3 skipped; `assembleDebug`; check scripts clean. Android Lint not run. **Not device tested.** No pull request.
- Note for later changes: a new network path must pass `NetGate` (`HttpURLConnection` is not covered by the proxy selector).
- Next: device steps of T-735 to T-737.

## UPDATE 2026-12-30 - T-736 VPN warning when the connection drops (branch claude/t736-vpn-disconnect-warning)

- Implemented: `docs/tasks/T-736-vpn-disconnect-warning.md` (deviations, open points, device steps), B-1148.
- Run here: see the test results of the task file. **Not device tested.** No pull request.
- Next: T-737 from this branch.

## UPDATE 2026-12-30 - T-735 VPN connects at app start (branch claude/t735-vpn-auto-connect)

- Implemented: `docs/tasks/T-735-vpn-auto-connect.md` (deviations, open points, device steps), B-1147.
- Run here: `testDebugUnitTest` 5,246 tests, 0 failed, 3 skipped; check scripts clean. Android Lint not run. **Not device tested.** No pull request.
- Next: T-736 from this branch.

## UPDATE 2026-12-30 - T-735 to T-737 VPN: connect at start, warning, kill switch (planned)

- Plans: `T-735-vpn-auto-connect.md`, `T-736-vpn-disconnect-warning.md`, `T-737-vpn-kill-switch.md`. One session each, one after the
  other, because all three change `AppVpn.kt` and `VpnSettings.kt`; each branch starts from the one before.
- IDs reserved: T-735 to T-737, B-1147 to B-1149, TESTING T735 to T737. Next free: see T-738 below.

## UPDATE 2026-12-30 - T-738 Stalker: send empty serial number and device IDs (branch claude/keen-faraday-nbzkps)

- `docs/tasks/T-738-stalker-send-empty-ids.md`, B-1150. Variant A approved by the maintainer: the key of a playlist leaves the choice out, so favorites, history and resume points stay.
- Run here: behaviour-check, ui-check, focus-check, untranslated-check, protected-check and english-check clean; `testDebugUnitTest` 5,253 tests, 0 failed, 3 skipped. No APK built, Android Lint not run. **Not device tested.** No pull request yet, the maintainer says when.
- T-735 to T-737 and B-1147 to B-1149 are reserved by branch claude/beautiful-brahmagupta-z0quhh. Next free: T-739, B-1151.
- Open, not part of T-738: changing the serial number, a device ID, the box model or the MAC address of a portal still gives channels and movies new ids.

## UPDATE 2026-12-30 - T-734 daily titles of the big picture (branch claude/lucid-dirac-kbrd5w)

- `docs/tasks/T-734-daily-big-picture.md`, B-1146. Run here: `testDebugUnitTest` 5,145 tests, 0 failed, 3 skipped; check scripts clean. Android Lint not run. **Not device tested.** Next: device steps of the task file.
- Open: "Top 10 today" is in playlist order, not in TMDB's order (maintainer decides). Next free: T-735, B-1147.

## UPDATE 2026-12-30 - pull requests #638 to #653 reviewed again (branch claude/fervent-lovelace-vk94hs)

- Merged into `dev`: #653. #652 had conflicts with T-730 to T-733; they are resolved on this branch, with #638 and #642 as corrected there.
- Not merged: #641, as before (the system hands the old intent back after process death, so the restore note would come again).
- **Not device tested.** Next free: T-734, B-1146.

## UPDATE 2026-12-29 - T-731 content choice visible (branch claude/great-gauss-bo4jx5)

- `docs/tasks/T-731-content-choice-visible.md`, B-1143. Confirmed by the user: "Choose content" > "Load everything" brought all titles back.
- Run here: `testDebugUnitTest` 5,127 tests, 0 failed, 3 skipped; behaviour-check, ui-check, focus-check, untranslated-check and protected-check clean. No APK built, Android Lint not run. **Not device tested.**

## UPDATE 2026-12-29 - T-730 short Xtream lists (branch claude/great-gauss-bo4jx5)

- `docs/tasks/T-730-short-xtream-lists.md`, B-1142. The log showed another cause, see T-731.
- Run here: `testDebugUnitTest` 5,124 tests, 0 failed, 3 skipped; behaviour-check, ui-check, focus-check, untranslated-check and protected-check clean. No APK built, Android Lint not run. **Not device tested.**
- IDs T-713 to T-729 and B-1123 to B-1141 are used by pull request #652. Next free: T-732, B-1144.

## UPDATE 2026-12-29 - device test passed, branch claude/sweet-cerf-t8bdx8 goes into dev

- The maintainer reported the 13 points of the test list as tested (bench build of run 52543515643): T-718, T-722 to T-729, corrections of #638 and #642. T-719 was reported before. Device and single steps not recorded. No release yet.

## UPDATE 2026-12-29 - T-722 to T-726, feedback of the second device test (branch claude/sweet-cerf-t8bdx8)

- `docs/tasks/T-722-feedback-second-device-test.md`: implemented, device steps of B-1128, B-1132, B-1137 and B-1138 open. `docs/tasks/T-727-issue-555-points-4-5-6.md`: T-727 to T-729 implemented (B-1139 to B-1141). #612 (T-718, now a switch, off by default) and #586 (T-719, off by default) are merged into this branch. Next free: T-730, B-1142.
- No release until the maintainer has tested everything.

## UPDATE 2026-12-29 - pull requests #638 to #651 reviewed (branch claude/sweet-cerf-t8bdx8)

- Merged into `dev`: #639, #640, #643 to #651 (B-1134, device steps open). `dev` is merged into this branch. Next free: T-722, B-1137.
- #638 (B-1135) and #642 (B-1136) are merged into this branch only, with corrections: old row names are escaped, the player's channel list uses the new key; the background rebuild has its own job and keeps the old titles until the new ones are read.
- Not merged: #641 (the restore note would come again after every process death).

## UPDATE 2026-12-29 - T-715 keys of the TV remote, T-716 buttons in the live view (branch claude/sweet-cerf-t8bdx8)

- Both plans approved and implemented; device steps of B-1132 and B-1133 open. Next free: T-722, B-1134 (B-1129 unused; B-1130 and B-1131 belong to T-718 and T-719).

## UPDATE 2026-12-29 - T-717 three layouts of the series page (branch claude/sweet-cerf-t8bdx8)

- Implemented after the maintainer's photo; device steps of B-1128 open.

## UPDATE 2026-12-29 - T-718 qualities from all categories (#612, branch claude/issue-612-quality-menu)

- `docs/tasks/T-718-quality-menu-whole-list-PLAN.md`: implemented. No pull request, no merge: the maintainer tests on a device first (B-1130).

## UPDATE 2026-12-29 - T-719 larger read-ahead for movies (#586, branch claude/issue-586-read-ahead, on top of claude/sweet-cerf-t8bdx8)

- `docs/tasks/T-719-large-movie-read-ahead-PLAN.md`. Both steps implemented; the switch is off by default. No pull request, the maintainer tests on a device first. CI green on 3ed6d22 (run 52516644321); the base branch with T-720 and T-721 is merged in.
- 2026-12-29: the maintainer reported the device test as passed (2026-12-29); device, build and single steps not recorded. Merged into claude/sweet-cerf-t8bdx8 (d9e4433d); the switch stays off by default.
- Open: report lines of real 4K movies, to decide whether it stays and whether it can become the default.

## UPDATE 2026-12-29 - T-720 incognito mode, T-721 profile pictures (branch claude/sweet-cerf-t8bdx8)

- Both implemented on the maintainer's request (`docs/tasks/T-720-incognito-mode.md`, `docs/tasks/T-721-profile-pictures.md`); device steps of B-1126 and B-1127 open.

## UPDATE 2026-12-29 - T-714 and plans T-715 to T-719 (branch claude/sweet-cerf-t8bdx8)

- `docs/tasks/T-714-key-groups-button-position-designs.md`: implemented, device steps of B-1124, B-1125 and B-710 open.
- Plans that need the maintainer's approval: T-715 (keys of the TV remote), T-716 (arrange buttons in the live view), T-717 (three series layouts; a picture of layout 3 is missing).
- T-718 (#612) and T-719 (#586): plans, implementation in sessions of their own. The register entries B-1130 and B-1131 are reserved for them. #591 is already closed.

## UPDATE 2026-12-29 - T-713 feedback of the first device test (branch claude/sweet-cerf-t8bdx8)

- `docs/tasks/T-713-feedback-reminders-servers-field.md`. T-712 is merged into `dev` (pull request #637), issues #613 to #624 are closed.
- No release until the maintainer has tested everything.
- Open: device steps of B-1111 and B-1123. To decide: hint about the missing exact-alarm permission for planned recordings (Android 14 and newer).

## UPDATE 2026-12-29 - T-712 open channel data (branch claude/sweet-cerf-t8bdx8)

- `docs/tasks/T-712-channel-data-genres-adult.md`. Implemented; the three decisions are the maintainer's.
- Pull requests #625 to #636 are merged into `dev`, with fixes for the reminder words (T-701), the guide time zone (T-702), picture-in-picture for movies (T-706) and two planned recordings in a row (T-707).
- Open: device steps of B-1122 and of the entries of T-700 to T-711.

## UPDATE 2026-12-29 - T-711 playing field (#624, branch claude/issue-624-playing-field, on top of T-710) and end of the run

- `docs/tasks/T-711-playing-field.md`. PR #635 (T-710) green, not merged.
- The run #613 to #624 is finished: pull requests #625 to #635 and the one of this branch, stacked in this order, all into `dev`, **none merged** (the session's permission check refused the merge). Merge them in order, or merge the last one, which contains all.
- Next: merge, then the device tests (B-1116 picture-in-picture, B-1117 planned recordings, B-1119 Jellyfin, B-1120 WebDAV first). Website rows T-700 to T-711 are open.

## UPDATE 2026-12-29 - T-710 WebDAV copies (#623, branch claude/issue-623-webdav, on top of T-709)

- `docs/tasks/T-710-network-folder.md`. Step 1 (WebDAV only). PR #634 (T-709) green, not merged.
- Open: SMB (needs a dependency), browsing and playing, metadata; device steps of B-1120.

## UPDATE 2026-12-29 - T-709 Jellyfin browsing (#621, branch claude/issue-621-jellyfin, on top of T-708)

- `docs/tasks/T-709-jellyfin.md`. First step only. PR #633 (T-708) green, not merged.
- Open: test server, Quick Connect, server conversion, progress sync, place in Movies/Series; device steps of B-1119.

## UPDATE 2026-12-29 - T-708 Tvheadend guide (#622, branch claude/issue-622-tvheadend, on top of T-707)

- `docs/tasks/T-708-tvheadend.md`. Small step only. PR #632 (T-707) green, not merged.
- Open: own source with login, tags, recordings on the server; a test server.

## UPDATE 2026-12-29 - T-707 planned recordings (#616, branch claude/issue-616-planned-recordings, on top of T-706)

- `docs/tasks/T-707-planned-recordings.md`. PR #631 (T-706) green, not merged.
- Open: series and custom rules, watching a recording channel over the same connection; device steps of B-1117 (standby, restart).

## UPDATE 2026-12-29 - T-706 picture-in-picture (#617, branch claude/issue-617-picture-in-picture, on top of T-705)

- `docs/tasks/T-706-picture-in-picture.md`. PR #630 (T-705) green, not merged. Player change: device test before a release.
- Open: device steps of B-1116 (phone, Android TV, Fire TV).

## UPDATE 2026-12-29 - T-705 guided clean-up (#620, branch claude/issue-620-tidy-up, on top of T-704)

- `docs/tasks/T-705-guided-clean-up.md`. PR #629 (T-704) green, not merged.
- Open: offer after adding a playlist; public guides page; device steps of B-1115.

## UPDATE 2026-12-29 - T-704 public guides (#618, branch claude/issue-618-public-guides, on top of T-703)

- `docs/tasks/T-704-public-guides.md`. PR #628 (T-703) green, not merged.
- Open: terms of epgshare01 not verified; never contacted from here; device steps of B-1114.

## UPDATE 2026-12-29 - T-703 channel logos (#619, branch claude/issue-619-logos, on top of T-702)

- `docs/tasks/T-703-channel-logos.md`. PR #627 (T-702) green, not merged.
- Open: licence of iptv-org/database not verified; download never run (host blocked here); device steps of B-1113.

## UPDATE 2026-12-29 - T-702 time zone of the provider's guide (#615, branch claude/issue-615-guide-zone, on top of T-701)

- `docs/tasks/T-702-guide-time-zone.md`. PR #626 (T-701) green, not merged.
- Open: device steps of B-1112 with a really shifted provider; website row.

## UPDATE 2026-12-29 - T-701 reminders by word (#614, branch claude/issue-614-watchlist, on top of T-700)

- `docs/tasks/T-701-reminder-words.md`. PR #625 (T-700) is green but not merged: the merge was refused by the session's permission check. Later branches build on the earlier ones.
- Open: device steps of B-1111; adding a word from the search; website row.

## UPDATE 2026-12-28 - T-700 events from channel names (#613, branch claude/issue-613-event-names)

- Session implementing #613 to #624 one after another (maintainer instruction); IDs from T-700, B-1110, T700 upwards.
- `docs/tasks/T-700-events-from-channel-names.md`. Off by default. Open: device steps of B-1110; website row; "hide event channels with nothing on" not built.

## UPDATE 2026-12-28 - T-690 live sync for playlists, lists, hidden items, order, TV guide, profiles and settings (#576, branch claude/issue-576-live-sync, from dev)

- `docs/tasks/T-690-live-sync-all-areas.md`, B-1100 to B-1107, TESTING T660 to T662. Merge logic tests run; built in CI,
  not device tested. Contains dev with #600 (its crypto is reused).
- Kids profiles (T-688, own pull request) are left out of the new areas. Test: `ExtSyncLogicTest.aKidsProfileNeitherLeavesNorIsChanged`.
- Open: CI, device steps of B-1100 to B-1107, website rows, native check of the 17 new texts. The older live sync texts
  ("Live sync", "Favorites and lists", ...) are still English in every language.

## UPDATE 2026-12-28 - T-688 Kids profile (issue #581), branch `claude/issue-581-kids-profile`

- `docs/tasks/T-688-kids-profile.md`, B-1090 to B-1096, TESTING T650 to T653. Pull request into `dev`; not merged. 4,885 unit tests, 0 failed; debug build passed. **Not device tested.**
- Open: device steps of B-1090 to B-1096; the four open choices in the task file; website row (T-688); translations not checked by native speakers.
- Reserved for this task: B-1097 to B-1099, T654 to T659 (unused). Other issue sessions run in parallel.

## UPDATE 2026-12-28 - T-684 retry of broken Live TV channels and faster portal title index (#558, branch claude/issue-558-retry-index, from dev)

- `docs/tasks/T-684-retry-broken-channels-faster-index.md`, B-1070, TESTING T630. C1 and A implemented; B and C2 not. C1 has the switch "Retry broken channels", off by default.
- Open: device steps of B-1070; time per page with one and two requests (diagnostics log); website row.
- IDs T-684, B-1070, T630 were reserved for this task; other sessions run in parallel.

## UPDATE 2026-12-28 - T-674 frozen picture and connection limit (#555 points 2 and 3, branch claude/issue-555-playback)

- `docs/tasks/T-674-frozen-picture-connection-limit.md`, B-1020, TESTING T580. Pull request into `dev`; #555 stays open (points 1, 4, 5, 6).
- Open: device steps of B-1020; website row; the choices listed in the task file.

## UPDATE 2026-12-28 - T-686 preload the next episode (#584, branch claude/issue-584-next-episode)

- `docs/tasks/T-686-preload-next-episode.md`, B-1080, TESTING T640. Not device tested.
- Open: maintainer to confirm the open choices in the task file; device steps of B-1080; website row; translations not checked.

## UPDATE 2026-12-28 - T-680 ClearKey DRM from M3U (#347, branch claude/issue-347-clearkey)

- `docs/tasks/T-680-clearkey-drm.md`, B-1050, TESTING T610 (reserved IDs; other sessions run in parallel). Pull request into `dev`, not merged.
- Open: device steps of B-1050; website row; Widevine would be its own task.

## UPDATE 2026-12-28 - T-672 audio focus and back buffer (#585, branch claude/issue-585-audio-focus-rewind, from dev)

- `docs/tasks/T-672-audio-focus-back-buffer.md`, B-1010, TESTING T570. Unit tests and build run in CI only; not device tested.
- Open: device steps of B-1010; website row. Do not merge without the maintainer.

## UPDATE 2026-12-28 - T-676 keep the last picture while changing channels (#583, branch claude/issue-583-last-frame, from dev)

- `docs/tasks/T-676-last-picture-on-channel-change.md`, B-1030, TESTING T590. Approved player change; pull request into `dev`, not merged.
- Open: device steps of B-1030, above all on a Fire TV stick with 1 GB; website row; translations not checked by native speakers.
- T-676, B-1030 and T590 were reserved for this session; other sessions run in parallel.

## UPDATE 2026-12-28 - T-678 TV guides compressed with XZ (#346, branch claude/issue-346-xz-epg)

- `docs/tasks/T-678-xz-tv-guide.md`, B-1040, TESTING T600. Pull request into `dev`. Unit tests run in CI; not device tested.
- Open: device steps of B-1040; a release (R8) build with the new library; website row.

## UPDATE 2026-12-28 - T-682 Live TV card style (issue #582, branch claude/issue-582-card-style)

- `docs/tasks/T-682-live-card-style.md`, B-1060, TESTING T620. Pull request into `dev`, not merged.
- Open: CI; device steps of B-1060 including scrolling speed on a Fire TV Stick; website row; translations not checked by native speakers.
- IDs T-682, B-1060, T620 were reserved for this task; other sessions use other reserved IDs.

## UPDATE 2026-12-28 - T-670 side menu unreachable with the remote on boxes counted as touch (branch claude/issue-591-left-menu)

- `docs/tasks/T-670-side-menu-remote-touch-box.md`, B-1000, TESTING T560 (IDs reserved; parallel issue sessions). Unit tests 4,874 run, 0 failed, 3 skipped; not device tested.
- Open: device steps of B-1000; the reporter's diagnostics report; decision whether such boxes should get the TV layout.

## UPDATE 2026-12-28 - T-668 backup with playlists is encrypted (implemented)

- Approved with D1 to D3 as recommended. `docs/tasks/T-668-protect-full-backup.md`, B-995, TESTING T546. Unit tests run in CI only; not device tested.
- Open: device steps of B-995; website rows (T-667, T-668); translations not checked by native speakers.
- Next free: T-669, B-996, TESTING T547.

## UPDATE 2026-12-28 - T-668 protect the logins in the full backup: plan written

- `docs/tasks/T-668-protect-full-backup.md`. Waiting for the maintainer's approval (decisions D1 to D3). No code changed.
- #377 and #380 were closed with thanks; #529 (OkHttp 5) stays open until after the next release.
- Next free: T-669, B-995, TESTING T546.

## UPDATE 2026-12-28 - T-667 phone pairing: 6-digit code, foreign requests refused

- `docs/tasks/T-667-phone-pairing-hardening.md`, B-994, TESTING T545. Port of #381. Unit tests run in CI only; not device tested.
- Merged the same day: #530, #531, #596 (through #598).
- Open: device steps of B-994; website row for the 6-digit code. #377 and #380 (decoder hint, encrypted backups) are not ported.
- Next free: T-668, B-995, TESTING T546.

## UPDATE 2026-12-28 - pull requests #579, #580 and #592 to #595 merged into dev together

- The maintainer approved the merge, including the visible changes of T-663, T-665 and T-666. The older "needs approval" notes below are done.
- Open: device tests as listed per task.
- Next free: T-667, B-994, TESTING T545.

## UPDATE 2026-12-28 - T-666 late kids titles rated in the same loading (branch fix/kids-age-ratings-tail, from dev)

- `docs/tasks/T-666-kids-late-genre-ratings.md`, B-993, TESTING T544. Unit tests and debug build passed; not device tested.
- Open: needs the maintainer's approval (visible effect). T-663 to T-665 are used by open pull requests.
- Next free: T-667, B-994, TESTING T545.

## UPDATE 2026-12-27 - T-664 Sports Hub: ESPN address refused (branch fix/sports-espn-address, from dev)

- `docs/tasks/T-664-espn-address-refused.md`, B-991, TESTING T542. Unit tests run; games, tables and the game page checked on an Android 14 TV.
- Open: team page, player page and top scorers on a device. The league page still says "No games today." when the service does not answer.
- T-663, B-990 and T541 are used by another branch. Next free: T-665, B-992, TESTING T543.

## UPDATE 2026-12-28 - website guides `quick-start-tv` and `best-setup`

- Website sources: branch `claude/adoring-einstein-fcc5a7` (contains `website/iptv-guides-phone-pc`, based on `gh-pages`). `python3 _src/build.py`
  passes (340 pages). Published on `gh-pages` as 157660b0 with the maintainer's approval; the Pages deployment succeeded.
- New page `best-setup`: recommended setup in ten steps, ten languages. `add-playlist` links to it. Looked at in Chromium (German, Arabic, English at
  phone width). `quick-start-pc`: bullet of step 7 and the `adb` command were shown with raw signs, fixed.
- `quick-start-pc` rewritten on the website branch: the normal way on the TV with the remote, no PC and no emulator (maintainer's correction). Renamed to
  `quick-start-tv` on the maintainer's request; the old address forwards. Published on `gh-pages` as 6e474c5b.
- Open: picture of the 404 message (now step 6); native-speaker check; device check of the steps, the
  country options and the menu paths of `best-setup`.
- Found, not changed: `DictPt6.kt` has a Spanish text for "Show and hide categories"; the live sync texts in `DriveUi.kt` are English in every language.
- No app code changed. Next free IDs unchanged: T-663, B-990, TESTING T541.

## UPDATE 2026-12-27 - T-662 README for 1.6, branch `claude/funny-darwin-f541uj`

- README text and screenshots updated from the website. No app code changed. Pull request into `dev`.
- Next free: T-663, B-990, TESTING T541.

## UPDATE 2026-12-27 - T-661 Kids hub stays empty while the lists load (branch fix/kids-age-ratings-wait, from dev)

- `docs/tasks/T-661-kids-ratings-before-list-tails.md`, B-989, TESTING T540. 4,843 unit tests, 0 failed, 3 skipped; debug build passed; not device tested.
- Open: needs the maintainer's approval (visible order of loading). The empty page still says there are no kids titles while
  ratings are pending.

## UPDATE 2026-12-26 - T-658 phone remote at normal size, branch `claude/brave-albattani-sgaa64` (PR #577)

- T-506 shrinking removed. B-786, TESTING T537. Looked at in Chromium with a stand-in page only. **Not device tested.**
- Next free: T-659, B-987, TESTING T538.

## UPDATE 2026-12-26 - T-657 relay script addresses as HLS, branch `claude/brave-albattani-sgaa64`

- `proxy5.php?src=….m3u8` is opened as HLS (iptv-org `ron.m3u`). B-986, TESTING T536, task file `T-657-relay-script-hls.md`.
- Run here: `HlsLogicTest` on a standalone Kotlin JVM build; no Android compile, no full test run. **Not device tested.**
- Open: which channels the reporter means; `.htm` and `/manifest` entries of the list are not covered.
- Next free: T-658, B-987, TESTING T537.

## UPDATE 2026-12-26 - T-660 4K TV with Full HD menus (branch fix/4k-panel-on-1080p-tv, from dev)

- `docs/tasks/T-660-4k-panel-full-hd-menus.md`, B-988, TESTING T539. Unit tests and debug build passed; 1080p emulator unchanged. A 4K TV shows "4K screen" (release 1.6 there: "Full HD screen"); 4K playback not tried.
- Open: test on a 4K TV (can the app read `sys.display-size`, does 4K play), maintainer approval for the visible effect.
- Next free: T-661, B-989, TESTING T540.

## UPDATE 2026-12-26 - release 1.6 prepared, branch `claude/release-1.6` (from `dev` ac1244da)

- `versionName` 1.6, `versionCode` 25, CHANGELOG `## 1.6`, `docs/release-notes/v1.6.md` (highlights 269 of 300 characters).
  T-367 is listed under 1.5.8 but was not in the published 1.5.8; it is noted under 1.6. Row T-478 added to `docs/WEBSITE.md`.
- Run here: `testDebugUnitTest` 4,842 tests, 0 failed, 3 skipped; `assembleDebug` and `assembleBench` succeeded (local key, not the
  release key). behaviour-check 2362 markers, 0 missing; ui-check, focus-check, untranslated-check and protected-check clean;
  check-release-notes no errors. Android Lint not run. Nothing device tested.
- Build machine only: JDK 25 (Gradle daemon toolchain), heap 6 GB for `assembleBench` (2 GB in `gradle.properties` ran out of
  memory in `compileBenchKotlin`), a Maven Central mirror because of HTTP 429. No project file changed for this.
- Pre-release check: 33 errors, 48 warnings. 32 translation errors are words that are the same in the target language; the secret
  hit is a diagnostic text in `StalkerLink.kt` and prose in `docs/audit/stage-3-stored-data.md`. Judged false positives, the
  maintainer decides.
- Known, not changed: German text in `docs/redesign/` and other documents already on `dev` (CLAUDE.md section 4); no in-app
  "What's new" popup entry since 1.5.1.
- Website: 52 open rows, `gh-pages` not published.
- Next: maintainer's okay, then the parent session opens the pull requests `claude/release-1.6` into `dev`, then `dev` into `main`.

## UPDATE 2026-12-26 - T-655 phone remote "API keys", branch `claude/t655-remote-api-keys` (release 1.6)

- The TV opens its API keys page, the phone keeps its code, one code while the remote runs. B-980, TESTING T530, task file
  `T-655-remote-api-keys.md`. 4,834 tests, 0 failed; debug build ok; check scripts clean. The QR code of the remote carries no code; the phone asks once per app start. **Not device tested.** Next: device steps.
- Open: "Stalker portal and more" on the remote still asks for the code on each form (T-326a: the code is typed). Maintainer decides.
- Next free: T-656, B-981, TESTING T531.
## UPDATE 2026-12-26 - T-656 settings tabs and "more tabs" arrows, branch `claude/t656-settings-tabs`

- General, Audio & subtitles, Live TV & guide, Playlists and API keys have tabs; trailers have one; arrows beside tab rows that do
  not fit. B-985, TESTING T535, task file `T-656-settings-tabs.md`.
- 4,834 tests, 0 failed; debug build ok; check scripts clean. **Not device tested.** Next: device steps of the task file.

## UPDATE 2026-12-26 - T-654 TheSportsDB without pictures, rounds on the league page (B-979, T529)

- Done: see `docs/tasks/T-654-sportsdb-pictures-and-rounds.md`. Not device tested.
- Open: maintainer decision on a TheSportsDB subscription (terms).
- Next free: T-655, B-980, TESTING T530.

## UPDATE 2026-12-26 - T-653 player keys without the ring, branch `claude/t639-phone-forward`

- Cursor = filled key; ring only with "Outline only". TESTING T528. **Not device tested.**
- IDs renumbered when dev was merged (dev took T-647, B-973, T523); older commit messages keep the old task IDs.
- Next free: T-654, B-979, TESTING T529.

## UPDATE 2026-12-26 - T-652 hide prefixes before titles, branch `claude/t639-phone-forward`

- Display only, off by default, own prefixes. B-978, TESTING T527, task file `T-652-hide-title-prefixes.md`.
- **Not device tested.** Open: player and TV guide still show the full name (maintainer decides).

## UPDATE 2026-12-26 - T-651 title page scroll and "Language" icon, branch `claude/t639-phone-forward`

- Button row, seasons and sections scroll at once; "Language" is an icon button on TV. B-977, TESTING T526. **Not device tested.**

## UPDATE 2026-12-26 - T-649 channel search filters and T-650 Sports Hub icon, branch `claude/t639-phone-forward`

- "Categories only" / "Catch-up only", lower field; menu icon of the Sports Hub is a cup. B-975, B-976, TESTING T525.
- 4,806 tests, 0 failed; debug build ok. **Not device tested.** Next: device steps of T-649; maintainer decides on cleaning titles.

## UPDATE 2026-12-26 - T-648 the phone page follows to the content choice, branch `claude/t639-phone-forward`

- Waiting page after `/send`, `GET /send/status`, one handover per sent playlist. B-974, TESTING T524, task file
  `T-648-phone-follows-content-choice.md`.
- 4,800 tests, 0 failed; debug build ok; check scripts clean. **Not device tested.** Next: device steps of the task file.
- Open, unverified: a playlist added from the remote page while a list is shown may wait for a content question no screen shows.

## UPDATE 2026-12-26 - T-647 TheSportsDB and CFL in the Sports Hub (B-973, T523)

- Built on dev, branch claude/focused-johnson-uuk7fk. Not device tested.
- Open: terms of TheSportsDB and CFL not read (an app-store release may need a paid key, unverified); translations not checked by native speakers; website row in docs/WEBSITE.md (release).
- Next free: T-648, B-974, TESTING T524.

## UPDATE 2026-12-26 - T-646 subtitle search term can be changed (issue #557), branch `claude/wonderful-maxwell-0texe7`

- Field above the hits of "Search subtitles online". B-972, TESTING T522, task file `T-646-subtitle-search-term.md`.
- `SubSearchLogicTest` 20/20 with kotlinc. `SubSearchUi.kt` **not compiled**, not device tested. Next: CI and device steps of B-972.
- Issue #558, decisions proposed to the maintainer (nothing built, nothing posted on the issue): A yes (two requests, pages committed in
  order, back to one after 429 or no answer; measure before and after). B deferred until A is measured. C1 yes, first (weekly retry, only
  marked channels, capped per run, stops when playback starts). C2 no (recent channels have played anyway, a probe uses the connection).
- Next free: T-647, B-973, TESTING T523.

## UPDATE 2026-12-25 - T-644 trending titles also in English, branch `fix/T-644-trending-english`

- TMDB is asked for German and English titles (12 requests instead of 6). B-969, TESTING T519.
- 4,780 tests, 0 failed. **Not tested with real TMDB answers or on a device.** Next: review by the maintainer.
## UPDATE 2026-12-25 - T-645 trending rows use the title index, branch `feat/T-645-popular-from-index`

- Trending titles that only the title index of a Stalker portal knows join the list in a calm moment. B-970, TESTING T520.
- 4,783 tests, 0 failed; emulator tested. **Not device tested.** Next: review by the maintainer (visible change).

## UPDATE 2026-12-26 - T-642 trailers off for new installs, branch `claude/trailer-defaults-off`

- Defaults off; existing installs keep trailers on once (`TrailerDefaultLogic`). B-967, TESTING T517. Task file `T-642-trailer-defaults.md`.
- Part 2 done in T-643. Open: device test of B-967.
## UPDATE 2026-12-26 - T-643 "Trailer" in the Home card menu, branch `claude/trailer-long-ok-menu`

- Long OK on a Home title opens the card menu; last entry "Trailer" plays its trailer in the big preview. B-968, TESTING T518, task file `T-643-trailer-card-menu.md`.
- Open: device test of B-968 and B-967 (T-642, PR #563); warm-up now runs for every TMDB device (memory, see task file).

## UPDATE 2026-12-25 - T-641 Live TV has a cursor after Back, branch `fix/T-641-live-home-cursor`

- When the shown page has no row for the channel, the cursor goes to the first card of Home or to the shown category. B-966, TESTING T516.
- 4,772 tests, 0 failed; emulator tested. **Not device tested.** Next: review by the maintainer.
- `LiveMergeLogicTest.theRaceLosesChangesWithoutTheComparison` (T-559) failed once on a busy computer and passed on the rerun: it needs a chance collision of two threads.

## UPDATE 2026-12-25 - T-639 only a channel that plays enters the history, branch `fix/T-639-live-history`

- Written when the player is ready, not when the channel is opened; Back still returns to a failed channel. B-964, TESTING T514.
- 4,767 tests, 0 failed; emulator tested. **Not device tested.** Next: review by the maintainer (player code).
## UPDATE 2026-12-25 - T-640 genre rows of Live TV > Home grouped, branch `fix/T-640-live-home-rows`

- HD, FHD and 4K of a channel are one card, grouped before the row is cut. B-965, TESTING T515.
- 4,763 tests, 0 failed; emulator tested. **Not device tested.** Next: review by the maintainer (visible change).

## UPDATE 2026-12-25 - T-636 first trailer holds the screen, branch `fix/trailer-freeze`

- The web player is prepared at a quiet moment; automatic trailers wait for one second without a key. B-971, TESTING T521. Measurements in the task file.
- Open: about 0.3 s once per start when YouTube's player draws its first picture. Next: review and merge into `dev` by the maintainer.
## UPDATE 2026-12-25 - T-637 title sort per category, branch `claude/t637-sort-per-category` (from dev)

- The sort button above the posters sorts one category only; the quick settings set the default. Task file, B-962, TESTING T512.
- 4,749 tests, 0 failed, 3 skipped; debug build ok; check scripts clean. **Not device tested.** Next: device test, merge into `dev`.

## UPDATE 2026-12-25 - T-633 small usability points (issue #526), branch `fix/T-633-small-usability-points`

- All seven approved points and the line of the current time behind the "no guide data" panel (T-630). B-953 to B-957, TESTING T508.
- 4,736 tests, 0 failed; emulator tested; "Live TV" row, "Trending" and "Undo" also on a Shield. Next: review and merge into `dev` by the maintainer.

## UPDATE 2026-12-25 - T-527 Live TV rewind up to 4 hours (issue #495), branch `claude/t527-live-rewind-4h`

- The old branch `claude/admiring-brahmagupta-m0avih` merged into `dev` and reviewed again; details and decisions in the plan file. Behaviour B-948 to B-952, TESTING T503 to T507.
- **Not device tested.** Next: device tests (plan file), pull request into `dev` by the coordinating session.

## UPDATE 2026-12-25 - issues for 1.6 and contributor PRs #534 to #543

- In `dev`, none device tested: T-628 (#507, own User-Agent), T-630 (#525, TV guide without data), T-631 (#513, hide episode pictures), T-632 (#512, "New" channels). Each has its task file.
- #526 is done by a contributor (T-629 cancelled). #510 stays open.
- Taken in: #534, #535, #536 (fixes) and #538, #539, #541, #543 (tests).
- Still open for 1.6: more points from the maintainer, then release preparation. #515 and #528 are not closed yet.

## UPDATE 2026-12-25 - after the audit merge: PRs #516, #518, #520, #522, #524, #527 taken into dev

- The audit branch is in `dev` (#532). Then the six pull requests above, renumbered where `dev` had the number already: B-935, TESTING T492 to T497.
- Decided by the maintainer: the next release is **1.6**; 1.5.9 is skipped. More points come from the maintainer before the release.
- Not taken: #515 (1.5.9) and #528 (already solved by T-548). After 1.6: dependency updates #529, #530, #531.
- **For the 1.6 release notes:** automatic deletion of downloads (T-478) starts working; whoever set 14, 30 or 90 days loses older finished downloads.
- Next free: B-936, TESTING T498.

## UPDATE 2026-12-25 - open audit points, packages 1 and 2 (branch claude/amazing-hamilton-vmsji1)

- Done and merged, one session each: T-612 to T-626 (task files in `docs/tasks/`). Approved by the maintainer.
- 4,609 tests, 0 failed, 3 skipped; debug and release build ok; behaviour, ui, focus and untranslated checks clean.
  Against the audit branch, protected-check lists one new route (`POST /edit/delete`) and one manifest entry (T-624).
- **Nothing device tested.** Not in `dev`; no pull request.
- Running: T-627, speed comparison `main` against this branch on the maintainer's Fire TV stick.
- Open: the other audit plans (T-564) and small findings. Maintainer decision pending: own TV guide address in the file
  backup with playlists (T-625).

## App audit of 24 December 2026 (finished)

- Branch `audit/night-2026-12-24`: T-540 to T-610 merged, 4,521 tests, 0 failed; not device tested, not in `dev`.
- Next step: device tests and decisions in `docs/audit/FINAL-REPORT-2026-12-24.md`, then one pull request into `dev`.

## UPDATE 2026-12-24 - audit, second run, handed over (branch audit/night-2026-12-24, from dev)

- **Continue with `docs/audit/HANDOFF.md`.** State and all tasks: `docs/audit/AUDIT-STATE.md`.
- Done in code: the 17 tasks left open by the first run. Stages 7 and 11 to 13 read. 4,163 tests, 0 failed, 2 skipped, debug build ok, check scripts clean (11ddf6c0). **Nothing device tested.**
- T-575 recordings: end, storage, awake, names (B-855, TESTING T455): done in code, 4,177 tests, 0 failed. Open: device test, first a recording with the TV switched off. For the maintainer: S7-03, S7-13, service type of S7-09.
- T-587 (B-867, TESTING T467): metadata answers read off the main thread, requests end with the title, OMDb asked less, maps with limits, genre index written through. Open: device test, time on the main thread not measured; S11-03 (b, c) stay proposals.
- T-583 (B-863, TESTING T463): dead keys in Search repaired, the cursor stays on its title when the portal adds hits, a cancelled portal search can run again, less repeated work per step of a portal search. Open: every device step of B-863; in the memory mode the search index is still made again after every step; proposal for Up on the number row without suggestions.
- T-578 (B-858, TESTING T458): Home computes once at a time, no work for hidden pages, no lists of the earlier playlist. Open: every device step of B-858, the effect is not measured.
- T-580 (B-860, TESTING T460): playlist list stored in the background, reload and language choice carried out, "Cancel" ends portal requests, identifier per playlist, leftover files removed. Open: device test; S4-13 in `ProviderInfo.kt`, `Catchup.kt`, `Epg.kt`; the language choice frees no memory before it reads (finding).
- T-590 Menu key, menus, header tab, language change (B-870, TESTING T470): done in code. Open: device test, first holding the Menu key in "Continue watching". Left over: cursor of the reminder card (`LiveTab.kt:1026`), number format in `RatingBadge` (`Components.kt:188`).
- T-584 (B-864, TESTING T464): the programme search leaves out channels that were empty or failed a moment ago, so later channels are asked too; a search ends when typing goes on. Open: every device step of B-864; the search in the key file of the database mode still runs to its end.
- T-579 (B-859, TESTING T459): channel cards and live billboard follow the time and the guide, billboard fades reach their end, Favorites builds its channel cards per row, no memory for a baked picture no longer ends the app. Open: every device step of B-859, the effect is not measured; "Move to top" for favorite movies and series from a far row is not checked.
- T-581 (B-861, TESTING T461): a damaged playlist database is built again in the background from the stored list, the portal title index needs less memory, reading and writing. Open: every device step of B-861; nothing measured on a device.
- T-586 (B-866, TESTING T466): a missing or broken WebView package ends the trailer, not the app; automatic trailers pause for 10 minutes after a failure. Open: device test with the WebView package switched off.
- T-589 (B-869, TESTING T469): a list added during an MDBList refresh is read after it, a removed one is not written back, the key is decrypted off the main thread, old loaded episodes leave the memory, counts of former favorites are forgotten. Open: proposal for the bell notice (S11-25), `LazySeries.clear()` and `Mem.trim` not wired, device test.
- T-585 (B-865, TESTING T465): Discover ranks with prepared genre lists, "Next" asks only for the names it needs, the pool is freed on leaving; the smart categories hold no earlier Home data. Open: every device step of B-865, the effect is not measured on a device; memory left in `PreviewRow.kt` and after a playlist change until Home is shown (see the task file).
- T-576 player: recording after a zap, return to the live buffer, long source list, "Open externally", timers after Home (B-856, TESTING T456): done in code. Open: device test, first "Record" right after a zap on a portal.
- T-588 (B-868, TESTING T468): cursor on the person page, after "Jump to episode", after Back and with new sections; "loading info" ends; MDBList asked once; less repeated work on the open page. Open: every device step of B-868, the effect is not measured.
- T-591 phone pages, phone server, "Connect VPN" (B-871, TESTING T471): done in code. Open: device test, first two deletions in a row on the phone. Pull request 381 needs a new version: its connection limit is replaced, the six digits and the refusal of other sites are still open. S15-08 waits for a decision.
- T-577 screens around the player: channel list follows the time, archive panel spares requests, cursor in guide, recent channels and favorites, multi view keeps the screen on (B-857, TESTING T457): done in code. Open: device test; last favorite removed through the menu when own channel lists exist.
- Open: T-576 to T-590 not started; stages 14 to 22; final review and report.
- Next free: T-591, B-871, TESTING T471.
- T-595 list import, private titles in imported lists, phone sports list (B-875, TESTING T475): done in code. Open: device test, first a wrong file after a good import. The phone and the TV still use two live list objects (S17-02).
- T-593 (B-873, TESTING T473): hub, Home and notifications share one channel search, games past midnight, no channel of an earlier list in memory. Open: every device step of B-873; nothing measured on a device; S17-02 and S17-04 (`RemoteMore.kt`); S17-09 and S17-10 are proposals for the maintainer; the limits in the task file.
- T-592 (B-872, TESTING T472): moving downloads belongs to the app and never deletes under an open engine; one folder id at the target; "Retry" keeps the part; reading after the start in the background. Plans in the task file, need a decision: S16-02 (queue goes on after a start) and S16-09 (downloads per profile).
- T-596 (audit W-01, "No Treffer" in the empty search): done and merged into `audit/night-2026-12-24`. Not device tested.
- T-594 (B-874, TESTING T474): S18-01, 02, 03, 04, 08, 09, 10, 11 fixed; unit tests and debug build green, not device tested. S18-05, 06, 07 open.
- T-598 (settings pages) done on `audit/night-2026-12-24-t598`; not device tested. Open: rows in `SettingsExtra.kt` lose the cursor (S14-06), S14-09, S11-24 rest.
- T-597 (B-877, T477): S16-13/14/15/18/19/20/21, S15-05 and S2-17 done in code, not device tested. Open: S16-19 last-position case (`SettingsHub.kt`), `reapplyLanguages`.
- T-603 (B-883, TESTING T483): S18-05, S18-07 and S18-06 in its files, lost cursor on Live; unit tests and debug build green, not device tested.
- T-602 (B-882, TESTING T482): S15-06, 12, 13, 14, 18, S1-13, 17 done; unit tests and debug build green, not device tested. T-585 point left out.
- T-600 (guide identifier, reminders) done on `audit/night-2026-12-24-t600`; not device tested. S8-30 left open, S8-22 needs no change.
- T-599 (B-879, T479): S4-06, S4-07 (stream limit) and S4-17 (note) done in code, not device tested. Open proposals: S4-07 after "429" (B-822), S4-11 streamed channel reading.
- T-608: code without a caller removed (no register entry, no TESTING row; not device tested).
- T-609: `TECH-DEBT.md` and `ARCHITECTURE.md` brought up to date (documents only).
- T-604 (B-884, TESTING T484): download list does less work; not device tested.
- T-605 (B-885, TESTING T485): category and browse pages do less work, S4-23 left out; not device tested.
- T-606 (B-886, TESTING T486): less memory and main-thread work, S1-11 left out; not device tested.
- T-601 (B-881, TESTING T481): windows keep the cursor and give it back, four smaller cursor points, paused reconnect, S8-28. Open: device test; S21-08.
- T-607 (tests and tools): done on `audit/night-2026-12-24-t607`; no app code changed. Open: settings files a backup does not carry (see the task file), stage size limit.
- T-610 done (branch `audit/night-2026-12-24-t610`), device test open (B-890).

## UPDATE 2026-12-24 - audit night run (branch audit/night-2026-12-24, from dev)

- Report: `docs/audit/NIGHT-REPORT-2026-12-24.md`. State, decisions and open tasks: `docs/audit/AUDIT-STATE.md`. Findings: `docs/audit/stage-*.md`.
- Done in code, one commit each: T-540 to T-543, T-547, T-548, T-550 to T-552, T-554, T-556 to T-558, T-565, T-566, T-570, T-574.
- Checks on the merged state: 3,994 tests, 0 failed, 2 skipped; debug build ok; all check scripts clean. **Nothing device tested.**
- Waits for the maintainer: 18 decisions in `docs/tasks/T-564-plans-from-the-audit.md`; the device tests in the report; a pull request into `dev`.
- Not started: T-544 to T-546, T-549, T-553, T-555, T-559 to T-563, T-567 to T-569, T-571 to T-573. Not read: stages 7 and 11 to 21.
- To continue: `/app-audit night` goes on from the state file.
- Next free: T-575, B-855, TESTING T455.
## UPDATE 2026-12-24 - T-539 Matching names with Arabic letters (branch fix/373-arabic-title-matching, from dev)

- Issue #373 point 3, asked for by the maintainer. `docs/tasks/T-539-arabic-title-matching.md`, B-935, TESTING T497.
- Done in code and unit tested. Run once on an Android TV: 1,463 more titles found, no existing match changed; numbers and the wrong matches seen are in the task file. Not tried on a Fire TV.
- Next free: T-540, B-822, TESTING T427.

## UPDATE 2026-12-23 - issues from #466 on, T-528 and T-529 (branch claude/issues-478-479-xtream)

- The fix announced on #478 and #479 was only on `claude/inspiring-meitner-76e6jm` (as T-390, T-391) and not in `dev`. Brought over with new numbers: T-528 (#479, B-810, TESTING T415), T-529 (#478, B-811, TESTING T416).
- #473: no cause found in the code for the title the reporter named; waiting for their answer. #504: Stalker portal answers HTTP 520; waiting for their answer.
- Seen while reading, not changed (player core, needs a plan): automatic retries on a Stalker title reuse the first play address, although a portal's address is valid only briefly. "Try again" (T-489) asks for a new one.
- #495 (live rewind) is worked on as T-527 on `claude/admiring-brahmagupta-m0avih`.
- Not checked: device, a real provider. Next free: T-530, B-812, TESTING T417 (T-527 and B-802 to B-805 are used on the live rewind branch).
## UPDATE 2026-12-24 - T-532 Live TV fallback channels and faster switching (branch claude/optimistic-ramanujan-g2vsc4, PR #509 into dev)

- Done: switch on failed start (10 s or 3 attempts) and on a 5 s hang, own fallback channels (channel menu, new file `ipvio_fallbacks`), only with "Live TV: other quality on stutter". Task file `T-532-live-tv-fallback-channels.md`.
- Ran without Gradle: `LiveFallbackLogicTest` (passed), behaviour, UI, focus and untranslated checks. Not built, not device tested (B-814). DESIGN.md section 8 checklist not gone through.
- Open: CI result of PR #509, device test, website row in `docs/WEBSITE.md`.
- Renumbered when merged (T-528 was also used for #479): T-532, B-814, TESTING T419. Next free: T-533, B-815, TESTING T420.

## UPDATE 2026-12-23 - T-526 issue #500 profiles share watch data (branch claude/adoring-edison-kbypbm, from dev)

- Cause from the code: the start picker changed the profile without a restart while the stores could still hold the previous one. Fix: it restarts for another profile. Task file `T-526-issue-500-profile-picker-leak.md`, B-801, TESTING T408.
- Not compiled, not device tested. No pull request yet.
- Next free: T-527, B-802, TESTING T409.

## UPDATE 2026-12-23 - website rule (CLAUDE.md section 20)

- New: `docs/WEBSITE.md` lists what the website (`gh-pages`) still needs; line in the pull request template; warning in the pre-release check. Docs and check script only, no app code.
- Open: the rows in `docs/WEBSITE.md`, to be written and published with the next release.

## UPDATE 2026-12-23 - performance audit (T-524, T-525, T-513 to T-519), ready for dev (branch claude/perf-audit-implementation)

- Done, one commit each: billboard stills and preview shades (T-524, B-799), TV guide (T-525, B-794), sports alert rounds (T-513, B-795), detail page layer (T-514, B-796), guide empty answers (T-515, B-797), Live TV genres in one pass (T-516), sports feed collected (T-517), programme search (T-518), channel index (T-519, B-800). Then corrected for the maintainer's rule "no change to notice except much faster".
- Renumbered because `dev` had taken the numbers: T-511 -> T-524, T-512 -> T-525, B-793 -> B-799, B-798 -> B-800, TESTING T286 -> T407. Older commit messages and the raw files under `docs/quality/` keep the old numbers.
- `dev` (e05f7cd) and the device test branch `claude/vibrant-thompson-13itkw` are merged in.
- Device (one run, Fire TV AFTKM, `docs/quality/fire-tv-gpu-sweep-2026-12-23-2114`): Home with the Live TV row clearly cheaper, see T-524; other findings in the task files. Detail page look and sports notifications not checked on the device.
- Plans only, waiting for approval: T-520 (list identity), T-521 (Home parts), T-522 (import, needs T-342d first), T-523 (metadata in SQLite).
- With `dev` merged: Gradle `testDebugUnitTest assembleDebug` in the cloud session 3,780 tests, 0 failed, 2 skipped; behaviour, ui, focus, untranslated, protected and english checks clean.
- No pull request from this session; the maintainer's other session opens it.
- Next free: T-526, B-801, TESTING T408.

## UPDATE 2026-12-23 - T-511 Rolling refresh of the TMDB data (branch feat/T-511-metadata-rolling-refresh, from dev)

- Plan of T-226 approved by the maintainer on issue #477. `docs/tasks/T-511-metadata-rolling-refresh.md`, B-798, TESTING T406.
- Done in code, unit tested; the daily refresh tried against TMDB on an Android TV 11 device. Not tried: 404, the drop of titles that left the list, database mode, Stalker.
- IDs above those of the open pull requests #489 to #493 to avoid a clash.
- Next free: T-512, B-799, TESTING T407.

## UPDATE 2026-12-23 - pull requests #489, #491, #492, #493 merged into redesign for dev

- T-488, T-508, T-509, T-510 by an outside contributor, conflicts only in CHANGELOG and the behaviour register, both sides kept.
- Added in review: in the rewind buffer a connection that breaks during the repeat after a 403 waits as usual before the next request (`LiveTap.kt`, `LiveTapRepeatTest`).
- Not device tested. T-508 is not proven for the provider of issue #478. Next free: T-511, B-793.

## UPDATE 2026-12-23 - feedback round 3 (H1 to H16) goes into dev

- T-490 to T-507 are on `redesign` with the state of `dev` merged in. The maintainer asked for the merge into `dev`.
- Open: device tests (steps in the behaviour register, B-640 to B-788). Next free: T-508, B-797.

## UPDATE 2026-12-23 - T-505 phone remote area buttons (branch redesign)

- Done: the five area buttons of the phone remote wrap into two rows (`.qn` in `RemoteLogic.kt`); no cut name in the 16 languages at 320 and 390 px (Chromium, mock TV). Task `docs/tasks/T-505-phone-area-buttons.md`.
- 3710 tests, 0 failures, debug build ok. Not run: device. Next free: T-506, B-790.

## UPDATE 2026-12-23 - T-504 large text (branch redesign, feedback H15)

- Done: cards and rows with a fixed height grow with the text size (B-780). Task `docs/tasks/T-504-large-text-rows.md`.
- 3703 tests, 0 failures, debug build ok. Not run: device.
- Feedback round 3 is done in code; open are the maintainer's device tests. Next free: T-505, B-790.

## UPDATE 2026-12-23 - T-487 issue forms and issue helper (branch claude/t-487-issue-forms-helper)

- `.github/` and docs only, no app code: two issue forms, `issue-helper.yml` with two scripts. See `docs/tasks/T-487-issue-forms-and-helper.md`.
- Ran: 18 script tests, actionlint, a local trial on two issues. Not run: the workflow on GitHub (it works only from `main`, so after the next release).
- Open: maintainer adds the secret `CLAUDE_CODE_OAUTH_TOKEN`; dry run after the release. T-486 (Windows plan) waits on its own branch. Next free: T-488.

## UPDATE 2026-12-23 - T-382 phone remote: now card, tracks, quick start bar, touchpad (on `dev`)

- Done in code (B-635): files listed in `docs/tasks/T-382-*.md`. `PlayerScreen.kt` changed by a few lines (running id, remember a track picked on the phone).
- Tests: 28/28 (`RemoteNowLogicTest`, `RemoteLogicTest`) with kotlinc; phone page checked in Chromium against a mock TV. CI "Build APK" green on 08458bb (unit tests and debug build). Not run: device.
- Open: device test B-635. Ideas not taken up: phone keyboard for TV text fields, sleep timer; the area buttons "TV guide" and "Sports Hub" are cut off on narrow phones.

## UPDATE 2026-12-23 - T-276g to j: dev with #484 and #485 merged (branch claude/t276f-anime-hub)

- `origin/dev` (b905d4ff) merged. `Backup.kt` uses `SyncLogic.exportable` (T-482) in place of the own filter of T-276h: it leaves out the parental PIN and the consent keys of the smart categories.
- New numbers, because `dev` had published the old ones: Kids hub B-634 (was B-630), TESTING T283 (was T280) and T284 (was T281).
- Not checked: device. Next free: T-486, B-635, TESTING T286 (T-485 and T285 are the full performance test).

## UPDATE 2026-12-23 - T-276g to j: dev with the redesign merged (branch claude/t276f-anime-hub)

- `origin/dev` (fe846a60, redesign PR #480) merged. New register numbers, because the redesign uses B-454 to B-457: Kids hub B-634, marks B-631, hidden titles B-632, setup line B-633; TESTING T282 to T284 (T279 is the help QR code, T-481).
- Adapted to the new design: PIN and consent windows use `AppDialog` / `AskDialog`; hints sit in `SettingBox`; the button "Categories" is the last blue key of the title page (`DetailButtonLogic`); the studio page "Menu" lists "Kids" only while the hub is on; settings search finds "Kids hub"; quick settings of the Kids hub carry its own name.
- Checks: Gradle `testDebugUnitTest assembleDebug` green: 3,610 tests, 0 failed, 2 skipped; ui, focus, untranslated, behaviour and protected checks clean. Not checked: device, screenshots, live TMDB.
- Next: maintainer device test.

## UPDATE 2026-12-22 - T-276g Kids hub done in code (branch claude/t276f-anime-hub)

- `origin/dev` (bf14d3a) merged, no conflict. Kids hub with age setting, own consent, B-634, TESTING T282.
- Deviation: no TMDB certification filter for movies; one rating request per suitable title (see the plan, section 14).
- Checks: `testDebugUnitTest assembleDebug` green; behaviour, ui, protected checks clean; focus check only the old finding; english check lists the German translation keys. Not checked: live TMDB, device.
- T-276h done in code as well (B-631, TESTING T283). T-276i done in code (B-632, TESTING T284). T-276j: setup line done (B-633); pure logic measured; **open:** device measurement, live TMDB check, device tests B-453 to B-633, translation review.

## UPDATE 2026-12-22 - T-276 rest of the plan, scheduled (branch claude/t276f-anime-hub)

- Maintainer: finish T-276g, h, i and j without further questions, on this branch; push only, no pull request, no merge.
- Maintainer: the backup carries the smart category switches and marks, but never the consent to TMDB requests; after a restore the app asks again.
- Start: 23 Dec 2026, 01:00 Europe/Berlin (scheduled task in the session). Nothing of T-276g is changed yet.
- Before T-276g: merge `origin/dev` into the branch (no force push); keep both sides in this file. T-276f is in `dev` (PR #476, bf14d3a4) without commit 5ca8722. Five more pull requests (#467, #469 to #472) touch MainActivity, SettingsHub, Sidebar and SearchScreen among others.
- Already used in `dev`: B-442, B-444, B-446, B-448, B-450 to B-453 and TESTING rows T252, T253, T270 to T275. Check for free numbers first. `dev` as tested by the other session: 3,251 unit tests, 0 failed, 2 skipped; not device tested.
## UPDATE 2026-12-23 - T-483 Functions, how-to, FAQ, troubleshooting (branch claude/t483-user-guides, from claude/t381-help-qr)

- Done: `docs/FUNCTIONS.md`, `docs/HOW-TO.md`, `docs/TROUBLESHOOTING.md` (new), `docs/FAQ.md` (extended), checked against the redesign. App: series label of the search (`DictT483.kt`).
- Tests: Gradle 3612, 0 failed, 2 skipped; debug build ok. **Not device tested** (B-630).
- Merge order: #484 (parental PIN, T-482) first, then this branch, which contains it. #482 is merged.
- Open: findings in `docs/tasks/T-483-functions-howto-faq.md` (color keys, "Memory", three website guides).

## UPDATE 2026-12-23 - T-482 No parental PIN in backups (branch claude/t482-backup-pin, from dev)

- Done: `Backup.exportText` leaves out the parental PIN check value (`SyncLogic.exportable`), for the file, the Wi-Fi transfer and the undo copies. Format unchanged, old backups restore as before.
- Tests: Gradle 3593, 0 failed, 2 skipped; debug build ok. **Not device tested** (B-629).
- T-481, B-628 and T279 belong to pull request #482.

## UPDATE 2026-12-23 - T-481 Help on the phone by QR code (branch claude/t381-help-qr; dev merged in)

- Renumbered from T-381 / B-440 / T250 (taken by genre detection on `dev`) to T-481 / B-628 / T279. The branch keeps its name.
- `origin/dev` with the redesign (T-479) merged; the QR code and the buttons fitted to the redesigned screens. Details, checks and device steps: `docs/tasks/T-481-help-qr-codes.md`.
- Checks after the merge: `HelpLinkLogicTest`, `DictT481Test` 17/17 and `AppWindowSourceTest` with kotlinc 2.0.21 outside Gradle (player, backup and portal constants stubbed); behaviour-check 0 missing, ui-check 0 over baseline, focus-check 0, untranslated-check 0, protected-check clean. english-check lists only German translation keys used as test inputs or matched texts.
- CI on pull request #482 (`e7d51c11`): the app compiles; 3610 tests, 1 failed (`SettingsSearchIndexTest.everyWordListIsTranslated`, search words of the Help setting without a dictionary row). Fixed in `DictT481.kt`; 12/12 of that test and `DictT481Test` outside Gradle. CI result of the fix: see the pull request.
- **Not device tested.**
- Open: the maintainer turns on GitHub Pages before the release; pull request #482 into `dev` is open, not merged.
- Next free: T-482, B-629, TESTING T280.

## UPDATE 2026-12-22 (10) - T-479 `dev` merged into `redesign`

- Done in code: merge of `origin/dev` (`bf14d3a4`). Task `docs/tasks/T-479-merge-dev-into-redesign.md`, B-615 to B-617, TESTING T278, CHANGELOG.
- The redesign's B-442, B-444, B-446, B-448, B-450 to B-453 are now B-620 to B-627 (`dev` had published those numbers). The entries below that come from `dev` keep theirs.
- Not run: device. Next: check of the main session, then the merge into `dev`. Next free: T-480, B-628, TESTING T279.

## UPDATE 2026-12-22 (9) - T-399 Live TV channel rows (branch redesign, feedback F3)

- Done in code. Task `docs/tasks/T-399-live-channel-rows.md`, B-467, CHANGELOG. 3278 tests, 0 failures. State of the feedback round: `docs/redesign/FEEDBACK-1.md`.
- Not run: device. Next: F4. Next free: T-400, B-468.

## UPDATE 2026-12-22 (8) - T-396 final check of the redesign (branch redesign, package 9b, the last one)

- Done in code. Task `docs/tasks/T-396-redesign-final-check.md`, B-461 to B-463, TESTING T259, CHANGELOG ordered. 3258 tests, 0 failures. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: the maintainer goes through `docs/redesign/TESTLISTE.md` and answers the open decisions at its end. No merge before that. Next free: T-397, B-464, TESTING T260.

## UPDATE 2026-12-22 (7) - T-395 clean-up and review of the redesign (branch redesign, package 9a)

- Done in code. Task `docs/tasks/T-395-redesign-cleanup-review.md`, TESTING T258, CHANGELOG. 3250 tests, 0 failures. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 9b (look at all pages together, test list `docs/redesign/TESTLISTE.md`). Next free: T-396, B-461, TESTING T259.

## UPDATE 2026-12-22 (6) - T-394 phone and tablet (branch redesign, package 8b)

- Done in code. Task `docs/tasks/T-394-phone-tablet-look.md`, B-459, B-460, TESTING T257, CHANGELOG. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 9 (final check, remove `LocalKeyLook`, test list). Next free: T-395, B-461, TESTING T258.

## UPDATE 2026-12-22 (5) - T-393 player bar, menus and overlays (branch redesign, package 8)

- Done in code, drawing and menu levels only. Task `docs/tasks/T-393-player-look.md`, B-457, B-458, TESTING T256, CHANGELOG. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 8b (phone and tablet). Next free: T-394, B-459, TESTING T257.

## UPDATE 2026-12-22 (4) - T-392 first setup and playlist import (branch redesign, package 7b)

- Done in code, load and stored data untouched; open parts are listed in the task. Task `docs/tasks/T-392-first-setup-import.md`, B-454 to B-456, TESTING T255, CHANGELOG. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 8 (player bar). Next free: T-393, B-457, TESTING T256.

## UPDATE 2026-12-22 (3) - T-391 search, TV guide, windows, loading, PIN pad (branch redesign, package 7a)

- Done in code. Task `docs/tasks/T-391-search-guide-windows.md`, B-624 to B-627, TESTING T254, CHANGELOG. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 7b (first start, playlist import). Next free: T-392, B-454, TESTING T255.

## UPDATE 2026-12-22 (2) - T-390 Sports Hub (branch redesign, package 6)

- Done in code: four areas, one filter, one game row, states, new look on every page of the hub. Task `docs/tasks/T-390-sports-hub.md`, B-447 to B-449, TESTING T277, CHANGELOG. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 7. Next free: T-391, B-450, TESTING T254.

## UPDATE 2026-12-22 - T-389 Boomer Mode (branch redesign, package 5)

- Done in code: T-384 merged; simple mode reworked, settings in the studio. Task `docs/tasks/T-389-boomer-mode.md`, B-622, TESTING T276, CHANGELOG. State of the redesign: `docs/redesign/STATUS.md`.
- Not run: device. Next: package 6 (Sports Hub). Next free: T-390, B-447, TESTING T253.

## UPDATE 2026-12-21 (22) - T-384 Boomer Mode can be left without a PIN (branch fix/boomer-restore-lockout, from dev)

- Done in code: new `BoomerExitLogic.kt` (pure), used by both exit gestures in `BoomerHome`. Task `docs/tasks/T-384-boomer-exit-without-pin.md`, B-441, TESTING T251, CHANGELOG.
- Checks: Gradle `testDebugUnitTest` green (all tests, `BoomerExitLogicTest` 2/2), so the app compiles; ui-check and english-check clean; behaviour-check 3 missing markers, all from earlier commits (`Mem.kt`, `LiveRecoverLogic.kt`, `PlayerScreen.kt`). Not run: device.
- Next: maintainer device test B-441, then a pull request into dev. Next free: T-385, B-442, TESTING T252.

## UPDATE 2026-12-22 - T-276f Anime hub (branch claude/t276f-anime-hub, on top of T-276d)

- Done in code: menu entry 14 "Anime" after Series, shown only while the hub is on; page like Movies with All / Movies / Series; own categories; settings switch that asks again (consent key `consentAnime`, at most 2,800 requests). `HUBS_READY` is gone; Kids lists are still not requested.
- Gradle `testDebugUnitTest --rerun-tasks`: 3,197 tests, 0 failed, 2 skipped; `assembleDebug` builds. Menu order expectations in `CoreLogicTest` and `DiscoverMenuLogicTest` now contain id 14.
- Not run: device (B-453). No live TMDB check of the anime lists.
- Next: T-276g (Kids hub): needs its own consent (`lists(kidsLists = true)`) and the age ratings.

## UPDATE 2026-12-22 - T-276d smart categories visible (branch claude/t276d-smartcat-ui, on top of T-276c)

- Done in code: rows on Movies, Series and Home (block `coll`), collections in "Categories", settings tab with consent dialog, 16 languages. Off by default.
- Hub lists are not requested yet (`SmartCatPrefsLogic.HUBS_READY`); T-276f must ask the user again before it sets this to true.
- Run with kotlinc: 62/62 (T-276a to d and `VodPageLogic`). Gradle `testDebugUnitTest`: 3,186 tests, 0 failed, 2 skipped; `assembleDebug` builds. Not run: device (B-451, B-452).
- Next: T-276f (Anime hub).

## UPDATE 2026-12-22 - T-276c smart categories, loading (branch claude/t276c-smartcat-fetch, on top of PR #474)

- Done in code: `SmartCatFetch.kt`, `SmartCatFetchLogic.kt`, `MetaRepo.discoverPage`, `Settings.lists()`; started after the genre detection in `MainActivity.kt`. It does nothing until the user agreed; that question comes in T-276d.
- Table `title_id` dropped: the genre detection already keeps the TMDB id per title. Age ratings move to T-276g.
- Tests: 48/48 with kotlinc (T-276a, b, c); loader run on a PC with stand-ins, also against live TMDB (75 requests). Not run: Gradle, device.
- Next: T-276d (collections in Categories, Movies, Series and Home; settings page with consent).

## UPDATE 2026-12-22 - T-276c, first part: quality gate on live TMDB data (branch claude/t276e-vod-page, PR #474)

- Done: page 1 of all lists checked; four keywords TMDB removed are replaced; Shoujo, Slice of life and School added; "Mind-bending" tested again and still left out (7 of 25).
- Tests: `CollectionRulesTest` 9/9 and `SmartCatLogicTest` 19/19 with kotlinc.
- Open in T-276c: loading in the app with consent, pause, continue, detection for titles without a TMDB id (`title_id`). PR #468 is in `dev` and merged into this branch.

## UPDATE 2026-12-22 - T-276e shared page for Movies and Series (branch claude/t276e-vod-page, on top of T-276b)

- Done in code, no visible change intended: the Movies and Series rows of `HomeScreen.kt` are the function `vodPage` with `VodPage`; row rules in `VodPageLogic.kt`.
- Tests: `VodPageLogicTest` 4/4 with kotlinc; old and new code compared on 7,680 input combinations. Not run: Gradle, Android compile, device.
- Open: device test B-450; `behaviour-check.sh` reports 3 markers already missing on `dev` (PR #468).
- Next: T-276c, needs PR #468 in `dev` and a real TMDB key.

## UPDATE 2026-12-22 - T-276b smart categories, storage (branch claude/t276b-smartcat-store, on top of T-276a)

- Done in code, not called anywhere yet: `SmartCatDbLogic.kt`, `SmartCatStore.kt` (`smartcat.db`), `SmartCatPrefsLogic.kt`, `SmartCatSettings.kt` (`ipvio_smartcat`), ADR 0012. Changed: `Profiles.SCOPED` has the new file.
- Tests: 40/40 with kotlinc (T-276a and b); statements run against a real SQLite on a PC. Not run: Gradle, full Android compile, device.
- Open: `behaviour-check.sh` reports 3 markers that are already missing on `dev` (PR #468).
- Next: T-276c needs PR #468 in `dev` and a real TMDB key. T-276d needs T-276c. Free to start now: T-276e. Table `title_id` of the plan is not built yet (T-276c).

## UPDATE 2026-12-22 - T-276a smart categories, logic (branch claude/t276a-smartcat-logic, contains the plan)

- Plan version 3 approved (issue #466, D13 to D15 as recommended): `docs/tasks/T-276-smart-categories-PLAN.md`.
- Done in code, not called anywhere yet: `CollectionRules.kt` (53 collections, Anime and Kids categories, TMDB list address), `SmartCatLogic.kt` (anime and kids rules, ages, marks, loading order).
- Tests: `CollectionRulesTest` 7/7, `SmartCatLogicTest` 19/19 with kotlinc. Not run: Gradle, Android compile, device.
- Open: series rules and current TMDB data are unchecked (quality gate in T-276c, needs a real key and PR #468).
- Next: T-276b (`smartcat.db`, settings store, ADR 0012).

## UPDATE 2026-12-21 - T-381 Genre detection counts only answered titles (branch fix/T-381-genre-detection-failures, from dev)

- Done: failed TMDB requests no longer count; retry with growing waits; index saved every 500 titles and in onStop. `docs/tasks/T-381-genre-detection-failed-requests.md`. Unit tests and build pass.
- Three stale markers of B-274 and B-396 are updated in a separate commit (they failed rule-checks on dev).
- Tried on an emulator and an Android TV 11 device (B-440). Open: a cut network or 429 on a real device.
- Next free: T-382, B-441, TESTING T251.

## UPDATE 2026-12-21 (22) - T-384, T-385, T-387: Stalker search and index, Xtream episode details (three branches from dev)

- T-384 (PR #469, `feat/T-384-portal-search-speedup`): portal search reads page 1 everywhere first, time left and countdown.
- T-385 (PR #470, `feat/T-385-title-index`, builds on #469): slow title index with delta updates from the list's title counts. 3153 unit tests green, emulator tested with the mock.
- T-387 (PR #471, `fix/T-387-xtream-episode-details`, issue #373 point 1): provider episode details where TMDB has none. 3127 unit tests green, emulator tested with the mock.
- All three need the maintainer's approval (protected areas) and a device test. `rule-checks` fails on 3 markers that are already missing on dev (Mem.kt, LiveRecoverLogic.kt, PlayerScreen.kt).
- Open: a removed Stalker title is not marked on its page (portals without `movie_id` support would give false alarms); issue #373 points 2 to 4; #346 and #347 need approval; #367 waits for the reporter.
- Next: T-386 (one Play button per language, planned, no code yet). Next free: T-388, B-447 (B-445 is kept for T-386).

## UPDATE 2026-12-21 - T-383 Discover picks on the TV home screen (branch feat/T-383-tv-recommendations, from dev)

- Done: switch "Recommendations on the TV home screen" (off by default), a preview channel with the Discover picks; `docs/tasks/T-383-tv-recommendations.md`. Tried on an Android TV 11 device with a third-party launcher (an earlier base).
- IDs: T-383, B-442, TESTING T252. T-381, T-382, B-440, B-441, T250, T251 are taken by local branches for genre detection.
- Next free: T-390, B-449, TESTING T254.

## UPDATE 2026-12-21 (21) - T-379f Match frame rate "Always" (branch claude/t377f-frame-rate-always, from claude/t377g-report-fixes)

- Done in code, **not compiled, not device tested**: new `FrameRateModeLogic.kt` (pure: mode, display mode pick, rate choice) and `DisplayRate.kt` (Android 12+ surface call with the always strategy, Android 6 to 11 preferred display mode, restore); `FrameRateProbe` uses them in Always (declared rate at the first frame, probe result), `PlaybackPrefs.fpsAlways` (new key `fps_always`), the setting is a three value choice in Settings > Player, Media3's strategy stays off in Always (`PlayerBuild`, `PlayerHandover`), kept-player signature, reset, `DisplayRate.restore` when the player screen closes; 3 rows in `DictT379.kt`.
- Tests: `FrameRateModeLogicTest` 12/12, `DictT379Test` 8/8 with kotlinc. Not run: Gradle, Android compile, device.
- Open: Fire TV and Google TV system behaviour unverified; a format change inside a stream (adaptive quality) is not re-applied (first frame and probe only); the display mode path is untested on any API 23 to 30 device; `Display.Mode` list of TV boxes may lack 50 Hz modes (then the report says "no matching mode").
- T-379 chain complete in code (a to g). Next free: T-380, B-439, TESTING T249.

## UPDATE 2026-12-21 - T-389, "Continue watching" on a series that was not opened yet (branch fix/T-389-resume-first-episode, from dev)

- Resuming S1E1 (first episode of a combined season) after a fresh start failed with the "episodes could not be loaded" message: `WatchStore.target` found the stand-in episode. The three resume paths in `MainActivity.kt` now load the episodes first (`resume`). Task file `docs/tasks/T-389-resume-first-episode.md`, B-448, T253.
- Seen on an Android TV 11 device without the fix. Checked on the same device with the fix on 2026-12-22: the "Continue watching" row played on the first press. The colour key "Continue watching" path (`RemoteHub.playReq`) has the same kind of gap and is not changed.
- IDs: T-381 to T-388, B-440 to B-447, TESTING T250 to T252 are taken by other open branches. Next free: T-390, B-449, TESTING T254.

## UPDATE 2026-12-21 (20) - T-379g Report fixes (branch claude/t377g-report-fixes, from claude/t377e-buffer-tuning)

- Done in code, **not compiled, not device tested**: `StartTimingLogic.line` says "not measurable" over 60 s; `Diag.report(msg, channel)` and `DiagLogic` (`errorKind`, `channelTag`, `summarize`) feed a new report value "Error summary" (row in `DictT379.kt`); the player error line passes the channel tag.
- Tests: `DiagLogicTest` + `DiagLogicAgeAndRepeatTest` 11/11 (the new tests are in the second class), `TestBuildLogicTest` 7/7, `DictT379Test` 7/7 with kotlinc. Not run: Gradle, Android compile, device.
- Open: only the player error line carries a channel; other errors are grouped by kind only; the grouping is in memory (restart clears it).
- Next: T-379f. Next free: T-380, B-440, TESTING T250.

## UPDATE 2026-12-21 (19) - T-379e Conservative buffer tuning (branch claude/t377e-buffer-tuning, from claude/t377d-playback-quality)

- Done in code, **not compiled, not device tested**: new `BufferTuneLogic.kt` (byte limit rule, `LiveEdgeLogic` with a per-channel memory); `OnDemandLoadControl` keeps loading past the delegate's byte limit below the minimum seconds (announced or measured bitrate, capped by a fifth of the heap, at most 64 MB), `Mem.loadControl` passes the minimum and the heap; `PlaybackSummary` counts stalls near the live edge; `openStream(..., liveOffsetMs)` and `PlayerScreen` use the larger target offset for HLS live channels after 2 stalls.
- Tests: `BufferTuneLogicTest` 16/16 with kotlinc. Not run: Gradle, Android compile, device.
- Open: thresholds are guesses (headroom 120 %, 6 s steps, 15 to 40 s); no device data; reconnects of a live channel do not use the offset (only the first open of the channel by `PlayerScreen`); the offset is not shown to the viewer.
- Next: T-379g. Next free: T-380, B-439, TESTING T249.
- Next: T-379g. Next free: T-380, B-437, TESTING T247.
## UPDATE 2026-12-21 (19) - T-380 pass 3: series page like the target image (branch dev)

- Done in code, **not compiled, not device tested**: the two-column series page on TV now follows `docs/design/series-detail-target.webp` (framed picture top right, season pills over it, panel from a quarter of the height past the bottom edge, "Up next" band with "WATCH NOW", "Episodes (N)" with "Jump to episode", plain episode rows; left: kicker, title, meta chips with a quality chip, audio/subtitle line, 3-line description, 46 px pill buttons, hairline, cast, similar titles). Every button kept. Details, measurements and what still differs: `docs/tasks/T-380-series-page-two-columns.md` (pass 3). Files: `DetailScreen.kt`, `HomeParts.kt`, `CastUi.kt`, `MediaProbe.kt`, `MediaProbeLogic.kt`, `AppIcons.kt`, `MediaProbeLogicTest.kt`; B-433, CHANGELOG, TESTING T243.
- Checks: `MediaProbeLogicTest` 17/17 (kotlinc); ui-check 0 over baseline; behaviour-check 2 missing markers from other commits (LiveRecoverLogic/PlayerScreen); protected-check, english-check, untranslated-check clean. Not run: Gradle, device.
- Next: maintainer builds and runs the B-433 steps next to the target image. Next free: T-381, B-437, TESTING T247.

## UPDATE 2026-12-21 (18) - T-379d Playback quality line (branch claude/t377d-playback-quality, from claude/t377c-sound-checks)

- Done in code, **not compiled, not device tested**: new `PlaybackSummaryLogic.kt` (pure) and `PlaybackSummary.kt` (Media3 `PlaybackStatsListener` plus decoder/frame rate listener, memory only); attached in `buildMainPlayer`, `begin` from `PlayerScreen` and the Home preview; report values "Playbacks" and "Player settings" in `diagReportLines`; 2 rows in `DictT379.kt`.
- Tests: `PlaybackSummaryLogicTest` 13/13, `DictT379Test` 6/6 with kotlinc. Not run: Gradle, Android compile, device.
- Open: `PlaybackStats` getters and `PlaybackStatsListener` constructor are from memory (unverified); matching a finished playback to its context uses elapsed time (`pick`), untested on a device; the frame rate text in "Player settings" follows `AppSettings.autoFps` until T-379f.
- Next: T-379e. Next free: T-380, B-438, TESTING T248.

## UPDATE 2026-12-21 (17) - T-379c Silent playback checks and sound mode (branch claude/t377c-sound-checks, from claude/t377b-403-handling)

- Done in code, **not compiled, not device tested**: new `AudioCheckLogic.kt` and `SoundModeLogic.kt` (pure); `PlayerScreen.silentAudioCheck` (also live; select another supported track or notice), `AnalyticsListener` for audio decoder and output path (once per stream), `SoftAudio` (FFmpeg report line, sound mode -> `EXTENSION_RENDERER_MODE_PREFER` and `NoPassthroughSink`), setting "Sound output" (`PlaybackPrefs.soundMode`, new key `sound_mode`, reset restores Automatic, part of the kept-player signature), 4 rows in `DictT379.kt`.
- Tests: `AudioCheckLogicTest` 12/12, `SoundModeLogicTest` 6/6, `DictT379Test` 5/5 with kotlinc. Not run: Gradle, Android compile, device.
- Open: Media3 1.11.1 sources not reachable, so `ForwardingAudioSink.getFormatSupport`, `AnalyticsListener.onAudioDecoderInitialized/onAudioTrackInitialized`, `AudioSink.AudioTrackConfig` fields are from memory (unverified); TECH-DEBT 12 decision after a device report.
- Next: T-379d. Next free: T-380, B-437, TESTING T247.

## UPDATE 2026-12-21 (16) - T-379b Honest 403 handling and texts (branch claude/t377b-403-handling, from claude/t377a-playlist-headers)

- Done in code, **not compiled, not device tested**: new `StreamAccessLogic.kt` (pure: provider host rule, browser retry rule, User-Agent source, report line, `BrowserUa` per-host memory); `LiveRecoverLogic.limitRetry` has a `providerHost` parameter (limit loop only on provider hosts); `PlayerScreen.onPlayerError` does one browser User-Agent retry on a third-party 403, shows "Server error (n) - retrying" when an HTTP status exists, writes one report line per final failed open, passes `thirdParty` to `playbackErrorText`; `PlayerUaHttp.wrap` uses `BrowserUa`; `DictT379.kt` (3 rows, 16 languages, registered in `Lang.kt`).
- Tests: `StreamAccessLogicTest`, `LiveRecoverLogicTest`, `StreamHeaderLogicTest`, `DictT379Test` 51/51 with kotlinc; the error-text tests 5/5 as a copy. Not run: Gradle, Android compile, full `CoreLogicTest`, device.
- Open: `LiveTap` and downloads do not use the browser value; the user of a failing channel on a provider host that is not in a shown playlist (for example a hidden playlist) sees the third-party text.
- Next: maintainer builds and runs B-434 steps; then T-379c. Next free: T-380, B-435, TESTING T245.

## UPDATE 2026-12-21 (15) - T-379a Send the playlist's own headers (branch claude/t377a-playlist-headers)

- Done in code, **not compiled, not device tested**: new `StreamHeaderLogic.kt` (pure: tag parsing, pipe suffix, validation, `Collector`); `Models.kt` parser reads the tags and the item gets `playUrl()` (id still from the address as written); `PlayerUaHttp.kt` (`StreamHeaderHolder`, `StreamHeaders` registry, headers on every request, win over the app User-Agent); `PlayerStream.openStream` splits the address; holders bound in `PlayerBuild`, `DualView`, `LivePreview`; `MediaProbe`, `LiveTap`, `TapLogic.tappable`, `HlsLogic.isHls`, `DownloadLogic.isDash`, `DownloadStore.enqueue`, `DownloadUi`, `openExternal`, `Catchup.urlFor` use the clean address.
- Tests: `StreamHeaderLogicTest` 29/29 run with kotlinc outside Gradle. Not run: Gradle, Android files compile, device.
- Not covered: downloads and their HLS quality list send no playlist headers; no "headers from list" line in the report yet.
- Open: other series/episode paths keep the suffix inside the stored episode address (untested); history entries of channels that gained headers start fresh (address changed).
- Next: maintainer builds and runs B-433 steps; then T-379b. Next free: T-380, B-434, TESTING T244.

## UPDATE 2026-12-21 (14) - T-379 plan: player robustness (403 on public lists, missing sound, smooth playback) (branch claude/player-stream-robustness-plan)

- Plan only, **no code change**: `docs/tasks/T-379-player-stream-robustness-PLAN.md`. Trigger: user report (diagnostics: public M3U list on raw.githubusercontent.com, HTTP 403, "Connection lost – retrying", some channels without sound).
- Findings from the code: the M3U parser drops `#EXTVLCOPT`/`#KODIPROP`/`#EXTHTTP` headers and the pipe suffix (about 5 % of iptv-org entries need a User-Agent or Referer); a live 403 is always retried as a connection limit (about 28 s, "Connection lost") and ends with the username/password text; live channels have no check for silent playback; FFmpeg availability is not in the report (TECH-DEBT 12); no per-playback quality data.
- Subtasks T-379a to T-379g with priorities, risks and device test steps in the plan. Each needs the maintainer's approval (player and IPTV core, visible texts, settings).
- Not run: Gradle, JVM tests, device tests (nothing to run: docs only).
- Next: maintainer approves the order (recommended a, b, c, d). Renumbered from T-377 (taken by the Discover flow on dev). T-378 is the guide matching on dev. Next free: T-380 (B and TESTING numbers: see the dev entry below).
## UPDATE 2026-12-21 - T-379 online subtitle shows at once and stays on (B-432, branch fix/subsearch-subtitle-stays-on)

- Cause and change in `docs/tasks/T-379-subtitle-search-stays-on.md`: `autoSubs()` switched an attached subtitle off on the empty tracks right after the reload; the delayed `rememberTracks()` stored nothing or "off". Now the automatic rule waits for known tracks and the choice is stored at once (`TrackLogic.autoSubsMayDecide`, `TrackLogic.afterSubAttach`).
- Tests: `PlaybackLogicTest.subtitleFromSearchStaysOn` run standalone with kotlinc 2.0.21 (OK). Not run: Gradle, device. Register B-432, TESTING T242, CHANGELOG.
- Renumbered twice when `dev` was merged in: T-377 / B-430 / T240 went to the Discover flow (PR #455), T-378 / B-431 / T241 to guide matching (PR #458).
- Next free: T-380, B-433, TESTING T243.

## UPDATE 2026-12-21 (14) - T-378 guide matching: loose forms, tag country, more sports channels (branch claude/epg-match-improve)

- Done in code, **not compiled by Gradle, not device tested**: `EpgMatchLogic.kt` (loose stage, country choice, `merge`, `missingNotes`, RULES 3), `Epg.kt` (merge of guide files, Diagnostics lines for sports channels without a programme), `LangTagLogic.isLangWord`, `SportLogic.CHANNEL` (SPORT1, MagentaSport, …). Task file `docs/tasks/T-378-epg-matching-loose-forms.md` (with measurements), B-431, B-325 marker updated, TESTING T241, CHANGELOG.
- Checks: `EpgMatchLogicTest` 26/26, `EpgCacheLogicTest` + `EpgOverrideLogicTest` (54 together), `SportLogicTest` 2/2 with kotlinc 2.0.21 outside Gradle. Not run: Gradle, CI, device.
- Next: maintainer device steps of B-431; send the Diagnostics lines "sports channels have no program" for further tuning. Next free: T-379, B-432, TESTING T242.

## UPDATE 2026-12-21 (13) - T-377 Discover as a guided flow (branch claude/discover-redesign)

- Done in code, **not compiled with Gradle, not device tested**: Discover opens on a centred welcome screen (playlist posters, "Let's go", "Same as last time"), then one question per screen with a step rail, then centred results with an in-app "Trailer" button and "Change choice". A title is never shown twice in one visit; the "More like this" two-title loop is fixed. Task file `docs/tasks/T-377-discover-guided-flow.md`, register B-430 (B-360, B-429 updated), TESTING T240, CHANGELOG, `DictT377.kt` (16 languages, assistant translations).
- Checks: `DiscoverFlowLogicTest` + `DiscoverScreenLogicTest` ran with kotlinc 2.0.21: 31/31 passed. Compose files type-checked against Compose Multiplatform 1.7 desktop jars with stubs (one missing OptIn found and fixed). ui-check, behaviour-check, protected-check, untranslated-check clean; english-check only translation keys.
- Next: the maintainer builds (or CI on a pull request into `dev`) and runs the B-430 device steps. Next free: T-378, B-431, TESTING T241.

## UPDATE 2026-12-21 (12) - T-376 merged with dev for PR #454

- `dev` merged into `claude/serene-fermi-jlovmk` (PR #454 had conflicts). One conflict in `docs/BEHAVIOUR-REGISTER.md`: a parallel session had added "B-425 Discover picker chips (T-376)" in dev. T-376 keeps B-425 to B-428; the Discover entry is now B-429 (text and marker unchanged).
- Not run: Gradle, JVM tests, device tests. behaviour-check after the merge: see the commit.
- Next free: T-377, B-430, TESTING T240.

## UPDATE 2026-12-21 (11) - T-376d Result after a restore; T-376 complete in code (branch claude/serene-fermi-jlovmk)

- Done in code, **not compiled, not device tested**: `Profiles.restart(c, note: String? = null)` puts a code on the launch intent; `MainActivity.onCreate` reads it once (only without saved state), removes it and keeps it in `AppNav.restoreNote`; `App` shows it with `AppToast` after the restart ("Backup restored." / "Backup restored. Add your playlist to see your favourites." when no playlist / "Restore undone."). Drive restore card shows "This backup has no playlists ..." for backups without playlists. Used by Drive restore, file restore (Backup tab), first start file restore, Wi-Fi restore (first start and Settings), undo. `BackupFlowLogic` rules + 4 tests, 4 rows in `DictT376.kt`. Register B-428, TESTING T239, CHANGELOG, GOOGLE_DRIVE.md, task file (status of T-376 and the device test steps for the whole flow).
- Not changed: `Backup.kt`, prefs, `PhoneImport.kt`, manifest, `RestartActivity`, player/IPTV core.
- Checks: see the commit report (behaviour-check, ui-check, english-check, protected-check, untranslated-check). Not run: Gradle, JVM tests, device.
- Open: the toast shows 0.8 s after the first frame; if the app shows the Profile chooser first, the note appears there (unverified). Note text is chosen from `PlaylistStore.savedUrl` after the restart, not from the backup content.
- Next: the maintainer builds and runs the device steps at the end of `docs/tasks/T-376-backup-restore-flow-PLAN.md`. Next free: T-377, B-429, TESTING T240.

## UPDATE 2026-12-21 (10) - T-376c First start restore chooser, same steps on TV and touch (branch claude/serene-fermi-jlovmk)

- Done in code, **not compiled, not device tested**: step 1 ("Add playlist", "Restore backup", "Continue without playlist"/"Cancel", notice) on TV and touch; new step "Restore backup" with "From Google Drive" (inline `DriveConnect`, list, `DriveRestore` with password field; only with `DriveSync.available()`), "From phone or computer (Wi-Fi)" (QR, address and code of `/restore` of this screen's receiver) and "From a file on this device" (hidden on Fire TV, T-370 fast-cancel check, own message `BackupFlowLogic.NO_PICKER`). Manual entry: content type switches only under "Advanced" on both; old restore block on touch removed. New `AddPlaylistRestoreUi.kt`; `AddPlaylistStepLogic.Step`; `BackupFlowLogic` rules; 9 rows in `DictT376.kt`. Register B-427 new, B-099/B-229/B-419 updated; TESTING T238; CHANGELOG.
- Checks that ran: behaviour-check 1336 markers, 0 missing; ui-check no new entries; english-check KEY/CODE notes only (German source keys); protected-check no change; untranslated-check 0 findings. Not run: Gradle, kotlinc (not installed), JVM tests (`AddPlaylistStepLogicTest`, `BackupFlowLogicTest`, `DictT376Test`), device.
- Open: M3U "File from device" in the manual entry keeps its old behaviour; focus order inside the Drive and Wi-Fi panels not checked; touch step 2 keeps its compact buttons (only the types moved under "Advanced").
- Next: T-376d (message after a restore). Next free: T-377, B-428, TESTING T239.

## UPDATE 2026-12-21 (9) - T-376b Backup page with three tabs (branch claude/serene-fermi-jlovmk)

- Done in code, **not compiled, not device tested**: `BackupPage` with tabs Google Drive (only with a Google client), Phone (Wi-Fi), File. Drive tab: status line (playlists included or not), sync password field, one "Back up to Drive now" (asks once without a valid password: with or without playlists), "Restore from Google Drive", live sync, daily backup, disconnect (`DriveTab` replaces `DriveSection`). `DriveRestore` has its own password field for encrypted playlists (F4). Duplicate Drive buttons of the Backup tab removed (F3). `TransferSection` no longer holds Drive or the undo row (undo is on the File tab). `BackupTab` renamed `BackupFileTab`. T-335 English-only texts moved to German keys with existing dictionary rows; 10 new rows in `DictT376.kt`. `BackupFlowLogic` + `BackupFlowLogicTest`. Register B-426 new, B-382 and B-198 updated; GOOGLE_DRIVE.md, TESTING T237, CHANGELOG.
- Open: with a saved password there is no way to back up without playlists except Disconnect (old switch removed, per plan); "Undo last restore" only on the File tab, also after a Drive or Wi-Fi restore; focus order inside the tabs not checked on a device.
- Not run: Gradle, kotlinc, JVM tests (`BackupFlowLogicTest`, `DictT376Test`), device. Checks that ran: see the commit report.
- Next: T-376c (first start). Next free: T-377, B-427, TESTING T238.

## UPDATE 2026-12-21 (8) - T-376a Settings overview and Backup tile (branch claude/serene-fermi-jlovmk)

- Done in code, **not compiled, not device tested**: groups System, Account, Content, Playback, Appearance; Backup tile (page 23, `SettingsNav.BACKUP`, `BackupPage`) in System; Diagnostics in the footer; focus starts on General; the Backup tab left Memory. New `BackupFlowLogic.kt`, `DictT376.kt` (+ `DictT376Test`, registered in `Lang.kt`; later subtasks add rows there). Register: B-425 new; B-125, B-126, B-159, B-382 updated. TESTING T236, CHANGELOG, task file status.
- Checks: see the report below in this block (behaviour-check, ui-check, english-check). Not run: Gradle, JVM tests (`SettingsGroupsTest`, `DictT376Test`), compile, device.
- Next: T-376b (Backup page with three tabs). Next free: T-377, B-426, TESTING T237.

## UPDATE 2026-12-21 (7) - T-376 backup and restore flow, plan only (branch claude/serene-fermi-jlovmk)

- Done: analysis and plan in `docs/tasks/T-376-backup-restore-flow-PLAN.md`. No code change.
- Findings: the first screen launches the system file picker directly (Fire TV shows "no app" without throwing, so the app fallback never runs); no Drive restore on the first screen; "Save Backup to Google Drive" in the Backup tab never includes playlists (`exportSync(ctx, null, ...)`), so a restore on a new device ends on the Add playlist screen (most likely cause of the report, not device tested); two Drive restore flows, one without a password field; touch first screen is still one form (T-140 step 4 never done); content type switches visible on touch, under Advanced on TV (B-419 text says the reverse).
- Plan: T-376a overview order System, Account, Content, Playback, Appearance + Backup tile in System (Diagnose to the footer, Donate stays); T-376b Backup page with tabs Google Drive / Phone (Wi-Fi) / File; T-376c first start "Restore backup" chooser, same steps on touch; T-376d message after a restore.
- Waits for: maintainer approval and answers Q1 to Q6 in the task file.
- Not run: Gradle, JVM tests, device tests.
- Next free: T-377, B-425, TESTING T236.

## UPDATE 2026-12-21 (6) - T-375 categories bar, TV guide, category memory, compact header (branch fix/categories-bar-and-guide)

- Done in code, **not compiled, not device tested**: CategoriesScreen (count next to title, no View/Columns pills, pill-style sliders button, quick menu hint, `DictT375.kt`), PlayerScreen (guide list follows the Live TV playlists), PlayerLive + `PlayerOverlayFilterLogic.catRowIndex` (scroll the category column before focus), `HeaderCompactLogic` + Header.kt. Register B-424, TESTING T235, CHANGELOG.
- Checks: `HeaderCompactLogicTest` and `PlayerOverlayFilterLogicTest` run with kotlinc 2.5.0 (9/9, script `tools/shell-test/run.sh` is a draft, not finished). behaviour-check and ui-check run. Not run: Gradle, device.
- Open, not done: (a) Movies cast "Cast unavailable ... SSLHandshakeException": cause not found (same TMDB call as for series; guess: DNS server or network, unverified); (b) "Auto genre is on by default": the code default is off (`ipvio_filter` false), unclear which screen is meant; (c) several playlists ticked on the Home start tab: needs a design decision (Home has no per-section selection, only the single "active" playlist).
- Next free: T-376, B-425, TESTING T236.

## UPDATE 2026-12-21 (merge) - PRs #453, #452, #450, #449, #447 merged into dev; IDs renumbered

- Parallel sessions used the same IDs. Renumbered while merging: #437 stays T-370 (B-420, T231); #434 is T-372 (B-421); #430 is T-373 (B-422, T232); #390 is T-374 (B-423, T233); content types T-371 (B-419) has T234. The earlier T-370 (backup, #435) and T-370 (#437) task files share the number.
- Not run: Gradle, JVM tests, device tests (behaviour-check: 0 missing).
- Next free: T-375, B-424, TESTING T235.

## UPDATE 2026-12-21 (5) - T-371 implemented after approval of option B (branch plan/440-content-type-toggles)

- Done in code, **not compiled, not device tested**: three content type switches per playlist (Live TV, Movies, Series). New `PlaylistModeLogic.kt` (mask, mode codes 0..6, pseudo codes), `PlaylistMode` stores `t_<hash>` in `ipvio_plmode` and keeps `m_<hash>` as the nearest old value; `LangTagLogic` gets `~movie` / `~series` and `modeHides`; section eligibility per type; edit window (three On/Off rows), phone edit page (tick boxes, `t` fields plus `tt` marker, legacy `mode` still accepted), add screen (touch: Advanced; TV: buttons). New texts in `DictT371.kt` (2 rows, 16 languages, assistant drafts). Register B-419, TESTING T230, CHANGELOG.
- Checks that ran: `behaviour-check.sh` 1301 markers, 0 missing; `untranslated-check.py` 0 findings; `ui-check.sh` no new entries; `english-check.sh` one CODE note (the new hint constant, same pattern as `BACKUP_HINT`, German is the translation key); `protected-check.sh` lists only older additions (no new pref name: `ipvio_plmode` gets a new key only). Not run: Gradle, JVM tests (`PlaylistModeLogicTest`, `DictT371Test` written), compile (no kotlinc here), device tests.
- Open: database build for the new combinations is unverified (`CatalogModeLogic` uses `LangTagLogic.hides`, now kind aware); the add screen has no switches on the `file://` and direct-link paths; `docs/FEATURES.md` not updated; B-419 / T230 may need renumbering at merge (sibling branches).
- Next: maintainer builds, runs the device steps of B-419; then a pull request into `dev` on request.

## UPDATE 2026-12-21 (4) - T-371 issue #440 content types per playlist, plan only (branch plan/440-content-type-toggles)

- Done: analysis and plan in `docs/tasks/T-371-issue-440-content-types-per-playlist.md`. No code change. Finding: a per-playlist content mode already exists (`PlaylistMode`, `ipvio_plmode`: Live TV + Movies & Series / Live TV only / Movies & Series only, in the edit view); Choose content (T-109c) stores left-out categories per playlist and already has a type filter with "Select all" / "Select none".
- Recommendation: option B, three per-type flags added next to the existing mode (additive key, old key kept, existing combinations keep identical cache signatures). Option A (bulk helper over the category selection, no storage change) does not stay off for new categories.
- Stopped for approval: storage change and load-path change (CLAUDE.md section 6). Open questions are listed in the task file.
- Not run: Gradle, JVM tests, device tests. No PR, no issue comment. Register and TESTING numbers not reserved (sibling branches use T-368 to T-370).
- Next free task id seen on all branches: T-372.
## UPDATE 2026-12-21 (5) - T-370 option B implemented after approval (branch plan/437-subtitle-language-version)

- Done in code, **not compiled, not device tested**: `SubtitleVersionLogic.kt` (new), `DetailScreen.kt` (Source dropdown order and Play without a chosen source), `SubtitleVersionLogicTest` (8 tests, not run). Register B-419, TESTING T230, CHANGELOG. T-369 was already in dev. Search, lists and player untouched.
- Checks: behaviour-check 1300 markers, 0 missing; untranslated-check 0 findings. Not run: Gradle, JVM tests, device tests.
- Open: pull request into dev (not created); option C (probe per version) not started.
- Next free: T-371, B-420, TESTING T231.

## UPDATE 2026-12-21 (4) - T-370 plan for issue #437 subtitle language and movie version (branch plan/437-subtitle-language-version)

- Done: analysis and plan only, no code change: `docs/tasks/T-370-issue-437-subtitle-language-version.md`. Result: subtitle languages cannot be known without opening a stream (Xtream, Stalker, M3U); recommended option B (order of versions in Playback Options only), C (probe per version) later and optional, A (search preference) not recommended.
- Waits for the maintainer: approval of the scope. Depends on T-369 / #436 being merged first.
- Not run: Gradle, JVM tests, device tests. No PR, no issue comment.
- Next free: T-371, B-419, TESTING T230.

## UPDATE 2026-12-21 (3) - T-369 issue #436 movie language versions (branch fix/436-movie-language-versions)

- Cause proven: in the database mode `Sources.withLanguages` matched movie versions by title key only; the `tmdb` column and `item_tmdb` index already exist, so no schema change. Memory mode already matched by id. Fix: `Catalog.sameTmdb` + `MovieSourcesLogic.withTmdbRows` (other languages only). Register B-418, TESTING T229, CHANGELOG, `docs/tasks/T-369-issue-436-movie-language-versions.md`.
- Checks: `behaviour-check.sh` 1297 markers, 0 missing; `untranslated-check.py` 0 findings. Not run: Gradle, JVM tests (new tests written), compile, device tests.
- Not touched: search matching (#427), subtitle language picking the version (#437). No PR, no issue comment.
- Next free: T-370, B-419, TESTING T230.

## UPDATE 2026-12-21 (3) - T-370 issue #435 backup save fails without a document picker (branch plan/435-backup-save-no-picker)

- Done: analysis and plan only, no code change. `docs/tasks/T-370-issue-435-backup-save-no-picker.md`. Both "Save backup as ..." and "Save backup with playlists ..." use `CreateDocument`; the playlist case is only a different button. Likely cause: no document UI on the TV firmware (unverified). Recommended: option B (own clear message, point to the Wi-Fi transfer); no playlist file left on the device.
- UPDATE: option B approved and implemented (`BackupPickerLogic.kt`, `BackupUi.kt`, test, B-382, T230, CHANGELOG); no manifest change. Not compiled. Old note: possible manifest `<queries>` entry; backup is a protected area. No issue comment posted; questions for the reporter are in the task file.
- Not run: Gradle, JVM tests, device tests.
- Next free: T-371, B-419, TESTING T231.

## UPDATE 2026-12-21 (2) - T-368 implemented after approval (branch fix/427-search-missing-titles)

- Done in code: `SearchIndex.norm` folds punctuation, spacing, "&" and ø æ œ ł đ ı; `SearchKeysLogic.VERSION` 2; `Catalog.rebuildKeys` makes an old key file again from the database on the first search. Register B-417, TESTING T228, CHANGELOG.
- Checks: the folding compiled and run with kotlinc outside Gradle (13 checks OK). `behaviour-check.sh` 1293 markers, 0 missing; `untranslated-check.py` 0 findings. Not run: Gradle, JVM tests, device tests. `Catalog.rebuildKeys` is **not compiled**.
- Open: device test of the one-time rebuild time on a large list (200k titles: unverified); words in any order not done.
- Next free: T-369, B-418, TESTING T229.

## UPDATE 2026-12-21 - T-368 issue #427 search misses titles (branch fix/427-search-missing-titles)

- Done: analysis only, no code change. Result and plan in `docs/tasks/T-368-issue-427-search-missing-titles.md`. Proven causes: punctuation and spacing are not folded in `SearchIndex.norm`, words must be contiguous and in order, Xtream commas become a look-alike character, letters such as o-slash and l-stroke are not folded. Source type, example title and category are unknown: questions for the reporter are in the task file.
- Stopped for approval: the fix changes the stored search key file (`pl_<key>.keys`), a protected cache format, and has a visible effect for all users.
- Not run: Gradle, JVM tests, device tests. No comment was posted on the issue.
- Next free: T-369, B-417, TESTING T228.
## UPDATE 2026-12-21 - T-368 series "Recently added" order, issue #434 (branch fix/434-series-sort-newest-first)

- Cause proven for Xtream: series items never had an added date. Fix: `lastMod` written as `added` in the placeholder and read by the parser. Register B-417, `SeriesAddedDateTest`. Not compiled, no tests run, not device tested. Open: "Last modified" itself, Stalker/M3U unverified; ask the reporter for playlist type and an example series. Next free: T-369, B-418.

## UPDATE 2026-12-21 (3) - T-369 category title sort and quick settings panel (issue #430), branch claude/t-368-category-quick-settings

- Approved by the maintainer, implemented, **not compiled, not device tested**: new `CatSortLogic.kt` (+ `CatSortLogicTest`), key `cat_sort` in `ipvio_cat`, `BrowseReq.sortFixed`, sliders button and panel `CatQuick.kt` after the pills (rows of `SportQuick.kt` made `internal`), `DictT369.kt` (6 texts, 16 languages, `DictT369Test`), hint line in Settings > View. Register B-418, CHANGELOG, TESTING T229, task file `docs/tasks/T-369-category-quick-settings-PLAN.md`.
- Checks run: behaviour-check 1294 markers, 0 missing; untranslated-check 0 findings; ui-check 0 over baseline. Not run: Gradle, JVM tests, device tests.
- Open: D5 (update text of issue #430) needs approval; no PR yet.
- Next free: T-369, B-418, TESTING T229.
## UPDATE 2026-12-21 - T-368 live player channel list follows the Live TV playlist choice, issue #390 (branch fix/T-368-player-channel-list-playlist-filter)

- Cause found with the reporter's repro: Left in the live player listed every playlist (`liveAll` unfiltered). Fix at the `ChannelOverlay` call site in `PlayerScreen.kt` with `PlayerOverlayFilterLogic`. Task `docs/tasks/T-368-player-channel-list-playlist-filter.md`, B-417, T228.
- Checks: behaviour-check 1292 markers, 0 missing. Not run: Gradle, JVM tests, device tests.
- Open: pull request into `dev` (not opened), reply on the issue (needs approval). Next free: T-369, B-418, TESTING T229.

## UPDATE 2026-12-21 - PRs #386, #405, #412 brought into dev (T-367, B-416)

- #412 (start perf script) and #405 (wide Categories pill) merged; only CHANGELOG conflicts. The `T-336` id in #405's CHANGELOG and register lines was removed (it belongs to the Sports Hub task).
- #386 (profile switch shows the cached home): #385 is already in dev, so only its last commit was taken over and re-applied by hand to the current code (HomeScreen: the "still loading" message is combined with the database route of T-287; PlaylistStore.preread: duplicate snapshot read dropped). Renumbered from T-282/B-288/T106 (taken) to T-367/B-416/T227. Task file `docs/tasks/T-367-profile-switch-cached-home.md`.
- Checks run: behaviour-check 1290 markers, 0 missing; ui-check no new entries. Not run: Gradle, JVM tests, device tests (the PR author's device results were measured on the old base).
- Open: issue #390 (which "list"? needs the reporter), issue #392 (waits for the reporter on 1.5.8).
- Next free: T-369, B-418, TESTING T228.

## UPDATE 2026-12-21 (2) - Dependency pull requests #420 to #426 merged into dev

- Done (squash merges, in this order): #420 `gradle/actions/setup-gradle` 6.4.1 to 6.5.0, #421 `actions/setup-java` 6.2.0 to 6.3.0 (both change `build.yml` and `release.yml`; actions stay pinned to commit SHAs), #422 Gradle wrapper 9.6.0 to 9.9.4, #423 Kotlin compose plugin (Kotlin 2.5.0 was already in `dev` since `464f9c79`, so no content change), #425 WireGuard tunnel 1.0.20230706 to 1.0.20260102, #426 `org.json` (tests only) 20250517 to 20261213. #424 was already closed (its Compose BOM 2026.12.00 is in `dev` since `464f9c79`).
- Approval: the maintainer asked for the merge; this covers the workflow and dependency changes of sections 6 and 12.
- Checks that ran: CI of every pull request green (build, rule-checks, mobsfscan, test-change-warning). Not run here: Gradle, JVM tests, device tests.
- Open: Gradle 9.9.4 with AGP 9.4.1 is **unverified** beyond the CI debug build; the signed release build only runs on the next merge into `main`. Build once in Android Studio. WireGuard update: test the VPN on a device.
- Note: `gradlew.bat` shows a phantom CRLF change after pulls (`.gitattributes` `*.bat text eol=crlf`); not committed.

## UPDATE 2026-12-21 - T-366 quick menu in the full catalogs, issue #333 (branch dev)

- Done in code, **not compiled, not device tested**: `quick = true` on the title cards of the full lists (`BrowseScreen.kt` grid, landscape and cinema views; `CategoriesScreen.kt` preview grid), so Menu key / long OK / long press opens the Home quick menu (favorite, my list, seen). Register B-415, CHANGELOG, task file `docs/tasks/T-366-catalog-quick-menu.md`.
- Not changed: live channel cards (long OK already toggles the favorite, B-227) and the Live TV channel list (own menu, B-231). The reporter also asked for channels; confirm on device whether that is enough.
- Checks: `behaviour-check.sh` 1284 markers, 0 missing; `untranslated-check.py` 0 findings. Not run: Gradle, JVM tests, device tests.
- Next free: T-367, B-416.

## UPDATE 2026-12-21 - Merge of pull requests #442 to #446 into dev (T-361 to T-365)

- Done: reviewed and merged into `dev` (head `bf7aadc7`): #442 T-361 Watch Next (B-410), #443 T-362 always show playback options (B-411, already merged before), #445 T-364 hold the trailer while options are shown (B-413), #444 T-363 Stalker search "the" + text and portal look-up note (B-412), #446 T-365 the portal's own search in every category with progress (B-414; builds on #444).
- How: the branches live in forks and could not be updated, so they were merged locally in the order 442, 445, 444, 446 and pushed to `dev` as a fast-forward. Conflicts were only in `docs/BEHAVIOUR-REGISTER.md`; both entries kept. GitHub marks all four pull requests as merged.
- Checks that ran: CI of every pull request green (build, rule-checks, mobsfscan, test-change-warning); `behaviour-check.sh` 1281 markers, 0 missing; `untranslated-check.py` 0 findings; `protected-check.sh` lists only the new `ipvio_watchnext` preference and the `WRITE_EPG_DATA` permission (intended, T-361). Not run here: Gradle, JVM tests, device tests.
- Open: B-410 to B-414 are **not device tested** (Watch Next on Google TV and Fire TV; the trailer hold needs a TMDB key; portal search on a real portal). Register entry order is B-411, B-410, B-413, B-412, B-414 (cosmetic). The T-361 and T-363 branch IDs differ from the PR titles (T-362 was renumbered from T-361).
- Before a release: run `/pre-release-check`; release notes still to write.
- Next free: T-366, B-415.

## UPDATE 2026-12-21 - T-361 Watch Next, issue #285 (branch feat/T-361-watch-next, from origin/dev 5c095492)

- Done: "Continue watching" on the Android TV home screen, new switch, off by default; startup crash in `Xmltv` fixed; `MainActivity` is `singleTop` so a card reaches a running app. Details and changed files: `docs/tasks/T-361-watch-next.md`.
- IDs: renumbered from T-359 and B-409 because upstream used them meanwhile (Live TV focus memory). Task T-361, register B-410, TESTING T226.
- Open: pull request into `dev`. Tried on an Android TV 11 device with a third-party launcher; Google TV and Fire TV not tried.
- Next free: T-362, B-411, TESTING T227.

## UPDATE 2026-12-19 - T-356, T-357, T-358 rebased on dev after 1.5.8 (branch fix/T-321-stalker-language-versions)

- Rebased on `origin/dev` (62505d39). Upstream used T-342, T-343 and B-391 meanwhile, so this branch's IDs are now T-356 (Stalker language versions), T-357 (evaluation suite, set L) and B-407.
- New T-358, B-408: in the database mode (default since T-272) a Stalker portal's Categories page showed "14" for every category and a preview that stopped at 13 or 14 cards, and the search missed titles found on the portal later. Fixed in `CategoriesScreen.kt`, `SearchScreen.kt` with `CatStalkerLogic.kt` and `StalkerFindLogic.withLater`.
- Checks: `testDebugUnitTest` 2826 tests, 0 failures; `assembleDebug`; behaviour-check 1257 markers, 0 missing; emulator (replica mock, volume 0) counts and preview fixed. CHANGELOG entries moved from 1.5.8 to Unreleased (they were not in 1.5.8).
- Next free: T-359, B-409, TESTING T226.

## UPDATE 2026-12-18 (77) - Release 1.5.8 preparation: version, release notes, translation gaps

- Done: `versionCode` 24 / `versionName` "1.5.8" (1.5.7 was already published from main); CHANGELOG `## 1.5.8`, `docs/release-notes/v1.5.8.md` (highlights 263 of 300 characters, `check-release-notes.sh` OK); FEATURES.md names 1.5.8.
- Translation gaps fixed (assistant translations, **not reviewed by native speakers**): `DictT343.kt` (4 "Choose content" texts, 14 languages), `DictT222Uk` (10 rows), `DictT262` columns nl/ar/pl/zh/pt/he/uk (4 rows), Turkish "Merkliste", "Auf der Merkliste", "Staffeln zusammenfassen" (`DictT223.kt`), Polish "Menü". `DictT343Test` added (not run).
- Remaining output of the pre-release translation check: 64 "same word / brand name" notes (e.g. "Sports Hub", "VPN", "Details", "Genres"); read by hand, judged correct. `{0} live · {1} heute` etc. now translated.
- Not run: Gradle, JVM tests, Android Lint, device tests. Still open for the release: signed build + `apksigner verify`, update test from 1.5.7 on a device (see report), device steps of the behaviour register for changed entries.
- Open WARNs of the check: no task files for T-344 to T-354 (docs only), TODO lines in test files, workflow changes since main (build.yml, pr-checks.yml, release.yml) need the maintainer's approval.
## UPDATE 2026-12-18 - T-355, issue #282 (branch fix/282-xtream-reset-fallback)

- Xtream: a get.php that delivers nothing loads through the API (`PlaylistLogic.apiAfterNoData`, `PlaylistStore.kt`). Since T-300 this concerns only logins that still load through get.php. Task file `docs/tasks/T-355-issue-282-xtream-no-answer-fallback.md`, B-406, T225.
- Next free: T-356, B-407, TESTING T226.

## UPDATE 2026-12-18 (76) - T-354 MDBList key: one save button, field on the phone key page (B-405)

- Done in code, **not compiled, not device tested**: the separate "MDBList-Schlüssel speichern" button is removed; the field is saved by "Speichern und prüfen". `PhoneImport.kt` adds the "mdb" field to the /keys page and to the parsing; `Config.savePhoneKeys` stores it in the MDBList store. `PhoneImportTest` +2 cases (not run: the file depends on MdbListLogic, which needs org.json).
- Register B-405 and B-206 expected updated, TESTING T224, CHANGELOG.
- Open: the phone key page sends keys over plain HTTP on the local network (known open item, CLAUDE.md section 10). The MDBList key is now part of that transfer as well.
- Next free: T-355, B-406, TESTING T225.

## UPDATE 2026-12-18 (75) - T-353 sidebar side in Arabic and Hebrew (B-404)

- Cause (from the code, from the maintainer's screenshot): the open "icons only" sidebar draws its dark shade and edge line by the position alone. In Arabic and Hebrew the bar sits on the right, so the shade lay on the far side and covered the settings text. Fix: `SidebarWidthLogic.sideOnRight` gives the physical side, used in `Sidebar.kt`.
- Done in code, **not device tested**. `SidebarWidthLogicTest` 8/8 with kotlinc 2.0.21. Sidebar.kt not compiled here. Register B-404, TESTING T223, CHANGELOG.
- Next free: T-354, B-405, TESTING T224.

## UPDATE 2026-12-18 (74) - T-352 diagnostics log limits (B-403), merge to dev

- Done in code, **not compiled, not device tested**: `DiagLogic.kt` drops entries older than 24 h and merges a message repeated right after itself into "text (×n)". Still 300 lines at most, in memory only. `DiagLogicTest` +5 tests. Register B-403, TESTING T222, CHANGELOG.
- Not done (decided with the maintainer): a separate "detail" level for timing lines. The frame lines were already limited (T-311); the rest are few per start.
- Earlier today: Home quick menu T-351 / B-402 committed (`00b12aa`), then merged to dev.
- Next free: T-353, B-404, TESTING T223.

## UPDATE 2026-12-18 (73) - T-351 Home quick menu on title cards (B-402)

- Done in code, **not compiled, not device tested**: `HomeQuickMenu.kt` (popup: favorite, my list, seen) and `HomeQuickLogic.kt` (labels, seen rule); `RowPosterCard` and `LandscapeCard` take `quick`, `CardRow` (Home rows) sets it. Menu key or long OK; touch long press too.
- Tests: `HomeQuickLogicTest` added (not run: no Gradle or JVM here). Register B-402, TESTING T221, CHANGELOG.
- Open: a series marked seen does not drop its resume point (the detail page does). Left as is.
- Next free: T-352, B-403, TESTING T222.

## UPDATE 2026-12-18 (72) - T-349 trailer only while the cursor is still (B-400)

- Done in code, **not device tested**: `DetailScreen.kt` polls `Calm.isCalm(QUIET_MS)` every 250 ms; `previewActive` needs `cursorStill`. Register B-400, TESTING T219, CHANGELOG.
- Checks: behaviour-check run. Not run: Gradle, device.
- Next free: T-350, B-401, TESTING T220.

## UPDATE 2026-12-18 (71) - issue #333: new-episode bell for unopened favorites (T-348, branch claude/beautiful-archimedes-g0x7tq)

- Done in code, **not device tested**: `NewEpisodes.checkLoading` loads favorite series that are placeholders (Xtream, Stalker, database) before the check; Home calls it. Register B-399, TESTING T218, CHANGELOG.
- Rest of issue #333 planned in `docs/tasks/T-348-issue-333-wishes.md` (sort indicator, favorites tabs, scoped search, version grouping). Not implemented: each needs the maintainer's approval.
- Checks: behaviour-check run. Not run: Gradle, device.
- Next: maintainer decides the order of the planned items. Next free: T-349, B-400, TESTING T219.

## UPDATE 2026-12-18 (67) - T-342b steps b1 to b5: timing, one player build, handover, kept player (branch claude/t342b-player-timing, PR #414)

- b1, b2 in PR #414, CI green: `ChannelOpenPerf`/`ChannelOpenPerfLogic` (test builds only, one `channel-open` line per live open), `PlayerBuild.kt` (`buildMainPlayer`), script `tools/device-test/t342b-channel-open.cmd`.
- b3, b4 done in code (maintainer: "b3, b4, b5 freigegeben"), **not built by CI yet, not device tested**: `PlayerHandover`/`PlayerHandoverLogic`/`PlayerHandoverSwitch`; the Home preview is built like the main player and becomes the player on OK (b3); the main player is kept after Back (b4, not on 1 GB boxes). Each has its own switch (constants `HANDOVER`, `KEEP`; test builds `--ei ph_off 1|2|3`). The timing line has `path=new|handover|kept`; script `-Compare` runs switches off and on. Register B-394, B-395 (B-042 and B-393 touched), TESTING T211, CHANGELOG.
- First device run (15:57): only 2 of 20 opens wrote a line (key paths wrong; live TS has no completed load). Fixed: `load`/`media` from the first parsed data; test extra `autotest_open=<n>` and a `preview-frame` log line; script parts rewritten (Home walk until a preview plays, direct opens). Not run again.
- Second device run (16:44, recorded in the task file): handover from Home 101 ms against 2037 ms (one value each); kept player no gain (build 13 to 26 ms; the provider's first answer `load` dominates and grows with every open in a row). Maintainer agreed: `KEEP = false` (b4 off by default, code stays) and the script's Home part restarts the app per open (defaults 20 opens, 20 s wait, 8 s after Back). Not run again.
- Third device run (19:19, 40 min, first usable): handover from Home median 234 ms (12 of 12, 144 to 390) against 2547 ms with a new player (11 opens, 1755 to 3170). Direct opens equal in both modes (provider noise). Not measured: sound start, spinner, banner after a handover (check by eye, B-394). Recorded in the task file.
- b5 **not implemented**: needs a running player owned between two screens or a swappable player in `PlayerScreen`; plan with order in the task file.
- Checks: `PlayerHandoverLogicTest` 10/10, `ChannelOpenPerfLogicTest` 8/8 (kotlinc 2.0.21). Other checks: see the PR. Not run: Gradle, CI for b3/b4, device, the PowerShell script.
- Next: CI of #414, then the maintainer runs `t342b-channel-open.cmd -Compare` (bench APK of #414, Home preview on) and the steps of B-394/B-395. Next free: T-343, B-396, TESTING T212.
## UPDATE 2026-12-18 (70) - issues #389 and #387 (branch claude/beautiful-archimedes-g0x7tq)

- #389 (T-346): the detail page's "Sprache" pill replaces the remembered audio track of the title (`TrackMemory.setAudio`, pure `TrackLogic.withAudio`). `PlaybackLogicTest` +3. Register B-393, TESTING T212, CHANGELOG.
- #387 (T-347): thin progress line on Home during a reload with the list shown (`HomeReloadBar` in `LoadingOverlay.kt`, placed in `HomeScreen.kt`). Register B-394, TESTING T213, CHANGELOG.
- Checks: `PlaybackLogicTest` not run here (no kotlinc in this container). Behaviour-check see the last run. Not device tested.
- Next: maintainer device steps in B-393 and B-394. Next free: T-348, B-399, TESTING T218 (dev and this branch together; B-392 to B-395 are dev's T-342b entries).

## UPDATE 2026-12-18 (69) - T-344 subgroup focus on Back, T-345 trailer Back (branch claude/beautiful-archimedes-g0x7tq)

- Done in code, **not compiled, not device tested**: T-344 `CategoriesScreen.kt` (`ListMode`): the focus on the last title waits for its row (`focusSoon`) and retries when the database titles arrive; before it was one try at the start and fell to the sidebar. T-345 `DetailScreen.kt`: Back while the trailer plays sets `trailerPaused` (= "Trailer stoppen"). Register B-002b (expected) and B-392, TESTING T211, CHANGELOG.
- Not done: the Issue #392 check (401 bursts, probable provider connection limit, see reply) and the player guide favourites (waits for approval).
- Next: maintainer device test steps in the register. Next free: T-346, B-396, TESTING T214.

## UPDATE 2026-12-18 (68) - T-343 Choose content: TV button row wraps (branch claude/beautiful-archimedes-g0x7tq)

- Done in code, **not compiled, not device tested**: `ChoiceButtonRow` in `ContentChoiceScreen.kt` is a `FlowRow` on TV too, so "Auf dem Handy wählen" no longer breaks letter by letter. Task `docs/tasks/T-343-choose-content-tv-button-wrap.md`, B-229 text, TESTING T210, CHANGELOG.
- Checks: behaviour-check 1193/0 missing. Not run: Gradle, device.
- Next: maintainer device test on a TV (steps in the task file). Then the release items: `/pre-release-check` before any merge into main. Next free: T-344, B-392, TESTING T211.

## UPDATE 2026-12-18 (66) - T-342 speed programme: IMD TV and VesperTV compared, T-342a light background (branch claude/zen-cerf-oymdgm)

- Analysis: `docs/tasks/T-342-speed-programme.md` (IMD TV and VesperTV against IPVIO, with the T-318/T-320 stick numbers). Main points: Home moving is slow only because of the full-window billboard background (off: p95 12-20 ms, on: 73-85 ms; nine single fixes did not help); IMD TV draws the picture in a box at the top right; IMD TV moves one running player between preview and full screen (`switchTargetView`), IPVIO starts the stream again; IMD TV has one store (Room), IPVIO keeps the list in memory and in the database.
- Done in code, **not built, not device tested**: T-342a light background as a test-build switch (`bb_mask2` 16, `LightBackdrop.kt`, `LightBackdropLogic.kt`, one line in `HomeScreen.kt`), sweep `-Preset Light`. Register B-391, TESTING T209, CHANGELOG.
- Checks: `BillboardPerfLogicTest` 24/24 (kotlinc 2.0.21); behaviour-check 1193/0 missing; ui-check 0 over baseline; english-check clean; protected-check (against `origin/dev`) clean; focus-check 1 existing finding (`SettingsTabs.kt:70`). Not run: Gradle, CI, device, the PowerShell script.
- Pull request #413 into `dev` (for the CI APKs). T-342b plan written in the task file (one player for preview and full screen, kept player, measurement first; steps b1 to b5, each needs approval; nothing implemented).
- Next: maintainer runs `t320-gpu-sweep.cmd -Run <id> -Preset Light` with the CI APKs of #413, sends `SUMMARY-gpu.txt` and the two `0-b16` screenshots; decides T-342a2 (default) and T-342b steps b1/b2. Next free: T-343, B-392, TESTING T210.

## UPDATE 2026-12-18 (64) - T-340 main-thread stalls after the start (branch claude/t340-main-thread-stalls)

- Done in code, **not built, not device tested**: `StallPerf`/`StallPerfLogic` (test builds only: main-looper messages of 100 ms or more, frame statistics of the first 30 s, tag `StartPerf`), script `tools/device-test/t340-main-thread-stalls.ps1/.cmd`, howto lines. One fix: `LiveGenre.split`, `LiveBundleLogic.bundle` and `SportWatch.prewarm` in the Home `LaunchedEffect(live)` run on `BgWork.io` (nice 5) instead of normal-priority pools. Task `docs/tasks/T-340-main-thread-stalls-after-start.md` (analysis, plan Q1 to Q4), register B-388, B-389, TESTING T207, CHANGELOG.
- Checks: `StallPerfLogicTest` 7/7 (kotlinc 2.0.21). Not run: Gradle, device, the PowerShell script.
- Next: maintainer installs the bench APK of the merge commit, runs `t340-main-thread-stalls.cmd` (3 cold starts, once with `-Keys`), sends `SUMMARY.txt`; then decide Q1/Q2. Follow-up (not in T-340): Sports Hub channel hints after 8 to 11 s. Next free: T-341, B-390, TESTING T208.
## UPDATE 2026-12-18 (65) - T-341 Sports Hub opens after every restart (branch claude/t341-test-extras-not-on-relaunch)

- Cause (from the code, unverified on device): test-build intent extra `autotest_sport` is handed back by the system on relaunch. Fix `KeyTestLogic.honourOnCreate`. Task `docs/tasks/T-341-test-extras-not-on-relaunch.md`, B-390, T208. `KeyTestHonourLogicTest` 4/4. Not run: Gradle, device.
- Next: maintainer checks the build type and runs the steps in the task file.

## UPDATE 2026-12-18 (62) - T-338 home snapshot after a playlist load, any tab (branch claude/t-338-home-snapshot-after-load)

- Done in code, **not built, not device tested**: the snapshot effect in `HomeScreen.kt` no longer stops on `tab != 0`; the big picture's candidates come from `HomeSnapshotLogic.heroCandidates` (same function as Home). Task `docs/tasks/T-338-home-snapshot-after-load.md`, register B-385, TESTING T204, CHANGELOG.
- Checks: `HomeSnapshotLogicTest` 35/35 with kotlinc 2.0.21. Not run: Gradle, device. Other checks: see the PR.
- Next: maintainer runs B-385 and `perf-run.sh` on the CI APK. Note: remote branch `claude/plan-338-mdblist-logos` also uses the number 338 in its name (no task file on it). Next free: T-339, B-386, TESTING T205 (T-337 takes B-384, T203).

## UPDATE 2026-12-18 (61) - T-337 Sports Hub pool starvation (branch claude/t-337-sports-hub-pool-starvation)

- Done in code, **not built, not device tested**: `SportWatch.hitsShown` starts no blocking job while the channel match is not ready (`matchPending`, `matchTick`, `startFilter`); four off-main waits for the filter moved to `Dispatchers.IO` (`SportTab`, `ChannelPicker`, `SportArchive`, `HomeScreen` prewarm); `LocalMatchPending` hides "No matching channel found" / "No channel" while pending (`SportUi.kt`). Task `docs/tasks/T-337-sports-hub-pool-starvation.md`, register B-384, TESTING T203, CHANGELOG.
- C (cut guide, 494 of 2,623 channels): analysis only. Cut by the 70% heap check in `Xmltv.parse`, then stored with `truncated=true` and reused for 12 h. Fix would be a visible behaviour change: proposed T-338, needs approval.
- Checks: `ChannelPendingLogicTest` 4/4 (kotlinc 2.0.21). Not run: Gradle, device.
- Next: maintainer runs B-384 and `perf-run.sh` with the debug APK of the merge commit. Open: home snapshot only written on the Home tab (separate task). Next free: T-338, B-385, TESTING T204.
## UPDATE 2026-12-18 (63) - T-339 start timing (bench) and screen awake default (branch claude/t339-start-speed)

- Done in code, **not built, not device tested**: `StartPerf` timing lines (tag `StartPerf`, test builds only) for every init step of `onCreate`, first composition, first frame, stored list read, Home rows shown; script `tools/device-test/t339-start-perf.cmd` (3 cold starts, median); `docs/quality/start-perf-howto.md`. Task `docs/tasks/T-339-start-timing-and-first-frame.md`, register B-386, B-387, TESTING T205, T206, CHANGELOG.
- No start-time fix made: the code shows no justified waste (prefs preloaded, threads exist). Plan P1 to P6 with expected gain (not measured) and risk is in the task file. Suspected wait: `PlaylistStore.savedUrl` blocks on the preread thread (`ensureOnce`), measured by the new step.
- Also (maintainer request): "Keep screen awake while browsing" on for everyone once (`KeepAwakeDefaultLogic`, new marker key `keep_awake_browse_on_v1`).
- Checks: `StartPerfLogicTest` 7/7, `KeepAwakeDefaultLogicTest` 5/5 (kotlinc 2.0.21); behaviour-check 1177/0 missing; ui, english, protected, untranslated clean; focus-check 1 existing finding (`SettingsTabs.kt:70`). Not run: Gradle, device, the PowerShell script.
- Next: maintainer installs the bench APK of the merge commit, runs `t339-start-perf.cmd`, sends `SUMMARY.txt`; then decide P1 to P6. Next free after this: T-340, B-388, TESTING T207 (B-384, B-385, T203, T204 reserved for T-337, T-338).

## UPDATE 2026-12-18 (60) - T-336 Sports Hub games before channels (branch claude/youthful-wright-o2lvnl)

- Done in code, **not built, not device tested**: quick Overview without channel match while the sports channels or their index are not ready, full build after (featured game kept, variant 1b); "Loading games" instead of "No games found today" while a build is pending; sports channel filter with one regex test per group. Task `docs/tasks/T-336-sports-hub-games-before-channels.md`, register B-383, TESTING T202, CHANGELOG.
- Checks: `SportOverviewLogicTest` 5/5 and filter equality (80,001 channels) with kotlinc 2.0.21; behaviour-check 1172/0 missing; ui, protected, untranslated checks clean; focus-check 1 existing finding. Not run: Gradle, device.
- Next: maintainer runs B-383 (best `t322-sport-perf.cmd -HomeSeconds 5`). Open: app start measured with the `bench` build, prewarm earlier (old T-322 step 2). Next free: T-337, B-384, TESTING T203.

## UPDATE 2026-12-17 (59) - maintainer feedback batch: tasks T-327 to T-335 created (branch claude/awesome-rubin-j4q430)

- Created `docs/tasks/T-327` to `T-335` from the maintainer's wish list. No code changed yet. Live preview redesign is a separate plan (not yet written).
- T-327 (start in Sports Hub): not reproduced on `dev`. Test-build-only code path (`AutoTest`, `testSportSignal`). Waiting for the maintainer to confirm the installed build.
- T-328 (only Tennis and Cricket): hypothesis in `SportLeagues` seed logic. Needs device data check. Needs approval before change.
- T-329 and T-330: subgroup memory and category search (decided: match groups and subgroups, placeholder "Search category").
- T-331, T-332, T-333, T-334: settings hub static, remove colour keys, remove Card width, compact menu.
- T-335 (Backup): needs plan and approval; Drive status unverified.
- Next free: T-336, B-no-new-entry-yet (check `docs/BEHAVIOUR-REGISTER.md` before writing one).
- Checks: none run (no Gradle, no device). Nothing committed.
- Next: maintainer confirms T-327 build type. Then T-329 plan, T-330 plan.

## UPDATE 2026-12-17 (58) - T-326a phone API keys: code first (branch claude/admiring-noether-ej7dyo)

- Done in code, **not compiled, not device tested**: `GET /keys` shows only the code field; `POST /keys/open` checks the code and serves the keys form. The `sessionStorage` pre-fill is removed. Task `docs/tasks/T-326-phone-remote-feedback.md`, B-218, SECURITY row 18, CHANGELOG.
- Tests: `PhoneImportTest` updated (4 page tests, 2 socket tests). Not run here (no Gradle, no Kotlin compiler).
- Checks: behaviour-check run: 2 missing markers in `SettingsTabs.kt`, existing, not from this change.
- Open: CLAUDE.md section 6 maintainer approval before merge; T-326b to T-326h not started. Next: maintainer device test of B-218 steps 1 to 6.

## UPDATE 2026-12-17 (57) - T-325 smaller subtitle names (issue #223), branch claude/fervent-johnson-v6g8sj

- Done in code, **not device tested**: subtitle search names at 15 sp (`PPanelRow` `nameSize`, default 17 sp unchanged). Task `docs/tasks/T-325-subtitle-name-size.md`, B-380, TESTING T201, CHANGELOG.
- Checks: behaviour-check run; no Gradle, no device.
- Next: maintainer device test B-380; merge into dev after approval. Next free: T-326, B-381, TESTING T202.

## UPDATE 2026-12-17 (56) - T-321 UI chain merged into the T-322/T-323 branch (branch claude/gifted-planck-togyk5)

- Merged `claude/t-321j-final-r2` and `claude/t-321b-bars-r2` so one build tests the rebuilt hub UI with T-322 (A, B, C, E, F) and T-323.
- `SportHub.kt`: r2 UI kept, T-322 hooks and the T-323 Back handler applied on top. Superseded first-chain T-321a/b items dropped (old B-366, B-367, TESTING T185, T186, `LiveRowLogic`).
- Renumbered (ID clash with the r2 chain): T-322/T-323 register entries now B-375 to B-378, TESTING rows T195 to T199. Older WORK_STATE entries (48) to (54) below keep their old numbers in "Next free" lines.
- Checks: 197/197 pure sport tests (kotlinc 2.0.21); behaviour-check 1150 markers, 0 missing; ui, focus, untranslated, english and protected checks clean. Not run: Gradle, device.
- Next: maintainer runs `tools\device-test\t322-sport-perf.cmd -Push` (new CI build, so the test app and playlist are reinstalled) and tests the r2 device list `docs/tasks/T-321-device-test-list.md`. Next free: T-324, B-379, TESTING T200.

## UPDATE 2026-12-17 (55) - T-321j Sports Hub final pass (branch claude/t-321j-final-r2) - END OF THE T-321 CHAIN

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321j-final.md` (critique table, focus path table, docs check, open points). One list of device steps: `docs/tasks/T-321-device-test-list.md` (104 steps, B-366 to B-374 + part J).
- Changed: `SportTeam.kt` (`TeamTabs`: tab 0 had two focus requesters, now `trackFocus(first)`), `SportBar.kt` (unused value removed), docs (register B-373 status, B-374 step 11, TESTING T194, CHANGELOG, chain file, task file). No new colour, radius, text or dependency.
- Checks: see the final report of the session. Not run: Gradle, lint, device. `/impeccable` ran as a single review (native platform, no detector).
- Open: D1 app-wide radius; reminder decided (keep the switch); T-321i button text "Favorite" vs "Follow", five result rows, form strip while "Hide results" is on; native-speaker check of the new texts.
- Next: the maintainer builds `claude/t-321j-final-r2`, runs the device list and sends screenshots. No further session in this chain.

## UPDATE 2026-12-17 (54) - T-321i Team Center (branch claude/t-321i-team-center-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321i-team-center.md` (13-row difference list against the draft, critique, decisions, risks). No real-app screenshot exists for this page. Register B-374, TESTING T193, CHANGELOG line.
- Changed: new `SportTeam.kt` (header line, Follow button, underline tabs, facts boxes, form badges, result row), `SportLeague.kt` (`TeamCenterPage` header and Overview), `SportUi.kt` (`HubPageFrame` parameter `heading`), `SportFilterLogic.kt` (+5 functions), `DictT321.kt` (+4 texts, 16 languages), tests `SportFilterLogicTest` +16, `DictT321Test` (19 rows, +1).
- Checks that ran: JVM `SportFilterLogicTest` + `DictT321Test` 149/149 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 1133 markers 0 missing; ui-check 0 over baseline; protected-check no change; english-check TEXT/COMMENT/MSG 0; focus-check 0; untranslated-check 0. Not run: Gradle, lint, device. `/impeccable` was available as a skill: context loaded, critique written in the task file, no change after it.
- Open for the maintainer: button text stays "Favorite" (draft "Follow"); five result rows (draft two); "Next games" kept below the results; form strip still shows W / D / L while "Hide results" is on (decide); four new texts not checked by native speakers.
- Next: T-321j final pass (branch claude/t-321j-final-r2, started from this branch). The chain ends after T-321j.

## UPDATE 2026-12-17 (53) - T-321h Quick settings panel (branch claude/t-321h-quick-settings-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321h-quick-settings.md` (15-row difference list against the draft and the real screenshot, decisions, risks). Register B-373 (B-359 marked as superseded in layout), TESTING T192, CHANGELOG line.
- Changed: `SportQuick.kt` (panel rebuilt: 352.5 dp, dim 0.62, 22.5 sp heading, hub-local `QuickRow` / `QuickSwitchRow` / `QuickSelectRow`, description lines, NEW badges, focus requester on the first row itself), `SportQuickLogic.kt` (`isNew`, `title`, `description`), `DictT321.kt` (+3 texts, 16 languages), tests `SportQuickLogicTest` +4, `DictT321Test` (15 rows, +1). `ToggleRow`, `SelectRow`, `PillButton`, `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, the settings and their stored keys untouched.
- Checks that ran: JVM `SportFilterLogicTest` + `DictT321Test` + `SportQuickLogicTest` 143/143 (Kotlin 2.0.21 compiler jars from /opt/gradle-8.14.3/lib + JUnit 4.13.2, not Gradle); behaviour-check 1127 markers 0 missing; ui-check 0 over baseline (a 3 dp knob radius was replaced by `DS.RadiusHub`); protected-check (base 79191b7) no change; english-check (base 79191b7) TEXT/COMMENT/MSG 0, CODE and KEY lines are German translation keys (same pattern as T-321a to g); focus-check 0; untranslated-check 0. Not run: Gradle, lint, device. `/impeccable` not available as a tool; the task file table is the critique. `/ui-system` followed.
- Open for the maintainer: D2 reminder choice decided by the maintainer: keep the switch (draft's "15 min before" is not built); NEW badges are static; no "On" / "Off" word and no caret (draft); long reminder description kept (draft has a short one); "Start tab" label kept (draft "Home tab"); dim 0.62 covers the score overlay example; three new texts not checked by native speakers; first-row focus, popup anchor and zoom inside the scrolling column unverified on a device.
- Next: T-321i Team Match Center (branch claude/t-321i-team-center-r2, started from this branch).

## UPDATE 2026-12-17 (52) - T-321g Favorites and Channels tabs (branch claude/t-321g-favorites-channels-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321g-favorites-channels.md` (15-row difference list against the draft and the real screenshots, decisions, risks). Register B-372 (B-355 marked as superseded in layout), TESTING T191, CHANGELOG line.
- Changed: `SportUi.kt` (`HubAddTile`, `HubFavNextRow`, `HubChannelTile`, `HubBroadcastRow`; `HubCardFrame`, `HubRowFrame`, `LiveCrest` now `internal`, `HubCardFrame` got `padV` / `gap` / `exact`, `HubRowFrame` got `onMenu`), `SportLeague.kt` (`HubFavorites` list, `FavTeamCard` rebuilt, `FavNextRow` removed), `SportChannels.kt` (list rebuilt, `ChannelTile` removed), `SportFilterLogic` (`favLiveBadge`, `favWhen`, `favSub`, `favCardWidth`), `Epg.kt` (`weekdayShort`, `dayNumLabel`), `DictT321.kt` (+2 texts, 16 languages), tests `SportFilterLogicTest` +9, `DictT321Test`. `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `HubCardBox`, `LogoTile`, `MatchRow` untouched; data, filters, reminders, empty state and OK actions untouched.
- Checks that ran: JVM `SportFilterLogicTest` + `DictT321Test` 131/131 (Kotlin 2.0.21 compiler jars from /opt/gradle-8.14.3/lib + JUnit 4.13.2, not Gradle); behaviour-check 1122 markers 0 missing; ui-check 0 over baseline; protected-check (base 79191b7) no change; english-check (base 79191b7) TEXT/COMMENT/MSG 0, the two CODE lines and the KEY lines are German translation keys passed to `HubHead` / `Text`; focus-check 0; untranslated-check 0. Not run: Gradle, lint, device. `/impeccable` not available as a tool; the task file tables are the critique. `/ui-system` followed.
- Open for the maintainer: the sub-tabs Competitions, Players, Sports stay (draft shows only "My teams"), as chips at the right of the heading line; the empty state of Favorites is unchanged (the draft has none; the dashed boxes are only the new "Add" tile); fixed 160 dp card height; count line "3 of 5 · Right: more" only with more than three teams; the sport chip row cut by "Favorites only" was already closed in T-321b; two new texts not checked by native speakers; card width, zoom space and focus paths unverified.
- Next: T-321h Quick settings panel (branch claude/t-321h-quick-settings-r2, started from this branch).

## UPDATE 2026-12-17 (51) - T-321f Leagues and Teams tabs (branch claude/t-321f-leagues-teams-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321f-leagues-teams.md` (11-row difference list against the draft and the real screenshots, decisions, risks). Register B-371 (B-354 marked as superseded in layout), TESTING T190, CHANGELOG line.
- Changed: `SportUi.kt` (`HubTile`, `hubStandingsItems`; `HubCardFrame` `padH`, `HubRowFrame` `fill`), `SportLeague.kt` (`HubLeagues`, `HubTeams` rebuilt, `TileRow` removed), `SportBar.kt` (`HubDropdown` blank label and `height`, `HubHead` `size` / `raw`), `Ui.kt` (`Field`: optional `leading`, `textSize`, `padStart`, defaults unchanged), `AppIcons.kt` (`AIcon.Search`), `SportFilterLogic` (`standingsColDp`, `standingsFontSp`, `showGroupName`), `DictT321.kt` (+1 text, 16 languages), tests `SportFilterLogicTest` +6, `DictT321Test`. `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `LogoTile`, `standingsItems` untouched; data, filters and OK actions untouched.
- Checks that ran: JVM `SportFilterLogicTest` + `DictT321Test` 121/121 (Kotlin 2.0.21 compiler jars from /opt/gradle-8.14.3/lib + JUnit 4.13.2, not Gradle); behaviour-check 1113 markers 0 missing; ui-check 0 over baseline; protected-check (base 79191b7) no change; english-check (base 79191b7) TEXT/COMMENT/MSG/CODE 0, KEY and UI lines are German translation keys; focus-check 0; untranslated-check 0. Not run: Gradle, lint, device. `/impeccable` not available as a tool; the task file tables are the critique. `/ui-system` followed.
- Open for the maintainer: no "All leagues" button and heading "Popular leagues" instead of "Top leagues"; the Teams dropdown lists one league (draft: "All"); league name heading on Teams only with "My teams"; table crest 24 dp, last column bold by position; 34 dp columns with five or more columns; the new search hint text is not checked by native speakers; tile text width and the six-column table are unverified on a screen.
- Next: T-321g Favorites and Channels (branch claude/t-321g-favorites-channels-r2, started from this branch).

## UPDATE 2026-12-17 (50) - T-321e Archive tab (branch claude/t-321e-archive-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321e-archive.md` (11-row difference list against the draft and the real screenshot, decisions, risks). Register B-370 (B-358 marked as superseded in layout), TESTING T189, CHANGELOG line.
- Changed: `SportBar.kt` (`HubToggle`, `HubHint`), `SportUi.kt` (`HubArchiveRow`), `SportArchive.kt` (day row with `HubChip` + `HubToggle`, search spinner, `HubHint`, private `ArchiveRow` removed), `SportFilterLogic` (`archiveScore`, `archiveScoreBelow`, `archiveBadge`), `DictT321.kt` (+2 texts, 16 languages, split from the old combined hint), tests `SportFilterLogicTest` +8, `DictT321Test`. `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `Badge` untouched; Archive data, matching and the OK action untouched.
- Checks that ran: JVM `SportFilterLogicTest` + `DictT321Test` 114/114 (Kotlin 2.0.21 compiler jars from /opt/gradle-8.14.3/lib + JUnit 4.13.2, not Gradle); behaviour-check 1107 markers 0 missing; ui-check 0 over baseline (a 3 dp knob radius was replaced by `DS.RadiusHub`); protected-check (base 79191b7) no change; english-check (base 79191b7) TEXT/COMMENT/MSG/CODE 0, KEY and UI lines are German translation keys; focus-check 0; untranslated-check 0. Not run: Gradle, lint, device. `/impeccable` not available as a tool; the task file table is the critique. `/ui-system` followed.
- Open for the maintainer: competition column 150 dp (draft 120 dp); teams symmetric around the score (draft left-aligned block); the empty area under a short list is not filled (the draft pins the hint to the foot too); a long cricket score is never put under the names while "Hide results" is on (it would reveal the result); two new texts not checked by native speakers; channel column 195 dp and the day row without sideways scroll are unverified on a real screen.
- Next: T-321f Leagues and Teams (branch claude/t-321f-leagues-teams-r2, started from this branch).

## UPDATE 2026-12-17 (49) - T-321d Overview (branch claude/t-321d-overview-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321d-overview.md` (12-row difference list against the draft and the real screenshot, decisions, risks). Register B-369 (B-351 marked as superseded in layout), TESTING T188, CHANGELOG line.
- Changed: `SportUi.kt` (`HubHero`, `HubLiveCard`, `HubResultCard`, `HubLeagueTile`, `HubTodayRow`, `HubUpcomingRow`, `HubGrid`; `LiveCrest` hides its abbreviation once the logo has loaded, which also affects Live and Schedule), `SportBar.kt` (`HubHead`, `HubMore`, `HubButton`), `SportHub.kt` (`HubOverviewBody`, `YourGamesPanel`, model `chanCount` / `liveTotal`), `SportLeague.kt` (news heading), `SportFilterLogic` (`cardScore`, `leagueAbbr`, `splitLeagueLine`), `DictT321.kt` (+2 texts, 16 languages), tests `SportFilterLogicTest` +10, `DictT321Test`. `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `HubCardBox`, `LogoTile`, `HubSectionTitle` untouched. `MatchCard(compact)` / `CompactMatchCard` have no caller now (left in place).
- Checks that ran: JVM `SportFilterLogicTest` + `DictT321Test` 105/105 (Kotlin 2.0.21 compiler jars from /opt/gradle-8.14.3/lib + JUnit 4.13.2, not Gradle); behaviour-check 1100 markers 0 missing; ui-check 0 over baseline; protected-check (base 79191b7) no change; english-check (base 79191b7) TEXT/COMMENT/MSG/CODE 0, the KEY and UI lines are German translation keys in `Lang.tr(...)` / `Text(...)` (same pattern as `LiveRow`); focus-check 0; untranslated-check 0. Not run: Gradle, lint, device. `/impeccable` not available as a tool; the task file table is the critique. `/ui-system` followed.
- Open for the maintainer: up to 8 league tiles (draft: one row of 4); no tail on upcoming rows of "Your games today"; score separator stays " – " (draft " : "); "Watch live" green when not focused; fixed 189 dp hero row; new focus stops at the section buttons (unverified); two new texts not checked by native speakers.
- Next: T-321e Archive (branch claude/t-321e-archive-r2, started from this branch).

## UPDATE 2026-12-17 (48) - T-321c Schedule tab (branch claude/t-321c-schedule-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321c-schedule.md` (difference list against the draft and the real screenshot, decisions, risks). Register B-368 (B-353 marked as superseded in layout and OK action), TESTING T187, CHANGELOG line.
- Changed: `SportBar.kt` (`HubDayChip`, `HubDayBar`), `SportUi.kt` (`ScheduleRow` rebuilt on the `LiveRow` pattern), `SportHub.kt` (`HubSchedule`), `SportFilterLogic` (`scheduleLead`, `dayHeading`), `Epg.kt` (three date labels), `DictT321.kt` (+2 texts, 16 languages), tests `SportFilterLogicTest` +9, `DictT321Test`. `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName` untouched. `DateSelector` now has no caller (left in place).
- Open for the maintainer: OK on every Schedule row now opens the Match Center (a running game with a channel no longer starts it there); the draft's third hint part (Left / Right changes the day) is not built because Left / Right only moves the cursor; teams are centred around the score like on Live (draft left-aligns them); first column 78 dp; focus path of the day row (unverified).
- Next: T-321d Overview (branch claude/t-321d-overview-r2, started from this branch).

## UPDATE 2026-12-17 (47) - T-321a Live tab (branch claude/t-321a-live-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321a-live.md` (difference list against the draft and the real screenshot, decisions, risks). Register B-367 (B-352 marked as superseded in layout), TESTING T186, CHANGELOG line.
- Changed: `SportUi.kt` (`LiveRow` rebuilt, `LiveTeam`, `LiveCrest`), `SportHub.kt` (`HubLive`: heading, dropdown right, hint line), `SportBar.kt` (`HubChip` + `caret`/`height`, `HubDropdown`), `SportFilterLogic` (`longScore`, `liveBadge`, `liveNote`), `DictT321.kt` + `Lang.kt` (3 texts, 16 languages), tests `SportFilterLogicTest` +9, `DictT321Test` 7. `FilterPill`, `DropdownPill`, `FRow`, `TeamName` untouched.
- Open for the maintainer: hint line has no "Menu: Remind me, Favorite" (nothing to remind on a running game, no per-game favourite); long OK now opens the Match Center; focus path to the moved dropdown (unverified); competition column 150 dp.
- Next: T-321c Schedule (branch claude/t-321c-schedule-r2, started from this branch).

## UPDATE 2026-12-17 (46) - T-321b shared tab bar and sport bar (branch claude/t-321b-bars-r2)

- Done in code, **not built, not device tested**. Task file `docs/tasks/T-321b-bars.md` (difference list, decisions, risks). Register B-366, TESTING T185, CHANGELOG line, `DS.RadiusHub` (4.5 dp) in `Ui.kt` and `docs/DESIGN.md`.
- Changed: `SportBar.kt` (`HubTab`, `HubChip`, `HubIconButton`, fade; `HubSportBar` rebuilt), `SportHub.kt` (tab row: quick settings button outside the scrolling row), `SportFilterLogic.chipCount`, `SportFilterLogicTest` +3. `FilterPill` and `TopTab` untouched. The old B-133 marker in the register now points at `HubTab(`.
- Checks that ran: JVM `SportFilterLogicTest` 68/68 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 1081 markers 0 missing; ui-check 0 over baseline; protected-check and english-check (base 79191b7) clean; focus-check 0. Not run: Gradle, lint, device. `/ui-system` read and followed except one point: sizes are plain dp/sp from the draft (not `dpx`), see the task file. `/impeccable` not run as a tool; the draft comparison table in the task file is the critique.
- Open for the maintainer: active chip text is white as in the draft PNG (brief said green text); bars are larger than before (draft sizes).
- Next: T-321a Live (branch claude/t-321a-live-r2, started from this branch).

## UPDATE 2026-12-17 (55) - T-322 step F: guide word index (branch claude/gifted-planck-togyk5)

- E/C run 19:00 (English-only playlist): cold 3.9 s, warm 1 12.5 s = first full guide match after the scan; warm 2 0.3 s.
- Done in code, **not device tested**: `GuideWordIndex` (`SportChannelIndexLogic.kt`), index built in `SportWatch.guideScan`, gate in `resolve`, `SportData.gameKeys`/`matchesKeys`. Register B-377 extended, TESTING T199, CHANGELOG.
- Checks: 116/116 pure sport tests + `SportSlotsTest` 4/4 (kotlinc 2.0.21); behaviour-check 0 missing; ui/focus/english/protected clean. Not run: Gradle, device.
- Next: maintainer runs `t322-sport-perf.cmd -Push`. Open: CI debug key (needs approval). Next free: T-324, B-372, TESTING T192.

## UPDATE 2026-12-17 (54) - T-323 Sports Hub Back to the tab row (branch claude/gifted-planck-togyk5)

- Maintainer request during T-322: Back in the hub content went straight into the sidebar. Now: content -> chosen tab -> sidebar; "All Sports channels" -> "Channels" tab first. Task file `docs/tasks/T-323-sports-hub-back-to-tab.md`, register B-378, TESTING T198, CHANGELOG.
- Changed: `SportHubLogic.kt` (`back`), `SportHub.kt` (focus tracking and `BackHandler` above the tab row; overlaps with T-321 UI work only there), `SportHubLogicTest.kt`.
- Checks: `SportHubLogicTest` 17/17 (kotlinc 2.0.21); behaviour-check, ui-check, focus-check clean. Not run: Gradle, device.
- Next free: T-324, B-372, TESTING T199.

## UPDATE 2026-12-17 (53) - T-322 steps E and C: guide matching without garbage, stale builds stop (branch claude/gifted-planck-togyk5)

- Done in code, **not device tested**. Register B-377 (B-040 and Overview markers updated), TESTING T197, CHANGELOG.
- Changed: `SportMatchLogic.kt` (`has`), `SportLogic.kt` (`Slot.folded`), `SportData.kt` (`matchesFolded`), `SportWatch.kt` (`slotMatches`, folding in `guideScan`), `SportHub.kt` (`buildOverview(alive)`, cancellation in `HubOverview`), `SportPerf.kt`, tests.
- Checks: 96/96 pure sport tests + `SportSlotsTest` 4/4 (kotlinc 2.0.21); behaviour-check 0 missing; ui/focus/english/protected clean. Not run: Gradle, device.
- Next: maintainer runs `t322-sport-perf.cmd -Push`. Open: CI debug key (needs approval). Next free: T-323, B-378, TESTING T198.

## UPDATE 2026-12-17 (52) - T-322 A/B measured: cold 3.0 s (was 25.4 s); warm 1 slow by guide text matching (branch claude/gifted-planck-togyk5)

- Stick run `docs/quality/t322-sport-perf-20261217-1806/`. Cause of the 13 to 18 s builds (code reading, not proven): guide part of `resolve` after the scan sets `version` (string garbage in `SportMatchLogic.has`), plus a build of the cold opening that kept running.
- Proposed: step E (allocation-free `has`, guide texts folded once in the scan), narrowed step C (cancel stale builds), CI debug key (needs approval). Details in the task file.
- Next free: T-323, B-377, TESTING T197.

## UPDATE 2026-12-17 (51) - T-322 steps A and B: channel word index, guide scan reused (branch claude/gifted-planck-togyk5)

- Done in code, **not device tested**, no Gradle here. Register B-376, TESTING T196, CHANGELOG. Details in the task file.
- Changed: new `SportChannelIndexLogic.kt`, `SportChannelIndexLogicTest.kt`; `SportData.kt` (`prepareIndex`, `channelsFor`), `SportWatch.kt` (index after the filter, `guideScan`, `setSlots` early return), `SportWatchLogic.kt` (`GuideScanLogic`), `SportHub.kt` (guide `LaunchedEffect`, outside the Overview composables), `SportPerf.kt` (`chan-index` line), tests.
- Checks: 94/94 pure sport tests (kotlinc 2.0.21), behaviour-check 0 missing, ui/focus/english/protected clean. Not run: Gradle, device.
- Next: maintainer runs `tools\device-test\t322-sport-perf.cmd -Push`; then step C after T-321d. Next free: T-323, B-377, TESTING T197.

## UPDATE 2026-12-17 (50) - T-322 step 0 measured on the stick, plan revised (branch claude/gifted-planck-togyk5)

- Stick run `docs/quality/t322-sport-perf-20261217-1656/`: cold Overview with all 48 games after 25.4 s, almost all of it in the first per-game channel name match (`channelsFor`, chMs up to 17.2 s, builds running in parallel); warm 0.3 to 0.4 s. Sports channel filter and network are not the cause. The TV guide sports scan runs at every opening (7.7 to 11.8 s) and resets the stored hits.
- Revised plan in the task file: A word index for `channelsFor` (same result), B guide scan once, C one build at a time (after T-321d), D only if needed. Old steps 2, 4, 5 postponed or dropped.
- Script: reads until quiet, new columns `full`, `games`, `guide`. Parsed and dry-run here.
- Next: maintainer decides E1 to E3. Next free: T-323, B-376, TESTING T196.

## UPDATE 2026-12-17 (49) - T-322 step 0: Sports Hub timing lines (branch claude/gifted-planck-togyk5)

- Done in code, **not device tested**, no Gradle here. Test builds only; nothing changes for users. Register B-375, TESTING T195, CHANGELOG.
- Changed: new `SportPerfLogic.kt`, `SportPerf.kt`, `SportPerfLogicTest.kt`; hooks in `SportHub.kt` and `SportWatch.kt`.
- Checks that ran: `SportPerfLogicTest` 5/5 (kotlinc 2.0.21), behaviour-check 1091/0, ui-check, focus-check, untranslated-check, english-check, protected-check clean. Not run: Gradle, device.
- Device script `tools/device-test/t322-sport-perf.cmd` (CI build, install, cold and warm opening, summary) with the test-build extra `autotest_sport`; parsed and dry-run here, not run on Windows.
- Next: maintainer runs `t322-sport-perf.cmd -Push` (or the B-375 steps by hand) and sends `SUMMARY-sport.txt`; then steps 2 and 4. Steps 1 and 3 wait for T-321d in `dev` (the maintainer works on the hub UI in parallel).
- Next free: T-323, B-376, TESTING T196.

## UPDATE 2026-12-17 (48) - T-322 plan: Sports Hub overview appears faster (branch claude/gifted-planck-togyk5)

- Plan only, awaiting approval: `docs/tasks/T-322-sports-hub-faster-overview-PLAN.md` (causes C1 to C6 read from the code, steps 0 to 5, decisions D1 to D4). Base `claude/t-321b-bars`.
- Main suspect (not measured): `buildOverview` waits for the full sports channel filter and channel matching before anything shows.
- Checks: none (no code changed). Next free: T-323, B-375, TESTING T195.

## UPDATE 2026-12-17 (47) - T-321b Sports Hub tab bar and sport bar (branch claude/t-321b-bars)

- Done in code, **not device tested**, no Gradle here. Task file `docs/tasks/T-321b-bars.md` (gap list, deviations, critique, checks). Register B-367 (B-133 marker moved to `HubTab`), TESTING T186, CHANGELOG line.
- Changed: `SportBar.kt` (new hub-local `HubTab`, `HubChip`, `HubIconButton`, `HubSportBar` rebuilt), `SportHub.kt` (tab row: quick settings button fixed at the right edge). No new texts, shared `TopTab` and `FilterPill` unchanged.
- Checks that ran: behaviour-check 1087/0 missing, ui-check 0 over baseline, focus-check 0, untranslated-check 0, protected-check and english-check (HEAD) clean. Not run: Gradle, JVM tests (no logic added), device.
- Open: "More" chip of the draft not built; focus path from the last tab to the quick button unverified; maintainer screenshot wanted.
- Next: T-321c (Schedule). Next free: B-368, TESTING T187.

## UPDATE 2026-12-17 (46) - T-321a Sports Hub Live screen (branch claude/t-321a-live)

- Done in code, **not device tested**, no Gradle here. Task file `docs/tasks/T-321a-live.md` (gap list, deviations, checks). Register B-366, TESTING T185, CHANGELOG line.
- Changed: `SportHub.kt` (HubLive), `SportUi.kt` (LiveRow, LiveCrest, LiveTeam, HubDropdown, HubKeyHints), new `LiveRowLogic.kt`, `DictT321.kt`, `Lang.kt`, tests `LiveRowLogicTest`, `DictT321Test`.
- Checks that ran: JUnit 13/13 (kotlinc 2.0.21), behaviour-check 0 missing, ui-check/focus-check/untranslated-check clean, protected-check and english-check (base HEAD) clean. Not run: Gradle, device.
- Open: hint line omits "Menu: Remind me, Favorite" (see task file); maintainer screenshot wanted.
- Next: T-321b (shared tab bar and sport bar). Next free: B-367, TESTING T186.

## UPDATE 2026-12-17 (45) - T-320c step 1: bake candidate switches and `-Preset Bake` (branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested, script not run**. Test builds and the device script only; the app for users is unchanged (mask 0, mask2 0). Task file `docs/tasks/T-320-home-gpu-cost.md` (section T-320c: mask design, bit table, decisions, risks).
- Mask design: a **second mask** `bb_mask2` / property `debug.ipvio.bb2` (not a `Long`): the old mask is an `Int` with only bit 30 free, so no old value, type or command line changes and the T-320a/b presets run as before (the script sends `bb_mask2` only when not 0; an intent with `bb_mask` and without `bb_mask2` resets mask2 to 0). Log line `BBMASK2 <n>`; `describe` names both.
- Bits of mask2: `BAKE_HALF` 1, `SETTLE_LONG` 2 (700 ms), `SHADE_LIVE` 4 (reading shade drawn live over the baked picture(s), group buffer instead of paint alpha while fading), `BAKE_IDLE` 8 (kept: not the same as SETTLE_LONG, see decision 3). All four = 15.
- `t320-gpu-sweep.ps1 -Preset Bake` (10 runs, mask:mask2): 0:0, 16384:0, 2:0, 64:0, 0:1, 0:2, 0:4, 0:8, 0:15, 64:15. `-Masks "64:15"` is accepted too. Default list, `-Preset Backdrop`, `-Masks` as before.
- Commit `6d3b694`, CI `build.yml` run **50052885389 green**. Checks that ran: JVM 66/66 (kotlinc 2.0.21 + JUnit, not Gradle), behaviour-check 1077 markers 0 missing (two old signature markers updated), english-check and protected-check (base HEAD) clean, ui-check 0 over baseline, focus-check 0, untranslated-check 0. Not run: PowerShell (script parse), device.
- Register B-365, TESTING T184, CHANGELOG line. Next free: T-321, B-366, TESTING T185.
- Orchestrator check: `t320-gpu-sweep.ps1` parses (PowerShell 7.4 parser, 0 errors); a dry run of `-Preset Bake` with stand-in adb and
  gh went through all 10 runs and sent `--ei bb_mask2 <n>` only for the runs with a second mask. Not run: Windows PowerShell 5.1, the stick.
- Next: the maintainer runs `tools\device-test\t320-gpu-sweep.cmd -Run <CI run> -SkipAdd -Preset Bake` (about 30 minutes); then T-320c step 2 (default change) from the numbers.

## UPDATE 2026-12-17 (44) - T-320b sweep evaluated (branch claude/pensive-feynman-4k6z11)

- The maintainer ran `t320-gpu-sweep.cmd -Run 50041582520 -Preset Backdrop` on the stick (merged build with Discover and Sports Hub;
  the run ended on Home, no Discover step). Files in `docs/quality/fire-tv-gpu-sweep-2026-12-17/backdrop-run-1238/`; the morning run
  is in `t320a-run-0944/`. Evaluation table in `docs/tasks/T-320-home-gpu-cost.md` (section "Result of the T-320b sweep").
- Result: only the whole backdrop off (16384: top p95 19 ms, rows 12 ms) and the reading shade off (67108864: 44 / 57 ms) help. Live
  preview, trailer, drawing the picture and the cross-fade are not the cost. Suspect (not proven): the per-title work (decode, software
  bake, hardware copy), started by every key because the test rests 400 ms and the billboard follows after 300 ms.
- Privacy fix: four copied `run.log` files held the Windows user path (copied by hand after a failed push, past the script's scrubbing);
  replaced with `<repo>`. Older commits still hold it (no force push). The sweep script now names its folder with the time
  (`fire-tv-gpu-sweep-<date>-<HHmm>`), so a second sweep on the same day no longer overwrites the first. PowerShell 7.4 parse: 0 errors.
- Next: T-320c (bake candidates, then the default change). Next free: T-321, B-365, TESTING T184.

## UPDATE 2026-12-17 (43) - Discover and Sports Hub merged into the optimisation branch (branch claude/pensive-feynman-4k6z11)

- Merged `origin/claude/test-discover-sports` (Discover T-275a-h, Sports Hub T-262a-h, T-263 compile review, the merge fix
  of `SportArchive`) and the last docs commit of `origin/claude/t-275-discover` into this branch. Their sections follow below
  this branch's own sections, unchanged except for the renumbering note here.
- Kept from this branch (the optimisation work must not be undone): T-310 looping animations (`LoopAnimLogic`,
  `rememberLoopPhase`, stepped on weak devices). Dropped from the Discover branch: its own T-298 "endless loading animations
  read while drawing" (`IdleMotionLogic`, `loopValue`, `shimmerAlpha()`), because T-310 replaces it with the same effect plus
  steps on weak devices; its register entry B-307 (T-298) and TESTING T134 (T-298) are removed. Its task file
  `docs/tasks/T-298-idle-loading-animations.md` stays for the record and is marked superseded.
- ID clashes renumbered (Discover side): B-335 -> B-363 (Settings > Discover, T-275d), B-336 -> B-364 (Discover menu entry and
  screen, T-275e), TESTING T162 -> T182 (T-275c), T163 -> T183 (T-275d). The older sections below still use the old numbers.
  The T-298 ID is used twice in the history (weak-device import analysis here, idle animations there).
- Merge fixes after the first CI run (run 50040869976 failed at `compileDebugKotlin`): an automatically merged hunk in
  `DetailScreen.kt` called the dropped T-298 `shimmerAlpha()`; it uses this branch's `shimmerColor()` again (T-310).
- Discover first-run step skipped during the automatic device test: `DiscoverIntroLogic.askInSetup(..., autoTest)` returns false
  while `AutoTest.running`, so the test's playlist add on a fresh install ends on Home as the T-318/T-320 measurements need.
  Test `DiscoverIntroLogicTest.noSetupStepWhileTheAutomaticDeviceTestRuns` (6/6 locally with kotlinc + JUnit, not Gradle).
- Result: commit `8cdc490e`, CI `build.yml` run **50041582520 green** (unit tests, debug and bench artifacts). Checks that ran:
  behaviour-check 1070 markers 0 missing, english-check (only the existing Sports Hub dictionary keys), protected-check (only the
  approved new pref `ipvio_discover`), ui-check 0 over baseline, focus-check 0, untranslated-check 0. The optimisation files
  (`LoopAnimLogic`, `BillboardPerfLogic`, `AutoTest`, `AutoLogLogic`, `LivePreview`, `Ui`, `LoadingOverlay`, `BrowseScreen`,
  `DetailScreen`, `tools/device-test/`) are byte-identical to before the merge; `HomeKeepLogic.homeIsBase` only gained a
  `discover` parameter with default false. Menu indices 0-12 are unchanged (Discover is 13), so `autotest_tab` still works.
  **Not device tested.** Next for the maintainer: `tools\device-test\t320-gpu-sweep.cmd -Run 50041582520 -Preset Backdrop`.
- Next free after the merge: T-321, B-365, TESTING T184.

## UPDATE 2026-12-17 (42) - T-320b backdrop split and candidate bits (branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested, script not run**, commit `0d24536`, CI `build.yml` run **50036626665 green**. Test builds and the device script only; the app for users is unchanged (mask 0). Task file `docs/tasks/T-320-home-gpu-cost.md` (section T-320b: code reading with line references, bit table, decisions, risks).
- 8 new bits in `bb_mask` from 4194304: off `NO_LIVE_PREVIEW`, `NO_TRAILER`, `NO_BB_PIC`, `NO_BB_FADE` (also a candidate), `NO_READ_SHADE`; candidates `LIVE_LATE` (3 s rest), `LIVE_KEYS` (a key stops the preview), `LIVE_SURFACE` (SurfaceView instead of TextureView, no shade over the video). `BACKDROP_CANDIDATES` = 973078528 (LIVE_LATE + LIVE_KEYS + LIVE_SURFACE + NO_BB_FADE). Old bits unchanged.
- Code finding: the live preview (`LivePreview.kt`) uses an own ExoPlayer and a `TextureView` (a window redraw for every video frame, so a cost that does not depend on keys). Starts only after 1.5 s of rest, so a key every 400 ms may not reach it. Not proven; the masks decide. The trailer is a WebView under the Compose view and is not on the Live-first-row path.
- Script: `t320-gpu-sweep.ps1 -Preset Backdrop` (12 masks: 0, 16384, the 8 bits, 16 own layer, 973078528); default list and `-Masks` unchanged. **Not parsed by PowerShell** (none here; bracket counts balanced, PowerShell 5.1 syntax): the orchestrator parses it.
- Checks that ran: `BillboardPerfLogicTest` + `HeroSlideLogicTest` 24/24 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle); behaviour-check 1007 markers 0 missing (the marker of the reading shade line in B-index was updated); english-check, protected-check clean; ui-check 0 over baseline; CI green. Register B-336, TESTING T163, CHANGELOG line.
- Command for the maintainer: `tools\device-test\t320-gpu-sweep.cmd -Run 50036626665 -Preset Backdrop` (about 35 minutes; add `-SkipAdd` only when the test app of that run already holds the playlist; `-StickIp <ip>` if needed). Send `docs/quality/fire-tv-gpu-sweep-<date>/SUMMARY-gpu.txt`. Then T-320c (default change from the numbers).
- Orchestrator check: `t320-gpu-sweep.ps1` with `-Preset Backdrop` parses (PowerShell 7.4 parser) and a dry run with stand-in adb and gh went through all 12 masks, the summary table and the scrubbed copy. Not run: Windows PowerShell 5.1, the stick.
- Next free: T-321, B-337, TESTING T164.

## UPDATE 2026-12-17 (41) - T-320a test-build switches and GPU sweep script (branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested, script not run**, commit `6703a51`, CI `build.yml` run **50005316174 green** (debug and bench artifacts). Test builds and the device script only; the app for users is unchanged (mask 0). Task file `docs/tasks/T-320-home-gpu-cost.md` (list of 10 drawing steps with code references, bit table, decisions, risks).
- 14 new bits in `bb_mask` (256 to 2097152): off switches `NO_HERO_PIC`, `NO_HERO_TEXT`, `NO_CARD_ZOOM`, `NO_LIST_LAYER`, `NO_LIST_CLIP`, `NO_BB_INFO`, `NO_BB_BACKDROP`; candidate fixes `HERO_LOW_RES` (half-size bake), `HERO_CUT`, `HERO_CALM_KEYS` (no slide change within 5 s of a key), `NO_WIDE_ZOOM`, `NO_PARALLAX`, `NO_HERO_LAYER`, `SCROLL_CUT`. Old bits unchanged. `BBMASK <n>` line in logcat when a mask arrives. Register B-335, TESTING T162, CHANGELOG line.
- Script `tools/device-test/t320-gpu-sweep.cmd` (+ `.ps1`): playlist add with the debug APK of the run, bench APK install and compile, 16 masks x parts "top" and "rows" (30 s each), `SUMMARY-gpu.txt`, scrubbed copy to `docs/quality/fire-tv-gpu-sweep-<date>/`, commit and push (`-NoPush`, `-SkipAdd`, `-Masks "0,32768"`, `-StickIp`).
- Checks that ran: `BillboardPerfLogicTest` + `HeroSlideLogicTest` 21/21 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle); behaviour-check 1001 markers 0 missing; english-check, protected-check (base HEAD) clean; ui-check 0 over baseline; CI green; bracket count of the script balanced. PowerShell 7.4.6 parser: `t320-gpu-sweep.ps1` parses without errors (run later, after the first session was refused). No dry run with stand-in adb. Not run: Windows PowerShell 5.1, adb, the stick, Gradle tests on device.
- Command for the maintainer: `tools\device-test\t320-gpu-sweep.cmd -Run 50005316174` (about 45 minutes; TV on, stick connected, `-StickIp <ip>` if needed). Send `docs/quality/fire-tv-gpu-sweep-<date>/SUMMARY-gpu.txt` (it is pushed by the script). Then T-320b (the fix).
- Orchestrator check: `t320-gpu-sweep.ps1` parses (PowerShell 7.4 parser) and a dry run with stand-in adb and gh (masks 0, 256, 4161536, 512; `-SkipAdd -NoPush`) went through install, compile, both key parts, the mask check, the summary table and the scrubbed copy. Not run: Windows PowerShell 5.1, the stick.
- Next free: T-321, B-336, TESTING T163.

## UPDATE 2026-12-17 (40) - T-318 comparison on the Fire TV stick evaluated (branch claude/pensive-feynman-4k6z11)

- Maintainer's runs of 17 Dec (commit `38e0bfc`, `t318-compare.ps1`): evaluated in `docs/quality/fire-tv-t318-compare-2026-12-17.md`.
  The German notes file of the run folder was replaced by it (CLAUDE.md section 4). The provider's host name in four copied
  log lines was replaced by `<provider>`; the script now does that itself and also copies `logcat-problems.txt` and `exit-info.txt`.
- New build (CI 49930126124): cold start 589-889 ms, U1 1.1-1.2 s, whole window 4.8-4.9 s after the start: start targets met.
  Arrow keys on Home p95 73-89 ms, frames of 200 ms or more in every key test: missed. GPU p95 about 70 ms, main thread fine.
  Baseline vs new keys not comparable (the baseline APK ignores the T-319 Home extra and stayed in the rows: GPU p95 19.5 ms;
  the new build returned to the Hero at the top every 15 s: 67-68 ms). Points at the top of Home; not proven.
- T-319 works on the stick (logcat copy, key tests end on Home, phase b PASS). The baseline "hang" was the old APK's missing
  result files, not an app hang.
- Next: T-320 (GPU cost at the top of Home: test-build switches, one sweep run, then the fix). Next free: T-320, B-335, TESTING T162.

## UPDATE 2026-12-17 (39) - T-318 measurements handed to the maintainer's PC session (branch claude/pensive-feynman-4k6z11)

- T-319 checked by the orchestrator: CI run 49930126124 green (debug and bench artifacts). The T-319 script parses (PowerShell
  7.4 parser) and its logcat reassembly matched `AutoLogLogic.reassemble` on a generated capture, including an incremental
  read that stops mid-line. Not run: Windows PowerShell 5.1, adb, the stick.
- The cloud session cannot reach the PC (no Remote Control folder offered). The device runs go to the Claude Code session on
  the maintainer's PC: `docs/tasks/HANDOFF-T318-measure-on-pc.md` (baseline 49888224342 against new 49930126124, each
  playlist add with the debug APK of the same run, then `start-test.cmd -Bench -Run <id> -Restarts 3`, plus one
  `-RefreshDue` run for the new build; results to `docs/quality/fire-tv-t318-compare-<date>.md`).
- One-step script for the maintainer: `tools/device-test/t318-compare.cmd` (+ `.ps1`): runs steps 1 to 6 of the handoff,
  copies the readable result files (scrubbed) to `docs/quality/fire-tv-runs-<date>/` and pushes them. Checked in the cloud:
  parses (PowerShell 7.4) and a dry run with stand-in adb and test script (renaming, retry, copy, scrubbing). Not run on Windows.
- Next: the maintainer runs the script (or the PC session the handoff) and pushes the results; then evaluation and, for missed targets, further T-318 fix
  rows. Next free: T-320, B-335, TESTING T162.

## UPDATE 2026-12-17 (38) - T-319 measurement fix (branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested, script not run**, commit `faf0014`, CI `build.yml` run 49930126124 green. Test builds (debug, bench) and the device script only; the app for users is unchanged. (1) The automatic test also writes every result file, live dump and progress line to logcat (tag `IPVIO-AUTO`, `AUTO1|...` chunks of at most 3,000 characters, web addresses replaced, empty `.done` message at phase start); `weak1-autotest.ps1` reads the app folder first and rebuilds the files from `logcat.txt` otherwise, logs the source once and saves `files-ls.txt`. (2) Intent extras `autotest_home` (Home tab 0, focus on the content via `AppNav.homeSignal`) and `autotest_tab` (log line with the shown tab); the key test sends them before it and every 15 s, saves `key-<name>.png`, and the summary says "NOT ON HOME" for another tab. Decisions in `docs/tasks/T-319-measurement-fix.md`.
- Files: `AutoLogLogic.kt`, `AutoLogLogicTest.kt` (new), `AutoTest.kt`, `MainActivity.kt`, `Nav.kt`, `tools/device-test/weak1-autotest.ps1`, task file, register B-334, TESTING T161, CHANGELOG line.
- Checks that ran: `AutoLogLogicTest` 19/19 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle); behaviour-check 995 markers 0 missing; english-check and protected-check (base HEAD~1) clean; ui-check 0 over baseline; CI green. Not run: device, the PowerShell script (no PowerShell here; only the brace count was compared).
- Device steps for the maintainer: 1. Add the playlist with the debug APK of CI run 49930126124 (`weak1-autotest.cmd -Run 49930126124 -NoEmulatorStart -KeepAvdConfig -Quick`, once). 2. `tools\device-test\start-test.cmd -Bench -Run 49930126124 -Restarts 3`. 3. Check `run.log` ("result files are read from: ..."), `files-ls.txt`, `key-early-1.png` / `key-settled.png` and the lines "ended on Home" in `SUMMARY.txt`. 4. For the comparison repeat 1 and 2 with the baseline run 49888224342 only if its debug key still matches (otherwise the playlist must be added again with that run's debug APK; the order is always: debug APK of run N adds the playlist, then `-Bench -Run N`). Send both `SUMMARY.txt`. B-334 steps 1-5.
- Next free: T-320, B-335, TESTING T162.

## UPDATE 2026-12-17 (37) - first T-318 device runs evaluated (branch claude/pensive-feynman-4k6z11)

- Maintainer's Fire TV runs of 16 Dec (commit `8c79ff3`, baseline build CI 49888224342) evaluated in
  `docs/quality/fire-tv-t318-2026-12-16.md`. The German notes file was translated (`ANALYSIS-fire-tv-2026-12-16.txt`,
  CLAUDE.md section 4) and the Windows user name removed from the run logs (public repository).
- Results: bench cold start 991 ms (debug 7.1-7.5 s: cause A1 confirmed); main thread is not the bottleneck (p95 7.5 ms);
  the GPU is (p95 65 ms early on Home at the baseline). U1, window time and idle check of the bench build missing: bench phase
  b timed out because the result files on shared storage were not read; the key test can leave Home (screenshot showed
  Settings). weak1 run not usable (emulator ended). Rows T-318b to f not measured yet.
- Next: T-319 measurement fix (logcat fallback for the result files, key test returns to Home), then the comparison run
  baseline vs CI 49904538128 on the stick. Waits for the maintainer. Next free: T-319, B-334, TESTING T161.

## UPDATE 2026-12-16 (36) - T-318g database-first start, design only (chain 3 row 7; branch claude/pensive-feynman-4k6z11)

- Done (commit `4f4e22b`, CI `build.yml` run 49904538128 green): design file `docs/tasks/T-318g-database-first-start.md`. No app code, nothing stored, nothing measured. Recommendation: option A (keep the start) until the numbers of rows 1 to 6 show the whole-window target missed; then option B (two stages: essential window first, rest read from the database in the start queue and applied once, three subtasks g1 to g3, each needs approval; touches the protected IPTV core). C (all from the database) and D (faster reader, new format) rejected.
- Files: `docs/tasks/T-318g-database-first-start.md` (new), `docs/tasks/CHAIN-fast-start.md` (row 7 done), `CHANGELOG.md` (one docs line).
- Checks that ran: behaviour-check, english-check, protected-check (see commit). Not run: anything on a device (no app code).
- Chain 3 finished (rows 1 to 7). Device runs for the maintainer: baseline = CI run 49888224342 (row 1), newest = run of row 6 (49901992236): `weak1-autotest.cmd -StartOnly -Bench -Run <id> -NoEmulatorStart -KeepAvdConfig` and the stick (`start-test.cmd` style), send `SUMMARY.txt`. Row steps: B-328 to B-333 in the register.
- Next free: T-319, B-334, TESTING T161.

## UPDATE 2026-12-16 (35) - T-318f lighter first frame (chain 3 row 6; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested, nothing measured**, commit `a73a5c8`, CI `build.yml` run 49901992236 green. `Reminders.init/schedule`, `AudioLevel.init` and `LiveSync.start` moved out of the first composition into one effect that runs after the first frame (when Home showed its rows, at the latest 4 s; live sync only while the app is in front). Stay in front, with reasons: `PlayerSync` (player from a reminder), `DeadLinks` (badges and list filter), wish-box texts, the stores Home reads, the `onCreate` inits. Decisions in `docs/tasks/T-318f-lighter-first-frame.md`.
- Files: `LateInitLogic.kt`, `LateInitLogicTest.kt` (new), `MainActivity.kt`. Register B-333, TESTING T160, CHANGELOG line.
- Checks that ran: `LateInitLogicTest` 5/5 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 988 markers 0 missing; english-check and protected-check (base HEAD) clean; ui-check 0 over baseline; CI green. Not run: device.
- Device steps: B-333 steps 1-6 (reminder card and notification, restart keeps reminders, audio level mode kept, live sync); bench: compare "Start: onCreate ... first frame ..." with run 49899927997, and read the new line "Start: late init after N ms, took N ms".
- Note: the local branch of the cloud session was an unrelated old history; work was done on `chain3-work` (tracks the remote branch) and pushed to `claude/pensive-feynman-4k6z11`.
- Next: row 7 (T-318g, design file only). Next free: T-319, B-334, TESTING T161.

## UPDATE 2026-12-16 (34) - T-318e cheaper Home frame (chain 3 row 5; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested, nothing measured**, commit `0624b62`, CI `build.yml` run 49899927997 green (first run 49899578323 failed on a wrong reference, fixed). The Hero at the top of Home is one baked picture with its two gradients (radial vignette gone), baked pictures (Hero and billboard) are copied to hardware bitmaps on API 26+, poster cards drop gradient and placeholder once the poster has loaded. Decisions in `docs/tasks/T-318e-cheaper-home-frame.md`.
- Files: `HomeFrameLogic.kt`, `HeroBaked.kt` (new), `BillboardBake.kt`, `HomeScreen.kt`, `Components.kt`, `DemoMode.kt`, `BillboardPerfLogic.kt`, tests `HomeFrameLogicTest.kt` (new), `BillboardPerfLogicTest.kt`. Register B-332, TESTING T159, CHANGELOG line.
- Checks that ran: `HomeFrameLogicTest`, `BillboardPerfLogicTest`, `BillboardBakeLogicTest` 40/40 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 984 markers 0 missing; english-check and protected-check (base HEAD) clean; ui-check 0 over baseline; CI green. Not run: device.
- Device steps: B-332 steps 1-7; bench: compare `--ei bb_mask 0` with `224` (32 + 64 + 128 = old Hero layers, software bitmaps, fills under posters): `DrawFrame` median and frames over 16.7 ms on Home idle and moving between rows, `weak1-autotest.cmd -StartOnly -Bench -Run 49899927997`. Check that no strip or black flash shows at a Hero slide change or while scrolling.
- Note: the local branch of the cloud session was an unrelated old history; work was done on `chain-work` (tracks the remote branch) and pushed to `claude/pensive-feynman-4k6z11`.
- Next: row 6 (T-318f). Next free: T-319, B-333, TESTING T160.

## UPDATE 2026-12-16 (33) - T-318d daily refresh in a calm moment (chain 3 row 4; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `6e89123`, CI `build.yml` run 49896822145 green. The silent start refresh (stored list on screen, playlist due) waits for 60 s after Home's first rows and 20 s without keys (at most 10 minutes; never while something plays), then pauses at the parser guards and between download chunks while keys are pressed (one pause at most 10 s, all together 3 minutes). While it waits the list does not count as loading; a viewer's reload, add, switch or remove ends the wait and runs at once. Decisions in `docs/tasks/T-318d-calm-refresh.md`.
- Files: `RefreshCalmLogic.kt`, `RefreshTestHook.kt` (new), `PlaylistStore.kt`, `MainActivity.kt`, `StartupLogic.kt` (4 s delay removed), `weak1-autotest.ps1` (`-RefreshDue`, not run), `RefreshCalmLogicTest.kt` (new), `StartupLogicTest.kt`. Register B-331 (new), TESTING T158, CHANGELOG line.
- Checks that ran: `RefreshCalmLogicTest` 9/9 and `StartupLogicTest` (32 tests together; kotlinc 2.0.21 jars + JUnit, not Gradle); behaviour-check 976 markers 0 missing; english-check and protected-check (base HEAD) clean; ui-check 0 over baseline; CI green. Not run: device, PowerShell script.
- Device steps: B-331 steps 1-8; bench script `weak1-autotest.cmd -StartOnly -Bench -Run 49896822145 -RefreshDue ...` (Diagnostics "Refresh: silent update started after N s", N at least 60; frames in the first 60 s after U1 and during key bursts in the refresh).
- Note: the local branch of the cloud session was an unrelated old history; work was done on `chain3-work` (tracks the remote branch) and pushed to `claude/pensive-feynman-4k6z11`.
- Next: row 5 (T-318e). Next free: T-319, B-332, TESTING T159.

## UPDATE 2026-12-16 (32) - T-318c one start queue for every device (chain 3 row 3; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `a7bbfb0`, CI `build.yml` run 49894085927 green. Background work runs one job at a time in a fixed order on every device: source index, search index, genre detection, language versions, migration, shrink, WorkManager setup, sports, Trakt/MDBList, update check, other playlists. Each waits for U1 (cap 3 min, 10 on weak), its turn and 3 s without keys; a hanging job frees its place after its hold time (45 s, 2 min for migration/shrink, 5 s for jobs that only start their own work). Not queued: start-up load, stored guide copy, private categories, cover index, counts/top lists, daily refresh (row 4). Decisions in `docs/tasks/T-318c-one-start-queue.md`.
- Files: `StartQueueLogic.kt`, `StartQueue.kt` (new), `MainActivity.kt`, `PlaylistStore.kt`, `StartupLogic.kt`, `Calm.kt` (weak-only rules removed), `StartQueueLogicTest.kt` (new), `StartupLogicTest.kt`. Register B-330 (new), B-317 and B-324 updated, TESTING T157, CHANGELOG line.
- Checks that ran: `StartQueueLogicTest` 11/11, `StartupLogicTest` 26/26 (kotlinc 2.0.21 jars + JUnit, not Gradle); behaviour-check 970 markers 0 missing; english-check and protected-check (base HEAD) clean; ui-check 0 over baseline; CI green. Not run: device.
- Device steps: B-330 steps 1-7; bench script `weak1-autotest.cmd -StartOnly -Bench -Run 49894085927 ...` (Diagnostics start lines in order, frames in the first 60 s after U1, no job while keys are pressed).
- Next: row 4 (T-318d). Next free: T-319, B-331, TESTING T158.

## UPDATE 2026-12-16 (31) - T-318b calm Home slideshow (chain 3 row 2; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `2ed93e3`, CI `build.yml` run 49890917192 green. The Home slideshow bar is gone (plain dots); the slideshow starts 20 s after U1, stops 2 min after the last key (picture stays), a key runs it again; picture cut below memory tier 2 and with Motion off, fade at most 300 ms on tier 2; text changes with the picture. `hero_sec` unchanged. Decisions in `docs/tasks/T-318b-calm-home.md`.
- Files: `HeroSlideLogic.kt` (new), `HomeScreen.kt`, `StartupLogic.kt` (`StartGate.homeShownAtMs`), `Calm.kt`, `HeroSlideLogicTest.kt` (new). Register B-329 (B-321 bar text and two markers removed), TESTING T156, CHANGELOG line.
- Checks that ran: `HeroSlideLogicTest` 7/7 (Kotlin 2.0.21 compiler jar from Gradle's lib folder + JUnit, not Gradle; `kotlinc` is not on the path here); behaviour-check 961 markers 0 missing; english-check and protected-check (base HEAD) clean; ui-check 0 over baseline; CI green. Not run: device.
- Device steps: B-329 steps 1-6; bench script idle check (60 s after the start settled and 3 minutes later; target at most 20 frames per minute in the first 2 minutes, at most 2 afterwards), `weak1-autotest.cmd -StartOnly -Bench -Run 49890917192 ...` as in update (30).
- Next: row 3 (T-318c). Next free: T-319, B-330, TESTING T157.

## UPDATE 2026-12-16 (30) - T-318a honest measurement (chain 3 row 1; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `253060f`, CI `build.yml` run 49888224342 green (debug and `ipvio-stream-bench` artifacts). New build type `bench` and its CI step; `TestBuildLogic` is the one rule for test hooks (AutoTest, LoadProfile, billboard mask); one Diagnostics line per start (`Start: onCreate ... first frame ...`); the test builds write autotest result files to the app folder on shared storage; `weak1-autotest.ps1` has `-Bench` (needs `-StartOnly`), `-Run <id>`, a compile step with a separate "not compiled" start, the main/render/GPU frame split, frames of 200 ms or more and thread CPU at 5/15/30 s. Decisions in `docs/tasks/T-318a-honest-measurement.md`.
- Files: `app/build.gradle.kts`, `.github/workflows/build.yml`, `TestBuildLogic.kt` (new), `AutoTest.kt`, `LoadProfile.kt`, `BillboardPerfLogic.kt`, `MainActivity.kt`, `tools/device-test/weak1-autotest.ps1`, `TestBuildLogicTest.kt` (new). Register B-328, TESTING T155, CHANGELOG line.
- Checks that ran: `TestBuildLogicTest` 6/6 and `BillboardPerfLogicTest` 7/7 (kotlinc 2.0.21 + JUnit); behaviour-check 958 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline; CI green. Not run: device, the PowerShell script (first run may need small fixes).
- Device steps for the maintainer (baseline = run 49888224342): 1. `weak1-autotest.cmd -Run 49888224342 -NoEmulatorStart -KeepAvdConfig -Quick` with the debug APK once, to add the playlist (same key as the bench APK of that run). 2. `weak1-autotest.cmd -StartOnly -Bench -Run 49888224342 -NoEmulatorStart -KeepAvdConfig` on the stick; same with `start-test.cmd` style arguments and on weak1. 3. Send `SUMMARY.txt` (cold start not compiled / compiled, frame split, frames over 200 ms, `threads-*.txt`). A later run has another debug key: add the playlist again with that run's debug APK.
- Next: row 2 (T-318b). Next free: T-319, B-329, TESTING T156.

## UPDATE 2026-12-16 (29) - T-318 approved; chain 3 started (branch claude/pensive-feynman-4k6z11)

- The maintainer approved every subtask of T-318 and asked for a chain with one Sonnet session (effort medium) per row:
  `docs/tasks/CHAIN-fast-start.md` (rows T-318a to T-318g, plans, prompt, orchestrator `session_01TqbddjBa1S7j1tE9E4UCiY`).
- Found while writing the chain (row 1 brief): `run-as` does not work in a non-debuggable build (the device script uses it),
  and the CI debug key may differ between runs (the script then uninstalls the test app and its stored playlist).
- No app code changed. Next: row 1 (T-318a). Next free: T-319, B-328, TESTING T155.

## UPDATE 2026-12-16 (28) - T-318 plan: fast, smooth start (branch claude/pensive-feynman-4k6z11)

- **Plan only**, no app code changed: `docs/tasks/T-318-fast-smooth-start.md` (analysis with code references, options, subtasks
  T-318a to T-318g, targets, storage impact, device test steps). Waits for the maintainer's approval.
- Main findings: every number so far (6.7 s cold start, about 60 ms per Home frame) comes from the **debuggable test build**
  (no R8, never precompiled), so T-318a first adds a non-debuggable `bench` build and a frame-time split (needs approval:
  build type and CI step). The Hero slideshow at the top of Home is not baked (picture plus three full-size gradients, radial
  vignette, 1.1 s cross-fade every 9 s) and still redraws without end; the daily playlist refresh starts 4 s after the stored
  list without waiting for calm (stick: about 100 s download, 92 s parse, 146 s database while Home is used); on non-weak
  devices all start jobs run at once.
- Recommended order: T-318a measurement → b calm slideshow → c one start queue for every device → d daily refresh in a calm
  moment → e cheaper Home frame / f lighter first frame (only if the split shows it) → g database-first start (design only,
  if needed).
- Checks that ran: behaviour-check (docs only). Not run: Gradle, device.
- Next: maintainer approval of T-318 (which subtasks, the visible slideshow change, the `bench` build type and CI step).
  Next free: T-319, B-328, TESTING T155.

## UPDATE 2026-12-16 (27) - weak-device follow-up and handoff for a fast, smooth start (branch claude/pensive-feynman-4k6z11)

- Since (26): autotest quick phases a/b, answers the content question, live file, guide start lines; device test script for
  emulator and real devices (`start-test.cmd`, cold start, arrow-key frame times, idle frames, time limits on adb); the Home
  slideshow bar moves in one-second steps below memory tier 2 (B-321, `LoopAnimLogic.barStepped`/`barFill`), the main cause of
  the endless redraw (weak1 12/s, Fire TV 30/s). `LoopAnimLogicTest` 10/10 (kotlinc + JUnit). Results in
  `docs/quality/weak1-autotest-2026-12-16.md`. Bar fix not yet measured on the Fire TV stick.
- Next: new session, Opus high: analyse and write the plan **T-318 fast, smooth start** from `docs/tasks/HANDOFF-fast-start.md`;
  no app code before approval. Next free: T-318, B-328, TESTING T155.

## UPDATE 2026-12-16 (26) - T-317 port of PR #378: one crash handler per process (chain 2 row 9, last row; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `8d3a560`, CI `build.yml` run 49806925156 green. `CrashLog.install` runs its installer once per process (`InstallOnce`, synchronized, flag set after success); the handler body, the original-handler delegation and the `ipvio_crash` record are unchanged. PR docs left out (ID clash). The pull request itself is untouched. Chain 2 is finished.
- Files: `CrashHandlerLogic.kt` (new), `Mem.kt`, `CrashHandlerLogicTest.kt` (new); task file `docs/tasks/T-317-port-pr-378.md`. Register B-327, TESTING T154, CHANGELOG line.
- Checks that ran: `CrashHandlerLogicTest` 3/3 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 950 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline; CI debug build and unit tests green. Not run: device.
- Note: the local clone had an unrelated old history; it was reset to the remote branch (old one kept as local branch `backup-local-old`, not pushed).
- Device steps: B-327 (recreate the main screen several times, one controlled crash in a test build gives one record and the usual system behaviour).
- Next free: T-318, B-328, TESTING T155.

## UPDATE 2026-12-16 (25) - T-316 port of PR #374: additional playlists follow their own refresh plan (chain 2 row 8; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `08750e1`, CI `build.yml` run 49805681722 green. Each additional playlist is judged by its own plan (or the general plan when shown next to the main list) at the start and in the background job; "Manual only" is never downloaded automatically; both automatic `loadExtras(network = true)` calls are now `!startup && !scheduled`; explicit Reload, adding and missing-copy recovery still download. Per-playlist time `t_<key>` written for every downloaded additional list (new value, existing key pattern). Side effect: the background job no longer starts an "At every start" main plan. Left out: worker `refreshError` check, PR docs (ID clash). The pull request itself is untouched.
- Files: `PlaylistRefreshLogic.kt`, `PlaylistRefresh.kt`, `PlaylistStore.kt`, `MainActivity.kt`, `Updater.kt`, `PlaylistRefreshLogicTest.kt`; task file `docs/tasks/T-316-port-pr-374.md`. Register B-326, TESTING T153, CHANGELOG line.
- Checks that ran: `PlaylistRefreshLogicTest` 14/14 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 948 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline; CI debug build and unit tests green. Not run: device.
- Device steps: B-326 (main "At every start" + second list "Manual only": restart downloads only main; reload by hand downloads the second; hourly shown list only after an hour; deleted copy is recovered).
- Next: chain 2 row 9 (PR #378). Next free: T-317, B-327, TESTING T154.

## UPDATE 2026-12-16 (24) - T-315 port of PR #376: guide prepared on the worker (chain 2 row 7; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `80fef86`, CI `build.yml` run 49804228983 green. Channel list and wanted ids are built on the guide worker; `EpgMatchLogic.match` builds its normalised-id and name indexes only when a channel needs them; programme text that is not stored is not read. Left out of the PR: moving `job?.cancel()` before the "no address" return (behaviour change), its docs lines (ID clash). A cheap `none { LIVE }` check stays on the caller so the old status behaviour holds. The pull request itself is untouched. Gain **not measured**.
- Files: `Epg.kt`, `EpgMatchLogic.kt`, `EpgMatchLogicTest.kt`; task file `docs/tasks/T-315-port-pr-376.md`. Register B-325, TESTING T152, CHANGELOG line. No storage, key or string change.
- Checks that ran: `EpgMatchLogicTest` 12/12 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 945 markers 0 missing; protected-check against HEAD clean; ui-check 0 over baseline; english-check against HEAD reports only the existing German status string (moved line, a translation key); CI debug build and unit tests green. Not run: device.
- Device steps: B-325 (large list: guide reload keeps menus responsive; same programmes for exact, near and no-id channels; stored guide opens after restart; movies-only list shows the no-ids status).
- Next: chain 2 row 8 (PR #374). Next free: T-316, B-326, TESTING T153.

## UPDATE 2026-12-16 (23) - T-313 weak start: background jobs after Home (chain 2 row 6; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `5ae4ddc`, CI `build.yml` run 49802952728 green. On a weak device (small start window rule) genre detection, language versions, movie source index, database migration and shrink wait until Home shows its first rows (`StartGate.homeShown` at U1), at most 10 minutes. Private categories are not delayed (privacy). Not done, with reasons in `docs/tasks/T-313-weak-start-background-reads.md`: database check in parallel to the list read (risk for every user); guide needs no change (already starts when the list is shown; the weak1 miss was the late list). Gain **not measured**.
- Files: `StartupLogic.kt`, `Calm.kt`, `MainActivity.kt`, `HomeScreen.kt`, `PlaylistStore.kt`, `StartupLogicTest.kt`. Register B-324, TESTING T151, CHANGELOG line. No storage, key or string change.
- Checks that ran: `StartupLogicTest` 31/31 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 943 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: device.
- Device steps: B-324 (weak device restart with a large list: S1/U1 times not longer; detail page language versions and movie sources appear after Home).
- Next: chain 2 row 7 (PR #376). Next free: T-315, B-325, TESTING T152.

## UPDATE 2026-12-16 (22) - T-309 plan / file T-314: parser fast paths (chain 2 row 5; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `9093dca`, CI `build.yml` run 49801692011 green. The chain row "T-309" is filed as **T-314** (T-309 is an older task). Per line, the parser no longer runs three case-folding `contains` for catch-up, four for quality tags, the ICU regular expressions for the language prefix and the dash tag, or two trims with copies. Each fast path answers only for plain ASCII (or the en dash), anything else runs the old code, so results are the same. Gain **not measured** (unverified until the next weak-device run).
- Files: `ParseFastLogic.kt` (`prefixEnd`, `dashTag`, `containsFold`), `CatchupLogic.kt`, `LangTagLogic.kt` (`CODES` internal), `Models.kt`, `ParseFastLogicTest.kt`. Task file `docs/tasks/T-314-m3u-parser-fewer-allocations.md`. Register B-323, TESTING T150, CHANGELOG line. No storage, key or string change.
- Checks that ran: `ParseFastLogicTest` 15/15 and 48/48 with the related parser tests (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 939 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: device.
- Device steps: B-323 (M3U list and Xtream login load with the same counts and names; catch-up channel still works; accented names unchanged; weak device parse time in the Diagnostics timing lines not longer).
- Next: chain 2 row 6 (T-313). Next free: T-315, B-324, TESTING T151.

## UPDATE 2026-12-16 (21) - T-308 Xtream API fields (chain 2 row 4; branch claude/pensive-feynman-4k6z11)

- **Part 1 done** in code, **not device tested**, commit `8994af1`, CI `build.yml` run 49799868141 green. `XtreamApi.flat` keeps only the 21 keys `XtreamLogic` reads (`XtreamFieldsLogic.wanted`) and skips all other values (plot, cast, backdrops ...) without making texts of them. The list text and the `.m3u.gz` copy are unchanged. **Part 2 (items straight from the API fields, no M3U text) not done**: the text is the single interface of the streamed pipe, raw file, `.m3u.gz` copy and `Stats` sizes; a second path cannot be compiled or run here and could change ids and counts of every Xtream user. Reasons and a stepwise follow-up plan: `docs/tasks/T-308-xtream-api-fields.md`. The share of the allocation that came from the JSON side is **unverified**; the next weak-device run decides whether the follow-up is needed.
- Files: `XtreamFieldsLogic.kt`, `XtreamApi.kt`, `XtreamFieldsLogicTest.kt`. Register B-322, TESTING T149, CHANGELOG line. No storage, key or string change.
- Checks that ran: `XtreamFieldsLogicTest` 6/6 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 934 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: device.
- Device steps: B-322 (Xtream login on the API path: same counts of channels, movies, series as before; a series with episodes, a movie with a year, a channel with catch-up open as before; weak device: send the Diagnostics Memory and timing lines).
- Next: chain 2 row 5 (T-309). Next free: T-314, B-323, TESTING T150.

## UPDATE 2026-12-16 (20) - T-310 Endless animations (chain 2 row 3; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `95c0658`, CI `build.yml` run 49798110966 green. New `LoopAnimLogic` (OFF / STEPPED / SMOOTH): with "Motion: off" no endless transition runs (before, circle, pulse, loading screen and Home skeleton kept looping with the value unused); on a weak device (`smallImages`) loops move in steps (4 per second, emblem and bars once per second); placeholder cards of unread database pages (one loop per card before) stand still unless the device is strong. `Frames:` lines end with `loops=N`. Files: `LoopAnimLogic.kt`, `Ui.kt`, `LoadingOverlay.kt`, `HomeScreen.kt`, `BrowseScreen.kt`, `MainActivity.kt`, `LoopAnimLogicTest.kt`. Decisions: `docs/tasks/T-310-endless-animation.md`. Register B-321, TESTING T148, CHANGELOG line. No storage, key or string change. The cause of idle frames on the weak1 run stays **unverified** (live preview is the other candidate).
- Checks that ran: `LoopAnimLogicTest` 8/8 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 932 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline (baseline lowered by 2); CI debug build and unit tests green. Not run: device.
- Device steps: B-321 (weak device large reload: emblem and bar move once per second, no `Frames:` in the load; Motion off: all still; strong device unchanged; idle Home: `loops=` absent or 0 in the next `Frames:` line).
- Next: chain 2 row 4 (T-308). Next free: T-314, B-322, TESTING T149.

## UPDATE 2026-12-16 (19) - T-312 Honest numbers in the automatic test (chain 2 row 2; branch claude/pensive-feynman-4k6z11)

- Done in code (test build only), **not device tested**, commit `42be968`, CI `build.yml` run 49796423954 green (first run 49796125234 failed: nullable `Thread?`, fixed). While an automatic test phase runs (`AutoTest.running`) the load profile takes no stack samples (counters only) and the "Database read test", "Database live test" and "Search keys test" wait for the end of the phase (cap 120 min; no comparison with the in-memory list after a wait). Files: `AutoTestLogic.kt`, `AutoTest.kt`, `LoadProfile.kt`, `Catalog.kt`, `AutoTestLogicTest.kt`. Decisions: `docs/tasks/T-312-autotest-honest-numbers.md`. Register B-320 (B-108d marker text updated), TESTING T147, CHANGELOG line. No storage, key or string change.
- Checks that ran: `AutoTestLogicTest` 9/9 (kotlinc 2.0.21 embeddable + JUnit, not Gradle); behaviour-check 929 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline; CI debug build and unit tests green. Not run: device.
- Device steps: B-320 (weak1 autotest: "stack samples off" line, no "Profile ... loading thread" lines, read-test lines only after "phase N done").
- Next: chain 2 row 3 (T-310). Next free: T-314, B-321, TESTING T148.

## UPDATE 2026-12-16 (18) - T-311 `Frames:` lines limited (chain 2 row 1; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `5796bee`, CI `build.yml` run 49794606666 green. New `FrameLogGate` (`FrameStatsLogic.kt`): at most one `Frames:` line per minute (janky windows summed, `windows=N` added), none while `PlaylistStore.loading`, the sum follows after the load. Files: `FrameStatsLogic.kt`, `MainActivity.kt`, `FrameStatsLogicTest.kt`. No storage or string change. Decisions: `docs/tasks/T-311-frames-lines.md`. Register B-319 (B-273 marker updated), TESTING T146, CHANGELOG line.
- Checks that ran: `FrameStatsLogicTest` + `FrameLogGateTest` 12/12 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 927 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-319 (large reload: start lines stay in the log, no `Frames:` inside the load, one summed line after; menus on a weak device: at most one line per minute).
- Next: chain 2 row 2 (T-312). Next free: T-314, B-320, TESTING T147.

## UPDATE 2026-12-16 (17) - weak1 autotest analysed (no code change; branch claude/pensive-feynman-4k6z11)

- Results and analysis: `docs/quality/weak1-autotest-2026-12-16.md`. T-300 works (API: 297,008 entries, 75 MB). Load still slow on weak1 (add 1,503 s, reload 2,799 s): 71 % of the reload parse is blocking garbage collection (3,987 MB allocated for 75 MB). Phase 1 FAIL "list slimmed once" very likely a log artefact (`Frames:` lines push the reload start out of the 300-line log). Phase 2: first titles after 384 s, guide not there within 300 s.
- Proposed, not started: T-308 to T-313 (table in the analysis file). Missing for the analysis: `SUMMARY.txt` and `run.log` of the run (AVD RAM, commit).
- Next free: T-308, B-319, TESTING T146.

## UPDATE 2026-12-16 (16) - T-306 ADR and plan, chain finished (chain row 13; branch claude/pensive-feynman-4k6z11)

- Done as documentation only, no code: `docs/adr/0010-xtream-categories-in-background.md` (Proposed), `docs/tasks/T-306-xtream-background-categories.md`, ADR README row, CHANGELOG line. Decision: per-category background fill not recommended; a two-step load (live first) only after a weak-device measurement (download, parse, "database written", live request time) shows it pays off. Chain row 13 set to `done` (`50cee96`, CI run 49760112329 green). **All 13 rows are finished; no next session.**
- Checks that ran: english-check and protected-check against HEAD clean. Not needed: tests, behaviour-check (no behaviour change). Device steps: none. Please send the Diagnostics timing lines from the weak device after T-300 to T-303; they decide T-304 and T-306 B.
- Next free: T-308, B-319, TESTING T146.

## UPDATE 2026-12-16 (15) - T-304 Multi-row INSERT skipped (chain row 12; branch claude/pensive-feynman-4k6z11)

- Commit `8da444d`, CI run 49759179712 green. **Skipped, no code change.** The plan asks to measure the insert share first; no measurement exists, multi-row INSERT does not reduce the 26 bind calls per row, and the change touches the database write path. Reasons and reopen condition: `docs/tasks/T-304-multi-row-insert.md`. Chain row 12 set to `skipped`.
- Checks: none needed (documentation only). Device steps: none. If you have a "database written" line from the weak device after T-300, send it; it decides whether T-304 is reopened.
- Next: chain row 13 (T-306, ADR and plan only, no code). Next free: T-308, B-319, TESTING T146.

## UPDATE 2026-12-16 (14) - T-307g Live preview on Home off by default on weak devices (chain row 11; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `85a2bc7`, CI `build.yml` run 49758299448 green. "Live preview on the home screen" defaults to off with "Weak device" and "Automatic" on tier 0 while the key `home_preview` is not stored (`SharedPreferences.contains`, no new key); a stored value wins; the player reset writes the device default. Files: `DevicePerfLogic.kt`, `Playback.kt`, `SettingsReset.kt`, `DevicePerfLogicTest.kt`. Decisions: `docs/tasks/T-307g-home-preview-default.md`. Register B-318, TESTING T145, CHANGELOG line.
- Checks that ran: `DevicePerfLogicTest` 8/8 (kotlinc + JUnit, not Gradle); behaviour-check 925 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-318 (1 GB device, fresh data: switch off, no playing preview; switch on survives restart; player reset gives off; normal device on).
- Next: chain row 12 (T-304). Next free: T-308, B-319, TESTING T146.

## UPDATE 2026-12-16 (13) - T-307f Start work one after the other on weak devices (chain row 10; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `24b4829`, CI `build.yml` run 49757277072 green. On a weak device (tier 0 or heap up to 256 MB) the TMDB cover index waits for the stored list read (at most 6 s) and `updater-apply` starts 8 s after the first frame. `Lang.prewarm` and `Trending.loadStored` not moved (reasons in the task file). Files: `StartupLogic.kt` (+ `StartGate`), `MainActivity.kt`, `StartupLogicTest.kt`. No storage or string change. Decisions: `docs/tasks/T-307f-start-in-order.md`. Register B-317, TESTING T144, CHANGELOG line.
- Checks that ran: `StartupLogicTest` 27/27 (kotlinc + JUnit, not Gradle); behaviour-check 923 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-317 (weak device cold start: first rows appear, covers a moment later, update check and backup still run after about 10 s; normal device unchanged).
- Next: chain row 11 (T-307g). Next free: T-308, B-318, TESTING T145.

## UPDATE 2026-12-16 (12) - T-307d Smaller billboard bake on weak devices (chain row 9; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `ed3b3f1`, CI `build.yml` run 49756308593 green. With `DevicePerf.profile.smallImages` ("Weak device", "Automatic" on tier 0) the baked billboard picture is at most 960 x 540 and the cache holds 2 pictures (about 4 MB instead of about 15 MB). Files: `BillboardBakeLogic.kt`, `BillboardBake.kt`, test. RGB_565 source decode not done (banding). No storage or string change. Decisions: `docs/tasks/T-307d-small-billboard-bake.md`. Register B-316, TESTING T143, CHANGELOG line.
- Checks that ran: `BillboardBakeLogicTest` 24/24 (kotlinc + JUnit, not Gradle); behaviour-check 921 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-316 (1 GB device in "Automatic": billboard shows, a little softer; "Memory after Home" shows the bake cache at about 4 MB; "Strong device" sharp again).
- Next: chain row 10 (T-307f). Next free: T-308, B-317, TESTING T144.
- Chain: `create_session` from the parent session may hit the lineage depth limit again; if the next session does not start, start it by hand with the prompt from `docs/tasks/CHAIN-weak-devices.md`.

## UPDATE 2026-12-16 (11) - T-307c Small images and no kept Home in "Automatic" on 1 GB devices (chain row 8; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `873a7ae`, CI `build.yml` run 49753902240 green. `DevicePerfLogic.profile`, "Automatic" on tier 0: `smallImages = true`, `keepHome = false`. Other tiers, "Strong device" and "Weak device" unchanged. No storage change, no UI string. Decisions: `docs/tasks/T-307c-auto-small-images.md`. Register B-315, TESTING T142, CHANGELOG line.
- Checks that ran: `DevicePerfLogicTest` 6/6 (kotlinc + JUnit, not Gradle); behaviour-check 919 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-315 (1 GB device in "Automatic": cards at smaller size, Home built again after a detail page; "Strong device" sharp as before; compare "Memory after Home").
- Next: chain row 9 (T-307d). Next free: T-308, B-316, TESTING T143.
- **Chain paused:** `create_session` failed ("lineage depth 8, limit 8"). The maintainer must start the next session by hand with the prompt from `docs/tasks/CHAIN-weak-devices.md` (row 9, T-307d).

## UPDATE 2026-12-16 (10) - T-307b TMDB cover index read lean (chain row 7; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `34bb6c5`, CI `build.yml` run 49753070102 green. New `SlimIndexLogic.kt` (own flat line reader, shared strings) used by `MetaRepo.loadIndexLocked` instead of one `JSONObject` per title. File, format and writer unchanged. Decisions: `docs/tasks/T-307b-slim-index-lean.md` (keeping only the shown playlist's entries was **not** done: `saveIndex` writes the whole map back and would delete other playlists' entries). Register B-314, TESTING T141, CHANGELOG line.
- Checks that ran: `SlimIndexLogicTest` 8/8 (kotlinc + JUnit, not Gradle); behaviour-check 917 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-314 (start with the old index: covers, ratings, genre sorting as before; Diagnostics "stored covers read" same count, shorter time; not-found titles not asked again; restart loads the new file).
- Next: chain row 8 (T-307c). Next free: T-308, B-315, TESTING T142.

## UPDATE 2026-12-16 (9) - T-307a Diagnostics line "Memory after Home" (chain row 6; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `62476b2`, CI `build.yml` run 49752124896 green. New `HomeMemoryLogic.kt` (line text) and `HomeMemory.kt` (reads heap, native, PSS, window size, slim index count, Coil cache, baked pictures, live preview setting); one call after the U1 milestone in `HomeScreen.kt`, 3 s later, once per process, background thread; read-only accessors in `Meta.kt` and `BillboardBake.kt`. No storage change, no UI string. Decisions: `docs/tasks/T-307a-memory-after-home.md`. Register B-313, TESTING T140, CHANGELOG line.
- Checks that ran: `HomeMemoryLogicTest` 3/3 (kotlinc + JUnit, not Gradle); behaviour-check 915 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-313 (cold start, wait on Home, Diagnostics shows one "Memory after Home" line; no second line after returning to Home; optional `adb shell dumpsys meminfo` to compare PSS). Send the numbers from the weak device and the Fire TV Stick 4K: they decide which of T-307b to g pay off.
- Next: chain row 7 (T-307b). Next free: T-308, B-314, TESTING T141.

## UPDATE 2026-12-16 (8) - T-303 Skip an unchanged refresh (chain row 5; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `459215d`, CI `build.yml` run 49750970744 green. New `ListSignatureLogic.kt`; `PlaylistStore.sameListAsStored` and one early exit in `loadInner`: a downloaded list with the same CRC32 and length as the stored `pl_<key>.m3u.gz` (read from its gzip trailer) and the same language selection is neither parsed nor written again. **No new stored value** (the plan expected one). Not for the streamed Xtream path and not for the background refresh (reasons in the task file). Decisions: `docs/tasks/T-303-skip-unchanged-refresh.md`. Register B-312, TESTING T139, CHANGELOG line.
- Checks that ran: `ListSignatureLogicTest` 7/7 (kotlinc embeddable + JUnit, not Gradle); behaviour-check 913 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: Gradle, device.
- Device steps: B-312 (reload the same M3U address twice: second time Diagnostics "list unchanged ... skipped"; change the list or the language selection: full load; end the app during a reload: old list intact).
- Next: chain row 6 (T-307a). Next free: T-308, B-313, TESTING T140.

## UPDATE 2026-12-16 (7) - T-302 + T-307e Lean start window on weak devices (chain row 4; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `ef5d88c`, CI `build.yml` run 49749778294 green. A weak device (tier 0 or heap up to 256 MB) always uses the small start window (`CatalogModeLogic.smallStart(vodTotal, weak)`, `weakWindow`; `PlaylistStore.weakWindow()`), also for small lists and a first load. Other devices unchanged. VesperTV's 300-per-category cap not ported (reason in the task file). No storage change. Decisions: `docs/tasks/T-302-lean-window.md`. Register B-311, TESTING T138, CHANGELOG line.
- Checks that ran: the three new rules as a copy with JUnit 2/2 (kotlinc, not Gradle, not the real test class); behaviour-check 911 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: whole `CatalogModeLogicTest`, Gradle, device.
- Device steps: B-311 (weak device: small and large list, Home, Movies, Series, Search, own titles show; Diagnostics "Start: window of N titles"; a normal device with a small list still shows the whole list).
- Next: chain row 5 (T-303). Next free: T-308, B-312, TESTING T139.

## UPDATE 2026-12-16 (6) - T-305 No endless reload loop (chain row 3; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `6bcf61b`, CI `build.yml` run 49748501313 green. A load continued automatically (attempt 2 or later, `LoadLogic.leanResume`) runs lean at once (`leanLoad(resumedAfterEnd)`, only shown languages) and the genre detection, search index and movie source index wait up to 15 min (`BgWorkLogic.keepWaiting(resumedLoad)`). `MAX_AUTO` and `autoResume` unchanged (a new stop message would need a new UI string). Memory-only flag `PlaylistStore.leanResume`; no storage change. Decisions: `docs/tasks/T-305-no-reload-loop.md`. Register B-310, TESTING T137, CHANGELOG line.
- Checks that ran: `BgWorkLogicTest` and the `leanResume` rule 4/4 (kotlinc + JUnit with stubs, not Gradle); behaviour-check 909 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline. Not run: the new `CatalogModeLogicTest` assertion, whole `LoadLogicTest`, Gradle, device.
- Device steps: B-310 (force-stop the app while a large list loads, restart: Diagnostics shows "continued load (attempt 2), lean mode"; list finishes; a load by hand shows no such line).
- Next: chain row 4 (T-302 + T-307e). Next free: T-308, B-311, TESTING T138.

## UPDATE 2026-12-16 (5) - T-301 One parse per load (chain row 2; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `4e1af1b`, CI `build.yml` run 49747247407 green. `CatalogModeLogic.Window.dropVod` / `leanLoad`; `PlaylistStore.dbGuard` drops movies and series from memory before `ParseStop`; a weak device (tier 0 or heap up to 256 MB) writes only the shown languages from the start. No storage change. Decisions: `docs/tasks/T-301-one-parse-per-load.md`. Register B-309, TESTING T136, CHANGELOG line. The chain prompt now has a 90 % usage-limit rule (finish the running task, then stop).
- Checks that ran: `CatalogModeLogicTest` 27/28 (kotlinc + JUnit with stubs; the one failure comes from the stub of `CatalogLogic.mb`, not the change); behaviour-check 907 markers 0 missing; english-check and protected-check clean; ui-check 0 over baseline.
- Device steps: B-309 (large list on the weak device: one "list read and parsed" line, Home/Movies/Series open, own titles show, language change needs a new load). Unverified: all screens with a window without movies.
- Next: chain row 3 (T-305). Next free: T-308, B-310, TESTING T137.

## UPDATE 2026-12-16 (4) - T-300 Xtream logins load through the API first (chain row 1; branch claude/pensive-feynman-4k6z11)

- Done in code, **not device tested**, commit `f6087dfe`, CI `build.yml` run 49745627164 green. New `XtreamFirstLogic.kt` + test; `PlaylistStore.download` split into `apiFirst` / `downloadViaList` / old API path. Storage: existing key `xt_api_<key>` gets the new value `false` (API incomplete, stay on get.php); a missing key now means API first. Decisions: `docs/tasks/T-300-xtream-api-first.md`. Register B-308, TESTING T135, CHANGELOG line.
- Checks that ran: `XtreamFirstLogicTest` 8/8 (kotlinc + JUnit, not Gradle); behaviour-check 905 markers 0 missing; protected-check clean; english-check shows only pre-existing German UI keys; ui-check 0 over baseline.
- Device steps: B-308 (add an Xtream login, open a series, play/download an episode, Newly added, a login with failing API, an address with `&category=`). Unverified: Search for episode titles, Sports Hub, catch-up of series with the API list.
- Next: chain row 2 (T-301). Next free: T-308, B-309, TESTING T136.

## UPDATE 2026-12-16 (3) - T-307 plan: memory and time at the start and on Home (branch claude/pensive-feynman-4k6z11)

- Plan only, no code change: `docs/tasks/T-307-home-start-memory.md`. Finding: T-292 to T-297 lower GPU time per frame, not memory (the bake cache adds about 15 MB); memory after opening was never measured. Holders found in the code: stored window (every title up to 60,000), TMDB slim index read whole at every start, full-size images and kept Home in "Automatic" on 1 GB devices, live preview, start threads at the same time.
- Next: T-307a (Diagnostics line "Memory after Home", no approval needed), then the approved subtasks.
- Next free: T-308, B-308, TESTING T135.

## UPDATE 2026-12-16 (2) - T-298 weak devices: playlist import analysis, T-299 diagnostics (branch claude/pensive-feynman-4k6z11)

- Analysis IPVIO vs VesperTV, why a large list does not load on weak devices: `docs/tasks/T-298-weak-device-playlist-import.md`. Main finding: Xtream logins load through `get.php` with every episode (test list 1.83 M entries, 78 % episodes); VesperTV uses the API with episodes on opening. Also: up to three parses after a memory stop, automatic resume repeats a load the system ended, window sized by the heap, every refresh rewrites the database.
- Done in code, **not device tested**: T-299 Diagnostics lines (device memory, last process ends on Android 11+, unfinished load, memory at a memory stop). New `ExitInfoLogic.kt`, `ExitInfo.kt`; one call in `MainActivity.kt`, two lines in `PlaylistStore.loadInner`. Register B-307, TESTING T134. `ExitInfoLogicTest` 8/8 (kotlinc + JUnit, not Gradle).
- Waiting for approval: T-300 (Xtream through the API first), T-301 (one parse per load), T-302 (lean window), T-303 (skip unchanged refresh), T-304 (multi-row insert, measure first), T-305 (no reload loop after a low-memory end), T-306 (later, categories in the background).
- Next step: the maintainer adds the large playlist on the weak device with this build and sends the Diagnostics report; then T-300.
- Next free: T-307, B-308, TESTING T135 (T-307 then used for the Home memory plan).

## Sections from the Discover and Sports Hub branches (merged 17 Dec 2026, old numbers)

## UPDATE 2026-12-17 (7) - T-275h Discover in the backup, docs, release notes draft (branch claude/t-275-discover) - Discover complete in code

- Done in code, **not device tested**: `ipvio_discover` appended to `Backup.NAMES` (decision D5, approved; protected list, nothing renamed). Every backup path uses this one list: "Create backup", "Save to ...", transfer over Wi-Fi, Google Drive (manual and daily), safety copies. Restored with "Settings, profiles and hidden items"; restoring only favorites or history leaves it; older backups leave Discover untouched; an older app skips the unknown name (`known()`). Pool cache (`files/discover/`) not backed up; Google Drive live sync unchanged (fixed channels, no Discover). Docs: FEATURES (section "Discover"), ARCHITECTURE (block, runtime, storage), DIAGRAMS, GOOGLE_DRIVE, ADR 0011 (0010 is taken on `claude/pensive-feynman-4k6z11`). Register B-362 (new), B-335 one sentence. TESTING T181. Release notes draft `docs/release-notes/DRAFT-discover.md` (no version change; merge into `vX.Y.md` and delete when the release is prepared). Details: `docs/tasks/T-275h-discover-backup-and-docs.md`.
- Checks: JVM 89/89 (`DiscoverBackupTest` 6/6 reads `NAMES` from the source text, plus all Discover tests; kotlinc 2.0.21 + JUnit 4.13.2, scratch `Kind`/`Item` stub); behaviour-check 925 markers, 0 missing; english-check 0 findings; protected-check "no change" (the name existed since T-275b; the list change is approved D5, pre-release-check flags "backup file changed"); ui-check 0 over baseline; pre-release-check section 2 (translations) PASS; check-release-notes on the draft: highlights 251/300, only the expected "no CHANGELOG section" error for a draft. Gradle not run. CI `build.yml` run 50038520161 on a1b9d6b5 (unit tests, debug build): green.
- Open (for the maintainer, not decided here): D3 reading; place of "Discover" in the menu (in front of "Settings"); `autoUpdate` not wired; "Start genre detection" from the coverage note (own task, Classifier); native-speaker review of the Discover texts; Discover data restored with settings (not history).
- Confirmed (maintainer, 17 Dec 2026, relayed by the T-275g session and confirmed again directly in the T-275h session): T-275g "Skip for now" = off (also for existing users in the screen), "Customize" = on and opens Settings > Discover, "new user" = `firstInstallTime == lastUpdateTime`. No longer open.
- Next: device test of Discover (list below), then a pull request of `claude/t-275-discover` into `dev` when the maintainer asks. No further Discover subtask.
- Next free (all origin branches, 17 Dec 2026): T-321, B-363, TESTING T182, ADR 0012 (T-275x reserved).

### Discover device test list (Fire TV, maintainer; all **not device tested**)

Steps in full in `docs/BEHAVIOUR-REGISTER.md`. Suggested order on one device with the large playlist and a TMDB key:

1. **B-336 update path** (step 1): update over the current install with a changed menu order: "Discover" in front of "Settings", hidden entries stay hidden.
2. **B-361 intro (existing user)** (steps 1 to 4, 10 to 13): intro on first open, no "Discover pool" line in Diagnostics yet; "Turn on Discover" / "Skip for now" / "Customize" in three profiles.
3. **B-335 Settings > Discover** (steps 1 to 8): tile in "Account", eight switches stay after leaving and after a restart, per profile, reset and clear with confirm, hint without key, no German text, settings search.
4. **B-336 menu and screen** (steps 2 to 11): Settings pill, off = hidden or dimmed with "Off", "Turn on", no-key state, Settings > Menu, bar positions, English and Arabic, second profile.
5. **B-360 picker and results** (steps 1 to 16): three OK presses to five cards, Play (movie plays, series opens detail), Next, Not interested (with and without learning), More like this, My list, last choice kept, time and type filters with "Show any length", MoodPicker off, explanations off, private categories and parental control never shown, English and Arabic, nothing computed when off or without key.
6. **B-362 backup** (steps 1 to 10): create backup, change values, restore (values back, app restarts), undo, Drive with only "Favorites and lists" (Discover unchanged) and with "Settings, profiles and hidden items" (Discover restored), backup from a version before Discover, Wi-Fi transfer, no pool data in the JSON, profile delete clears Discover.
7. **B-361 setup step (fresh install)** (steps 5 to 9): uninstall, install fresh, first playlist: intro full screen; "Turn on Discover", "Skip for now", Back, "Customize"; no step without key.

Measurements (Fire TV stick, large playlist in the database mode, bench or release build, median of 3 if possible):

- **M1 pool build time**: first open of Discover after a cold start with no cache file: Diagnostics line "Discover pool: N titles from M titles with metadata (database) in X ms". Note N, M, X. Repeat with the cache file present (second open after a restart): time to the cards should drop (cache read).
- **M2 heap**: heap shown in Diagnostics before opening Discover, right after the pool line, and after leaving Discover (pool released). Note whether the line "Discover pool: stopped, memory tight" appears (70 % heap guard, no pool, no file).
- **M3 time from the third OK to the cards**: stopwatch or screen recording from the third OK press to the five cards, with the pool already in memory and right after a cold start (pool not built yet). Large list only.
- **M4 no cost when off**: Discover off: cold start, use Home, Live TV, Search, play a channel: no "Discover pool" line, start and navigation feel unchanged (plan criterion 8).

## UPDATE 2026-12-17 (6) - T-275g Discover first-run intro and setup step (branch claude/t-275-discover)

- Done in code, **not device tested**: intro ("Not sure what to watch?", three lines, pills "Turn on Discover", "Customize", "Skip for now") in the Discover screen while the profile has no stored choice and a key works (existing users after the update, D3); the same intro full screen as setup step after the first playlist for new users only (fresh install by `firstInstallTime == lastUpdateTime`, started without a playlist, add screen closed with one, no stored choice, key works). Answers write the existing key `on` (Turn on / Customize = on, Skip and Back = off); no new key. "Customize" opens Settings > Discover. Setup screens (`AddPlaylistScreen.kt`, `ContentChoiceScreen.kt`) not changed; the step is a branch in `MainActivity`. 7 new rows in `DictT275.kt` (15 languages). Register B-361 (new), B-360 marker and step 1, B-336 step 2; TESTING T180. Details: `docs/tasks/T-275g-discover-intro-and-setup.md`.
- To confirm: "Skip for now" = Discover off (also for existing users in the screen), "Customize" = on, the fresh-install rule.
- Checks: JVM 83/83 (`DiscoverIntroLogicTest` 5/5 and all Discover tests; kotlinc 2.0.21 + JUnit 4.13.2, scratch `Kind`/`Item` stub); behaviour-check 922 markers, 0 missing; english-check only German dictionary keys (CODE 4); protected-check no change; ui-check 0 over baseline; focus-check 0 findings; pre-release translation check PASS (7/7). Compose files not compiled here. CI `build.yml` run 50036148965 on a017d4a7 (unit tests, debug build): green.
- Open: device test B-361 (fresh install needed for the setup step); native-speaker review of 7 texts. Carried over: D3 reading, place of "Discover" in the menu, `autoUpdate` not wired, "Start genre detection" (own task).
- Next: T-275h (backup/Drive of `ipvio_discover` via `Backup.NAMES`, D5 = yes; docs FEATURES/ARCHITECTURE/ADR "Discover storage"; release notes preparation without version bump) on this branch.
- Next free (all origin branches, 17 Dec 2026): T-321, B-362, TESTING T181 (T-275x reserved).

## UPDATE 2026-12-17 (5) - T-275f Discover picker and results (branch claude/t-275-discover)

- Done in code, **not device tested**: the ready state of the Discover screen is the picker (steps 1 — 2 — 3: "Mood" 10, "Time" 6, "Type" 3 pills; last choice preselected; OK moves to the next row, Up back, Back leaves; accent spinner while computing, picker stays usable) and the results (billboard backdrop and info of the focused card, explanation as a Notice, pills "Play" (focused), "More like this", "Not interested", "My list", "Next", up to five poster cards; widen pill with fewer than five; "No suggestions yet", "Nothing found", low TMDB coverage note). Play = existing `start(item, …)` through the `MainActivity` callback (series open their detail page, as Home); More like this = `CreditsRepo.credits(...).similar` + `DbMatch`/`LibMatch` (Home's "Because you watched" unchanged). Switches `picker`, `personal`, `learn`, `explain`, `useHistory` act; `autoUpdate` not wired (open). New key `last` in `ipvio_discover` (written only with learning on). `DiscoverPool.coverage`, `DiscoverPool.items`. `ModeTab`/`Step` of `AddPlaylistScreen.kt` internal. Leaving the Discover tab clears `DiscoverSession` and calls `DiscoverPool.release()`. 26 new rows in `DictT275.kt` (15 languages). Register B-360 (new; B-336 wording, B-099 marker), TESTING T179. Details: `docs/tasks/T-275f-discover-picker-and-results.md`.
- Checks: JVM 78/78 (`DiscoverScreenLogicTest` 15/15 and all Discover tests; kotlinc 2.0.21 + JUnit 4.13.2, scratch `Kind`/`Item` stub); behaviour-check 918 markers, 0 missing; english-check only German dictionary keys (CODE 12); protected-check no change; ui-check 0 over baseline; focus-check 0 findings; pre-release translation check: no ERROR, 3 WARN ("30–60 min" etc. equal to English in bs/hr/sr/es/fr/it, correct there). Compose files not compiled here. CI `build.yml` run 50007282249 on bf93bf5b (unit tests, debug build): green.
- Open: device test B-360 (and B-336 steps 2 and 6); `autoUpdate`; "Start genre detection" from the low-coverage note (touches the Classifier, own task); native-speaker review of 26 texts; timing on a large list. Carried over: D3 reading, place of "Discover" in the menu.
- Next: T-275g (first-run intro + setup step for new users) on this branch.
- Next free (all origin branches, 17 Dec 2026; `claude/test-discover-sports` uses B-350 to B-359 and T170 to T178, `claude/pensive-feynman-4k6z11` T-320): T-321, B-361, TESTING T180 (T-275x reserved).
## UPDATE 2026-12-17 (5) - Test branch claude/test-discover-sports (Discover + Sports Hub rebuild, for one device test)

- Maintainer's wish (17 Dec 2026): test Discover and the Sports Hub rebuild together. `claude/test-discover-sports` = `claude/t-275-discover` (35563cb6, T-275a to e) merged with `claude/t-262h-quick-settings` (b65ae1ed, T-262a to h + T-263 compile review). Test branch only: no pull request; `claude/t-275-discover` and the Sports Hub branches are unchanged. Discover f to h are still being made on `claude/t-275-discover` and must be merged in again for the full test.
- Conflicts resolved: `HomeScreen.kt` (Vesper's Live TV/Sport routes with `snapOpen`, plus the hub's new `onSettings`), `SportHub.kt` and `SportLeague.kt` (hub rebuild taken; T-279 rule kept: four rows that resolved channels while drawing now use `hub.chansShown(g)`: Live rows, Schedule rows, Favorites live and next rows), CHANGELOG, TESTING, register, WORK_STATE (both sides kept).
- **ID collision found:** the Sports Hub branches used B-273 to B-282 and TESTING T91 to T99, which the Vesper line already uses for other entries. In this test branch the Sports Hub ones are renumbered: B-273..B-282 → B-350..B-359, T91..T99 → T170..T178 (register, TESTING, CHANGELOG, WORK_STATE part and the T-262a..h task files). The same renumbering is needed when the Sports Hub goes into `dev`. Task IDs T-262 and T-263 also exist twice (Vesper: frame-time logging, root recomposition; Sports Hub: T-262a..h, compile review); not renamed here, decision for the maintainer.
- Checks: behaviour-check 957 markers, 0 missing. No CI run existed for `claude/t-262h-quick-settings`. CI run 50005491305 on the merge failed to compile: both lines had a private `ArchiveMemory` object in the same package (`ArchivePage.kt`, `SportArchive.kt`); the Sports Hub one is renamed `SportArchiveMemory` (f313252b, in memory only; the same fix is needed when both reach `dev`). CI run 50005739107 on f313252b: green, artifact `ipvio-stream-debug`.

## UPDATE 2026-12-17 (4) - T-275e Discover menu entry and screen shell (branch claude/t-275-discover)

- Done in code, **not device tested**: menu area 13 "Discover" (`MenuLogic.COUNT` 14, in front of Settings in the default and in stored orders), `DiscoverScreen.kt` shell (header "Discover" / "Suggestions by mood and time", "Settings" pill → Settings > Discover; "No TMDB key" + "Add a TMDB key" → Settings > API keys; "Discover is off" + "Turn on"; ready state = placeholder for T-275f). Visibility: own gate `DiscoverMenuLogic.entry(effectiveOn, menuOff)` on top of `menu_hidden` (shown / dimmed with "Off" / hidden); `DEFAULT_HIDDEN`, `menu_hidden`, `menu_ver` untouched (a `menu_ver` step would write stored data and contradict D3). `DiscoverGate.changed()` after each switch. 5 new rows in `DictT275.kt` (15 languages). Register B-336 (B-213 marker moved to the extended sidebar line), TESTING T164. Details: `docs/tasks/T-275e-discover-menu-and-screen.md`.
- To confirm: Discover's place in the menu (in front of Settings for everyone); D3 reading (unchanged).
- Checks: JVM 75/75 (`DiscoverMenuLogicTest` 9/9, `HomeKeepLogicTest` 3/3, menu tests of `CoreLogicTest`/`Round17Test` extracted 8/8, other Discover tests; kotlinc 2.0.21 + JUnit 4.13.2); behaviour-check 914 markers, 0 missing; english-check only German dictionary keys (CODE 6); protected-check no change; ui-check 0 over baseline; pre-release translation check PASS (5/5). Compose files not compiled here. CI `build.yml` run 50004158283 on b171ec9e (unit tests, debug build): green.
- Open: device test B-336; native-speaker review of 5 texts; T-275f calls `DiscoverPool.release()` when the screen closes.
- Next: T-275f (picker and results, actions) on this branch.
- Next free (all origin branches, 17 Dec 2026): T-320, B-337, TESTING T165 (T-275x reserved).

## UPDATE 2026-12-17 (3) - T-275d Settings > Discover (branch claude/t-275-discover)

- Done in code, **not device tested**: new settings page "Discover" (page 22, tile in the group "Account", the only group with room in the 5 x 4 grid; confirmed by the maintainer on 17 Dec 2026) with "Use Discover", "Show the menu entry when Discover is off", "Mood choice (MoodPicker)", "Personal suggestions", "Learn from my reactions", "Show explanations", "Update automatically", "Use history and progress", and "Reset recommendation profile" / "Clear recommendation history" (danger `ConfirmPill`). Main switch on → off calls `DiscoverPool.off()`. `DiscoverSettingsLogic.reasonText` maps `discover.reason.*` to German dictionary keys. `DictT275.kt` (30 rows, 15 languages) registered in `Lang.kt`. Register B-335, TESTING T163. Details: `docs/tasks/T-275d-discover-settings.md`.
- D3 in code: no stored choice + working key = on (`existingUser = true`, new users get a stored choice from T-275g). Still to be confirmed.
- Checks: `DiscoverSettingsLogicTest` 9/9 (all Discover tests 55/55, kotlinc 2.0.21 + JUnit 4.13.2); page type-checked against stubs; behaviour-check 909 markers, 0 missing; english-check only German dictionary keys (CODE 14, KEY 1); protected-check no change; ui-check 0 over baseline; pre-release translation check PASS (30/30). CI `build.yml` run 50002044524 on f1f4ab98 green.
- Open: device test B-335; native-speaker review; `autoUpdate` not wired (T-275f).
- Next: T-275e (menu area 13 "Discover", screen shell, no-key and off states) on this branch.
- Next free (all origin branches, 17 Dec 2026): T-320, B-336, TESTING T164 (T-275x reserved).

## UPDATE 2026-12-17 (2) - T-275c IPVIO Discover candidate pool (branch claude/t-275-discover)

- Branch `claude/t-275-discover` made from `claude/vesper-refactor` d42e2f12 (maintainer, 17 Dec 2026: finish Discover today, do not wait for Vesper in `dev`); `claude/t-275ab-discover-logic` (aa06de52) merged in (no rebase), conflicts in CHANGELOG, TESTING, WORK_STATE resolved by keeping both sides. All Discover subtasks c to h go onto this branch as own commits; no pull request.
- Done in code, not visible, not called yet: `DiscoverPoolLogic.kt` (pure rules, file format) and `DiscoverPool.kt` (`get`, `off`, `release`, `topUp`). Pool = shown playlist titles with TMDB metadata, read from the playlist database in steps of 400 (`Catalog.byMks`, as Home's Top lists) or from the in-memory list, one per TMDB title, at most 12,000; cache `files/discover/pool_<playlist key>.tsv` (new, database mode only). Nothing at app start, nothing with Discover off. `Profiles.SCOPED` now includes `ipvio_discover`. Details: `docs/tasks/T-275c-discover-pool.md`.
- Checks: `DiscoverPoolLogicTest` 15/15 (with T-275a/b tests 46/46; kotlinc 2.0.21 + JUnit 4.13.2); `DiscoverPool.kt` type-checked against stubs; behaviour-check 905 markers, 0 missing; english-check, protected-check (only `ipvio_discover` from T-275b), ui-check clean. CI `build.yml` run 49999131567 on d1bc8070 green.
- Open: build time and heap on the Fire TV not measured (Diagnostics line "Discover pool: ..."); auto update after a playlist update not wired (T-275f if needed); T-275d must call `DiscoverPool.off()`.
- Next: T-275d (Settings group "Discover" + dictionary rows) on this branch.
- Next free (all origin branches, 17 Dec 2026): T-320, B-335, TESTING T163 (T-275x reserved).

## UPDATE 2026-12-17 - T-298 endless loading animations (branch claude/vesper-refactor)

- Done in code, **not device tested**: spinner, grey placeholders, turning emblem and progress sweep read their animated value only while drawing (before: the loading screen and every placeholder were composed again on every frame), and start no animation with "Animations: off". Register B-307 (new), B-089 markers updated, TESTING T134. Details: `docs/tasks/T-298-idle-loading-animations.md`.
- Checks: `IdleMotionLogicTest` 5/5 (kotlinc + JUnit); behaviour-check 905 markers, 0 missing; english-check, protected-check clean; ui-check clean (baseline lowered: HomeScreen, PlayerControls). CI: see the report.
- Open: device test B-307; whether this changes idle_live is not measured.
- Next free: T-299, B-308, TESTING T135.

## UPDATE 2026-12-16 - Device trace comparison recorded (no code change; branch claude/vesper-refactor)

- The maintainer's trace results (old → new) are in `docs/quality/perf-trace-2026-12-16.md`: S2 main thread much faster (`doFrame` > 16.7 ms 178 → 18, average 16.6 → 9.6 ms) but render thread worse (`DrawFrame` > 16.7 ms 61 → 161); S4 and nav still 33–38 ms per `DrawFrame`; S5 unchanged; idle_live 223 `doFrame` calls while idle (old: almost none). No frame timeline in the traces.
- Unknown: which commits "old" and "new" are, and the scenario definitions. idle_live analysed in the code (same file): two candidates (live preview on a `TextureView`, an endless animation that stays composed), no cause confirmed, no change; two Perfetto queries in the file decide it.
- Next free: unchanged (T-298, B-307, TESTING T134).

## UPDATE 2026-12-15 - Billboard GPU load, stages 0 to 4 (T-292 to T-296; branch claude/vesper-refactor)

Order of the maintainer: Home navigation is GPU-bound (`DrawFrame` median 41.7 ms, fill rate), target median at most 5 ms. Task files: T-292 (switches, trace), T-293 (focus rest), T-294 (baked picture), T-295 (cheap fades), T-296 (covered backgrounds), T-297 (own layer, experiment behind bit 16, off by default). Hero stays as it is (maintainer, 15 Dec 2026).

- Done in code, **not device tested, nothing measured**: stages 0 to 4, one commit each (`78f690bd`, `3f3f231a`, `a92aa1ba`, `007c295c`, stage 4 see the report). CI `build.yml` green on the heads of stages 1 (run 49592311967), 2 (49593893822) and 3 (49594809627); stage 0 has no run of its own (its commit was followed by stage 1 before a run was started).
- Measurement switch: bit mask by `--ei bb_mask <n>` or `setprop debug.ipvio.bb <n>`, debug and bench builds only (`BillboardPerfLogic`, `BbSwitch`): 1 focus rest off, 2 baking off, 4 cheap fades off, 8 covered backgrounds painted, 16 own layer (not built). "All old" = 15 (31 behaves the same until T-297 exists). Plan: `docs/tasks/T-297-billboard-own-layer.md`.
- Finding that differs from the order: a 280 ms focus rest existed already (`bbItemState`); T-293 only moved it into tested logic (300 ms). The static overdraw per frame is the lever (T-294 to T-296).
- Open: `Hero` (slideshow) not baked (parallax and other gradients: decision), native screenshots before and after (1080p, 4K), device tests B-302 to B-305, measurement per mask.
- Next free: T-298, B-307, TESTING T134.

## UPDATE 2026-12-14 (19) - List for the maintainer: device tests and measurements (T-291d, T-289, T-290; branch claude/vesper-refactor)

CI `build.yml` green for every commit: T-291d `41f79250` (run 49404384008), T-289 `720160b3` (run 49405746937) and its follow-up `54a9f83b` (run 49406609829), T-290 `df1c4c8a` (run 49407375836). Nothing below is device tested.

**Register entries that need a device test** (steps in `docs/BEHAVIOUR-REGISTER.md`):

| Entry | Subject |
|---|---|
| B-261, B-262 | genres / earlier start entries named by the maintainer (T-243, T-272 line; steps in the register) |
| B-282 | start window (T-272 / T-288 line) |
| B-295 | Home clicks, "Show all" and categories from the database (T-287) |
| B-296 | small start window above 60,000 titles (T-288) |
| B-297 | genre detection target (T-291b); read the Diagnostics lines "Genre detection target" and "Genre detection end" |
| B-298 | genre groups from the database (T-291c) |
| B-299 (new) | text of the "Auto genres" page above 60,000 (T-291d); also read the 15 translations (native speakers) |
| B-300 (new) | Live TV from the database over the home snapshot (T-289) |
| B-301 (new) | Search right after the start (T-290) |

**Measurements** (median of 5 cold starts, bench build, same playlist; protocol in T-284):

- U1: first Home rows (Diagnostics line "U1"). U2: first detail page ("U2", and "U2a" for the database lookup of a click). U3: first Live TV channels ("U3"; new line "U3a" = time of the database read of the live channels). U4: first search hits ("U4", with "S4 search"). S1: start to first titles ("S1").
- Also: "Home (database): Top lists from ..." time (T-291c: lists and genres in one read), time from Home to the first genre row, heap after the genre rows, "Genre detection target" / "end" lines (TMDB requests and seconds, the request rate and daily limit are unverified).
- Open questions the numbers answer: does `Catalog.live` read 56,600 channels in under 2 s (U3a)? Does the Live TV hand-over to the stored list keep the focus? Does the first Search open still take seconds, and where (S6 trace, if needed)?

## UPDATE 2026-12-14 (18) - T-290 Search usable right after the start (branch claude/vesper-refactor)

- Done in code, not device tested: the Search tab opens as soon as the playlist database is readable (before: after the stored list), movie and series hits come from the database without waiting for the live index (live hits follow), the list without private categories is made in the background. Register B-301, TESTING T127. Also in this stretch: the T-289 follow-up (wait for `dbKey`). The S6 trace was not available, the cause of 10.5 s stays unverified. Live channels in the database search were not done (keys file holds movies and series only; a change would be a storage change). Details: `docs/tasks/T-290-search-from-db.md`.
- Checks: `SearchStartLogicTest` 5/5 (kotlinc + JUnit); behaviour-check, protected-check, english-check, ui-check: see the report.
- Open: device test of B-301; U4 measurement.
- Next free: T-292, B-302, TESTING T128.

## UPDATE 2026-12-14 (17) - T-289 Live TV from the database over the home snapshot (branch claude/vesper-refactor)

- Done in code, not device tested: on the Live TV tab over the home snapshot the channels are read once from the playlist database (`PlaylistStore.earlyLive` = `Catalog.live`, T-108d), grouped by the in-memory code and given to the unchanged `LiveTab`; no skeleton for that tab (`HomeSnapshotLogic.computing(..., liveEarly)`); the stored list replaces them with the same order. Fallback = the old skeleton when no database / tight heap. Register B-300, TESTING T126, Diagnostics line `U3a`. No change to `PlayerScreen.kt` or `LiveTab.kt`. Details and limits: `docs/tasks/T-289-live-tv-from-db.md`.
- Checks: `HomeSnapshotLogicTest` 29/29 (kotlinc + JUnit); behaviour-check 882 markers, 0 missing; protected-check, english-check, ui-check clean. CI: see below.
- Open: device test of B-300; measure U3 and `U3a` (time of the database read for 56,600 channels, unverified); focus on hand-over unverified; guide/Sports Hub arrive with the stored list.
- Next free: T-292, B-301, TESTING T127.

## UPDATE 2026-12-14 (16) - T-291d text of the Auto genres page above 60,000 (branch claude/vesper-refactor)

- Done in code, not device tested: for a database list above 60,000 movies and series the "Auto genres" page says "Detecting genres" and that genres come first for the newest titles and the user's titles (about 6,000), not "limit 60,000". One new German key, translated in all 15 columns (8 dictionary files). Register B-299, TESTING T125.
- Checks: translation check of pre-release-check (section 2) passes; behaviour-check, protected-check, ui-check clean; english-check shows only German UI keys.
- Open: device test of B-299; native-speaker review of the new translations.
- Next free: T-292, B-300, TESTING T126.

## UPDATE 2026-12-14 (15) - T-291c genre groups from the database above 60,000 (branch claude/vesper-refactor)

- Done in code, not device tested: for a database list with more than 60,000 movies and series the genre rows of Home / Movies / Series and the "Auto genres" page are built in the background from `MetaRepo.knownKeys()` -> `Catalog.byMks` -> the Top lists' filters -> `GenreLogic.groupsOfDetected` (`HomeDb.lists` with `genres`, `HomeDb.genres`, `HomeData.genresDb`); titles without a genre are left out; lists up to 60,000 unchanged. Register B-298, TESTING T124. The text of `AutoGenresOff` still names the old limit for these lists: left for T-291d (noted in the task file).
- Checks: `HomeDbLogicTest` 3 new run 3/3 (kotlinc + JUnit, scratch `Item` stub). CI `build.yml` run 49402054316 on c05c3156 green; behaviour-check, protected-check, english-check, ui-check clean.
- Open: device test of B-298; G1 measurement; T-291d (texts, translations).
- Next free: T-292, B-299, TESTING T125.

## UPDATE 2026-12-14 (14) - T-291b genre detection target above 60,000 (branch claude/vesper-refactor)

- Done in code, not device tested: `ClassifierLogic.target` / `GENRE_TARGET = 6,000` (proposal, constant used before gate G1 on the maintainer's request); `Classifier.restart` works above 60,000 on the user's titles plus the newest others instead of returning; Diagnostics line "Genre detection target". Genres are detected but not shown (T-291c). Register B-297, TESTING T123.
- Checks: `ClassifierLogicTest` 13/13 (kotlinc + JUnit). CI `build.yml` run 49400259701 on 6fb6238c green.
- Open: G1 measurement (target line, "end" line: requests, seconds), then T-291c and T-291d.
- Next free: T-292, B-298, TESTING T124.

## UPDATE 2026-12-14 (13) - T-291a genre grouping in GenreLogic (branch claude/vesper-refactor)

- Done (CI run 49398693517 on e514ddc6 green): `GenreLogic.kt` (`groups`, `groupsOfDetected`), `ipvioGroups` calls it, `GenreLogicTest` 6/6 (kotlinc + JUnit, includes the memory-equals-database test). No visible change. Maintainer's answers recorded in `docs/tasks/T-291-genres-from-database.md`.
- Open: T-291b to T-291d after gate G1 (maintainer's go).
- Next free: T-292, B-297, TESTING T123.

## UPDATE 2026-12-14 (12) - T-291 plan: automatic genres for lists above 60,000 (branch claude/vesper-refactor)

- Plan only, no code change: the genres are not in the playlist database but come from TMDB metadata per title, so reading them "from the database" means reusing `MetaRepo.knownKeys` + `Catalog.byMks` (as the Top lists do) and a bounded detection target above 60,000; shared pure `GenreLogic` with an equality test; subtasks T-291a to T-291d; no storage change planned. Four decisions for the maintainer in `docs/tasks/T-291-genres-from-database.md`.
- Checks: docs only (behaviour-check, english-check). Unverified: TMDB request rate and daily limit.
- Next free: T-292, B-297, TESTING T122.

## UPDATE 2026-12-14 (11) - T-288 small start window for lists of more than 60,000 movies and series (branch claude/vesper-refactor)

- Done in code, not device tested: the small start window only for lists with more than 60,000 movies and series (`CatalogModeLogic.smallStart`, window `min(windowBudget, 6 MB)`: newest 3,000 movies and 2,000 series plus live channels and references); lists up to 60,000 keep the whole window (holdsAll). `PlaylistStore.shrinkStoredLater` rewrites the stored window once, 45 s after a start (shrinks a larger one, and gives a list up to 60,000 its whole window back after the earlier build 87e272c9). It replaces the version of commit 87e272c9 (one small window for every list) on the maintainer's instruction. Register B-296 (B-282 updated), TESTING T121, ADR 0009, ARCHITECTURE. Follow-up plan T-291 (genres from the database). Details: `docs/tasks/T-288-small-start-window.md`.
- Checks that ran: 8 pure rules with kotlinc + JUnit against a stub (see the task file); behaviour-check, protected-check, english-check; CI `build.yml` run 49397059628 on `0bd9f389` green. Not run: device tests.
- Open: mandatory before `dev`: device tests of B-261, B-262, B-282, B-296 and the gates G0 (U1 to U4, S1) and G1 (maintainer's Fire TV session); T-289 and T-290 are re-planned after G1; T-291 needs a plan.
- Next free: T-292, B-297, TESTING T122.

## UPDATE 2026-12-14 (10) - T-288 step 1 analysis, stopped for the maintainer's decision (branch claude/vesper-refactor)

- Analysis only, no code change: per-screen table (most screens already read the database since T-108 E13 to E29), three visible differences for lists that fit memory (genre rows up to 60,000 titles, provider rows of the Movies and Series tabs, the T-243 duplicate rule without device test), recommended path for existing users (small window written in the background after the first start, next start fast). Details and the five decisions: `docs/tasks/T-288-small-start-window.md`.
- Checks: none needed (docs only). Backup and the Movies/Series tab rows are marked unverified in the table.
- Open: the maintainer's answers to decisions 1 to 5; then step 2.
- Next free: T-291, B-296, TESTING T121.

## UPDATE 2026-12-14 (9) - T-287 Home clicks, "Show all" and categories from the database (branch claude/vesper-refactor)

- Done in code, not device tested: the database is readable before the stored list is shown (`PlaylistStore.enterEarlyDb`, taken back by `leaveEarlyDb` when no list comes), a click on a snapshot row looks the title up by id in the database (parental control, language choice, private categories applied; held as before when not found), "Show all" on database lists and the categories page open over the snapshot, the detail page reads language versions when the database key arrives. Register B-295, TESTING T120, timing line `U2a`. Gate G0 skipped by the maintainer's decision. Details and risks: `docs/tasks/T-287-home-clicks-from-db.md`.
- Checks that ran: `HomeSnapshotLogicTest` 25/25 (kotlinc + JUnit, not Gradle); behaviour-check, protected-check, english-check, ui-check. CI `build.yml` run 49393136766 on `d994f897` green. Not run: device tests.
- Open: device test of B-295; U2 measurement by the maintainer; then T-288 (decision on the database merge rules, T-243).
- Next free: T-291, B-296, TESTING T121.

## UPDATE 2026-12-14 (8) - T-286 timing lines U1 to U4, category counts after Home (branch claude/vesper-refactor)

- Done in code, not device tested: Diagnostics lines U1 (first Home rows), U2 (detail page), U3 (Live TV channels), U4 (search hits), once per process; category counts start after Home's database lists (`CatCounts.homeDone`, upper wait 20 s; the categories page still starts them at once); line "Speed D1" for a slow screen read while a background read runs. Register B-294, TESTING T119. No second connection added: the queue question is unverified (reasons in `docs/tasks/T-286-start-timing-and-db-queue.md`).
- Checks that ran: `SpeedMilestoneTest` 5/5 and `SpeedLogicTest` 4/4 (kotlinc + JUnit, not Gradle). CI `build.yml` run 49389654338 green. Not run: device tests.
- Open: gate G0 (the maintainer measures U1 to U4 and S1, reads the D1 lines), then T-287.
- Next free: T-291, B-295, TESTING T120.

## UPDATE 2026-12-14 (7) - T-285 pull request #385 taken over, renumbered (branch claude/vesper-refactor)

- Done in code, not device tested: merge commit of the PR head `1c7e8ce0` (home snapshot `pl_<key>.home`, `trending_v1.txt`, calm start, held click, skeleton rule) with conflict fixes in `HomeScreen.kt` and four docs, then a renumbering commit: T-275 to T-281 are T-285a to T-285g, B-281 to B-287 are B-287 to B-293, TESTING T99 to T105 are T112 to T118. Details, the `HomeScreen.kt` resolution and the read-through of `PlaylistStore.homeSnap`: `docs/tasks/T-285-port-home-snapshot.md`.
- Checks that ran: 54 JVM tests of the four PR test classes (kotlinc 2.0.21, JUnit 4.13.2, not Gradle); behaviour-check 849 markers, 0 missing; protected-check no change; english-check 0 new German terms; ui-check 0 over baseline. CI `build.yml` run 49388153229 green. Not run: device tests.
- Open: device test of B-287 to B-293 (steps in the register), PR #385 stays open (maintainer decides), next task T-286.
- Next free: T-291, B-294, TESTING T119.

## UPDATE 2026-12-14 (6) - T-284 plan: database-first start, usable within 2 s (branch claude/vesper-refactor)

- Source: maintainer's Fire TV measurement of 14 Dec 2026 (start to first titles 17.9 s old / 18.3 s new, Home visible 34.6 / 38.0 s, Search first open 10.5 / 10.6 s) and the goal "usable within 2 s".
- Cause found in the code: the database mode keeps every title of a list that fits memory in its window (`CatalogModeLogic.holdsAll`, `WHOLE_FACTOR`), so the start still reads all 220,394 titles from `pl_<key>.bin` (16.5 s). Category counts and Home database lists share one read-only connection (queueing **unverified**).
- Plan only, no code change: ADR 0009 (Proposed), `docs/tasks/T-284-plan-database-first-start.md`, task files T-285 to T-290, each with a handoff for its own session (Sonnet, effort medium). Order: T-285 port PR #385 (renumbered), T-286 timing lines U1 to U4 and counts after Home, gate G0 (measurement), T-287 Home clicks from the database, T-288 small start window (decision needed), gate G1, T-289 Live TV and T-290 Search from the database.
- Checks: behaviour-check, english-check, protected-check (docs only). Not run: Gradle, device.
- The 14 Dec measurement report (`docs/quality/perf-fire-tv-<date>.md`) is not in the repository yet: it is on the maintainer's computer.
- Next: maintainer's go on ADR 0009 and T-285; next free: T-291, B-294, TESTING T119 (after T-285 takes B-287 to B-293 and T112 to T118).

## UPDATE 2026-12-14 (5) - ANR fixes T-277 to T-283 for very large playlists (branch claude/vesper-refactor)

- Source: maintainer's Fire TV test of 14 Dec 2026 (56,632 channels, 10 ANRs). One commit per task, each with a green `build.yml` run before the next.
- T-277 Live TV genre rows and quality bundles in the background (ANR 01, 08, 10), CI run 49319133220 green. T-278 sports channel filter in the background (Sports tab, channel picker; `SigOnce` one volatile entry), run 49320155803 green. T-279 "Watch live", game rows, featured panel and Match Center resolve channels once in the background (`SportWatch.hitsShown`, `HubCtx.chansShown`; sports filter off the UI thread one pass at a time), run 49320961833 green. T-280 parental and list filters in the background; empty list right after parental control is switched on (safe way, reason in the task file), run 49322190110 green. T-281 search index built outside the look-up lock (ANR 09 cause confirmed in the code), run 49323054197 green. T-282 ANR 07 investigated: nothing list-size dependent in `ChannelNowCard` / `CastUi`, left open (needs the deobfuscated trace). T-283 tests with 60,000 generated channels, register B-286, TECH-DEBT row 32 (flags in the database, needs approval).
- Checks that ran: JVM tests `LiveGenreBackgroundTest`, `SportBackgroundTest`, `ParentalInterimTest`, `SearchCacheLockTest`, `SportWatchLogicTest`, `ScreenCacheLogicTest` 27/27 with kotlinc 2.0.21 and JUnit 4.13.2 (`Item` stubbed locally); CI `build.yml` (all unit tests + `assembleDebug`) green per code commit; behaviour-check (819 markers, 0 missing), english-check, protected-check (no change), ui-check (0 over baseline) per commit. Not run: device tests, no new ANR measurement.
- Not covered by a JVM test: `SportWatch` (Android), the Compose wiring, the `PlaylistStore.channels` getter (model test only).
- Open: device test of B-286 (steps in the register), ANR 07 and 03, `SportAlerts.jumpTarget` still resolves in `remember` (T-232 guard), no pull request.
- Next free: T-284, B-287, TESTING T112 (T-275 Discover uses B-286+ only after a re-check; T106 is on `claude/t-275ab-discover-logic`).

## UPDATE 2026-12-14 (4) - review findings R-01 to R-26 worked through (branch claude/vesper-refactor)

- Source: `docs/tasks/REVIEW-vesper-refactor.md` (each finding has a status line). One commit per finding, one `build.yml` run per code commit, each green before the next (R-02 needed a second commit: `cancelAndJoin` was not imported).
- Fixed, not device tested: R-01 (on-demand "started" per stream, B-274), R-02 (user action stops the migration, B-282), R-03 (no memory re-parse after a failed migration, B-282), R-05 (error of the queued live copy = live end, B-276), R-07 (migration waits for the player, keeps caches, B-282), R-08 (no quarter window stored, B-282), R-09 (probed frame rate set again on a new surface, B-275), R-11 (category grid back to the first row, new B-285), R-12 (fast double press, B-280), R-13 (edge wrap only for a single press, B-280), R-14 (provider error not loaded twice, B-284), R-15 (category requests take a permit, B-283), R-16 (favourite categories once), R-17 (refused category not asked again, B-283), R-18 (limit of timestamp-jump log lines, B-278), R-20 (probe only at 1x, B-275).
- Skipped with reason: R-04 (needs the TsResend port = R-21), R-06 (new stored key), R-10 (risk unclear, no measurement), R-19 (visible scroll change), R-21, R-22, R-23, R-24, R-25 (maintainer decision), R-26 (no device data).
- New: `MigrationLogic.kt`, `PreviewGridLogic.kt`, tests `MigrationLogicTest`, `PreviewGridLogicTest`, `XtreamProviderErrorTest`; TESTING T103 to T105, register B-285, TECH-DEBT row 31. `PlaylistError` has an optional `status`.
- Checks that ran: JVM tests of every changed logic file with kotlinc 2.0.21 and JUnit 4.13.2 (not Gradle); behaviour-check (812 markers, 0 missing), english-check, protected-check, ui-check; CI `build.yml` (unit tests + `assembleDebug`) green per commit. Not run: device tests.
- Open: device tests (steps in the register entries named above), the skipped findings, no pull request.

## UPDATE 2026-12-14 (3) - T-274 second attempt, Xtream list streamed into the parse (branch claude/vesper-refactor)

- Done in code, not device tested: `XtreamPipeLogic.kt` (pipe, switch `XtreamPipe.ENABLED`), `PlaylistStore.buildStreamed` + `buildOnce` pipe parameters, helpers `apiProgress`/`chosenCut`/`rawReusable`/`readThrough`. Any streaming error falls back to the file path. Register B-284, TESTING T102, TECH-DEBT row 30, IPTV.md, CHANGELOG. `XtreamPipeTest` 15/15 (kotlinc + JUnit, not Gradle). Details and device steps: `docs/tasks/T-274-xtream-direct-db-write.md`.
- Open: CI result (task file), device test and load-time comparison (gain unmeasured).

## UPDATE 2026-12-14 (2) - T-274 not implemented, abort rule (branch claude/vesper-refactor)

- Xtream direct database write (T-271 P4) was analysed and left open: the text list is the interface of the whole load (question passes, stored `.m3u.gz`, byte estimates, fallback) and the gain is unmeasured. No code change; old path unchanged. Reasons and a smaller design: `docs/tasks/T-274-xtream-direct-db-write.md`, TECH-DEBT row 30.
- Open: device baseline (T-271 P8), device tests of T-272 and T-273.

## UPDATE 2026-12-14 - T-272 playlist database as the default (branch claude/vesper-refactor)

- Done in code, not device tested: P1 mode switch (`CatalogSwitch.everyPlaylist`), P2 whole-list window for lists that fit memory plus a timed database check at the start, P3 one-time background migration from the stored list (`PlaylistStore.migrateLater`). ADR 0008 Accepted. Register B-282, TESTING T100, TECH-DEBT rows 27 and 28. Details and device steps: `docs/tasks/T-272-database-default.md`.
- Open: CI result (see task file), device test, T-273, T-274.

## UPDATE 2026-12-13 (5) - smoothness and live player series T-262 to T-271 (branch claude/vesper-refactor, from dev)

- Done, CI green (build.yml, unit tests + assembleDebug), not device tested: T-262 frame time "Frames:" line in Diag (B-273), T-263 calm root composition (B-277), T-267 seamless live reconnect with a queued copy (B-276), T-268 continuous live TS sample times, partial: no resend drop, no PID follow (B-278), T-269 buffer reserve after seek for on-demand (B-274), T-270 frame rate from the first frames (B-275), T-271 plan only for the playlist database (ADR 0008, Proposed).
- In progress / open: T-264 Live group index (worker session running), T-265 held-key helper, T-266 stable lazy keys. Each in its own worker session (Sonnet, medium effort), one commit each, CI build per task.
- Follow-ups in TECH-DEBT (rows 19 to 23). No PR; the maintainer decides after the device test.
- Next: finish T-264 to T-266, final CI run on the branch head, report the artifact link `ipvio-stream-debug`.
## UPDATE 2026-12-14 - T-275a and T-275b IPVIO Discover engine and settings store (branch claude/t-275ab-discover-logic, from dev 4fdd07d)

- Done, not visible, not wired in: `DiscoverLogic.kt` (mood table, filters, weighted score, variety, explanation keys, item ids only), `DiscoverPrefsLogic.kt` and `DiscoverStore.kt` (per-profile `ipvio_discover`, switches, liked / disliked / moods / history of 50, reset and clear). Tests `DiscoverLogicTest`, `DiscoverPrefsLogicTest`. TESTING T106, CHANGELOG, task file `docs/tasks/T-275ab-discover-logic-and-store.md` (the plan file is still only on `claude/upbeat-darwin-bldxit`).
- Checks: 31/31 JVM tests with kotlinc 2.0.21 and JUnit 4.13.2; `DiscoverStore.kt` type-checked against stubs; behaviour-check 759 markers, 0 missing; protected-check origin/dev: only the new name `ipvio_discover` added; english-check origin/dev clean. Not run: Gradle, device.
- Open: strict "two per main genre" can give fewer than five results; `ipvio_discover` not yet in `Profiles.SCOPED` (profile delete); D3 reading still to be confirmed. See the task file.
- Next: T-275c only after `claude/vesper-refactor` is in `dev`. No pull request yet (on request).
- Next free: T-277 (T-276 is on `claude/serene-lamport-jxs5wk`), B-286, TESTING T107.

## UPDATE 2026-12-16 (10) - T-263 Sports Hub compile review (branch claude/t-262h-quick-settings)

- Task: review of all T-262a to T-262h code for compile and obvious runtime errors before the first Android Studio build. Task file `docs/tasks/T-263-sports-hub-compile-review.md`. Maintainer approved all fixes in the task text; recorded here, no questions asked.
- Method: line-by-line review of the diff against `1d22c54f` (22 files in `app/src/main`) against the real definitions; pure files and tests compiled with kotlinc 2.0.21 and run (138 tests, all passed); Compose files syntax-checked with kotlinc (no syntax error; unresolved-symbol noise ignored, Compose and Android jars are not reachable here).
- Fixed (commit 7636c27): `SportBar.kt` local `mod()` calls a composable, now `@Composable`; `SportLeague.kt` `if (c) { t -> } else null` is a syntax error, now parenthesised lambda; `SportHub.kt` `focusProperties down = sportReq` only while the bar is composed, and Live games de-duplicated by key (LazyColumn key crash); `SportChannels.kt` upcoming broadcasts de-duplicated by key.
- Checks run: kotlinc 2.0.21 + JUnit (138 tests passed), behaviour-check 802 markers 0 missing, ui-check 0 over baseline, protected-check no change. **Not run:** Gradle, Compose compile, device.
- Still unverified: type inference and smart casts that only the Compose compiler checks, focus behaviour, real data. CHANGELOG not changed (no user-visible change beyond crash prevention).
- Next free: T-264, B-283, TESTING T100.

## UPDATE 2026-12-16 (9) - T-262h Sports Hub step 8: quick settings panel, END OF THE T-262 CHAIN (branch claude/t-262h-quick-settings, from claude/t-262g-archive)

- Maintainer approvals (as in the earlier steps, no questions asked): all plan decisions as recommended; D5 approved including the new rows of the panel. Decision recorded: the reminder is a **switch** (`remindersOn`, new additive key in `ipvio_sportalerts`, default on, missing = on), not the "15 min before" selection of the draft.
- Done: `SportQuickLogic.kt` (row order, default, score overlay mapping), `SportReminderLogic.dueIf`, `SportAlerts` (`remindersOn`, `setRemindersOn`, `run` honours it), `SportQuick.kt` (`SportQuickSettings`, dialog on the right edge, rows reuse `ToggleRow` and `SelectRow`), `SportHub.kt` (button opens the panel, "All Sports Hub settings" opens Settings), `SportSettings.kt` (switch also in the alerts tab, `SPORT_AREA_NAMES`), `DictT262h.kt` (5 rows, 16 languages) + `DictT262hTest`, `Lang.kt`. Register B-359 (B-350 text updated), TESTING T178, CHANGELOG, TRANSLATION-QUEUE, task file `docs/tasks/T-262h-quick-settings.md`.
- Checks run: JVM tests 28/28 (`SportQuickLogicTest`, `SportReminderLogicTest`, `DictT262hTest`) with kotlinc 2.0.21 and JUnit 4.13.2; behaviour-check 802 markers 0 missing; ui-check 0 over baseline; protected-check no change; english-check only German translation keys and the existing area name list; focus-check 0; untranslated-check only the old `Datum`. **Not run:** Gradle, Compose compile of `SportQuick.kt`, any device.

### Summary of the T-262 chain (Sports Hub new layout)

Branches (each starts from the one before; no pull requests, nothing pushed to `main` or `dev`):

| Step | Branch | Content | Register | TESTING | Task file |
|---|---|---|---|---|---|
| a | `claude/relaxed-fermi-dslro4` | tab bar, sport bar, quick settings button | B-350 | T170 | T-262a-tab-bar-and-sport-bar.md |
| b | `claude/t-262b-overview` | Overview | B-351 | T171 | T-262b-overview.md |
| c | `claude/t-262c-live` | Live | B-352 | T172 | T-262c-live.md |
| d | `claude/t-262d-schedule` | Schedule | B-353 | T173 | T-262d-schedule.md |
| e | `claude/t-262e-leagues-teams` | Leagues and Teams | B-354 | T174 | T-262e-leagues-teams.md |
| f | `claude/t-262f-favorites-channels` | Favorites, Channels, reminder, Hide results | B-355, B-356, B-357 | T175 | T-262f-favorites-channels.md |
| g | `claude/t-262g-archive` | Archive | B-358 | T177 | T-262g-archive.md |
| h | `claude/t-262h-quick-settings` | quick settings panel, reminder switch | B-359 | T178 | T-262h-quick-settings.md |

Open device tests: B-350 to B-359 (steps in the register; **none** device tested, none built with Gradle, none compiled for Compose). Most important: focus path tab bar > sport bar > content (B-350), widths of cards and grids on Fire TV Stick and phone (B-351, B-354, B-355), the Archive with a real catch-up playlist and its guide cost (B-358), the reminder alert and "Hide results" (B-356, B-357), the quick settings panel focus on open and close and Back (B-359). Because no step was compiled, expect a first Gradle build to show type errors in `SportBar.kt`, `SportLeague.kt`, `SportChannels.kt`, `SportArchive.kt`, `SportQuick.kt` and the changed parts of `SportHub.kt` and `SportUi.kt`.

Follow-ups and gaps to the draft (details in the task files): D1 corner radius of the draft (6 px, no pills) not applied app-wide (follow-up decision); day chips one-line instead of two-line (d, g); channel count in green and heading "Today – Saturday, 19 April" (d); the draft's key hints line only partly built (c, d, g); OK on a Schedule row keeps `hub.select` instead of opening the Match Center (d); Stalker has no archive (g, documented); "Hide results" pill instead of toggle and no capitals in the badge (g); reminder is a switch with a fixed ten minutes, no "NEW" badges, no description lines under the select rows, panel is 380 dp with a lighter dim (h); score overlay row in the panel turns the overlay on when a corner is chosen (h); first-row focus through a wrapper `FocusRequester` and focus after closing the panel unverified (h).

- Next free: T-263, B-283, TESTING T100.

## UPDATE 2026-12-16 (8) - T-262g Sports Hub step 7: Archive (branch claude/t-262g-archive, from claude/t-262f-favorites-channels)

- Maintainer approvals (given in the task text, apply to T-262g and T-262h, do not ask again): all open decisions of the T-262 plan as recommended. D1 hub uses the draft's look through the shared components, no app-wide radius change (follow-up). D2 session only. D3 as recommended. D4 flat Live list. D5 approved: per-game reminder, "Hide results", the Archive tab, new rows in the quick settings panel; the minimal catch-up start in the player for the Archive is approved (keep existing Live TV archive behaviour). Section 6 approvals of CLAUDE.md for these items given. Never break stored data, no pull requests, no pushes to main or dev.
- Analysis (task file `docs/tasks/T-262g-archive.md`): Xtream (`tv_archive`) **yes**; M3U with catch-up attributes **yes** where the playlist has a guide with past shows; M3U without catch-up **nothing to show**; Stalker **no** (no archive data or address code in the app, nothing is listed, documented). Catch-up start today: `Catchup.urlFor`, `AppNav.archiveShow`, `PlayerScreen.playArchive` (used by `ArchivePage.kt`).
- Done: Archive tab (stored index 7, shown after Schedule): `SportArchiveLogic.kt` (pure), `SportArchive.kt` (day chips, sport bar, "Hide results" pill, rows with outline badge "Archive", OK plays from the start through the existing `AppNav.archiveShow` hand-over, so **PlayerScreen.kt is not changed**), `ARCHIVE_READY = true`, `BAR_TABS` 0..7, name "Archiv" at index 7 in `SportSettings.kt`, `DictT262g.kt` (4 rows, 16 languages) + `DictT262gTest`, `Lang.kt`. Register B-358 (B-350 marker updated), TESTING T177, CHANGELOG, TRANSLATION-QUEUE.
- Checks run: JVM tests 111/111 (`SportArchiveLogicTest` 19 new, `SportHubLogicTest`, `SportFilterLogicTest`, `SportReminderLogicTest`) and `DictT262gTest` + `DictT262fTest` 13/13 with kotlinc 2.0.21 from `/opt/gradle-8.14.3/lib`; behaviour-check 797 markers 0 missing; ui-check 0 over baseline; protected-check no change; english-check only German translation keys; focus-check 0; untranslated-check only the old `Datum`. **Not run:** Gradle, Compose compile of `SportArchive.kt` (type errors and smart casts possible), device.
- Visible change: new tab "Archive" appears for every install (can be hidden in Settings > Sports Hub). Open risks: guide reading cost on a big playlist (up to 120 channels per day, four at a time) unmeasured; matching needs team names in the guide.
- Next: T-262h (quick settings panel with rows "Reminder for games you marked", "Hide results" plus alert, delay, score overlay position, start tab). Next free: T-263, B-359, TESTING T178.

## UPDATE 2026-12-16 (7) - T-262f Sports Hub step 6: Favorites and Channels (branch claude/t-262f-favorites-channels, from claude/t-262e-leagues-teams)

- Maintainer approvals (given in the task text, apply to T-262f to T-262h, do not ask again): all open decisions of the T-262 plan as recommended. D1 hub uses the draft's look through the shared components, no app-wide radius change (follow-up). D2 session only. D3 as recommended. D4 flat Live list. D5 approved: per-game reminder ("Remind me" and bell marker, additive new storage key only), "Hide results" switch, the Archive tab, new rows in the quick settings panel; the minimal catch-up start in the player for the Archive is approved (keep existing Live TV archive behaviour). CLAUDE.md section 6 approvals for these items are given. Still: never break stored data, no pull requests, no pushes to main or dev.
- Done (commit 1): Favorites with large team cards (position, form, live or next), "Add" card, sub-tabs kept, "Next games of your teams and leagues" rows; Channels with "Sports channels now" tiles and "Upcoming broadcasts" rows built from `SportWatch.slots`; "All sports channels" opens the unchanged `SportTab` (B-040 matching, assign by hand kept). Tabs 5 and 6 in `BAR_TABS`. Files: `SportFilterLogic.kt`, `SportLeague.kt`, `SportChannels.kt` (new), `SportHub.kt`, `DictT262f.kt` (new, 16 languages), `Lang.kt`; tests `SportFilterLogicTest` 62/62, `DictT262fTest` 6/6 (kotlinc 2.0.21 + JUnit from `/opt/gradle-8.14.3/lib`); register B-355 (B-350 and B-249 markers updated), TESTING T175, CHANGELOG, TRANSLATION-QUEUE, `docs/tasks/T-262f-favorites-channels.md`.
- Checks run: behaviour-check 783 markers 0 missing; ui-check 0 over baseline; protected-check clean; english-check only translation keys; focus-check 0 findings; untranslated-check only the old `Datum` finding. **Not run:** Gradle, Compose compile (type errors possible), device.
- D5 commit (second commit): reminder (B-356) and "Hide results" (B-357) on the screens built so far, see `docs/tasks/T-262f-favorites-channels.md` section D5. JVM tests 79/79 (`SportFilterLogicTest`, `SportReminderLogicTest`), `DictT262fTest` 6/6; behaviour-check 791 markers 0 missing, ui-check 0 over baseline, protected-check clean, focus-check 0. Not run: Gradle, Compose compile, device.
- Next: T-262g (Archive), T-262h (quick settings, add the rows "Reminder for games you marked" and "Hide results"). Next free: T-263, B-358, TESTING T177.

## UPDATE 2026-12-16 (6) - T-262e Sports Hub step 5: Leagues and Teams (branch claude/t-262e-leagues-teams, from claude/t-262d-schedule)

- Done: Leagues (tab 3): grid of top leagues of the chosen sport (4 per row, star on favourites), other competitions as chips, standings of the chosen league on the right with a league dropdown; OK on tile or chip opens the League Center, OK on a table row the Team Center. Teams (tab 4): search field, league dropdown, crest grid 6 per row, favourites first, "My teams" row kept above while nothing is searched. Both added to `SportFilterLogic.BAR_TABS` (indices 3 and 4 checked against `HUB_TABS`). D5 not built. Files: `SportFilterLogic.kt`, `SportLeague.kt`, `SportHub.kt`, `DictT262.kt` (1 row "Other competitions", TRANSLATION-QUEUE entry); test `SportFilterLogicTest` (15 new); register B-354 (B-350 marker updated), TESTING T174, CHANGELOG, `docs/tasks/T-262e-leagues-teams.md`.
- Checks run: JVM tests `SportFilterLogicTest` 42/42 (including the 8 T-262d tests that were unrun) and `SportHubLogicTest` 13/13, with the kotlinc 2.0.21 jar from `/opt/gradle-8.14.3/lib` (`K2JVMCompiler` via `java -cp`, no download). behaviour-check 777 markers 0 missing; ui-check 0 over baseline; protected-check clean; english-check only translation keys. **Not run:** Gradle, Compose compile (`SportLeague.kt` and `SportHub.kt` are unverified for type errors), device.
- Visible changes: Leagues no longer lists every league as a tile per sport (top leagues tiles, rest chips); Teams league pills became a dropdown, 6 per row (was 7); bar numbers on both tabs are leagues per sport.
- Next: T-262f Favorites and Channels (keep the sub-tabs reachable). Next free: T-263, B-355, TESTING T175.

## UPDATE 2026-12-16 (5) - T-262d Sports Hub step 4: Schedule (branch claude/t-262d-schedule, from claude/t-262c-live)

- Done: Schedule has day chips (Yesterday, Today, Tomorrow, 4 more days; the chosen day gets its own chip) and a calendar button for -7..14 via `DateSelector` (new `chips` parameter, row scrolls sideways), heading with the full date and game count, flat list by kick-off time with `ScheduleRow` (time, league logo and name, crests, score, channel count or "No channel"). `HubMemory.day` kept; sport bar kept; B-017 marker untouched. No bell marker, no "Remind me" (D5 not approved). No new text, so no TRANSLATION-QUEUE entry. Files: `SportFilterLogic.kt`, `SportUi.kt`, `SportHub.kt`, `Epg.kt` (`fullDayLabel`); test `SportFilterLogicTest` (8 new); register B-353, TESTING T173, CHANGELOG, `docs/tasks/T-262d-schedule.md`. Unused `groupedGames` removed.
- Checks run: behaviour-check 773 markers 0 missing; ui-check 0 over baseline; protected-check clean; english-check only translation keys (as in earlier steps). **Not run: the JVM tests** (the auto mode classifier denied running the downloaded kotlinc 2.0.21 in this session; the 8 new tests are written but unrun, the 33 earlier tests were not re-run), Gradle, Compose compile, device. Please run `SportFilterLogicTest` and `SportHubLogicTest` (CI or Android Studio).
- Visible change: the Schedule list is no longer grouped by competition (D4).
- Follow-up T-262d (checked against `docs/design/sports-hub/schedule.png` after the step was done): gaps to the draft, none blocking: day chips are two-line in the draft (weekday name above, "Sat 19 Apr" below) and ours are one line; the channel count reads "2 channels" in green in the draft (ours: play mark and number); the heading reads "Today – Saturday, 19 April" (ours: "Today · Saturday 19.10.2026 · N"); the draft shows the hint line "OK: Match Center | Menu: Remind me | Left / Right in the day row: change day" (we only could add the OK part; Remind me is D5). Draft OK opens the Match Center; ours keeps `hub.select` (plays a live channel, else Match Center). Not changed, needs a decision.
- Next: T-262e Leagues and Teams. Add each wired tab to `SportFilterLogic.BAR_TABS`. Next free: T-263, B-354, TESTING T174.

## UPDATE 2026-12-16 (4) - T-262c Sports Hub step 3: Live (branch claude/t-262c-live, from claude/t-262b-overview)

- Done: Live is a flat list (D4), league logo and name in each row, same order as before (favourites, popularity, competition, start), competition dropdown kept with "Live now · N", sport bar from step 1 kept. D5 not built; the key hints line is left out (no long-OK or Menu action exists). Files: `SportFilterLogic.kt` (`liveOrder`, `competitions`), `SportUi.kt` (`LiveRow`), `SportHub.kt`, `DictT262.kt` ("No channel"); test `SportFilterLogicTest`; register B-352, TESTING T172, CHANGELOG, TRANSLATION-QUEUE, `docs/tasks/T-262c-live.md`.
- Checks: JVM tests 33/33 (kotlinc 2.0.21); behaviour-check 770 markers 0 missing; ui-check 0 over baseline; protected-check clean; english-check no new findings (KEY entries are translation keys). Not run: Gradle, Compose compile, device (focus path, widths unverified).
- Next: T-262d Schedule (day chips via `DateSelector`, keep `HubMemory.day`, no bell or Remind me). Next free: T-263, B-353, TESTING T173.

## UPDATE 2026-12-16 (3) - T-262b Sports Hub step 2: Overview (branch from claude/relaxed-fermi-dslro4)

- Done: Overview with sport bar (tab 0 in `SportFilterLogic.BAR_TABS`), featured game plus "Today for you", compact live and result cards (4 per row), "Your leagues" (favourites, else popular), "Coming up" as 3 rows, news row kept, "Sports" row removed (D3). Decisions D1 to D4 as recommended; D5 not built. Files: `SportFilterLogic.kt`, `SportUi.kt` (`MatchCard` parameter `compact`), `SportHub.kt`, `DictT262.kt` (new) and `Lang.kt`; test `SportFilterLogicTest` (30/30 with `SportHubLogicTest`); register B-351 (B-350 marker updated), TESTING T171, CHANGELOG, TRANSLATION-QUEUE, `docs/tasks/T-262b-overview.md`.
- Checks: JVM tests 30/30 (kotlinc 2.0.21); behaviour-check 767 markers 0 missing; ui-check 0 over baseline; protected-check clean; english-check no new findings. Not run: Gradle, Compose compile, device (focus path and widths unverified).
- Next: T-262c Live. Add each wired tab to `SportFilterLogic.BAR_TABS`. Next free: T-263, B-352, TESTING T172.

## UPDATE 2026-12-16 (2) - T-262a Sports Hub step 1: tab bar and sport bar (branch claude/relaxed-fermi-dslro4)

- Done: sport bar with "Favorites only" on Live and Schedule (session only, D2), tab order with the reserved Archive index 7 (hidden until step 7), quick settings button opening Settings > Sports Hub. Files: `SportHubLogic.kt`, `SportFilterLogic.kt` (new), `SportBar.kt` (new), `SportHub.kt`, `HomeScreen.kt`; tests `SportHubLogicTest`, `SportFilterLogicTest`; register B-350, TESTING T170, CHANGELOG, `docs/tasks/T-262a-tab-bar-and-sport-bar.md`.
- Checks: JVM tests 23/23 (kotlinc 2.0.21); behaviour-check 763 markers 0 missing; protected-check clean; ui-check 0 over baseline. Not run: Gradle, Compose compile, device (focus path Tab bar > sport bar > content is unverified).
- Next: T-262b (Overview, new session). Add each wired tab to `SportFilterLogic.BAR_TABS`. In step 7 set `ARCHIVE_READY` and add the Archive name in `SportSettings.kt`. Decisions D3 to D5 still open for steps 2, 4, 7, 8. Next free: T-263, B-351, TESTING T171.

## UPDATE 2026-12-16 - T-262 Sports Hub new layout, plan only (branch claude/festive-feynman-kw9sms)

- Maintainer approved the layout of a clickable draft (design canvas "Sports Hub layout draft" on claude.ai, owned by the maintainer). Colours, fonts and focus stay as in `docs/DESIGN.md`; only the layout changes.
- Plan for a contributor: `docs/tasks/T-262-sports-hub-layout-PLAN.md` (8 steps, one pull request each; decisions D1 to D5 open: corner radius app-wide, session-only sport filter, Overview sections, flat Live list, new features Archive / reminder / hide results).
- Key risk recorded: stored tab indices in `ipvio_sportset`; the new Archive tab must get index 7 with a separate display order.
- Checks: english-check clean. No code changed; no Gradle, no device.
- Next free: T-263 (subtasks of T-262 are named T-262a to T-262h).

## UPDATE 2026-12-13 - T-324 choose content on the phone (branch claude/t-262-phone-content-choice, no PR)

- Done: steps 1 to 5. `/choose` route and `PhoneChoiceBridge` (`PhoneImport.kt`), page `PhoneContentPage.kt`, TV card and buttons (`ContentChoiceScreen.kt`), 44 px touch targets on `/r` (`RemoteLogic.kt`), tests `PhoneContentPageTest`, `RemoteLogicTest`, register B-379, TESTING T200, CHANGELOG, `DictPhone.kt` rows, task file.
- Checks run: page script under Node (filters, select/clear), behaviour-check 764 markers 0 missing, ui-check no new values, brace balance. Not run: Gradle, JVM tests (no Kotlin compiler here), device.
- Open: device test B-379; redesign of `/r` beyond touch targets needs its own plan; search covers group names and language codes only.
- Next free at the time of this entry: T-325, B-380, TESTING T201 (the IDs of this branch are T-324, B-379, TESTING T200).
## UPDATE 2026-12-16 - T-356 Stalker language versions, T-357 set L (branch fix/T-356-stalker-language-versions, from dev)

- Done: T-356 steps 1 to 5 (audio language decides the version; bracket language word; portal look-up on the detail page and in search with request budgets and a page cache; Play picks the preferred version; "FR" code in the header). Files: `StalkerFind.kt`, `StalkerFindLogic.kt` (new), `StalkerApi.kt`, `StalkerMore.kt`, `LangVersions.kt`, `LangMergeLogic.kt`, `LangTagLogic.kt`, `Playback.kt`, `DetailScreen.kt`, `SearchScreen.kt`, `PlaylistStore.kt`. B-407, CHANGELOG, TESTING, FEATURES, mock README.
- Test tools: replica mock (`portal_snapshot.py`, `replica.py`, profile `replica`), `api_check.py --replica`, `tools/device-test/eval-language-versions.sh` (T-357 set L: L1, L5, L6, L9).
- Checks run: `testDebugUnitTest` 1813 tests, 0 failures; `assembleDebug`; behaviour-check 765 markers, 0 missing; api_check --replica 35/35; emulator set L: release 1.5.7 fails L1/L5, this branch passes L1, L5, L6, L9.
- Open: T-356 step 6 (track labels), the search note for portals that ignore `sortby=name`, device test on Shield/Fire TV, real-portal test with the fixed build, database mode. Not committed (maintainer decides).
- Next free: T-323, B-336 (T-262 to T-320 and B-274 to B-334 are used by upstream branches not yet in dev).

## UPDATE 2026-12-13 - T-259, issue #309 (branch claude/issue-309-stalker-live-headers)

- Cookie on live streams of a Stalker portal host (`StalkerStreamLogic.kt`, `PlayerUaHttp.kt`). Hypothesis, not confirmed. Not device tested; JVM test not run here.
- Next free: T-259, B-268, TESTING T90.

## UPDATE 2026-12-13 (4) - CI tasks T-248 to T-257 implemented where possible (branch claude/focused-brahmagupta-mifi73)

- Done in code: T-257 fast test build removed (`app/build.gradle.kts`, `build.yml`, CHANGELOG). T-249 `pr-checks.yml` job `rule-checks` (behaviour and protected identifiers block, German-word check reports). T-250 release notes gate in `release.yml`. T-252 mobsfscan report job (pinned semgrep 1.172.0, mobsfscan 1.2.0, not blocking). T-256 `.github/dependabot.yml` (`build.yml` was already SHA-pinned).
- Not done: T-248 (no branch protection on `dev` or `main`, confirmed via API; needs your go, required checks `Build APK / build` and `PR checks / rule-checks`), T-251 (lint baseline needs Gradle), T-253 (no lock file, decision needed), T-254 (Gradle plugins cannot be compiled here), T-255 (gitleaks action SHA not verifiable from this session).
- Checks run locally: behaviour-check 732 markers, 0 missing; protected-check no change; check-release-notes 1.5.7 OK (293 of 300 characters); all workflow YAML parses; Gradle brace balance OK. Not run: Gradle build, unit tests, GitHub Actions runs.
- Finding (not fixed, outside these tasks): German term "Handy-Suche" in `Sidebar.kt` (`MENU_LABELS`), reported by english-check.
- Next free task ID: T-258.

## UPDATE 2026-12-13 (3) - CI review: planned tasks T-248 to T-257 (no code change)

- Done: review of the three workflows (`build.yml`, `pr-checks.yml`, `release.yml`). Ten planned task files created in `docs/tasks/`, one per proposed check or decision. Nothing implemented, no workflow changed: each needs maintainer approval (CLAUDE.md section 6).
- Tasks: T-248 required checks on `dev` and `main` (repository setting), T-249 behaviour and language scripts in PR checks, T-250 release-notes gate, T-251 lint baseline, T-252 mobsfscan, T-253 OSV-Scanner, T-254 ktlint and detekt, T-255 gitleaks, T-256 Dependabot and SHA pins in `build.yml`, T-257 decision on when the fast test APK is built.
- Fast test APK: still in use (device load-time measurement, T-135; `LoadProfile.kt` turns on for `fasttest`; T-233 device test 11 Dec 2026). Not removed. Recommended option B in T-257: build only on manual start and on `dev`.
- Checks: none run (no Gradle, no CI run). Branch protection on `dev` and `main` is **unverified**.
- Next free task ID: T-258.
## UPDATE 2026-12-13 - T-244 trailer button always asks (issue #339), branch `claude/issue-339-trailer-choice`

- Done: maintainer decision option A (the Trailer button always asks; "Play trailers automatically" controls only the header preview). Based on `dev`. Files: `DetailTouchLogic.kt`, `DetailScreen.kt`, `DetailTouchLogicTest.kt`, `BEHAVIOUR-REGISTER.md` (B-233 updated, B-262 new), `TESTING.md` (T81), `CHANGELOG.md`, `docs/tasks/T-244-trailer-button-always-asks.md`.
- Checks: JVM test `DetailTouchLogicTest` 6/6 with local kotlinc 2.0.21 and JUnit 4.13.2. Not run: Gradle, device. Behaviour check: see the T-244 task file.
- Open: device test of B-262 (TV and Fire TV: menu fits, focus, Back). No pull request yet.
## UPDATE 2026-12-13 (2) - T-240 implemented (branch claude/t-240-mdblist-row, from dev)

- MDBList ratings in the IMDb and Rotten Tomatoes row on the detail page, text only, no logos (B-258, TESTING T81, CHANGELOG, DESIGN 4.2). B-207 marker moved. Task file `docs/tasks/T-240-mdblist-logos.md`.
- Checks: `MdbListLogicTest` 28/28 (kotlinc 2.0.21 + JUnit, not Gradle); behaviour-check 729 markers, 0 missing; english-check, ui-check, protected-check clean. Not run: Gradle, device.
- Open: device check of B-258 (narrow phone, row length). No wrap yet.
- Next free: T-241, B-259, TESTING T82.

## UPDATE 2026-12-12 - issue #217, task T-241 (branch claude/issue-217-playlist-cache)

- Option B (diagnostics only) approved and implemented: `CacheStartLogic.kt`, log lines in `PlaylistStore.fromLocal`/`writeCache`/`readCache`/`readHeader`, test `CacheStartLogicTest`, register B-259, TESTING T82, CHANGELOG. Not compiled, not device tested. Next: maintainer's device log decides option C.
- Earlier analysis: all fix candidates touch the protected cache area (`PlaylistStore.fromLocal`, header `hidden`). Task file `docs/tasks/T-241-issue-217-playlist-cache.md` (supersedes T-166 on `claude/issue-217`). Plan, refresh mark and cache use read correctly; unconfirmed causes: mode 0 by design, cache/header mismatch (`hidden` from `withMode` vs stored), silent cache write/read failures, database mode.
- Waiting for: the reporter's Diagnostics log; it decides option C (a real fix).
- Checks: behaviour-check, protected-check, english-check ran. kotlinc, JVM test, Gradle, device not run. No PR, no GitHub comment.
- Next free: B-260, TESTING T83 (T-242 is the Plex task, not this one).

## UPDATE 2026-12-12 - T-243 follow-up: one title per name and year, steps 1 and 2 (branch claude/issue-220-4k-count, no PR)

- Maintainer decision: a title is the same title when its normalized name and its year are equal; a year-less entry joins the only known year of its title; remakes with two known, different years stay separate. At most once per list, including "All movies" and provider categories.
- Done (in memory only): `TitleYearLogic.kt` (pure key function), `TitleYearLogicTest` 14/14 (kotlinc 2.0.21, JUnit 4.13.2). `HomeScreen.kt` uses the key for `moviesAll`, `movieP` (per category) and the movie merge; `LangVersions.mergeByTitle` added. Register B-262 (B-038 marker moved), TESTING T85, CHANGELOG line, task file "Follow-up 12 Dec: result".
- Not changed (needs approval): database mode (`merge_key`, `BrowseDbLogic`, `Catalog`), search, `LangVersions` index.
- Open decision: detail page language list (`LangVersions.others` / `inLang`) finds other languages by `Item.mk`; a year-less copy and a copy with a year share a card but the other language may not be offered. Choose: extend the `LangVersions` index to the title key, or accept the gap.
- Checks: `TitleYearLogicTest` 14/14; parse-level check of `HomeScreen.kt` and `LangVersions.kt` (type errors only, no Android classpath); behaviour-check: see the report. Not run: Gradle, device.
- Next free: T-241, B-260, TESTING T83.

## UPDATE 2026-12-12 - T-243 4K category count, issue #220 (branch claude/issue-220-4k-count, from dev 1ff60c7)

- Maintainer (12 Dec): the same title must appear at most once per list. Implemented in memory (option A): `movieP` in `HomeScreen.kt` uses `CategoryTitlesLogic.firstPerKeyInGroup`, home rows keep the old rule (`movieGlobalP`). B-261 added. Task file `docs/tasks/T-243-4k-category-count.md`.
- Option B done (maintainer approval, Q3 and Q4 as recommended): database mode uses the rule per category too (`BrowseDbLogic.select(categoryOnly)`, `cardCounts`, `BrowseDb.preview`), no storage change. Tests: `CategoryTitlesLogicTest` 10/10 (kotlinc 2.0.21, JUnit 4.13.2); `BrowseDbLogicTest` not run here. Device steps in T-243.
- Still open: "All movies" must also show each title once (title + year rule, see T-243 follow-up), separate step.
- Cause: the movie list keeps one entry per title and language over the whole playlist (`PlaylistLogic.firstPerKey` in `HomeScreen.kt`, also the `dup` flag of the database in `BrowseDbLogic.kt`). A title that is in an earlier category is counted only there, so "4K" shows 65 where Settings counts 619 raw entries. The 619 is the number the reporter expects.
- Done: `CategoryTitlesLogic.kt` (pure, not used yet) and `CategoryTitlesLogicTest` 6/6 (kotlinc 2.0.21, JUnit 4.13.2). TESTING T84, CHANGELOG line. Register B-261 with the change.
- Checks: `CategoryTitlesLogicTest` 6/6 (kotlinc 2.0.21, JUnit 4.13.2); `HomeScreen.kt` syntax read with kotlinc (no parse error; Android classes not on the classpath, so no type check); behaviour-check 729 markers, 0 missing; english-check and protected-check against origin/dev clean. Not run: Gradle, device.
- Next free: T-241, B-259, TESTING T82. Note: the "Next free" line above, T-238 / B-256 / T79, was already stale on `dev`: T-238 and T-239 exist.

## UPDATE 2026-12-12 - PR triage: merged, taken over, on hold

- Merged into `dev`: #353 (T-235), #352 (T-236), #348 (renumbered to T-237, B-255, TESTING T78 because T-232 and B-252 were taken).
- #351 (T-234, fork `browanoncoder`) taken over on branch `claude/vibrant-cerf-qkkdba`: commit cherry-picked with its author, CHANGELOG conflict resolved (both lines kept). Code unchanged. Fork branches cannot be pushed from here.
- On hold at the maintainer's request: #316 (EuroLeague / EuroCup) until the maintainer has an answer on the feed permission; #257 (performance off the main thread) until the user answers. #257 conflicts with the T-232 and T-225 changes in `SportWatch.kt`.
- #310 (T-221, subtitle languages, fork `kallle4420`): to be taken over next; T-221 is taken on `dev`, so it needs new IDs.
- Checks: behaviour-check 722 markers, 0 missing; english-check clean. Not run: Gradle, device.
- Next free: T-238, B-256, TESTING T79.

## UPDATE 2026-12-12 - T-237 decorated channel names (Sports Hub), branch claude/tender-euler-40qzo5

- Renumbered twice (T-221, then T-232 taken on `dev`): now T-237, register B-255, TESTING T78. `dev` merged in.
- Done: `EpgMatchLogic.normName` folds superscript and fullwidth letters and drops a trailing country tag; `EpgMatchLogic.RULES` in `EpgCacheLogic.channelSig`; six tests; register B-255; TESTING T78; CHANGELOG. iptv-org data left out (maintainer decision), see the task file.
- Checks: kotlinc 2.0.21: `EpgMatchLogicTest` 11/11, `EpgCacheLogicTest` 14/14, `EpgOverrideLogicTest` 14/14. Not run: Gradle, device (B-255).
- Next free: T-238, B-256, TESTING T79.

## UPDATE 2026-12-12 - T-235 Playback: stalled movies reconnect, streams use the playlist identifier (branch fix/T-235-playback-stall-ua)

- Branch from `dev` `06b5d43`. Approved by the maintainer (player core). Both causes behind #104/#108 reproduced first on the Android TV emulator with the mock provider (T-236, PR #352): a throttled movie stayed frozen after "Connection stalled – trying again" (no-op `prepare()` while BUFFERING), and the player sent `Dalvik/…` instead of the playlist's `VLC/3.0.21`, so VLC-only providers answered 403.
- Fix: `StallReconnectLogic` + `reconnectStalled` in `PlayerScreen.kt` (stop, seek to position, prepare); `PlayerUaLogic` + `PlayerUaHttp` add the playlist's identifier to every Media3 request (player, DualView, LivePreview, MediaProbe, DownloadStore) and to `LiveTaps.open` (was a fixed `IPVIOStream/1.0`). Task file, B-254, PLAYER.md, CHANGELOG.
- Checks: Gradle `testDebugUnitTest` 1,717 tests, 0 failures; `assembleDebug` OK; lint totals unchanged; behaviour-check 719 markers, 0 missing; english-check, protected-check, ui-check clean. Emulator: all acceptance criteria 1–4 passed; catch-up, next episode, PiP/split not run. Real device: not tested.
- Also open: PR #351 (T-234 density translation), PR #352 (T-236 mock server). Follow-up candidates (not started): `PlaylistStore` line ~1576 calls `XtreamApi` with the Chrome value instead of `uaFor`.
- Next free: T-237, B-255, TESTING T78.

## UPDATE 2026-12-12 - T-233 Genre detection finishes, taken over from PR #329 (branch claude/t-233-genre-detection-finishes)

- PR #329 (fork `frod73`, "T-225", B-232, TESTING T51) taken over on a branch from `dev` at the maintainer's request: both commits cherry-picked with their author, doc conflicts resolved (both sides kept), IDs renumbered because `dev` already uses T-225, T-226, B-232 and T51: now T-233, B-253, TESTING T77; the planned follow-up "expiry by release year" has no ID yet. Code unchanged apart from the ID in comments. Task file `docs/tasks/T-233-genre-detection-finishes.md`.
- Checks: `ClassifierLogicTest` 7/7 (kotlin-compiler-embeddable 2.0.21); syntax check of `Meta.kt`, `Store.kt`, `MetaBadge.kt`, `ClassifierLogic.kt` 0 syntax errors; behaviour-check 714 markers, 0 missing; english-check only the translation key "Genres werden erkannt"; protected-check no change; ui-check 0 over baseline. Contributor reports a local Gradle run (1533 tests) and a device run on the original branch. Not run here: Gradle, device.
- PR #316 (EuroLeague / EuroCup feed, fork `kallle4420`) stays open: the maintainer has asked InCrowdSports for permission to use the feed. When it goes ahead it needs new IDs (T-222, B-221, T50 and `DictT222.kt` are taken in `dev`), leagues off by default and the Sports Hub consent text naming the new source.
- Next free: T-234, B-254, TESTING T78.

## UPDATE 2026-12-12 - T-232 Sports Hub ANR with a 220k playlist (branch claude/t-232-sport-anr)

- Branch from `dev`. Root cause confirmed: `SportWatch.sportChannels()` filtered all 56,590 live channels (two regexes each) inside `synchronized(this)` on the UI thread (hub game rows, Watch live, alert OK key), or waited for `prewarm()` holding the same lock. Fix: new `SigOnce` (`SportWatchLogic.kt`), filter once per list on `Dispatchers.Default`, UI gets null until ready, `resolve()` then skips channel-name hits without caching and reads `sportReady`; `ChannelPicker` uses the ready list; `SportAlertHost` remember key. Matching rules untouched. Home `ChannelNowCard` ANR: no heavy work found in code, most likely GC pressure (unverified, not changed).
- Docs: task file `docs/tasks/T-232-sport-hub-anr.md`, register B-252, TESTING T76, CHANGELOG.
- Checks: `SportWatchLogicTest` 7/7 (kotlin-compiler-embeddable 2.0.21); syntax check of the 3 changed Kotlin files 0 syntax errors; behaviour-check 709 markers, 0 missing; english-check, protected-check, ui-check: see commit. Not run: Gradle, device (B-252 steps, B-040).
- Open: device test with the 220k and the 30k list; ANR trace of the home page still wanted; memory pressure (275 of 299 MB heap) is a separate task.
- Next free: T-233, B-253, TESTING T77.
## UPDATE 2026-12-12 - T-245 Sidebar width in Arabic and Hebrew (issue #331, branch `claude/issue-331-rtl-sidebar` from `dev`, no pull request)

- Cause: the open width is measured from the German keys in `MENU_LABELS` (plus "Handy-Suche"), but `Text` shows the translated labels. Arabic labels are shorter, so the bar stays as wide as the German ones (open risk of T-209). Maintainer decision (12 Dec 2026): measure the translated labels for right-to-left languages only; other languages unchanged.
- Changed: `SidebarWidthLogic.kt` (`isRtl`, `labelsToMeasure`), `Sidebar.kt` (measures through it, key includes the language), `SidebarWidthLogicTest.kt` (+3 tests), CHANGELOG, `docs/BEHAVIOUR-REGISTER.md` B-263, `docs/TESTING.md` T86, `docs/tasks/T-245-sidebar-width-rtl.md`.
- Checks: `SidebarWidthLogicTest` 7/7 (kotlinc 2.0.21 from the Gradle distribution, JUnit 4.13.2); behaviour-check 705 markers, 0 missing; ui-check 0 over baseline; english-check origin/dev: 1 CODE finding, the existing key "Handy-Suche" (translation key, not new); protected-check origin/dev no change. Not run: Gradle, Compose compile of `Sidebar.kt`, device.
- Open: device test of B-263 in Arabic and Hebrew (steps in the register); font used by the measurer differs from the drawn text (**unverified**).
- IDs of this task: T-245, B-263, TESTING T86. Check origin branches before reserving the next free ones.

## UPDATE 2026-12-12 - T-247 UI texts without an English row, and a check (issue #284, branch claude/issue-284-untranslated)

- From `dev` (72576b3). The two labels of the issue already had rows (T-181). New `untranslated-check.py` (+ allow-list) found 35 candidates, 21 need a row: added in `DictT247.kt` (English first; translated into the other languages on 13 Dec 2026), registered in `Lang.kt`. 14 allow-listed (proper names, character lists, code strings). Register B-265, TESTING T76, CHANGELOG, task file `docs/tasks/T-247-untranslated-texts.md` (findings table).
- Checks: `DictT247Test` 5/5 (kotlinc 2.0.21); check script 0 findings; behaviour-check 705 markers, 0 missing; protected-check no change; ui-check 0 over baseline; english-check clean. Not run: Gradle, device.
- Q1 to Q3 done on 13 Dec 2026 (maintainer: logs English too): Stalker notes and resume log lines English at the source, rows for the portal error with a reason and for the subtitle error. Translations into the 14 other languages added on 13 Dec 2026 (`DictT247Test` 7/7; not checked by native speakers). Open: CI step for the check (needs approval); device test of B-265.

## UPDATE 2026-12-12 - T-246 issue #219 "Recently added" row (branch `claude/issue-219-recently-added` from `dev`, no PR)

- Analysis first (CLAUDE.md section 6). Approved in the chat on 13 Dec 2026: option B plus round robin for undated lists. Implemented: `RecentSortLogic.homeRowN` / `roundRobin`, `HomeDb.newest`, `HomeScreen.kt` row and browse actions, 5 new JVM tests (11/11), B-264, TESTING T83, CHANGELOG. Not built (no Android SDK), not device tested. Task file `docs/tasks/T-246-issue-219-recently-added-row.md`.
- Findings (from the code, not reproduced): (3) `RecentSortLogic.newestN` without any `added` date returns the last 40 playlist entries, i.e. the last provider category, always the same; (5) in database mode the row reads the in-memory window, while the header tab "Neu hinzugefügt" reads the database (`db = vodDb`). Which one the reporter has is unknown.
- Options A (undated order, visible), B (database source for the row, small), C (get the facts first). Recommendation: C, then B or A. Questions for the maintainer are in the task file.
- Stale reference fixed in this file's notes: T-167 was named for #219 in an old table, but T-167 is another task now.
- Next free: T-241, B-259, TESTING T82.

## UPDATE 2026-12-11 - T-231 Player buttons zoom inside their focus node (branch claude/wonderful-tesla-y5i03c, PR #341)

- Maintainer approved the protected-area change (player). `PRoundButton` and `PSkipPill` in `PlayerControls.kt` use `focusZoom` instead of a `graphicsLayer` zoom before `clickable`; `PlayerScreen.kt` untouched. `focus-check.py` lost its two `KNOWN_OPEN` entries.
- Checks: kotlinc syntax check of `PlayerControls.kt` 0 syntax errors; focus-check 0 findings, 0 known open; behaviour-check (see commit); JVM tests unchanged. Gradle and the device not run.
- Docs: task file `docs/tasks/T-231-player-focus-zoom.md`, register B-251, TESTING T75, CHANGELOG, audit B5, T-229 task file.
- Open: device test of B-251 (with B-180, B-243 to B-250); trailer in the cinema view is a separate task.
- Next free: T-232, B-252, TESTING T76.

## UPDATE 2026-12-11 - Focus work T-225 to T-230 integrated (branch claude/wonderful-tesla-y5i03c)

- Merged T-227, T-228, T-229 and T-230 into this branch (after T-225 and T-226), then `origin/dev` (f4ec1c5, T-224l and T-224m). One pull request into `dev` for all six tasks.
- IDs: `dev` took B-238, B-239 and TESTING T62, T63, so the focus entries moved by two: B-243 to B-250, TESTING T67 to T74. B-229 sits again after B-239, as in `dev`.
- Code conflicts resolved: `DownloadUi.kt` (T-227 row focus + T-230 park: Back and the last-episode delete park the focus first, which closes the T-227 open item of a one-frame sidebar flash); `BrowseScreen.kt` pill row keeps `enterRemembered` (T-230) and `returnLevel` (T-228). From `dev`: the touch-only Downloads Back handler of T-224l was dropped because the T-226 handler closes an open series on every device; the B-238 marker points at it. `RestTouchLogic.downloadsBackClosesSeries` is no longer called (kept with its test; can be removed later).
- Checks: JVM tests `FocusReturnLogicTest`, `FocusRemoveLogicTest`, `SidebarReturnLogicTest`, `FocusZoomLogicTest`, `FocusSwapLogicTest`, `RestTouchLogicTest` 38/38 (kotlinc 2.0.21); kotlinc syntax check of the files changed on both sides 0 syntax errors; behaviour-check 694 markers, 0 missing; focus-check 0 findings (2 known open player zooms); ui-check 0 over baseline; protected-check no change; english-check only existing translation keys. Gradle and the device not run.
- Open: device test of B-180 and B-243 to B-250 (all **not device tested**); player zooms (`PRoundButton`, `PSkipPill`) need their own approved plan; trailer in the cinema view is a separate task.
- Next free: T-231, B-251, TESTING T75.

## UPDATE 2026-12-11 - T-227 Cursor moves before a row removes itself, audit A5 + B4 (branch claude/t-227-focus-before-remove)

- Branch from the T-226 branch (`claude/wonderful-tesla-y5i03c`, 9f25c95): **merge after T-226**. T-228, T-229, T-230 run in parallel on other branches; expect trivial conflicts in CHANGELOG, register, TESTING, audit and this file.
- Done: shared helper `FocusRemove.kt` + pure `FocusRemoveLogic.kt` (next row, else previous, else fallback; lists without keys keep the slot except for the last card). Applied to Downloads "Delete" (both lists, episodes, last episode of a series back to the overview), profile "Delete", MDBList "Remove list", "Delete VPN configuration", "Remove from favorites" (last card, new `FavFocus.request`), long OK on the last "Continue watching" card. Download and profile rows now have keys. `ConfirmPill` has an optional `modifier`. None of the six places already kept the focus, none skipped. Register B-245 (markers of B-227 and B-244 moved with the code), TESTING T70, CHANGELOG, audit A5/B4 marked, task file `docs/tasks/T-227-focus-before-remove.md`.
- Checks: `FocusRemoveLogicTest` 6/6, `FocusReturnLogicTest` 5/5 (kotlinc 2.0.21); kotlinc syntax check of the 7 changed Kotlin files 0 syntax errors; behaviour-check 638 markers, 0 missing; focus-check 0; ui-check 0 over baseline; protected-check no change; english-check only German UI keys. Not run: Gradle, device (B-245 and B-244 steps).
- Open: one-frame sidebar flash after deleting the last episode of a series (needs T-230's park helper; done in the integration, see the entry above); `FavFocus.request` from the open menu popup is unverified on a device (the delayed `FavFocus.follow` is the backup).
- Next free after the reserved ones: T-231, B-251, TESTING T75.

## UPDATE 2026-12-11 - T-228 Sidebar Right returns to the element the cursor came from (branch claude/t-228-sidebar-return)

- From `claude/wonderful-tesla-y5i03c` (T-225, T-226). Audit A6, approved 11 Dec 2026. Merge after that branch; T-227, T-229, T-230 run in parallel (expect trivial doc conflicts in CHANGELOG, register, TESTING, this file).
- Compose 1.12.1 sources checked: `focusRestorer` stores only one level (every scroll container is its own focus target), cannot restore a disposed lazy item, and redirects every programmatic `requestFocus` into its container through `onEnter`; a new content focus group would change Left. So no `focusRestorer`: new `Modifier.returnLevel()` (`Nav.kt`) stores the focused child on exit only (`saveFocusedChild`), `ReturnMemory` (`SidebarReturnLogic.kt`) keeps the level only when the same key press entered the sidebar (`Calm.keyCount`), `Sidebar.kt` tries level, `ContentMemory`, `ContentFocus` in that order. Levels on Home main list, settings tab bar, Browse (filters, chips, grid, cinema row), categories (list, grid, tiles), Search (result list, rows, people row), Downloads tab. Details and limits: `docs/tasks/T-228-sidebar-return.md`.
- Register B-246, TESTING T71, CHANGELOG, audit A6 marked.
- Checks: `SidebarReturnLogicTest` 7/7 (kotlinc 2.0.21); kotlinc syntax check of the changed files 0 syntax errors; behaviour-check 0 missing; focus-check 0; ui-check 0 over baseline; protected-check origin/dev no change; english-check origin/dev only German UI keys of T-225/T-226. Not run: Gradle, device (B-246 steps).
- Open: search panel, header buttons and category pills keep the old fallback (no level); device check.
- Next free (unchanged by this task): T-231, B-251, TESTING T75.

## UPDATE 2026-12-11 - T-229 Zoom inside the focus node (branch claude/t-229-focus-zoom)

- Branch from `claude/wonderful-tesla-y5i03c` (T-225, T-226). Audit B5 done: new `Modifier.focusZoom { s }` (`FocusZoom.kt`) draws the focus zoom without moving the layout and keeps the bring-into-view room (`BringIntoViewModifierNode`, `FocusZoomLogic.zoomedRect`); it replaces the `graphicsLayer` zoom line in 38 components (all 37 script findings plus `BoomerTile`; the two person cards of T-225 / T-226 now use it too). `focus-check.py` second check "ZOOM BEFORE FOCUS NODE" (37 before, 0 after; 2 known open in the player). Register B-247 (markers of B-243, B-244 moved to `focusZoom`), TESTING T72, DESIGN.md section 3 rule, CHANGELOG, audit marked, task file `docs/tasks/T-229-focus-zoom.md`.
- Checks: `FocusZoomLogicTest` 5/5 (kotlinc 2.0.21); `FocusZoom.kt` compiled against the Compose 1.12.1 class jars (0 errors); syntax check of 20 Kotlin files 0 syntax errors; behaviour-check 634 markers, 0 missing; focus-check 0 findings; ui-check 0 over baseline; protected-check origin/dev no change; english-check no new finding. Not run: Gradle, device (B-247 steps).
- Open: player buttons `PRoundButton`, `PSkipPill` (protected area, own plan). Merge after T-227, T-228 (doc conflicts expected).
- Next free after the reserved ones: T-231, B-251, TESTING T75 (unchanged).

## UPDATE 2026-12-11 - T-230 Focus swaps and row memory (branch claude/t-230-focus-swaps-memory)

- From `claude/wonderful-tesla-y5i03c` (T-225, T-226). Subtasks committed one by one: T-230a park the focus during content swaps (B1-B3: settings pages, category folders, content choice folders, Add playlist steps, Downloads episodes, ViewLive bar; new `FocusPark.kt`, `FocusSwapLogic.kt`), T-230b `focusRestorer` on cast / similar rows (B6), T-230c `enterRemembered` on person tabs, Sports Hub tabs, filter pills, header tabs (B7), T-230d own channel lists keyed by channel id (C1), T-230e `focusSoon` in the C2 dialogs, T-230f docs. Register B-244 marker updated, B-248 to B-250, TESTING T73, T74, CHANGELOG, audit marked, task file `docs/tasks/T-230-focus-swaps-memory.md`.
- Checks: `FocusSwapLogicTest` 8/8 (kotlinc 2.0.21); kotlinc syntax check of every changed file 0 syntax errors; behaviour-check 645/0 missing; focus-check 0; ui-check 0 over baseline; protected-check (origin/dev) no change; english-check only German UI keys. Not run: Gradle, device (B-248 to B-250 steps).
- Open: player files not touched (protected; player lists and delays not reviewed); "Continue watching" / home rows left unkeyed on purpose (scroll follows the first key); LiveTab keyboard `delay(300)` not in C2. Merge after T-227, T-228, T-229 (doc conflicts expected, trivial).
- Next free: T-231, B-251, TESTING T75.

## UPDATE 2026-12-11 - T-226 Focus quick fixes A1-A4, B8 (branch claude/wonderful-tesla-y5i03c)

- On top of T-225 (same branch). Done: search people row zoom (A1), Downloads episodes close back to the series button and first episode at once (A2, A3), Back key closes the episodes (B8), "Remove from Recently watched" moves the cursor first (A4). Register B-244, TESTING T69, CHANGELOG, task file `docs/tasks/T-226-focus-quick-fixes.md`, audit marked.
- Checks: `FocusReturnLogicTest` 5/5 (kotlinc 2.0.21); syntax check 0 errors; behaviour-check 629/0 missing; focus-check 0; ui-check 0 over baseline; protected-check no change; english-check only German UI keys. Not run: Gradle, device.
- Bigger steps of the audit handed to their own sessions (maintainer request 11 Dec 2026), each branched from this branch, numbers reserved: T-227 (A5, B4: move focus before removing; B-245, T70), T-228 (A6: sidebar Right returns to the last content element; B-246, T71), T-229 (B5: shared zoom helper; B-247, T72), T-230 (B1-B3, B6, B7, C1, C2: no focus gap on content swaps, row and tab memory; B-248 to B-250, T73, T74). Merge order: this branch, then T-227, T-228, T-229, T-230 (expect trivial doc conflicts).
- Next free after the reserved ones: T-231, B-251, TESTING T75.

## UPDATE 2026-12-11 - T-225 Cursor goes back to the right place (branch claude/wonderful-tesla-y5i03c)

- Branch from `dev` (d87dddd, contains #318 to #328). Maintainer report: cursor lands on the nearest element instead of the chosen one.
- Done: settings tab bar is a focus group, so its `onEnter` finally runs (B-180 never worked; Settings > View "Cards", Settings > Player "Extra picture"); director chips are remembered ("d:") and restored, the cinema view opens the detail for it (`onRestoreOpen`); `PersonCard` zoom drawn inside the focusable node, so Down no longer jumps to a taller neighbour; cinema view focuses the title card before closing the detail (no sidebar flash). New `FocusReturnLogic.kt` + test, `.claude/scripts/focus-check.py` (dead enter/exit rules), register B-180 updated and B-243, TESTING T67, T68, CHANGELOG, task file `docs/tasks/T-225-focus-return.md`.
- Checks: `FocusReturnLogicTest` 4/4 (kotlinc 2.0.21); focus-check 0 findings (1 before); kotlinc syntax check of the changed files 0 syntax errors; behaviour-check, ui-check, english-check, protected-check: see commit message. Not run: Gradle, device (B-180, B-243 steps).
- Whole-app focus review (read only): `docs/quality/focus-audit-2026-12.md`, findings A1-A6 (confirmed in code), B1-B8 (device check), C1-C3.
- Open (step 2, needs approval): the audit's suggested order (A1-A4 + B8 first). Trailer in the cinema view: separate task (maintainer).
- Next free: T-226, B-244, TESTING T69.
## UPDATE 2026-12-11 - T-227d Series TMDB id from Xtream (branch claude/t-227d-series-tmdb-id)

- Branch from the T-227 plan branch. Protected area (IPTV core), minimal change: no series id, `Models.clean`, `Item.mk`, cache version, database or episode change.
- Done: `XtreamLogic.tmdbOf`, `Series.tmdb`, the series placeholder line carries `tmdb="…"`, `Models.kt` takes the first non-zero value of a series' entries into `Item.tmdb`. Cache (`PlaylistCacheIO` v7) and database (`CatalogWriter`) already store the field; `LazySeries`/`MultiLogic` copy the item. Register B-241, TESTING T65, CHANGELOG, T-227 task file.
- Checks: `XtreamLogicTest` + new `SeriesTmdbParseTest` + `SeasonMergeParseTest` + `SeriesModLogicTest` 33/33 (kotlinc 2.0.21, pure files, stub for `IdAlias`); behaviour-check, ui-check, protected-check, english-check: see the report. Not run: Gradle, `Round21Test` (needs `LazySeries`), device (B-241 steps).
- Open: unverified whether every panel sends `tmdb` in `get_series`; the id has no effect until T-227a. Expect trivial doc conflicts with T-227a (B-240/T64) and T-227e (B-242/T66).
- Next free: B-243, TESTING T67 (unchanged by this task).
## UPDATE 2026-12-11 - T-227e bare end code removed for the TMDB search (branch claude/t-227e-end-code-search)

- Done: `MatchLogic.searchTitle` (so also `sameTitle` and `pick`) removes a bare upper case language code at the end ("The Godfather DE" -> "The Godfather") when the code is known (`LangTagLogic.isCode`, new accessor, `CODES` unchanged), the title has more than one word and the rest is not all upper case. Word-like codes IT/US/AT/UK/DE/ES: allowed, upper case only. `Models.clean`, `Item.mk`, `detectTagged`, ids, cache format, `MATCH_V` and `Meta.kt` untouched. Register B-242, TESTING T66, CHANGELOG, T-227 task file.
- Checks: `MatchLogicTest` 12/12 (kotlinc 2.0.21 embedded compiler, stubs for `Kind`); behaviour-check, ui-check, protected-check, english-check: see commit message. Not run: Gradle, device (B-242 steps).
- Open: titles matched before keep their old result (T-227g / T-226); "Stephen King's IT" is searched without "IT" (known cost). Expect trivial doc conflicts with T-227a (B-240/T64) and T-227d (B-241/T65).
- Next free: T-228, B-243, TESTING T67.
## UPDATE 2026-12-11 - T-227a merge by TMDB identity key, memory mode (branch claude/t-227a-merge-by-tmdb-id)

- Branch from the T-227 plan branch. Done: new `TitleKeyLogic.kt` (provider TMDB key, `trustedCachedId` returns 0 until T-227g), `LangMergeLogic` (`grouper`, optional `idKey` in `merge` and `versions`), `LangVersions` (identity key for merge, others, inLang, langsOf; title-key aliases for id-less versions). `Meta.kt`, `Models.clean`, `Item.mk`, ids, cache and database untouched. Register B-240 (B-012 and B-038 pointers extended), TESTING T64, CHANGELOG, T-227 task file.
- Checks: `TitleKeyLogicTest` + `LangMergeLogicTest` 26/26 (kotlinc 2.0.21, with a one-line `LangTagLogic` stub); `LangVersions.kt` could not be compiled alone (needs `Item`), read only. behaviour-check, ui-check, protected-check, english-check: see commit message. Not run: Gradle, device (B-240 steps).
- Speed: normKey without regex, group computed once per call; **not measured on a device**.
- Open: detail page shows other names only with T-227b; database mode T-227f; cached ids T-227g. Other parallel sessions use B-241/T65 (T-227d) and B-242/T66 (T-227e): expect trivial doc conflicts.
- Next free: B-243, TESTING T67 (after the parallel sessions).

## UPDATE 2026-12-11 - T-227 merge titles under different names: analysis and plan (branch claude/vibrant-ride-7je3ep)

- Request: "Der Pate" and "The Godfather DE" (and series under two names) still show as two cards. Docs only, nothing implemented.
- Renumbered from T-225 to T-227: T-225 is PR #329 (genre detection finishes), T-226 is PR #332 (rolling cache refresh, plan). Both are dependencies (section 4a of the task file); #329 also uses B-232, which `dev` already has.
- Done: `docs/tasks/T-227-merge-titles-across-names.md` (what T-099 and T-076 already merge, six causes, merge by TMDB identity key, subtasks T-227a to T-227f, wrong-match options A/B, limits, tests, device steps, questions Q1 to Q5).
- Key facts: the TMDB merge (T-076) only runs in the category preview and "Top rated"; series get no provider TMDB id; a bare end code ("… DE") is not removed for the TMDB search; `Models.clean` must not change (series ids `s_` + cleaned title).
- Checks: none (docs only). Not run: Gradle, device.
- Decided (maintainer delegated, section 7 of the task file): option B (`exact` flag, T-227g after #329), no re-match wave, database mode later. T-227c folded into T-227g.
- Started in own sessions (Sonnet, medium): T-227a (B-240, T64), T-227d (B-241, T65), T-227e (B-242, T66). Waiting: T-227b (after a), T-227g (after #329 and a), T-227f (after device test).
- Next free: T-228, B-243, TESTING T67.

## UPDATE 2026-12-11 - T-224m Player V8 and V11 on touch (branch claude/t-224m-player-v8-v11)

- Branch from `origin/dev` (all T-224 PRs #318 to #328 and #330 merged). Protected area (player), scope of the approved T-224h plan (audit V1 to V11). `PlayerScreen.kt` not changed.
- Done: V8 long press in the player channel list (category favourite, channel favourite / menu, remove a recent chip) via `tapOrHold` with the long OK action (`PlayerLive.kt`); V11 guide on touch without picture hole and preview, header height from `PlayerTouchLogic.guideHeaderDp` (at least five rows where the screen allows, never below the title row), show details only with room (`PlayerGuide.kt`). Register B-239, TESTING T63, CHANGELOG, PLAYER.md, audit V8/V11 marked, T-224h and T-224l task files updated, task file `docs/tasks/T-224m-player-v8-v11.md`.
- Checks: `PlayerTouchLogicTest` 13/13 (kotlinc 2.0.21); kotlinc parse of the two Compose files: no syntax error; behaviour-check 642 markers, 0 missing (B-234 marker moved to the new `tapOrHold` line); ui-check 0 over baseline; protected-check no change; english-check no German word. Not run: Gradle, device (B-239 steps).
- Open: the 110 dp estimate for the guide's fixed parts (device check); V12, V14, V16, V18 to V21 and the other items in `docs/tasks/T-224l-rest.md`.
- Next free: B-243, TESTING T67.

## UPDATE 2026-12-11 - T-224l The rest on touch, T-224 complete (branch claude/t-224l-rest, PR #330)

- Branch from `claude/t-224k-sports` (PR #328): **merge only after #328** (and with it #327 to #322, #319). Expect trivial conflicts in CHANGELOG, register, TESTING, audit file, WORK_STATE and `Lang.kt` with the other open T-224 PRs (this task uses B-238 and T62).
- Done: archive page tap selects the channel, long press shows a show's description (M22); simple mode PIN overlay takes taps, no preview on touch (B2, B3); Downloads Back closes an opened series on touch (B4); update notes scroll (P9); What's new key hint hidden on touch (P10); Donate links open in the browser on tap, QR text without "scan with the camera" (P11, D8); menu and Home layout editors: touch hint, no miniature (P14); diagnostics box 300 dp (P15). New `RestTouchLogic.kt`, `DictT224l.kt` (4 texts, 16 languages), register B-238, TESTING T62, CHANGELOG, audit marked, task file `docs/tasks/T-224l-rest.md` (with the list "open after T-224a to l" and the merge order).
- Checks: `RestTouchLogicTest` + `DictT224lTest` 11/11 (kotlinc 2.0.21); syntax read of the changed Kotlin files; behaviour-check 603 markers, 0 missing; ui-check 0 over baseline (2 entries below baseline, not lowered here); protected-check no change; english-check only German UI keys. Not run: Gradle, device (B-238 steps).
- Open: see `docs/tasks/T-224l-rest.md` (V8, V11 and other player minors, L3, L5, L10, P4 update card, S5, G2 dialogs, G7/P8 keyboard, T6 to T9); native review of `DictT224l.kt`; nothing compiled with Gradle.
- **T-224 subtasks and PRs:** a #319, b #318, c #320, d #321, e #322, f #323, g #324, h #325, i #326, j #327, k #328, l #330. Merge order: #319, #318, #320, #321, #322, #323, #324, #325, #326, #327, #328, #330 (details in the task file).
- **Device check due now (D3):** the main flow of `docs/quality/mobile-audit-2026-12.md` section 15, plus the B-227 to B-238 test steps; then repeat steps 2 to 4 on a TV or Fire TV. Nothing was compiled with Gradle, so the first build of the merged result may show compile errors in the Compose files (only syntax was read).
- Next free: B-239, TESTING T63.

## UPDATE 2026-12-11 - T-224k Sports hub on touch (branch claude/t-224k-sports)

- Branch from `claude/t-224j-settings` (PR #327; #318 to #327 all open, `origin/dev` already contained): **merge only after #327 (and with it #326 to #319)**. Expect trivial conflicts in CHANGELOG, register, TESTING and `Lang.kt` with the other open T-224 PRs (this task uses B-237 and T61).
- Done: tap on the goal / kick-off alert jumps to the game, touch hint "Tap: to the game" (T1, `DictT224k.kt`, 16 languages); match action row scrolls sideways (T3); news dialog scrolls with "Close" below (T4); `FRow`, "Fix channel" row, hub sport row and table "Close" at least 48 real dp (T5). T2 was already done by T-224a. New `SportTouchLogic.kt`, register B-237, TESTING T61, CHANGELOG, audit marked, task file `docs/tasks/T-224k-sports.md`.
- Checks: `SportTouchLogicTest` + `DictT224kTest` 7/7 (kotlinc 2.0.21); parse check of the changed Compose files: no syntax error. behaviour-check, ui-check: see commit message. Not run: Gradle, device (B-237 steps).
- Open: T6 to T9 (minor); native review of `DictT224k.kt`; nothing compiled with Gradle.
- Next free: B-238, TESTING T62. Next subtask T-224l not started.

## UPDATE 2026-12-11 - T-224j Settings on touch (branch claude/t-224j-settings)

- Branch from `claude/t-224i-search` (PR #326; #318 to #326 all open, `origin/dev` already contained): **merge only after #326 (and with it #325, #324, #323, #322, #319)**. Expect trivial conflicts in CHANGELOG, register, TESTING and `Lang.kt` with the other open T-224 PRs (this task uses B-236 and T60).
- Done: "Adjust screen" and "Colour keys" hidden on touch (P1, P13; values kept), `PillRow` wraps the long pill rows on touch (P4), download title fills the row (P4), Live view panel controls touch sized (P6), phone search card scrolls (P2), five long-OK / Menu hints with touch wording (P3, `DictT224j.kt`, 16 languages). New `SettingsTouchLogic.kt`, register B-236, TESTING T60, CHANGELOG, audit marked, task file `docs/tasks/T-224j-settings.md`.
- Checks: `SettingsTouchLogicTest` + `DictT224jTest` 10/10 (kotlinc 2.0.21); syntax read of the changed Compose files: no parse error. behaviour-check, ui-check, english-check, protected-check: see commit message. Not run: Gradle, device (B-236 steps).
- Open: update card row (P4, `UpdateCard.kt`), sidebar entry of the phone search (H2), native review of `DictT224j.kt`; nothing compiled with Gradle.
- Next free: B-237, TESTING T61. Next subtasks T-224k, T-224l not started.

## UPDATE 2026-12-11 - T-224i Search on touch (branch claude/t-224i-search)

- Branch from `claude/t-224h-player` (PR #325; #318 to #325 all open, `origin/dev` already contained): **merge only after #325 (and with it #324, #323, #322, #319)**. Expect trivial conflicts in CHANGELOG, register and TESTING with the other open T-224 PRs (this task uses B-235 and T59).
- Done: device keyboard on touch (D9, setting and key unchanged), scrolling left panel, touch sizes (suggestions, chips, links, clear X, hero buttons), long press removes a last search (M18), Back leaves at once (M20), guide search dialog fits the screen with a "Close" pill, "Show all" last-searches dialog fits. New `SearchTouchLogic.kt`, `SearchTouchLogicTest.kt`; no new text. Register B-235, TESTING T59, CHANGELOG, audit marked, task file `docs/tasks/T-224i-search.md`.
- Checks: `SearchTouchLogicTest` 4/4 (kotlinc 2.0.21); syntax read of the two Compose files: no syntax error. behaviour-check, ui-check: see commit message. Not run: Gradle, device (B-235 steps).
- Open: guide search hit list may be covered by the device keyboard (unverified); nothing compiled with Gradle.
- Next free: B-236, TESTING T60. T-224a to T-224i are the main flow; device check by the maintainer follows (D3). Next subtasks T-224j to T-224l not started.

## UPDATE 2026-12-11 - T-224h Player on touch (branch claude/t-224h-player)

- Branch from `claude/t-224g-detail` (PR #324; #318 to #324 all open, `origin/dev` already contained): **merge only after #324 (and with it #323, #322, #319)**. Expect trivial conflicts in CHANGELOG, register and TESTING with the other open T-224 PRs (this task uses B-234 and T58).
- Protected area (`PlayerScreen.kt`): plan in `docs/tasks/T-224h-player.md`, scope as approved on 11 Dec 2026. Done: live bar buttons "Channel list", "TV guide", "Pause" (V1, V2, V15); gesture key (V3); touch activity keeps bars open (V4); tap on the picture closes panel / list, panels swallow taps, guide close button (V5); panel height in app dp and scrolling panels (V6); "Categories" pill and category tap (V7); guide category tap and window drag (V9, V10); archive tap selection (V13); touch sizes (V17). New `PlayerTouchLogic.kt`, `PlayerTouch.kt`, `PlayerTouchLogicTest.kt`; no new text. Register B-234, TESTING T58, CHANGELOG, PLAYER.md, audit marked.
- Checks: `PlayerTouchLogicTest` 9/9 (kotlinc 2.0.21); behaviour-check 578 markers, 0 missing; ui-check 0 over baseline; protected-check no change; syntax read of the changed Kotlin files: no parse error. Not run: Gradle, device (B-234 steps).
- Open: V8, V11, V12, V14, V16, V18 to V21 (reasons in the task file); guide header may be crowded on a phone (close button added); nothing compiled with Gradle.
- Next free: B-235, TESTING T59. Next subtask: T-224i (search). Not started.

## UPDATE 2026-12-11 - T-224g Detail page and person page on touch (branch claude/t-224g-detail)

- Branch from `claude/t-224f-lists` (PR #323; #318 to #323 all open, `origin/dev` already contained): **merge only after #323 (and with it #322, #319)**. Expect trivial conflicts in CHANGELOG, register, TESTING and `Lang.kt` with the other open T-224 PRs (B-228 to B-232 and T52 to T56 are theirs; this task uses B-233 and T57).
- Done: no trailer autoplay on touch, the "Trailer" button asks first (M9, D6); button and option rows wrap (`ActionRow`, M10); long press on an episode opens a menu (watched, download) with a touch hint on the first episode (M11); the person page profile column scrolls (M23). New `DetailTouchLogic.kt`, `DictT224g.kt` (1 text, 16 languages), register B-233, TESTING T57, CHANGELOG, audit marked, task file `docs/tasks/T-224g-detail.md`.
- Checks: `DetailTouchLogicTest` + `DictT224gTest` 10/10 (kotlinc 2.0.21); behaviour-check 562 markers, 0 missing; ui-check 0 over baseline; protected-check no change; english-check lists German UI keys only. Syntax read of the two Compose files: no syntax error. Not run: Gradle, device (B-233 steps).
- Open: native review of `DictT224g.kt`; the `FlowRow` option rows do not centre the trailing text vertically (cosmetic); M12 to M15 left as in the audit.
- Next free: B-234, TESTING T58. Next subtask: T-224h (player, own plan and approval first) or T-224i (search). Not started.

## UPDATE 2026-12-11 - T-224f Movies / Series lists on touch (branch claude/t-224f-lists)

- Branch from `claude/t-224e-live-tv` (PR #322; #318 to #322 all still open, `origin/dev` already contained): **merge only after #322 (and with it #319)**. Expect trivial conflicts in CHANGELOG, register, TESTING and `Lang.kt` with the other open T-224 PRs (B-228 to B-231 and T52 to T55 are theirs; this task uses B-232 and T56).
- Done: pages of the database list and the Stalker "load more" follow the visible range on touch (M1: `BrowseDbLogic.readRange`, `nearEnd`, `pagesFor(..., lastFocus)`, `BrowsePaged.want(focus, lastVisible)`), year popup grid and scroll (M3), tappable cinema hint with touch wording (M2), category menu by long press without the key-only move, rows 48 real dp (M6), pill row scrolls (M8), Back leaves at once in both screens (M5). New `BrowseTouchLogic.kt`, `DictT224f.kt` (2 texts, 16 languages), register B-232, TESTING T56, CHANGELOG, audit marked, task file `docs/tasks/T-224f-lists.md`.
- Checks: `BrowseTouchLogicTest` + `DictT224fTest` + `LiveTouchLogicTest` 21/21 (kotlinc 2.0.21; paging functions compiled from a scratch copy of `BrowseDbLogic`). Syntax read of the changed Compose files: no syntax error. Not run: Gradle, device (B-232 steps).
- Open: M4/M13 sizes (T-224a), M7 accepted; native review of `DictT224f.kt`; the existing `BrowseDbLogicTest` was not compiled here (needs Android classes), CI runs it.
- Next free: B-233, TESTING T57. Next subtask: T-224g (detail). Not started.

## UPDATE 2026-12-11 - T-224e Live TV on touch (branch claude/t-224e-live-tv)

- Branch from `claude/t-224a-touch-foundation` (PR #319 not merged yet; #318, #320, #321 open): **merge only after #319**. `origin/dev` was already contained. Expect trivial conflicts in CHANGELOG, register, TESTING and `Lang.kt` with the other open T-224 PRs (B-228 to B-230, T52 to T54 are theirs; this task uses B-231 and T55).
- Done: long press on channel and category rows (L1, L2, L11, G3), no key-only move on touch, own-list header scrolls (L4), device keyboard in the Live search (L6), scrim tap closes the name dialog and the guide picker plus a "Close" button (L7), Back leaves at once (L8); L9 was already done by T-224a. New texts `DictT224e.kt` (3 texts, 16 languages). `LiveTouchLogic.kt`, register B-231, TESTING T55, CHANGELOG, audit marked, task file `docs/tasks/T-224e-live-tv.md`.
- Checks: `LiveTouchLogicTest` + `DictT224eTest` 12/12 (kotlinc 2.0.21). Not run: Gradle, device (B-231 steps).
- Open: L3 (kept as D7), L5, L10 (minor); native review of `DictT224e.kt`.
- Next free: B-232, TESTING T56. Next subtask: T-224f (lists).

## UPDATE 2026-12-11 - T-224d Home, sidebar, header, Back (branch from T-224a)

- Done: calm trailer off on touch (H1, D5), sidebar scrolls and has no phone-search entry on touch (H2), header left group scrolls sideways (M24), "Show all" touch target (M13), row arrow hidden on touch (M14), touch Back path through `HomeTouchLogic.backStep` (G5, H7); H3 to H5 closed by T-224a. Register B-230, TESTING T54, CHANGELOG, audit marked.
- Branch `claude/t-224d-home-sidebar`, based on `claude/t-224a-touch-foundation` (PR #319): **merge only after #319**. At the time of writing #318, #319, #320 were all still open. #318 and #320 touch the same doc lines (CHANGELOG, register, TESTING): expect a trivial merge conflict there; B-228, B-229, T52, T53 are theirs, this task uses B-230 and T54.
- Checks: `HomeTouchLogicTest` + `BillboardLogicTest` 27/27 (kotlinc 2.0.21), behaviour-check 0 missing, ui-check 0 over baseline, protected-check and english-check run. Not run: Gradle, device (B-230 steps).
- Open: sidebar open width still counts the "Phone search" label on touch (harmless, only matters when labels show).
- Next: T-224e Live TV (L1, L2, L4, L6-L9, L11). Next free: B-231, TESTING T55.

## UPDATE 2026-12-11 - T-224c first start on touch done (branch claude/t-224c-first-start)

- Branch from `claude/t-224a-touch-foundation` (PR #319, not yet in `dev`); the PR into `dev` must be merged after #319 (then merge `origin/dev` into the branch).
- Done: audit A1-A3, S1-S6 (S5 partly): no extra density on Add playlist, `FlowRow` button rows, Cancel / Back buttons on loading, language step and content choice, scrolling loading column, content-choice header as first grid item on touch, long press on folder tiles. New `FirstStartTouchLogic.kt` (+ test), register B-229 (pointers in B-099, B-100), TESTING T53, CHANGELOG, task file `docs/tasks/T-224c-first-start.md`.
- Checks: `FirstStartTouchLogicTest` 4/4 (kotlinc 2.0.21); behaviour-check 543/0 missing; ui-check 0 over baseline; protected-check clean; english-check only German UI keys. Not run: Gradle, device (all entries not device tested, D3).
- Open: S5 touch wording of the folder help text (needs a new Dict file); device check of the header-in-grid search field.
- Numbers: B-228 / T52 stay with T-224b (PR #318). Next free: T-225, B-230, TESTING T54.

## UPDATE 2026-12-11 - T-224b system bars (audit G2), branch claude/t-224b-system-bars

- Done: `SystemBarsLogic.kt` (pure), `MobilePrefs.applySystemBars` (hide status and navigation bars, transient by swipe, cut-out mode SHORT_EDGES from API 28, decor not fitting system windows), `MainActivity`: called in `onCreate`, `onResume`, `onWindowFocusChanged`; `setContent` wrapped in a box with `windowInsetsPadding(WindowInsets.displayCutout)` on touch only (`App()` untouched, for T-224a). Register B-228, TESTING T52, CHANGELOG, audit G2 marked. B-227 and T51 are T-224a.
- Checks: `SystemBarsLogicTest` 3/3 (kotlinc 2.0.21). Not run: Gradle compile, device.
- Open: dialogs (own window) may show the bars while open (unverified); the player's bottom controls were not changed. Device steps in B-228.
- Next free: T-225, B-229, TESTING T53.

## UPDATE 2026-12-11 - T-224a touch foundation done (branch claude/t-224a-touch-foundation)

- Branch `claude/t-224a-touch-foundation` from `dev` (22866bb) with the T-224 audit branch merged in (no PR for the audit existed).
- Done: `SizeClassLogic.touchMinAppDp`; `LocalUiFactor`, `isTouch`, `touchMin`, `touchHeight`, `touchTarget` (`Ui.kt`); `tapOrHold` (`Keys.kt`); `App()` provides the factor and the touch target size; shared controls and header/sidebar/tabs sized; long press on Home/Live cards and "Continue watching". API in `docs/DESIGN.md` 4.8. Task file `docs/tasks/T-224a-touch-foundation.md`, register B-227, TESTING T51.
- Checks: `SizeClassLogicTest` 9/9 (kotlinc 2.0.21); behaviour-check 538 markers, 0 missing; ui-check 0 over baseline; english-check and protected-check clean. Not run: Gradle, device.
- Numbering: `dev` already used B-220 to B-226 and T50 (T-222), so T-224a took B-227 and T51. Next free: T-225, B-228, TESTING T52.
- Next: PR into `dev`, then T-224c to T-224l on top. Known side effect until T-224d: taller sidebar entries overflow sooner on a phone (no scroll yet, H2).

## UPDATE 2026-12-11 - T-224 phase 1 done (mobile audit), waiting for approval

- Branch `claude/awesome-heisenberg-ch9w3w`. D3 decided: device check once after the main-flow subtasks.
- Done: `docs/quality/mobile-audit-2026-12.md` (every screen; global G1-G7, sections per screen group, priority list, subtasks T-224a to T-224l, decisions D4 to D9, device checklist). Read only; five search sweeps, findings checked by the main agent.
- Key facts: phone draws at uiFactor 0.72, so "48 dp" is about 35 real dp; no inset handling with targetSdk 37; long OK / Menu have no touch path; blockers H1 (Home calm trailer), M1 (database paging follows focus), V1/V2 (player: no channel list / guide by touch), V9 (guide category tap).
- Checks: none (docs only). Not run: Gradle, device.
- Maintainer approved the plan, D4 to D9 (as recommended, D8 = tap opens the link) and the player subtask. One session per subtask (Sonnet or Opus, effort at most medium). Order: T-224a first (shared helpers), T-224b in parallel; T-224c to T-224l start after T-224a is merged into `dev`.
- Next free: T-225, B-220, TESTING T50.

## HANDOFF 2026-12-11 - T-224 phone usability audit (planned, not started)

**Branch:** `claude/awesome-heisenberg-ch9w3w`, from `dev` at 04bf414 (after PR #317). Only docs changed.
**Maintainer decision:** the phone version is now a target (replaces the T-146 "best effort" rule): the main features must work and every element must be visible and usable by touch. Thorough audit of every screen, TV behaviour unchanged.
**Next step (new chat):** read `docs/tasks/T-224-phone-usability-audit.md`, D1 (landscape only) and D2 (tablet too) are decided, ask D3, then phase 1 (read-only audit) into `docs/quality/mobile-audit-2026-12.md` with subtasks T-224a ff. Fixes only after approval.
**Checks:** none run (docs only).
**Next free:** T-225, B-221, TESTING T50.


## UPDATE 2026-12-10 - T-222 review follow-ups (PR #311)

- Done on `claude/player-optimisation`: hint of "Live TV: other quality on stutter" says the better quality returns after a channel switch (15 languages, D14); PiP and split on tier 0 fill their 4-second minimum before the 6 MB limit (`PreviewBufferLogic.secondStreamTimeFirst`, D15); CHANGELOG says "built and unit-tested in CI". Register B-222 and B-226, `docs/PLAYER.md`, translation queue updated.
- Checks: `PlayerTuningLogicTest` + `PlaybackTuningLogicTest` 16/16 and `DictT222Test` 7/7 with kotlinc 2.0.21; behaviour, protected, ui and english checks see the commit message. Not run: Gradle, device.
- Next: CI on PR #311, device test (B-222 step 2 on the low-RAM box, B-226), then merge #311 before #312.

## HANDOFF 2026-12-10 - T-222 phase 3 (split `PlayerScreen.kt`) done, pull request into `dev`

- Branch `claude/player-split` from `claude/player-optimisation`; pull request https://github.com/Emrodev/IPVIO-Stream/pull/312 into `dev`, stacked on #311 (merge #311 first).
- Done: 3.1 `PlayerScreenTypes.kt`, 3.2 `PlayerViewSetup.kt`, 3.3 `PlayerOverlays.kt` (without `ScrubCard`), 3.4 `PlayerStream.kt`, 3.5 `PlayerSettingsPanels.kt` (six panels). Left in place: `ScrubCard` (raw colours, ui-check), 3.6 SPEED/SLEEP/ASPECT (write local state). Details and per-step verification in `docs/tasks/T-222-player-optimisation.md` ("Phase 3 result").
- Docs: PLAYER.md (file structure), ARCHITECTURE.md, TECH-DEBT.md (line numbers), REFACTORING-PROGRESS.md (U-4 e), CHANGELOG.
- Checks: per step grep and normalised diff, kotlinc 2.0.21 diagnostics without the Android classpath compared with the base, string literals identical; behaviour-check 533/0 missing; protected-check no change; ui-check 0 over baseline; english-check only moved German UI keys. Not run: Gradle, unit tests in Gradle, device. The split was not compiled.
- Next: maintainer builds in Android Studio, then the smoke test in the pull request. Next free: T-223, B-227, TESTING T51.

## UPDATE 2026-12-10 - T-222 phase 2 done

- Done: settings "Automatic retries" (`retry_level`), "Live preview on the home screen" (`home_preview`), "Live TV: other quality on stutter" (`live_fallback`) in `ipvio_playback`; retry limits and live source switch in `PlayerScreen.kt`; `DictT222.kt` (10 texts, 15 languages, native review open); reset; register B-224 to B-226; TESTING T50; `docs/PLAYER.md` (new), SETTINGS.md, TRANSLATION-QUEUE, CHANGELOG.
- Checks: 22 JVM tests with kotlinc 2.0.21; behaviour-check 533/0 missing; protected and ui checks without new findings; english-check lists the new German keys only. Not run: Gradle, device.
- Next: pull request into `dev`, then phase 3 (split `PlayerScreen.kt`) in a new session. Next free: T-223, B-227, TESTING T51.

## UPDATE 2026-12-10 - T-222 phase 1 done

- Done: F5 retry guard, F2 live chip scope, F1 progress tick, F3 preview buffers per RAM tier (`PlayerTuningLogic.kt`, `PlayerScreen.kt`, `LivePreview.kt`, `DualView.kt`); register B-220 to B-223; TESTING T49; CHANGELOG.
- Checks: `PlayerTuningLogicTest` 9/9 with kotlinc 2.0.21; behaviour-check 523/0 missing; protected, ui and english checks without new findings. Not run: Gradle, device.
- Next: phase 2 (settings). Next free: T-223, B-224, TESTING T50.

## UPDATE 2026-12-10 - T-222 player optimisation: plan

- Task file `docs/tasks/T-222-player-optimisation.md` (analysis, findings F1 to F9, phases 1 to 3, settings, decisions D1 to D10). Branch `claude/player-optimisation` from `dev`. Approved in advance by the maintainer (scheduled run).
- Next: phase 1 (retry guard, live chip scope, progress tick, preview buffers), then phase 2 (settings). Next free: T-223, B-220, TESTING T49.

## UPDATE 2026-12-11 - T-223 translation gaps (14 languages, branch claude/youthful-ritchie-n8uewk)

- Done: `DictT223.kt` (14 column blocks, about 4,500 rows for the gap languages only), `loadT223Texts()` called last in `Lang.kt`, `DictT223Test` (5/5 run with the Gradle-bundled Kotlin 2.0.21 against a compile-only stub of `I18nCore`), CHANGELOG entry, `docs/tasks/T-223-translation-gaps.md`.
- Checks: behaviour-check 514 markers, 0 missing; protected-check no change. Not run: Gradle, Lang.kt compile, device.
- Open: native review of the drafts (ar, he, zh, uk first); homographs such as "Film", "Serie", "Trailer", "Sport" left as they are; the device test steps are in the task file.
- Next free: T-224, B-221, TESTING T50 (T-221 and T-222 are used by open PRs #310 and #316).

## UPDATE 2026-12-10 - T-218 to T-220 (settings tabs, phone API keys, banner shade)

- Done: T-218 settings tab row scrolls at once (B-217); T-219 API keys on the phone remote under Setup (B-218, SECURITY item 18); T-220 reading shade behind the banner text (B-219, DESIGN.md 4.6). Branch `claude/laughing-cori-nz4cc2` from `dev` after PR #303.
- Checks: `RemoteLogicTest` 20/20, `BillboardLogicTest` 21/21 (kotlinc 2.0.21); `PhoneImportTest` cases run in CI only. Not run: Gradle, device.
- Open question from the maintainer: is the separate "Save MDBList key" button needed next to "Save and check" on Settings > API keys? (answered in chat, no change yet).
- Next free: T-221, B-220, TESTING T49.

## HANDOFF 2026-12-10 - issue #300 styles and all follow-up tasks done, PR #303

**Branch:** `claude/laughing-cori-nz4cc2`, PR #303 into `dev` (https://github.com/Emrodev/IPVIO-Stream/pull/303), `dev` merged in.
**Done:** T-212 a to d (styles: model, style tab, neutral quick tiles, DESIGN.md 2.6), T-213 (kicker without bar), T-214 (IMDb as text), T-215 (`AccentMark`), T-216 (series options row only with a choice; F10 closed), T-217 (header keeps room for the genre card). Register B-209 to B-215, TESTING T42 to T46.
**Checks:** JVM tests run here with kotlinc 2.0.21: style, reset, defaults, `DictT212`, `AccentMark`, `DetailOptionsLogic`, `HeaderRoomLogic` (40/40). CI on the PR builds and runs the unit tests (CI passed for T-212a, T-212b, T-212c and T-212d; later commits pending at handoff). Not run: device tests.
**Also done:** "Slate" preset #7C8BA1 / #B8C2D0 (T-215 optional part, register B-216).
**Open:** device tests B-209 to B-216 (maintainer); native review of `DictT212.kt`.
**Next free:** T-218, B-217, TESTING T47.

## UPDATE 2026-12-10 - T-215 accent marks readable in every colour theme, PR #303

- Done: `ThemeMath.markRgb`, `Look.accentMark`, `AccentMark`; marks in 18 screen files moved to it (player and guide files untouched); `AccentMarkTest`, preset loop in `CoreLogicTest`; DESIGN.md 2.1 and 8, register B-213, TESTING T44, CHANGELOG, task file, plan F5 resolved.
- Checks: `AccentMarkTest` 6/6 (kotlinc 2.0.21); ui-check 0 over baseline; behaviour-check unchanged. Not run: Gradle (CoreLogicTest), device (B-213).
- Next free: T-218, B-214, TESTING T45. Open: T-216, T-217 decisions; "Slate" preset values (optional).

## UPDATE 2026-12-10 - T-214 IMDb rating as text, PR #303

- Done: `ScoreRow` (`HomeParts.kt`) and episode rows (`DetailScreen.kt`) show "IMDb x.x" as text; `DS.ImdbYellow` removed; DESIGN.md 4.2 and 8, register B-212, CHANGELOG, task file, plan F4 resolved.
- Checks: ui-check 0 over baseline, behaviour-check unchanged, style JVM tests 28/28. Not run: Gradle, device (B-212).
- Next free: T-218, B-213, TESTING T44. Open: T-215 to T-217 decisions.

## UPDATE 2026-12-10 - T-213 kicker without accent bar, PR #303

- Done: `Kicker` text only, keeps the bar's height (`Billboard.kt`); `kickerBar` removed from `StyleLogic`; DESIGN.md 4.3, 2.6, 8; register B-210 (tiles only) and B-211; CHANGELOG; task file.
- Checks: JVM tests 28/28 (kotlinc 2.0.21), ui-check 0 over baseline, behaviour-check unchanged. Not run: Gradle, device (B-211).
- Next free: T-218, B-212, TESTING T44. Open: T-214 to T-217 decisions.

## UPDATE 2026-12-10 - T-212d styles docs (issue #300), PR #303

- Done: `docs/DESIGN.md` 2.6 "Styles" and section 8 status, `docs/FEATURES.md` row, CHANGELOG, task file (T-212 a to d done). Next free: T-218, B-211, TESTING T44.
- Open: device test of B-209 and B-210 (maintainer); decisions on T-213 to T-217; native review of `DictT212.kt`.

## UPDATE 2026-12-10 - T-212c style treatments (issue #300), PR #303

- Renumbered: `dev` took T-211, B-208 and TESTING T41 for MDBList, so the styles task is now T-212 (B-209 style tab, B-210 treatments, TESTING T42/T43, `DictT212`), the follow-up tasks are T-213 to T-217. Next free: **T-218, B-211, TESTING T44**.
- Done: `DS.TileNeutral` and `DS.tileTone` (`Ui.kt`), quick tiles through it (`HomeScreen.kt`), `Kicker` bar only when the style keeps it (`Billboard.kt`); register B-210, CHANGELOG, task file.
- Checks: JVM tests 28/28 (kotlinc 2.0.21); ui-check 0 over baseline. Not run: Gradle, device (B-209, B-210 steps).
- Next: T-212d (DESIGN.md section on styles and section 8 status); decisions on T-213 to T-217.

## UPDATE 2026-12-10 - T-212b style tab (issue #300), PR #303

- Done: first tab "Style" on Settings > Design and color (`SettingsHub.kt`), `AppSettings.styleValues/applyStyle` (`Store.kt`), menu position in the design preview (`DesignPreview.kt`), `DictT212.kt` (12 texts, 16 languages, native review open) registered in `Lang.kt`, `DictT212Test`, register B-209, SETTINGS.md, TESTING.md T43, TRANSLATION-QUEUE, CHANGELOG. German keys chosen by the assistant (see task file).
- Checks: JVM tests 28/28 with kotlinc 2.0.21. Not run: Gradle, device (B-209 steps).
- Next: T-212c treatments (neutral quick tiles, kicker bar; see T-213 first, which may drop the kicker part), register B-210.

## UPDATE 2026-12-10 - T-212a style model and storage (issue #300)

- Maintainer: plan approved as recommended, pull requests into `dev`. Decisions recorded in `docs/design/issue-300-themes-plan.md` section 7.
- Done: `StyleLogic.kt` (pure), `Look.kt` (`styleIdx`, `style`), `Store.kt` (`look_style` read in `init`, `setStyle`), `SettingsResetLogic.kt` (key in the Design reset), `StyleLogicTest.kt`, TESTING.md T42, CHANGELOG. Nothing on screen changes yet; no register entry.
- Checks: JVM tests 21/21 passed with kotlinc 2.0.21 (`StyleLogicTest`, `SettingsResetLogicTest`, `LookDefaultsLogicTest`). Not run: Gradle, device.
- Next: T-212b style tab (needs the German keys for "Style" and the style names, D7), register B-209.

## UPDATE 2026-12-10 - T-212 issue #300 UI styles: plan, awaiting approval

- Done: plan and design proposal `docs/design/issue-300-themes-plan.md` (impeccable critique, 4 styles, 3 options, recommendation), sketch `docs/design/issue-300-styles-sketch.jpg`, task file `docs/tasks/T-212-issue-300-ui-styles-plan.md`, CHANGELOG line. No app code changed. Branch `claude/laughing-cori-nz4cc2` (from `dev`), no PR.
- Recommendation: styles as presets over existing settings, one new key `look_style` (missing = today's look), colour theme never changed; first IPVIO, Minimal, Modern dark.
- Open: maintainer decisions D1 to D8 (plan section 7). `ui/redesign` no longer exists on the remote (D6). IDs: next free T-213; B-209 and B-210 reserved for this task (B-204 to B-208 are used by the T-210 and T-211 work on `dev`).
- Not run: Gradle, JUnit, device.

## HANDOFF 2026-12-10 (2) - T-211 phase B (MDBList lists) implemented
## HANDOFF 2026-12-10 (3) - T-211 MDBList, phases A and B merged into `dev`

**State:** both phases are in `dev`. Phase A (ratings on the detail screen): PR #299, merge commit `13a0e41`. Phase B (lists as categories in Movies and Series): PR #302, merge commit `b89db52`. CI (`build`, `test-change-warning`) was green on the merged heads (`567cc2e`, `2edee7a`). Both merged by the assistant on the maintainer's request; the review rule of `dev` was not met (no approving review), the merge went through on the maintainer's account. Branches `feature/T-153-mdblist-plan`, `feature/T-153-mdblist-phase-a` and `feature/T-210-mdblist-phase-b` are merged and can be deleted.
**Task:** `docs/tasks/T-211-mdblist-integration.md` (plan, decisions, implementation and test steps of both phases). Renamed from T-153, then T-210, because `dev` uses both IDs for other tasks; the branch names keep the old IDs.
**Done:**
- Phase A: MDBList key on Settings > API keys, encrypted with `Secrets` in its own file `ipvio_mdblist` (not in `ipvio_keys`, backups, sync or the phone page; "Remove keys" also removes it). Detail screen line with Metacritic, Letterboxd, Trakt (never IMDb, Rotten Tomatoes or TMDB). Cache per title 7 days, 1 hour after a failure. B-206, B-207. `MdbListLogicTest` 25 tests.
- Phase B: up to 10 public MDBList lists by address or ID, category "MDBList · <name>" with the playlist titles (title and year matching), refreshed once a day after the Trakt auto sync or by hand. List references device-wide in `ipvio_mdblist` (not in backups); matched IDs in `ipvio_importedlists` under new keys `MDBList|…`. B-208. `MdbListListsLogicTest` 14 tests.
- Texts of both phases: `DictMdbList.kt`, 20 texts in all 16 languages, not reviewed by native speakers.
**Checks run:** JVM tests 39/39 with kotlinc 2.0.21 (not Gradle; CI ran the unit tests and the debug build green). Syntax checks with kotlinc, `behaviour-check.sh`, `ui-check.sh`, `protected-check.sh`, `english-check.sh`, pre-release check section 2: no new finding. Not run: device test, Android Lint, a real MDBList API call (no key).
**Open:**
- Device test of B-206, B-207, B-208 (steps in the task file and in PRs #299 and #302), with a real MDBList key.
- Unverified API details: the field names inside `ratings` (phase A reads `source` and `value`) and where the list paging cursor is (phase B reads `next_cursor` at the top level and in `pagination`).
- MDBList terms of use for apps: not checked.
- Decision: whether Backup restore and the profile code should also clear the MDBList key (today only "Remove keys" does).
- Native speaker review of the `DictMdbList.kt` translations (ar, he, zh, uk first).
- Found on `dev`, not caused by T-211: duplicate register entries B-109, B-163, B-204; missing B-155 marker `DictT153, DictT151)` in `Lang.kt`.
**Next free:** T-212, B-209.

## UPDATE - T-210 playlist end date with reminder (branch `claude/playlist-expiry-reminder`, from `dev`)

- Done: end date per playlist in the playlist window (+1 week/month/year, no date), daily notification 7 days, 1 day, day of end, once after it ended. Files: `PlaylistExpiryLogic.kt`, `PlaylistExpiry.kt`, `PlaylistEditDialog.kt`, `PlaylistStore.kt`, `MainActivity.kt`, `PlaylistExpiryLogicTest.kt`, B-204, CHANGELOG, TRANSLATION-QUEUE, `docs/tasks/T-210-playlist-end-date-reminder.md`.
- Checks run: JVM `PlaylistExpiryLogicTest` 9/9 passed (Kotlin compiler from `/opt/gradle-8.14.3/lib`, JUnit 4.13.2, no Gradle). `behaviour-check.sh`: 472 markers, 1 missing (`DictT153, DictT151)` in `Lang.kt`, already missing on `dev` before this change). `english-check.sh`: no code or comment finding. `ui-check.sh`: no new entry.
- Not run: Android compile of the Android files (no SDK), device tests of B-204.
- Done later: the 15 texts are translated into all 16 languages (`DictT210.kt`, registered in `Lang.kt`); native review open.
- Open: device steps B-204; the decisions taken without the maintainer's answer: reminder 7/1/0 days, Xtream date as a button only, date travels with transfer and sync.
- Next: maintainer builds in Android Studio, runs `PlaylistExpiryLogicTest` and the B-204 steps.

## HANDOFF - T-208 end time on the picture

Branch `claude/awesome-curie-fy6z4q`. Implemented: own end-time overlay (switch, corner, opacity, size, background), clock and end time can stack in one corner. Task file `docs/tasks/T-208-end-time-on-picture.md`, register B-201, CHANGELOG entry under Unreleased. Not compiled (no Gradle here), not device tested. Open: translations of the new German labels (TRANSLATION-QUEUE), device test steps 1–10. Next: maintainer builds in Android Studio, runs the JVM test `ClockLayoutLogicTest` and the device steps, then the decision on the translations.

## UPDATE 2026-12-10 - issue #250 follow-up, task T-183

Branch `claude/fix-250-series-continue-watching` (from `dev`), no PR. T-153 fixed the player path; this fixes marking the resume episode as watched by hand, which removed the entry. Files: `ManualWatchedLogic.kt`, `ManualWatchedLogicTest.kt` (7 tests, not run), `Store.kt` (`WatchStore.advance`), `DetailScreen.kt`, B-184, CHANGELOG, `docs/tasks/T-183-manual-watched-offers-next-episode.md`. Not run: Gradle, tests, device. Open: device test of B-146 and B-184.

## UPDATE 2026-12-10 - T-180 issue #204 analysed (Mi Box update does not complete)

- Done: read-only analysis, task file `docs/tasks/T-180-issue-204-update-does-not-complete-mi-box.md`. No code changed, nothing committed, no PR, issue untouched.
- Finding: install path is `ACTION_VIEW` via FileProvider, result never awaited; Back is a normal cancel; signing matches the published key. Likely the unknown-sources settings page is what the reporter sees (`canRequestPackageInstalls()` false); unverified.
- Open: data from the reporter (version, Mi Box model, Android version, screen photo); maintainer decides plan A or B. Not run: Gradle, JUnit, device.

## UPDATE 2026-12-09 (6) - T-168 live preview removed, picked-up row stays in view

- Done: `HomeLive.kt` and its hook removed (maintainer request), B-162 removed from the register; `BlockRow` scrolls the page with a picked-up row. Branch `claude/remove-home-live-follow`. Not run: Gradle, JUnit, device.

## UPDATE 2026-12-09 (7) - T-178 Archive page

- Done: archive page, menu id 12 (hidden), player entry, tests, docs (register B-175, CHANGELOG, translation queue). Branch `claude/archive-page`. Not run: Gradle, JUnit, device.

## UPDATE 2026-12-09 - T-161 translations done (see `docs/tasks/HANDOFF-TRANSLATION.md`)

T-153 texts translated into 13 languages, T-151 registration moved to `Lang.kt`, `DictT153Test` added. pre-release-check section 2 has no ERROR. Not compiled, tests not run, not device tested. Native review of ar, he, zh open. Details: `docs/tasks/T-161-translations-t151-t153.md`.

## UPDATE 2026-12-09 (5) - T-164 Customize home live preview

- Done: `HomeLive.kt` (bar with the real home screen behind), entry button on the page, MainActivity hook, register B-162, CHANGELOG, translation queue (1 key), task file. Branch `claude/settings-editors-tabs-grid` (PR 270).
- Checks run: see the last report; not run: Gradle, JUnit, device.
- Open: device test B-162; genre rows ("sg", "mg") cannot be scrolled to.

## UPDATE 2026-12-09 (4) - fixes after maintainer feedback (branch `claude/settings-editors-tabs-grid`, PR 270)

- Done: search for settings restored (it was removed by mistake; the header search pill at the top left of the Settings tab is hidden instead); tab bar tabs now side by side (they stacked: fillMaxWidth inside a wrapping Column); new setting `home_tiles` so the tile row can be switched on for the new home; View live bar restyled (tab bar, segmented choices, white "Fertig"); `BillboardLogicTest` case added.
- Checks run: `behaviour-check.sh` (378 markers, 0 missing), `ui-check.sh` (0 over baseline). Not run: Gradle, JUnit, device.
- Open: device test (B-126, B-140, B-160, B-161); a real-screen live preview for Customize home (only the miniature exists); picture cards on the View page; translation of 2 keys.

## UPDATE 2026-12-09 (3) - T-163 settings tab bar, Menu editor, colour cards, search removed

- Done: `SettingsTabBar` for all tabbed settings pages and the View page; `MenuEditor.kt` (Menu uses the pick-up editor + sidebar miniature); `ThemeCard.kt` (colour cards on Design and Color); search field and `SETTING_HITS` removed (B-140 removed, B-126 shortened); register B-161, CHANGELOG, translation queue (2 keys), task file.
- Checks run: `behaviour-check.sh` (365 markers, 0 missing), `ui-check.sh` (0 over baseline). Not run: Gradle, JUnit, device; no Kotlin compiler here.
- Open: device test of B-160 and B-161; picture cards on the View page (not built); T-161, T-162, T-163 are uncommitted (commit/push was denied by the permission check).

## UPDATE 2026-12-09 (2) - T-162 home layout editor with live preview

- Done: editor in `HomeLayout.kt` (pick up / move / drop, pill for visibility, live miniature), edit bars on the home screen removed, home button opens Settings, Boomer intro text; task file, register B-160, CHANGELOG, translation queue (3 new keys).
- Checks run: `behaviour-check.sh` (0 missing), `ui-check.sh` (0 over baseline). Not run: Gradle, JUnit, device. No Kotlin compiler here, so syntax is unchecked.
- Open: device test (B-160), translations of the 3 keys, `DictJ` entry "Direkt auf der Startseite bearbeiten" is now unused. T-161 and T-162 are uncommitted (commit was denied by the permission check).

## UPDATE 2026-12-09 - T-161 settings overview grid

- Done: overview is a 5-column grid (one column per group) plus a footer row; `SettingsCard(compact)`; test `SettingsGroupsTest`; register entry B-159; CHANGELOG line.
- Checks run: `behaviour-check.sh` (359 markers, 0 missing), `ui-check.sh` (no new entries). Not run: Gradle build, JUnit, device.
- Open: device check of title truncation and height (see `docs/tasks/T-161-settings-overview-grid.md`). Layout plan L1 (group spacing), L2 (`dpx`/`spx` in rows) and L3 (tabs on General) from the critique are not done. Nothing committed.

## UPDATE 2026-12-09 - phone page fixes (branch claude/brave-albattani-fepkzo, on top of dev)

Done, not device tested, not built: access code dialog (B-156), Sports Hub quick button, bottom bar on the Stalker page, Back via the view tree with dispatcher fallback (B-157), search filters sort/rating/year/category (B-158). Open: genre, country and language filters on the phone (items do not carry them; needs RemoteHub item fields); colour key popup on tap already exists in dev (T-160c), ask the maintainer to retest. Next: PR into `dev` after the maintainer's device test.

## UPDATE 2026-12-08 (4) – issue #231, task T-154

Branch `claude/issue-231-archive-day-focus` (from `dev`), no PR. `PlayerArchive.kt` changed with the maintainer's approval. Cause read in the code (unverified on a Fire TV): Left/Right handlers always consumed the key; the Day column had no focus target while loading; the show list kept its scroll state across days. Fix: `moveFocus` (scroll to the row, retry, else let the normal focus search run), list states per day, loading text takes the focus. Files: `PlayerArchive.kt`, `ArchiveFocusLogic.kt`, `ArchiveFocusLogicTest.kt` (11 tests, not run), B-154, CHANGELOG, `docs/tasks/T-154-archive-day-column-focus.md`. Checks run: behaviour-check (315 markers, 0 missing), protected-check, english-check, ui-check (no new deviation). Not run: Gradle, tests, device. IDs: T-153/B-146 belong to PR #253; this branch takes T-154/B-154, next free T-155/B-148.
## HANDOFF 2026-12-08 (3) - T-151 mute score alerts per game and team (#130)

**State:** branch `claude/brave-gauss-k1f0kp` from `main` (70ff690). Implemented: `SportAlertMuteLogic.kt` (pure logic), mute maps and setters in `SportAlerts.kt`, pills on the game page in `SportMatch.kt`, muted list in `SportSettings.kt`. Test `SportAlertMuteLogicTest.kt`. Docs: B-144 in `docs/BEHAVIOUR-REGISTER.md`, `docs/tasks/T-151-...md`, CHANGELOG line under Unreleased.

**Checks:** `behaviour-check.sh`: 314 markers, 0 missing. `english-check.sh`: only UI and key strings flagged (German UI keys, existing convention). `protected-check.sh`: no protected identifier changed. NOT run: Kotlin compile, Gradle, unit test, device test (no Kotlin compiler or Android SDK here).

**Open:** translations of the 4 new texts are in `DictT151.kt` for all 15 languages; native speaker review open (queue D3). `DictT151Test` added. Maintainer: build, run `SportAlertMuteLogicTest`, device test steps in B-144. T-057 stays as it was. Next issue: #250 (Sonnet, medium) per the maintainer; not verified here.

---

## UPDATE 2026-12-08 (3) - T-160 phone remote (issue #245) implemented

Branch `claude/issue-245-phone-remote-tabs` (from `dev`). Plan approved by the maintainer, then implemented in one go: three tabs and new look of `/r` (B-150), D-pad and key route `key` (B-151), browsing with posters `browse`/`info` (B-152), colour keys on press and hold, empty at first, set on the phone (Setup > Color keys, with quick channel and category bindings) or in Settings > General > "Color keys" (B-153). Details, file list and checks: `docs/tasks/T-160-phone-remote-tabs-dpad-colour-keys.md`. Not compiled, JVM tests not run, not device tested; the page was rendered in Chromium with test data. Next free IDs: T-161 (T-159 is PR #256), B-154. Next: CI build and the device tests of B-150 to B-153; then a PR into `dev` when the maintainer asks.

## UPDATE 2026-12-08 (5) - issue #209 analysed (branch `claude/issue-209-black-screen-ion-oom`)

T-157 (`docs/tasks/T-157-issue-209-black-screen-after-background.md`): plan approved and implemented (decoder released after 8 s in the background, `BackgroundReleaseLogic.kt`, observer in `PlayerScreen.kt`, B-147, CHANGELOG). JVM tests 7/7; not built, not device tested. Reporter's answers still open. Next free task ID: T-158.

## UPDATE 2026-12-08 (3) – issue #250, task T-153

Branch `claude/issue-250-hidden-tv-show` (from `dev`), no PR. Cause found in the code (unverified on a device): in the database mode a series that is not in the in-memory window gets no episode list in the player, so a finished episode deletes the Continue watching entry instead of offering the next one. Fix: `MainActivity.kt` reads the series from `DbMatch.byId` when `SeriesLookupLogic.needsDatabaseLookup` says so. Files: `SeriesLookupLogic.kt`, `SeriesLookupLogicTest.kt` (7 tests, not run), `MainActivity.kt`, B-146, CHANGELOG, `docs/tasks/T-153-series-missing-after-episode.md`. Checks run: behaviour-check (315 markers, 0 missing), protected-check, english-check. Not run: Gradle, unit tests, device. Open: marking an episode watched by hand drops the entry without a next one (not changed). Next free: T-154, B-147. Next issue: #231 (Fire TV, Sonnet, medium).

## HANDOFF 2026-12-08 (2) - translation errors of the pre-release check

## UPDATE 2026-12-08 – open pull requests reviewed

PR #234 (T-143) closed without merge (the case no longer shows up since the database mode). PR #228 (HLS without IDR frames, by rotemlevi) was taken over on branch `claude/gifted-goldberg-sssjy5`: the commit is cherry-picked onto `dev`, task T-109 renumbered to **T-152** and behaviour entry B-046 to **B-145** (both IDs were taken on `dev`). Code unchanged. Not built, not device tested after the merge. PR #244 and #247 both claim T-151 (and #247 B-144): one must renumber. Next free: T-153, B-146.

Update 2026-12-07 (release 1.5.6 prepared on `claude/gracious-goldberg-l3yqsi`): #235 and #236 merged into `dev`; version 1.5.6 (code 22), CHANGELOG section, `docs/release-notes/v1.5.6.md`. Fixed DictAudio/DictNlAudio/DictPlAudio registration (Lang.kt), B-106 entry. Open by maintainer decision: about 609 translation gaps (English/German text in other languages) reported by pre-release-check; translation comes later. Not device tested. Next: PR into `dev`, then `dev` to `main` merge commit.

**State:** branch `feature/ui-redesign-r1-7`, commit `99bc987`, pushed. PR #235 into `dev` (https://github.com/Emrodev/IPVIO-Stream/pull/235). Not merged; `main` untouched. Working tree: app and docs committed; `.claude/settings.local.json`, `docs/1.html` to `4.html`, `.claude/skills/impeccable`, `.claude/agents`, `.impeccable/config.json` are NOT committed on purpose.

**Read first:** `CLAUDE.md` sections 3, 4, 5, 16, 17, 18; `docs/tasks/TRANSLATION-QUEUE.md` (614 flagged texts: 455 short, 159 long); `docs/ui-loop/DECISIONS.md`.

**Goal:** `PYTHONUTF8=1 python .claude/scripts/pre-release-check.py` section 2 shows no ERROR (it reported 614 ERROR and 262 WARN on 8 Dec 2026). Go block by block: about 60 texts per block, short labels first, screens in order (settings, home, detail, player-adjacent texts last).

**How the dictionaries work (verified):** `I18nCore.load(block)` registers main rows `de¦en¦tr¦bs¦hr¦sr¦es¦fr¦it` (9 columns). `I18nCore.loadColumn(lang, block)` registers rows `de¦translation` for nl, ar, pl, zh, pt, he. Template: `app/src/main/java/com/ipvio/stream/DictUi.kt` (`loadUiTexts()`, called from `Lang.kt`). New rows for existing German keys go in a new block registered the same way; check the column count per row after each block. Missing row = German or English is shown.

**Rules:**
- No German in code comments; English-only repo text.
- Edit file by file. No bulk `sed` over the source tree (denied by the permission check). Use the editor per file.
- Each block: run the checker, fix what it flags, re-run, then commit on this branch with an English message and the Co-Authored-By line. Push only as far as the maintainer asks.
- Keep `docs/BEHAVIOUR-REGISTER.md` and `CHANGELOG.md` in step if a visible text changes.
- Do not add or change player texts without the maintainer's approval (CLAUDE.md section 5 covers the player parts, not the labels).
- Translation quality: flag ar, he and zh rows for a native speaker in the commit message. The checker only checks presence.

**Known issues to decide with the maintainer:**
- `DictHe9.kt`: 10 texts are in no main block, so they are never shown. Decide whether they belong to a screen or can go.
- Release notes for 1.5.6 are missing (`docs/release-notes/v1.5.6.md`).
- The checker needs `PYTHONUTF8=1` and was patched for Windows (bash calls, `errors="replace"`) in this branch.

**Start:** run the checker, list the first 60 flagged short labels from `TRANSLATION-QUEUE.md` that belong to the settings screens, and translate that block.


## HANDOFF 2026-12-08 - UI loop, next session (20 open items)

**Read first:** `CLAUDE.md`, this section, `docs/ui-loop/QUEUE.md` (status per item), `docs/ui-loop/DECISIONS.md` (the decided options), `docs/ui-loop/REPORT.md` (what was done and why).

**Rules that the maintainer set (keep them):**
- Local only. No branch, no commit, no push until the maintainer has tested everything.
- Name every file before changing it. The maintainer confirms file by file. Do not run bulk edits (`sed -i` across the source tree was denied by the permission check; do not work around it).
- Player is protected: `Player*.kt`, `DualView.kt`, `MultiView.kt` (live core), `PlayerScreen.kt`. No changes there without a plan approval.
- Each change: one line in `docs/BEHAVIOUR-REGISTER.md` (new ID after B-108), one line under `Unreleased` in `CHANGELOG.md`, and a queue update.
- No German text in code comments or docs; use the English column of the dictionaries.
- Check after each change: `bash .claude/scripts/behaviour-check.sh` (last run: 256 markers, 0 missing), `ui-check.sh` (no new deviation), `protected-check.sh HEAD`.

**Done in the loop so far:** E2 (behaviour-check parser fixed), A1, A3, A4, A12, A13, B1-B6, B8-B10, B13/C30 (small text 15 sp outside the player, B-108), B7, C1, C4, C5, C6, C7, C10, C14, C19, C21, C26, C31, C33, C38, plus the process items. Earlier step 1 (pill buttons, danger outline on ConfirmPill, load-error icon) is in B-102.

**Open, 20 items. Target and first step for each:**

| ID | Item (decided option) | Target file (screen) | First step |
|---|---|---|---|
| A6 | Round header buttons: one glass group, no per-icon surface | `Header.kt` (HeaderBar, top right) | read HeaderBar icon buttons, group with DS.Overlay1 |
| A9 / C12 | Multi select: checkbox with tick, no eye icon | `ContentChoiceScreen.kt` (ChoiceRow with border/checked) | check current checked indicator |
| A11 / C11 | Locked content: dark overlay with "18+", no blur | `HomeScreen.kt`, `BrowseScreen.kt`, `LiveTab.kt` (adult filter via `ParentalLogic.isAdult`) | find where adult posters are drawn |
| C3 | Category list: plain list with counts | `CategoriesScreen.kt` | read list row layout |
| C8 | Picture size calibration: corner marks, not frame | `FitCalibration.kt` | read the frame drawing |
| C9 | Key hints: grey text with dividers | not found yet (not in Settings or Player) | search for key-hint footers in screens; ask the maintainer for the screen if still not found |
| C16 | Info notice: accent stripe, no surface | `SettingsHub.kt` (`Hint`, notice texts) | decide which notices use a box |
| C17 | Now playing: pulsing dot plus "Live" | `LiveTab.kt` / `HomeParts.kt` (ChannelNowCard) | check the current "LIVE" label |
| C18 | Phone pages follow the system theme (routes unchanged) | `PhoneImport.kt`, `RemoteLogic.kt` (generated HTML/CSS) | change CSS only, keep `/r` and `/b/CODE` routes |
| C22 | Phone pairing: QR left, steps right | `AddPlaylistScreen.kt` (`PhoneCardTv`) | check current arrangement |
| C23 | Rating: meta text with divider | `DetailScreen.kt` (rating line, `HeroMetaLine` / `ScoreRow`) | read the rating row |
| C24 | More content: arrow at row edge | `HomeParts.kt` (`CardRow`, scroll edge) | decide: arrow indicator at the row end |
| C25 | Search: keyboard left, results right | `SearchScreen.kt` | compare with current layout |
| C27 | Settings groups: heading plus one line of text | `SettingsHub.kt` (`SectionTitle`, group heads) | add explanation line under each group head |
| C28 | Settings overview: 6 dp tiles | `SettingsHub.kt` (overview tiles) | check tile radius (should be `DS.RadiusCard`) |
| C29 | Simple mode: big numbers from row position | `Boomer.kt` | confirm that list position is the number shown |
| C34 | Steps: step row with line | `Dropdown.kt` (`StepRow`, used by `ViewSettings.kt`) | change StepRow to numbers with line |
| C36 | Colour choice: small app preview | `SettingsHub.kt` (swatches), `Look.kt` | add a mini preview per swatch |

**Deferred (need the maintainer):** A7, B12, C2, C13, C15, C32, C35 (player or live core), C37 (player), D1 (`docs/DESIGN.md` is maintainer only), D4 (font file), D6 (contrast on mockup pages, not rendered), A5 (needs new brand asset), B11 (too vague).

**Next:** start with the screens in the order of the table, one file at a time, confirm each file with the maintainer before editing, then update register, CHANGELOG and queue.

**Session 2026-12-08 (UI loop, local only, nothing committed):**
- A6 done: `Header.kt`, bell and profile in one glass group (B-109, CHANGELOG line). Checks: behaviour-check 257 markers, 0 missing; ui-check no deviation; protected-check no change. Not compiled, not device tested.
- Closed without edit (maintainer confirmed): A9 / C12 (ContentChoiceScreen already has the tick checkbox, no eye), A11 / C11 (adult titles stay hidden, no locked poster), C3 (list with counts is already the default), C8 (FitCalibration already has corner marks).
- Maintainer asked to finish everything without questions. Done in the same session, B-110 to B-115 and CHANGELOG lines: C16, C17, C18, C22, C24, C36 (code changes). C23, C25, C28, C29, C34 were already in place: queue set to done, no edit.
- Still open: C9 (the only key-hint texts are in protected player files) and C27 (new German group copy and translations need a maintainer decision; CLAUDE.md section 5).
- Checks after the last code change: behaviour-check 265 markers, 0 missing; ui-check no deviation; protected-check no change. Not compiled, not device tested. Chosen option per item: DECISIONS.md option a.


## UPDATE 2026-12-07 (UI loop, local only) - partial run, nothing committed

- Current branch `claude/redesign`, 87 uncommitted changes (incl. Schritt 1 of the picks: pill buttons, danger outline on ConfirmPill, load-error icon, B-102, CHANGELOG line, T-145 status). Nothing committed.
- E2 done: `behaviour-check.sh` repaired (246 markers, 0 missing). Details in `docs/ui-loop/REPORT.md`.
- Maintainer decision: work only locally in this folder on `claude/redesign`; no branch, no commit, no push until everything is tested.
- Loop done in this run: E2, A1, A3, A12, B4, C26 plus checks B1, B3, B10, C10, D5, E8 (see `docs/ui-loop/REPORT.md`). About 60 queue items still `open`, 5 `deferred` (D1, D4, B12, C37 and one more).
- `run-loop.ps1` changed: no branch switch, no commit; log to `docs/ui-loop/RUN-LOG.md`.
- Next: continue the open groups in `docs/ui-loop/QUEUE.md`, then the maintainer tests on device (steps in REPORT.md).

## UPDATE 2026-12-07 (evening) – dev state, PR cleanup, T-140 split (branch `claude/t140-ui-add-playlist`)

**On `dev` (head `9e9376b`, pushed with the maintainer's OK, not compiled, CI result not checked by me):** T-108, T-109a to e, T-139 and the redesign (from `b5598b8`), the Impeccable skill, `PRODUCT.md`, `docs/UI-WORKFLOW.md`, the design review and critique files, and Hebrew as 15th language (PR 229, renumbered T-142 / B-101, with extra Hebrew columns `DictT109He`, `DictHe9`, machine-translated, not reviewed by a native speaker; tests not run). Not on `dev`: the MDBList key (`719be17`) and everything of T-140.

**Pull requests:** 207 and 214 closed. 228 (HLS non-IDR keyframes, player, fork `rotemlevi`) stays open on purpose: needs a player plan, its task ID must change (T-143 reserved). Nothing was written to the contributor.

**T-140 split (docs only):** `dev` merged into this branch. T-140 status corrected; new task files T-144 (Back cancels Xtream requests, protected), T-145 (`ListButton` F1 to F3), T-146 (Add playlist tablet and phone), T-147 Home, T-148 Detail, T-149 Live TV, T-150 Settings. T-141 (extra playlist memory check on the live heap, protected, needs approval). All planned, none implemented.

**Open decisions (maintainer):** the 7 points in `docs/DESIGN-REVIEW-2026-12-07.md` section 4; approval of the plan of T-145 first; device tests B-099, B-100; CI of `dev` (Hebrew tests, `DictT106Test`, `DictT109Test`); `pre-release-check.py` before any release.

**Checks run today:** `behaviour-check.sh` 239 markers 0 missing, `ui-check.sh` at baseline, `english-check.sh` clean. Not run: Gradle, JVM tests, device.

**Next:** maintainer reads T-145, approves or changes the plan; then implement T-145 with register entry and CHANGELOG line.

## UPDATE 2026-12-07 (UI tooling) – Impeccable setup checked, review and workflow written (branch `claude/t140-ui-add-playlist`)

Docs only, no app code changed. Not compiled, not device tested (no Gradle, SDK or device here). New: `docs/DESIGN-REVIEW-2026-12-07.md` (doctor findings, Android rule table, second opinion on the picks, corrections C1 to C9, open decisions) and `docs/UI-WORKFLOW.md` (command map, per-screen path, what Claude cannot check); short pointer added to the `ui-system` skill. Nothing repaired in the Impeccable setup.

Key findings: (1) Impeccable does not see `docs/DESIGN.md` (`designPath: null`, it looks in the repo root), so only PRODUCT.md is loaded today. (2) `ic_brand_mark.png` exists, the "dead path" is only a short path. (3) The design hook would not fire on `.kt` files (from the reference, untested). (4) `.impeccable/critique/` does not exist and is not git-ignored. (5) `normalize` does not exist; `ui-check.sh` plus `extract` replace it. (6) Picks total 77, not 76. (7) The accent-filled main button is a new 7 Dec rule, not a stored pick (the pick is glass at rest). (8) `DS.RadiusButton` has four uses in two files (`Ui.kt`, `AddPlaylistScreen.kt:594`). Checks run: `behaviour-check.sh` 236 markers, 0 missing; `ui-check.sh` at baseline (84 colours, 3 radii).

**Next:** the maintainer answers the 7 open decisions in `docs/DESIGN-REVIEW-2026-12-07.md` section 4 and releases the evaluation; then F1 to F3 as a small T-140 fix with its own plan, register entry and CHANGELOG line.

## UPDATE 2026-12-07 (later) – UI selection critique done (branch `claude/t140-ui-add-playlist`)

Whole saved UI selection (76 picks, logo ignored) criticised with impeccable: `docs/DESIGN-CRITIQUE-2026-12-07.md` (27/40, 13 findings F1 to F13) and `docs/DESIGN-PROPOSAL-2026-12-07.md` (keep / change / drop and text for `docs/DESIGN.md`; only the maintainer edits that file). Open questions settled: page title Outfit 44 bold, channel info keeps the dark gradient, font Outfit + Inter (no Manrope). Maintainer answers: main action in accent colour becomes a rule (one per screen); F1 to F3 (`ListButton`: white focus, `OnAccent`, `RadiusPanel` instead of `RadiusButton`) to be done as a small T-140 fix. **Not started: waits for the maintainer to release the evaluation.** No app code changed. `PRODUCT.md` written at the repo root with `impeccable init` (users, position, constraints confirmed by the maintainer). Next: release, then F1 to F3 with register entry and CHANGELOG line.

## HANDOFF 2026-12-07 – UI redesign T-140 (branch `claude/t140-ui-add-playlist`, same branch continues)

**Branch:** `claude/t140-ui-add-playlist` (HEAD `273273a`, pushed). Started from `claude/peaceful-wright-qdiuow` at `0ba2c28`. No pull request. Nothing in this branch was compiled or device tested (no Gradle here).

**Done in T-140** (task file `docs/tasks/T-140-size-classes-and-add-playlist-pilot.md`; register B-099, B-100; CHANGELOG lines under "Unreleased"):
1. Size classes (TV / tablet / phone), 48 dp touch minimum (`SizeClassLogic.kt`).
2. Add playlist on TV in two steps (phone first), manual step with password eye and Advanced/Simple, restore-only phone page `/restore`, list button look `ListButton` (main action in accent colour).
3. First-start update card unmounted (dead code stays: `UpdateCard.kt`, `UpdateCardLogic.kt`).
4. Loading screen: larger and brighter texts, wider bar, list buttons for the 15-minute hint, quotes and sayings removed (maintainer approved), one total count "N entries loaded" instead of three counts.
5. Back twice during a load now also cancels Xtream interface requests (own OkHttp dispatcher in `PlaylistStore`, `cancel()` calls `cancelAll()`). Probable cause of "Back does nothing", not confirmed on device.

**Next (maintainer wish):** have the whole saved UI selection criticised with impeccable (`/impeccable critique`), then re-evaluate: what is good, what is bad, what do we change. Plan for the new chat:
- Read the picks from the five selection artifacts (data, not text): round 1 `VNDo3zJssp8z288VjSms39` (doc `current`), round 2 `Rdb6zCi6q7xw5wvdZWzA6F` (`round2`), round 3 `QU4QZKEDvjeSkPJmhGzWTa` (`round3`), rounds 4 to 7 `AseAZcNmRGY3ADxobpEvDL` (`rounds4to6`), round 8 `MvK69gEF1NAhFQzGxntWfD` (`logoAndBase`, use "picks" only, "favs" are logo). Ignore everything about the logo. Round 1 has no loading-screen element; check the other rounds for it.
- Compare with `docs/DESIGN.md` (the stages A to C are already in the code) and with the new T-140 button look (list row "D").
- Open questions from the selection text: page title (stored "D facet", wanted only the font of D), channel info when zapping (stored "A glass card bottom", wanted today's dark gradient), font (stored Manrope + Inter, later "no new font"; the code has no Manrope).
- Output: a critique per element and screen, a keep / change / drop list, and a proposal for `docs/DESIGN.md` (only the maintainer edits that file). Snapshot goes to `.impeccable/critique/`.

**Open, maintainer side:** CI build; device tests on Fire TV, tablet and phone (B-099, B-100); check Back twice during a load (Xtream and M3U); translations of the new texts in 12 languages ("Manuell eingeben", "Erweitert", "Einfach", "Wartet auf das Handy …", "Einträge geladen" and two phone-address texts); DESIGN.md edit with the button proposal; decision on the dead `UpdateCard` code; a lighter default background is a separate decision.

**Open, code:** T-140 step 4 (tablet and phone layouts of Add playlist, 48 dp targets); critique leftovers F13 and reserved error space; Home screen next, then the rest, one task per screen. `FocusButton`, `PillButton`, `SmallPill` stay until the rollout.

**Checks that run here:** `.claude/scripts/behaviour-check.sh` (236 markers, 0 missing), `ui-check.sh` (84 raw colours, 3 radii, at baseline), `protected-check.sh <base-ref>`, `english-check.sh`.


Update 2026-12-07 (quick fixes before release, branch `claude/gracious-goldberg-l3yqsi`, started from `dev`): issue #222 Indian language tags (`LangTagLogic`, new `IndianLangTagTest`, CHANGELOG). Not built, test not run (no Gradle here). Skipped on purpose: #225 search button on Categories (needs wiring through `MainActivity` and the pill row focus).


## UPDATE 2026-12-06 (night) – T-109e and T-109d written

Xtream: question during the download (switch 1) and optional download of only the chosen categories (switch 2, off by default). B-098. Not compiled, not device tested. Test both ways with the 562 MB login and compare the log lines.

## UPDATE 2026-12-06 (end of day) – T-109 completed except T-109d; T-139 done

T-109: screen redesigned (all categories, folders, search, language tiles as shortcuts), "Choose content" per playlist, new-category count in that screen, migration of a hidden "?" (B-093, B-096, B-097). T-139: category page folder focus, heading, favorite categories (B-094, B-095). Nothing compiled or device tested. Next: CI build, the maintainer tests B-093 to B-097; then T-109d after his measurement of one Xtream category request.

## UPDATE 2026-12-06 (later) – T-109b/c first version written (branch `claude/bold-wozniak-dzicyo`)

Maintainer: ask **every time** a playlist is added, whatever its size. Done (not compiled, not device tested): switch "Choose content before loading" (default off), category scan, two-step screen, per-playlist storage, exclusion in parser, cache and database window, texts in 14 languages, tests, B-093, CHANGELOG. Details and open points: `docs/tasks/T-109-playlist-setup-choice.md` (Test results). Next: CI build, maintainer tests B-093 with the 562 MB list (note the log line "categories read for the content choice"), then "Choose content" in the playlist settings (plan point 5) and T-109d.

## HANDOFF 2026-12-06 – read this first (branch `integration/1.6`)

**Branch:** `integration/1.6` (remote head `7c101ef`). Stay here until everything is tested. Nothing goes to `dev` or `main` yet. Push only to this branch, as a fast-forward, and only after the maintainer says so.

**Maintainer decisions (5–6 Dec 2026):**
- Manrope: no. Outfit stays, no new font.
- Loading screen: the neon emblem turns slowly (12 s per turn, still with Motion off). The wordmark sits beside it. Counts of channels, movies and series show from the lists the app already holds.
- Player: focus white (not green), live red = `DS.Error`, round buttons and pills use the tokens. Guide block colours unchanged.
- T-109 (choose languages and categories before a load): c behind a switch, default off. d (Xtream only chosen categories) waits for the maintainer's measurement of one category request on his provider.
- Launcher icon (app icon): open. Options A (neon emblem with IPVIO below), B (old flat mark with IPVIO), C (no change). A preview of A was sent; no decision yet.

**Done on this branch (not device tested, not compiled here):**
- T-137 (`8547a53`): loading screen emblem turns, wordmark beside it, counts line; remote centred in the logo (`docs/brand/make_neon_logo.py`, new `ic_brand_wordmark.png`). Behaviour B-089.
- T-109a (`b06e283`, `7c101ef`): script-based language for categories without a code (B-090); `ContentChoiceLogic.kt` (folders, search key, selection, storage) with JVM tests. Behaviour B-092.
- T-138 (`6d39ff9`, `3a92ca3`, `bf0db94`): player colours that equal tokens, white focus, live red and pills on tokens (B-091). ui-check baseline lowered: 84 colours, 3 radii.
- Checks at the last commit: behaviour-check 214 markers, 0 missing; ui-check at baseline; protected-check clean (earlier run). Gradle and JVM tests never run here (no Android SDK).

**Build:** run `47574643663` on `7c101ef`: success. Artifacts `ipvio-stream-debug` (about 27 MB) and `ipvio-stream-fasttest` (about 14 MB). The artifact download is blocked from the assistant session (agent proxy), so the APK must be fetched by the maintainer (GitHub login, or `gh run download 47574643663 -n ipvio-stream-debug`).

**Open:**
1. Test release: a pre-release `test-latest` that gets its APK replaced on every build would give a fixed link. Not created. Needs the maintainer's OK (public). Steps given to the maintainer.
2. T-109a rest: check the grouping on the maintainer's real category names (562 MB list); one-time migration of a hidden "?" (decision 4). JVM tests not yet run.
3. T-109b: selection screens, texts in 14 languages (drafts, marked not reviewed by native speakers). Not started.
4. T-109c: load flow behind a switch, default off. The exclusion must run through about eight places in the load path (`Models.kt` parser, `PlaylistCacheIO.kt`, `CatalogModeLogic.kt`, five places in `PlaylistStore.kt`). Not started. Maintainer approved behind a switch.
5. T-109d: Xtream per category. Not started. Blocked on the request-time measurement (1,749 categories = 1,749 requests).
6. FRow (`SportUi.kt`, `FRow`): white focus needs dark text in each row; about 10 call sites in the Sport files. Not started.
7. Player: about 84 translucent colours and the guide block palette stay as they are (no token equals them). Needs a palette decision.
8. Launcher icon (`ic_logo_fg.png`, legacy icons): decision A/B/C open (see decisions).
9. DESIGN.md: section 4 still says "loading: spinner only", which the maintainer overruled for the loading screen. Only the maintainer edits DESIGN.md. The stale "Open" line in section 8 is still there.

**Next step:** after the maintainer tests the build on the device, decide the launcher icon (A/B/C), then T-109c behind the switch (one stage per step, a test step after each).

**Rules to keep:** German with the maintainer, English in the repository. Every UI change: `ui-check.sh`, `behaviour-check.sh`, a BEHAVIOUR-REGISTER entry, a CHANGELOG line, device test steps. Protected areas (player logic, IPTV core, PlaylistStore) only with an approved plan for each step.




## UPDATE 2026-12-05 – integration branch `integration/1.6` (the next big update; work here from now on)

**Maintainer order (2026-12-05):** collect everything for the next big update on one branch and keep working there until it is
released; `dev` stays untouched until then. At the end: pull request `integration/1.6` → `dev` (merge commit), then the release
merge `dev` → `main` (CLAUDE.md section 16, `/pre-release-check`, release notes per section 18).

**Contents:** `feature/T-108-playlist-database` (database mode, T-132 guide, T-133–T-135 load speed, and `ui/redesign` = T-112
to T-131), `feature/T-109-playlist-setup-choice` (**plan only, no code yet**: choose languages and categories before a playlist
is loaded; plan approved 2026-12-02), and `dev` (1.5.5 plus the neon logo inside the app from `ui/logo-only`).

**Priority:** T-108 wins over everything else; nothing of T-108 may be overwritten. Checked after each merge: every line
T-108 (with the redesign) added is unchanged, its images are unchanged.

**ID clash fixed:** the neon logo task of `dev` was T-132 / B-046 (both already used on the T-108 branch); on this branch it is
**T-136** (`docs/tasks/T-136-neon-logo-in-app.md`) and **B-088**. Next free task ID: **T-137**, next behaviour entry **B-089**.

**Not on this branch, on purpose:** `claude/happy-galileo-45cmou` (an older "T-109" = memory guard on the live heap for the
memory mode; T-108 F24 already does this for the database mode). Ask the maintainer before taking it.

**Next:** CI build of this branch; maintainer tests the design and the database mode; then implement T-109 (T-109a first)
on this branch, one sub-task per step, plan file `docs/tasks/T-109-playlist-setup-choice.md`.

## UPDATE 2026-12-05 – load speed branch and `ui/redesign` merged into `feature/T-108-playlist-database`

Maintainer order (2026-12-05): merge the load speed work and the UI redesign into the T-108 branch, so one test build shows
both. `claude/t108-database-performance-input-jsicf2` went in as a fast-forward (T-134, T-135); `ui/redesign` (T-112 to T-131,
stages A to C) with a merge commit. Conflicts: `ListImportApply.kt` (redesign's `AppToast` kept, T-108's `syncRefs` call kept),
`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md`, this file (both sides kept; behaviour entries B-046–B-063 and B-070–B-087 do not
collide), and the app icons, TV banner and in-app mark: **the neon remote logo of the T-108 branch (1.5.5, also on `dev`) was
kept**, the flat mark of T-129 was not taken over; only the themed one-colour icon (Android 13+, `ic_launcher_monochrome`)
comes from the redesign. Checks: behaviour check 203 markers 0 missing, ui-check 0 over baseline, protected check clean, no
function removed on either side. Not built here (CI builds the branch), not device tested. Still to merge before the pull
request into `dev`: `dev` itself (neon logo inside the app, `ui/logo-only`, also numbered T-132: ID clash with the T-132 of this
branch). Next: maintainer tests the CI build (Design look on all screens, then T-135 test step 3).
**Rule (maintainer, 2026-12-05): T-108 has priority over the redesign.** In every conflict the T-108 side wins; nothing of T-108
may be overwritten. Checked after the merge: every line added or removed by T-108 since the common base (120 files) is
unchanged in the merged state, the T-108 images are byte-identical, and in the files both sides changed the redesign touched
only colours and layout (no playlist, database or loading code). Two compile errors that `ui/redesign` brought with it were
fixed in af028ef (`AddPlaylistScreen.kt`, `SportLeague.kt`; redesign code only).

## HANDOFF 2026-12-05 – load speed of very large playlists (read this first in the new "load speed" chat)

**Scope of the new chat: only the time to load (read) a very large playlist.** Nothing else.

**Branch:** `claude/t108-database-performance-input-jsicf2` (from `feature/T-108-playlist-database`, PR #215 into `dev`, draft;
this branch is NOT merged into the T-108 branch yet). Task file: `docs/tasks/T-134-fast-test-build-and-diagnostics-phone-page.md`
(all measurements and decisions). Background: `docs/tasks/T-108-playlist-database.md` (database mode, ADR 0007).

**Goal (maintainer):** first load of a list with up to 500,000 titles in **at most 5 minutes** on a Fire TV Stick 4K.

**Test list and device:** Xtream `get.php` list, 563 MB, 297,656 titles, 1,428,867 episodes (1,830,345 entries); Fire TV Stick
4K, heap 384 MB, memory budget 236 MB, 1,669 MB RAM. The list goes into the database mode (too big for memory).

**How to measure:** CI builds `ipvio-stream-fasttest` (build type `fasttest`: R8, not debuggable, debug key, app ID
`com.ipvio.stream.test`; `BuildConfig.DEBUG` false, so it behaves like the user app). Start the build with
`gh api -X POST repos/emrodev/ipvio-stream/actions/workflows/build.yml/dispatches -f ref=<branch>`. The maintainer downloads the
artifact on the PC (Drive upload from a cloud session is limited to 10 MB; the APK is 23 MB), adds the list, and sends the
Settings > Diagnostics report (the "Speed", "Database" and "Database mode" lines).

**Measurements (fast build, from the start of the download):**

| Step | d025bce | 66fb470 |
|---|---|---|
| Download | 82 s | 65 s |
| Xtream category names (network, before the parse) | 39 s | 39 s |
| Counting pass ("list checked") | 122 s | skipped |
| List read and parsed (without insert) | 249 s | 248 s |
| Insert | 50 s | 49 s |
| Ranks: sort passes / update / orders | 53 / 6.4 / 0.8 s | 89 / 6.2 / 0.9 s (64 MB cursor window, reverted) |
| Indexes | 12.5 s | 12.5 s |
| Stored list written | 18 s | 17.5 s |
| App start to first titles | 693 s | 579 s |

The debug test build was only about 10 % slower than the fast build (parse 387 s, insert 91 s): the build type is not the cause.

**Done:** counting pass skipped when the downloaded file is over 1.5 × the budget and nobody asked for the language question
(`CatalogModeLogic.skipCheck`, −2 min). **Tried and reverted:** a 64 MB cursor window for the large reads (sort passes got
slower). **Built, not measured yet:** commit 7529b0b (CI run 47508785646) with the log line "Database sort passes: title first
row …, title all …, memory sorts …, merge first row …, merge all …" (`CatalogLogic.sortPassLine`, `CatalogWriter.writeRanks`).

**Facts from the code and host measurements:**
- SQLite itself is fast: the whole write (insert, both sorted passes, rank update, indexes) of 297,000 rows takes about 2.5 s on
  a PC (Python sqlite3); `cache_size` and `temp_store` made no difference there. On the stick the same steps take 120–160 s,
  so the time is outside SQLite or specific to the device (**unknown** which).
- The parse on the PC (JIT): 200,000 entries in 0.27 s; the stick needs 248 s for 1.83 M entries (about 100 × slower).
- Reading runs on its own thread (`LinePump`), the gzip copy of the list (`TeeReader`, `FastGzip`) on that reader thread;
  parsing and the database insert run on one thread (`M3uParser.parseStream` → `CatalogWriter.sink`).
- `CatalogLogic.ranksDesc` sorts boxed `ArrayList<Int>` with a comparator (two sorts of about 240,000 rows).
- Only 2 forced memory collections during the parse (`heapGate`), so garbage collection by the app is not the main cost.

**Decided by the maintainer:** no parallel parsing (2026-12-05). The language question before loading is T-109 (separate).

**Measurement of 7529b0b (2026-12-05 11:43):** download 68 s, check skipped, parse 252 s, insert 52 s, ranks 61 s, indexes 12 s,
stored list 19 s, app start to first titles **558 s**. Sort passes 53.6 s split: title first row 2.3 s, title all 20.9 s,
memory sorts 0.4 s, merge first row 2.1 s, merge all 32.3 s. One whole sorted run takes about 2 s; about 49 s are spent after
the first cursor window, which fits Android re-running the query for every further 2 MB window. Why the 64 MB window was
slower is **unknown**, so do not use a larger window again.

**T-135 (2026-12-05, this branch, not device tested):** task file `docs/tasks/T-135-load-speed-regex-sort-passes-profile.md`.
Finding: the counting pass of d025bce (122 s, almost empty heap) shows that the parse is slow per entry, not because of memory;
every episode line ran 2 to 6 regular expressions, and on Android each one is a native ICU call. Done: hand-written forms of
those patterns for plain ASCII (`ParseFastLogic`, UNSURE → the regular expression as before; byte-identical parse of a
200,000-entry test list against 84eba72), sort passes sorted once into `temp.rank_pass` and read in 10,000-row blocks, ASCII
fast path of `SearchIndex.norm`, category scan reads each category once, and a **load profile in the test builds** (stack
samples every 50 ms of the loading and the reader thread, CPU, GC count and time, heap; lines "Load stats …" and "Profile …").
Expected, not measured: sort passes 53 s → about 6 s; parse and insert lower by an unknown amount.

**Measurement of ad6a0ce (2026-12-05 12:30, CI run 47513386869):** download start to first titles **about 308 s** (was about
503 s): download 66.7 s, category scan 28.8 s, parse step 161.4 s (parse 116.2 s + insert 45.2 s; was 252 + 52 s), ranks
16.9 s (sort passes 9.6 s, was 53.6 s), indexes 12.7 s, stored list 20.2 s. "App start to first titles" 382 s includes about
72 s of the maintainer entering the playlist: that was the "about 55 s not covered" of the earlier runs. Profile: the parse is
still bound by the loading thread's processor time (insert 30 % of the samples, regular expressions about 10 %, string copies
and 4.6 GB allocated); app line numbers are renumbered by R8 and cannot be read without the mapping file. Details and the
estimate for 500,000 titles (about 8.5 min today): T-135 task file, section "Measurement".

**Decision (maintainer, 2026-12-05, after the ad6a0ce measurement): the load speed is good enough** (about 5 to 7 minutes for
hundreds of thousands of titles is fine; bigger lists may take longer). No further speed work for now. Still open: test step 3
of T-135 (series episodes, Movies A–Z, "Newly added" unchanged) and merging this branch into `feature/T-108-playlist-database`
(only with the maintainer).

**Parked proposals (not approved, not started; T-136 not created):**
1. T-136: scan the categories while the list downloads (a list without a known size is read a second time today, 28.8 s);
   `scanOf` then finds the result. About −29 s, same results. Brings this list to about 279 s.
2. Write the stored list in the background after the first titles are shown (about −20 s for the user, format unchanged).
3. Parse during the download (up to −67 s). Core change: plan first, approval.
4. Per-entry cost of the parse (`stripDashTag` and `clean` regular expressions, string copies, insert 45 s). For readable line
   numbers CI should keep the R8 mapping file of the fast build (change of `build.yml`, approval).
Estimate: 1–3 give about 200 s for this list and about 5.5 min for 500,000 titles; the full goal also needs step 4.

**Rules:** CLAUDE.md; English in the repository; every change with a JVM test where possible; record every device measurement
in the T-134 task file; do not merge into `feature/T-108-playlist-database` or `dev` without the maintainer.
Next free task ID: **T-136**.

## UPDATE 2026-12-05 – T-134: fast test build, load timing lines, Diagnostics phone page
Branch `claude/t108-database-performance-input-jsicf2` (from `feature/T-108-playlist-database`, not merged into it yet).
Build type `fasttest` (optimized, debug key, `.test` app ID) and its CI artifact `ipvio-stream-fasttest`; timing lines
"list downloaded" and "list checked"; Diagnostics "Open on phone" opens the report page (`/crash`, was `/transfer` = 404).
Analysis of a user's architecture proposal and a writer pragma measurement: T-108 task file. Next: the maintainer measures
the first load with the fast build on the Fire TV; then decide on parse during download, the check pass and T-109
(target: at most 5 min). Open question: "settings wrap" (maintainer saw it implemented somewhere; not found by name).
Next free task ID: **T-136**.

## HANDOFF 2026-12-05 – T-108: where it stands (read this first in a new T-108 chat)

**Branch:** `feature/T-108-playlist-database` (head b066346 + this handoff). **Pull request:**
[#215](https://github.com/Emrodev/IPVIO-Stream/pull/215) into `dev`, **draft**. **No release** (maintainer order 2026-12-04:
do not release, the fix goes to the affected users first). `dev` already holds 1.5.5 (version bump and notes merged in #213),
but `main` is not merged: the last GitHub release is still v1.5.4.

### Done on 2026-12-04 (this chat)
1. **T-132** (`docs/tasks/T-132-guide-after-reload-read-again.md`): after a database-mode reload the TV guide stayed at 67 of
   2,920 channels. Option A (stored guide read again for about 15 min, `EpgCacheLogic.retryDelayMs`, only for reads that
   stopped for memory) did not help: with 163,796 titles in memory the heap stayed above 70 %. Option B (ordered by the maintainer):
   below 400 MB of heap the database-mode window gets half the budget (`CatalogModeLogic.windowBudget`, `GUIDE_ROOM_SHARE`),
   so the guide fits. `budget()` itself is unchanged. Test build: phase 2 now needs a guide that is not cut.
   **Automatic device test on 13945ae: PASS 21/21 and 5/5** (guide 2,920/2,920 after reload, cancel and restart; window
   110,728 titles, 41.3 MB of 82.6 MB). Row F59 in the T-108 task file.
2. **Merge of `dev` (1.5.5) into the branch** (32292ad): only conflict `CHANGELOG.md`; T-108 entries stay under "Unreleased",
   above the 1.5.5 section.
3. **Draft pull request #215** into `dev` (template filled: what and why, tests, manual steps, known open points).
4. **Test build for the users:** the maintainer sent the debug APK of CI run 47342750451 (commit 32292ad, artifact
   `ipvio-stream-debug`, package `com.ipvio.stream.test`, installed next to the normal app, playlist must be added again) to
   the users whose large playlist did not load. Artifacts need a GitHub login, so the maintainer forwards the file himself.
   Prepared but **not created**: a GitHub pre-release `test-t108-2026-12-04` with the notes in
   `docs/release-notes/test-t108-2026-12-04.md` (cloud sessions may not create releases; the app ignores pre-releases in its
   update check, `AppUpdate.kt`; use `--prerelease --latest=false`).
5. **T-133** noted (`docs/tasks/T-133-fast-signed-test-build.md`): the test build is slower than a release (no R8, debuggable,
   database probes on every load, database mode forced). **When the users give the green light, build the fast version:**
   a signed release build of this branch as a pre-release (replaces the normal app, keeps the data). Open decision:
   a manually started workflow (needs approval, CI and signing) or Android Studio with a local key.

### Measured on the maintainer's Fire TV Stick 4K (test build, 2026-12-05, heap 384 MB)
Same 563 MB Xtream list (297,645 titles, 1,428,867 episodes): download about 1.5 to 2 min; list read and parsed 386,635 ms
(6.4 min; emulator 3 min); database written 170,186 ms (insert 90,900 ms, ranks 65,623 ms, indexes 12,514 ms); stored list
written 31,349 ms; **app start to first titles 754,612 ms (12.6 min)**. Window 220,622 titles (123.9 MB of 247.8 MB budget),
77,023 only in the database; guide loaded. Works, but too slow. Not measured: the same with a release build (T-133).

### Open, in order
1. **Automatic test of the merged state 32292ad:** report "NO REPORT" (phase 1 stuck at "1/6 adding the playlist" for
   5,400 s, then `adb: device 'emulator-5554' not found`). Most likely the emulator went away; **unverified**, run it again
   (one emulator only, or `ANDROID_SERIAL=emulator-5554`). A second running emulator breaks adb and gives an empty report
   (seen on 9b17a4e); the result files can then be read with
   `adb -s emulator-5554 exec-out run-as com.ipvio.stream.test cat files/autotest-1.txt` (and `autotest-2.txt`).
2. **Users' feedback** on the test build, then T-133 (fast signed build) and a measurement of the load time on the Fire TV.
3. **Load time** (12.6 min first load on the Fire TV): wait for the release-build numbers; then T-109 (choose languages
   before the load: shown languages 518.8 MB, English 50.4 MB, German 30.1 MB) and maybe a faster database write
   (ranks, insert) as its own task.
4. **Manual device steps** the automatic test does not cover (PR #215 lists them): Home rows with the smaller window, Browse,
   categories, search, playback, guide, phone remote, language change.
5. **Known T-108 rest points** (maintainer decision, not blocking): parental / ignored-category filters in Browse apply after
   the duplicate merge in the database mode (fix needs new database columns); missing search keys file gives an empty
   movie/series search until the next load; release-build speed not measured; the G5 clean-up stays off.
6. Then: PR #215 ready for review and merge into `dev` (maintainer), then T-109 (plan approved, branch
   `feature/T-109-playlist-setup-choice`, still on the old T-108 state 4a1b0d4: update it from this branch first).
7. A user sent a link to a Claude artifact with ideas for the database (`claude.ai/artifact/NzhmFpyF6wo1mHPE3fNoMh`); a cloud
   session cannot open it (not shared). The maintainer can paste its content into a chat if it should be checked.

### Checks that ran in this chat
JVM: `EpgCacheLogicTest` 14/14, `CatalogModeLogicTest` 14/14 (kotlinc 2.0.21 with the pure files, not Gradle). Syntax checks
of `Epg.kt`, `PlaylistStore.kt`, `AutoTest.kt`. Behaviour check 162 markers, 0 missing; English and protected checks clean.
CI on 32292ad green ("Build APK" and "PR checks"). Automatic device test PASS on 13945ae.

Next free task ID: **T-134** (T-111 to T-131 are used on the `ui/*` branches).


## TODO 2026-12-04 – T-133: build the FAST version once the users give the green light

The maintainer sent the slow **test build** of T-108 (debug APK, CI run 47342750451, `com.ipvio.stream.test`) to the users
whose large playlist did not load. **When they report that it works, build the fast version for them:** a signed release
build of `feature/T-108-playlist-database` as a GitHub pre-release (replaces the normal app, keeps the data, no update for
others). Details and the open decision (workflow or Android Studio): `docs/tasks/T-133-fast-signed-test-build.md`.
Pull request #215 (T-108 into `dev`) stays a draft; **no release** until the maintainer says so. Next free task ID: **T-134**.


## UPDATE 2026-12-04 – T-132 done: automatic device test on 13945ae PASS (phase 1 21/21, phase 2 5/5)

Guide after reload, after cancel and after restart: 2,920 of 2,920 channels; window 110,728 titles (41.3 MB of 82.6 MB budget).
T-108 now passes the whole automatic test. Open: the manual device steps the automatic test does not cover (screens and focus,
playback, search on screen, language change, phone remote, Home rows with the smaller window, a real Fire TV), then the
maintainer decides on the pull request of T-108 into `dev`; T-109 waits for that. Known T-108 rest points (parental filter
order in Browse, missing search keys file, release-build speed) are listed below.


Option B: below 400 MB of heap the database-mode window gets half the budget (`CatalogModeLogic.windowBudget`), so the guide fits
beside it; phase 2 of the automatic test now needs a guide that is not cut. Next: PC watcher tests the new commit (one emulator
only, or `ANDROID_SERIAL=emulator-5554`); all 21 + 5 checks must pass.


Automatic device test (T-110) phase 1 failed in 2 of 21 checks: after a reload and after a cancelled reload the guide stayed
at 67 of 2,920 channels. Cause from the code: the stored guide copy is read under the 70 % heap check, stops early, and is read
again only 3 times in 90 s while `topUpLater` fills the memory (F42). The stored file stays complete (the restart reads it
in full). Plan: `docs/tasks/T-132-guide-after-reload-read-again.md` (longer retry schedule in `EpgCacheLogic`, retry loop in
`Epg.kt` only for reads that stopped for memory). Plan committed on `claude/charming-turing-9fg6nb` (from
`feature/T-108-playlist-database` 20cb773); the implementation goes onto `feature/T-108-playlist-database`. Implemented on `feature/T-108-playlist-database` (maintainer order): `EpgCacheLogic.kt`, `Epg.kt`, `EpgCacheLogicTest` 14/14,
behaviour check 161 markers 0 missing, T-108 row F59. Next: the PC watcher runs the automatic test; check the report in
`device-reports` (both guide checks of phase 1 must pass). If the guide still stays short ("still read only in part after N
tries" in Diagnostics): option B in the T-132 file (needs approval). Still wanted: the
`Guide:` / `Database mode:` lines of the phase-1 reload from `autotest-console.txt`. Next free task ID: **T-133** (T-111 to
T-131 are used on the `ui/*` branches).


## HANDOFF 2026-12-04 – T-108 database mode: make it good enough (new session, read this first)

**Who:** a new session (maintainer's colleague, Opus, max effort) takes over T-108 from the cloud session of 2026-12-03. The old
session no longer polls or pushes (its check-ins are paused). **Branch:** `feature/T-108-playlist-database` (head bf86cb7 + this
handoff). **No pull request, no merge, nothing on `dev` or `main`** (maintainer order). T-109 (planned, approved, branch
`feature/T-109-playlist-setup-choice`) waits until T-108 passes the device test. Next free task ID: **T-111**.

### Result of the new session (2026-12-04)
- **Review** of the whole branch against `main` (code review at the highest level, then an own review of memory, cancel and
  error paths, threads and recovery). Fixed, each with a JVM test where the logic allows it: **F44–F58** (rows in the T-108
  task file; tests `CatalogReviewFixesTest`, `ParseSpeedLogicTest`, `SearchKeysLogicTest`).
- **Handoff item 2 (window after a reload):** F53 (fewer leftovers while the window is read; a background read of the whole
  window 30 s after a reload that had to use the quarter budget), F55 (that read gives way to every load), F57 (the test
  build's read test no longer reads all live channels next to the window read). Not device tested.
- **F40–F43 checked in the code:** F40 fine (loads take the lock with `tryLock`, so the restore's `job = null` only touches its
  own load); F41, F42, F43 as described. F45 narrowed to playlists already in the database mode.
- **Speed (host measurements, not on a device):** F56 search typo pass in one scan (searches without a hit 6–9 times faster,
  same hits); F58 parse (season/episode pattern 41 % of the profiled parse; JIT 380 → 270 ms, interpreted 27.4 → 21.9 s for
  200,000 entries); F57 the "first page after a reload" number was the test build's read test competing with the reload. The
  rank step of the database write is unchanged (sorts inside SQLite; moving them into the app costs heap while writing).
- **Not fixed (open questions for the maintainer, in the report):** Browse in the database mode applies the parental /
  ignored-category / broken-link filters after the duplicate merge (the old path filters first; differs only when the chosen
  language version of a title is filtered while another would pass; a fix needs new database columns = storage format); a
  missing search keys file gives an empty movie/series search until the next load; release-build measurement needs signing;
  the G5 clean-up stays off; F7 (several shown playlists never use the database mode) kept.
- Local JVM run (Kotlin 2.0.21 from the Gradle cache, pure files only): 961 tests OK. Android files are compiled by CI only:
  runs 47296638816 (1c4d718), 47299888599 (249a514), 47301438030 (f58ea15) green; **final run 47301977381 on f52fdf2 green,
  test APK = its artifact `ipvio-stream-debug`** (later commits: documentation only).
- **Next:** the maintainer installs the test APK of the final CI run (artifact `ipvio-stream-debug`) and runs the device steps
  of B-062 and the automatic test (`tools/device-test/t108-autotest.sh`).

### What T-108 is
Database mode for very large playlists: the playlist is written into a SQLite database (`CatalogWriter`, `Catalog`,
`CatalogDb`, `CatalogLogic`, `CatalogModeLogic`); memory keeps only a window (live channels, the user's titles, newest
movies/series, `CatalogModeLogic.Window`); Movies, Series, categories and search read the database. Test build forces the mode
(`CatalogSwitch`). History of every fix: `docs/tasks/T-108-playlist-database.md` (rows F1–F43, E1–E32, R0–R9).

### Test device and data
Android 7.1.1 TV emulator "TV-schwach" (x86, 1 core, app heap 268 MB) on the maintainer's Windows PC. Xtream get.php list of
562 MB: 1,827,668 entries → 56,607 live, 187,042 movies, 53,635 series, 1,426,691 episodes. Address only on the PC
(`~/.ipvio-autotest-url`), never in the repository, a report or a chat.

### How device tests run now (no manual steps)
- PC: `tools/device-test/t108-watch.sh` (Git Bash, emulator running, `ANDROID_SERIAL=emulator-5554`) polls the feature
  branch every 5 min; for every new commit that touches `app/`, `tools/` or Gradle files it builds the debug APK, runs
  `tools/device-test/t108-autotest.sh` (phase 1: add, guide, favorite from the database, old series episodes, reload, cancelled
  reload; phase 2: restart) and pushes the report to branch **`device-reports`** (`latest.txt`, `reports/<date>-<sha>.txt`).
  Documentation-only commits are not tested.
- **Maintainer decision 2026-12-04:** the new session does not wait for device tests. It reviews and fixes the whole branch
  against the plan in `docs/tasks/T-108-playlist-database.md`, proves each fix with JVM tests and a green CI run, and hands
  over one test APK at the end; the maintainer tests then. Reports that appear on `device-reports` meanwhile
  (`git show origin/device-reports:latest.txt`) are extra input, never a reason to wait. Checks and their meaning:
  `AutoTestLogic.kt`, `AutoTest.kt` (test build only).
- State 2026-12-04 08:30: the watcher runs; the emulator kept falling "offline" (two emulators were running); first build failed
  for JAVA_HOME (fixed in bf86cb7). **No report of F40–F43 yet.**

### Last device result (run 2026-12-03 15:51, before F40–F43)
Phase 2 PASS (restart: no download, list in 4.9 s, favorite kept, guide complete). Phase 1 FAIL 3 of 21: cancelled reload left
only live channels (F40), window after reload only a quarter budget (F41), guide back with 2,036 of 2,996 channels (F42); the
first reload attempt ran out of memory with the guide in memory (F43). All four fixed in f5b0911, **not device tested**.

### Open, in order (the maintainer: "the database function is not good enough yet")
1. Get the automatic test to PASS twice in a row (both phases) with F40–F43; fix what it finds.
2. Window after a reload: must keep about the same titles as the first load (109–110k), not 83k (F38/F41). If F41 is not enough,
   find what else holds memory after a reload (old list in Compose state records, Catalog caches, writer leftovers).
3. Speed on the emulator (debug build): parse 160–180 s, database write 55–65 s (rank sort passes 21–27 s), first page after a
   reload 434–506 ms (cold), search without a hit 330–550 ms (target 300 ms), category counts of movies 7–30 s, first open of the
   Live TV tab after a pause 4.5–5.5 s. Parse during the download: not started.
4. Start crash `IllegalStateException: Reading a state that was created after the snapshot was taken` in
   `PlaylistStore.getActive` (Compose snapshot, preread thread): known before T-108, own task suggested (T-111), not in T-108.
5. One release-build measurement (debug is 30–80× slower in Kotlin/JNI code): needs the maintainer's signing; ask first.
6. Known limits kept: several shown playlists / sublists never use the database mode (F7); G5 clean-up off.

### Rules that matter here
CLAUDE.md sections 5/6: storage formats, SharedPreferences keys, manifest, dependencies, player core need the maintainer's
approval; EPG memory checks were delegated ("you decide", F39). Every fix: test in `app/src/test`, `bash
.claude/scripts/behaviour-check.sh`, `bash .claude/scripts/english-check.sh`, new F-row in the T-108 task file, CHANGELOG,
this file. Commit messages and docs in English; talk to the maintainer in German.

## HANDOFF 2026-12-03, T-110 (automatic device test)

**Loop setup since 2026-12-03 evening:** the PC runs `tools/device-test/t108-watch.sh` (tests every new code commit, report to branch `device-reports`, `latest.txt`); the cloud session wakes up about every 30 min, reads it, fixes, pushes. Stop when two reports in a row are PASS in both phases.

Cloud session, 2026-12-03 evening: maintainer's automatic run 15:51–16:10 (local build): phase 2 PASS (no download at the start, favorite kept, guide 2,996 channels); phase 1 FAIL 3 of 21: cancelled reload left only the live channels (**F40** fixed), reload window quarter budget again (**F41**: live channels no longer held twice), guide back with 2,036 of 2,996 channels (**F42**: stored copy read again; test now needs 90 %), first reload attempt out of memory with the guide in memory (**F43**: guide freed at reload start on heaps below 400 MB). Open, not touched: start crash `PlaylistStore.getActive` (Compose snapshot, known before T-110, own task). **Next:** loop again with the new head.

Loop Runde 1, 14:55: FAIL (phase 1 silent until the 5400 s limit, phase 2 FAIL with no list). Changed: script fixes (uninstall once on a signature mismatch; address file through a pipe with a byte-count check). Open: phase 1 cause (unverified); app crash `PlaylistStore.getActive` "Reading a state that was created after the snapshot was taken" (13:14, app code, not fixed). Loop stopped, waiting for the maintainer. Details: `docs/tasks/T-110-device-autotest.md`.

Maintainer was tired of manual test rounds: **T-110** (decision "one command on the PC"): `tools/device-test/t108-autotest.sh` + `AutoTest.kt` (test build only) + `AutoTestLogic.kt` (`AutoTestLogicTest`). Same branch `feature/T-108-playlist-database`, no PR. Task file `docs/tasks/T-110-device-autotest.md`. **Next step:** maintainer puts the address into `~/.ipvio-autotest-url`, runs the script (it takes the newest green CI run), sends `autotest-report-<date>.txt`. Next free task ID: **T-111**.

## HANDOFF 2026-12-03, later (T-108 F37 after the F36 device test)

Branch **`feature/T-108-playlist-database`**, no pull request, no merge. Maintainer log of run 47084358817 (F36): the first load
worked (download ~1.5 min, parse 182 s, database write 64 s, 110,727 titles in memory). The reload printed the F36 line, but its
first attempt stopped ("window at its minimum", 206 of 268 MB with 0 titles in memory); the retry with the shown languages worked
(parse 160 s, write 52 s, window of 83,487 titles read from the database in 18.6 s), so the reload took 7 min instead of about 4.
Difference to the first load: the TV guide (3,062 channels) was in memory during the reload. **F37**: the database-mode guard's
last step also frees the TV guide (`Xmltv.release`, stored copy stays; restarted after the load or a failed load), and the load line
after a window read from the database shows that window's real numbers. JVM test `CatalogModeLogicTest` green locally (11 tests);
behaviour check 152 markers, 0 missing (new B-062); Android files not compiled here: CI run needed. **Next step:** maintainer
installs the new CI run's test APK (data cleared), adds the playlist, waits for the guide, reloads, sends the log. Expected: no
"window at its minimum, load stopped", maybe "TV guide freed from memory while reading (N channels, N shows)", guide back on Live
TV after the reload. Then the remaining device tests (below), then T-109a.

**Update (run 47093151960, F37 installed):** the reload finished in one attempt (no "load stopped", guide not freed). The window after the reload got only a quarter budget (83,487 titles): **F38** frees caches and guide and reads the whole window again before the quarter. **F39** (maintainer: "you decide"): the guide's memory check (70 %) decides after a real collection (`GcGate`); before, garbage cut the guide ("truncated, memory tight", 3,048 of 3,062 channels). Block C of run 960 worked: Browse 5–34 ms, playback, Continue watching saved; search 118/852/522 ms (target 300 ms still open); first open of Tab 3 after a while 4.5–5.5 s (open). One playback error ERROR_CODE_IO_NETWORK_CONNECTION_FAILED (11:39, one channel; other channels play: provider side).

## HANDOFF 2026-12-03 (T-108 device-test fixes, review, speed; T-109 plan)

Branches: **`feature/T-108-playlist-database`** (head 4636616 + this handoff) and **`feature/T-109-playlist-setup-choice`**
(plan only, approved). **No pull request, no merge** (maintainer order). Nothing on `dev` or `main`.

**Maintainer test device:** Android 7.1.1 TV emulator ("TV-schwach-512MB", x86, 1 core, heap 268 MB), test APK (debug build),
Xtream get.php list of 562 MB: 1,827,668 entries → 56,607 live, 187,042 movies, 53,635 series, 1,426,691 episodes, 1,762
categories, 34 languages ("?" = 190 MB). The maintainer clears the test app's data before each run
(`adb shell pm clear com.ipvio.stream.test`; Android otherwise restores old preferences: "saved playlist list could not be decrypted").

**State:** the first load works (last run 2026-12-03: about 7.5 min in total, download ~2 min, parse 210 s, database write
72 s; database 125 MB). Last open problem: a **reload while the list is shown** stopped for memory ("window at its minimum",
202–205 MB live with 0 titles in the parse window) → fixed in **F36** (commit 4636616, CI run **47084358817** green, test APK =
artifact `ipvio-stream-debug`): before the reload memory keeps only live channels and the user's titles, the soft list copy
(`stash`) and `HomeCache` are dropped; failed/cancelled reload restores the stored list. **Not yet device tested.**

**Next step (new chat):** maintainer installs run 47084358817 (data cleared), adds the playlist, waits, triggers a reload,
sends the log. Expected lines: "Database mode: memory keeps N titles … while the playlist is read again", "Database mode:
window of N titles read from the new database …", no "load failed". Then: remaining final device tests (list in the
scratchpad test plan `T-108-Geraetetest.md` sent to the maintainer on 2026-12-02; sections C–I), ideally one **release
build** run (the debug build is 30–80× slower in Kotlin/JNI code than the host; Rule 0 and the speed target must be measured
in release). Then T-109a (plan `docs/tasks/T-109-playlist-setup-choice.md`, all six decisions approved: languages first,
device language + English preselected, unknown categories kept, script detection with migration of a hidden "?", chosen
content only in the database, T-109d later).

**Done since the last handoff (details in `docs/tasks/T-108-playlist-database.md`, rows F21–F36, E30–E32, R0–R9):**
- Memory: window shrinks on a tight heap (F21); series episodes moved to a temporary file (`EpisodeSpill`, F22/F23);
  guards decide after a real collection, rationed (`GcGate`, F24/F26; the general guard too, maintainer approval);
  reload room (F25); no second window while a list is shown (F34); slim list during a reload (F36); failed memory update waits
  for the next planned time (F35).
- Speed: storage check 90 % of the text (F27); parser memo for episode lines (F28, same SHA-256 over every title); one read
  for both pre-checks (F29); episode blocks from `EpisodeTable` parts (F30, same bytes); rank step 2 sorted reads instead of 5
  (F32); stored whole-kind Browse orders, schema 4 (E30); typo pass with pigeonhole pre-filter (F33); search index live only
  in the database mode (E31).
- Fixes: added playlist stays added when its update fails (E31, also memory mode, maintainer decision); a download counts as
  the refresh, no second load at the next start (E32); review fixes R0–R9 (category pill, hidden-language ids, database series
  episodes via `LazySeries`, `syncRefs` for user titles across restarts, OOM retry, direct database mode `stillTooBig`,
  filter choices from the database, calm category counting, docs).
- Diagnostics log keeps 300 lines; real counts in the load report and the Diagnostics page.

**Open (not done):** search with typo/no hit was 395–583 ms on the emulator (target 300 ms, after F33 not re-measured);
rank "sort passes" still 27–29 s on the emulator (debug); parse during the download (bigger change, not started);
pre-existing start crash (Compose snapshot, `PlaylistStore` first touched by the "list-preread" thread) left to its own task;
several shown playlists / sublists never use the database mode (F7, known limit); G5 clean-up stays off.

**Checks:** 939 JVM tests (every class that compiles without Android, incl. org.json) green locally (Kotlin 2.0.21 compiler of
the Gradle installation; script in the session scratchpad, not in the repo); behaviour check 149 markers, 0 missing;
English check clean; CI green on 4636616. **No device test of F36.** Next free task ID: **T-111** (T-109, T-110 are taken).


## HANDOFF 2026-12-02 (T-108 F10, E19/E20, E16) – read this first

Branch **`feature/T-108-playlist-database`**. **No pull request, no merge** (maintainer order). Nothing on `dev` or `main`.
Maintainer decision (2026-12-02) still applies: **no device tests until all of T-108 is finished**; one final device test.

Done (decisions F13–F20, E22–E29, low-end check, speed table and the final device steps 1–13 in
`docs/tasks/T-108-playlist-database.md`, section "T-108 F10, E19/E20, E16"):
1. **F10 → F13–F20:** the database mode writes every language (`CatalogSwitch.allLangs`). Series of hidden languages are
   grouped per language so the shown series stay exactly as a normal parse; names in several languages are recorded
   (`meta lang.cross`). A language change the database can serve exactly (`CatalogModeLogic.servesChoice`) takes the window
   from the database (`PlaylistStore.windowFromDb`, `Catalog.window`), no parse; otherwise the old re-parse. Heap full while
   reading every language → shown languages only (F17). Every database reader leaves hidden languages out. Schema 3
   (`episodes.n`, `item.lib` + index); old test databases are rebuilt from the stored list at the next start.
2. **E19/E20 → E22–E28:** Top lists and "Top 10 today" over the whole database (titles with metadata / trending names, read
   with their whole title groups, `HomeDb`, `HomeDbLogic`); similar titles, "Because you watched", person pages through the
   title key (`DbMatch`); Trakt and list import in one pass over the database; phone remote search, episodes, play (adopts
   the title into the window) and categories from the database; automatic genres follow the whole playlist
   (`PlaylistStore.dbVodTotal`). Kept on the window (E26): "Newly added", first provider category rows, big preview.
3. **E16 → E29:** categories page counts cards as the old path (background count per kind, `CatCounts`, no wait on the page);
   preview = the old path's cards. Remaining difference: title-level filters (adult title in a non-adult category, broken titles)
   are not subtracted.

New files: `HomeDb.kt`, `HomeDbLogic.kt`; tests `CatalogAllLangsTest` (7), `HomeDbLogicTest` (5), `BrowseDbLogicTest` (+3).
Changed: `Models` (parser `allLangs`, kept before `sink`), `CatalogModeLogic`, `CatalogLogic`, `CatalogWriter`, `CatalogDb`,
`Catalog`, `PlaylistStore`, `BrowseDb`, `BrowseDbLogic`, `CategoriesScreen`, `HomeScreen`, `DetailScreen`, `CastUi`,
`CreditsLogic`, `ListImport`, `ListImportApply`, `TraktSync`, `TraktSyncLogic`, `RemoteHub`, `RemoteMore`, `LangVersions`,
`Meta` (`knownKeys`), `Store` (Classifier gate), `SettingsHub` (genre hint count). No UI text changed; no stored format,
file name or preference key of the app changed (only the rebuildable cache file `pl_<key>.db`, schema 3).

Checks: 923 JVM tests (every class that compiles without Android, incl. org.json) run locally: green. Behaviour check 138
markers, 0 missing (B-052 text, new B-054, B-055, B-056). Host SQLite measurements in the task file. CI: see the line below.
**No device test.**

CI: run 46816316317 (workflow_dispatch on 507a2e5, the code commit): unit tests and debug build green. Final run on the documentation commit: see the last line of this handoff.

**Test APK:** Actions > Build > artifact **`ipvio-stream-debug`** (debug build, app id `com.ipvio.stream.test`, own data next to the normal app). The test build forces the database mode for every playlist. Its database schema is 3: the first start rebuilds the database from the stored list (no download).

**Update 2026-12-02 (later):** the maintainer's first emulator test (Android 7.1.1 TV, 512 MB RAM, commit 002d050) still showed
"too big". F21 added (window shrinks on a tight heap instead of stopping). The next log (heap 268 MB, 562 MB get.php list,
56,607 live) showed the real cause: the parser keeps every series episode until the end. F22 (maintainer approved the parser
change): in the database mode the collected episodes are moved to a temporary file whenever the heap gets tight
(`EpisodeSpill`, `EpisodeSpillDb`, test `EpisodeSpillTest`, B-057). Third log: one move, then OutOfMemoryError during the parse.
F23: database-mode guard at 75 % heap, also while the series are built, OutOfMemoryError retried with the shown languages.
Fourth log: "window at its minimum" at 205 MB used with 400 titles, 213 MB one second into the retry. F24: Android's
System.gc() does not collect; the database-mode guard now runs Runtime.gc() before deciding. Open point (maintainer): the
memory-mode guard (85 %, `PlaylistStore.guard`) has the same flaw and can report "too big" on garbage.
**First successful device run (2026-12-02, maintainer, Android 7.1.1 TV emulator, 268 MB heap, commit 5fc31b2):** the 562 MB
Xtream get.php list (1,827,668 entries) loads in the database mode: 297,284 titles (56,607 live, 187,042 movies, 53,635
series), 1,426,691 episodes, database 121 MB, search keys 7.7 MB; 1,582,975 episodes moved to storage (3 times), window
shrunk once, 109,761 titles in memory (40 MB). Times: parse 316 s, database write 92 s (insert 42 s, ranks 45 s, indexes
4.6 s), stored list 5 s. Read test: first page 18 ms, category A-Z 71 ms, deep A-Z 25 ms, 300 by id 20 ms; search "many hits"
70–94 ms, "no hit" (typo pass) 625–872 ms. Follow-ups: rank pass 45 s and the typo pass above the S4 target (300 ms) on this
emulator; the load report and Diagnostics counts showed the window (fixed in d7eaa47); "saved playlist list could not be
decrypted" at the first start after a reinstall is the existing #112 behaviour (restored preferences), not T-108.
Maintainer test run 2 (same emulator): categories, Browse, filters, search and My list work; "All movies" 3.4 s; a restart
left "Playlist: none" and "too big" (add continued after the 14:35 start crash, update ran out of memory). Start crash
(Compose snapshot, `PlaylistStore` first touched by the "list-preread" thread, T-047) is pre-existing and left to its own
task. Fixes F25, E30, E31 (schema 4: the test database is rebuilt from the stored list at the next start). Next: maintainer
re-tests with the new APK; open: search typo pass above 300 ms, rank pass 44 s.
Next: the maintainer loads the same list again and sends the log.

Open points (next chat, in this order): the final device test of all T-108 stages (device steps of T-108b–g and the new
steps 1–13; Rule 0 numbers); switching the clean-up on after the first release (G5, stays off). Next free task ID: **T-109**.

Final CI: run **46816754429** (workflow_dispatch on 002d050, documentation commit; code identical to 507a2e5): unit tests
and debug build green, artifact `ipvio-stream-debug` = the test APK for the final test.


## HANDOFF 2026-12-01 night (T-108e rest, T-108f, T-108g) – read this first

Branch **`feature/T-108-playlist-database`**. **No pull request, no merge** (maintainer order). Nothing on `dev` or `main`.

Done (decisions F1–F12, E13–E21, G1–G6, low-end check, speed table and device steps in `docs/tasks/T-108-playlist-database.md`,
section "T-108e (rest), T-108f, T-108g"; ADR 0007 amended):
1. **Two modes (F1):** a playlist that fits the memory budget loads exactly as before (memory mode, release writes no database).
   A playlist that does not fit (before: language question or "too big") goes into the **database mode**: all titles in
   `pl_<key>.db`, memory keeps a window (live channels, newest movies/series up to half the budget, every user reference).
   Free-storage check (existing "not enough free storage" message). Any failure → old path. Switch on (`CatalogSwitch.DB_MODE`);
   the **test build forces the database mode for every playlist** (`FORCE_DB_IN_TEST_BUILD`).
2. **Screens in the database mode (T-108e rest):** Categories (all categories, real counts, preview from the database), Browse
   (filters and TMDB sorts as one pass, language filter), search (packed keys, max 2,000 per kind), detail sources and language
   versions, list import. Home rows/genres/Top lists, Trakt, remote and person pages use the window (documented limits E19/E20).
3. **Update path (T-108g):** a window without a valid database (or, in the test build, any stored playlist) is rebuilt from
   `pl_<key>.m3u.gz` without a download; failure → stored list. Ids unchanged. **Clean-up built, switched off**
   (`CatalogSwitch.CLEANUP_OLD_FILES = false`); it would delete only `.m3u.gz` (the `.bin` stays the fast start, G4).

New files: `CatalogModeLogic.kt`, tests `CatalogModeLogicTest` (8), `CatalogScreensLogicTest` (5). Changed: `PlaylistStore`,
`CatalogDb` (switches), `CatalogWriter`, `Catalog`, `BrowseDb`, `BrowseDbLogic`, `BrowseScreen`, `CategoriesScreen`,
`HomeScreen`, `SearchScreen`, `DetailScreen`, `Playback` (`Sources`), `LangVersions`, `MovieSourcesLogic`, `ListImport`,
`ListImportApply`, `Store` (adopt), `MainActivity` (pushTop), `Models` (parser `keep` hook). No UI text changed; no stored
format or preference key renamed (new key `pl_db_<key>` in `ipvio`).

Checks: 702 JVM tests of 107 classes that compile without Android, run locally (Kotlin 2.0.21, JUnit 4.13.2): green. Behaviour
check 124 markers, 0 missing (B-047 changed; new B-051, B-052, B-053). Protected check against `origin/dev`: clean. English
check: clean except one existing UI key line. CI: run 46767127533 (e7a7f44) and final run 46767703305 (61c5df7): unit tests and debug build green. **No device test.**

**Test APK:** Actions > Build > run **46767703305** (workflow_dispatch on the branch, commit 61c5df7; code identical to the branch head), artifact **`ipvio-stream-debug`** (debug build,
app id `com.ipvio.stream.test`, own data next to the normal app).

**What to test first on the PC (emulator):** install the test APK, add or reload the usual playlist (no language question;
Settings > Diagnostics > Log: "Database mode (test build): …"), then Movies > Categories (all categories with counts and
previews), open a large category and change the sort to "Popularity" ("Browse database pass: …"), search a title, open a movie
with several sources, add a title from a category to My list (Home shows it at once), restart the app (fast start, no
download). Then the device steps of T-108e (rest), T-108f, T-108g in the task file. Please send the "Database mode", "Speed S2:
database list", "Browse database pass", "Speed S7: database written" and "Database: …" lines.

**Maintainer decision (2026-12-02):** no device tests until all of T-108 is finished; the device test comes once at the end.
The next chat continues with the open points without waiting for device numbers (Rule 0 stays: nothing may become slower;
device numbers are collected in the final test).

Next free task ID: **T-109**. Open points (next chat, in this order): device numbers for Rule 0; writing all languages for S8 (F10);
Home rows/Top lists/Trakt over the whole database (E19/E20); switching the clean-up on after the first release (G5).


## HANDOFF 2026-12-01 (T-108e, first part: Browse) – read this first

Branch **`feature/T-108-playlist-database`**. No pull request yet (maintainer decides).

Done (details and decisions E1–E12 in `docs/tasks/T-108-playlist-database.md`, section "T-108e – Browse from the database"):
1. `BrowseDbLogic` (pure, new): id query on the covering index, selection equal to the old path (movie duplicates, one card per
   title across languages, sorts "Newly added", "A–Z", "Z–A", "Playlist"), read ahead and page cache maths, old-path reasons.
2. Schema 2: columns `tgrp`, `mkid`, `lid`, `dup`, wider `item_kgo`; written by `CatalogWriter` in the rank step. Old test
   databases are ignored and rebuilt at the next load.
3. `Catalog.browseIds/category/cards/idsOf`; `BrowseDb.kt` (`BrowseDbReq`, `BrowsePaged`, `BrowseDb.open`); `BrowseScreen` uses
   it (skeleton cards for pages not read yet); callers `MainActivity` (provider category) and `HomeScreen` ("All", "Newly added").
**Switch:** `CatalogSwitch.browse` = test build only; release neither writes nor reads. The test build compares every database
list with the old list before showing it and keeps the old list on any difference (E9).
**Open for the next parts:** filters as `WHERE` (E7), TMDB sorts (E5), whole-kind speed rule (E12), Categories, Home rows,
Search, Detail, remaining readers.

Tests: 53 JVM tests run locally (`BrowseDbLogicTest` 7/7 new, `CatalogLogicTest`, `CatalogReadLogicTest`, `CatalogLiveLogicTest`,
`LangMergeLogicTest`), SQL on the host's SQLite 3.53 (500,000 rows). Behaviour check 111 markers, 0 missing (new B-050).
CI run 46762581561 (workflow_dispatch on 0c2a828): unit tests and debug build green; test APK = artifact `ipvio-stream-debug` of that
run. **No device test.**

**Next step:** maintainer installs the test APK, reloads the playlist once, runs "T-108e device test steps" and sends the lines
"Speed S2: database list …", "Browse database check: …" and the old "Speed S2: category list filtered and sorted …" for the same
list. **Maintainer decision (2026-12-01, evening):** a new chat does the rest of T-108e (Categories, Home rows, Search, Detail,
remaining readers), then T-108f and T-108g in one run on this branch; **no merge, no pull request**; T-108g builds the clean-up of
old files (`pl_*.bin`, `pl_*.m3u.gz`) but keeps it **switched off** until a version was released once. The maintainer builds a test
APK for affected users from the branch. Next free task ID: **T-109**.


## HANDOFF 2026-12-01 (T-108d) – read this first

Branch **`feature/T-108-playlist-database`**. No pull request yet (maintainer decides).

Done (details and decisions D1–D8 in `docs/tasks/T-108-playlist-database.md`, section "T-108d – live channels from the database"):
1. `CatalogLiveLogic` (pure, new file): live rowid range, EPG addresses and catch-up details for `meta` (catch-up in rows
   `cu.0000…` of at most 100,000 characters, left out of the open read), live query (range scan when the live rows are close,
   else index + sort), memory check (600 B per channel, at most 1/4 heap and 1/2 free heap; 256 MB heap: about 111,000
   channels), comparison with the in-memory list, Diagnostics line.
2. `CatalogWriter` writes the new `meta` keys; `Catalog.live(hidden)` returns the live channels in playlist order with EPG and
   catch-up (`null` = keep the old path); `CatalogProbe.live` writes "Database live test: …" (test build only).
3. `PlaylistStore.buildOnce`: EPG addresses to the writer and the parsed live channels to the probe (test build only).
**Switch unchanged:** `CatalogSwitch.READ = false`; release never writes or reads; Live TV and all live features use the old list.
**Start wiring deferred to T-108f (D6):** reading live channels from the database at start while the `.bin` still holds them
would be a second read (slower S1). R3 fallback rule (D7): above 300 ms or 10 ms per 1,000 channels on a device, T-108f adds a
live-only snapshot `pl_<key>.live` in the `PlaylistCacheIO` format.

Tests: `CatalogLiveLogicTest` 10/10, `CatalogLogicTest` 16/16, `CatalogReadLogicTest` 12/12 run locally (Kotlin 2.0.21, real
`Models.kt`). SQL on the host's SQLite 3.53. Behaviour check 107 markers, 0 missing (new B-049); protected check against
`origin/dev` and English check clean. CI run 46730705874 (workflow_dispatch on e07ed0e): unit tests and debug build green;
test APK = artifact `ipvio-stream-debug` of that run. **No device test.**

**Next step:** maintainer installs the test APK, runs the device test steps of T-108b, T-108c and T-108d and sends the lines
"Database test write", "Database: …", "Database read test", "Search keys test", "Database live test" (after a reload and after a
fresh start) and "Speed …". Then T-108e (Movies and Series screens page from the database, one screen per pull request) in a
new chat. Next free task ID: **T-109**.


## HANDOFF 2026-12-01 (T-108c) – read this first

Branch **`feature/T-108-playlist-database`**. No pull request yet (maintainer decides).

Done (details and every decision C1–C12 in `docs/tasks/T-108-playlist-database.md`, section "T-108c – read API"):
1. `CatalogLogic` (pure): row ↔ `Item` (`rowFor`/`toItem`, writer uses it too), keyset page SQL for provider/A–Z/newest/year,
   category or whole kind, both directions; position maths without `OFFSET`; id chunks and order; language versions;
   episodes back into `EpisodeTable`; counts from `meta`; Diagnostics line.
2. `Catalog` (Android, new file): one read-only connection, never on the main thread (test build throws), closed before the
   file is replaced or deleted; queries listed in the task file. `CatalogProbe`: read test in the test build after a load.
3. `SearchKeysLogic` (pure, new file): packed search keys `pl_<key>.keys`, written by `CatalogWriter` with a stamp in `meta`;
   memory-mapped search in 64 KB pieces (C3, arrays as fallback); same hits as `SearchIndex.find`.
4. `PlaylistStore`: key file deleted with the playlist; "Database: …" line once per start and after a load (test build only).
**Switch unchanged:** `CatalogSwitch.READ = false`, release never writes or reads; no screen reads the database.

**Found and fixed on the host (C2):** Android binds query arguments as text; `+kind = ?` / `+rank_x > ?` matched nothing.
Number arguments are now `CAST(? AS INTEGER)`; all 32 page variants checked against a plain `ORDER BY` on the host's SQLite.

Findings for T-108e: category pages in a rank order need a temporary sort (19–52 ms per page on the host for an 85,000-title
category; device line "category A-Z" decides, rule: above 100 ms add `(kind, grp, rank_*)` indexes); cards need the season
count (episode block or new column); `Boomer`/`HomeScreen` use `associateBy` (last row of an id wins), `Catalog.byIds` the
first; filters as `WHERE` conditions per screen.

Tests: `CatalogLogicTest` 16/16, `CatalogReadLogicTest` 12/12, `SearchKeysLogicTest` 5/5, `SearchLogicTest` 3/3,
`PlaylistMeasureTest` 5/5 run locally (Kotlin 2.0.21 compiler of the Gradle installation, stub of `Models.kt`); search key
measurement at 500,000 titles (two runs); `Catalog`/`CatalogDb`/`CatalogWriter` type-checked against Android stubs; SQL run on
the host's SQLite 3.53. Behaviour check 104 markers, 0 missing (new B-048); protected check against `origin/dev` clean; English
check clean. CI run 46724923916 (workflow_dispatch on 6f6dc23): unit tests (`testDebugUnitTest`, all classes) and debug build
green; test APK = artifact `ipvio-stream-debug` of that run (Actions > Build > run of 2026-12-01). **No device test.**

**Next step:** maintainer installs the test APK, runs "T-108b device test steps" and "T-108c device test steps" and sends the
lines "Database test write", "Database: …", "Database read test: …", "Search keys test: …" and "Speed …". Then T-108d (live
channels from the database) in a new chat. Next free task ID: **T-109**.


## HANDOFF 2026-12-01 (T-108b) – read this first

Branch **`feature/T-108-playlist-database`**. No pull request yet (maintainer decides).

Done (two commits, details and every decision B1–B15 in `docs/tasks/T-108-playlist-database.md`, section "T-108b"):
1. Timing lines "Speed S1/S2/S4/S7/S8 …" in Settings > Diagnostics > Log on the old path (numbers only): `SpeedLogic.kt`,
   `SpeedLog.kt`, hooks in `PlaylistStore.kt`, `SearchScreen.kt`, `BrowseScreen.kt`.
2. Storage layer: `CatalogLogic.kt` (pure: schema, SQL for SQLite 3.9.2, rank orders, prefixes, episode blocks, counts),
   `CatalogDb.kt` (`SQLiteOpenHelper`, `CatalogSwitch`), `CatalogWriter.kt`; parser hook (`sink`) in `Models.kt`; write call in
   `PlaylistStore.buildOnce`, database deleted with its playlist (`deleteFiles`).
   **Switch:** only the test build (debug, `com.ipvio.stream.test`) writes `pl_<key>.db`; release never; nothing reads it.

Tests: `CatalogLogicTest` 16/16, `SpeedLogicTest` 4/4, existing parser tests (Catchup, M3uGroup, PlaylistLogic, SeasonMergeParse,
Xtream: 28/28) run locally with the Kotlin 2.0.21 compiler of the Gradle installation; syntax check of all changed files clean;
`CatalogDb`/`CatalogWriter` type-checked against hand-written Android stubs; SQL run on the host's SQLite (rank orders equal the
app's sorts). Not run through Gradle/CI. Behaviour check 100 markers, 0 missing (new B-046, B-047). Protected check and English
check clean. **No device test.**

Findings for later stages (task file, B7/B12/B14): Browse year, votes and score sorts use TMDB data that is not in the database;
descending title pages reverse ties; packed search keys, EPG/catch-up in meta and writing all languages are still open.

**Next step:** maintainer runs "T-108b device test steps" (release steps 1–5, test build steps 6–10) and sends the "Speed" and
"Database test write" lines. Then T-108c in a new chat (read API `Catalog`, packed search keys, Diagnostics size line).
Next free task ID: **T-109**.


## HANDOFF 2026-12-01 (T-108a) – read this first

Branch **`feature/T-108-playlist-database`**. No pull request yet. **No change under `app/src/main`** (maintainer instruction).

Done: T-108a measurements, results in `docs/tasks/T-108-playlist-database.md`, section "T-108a results" (R1–R6, proposed final
schema). Short version:
- Today about 570 B heap per title on Android 7, about 400 B on Android 8+; at 256 MB heap about 160,000–230,000 titles fit.
- Database path: about 27 MB in memory at 500,000 titles; about 290 B per title on disk (episodes as one block per series).
- Android 7 has SQLite 3.9.2: no row values, UPSERT, window functions, FTS5. Paged sort orders need precomputed rank columns.
- Search: recommended "packed search keys" (neither FTS4 nor `LIKE`): same results as today, 19 B per title.

New files: `app/src/test/java/com/ipvio/stream/PlaylistMeasureTest.kt` (5 small tests always run; large measurement only with
`IPVIO_MEASURE=1`), `.claude/scripts/t108a-db-measure.py`. Docs: task file, ADR 0007 (measurements added, still Proposed),
`docs/TESTING.md` (T24), `CHANGELOG.md`.

Checks: `PlaylistMeasureTest` 5/5 and the large measurement run locally (Kotlin 2.0.21 compiler from the Gradle installation,
stub of `Item`); not run through Gradle or CI yet. Behaviour check run (see report). No device test.

Not done: Diagnostics timing lines (needs an app change; proposed as the first commit of T-108b); device baseline S1–S10 (no
old device, question 7).

**Decided (maintainer left the choice to the assistant):** proposed final schema, packed search keys instead of FTS4/`LIKE`,
timing lines as the first commit of T-108b; user heap lines optional. ADR 0007 is "Accepted".

**Next step:** T-108b in a new chat (Opus 5.5, effort high): first the Diagnostics timing lines on the old path, then
`CatalogDb`, `CatalogWriter`, `CatalogLogic` with the schema from the task file, switch off.


## HANDOFF 2026-12-01 (T-108) – read this first

Branch **`feature/T-108-playlist-database`** (from `dev` c5707f3). No pull request yet. No app code changed.

**Problem (many users):** "The chosen content is too big for this device's memory. Please choose fewer languages." although the
device has free storage. Cause: the message is about the Java heap, not disk. All shown titles are one `List<Item>` in memory;
the playlist may use `maxHeap * 0.40 / 0.65` (about 157 MB of list at a 256 MB heap). Full analysis with file and line references:
`docs/tasks/T-108-playlist-database.md`, section "Analysis". Do not repeat it.

**Maintainer decision:** option C, the full solution: titles in an SQLite database per playlist, screens page through it
(ADR `docs/adr/0007-playlist-titles-in-sqlite.md`, status Proposed). Options A (text) and B (compact `Item` in memory) were not
chosen.

**Plan:** seven stages T-108a to T-108g, one new chat each, each with its own pull request into `dev`, behind an internal switch
(default off) until T-108f. Table, design draft, acceptance criteria, risks: in the task file.

**Speed is the top priority (maintainer):** the rebuild must not be slower anywhere and should be faster with large lists. Read the
section "Speed (mandatory)" in the task file before any stage: targets S1–S10, design rules, Rule 0 (a stage that measures slower
is not merged).

**Next step: T-108a (measure and decide; only app change: Diagnostics timing lines for the speed baseline).**
1. Ask the maintainer the seven open questions in the task file (SQLite without Room; live channels in memory; drop `.m3u.gz`;
   optional language question; FTS4 or LIKE; hidden test switch in Diagnostics; slowest test device).
2. JVM measurement under `app/src/test` with a generated list (100,000 and 500,000 titles): heap per `Item` today; size of a
   database with the draft schema (use `sqlite3` or JDBC SQLite on the JVM only if it is already available; adding a test
   dependency needs approval); write the numbers into the task file.
3. Add the timing lines (task file, "How the speed is measured") to the old path; the maintainer measures S1–S10 on the slowest
   device (three runs, median) and the numbers go into the task file.
4. Ask the maintainer for 1–2 Diagnostics lines "Memory budget … MB, heap … MB" from affected users (device heap sizes).
5. Finalise the schema and set ADR 0007 to Accepted after the maintainer agrees.

**Recommended model:** Opus 5.5, effort high, for every stage (storage, IPTV core and data safety; project model guide in
`.claude/skills/app-audit/SKILL.md`). Start each stage in a new chat.

**Checks this session:** none on app code (documentation only). Behaviour check not run (no marker touched).

Next free task ID: **T-109** (T-108 subtasks use letters a–g).


## UPDATE 2026-12-04 (T-108, branch `claude/wonderful-noether-19frel`)
New app icon and TV banner from the maintainer's artwork (`docs/tasks/T-108-new-app-icon-and-tv-banner.md`). Source and build script in `docs/brand/`. Resources only; behaviour check 92 markers, 0 missing. Not built, not device tested. Open: should the in-app mark `ic_brand_mark.png` change too (maintainer). Pull request #213 into `dev` open; it also carries the release commit for 1.5.5 (versionCode 21, CHANGELOG section, `docs/release-notes/v1.5.5.md`). Pre-release check: 0 errors, 2 warnings (KDoc-only change without test; build file = version bump). Next free task ID: T-109.





## UPDATE 2026-12-03 (stage B merged into `ui/redesign`)
Packages 1 to 7b (T-114 to T-121) are merged into `ui/redesign` with merge commits; conflicts were only in the shared docs files and the ui-check baseline (all kept, baseline recomputed). Checks on the merged state: ui-check exit 0, behaviour check 112 markers 0 missing, protected check clean, english check only existing translation keys, syntax check of the 37 changed files shows no syntax or redeclaration error. Not built, not device tested. No pull request. Next free task ID: **T-122**, next behaviour entry **B-079**.

## UPDATE 2026-12-04 (T-131, stage C: open points)
Branch `ui/stage-c-9-open-points` (from `ui/redesign`). Simple mode channel numbers (position in the row), grey error code for sports loads. Still open: loading screen counters (needs hooks in `PlaylistStore.kt`; do after the database branches are merged), active tab dot (no active tab). Next free task ID: **T-132**, next behaviour entry **B-088**.

## UPDATE 2026-12-03 (redesign: all packages merged into `ui/redesign`)
Stage A, B (T-114 to T-121) and C (T-122 to T-130) are merged into `ui/redesign`; no pull request into `dev` yet. Checks on the merged state: ui-check exit 0 (91 colours / 14 radii left, all in player files, identity colours or tokens), behaviour check 130 markers 0 missing, protected check clean. Nothing built, nothing device tested. Not done, with reasons: big channel numbers in simple mode (no channel number in `Item`), loading screen counters (playlist core publishes no live counts), active tab dot (no active tab exists), grey error code (no error site has a code), Manrope (maintainer: no new font), player files (protected). Next: build in Android Studio, device test T-113 to T-130, fix, then one pull request `ui/redesign` into `dev` (the playlist branches change the same screens: expect small conflicts). Next free task ID: **T-131**, next behaviour entry **B-087**.

## UPDATE 2026-12-03 (T-130, stage C: leftovers)
Branch `ui/stage-c-8-leftovers` (from `ui/stage-c-7-logo`). Header, Dropdown, SportWatch, UpdateCard on the tokens. Next free task ID: **T-131**, next behaviour entry **B-087**.

## UPDATE 2026-12-03 (T-129, stage C: logo and app icons)
Branch `ui/stage-c-7-logo` (from `ui/stage-c-6-numbers-calibration`). New mark rendered by `docs/brand/make_assets.py` into the drawables, the themed icon and the legacy mipmaps; no code change. Check the icon and the banner on a real device. Not built, not device tested. Next free task ID: **T-130**, next behaviour entry **B-087**.

## UPDATE 2026-12-03 (T-128, stage C: calibration and phone pairing)
Branch `ui/stage-c-6-numbers-calibration` (from `ui/redesign`). Maintainer: "finish the complete UI adjustment yourself, all rounds in one" (3 Dec 2026). Corner marks, QR on the left. Channel numbers and loading counters not done (reasons in the task file). Not built, not device tested. Next free task ID: **T-129**, next behaviour entry **B-086**.

## UPDATE 2026-12-03 (T-127, stage C: seasons and download ring)
Branch `ui/stage-c-5-poster-seasons-ring` (from `ui/redesign`; T-126 is already merged into `ui/redesign`). Seasons as round numbers, `ProgressRing`. Loading counters not done (core). Not built, not device tested. Next free task ID: **T-128**, next behaviour entry **B-085**.

## UPDATE 2026-12-03 (T-126, stage C: default background)
Branch `ui/stage-c-4-background-tab` (from `ui/redesign`). New installs get "Tiefblau"; `Store.kt` decides before the one-time look migrations (`freshLook`). Active tab dot and logo not done (reasons in the task file). Not built, not device tested. Next free task ID: **T-127**, next behaviour entry **B-084**.

## UPDATE 2026-12-03 (T-125, stage C: errors and status colours)
Branch `ui/stage-c-3-errors-status` (from `ui/stage-c-2-toasts-empty`). New `DS.Error`, `DS.Warning`, `ErrorState`; `DS.Danger` is now unused outside `Ui.kt` (kept, not removed). Not built, not device tested. Next free task ID: **T-126**, next behaviour entry **B-083**.

## UPDATE 2026-12-03 (T-124, stage C: toasts and empty states)
Branch `ui/stage-c-2-toasts-empty` (from `ui/stage-c-1-screens`). New `AppToast.kt` / `AppToastLogic.kt` (+ test), 20 toast calls moved, `EmptyState` ghost posters. Player toasts stay (protected). Open risk: a toast behind an open dialog. Not built, not device tested. Next free task ID: **T-125**, next behaviour entry **B-082**.

## UPDATE 2026-12-03 (T-122 and T-123, stage C: screens and settings)
Branch `ui/stage-c-1-screens` (from `ui/redesign`). The maintainer lifted the lock on the screens the playlist branches change ("do everything, also stage C"). Changed: `HomeScreen.kt`, `DetailScreen.kt`, `SearchScreen.kt`, `BrowseScreen.kt`, `CastUi.kt` (T-122), `SettingsHub.kt` (T-123). `MainActivity.kt` and `CategoriesScreen.kt` have nothing to change. Expect merge conflicts with `feature/T-108-playlist-database` and `feature/T-109-playlist-setup-choice` in these files. Not built, not device tested. Next free task ID: **T-124**, next behaviour entry **B-081**.

## UPDATE 2026-12-03 (T-114, stage B package 1: Live TV)
Branch `ui/stage-b-1-live-tv` (from `ui/redesign`), task `docs/tasks/T-114-design-stage-b-live-tv.md`. Changed: `LiveTab.kt`, `ViewLive.kt`, `LiveNow.kt` (look only). Checks: syntax check no new errors (25 before and after), ui-check exit 0 (baseline 306 colours / 74 radii), behaviour check 0 missing (new B-071), protected and english check clean. Not built, not device tested. No pull request yet (waiting for the maintainer).
Next: maintainer says OK or reports changes; then package 2 (HomeParts, HomeLayout, Billboard: plan first). Next free task ID: **T-115**, next behaviour entry **B-072**.

## UPDATE 2026-12-03 (T-115, stage B package 2: home parts)
Branch `ui/stage-b-2-home-parts` (from `ui/redesign`), task `docs/tasks/T-115-design-stage-b-home-parts.md`. Changed: `HomeParts.kt`, `HomeLayout.kt`, `Billboard.kt` (look only), `Ui.kt` (3 tokens added). Billboard strictly as DESIGN.md 4.6 (bottom fade only), to be judged on the device. Checks: syntax check no new errors (59 before and after), ui-check exit 0 (286 colours / 72 radii), behaviour check 0 missing (new B-072), protected and english check clean. Not built, not device tested. No pull request yet.
Package 1 (T-114, branch `ui/stage-b-1-live-tv`) is not merged into `ui/redesign` yet; merge it before package 3 touches the shared files. Next: package 3 (Sport). Next free task ID: **T-116**, next behaviour entry **B-073**.

## UPDATE 2026-12-03 (T-116, stage B package 3: Sport)
Branch `ui/stage-b-3-sport` (from `ui/redesign`), task `docs/tasks/T-116-design-stage-b-sport.md`. Changed: `SportTab.kt`, `SportUi.kt`, `SportTable.kt`, `SportAlerts.kt` (look only). Game alert now a glass pill at the bottom, centred (maintainer decision). `FRow` is not white yet because the row contents of `SportLeague`, `SportMatch`, `SportWatch` set their own colours: separate step. Checks: syntax check 2 new messages that are not real errors (`i % 2` in untyped lambdas), ui-check exit 0 (301 colours / 78 radii), behaviour check 0 missing (new B-073), protected and english check clean. Not built, not device tested. No pull request yet.
Packages 1 and 2 are on their own branches and not merged into `ui/redesign` yet (the shared docs files will conflict when merged). Next: package 4 (ViewSettings, DesignPreview). Next free task ID: **T-117**, next behaviour entry **B-074**.

## UPDATE 2026-12-03 (T-117, stage B package 4: View settings previews)
Branch `ui/stage-b-4-view-settings` (from `ui/redesign`), task `docs/tasks/T-117-design-stage-b-view-settings.md`. Changed: `ViewSettings.kt`, `DesignPreview.kt` (look only, small pictures of the app). The real chips and swatches are in `SettingsHub.kt` (locked) and follow in stage C. Checks: syntax check no new errors (37 before, 36 after), ui-check exit 0 (292 colours / 68 radii), behaviour check 0 missing (new B-074), protected and english check clean. Not built, not device tested. No pull request yet.
Packages 1 to 3 are on their own branches and not merged into `ui/redesign` yet (the shared docs files will conflict when merged). Next: package 5 (Boomer, DownloadUi). Next free task ID: **T-118**, next behaviour entry **B-075**.

## UPDATE 2026-12-03 (T-118, stage B package 5: simple mode and downloads)
Branch `ui/stage-b-5-boomer-downloads` (from `ui/redesign`), task `docs/tasks/T-118-design-stage-b-simple-mode-downloads.md`. Changed: `Boomer.kt`, `DownloadUi.kt` (look only), `Ui.kt` (tokens `Success`, `SuccessSoft` added). Maintainer decisions: simple-mode tile keeps 1.06 enlargement and the user highlight colour. Not done: big channel numbers (DESIGN.md 4.6), download ring (4.5). Checks: syntax check no new errors (16 before and after), ui-check exit 0 (305 colours / 79 radii), behaviour check 0 missing (new B-075), protected and english check clean. Not built, not device tested. No pull request yet.
Packages 1 to 4 are on their own branches and not merged into `ui/redesign` yet (shared docs files and `Ui.kt` token lists will conflict when merged). Next: package 6 (AddPlaylistScreen, PlaylistEditDialog, ListImportUi; check the DB branches first). Next free task ID: **T-119**, next behaviour entry **B-076**.

## UPDATE 2026-12-03 (T-119, stage B package 6: playlist and import)
Branch `ui/stage-b-6-playlist-import` (from `ui/redesign`), task `docs/tasks/T-119-design-stage-b-playlist-import.md`. Changed: `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt`, `ListImportUi.kt` (look only). The three files are not changed by the playlist branches (checked again at the start). Not done: phone pairing layout with the QR on the left (touches the focus order, own task). Checks: syntax check no new errors (18 before and after), ui-check exit 0 (316 colours / 81 radii), behaviour check 0 missing (new B-076), protected check clean, english check only two existing translation keys (`KEY`). Not built, not device tested. No pull request yet.
Packages 1 to 5 are on their own branches and not merged into `ui/redesign` yet (shared docs files and token lists in `Ui.kt` will conflict when merged). Next: package 7 (dialogs and messages, 14 files, plan it in two parts). Next free task ID: **T-120**, next behaviour entry **B-077**.

## UPDATE 2026-12-03 (T-120, stage B package 7a: dialogs)
Branch `ui/stage-b-7a-dialogs` (from `ui/redesign`), task `docs/tasks/T-120-design-stage-b-dialogs.md`. Changed: `UpdatePrompt.kt`, `WhatsNew.kt`, `PhoneEdit.kt`, `RemoteUi.kt`, `LoadingOverlay.kt`, `DriveUi.kt`, `VpnSettings.kt`, `TransferUi.kt`, `LiveSettingsUi.kt` (look only). Not changed by the playlist branches (checked). Not built, not device tested. No pull request yet. Packages 1 to 6 and 7a are on their own branches, not merged into `ui/redesign`. Next: package 7b (GuideSearch, FitCalibration, MultiView, DualView, Sidebar, T-121, B-078).

## UPDATE 2026-12-03 (T-121, stage B package 7b: overlays)
Branch `ui/stage-b-7b-overlays` (from `ui/redesign`), task `docs/tasks/T-121-design-stage-b-overlays.md`. Changed: `GuideSearch.kt`, `FitCalibration.kt`, `MultiView.kt`, `DualView.kt`, `Sidebar.kt`, token `DS.Success` in `Ui.kt` (look only). Not changed by the playlist branches (checked). Not built, not device tested. No pull request yet. Stage B packages 1 to 7b are all on their own branches, not merged into `ui/redesign`. Next: merge them into `ui/redesign` (conflicts in shared docs and `Ui.kt` expected) only when the maintainer says so. Next free task ID: **T-122**, next behaviour entry **B-079**.

## UPDATE 2026-12-03 (redesign branch)
**Branch `ui/redesign` (maintainer decision, 3 Dec 2026):** all redesign work collects on its own integration branch, so `dev` and the playlist database work stay free of UI changes until the redesign is ready.
- `ui/redesign` starts from `dev` and holds T-112 and T-113.
- Every design package: branch from `ui/redesign`, pull request into `ui/redesign` (not into `dev`). CI (`build.yml`) runs on these pull requests.
- Before each package and after every merge into `dev`: merge `origin/dev` into `ui/redesign` (a merge commit, no rebase, no force push). Conflicts then stay small and are solved on the UI side.
- Do not change the files of the open playlist branches (check with `git diff --name-only origin/dev...origin/<branch>`).
- `ui/redesign` goes into `dev` by one pull request when the maintainer says so (after the playlist branches are merged and stage C is done, or earlier as a milestone).
- A separate branch does not remove conflicts, it moves them to the regular merge of `dev` into `ui/redesign`.
Next: stage B with Sonnet 5.5 in a new chat, branches from `ui/redesign`. Next free task ID: **T-114**, next behaviour entry **B-071**.

## UPDATE 2026-12-03 (T-113, same branch `claude/youthful-volta-v2p1ef`)
T-113 (`docs/tasks/T-113-design-stage-a.md`), approved by the maintainer: design stage A in the shared files only (`ThemeMath.kt`, `Ui.kt`, `Components.kt`, `Header.kt`, `Dropdown.kt`, `Visuals.kt`), none of them changed by the playlist branches. Focus 1.04 everywhere, no shadow, glass buttons, white focus frames, outline badges, field ring, popups. Maintainer decided: Manrope everywhere (font is its own task: user font setting), 1.04 everywhere. Checks: 2 JVM focus tests passed here, syntax check without new errors, ui-check exit 0 (baseline lowered to 325 colours / 82 radii), behaviour check 96 markers 0 missing (new B-070, numbered above the playlist branches' B-063). Not built, not device tested. No pull request yet.
Next: maintainer builds and runs the 9 steps in the task file; then stage B (screens not touched by the playlist branches) or the font task. Stage C (the seven shared screens) only after the playlist branches are merged into `dev`. Next free task ID: **T-114**.

## UPDATE 2026-12-03 (T-112, branch `claude/youthful-volta-v2p1ef`)
T-112 (`docs/tasks/T-112-design-rules-and-ui-skill.md`; renumbered from T-108, which is the playlist database task on `feature/T-108-playlist-database`): the maintainer chose the whole UI look in eight rounds of visual drafts, plus the logo (remote with a round hole and a white play sign). Written down as `docs/DESIGN.md` (status: decided, not yet implemented) and `docs/brand/ipvio-mark*.svg`. New skill `/ui-system`, new check `.claude/scripts/ui-check.sh` with baseline (333 raw colours, 89 raw radii; only to be lowered). No app code changed. Checks: ui-check exit 0 and negative test exit 1; behaviour check 92 markers, 0 missing; english-check clean. No pull request yet (not asked).
Next: the maintainer approves the implementation order in `DESIGN.md` section 7; each step becomes its own task. Open question for the maintainer: the font pick Manrope also replaces Outfit in the page title and section headers (drafts said Outfit); `DESIGN.md` assumes Manrope everywhere. Next free task ID: **T-113** (T-108 to T-111 are used on the playlist branches).

## UPDATE 2026-12-01 (T-107, same branch, PR #198)
Open problem solved in code: the slideshow at the top was the same in both modes (hypothesis 1). T-107 (`docs/tasks/T-107-home-first-view-and-calm-trailer.md`): new home first view (Live TV row under the picture, smaller title) and calm trailer (fade-out after 3 s, "Watch now" / "Stop trailer"). JVM `BillboardLogicTest` 16/16, syntax check clean, behaviour check 89 markers 0 missing (new B-045). Not built, not device tested. Next free task ID: T-108.

## HANDOFF 2026-12-01 (session end) – read this first

Branch `claude/vibrant-maxwell-i5k4ic`. Open pull request: #198 (T-105 + T-106 + T-106 fix) into `dev`, CI green, **not merged**, the maintainer installed it.

Merged into `dev` in this session: #195 (T-096 calm background work and less recomposition; T-097 grid on "Weak device"; T-098 playlist choice on the categories page; T-099 one card per title across languages; T-100 live reload status; T-101 Sports Hub channel matching), #196 (T-102 reload button removed from Diagnostics), #197 (T-103 home preview stage 1, T-104 stage 2 live preview).

**Open problem (maintainer, after installing #198):** "The classic view is still shown as the default." The maintainer will add a screenshot in the new chat. Not analysed yet. Facts to start from:
- Choice: Settings > View, tab "Start page", chips "Big preview" / "Classic" (`ViewSettings.kt`, `HomeTab`); stored as `home_classic` in `ipvio_general` (`General.homeClassic`, default false = Big preview).
- The slideshow at the top of Home is the same in both modes (it was never changed). The big preview appears only with the focus on a card in a row low enough (`HomeScreen.kt`, `bbOnState`, `row.offset >= 33 %` of the height); Classic differs by title size, description lines, rows with preview (`BillboardLogic.showsFor(key, classic)`), no live preview, logo on live cards.
- Hypotheses to check with the screenshot: (1) the maintainer expects the top of Home (slideshow, picture 1 of the request) to look different in "Big preview" – then stage 1 did not deliver the requested layout (big picture with title, meta line, description as the first view) and the slideshow needs the new look; (2) `General.init` is not run before Home reads `homeClassic`, or the choice is per profile; (3) the big preview does not show because `bbOnState` stays false (e.g. tab 0 rows high on the screen).
- Reference pictures of the request: picture 1 = wanted look (big scene image, title "A Talent for Murder", meta line, description, "Watch now"/"More info", row "Recent Live TV" with still pictures); picture 2 = current state (big titles, dark area for titles without TMDB).

**Next steps:** 1. look at the screenshot, find which of the hypotheses holds, fix on this branch (PR #198 is still open, so commits land there), 2. maintainer tests #198 (task files T-105, T-106: device test steps), 3. merge #198 when the maintainer says so and CI is green (`gh api -X PUT repos/Emrodev/IPVIO-Stream/pulls/198/merge -f merge_method=merge`).

**Checks that ran this session:** JVM tests of every new logic class (CalmLogicTest, LangMergeLogicTest, ReloadStatusLogicTest, SportMatchLogicTest, SportSlotsTest, BillboardLogicTest, LiveStillLogicTest, DictT106Test, extended StartupLogicTest and DevicePerfLogicTest), all passed; syntax checks of the changed Android files; behaviour check 89 markers, 0 missing; CI (Gradle build + unit tests) green on every pull request. **Nothing device tested.**

**Device tests still open:** T-096 to T-106, see each task file's "Device test steps" (most important: T-099 language merge, T-101 Sports Hub, T-104 live preview step 3 – the player must start without a connection error after the preview).

**Release:** not prepared. Before a release: version bump, `/pre-release-check` (currently fails only on version and signing digest, which is expected before a release), release notes. New texts since 1.5.3: `DictT106` (all 14 languages, drafted).

Next free task ID: **T-107**.

Last update: 2026-12-01, T-106 fix after the maintainer's test of #198 ("start page stays the same"): the choice moved to Settings > View tab "Start page"; in the live preview of that tab the home shows the big preview with a sample movie, so the switch is visible. Syntax check clean; not built, not device tested.

Last update: 2026-12-01, T-106 (`docs/tasks/T-106-classic-home-choice.md`): Settings > View "Start page: Big preview / Classic" (`General.homeClassic`, key `home_classic` in `ipvio_general`, default Big preview); Classic restores the preview before T-103/T-104/T-105. New texts in `DictT106.kt`, all 14 languages (drafted). JVM `BillboardLogicTest` + `DictT106Test` 13/13; pre-release translation check without findings. Not built, not device tested. Next free task ID: T-107.

Last update: 2026-12-01, T-105 (`docs/tasks/T-105-live-stills.md`), stage 3 of 3: still pictures of live channels (`LiveStills`, `LiveStillLogic`; PixelCopy from the player every 2 min after 15 s, TextureView copy from the home preview; `cache/live_stills`, max 200) on the home Live TV cards and in the big preview. Small addition in `PlayerScreen.kt` (view reference + timer). JVM `LiveStillLogicTest` 5/5; not built, not device tested. Next free task ID: T-106.

Last update: 2026-12-01, T-104 (`docs/tasks/T-104-home-preview-stage-2-live.md`), stage 2 of 3, on the same branch and pull request as T-103 (#197). Live TV row on home marks the big preview (channel info, show now/next, progress); muted channel preview after 1.5 s (`LivePreview.kt`, own ExoPlayer, no audio track, 720p max, TextureView); stopped before the full player (`LivePreviewHub.stopNow` in `MainActivity.start`), when the home is hidden, on app pause. `PlayerScreen.kt` unchanged. JVM `BillboardLogicTest` 9/9; behaviour check see task; not built, not device tested. Next: maintainer tests stages 1 and 2 together; then stage 3 (still pictures on live cards). Next free task ID: T-105.

Last update: 2026-12-01, T-103 (`docs/tasks/T-103-home-preview-stage-1.md`), stage 1 of 3 of the new home preview (maintainer's reference picture). Done: smaller billboard title (`BillboardLogic`), 3 description lines, preview also in Continue watching / My list / Recently watched, provider cover when TMDB has no picture, "Trailer on the home screen" on by default (stored choice kept). Font unchanged (maintainer). JVM `BillboardLogicTest` 6/6; behaviour check see task; not built, not device tested. Next: maintainer tests stage 1; then stage 2 (Live TV in the preview, muted channel preview) and stage 3 (still pictures on live cards). Next free task ID: T-104.

Last update: 2026-12-01, T-102 (`docs/tasks/T-102-remove-diagnostics-reload.md`): T-096..T-101 merged into `dev` (#195, CI green). Maintainer decided to remove the duplicate "Reload playlist" button from Settings > Diagnostics; the status of a running load stays there. Changed: `SettingsHub.kt` (button and the unused `reload` parameter of `DiagPage`), CHANGELOG, B-039. No unit test (UI only). Behaviour check see task file. Not built, not device tested. Next free task ID: T-103.

Last update: 2026-12-01, T-101 (`docs/tasks/T-101-sports-hub-channel-matching.md`) on branch `claude/vibrant-maxwell-i5k4ic`. Sports Hub channel matching: all sports shows of all channels are compared (before: `SportLogic.slots` stopped after 1,200 shows in playlist order, so only the first few dozen sports channels counted); team names folded and matched with core names and other names (`SportMatchLogic`); one clearly named team at the same start time (20 min) is enough; `SportWatch` looks only at the time window of a game. Favorite keys (`SportData.norm`) unchanged. JVM `SportMatchLogicTest` 8/8; `SportSlotsTest` 3/3 and existing `SportLogicTest` 2/2 (run with a small `Item` stub, Models.kt needs Android); behaviour check 0 missing (new B-040). Not built, not device tested. Next: maintainer runs the 8 steps in the task file. Next free task ID: T-102.

Last update: 2026-12-01, T-097 to T-100 on branch `claude/vibrant-maxwell-i5k4ic` (after T-096). T-097: picking "Weak device" by hand switches Movies/Series to the grid. T-098: "Playlist" pill on the Movies/Series categories page (`catReqFor`). T-099: the same movie or series in several languages is one card (`LangMergeLogic`, `LangVersions`); other languages on the detail page; playback never switches language by itself; "Combine seasons" was already on for new installs (unchanged). T-100: live reload status in Settings > Playlists and Diagnostics (`PlaylistLoadInline`). Open question: remove the duplicate "Reload playlist" button in Diagnostics (maintainer decides). JVM tests 31/31 of the touched logic classes; behaviour check 0 missing (new B-036..B-039); protected check clean; no new UI text. Not built, not device tested. Next: maintainer runs the test steps in the four task files. Next free task ID: T-101.

Last update: 2026-12-01, T-096 (`docs/tasks/T-096-calm-background-and-recomposition.md`), branch `claude/vibrant-maxwell-i5k4ic` from `dev` dfced13. Maintainer asked for a smoother app (four points in one go, device test afterwards). Done: background work waits while keys are pressed (`Calm`, `CalmLogic`): genre detection pauses (at most 30 s per batch), fewer requests at once on weak devices; home takes new genre data over only after 8 s without a key; start jobs in a fixed order (`StartupLogic.ORDER`), each waiting for a calm moment; guide download waits when a stored guide is shown. Less recomposition: focus border drawn (`drawnBorder`), `derivedStateOf` for `Classifier.version` in Browse and category tiles, skeleton pulse as layer opacity, zap list remembered. Point 3 (stored guide) was already done by T-093. Not done: keys for lazy lists (scroll anchoring would change B-001 behaviour). JVM tests 16/16 (`CalmLogicTest`, `StartupLogicTest`, `BgWorkLogicTest`); behaviour check 67 markers, 0 missing (new B-035); protected check clean. Not built, not device tested. No new UI text. Next: maintainer builds and runs the 12 steps in the task file. Next free task ID: T-097.

Last update: 2026-12-01, T-095 (`docs/tasks/T-095-crash-after-playlist-load-1.5.3.md`): 1.5.3 closes after the playlist load (Reddit report, "Unsupported concurrent change during composition"). Cause: `Diag.history` written by the playlist load (IO thread) and by the download engine started during sidebar composition. Fix: `Diag` writes on the main thread only; `DownloadStore.hasAny` starts the engine after the frame. Also affects `dev`. Not built, not device tested. Next: CI, device test, then a 1.5.4 hotfix release (maintainer decides). Next free task ID: T-096.

Last update: 2026-11-30, T-094 (`docs/tasks/T-094-app-audit-skill.md`): skill `/app-audit` added (staged full audit, text by the maintainer). No app code changed. Next: run `/app-audit` in a new chat after the T-093 pull request is merged into `dev` (stage 0, inventory). Next free task ID: T-095.

Last update: 2026-11-30, T-093 (`docs/tasks/T-093-start-speed-and-live-stability.md`), branch `claude/inspiring-galileo-ae2ti8` from `dev` 77bc472. Maintainer asked for a faster and steadier start, instant screens and Live TV without drop-outs. Done: stored TV guide (no download at every start, `EpgCacheLogic`), TMDB metadata index read at the start (`MetaRepo.indexReady`), background work at lower priority and after the playlist refresh (`BgWork`, `awaitListIdle`), error guard on background scopes (no app crash, also OOM in the guide parser), quiet and endless live recovery (`LiveRecoverLogic`), screens visible from the first frame, Drive token check off the main thread. JVM tests: 683/683 of the 110 runnable classes (new: EpgCacheLogicTest, LiveRecoverLogicTest, BgWorkLogicTest); `BgWork` compiled and run on the JVM with an Android stub jar; syntax check of the changed files without errors; behaviour check 61 markers, 0 missing (new B-031, B-032, B-033). Not built, not device tested. Next: maintainer builds and runs the 12 steps in the task file. Release blocker: no new UI text was added (status texts reuse existing rows). Next free task ID: T-094.

Last update: 2026-11-30, T-092 (`docs/tasks/T-092-pre-release-check-skill.md`): `/pre-release-check` skill and `.claude/scripts/pre-release-check.py` (read only). Checks translations of new texts, signing digests, documentation, menu paths in the notes, behaviour register. Open decision for the maintainer: the published 1.5.1 APK is signed with the Android debug key, and no project key digest is recorded yet (`docs/RELEASE.md`). Next free task ID: T-093.
Last update: 2026-11-30, T-091 (`docs/tasks/T-091-doc-sync.md`): documentation brought in line with the code (version 1.5.3 in `FEATURES.md`, measured sizes in `TECH-DEBT.md`, next task ID in this file). No code changed. Behaviour check run; no entry touched.
Earlier entry, 2026-11-30, T-082 (`docs/tasks/T-082-open-issues-triage.md`). All 28 open issues checked against the code on `main` 1.5.2. Nine have a fix in the code that is not device tested (#152, #67, #109, #112, #125, #10, #25, #145, #151), one needs a check (#96, #27). Seven need a maintainer decision (#69 security, #68 CI, #129, #131, #130, #118, plus the feature plans in section C). Nothing closed or commented on GitHub. Next: maintainer answers the questions in T-082 section B; device test steps 2 to 7 in the file. Next free task ID: T-083.
Last update: 2026-11-25 (T-067 missing content and EPG matching, T-068 playlist switch and parser speed). Read `CLAUDE.md` first, then this file.
Last update: 2026-11-23 (T-051 to T-054, analysis and plans for four user issues). Read `CLAUDE.md` first, then this file.
Last update: 2026-11-23 (T-051 stage 3, fixes after the test build). Read `CLAUDE.md` first, then this file.

The former log is kept unchanged in `docs/tasks/WORK_STATE-history.md`. Do not add new entries there.

## Current task

T-079 (`docs/tasks/T-079-browse-header-card.md`): header card on the Movies and Series screens, test branch. Not built, not device tested.
Last update: 2026-11-30 (T-086). Finished downloads are kept in the app's own list (`DoneListLogic.kt`, key `done_list` in `ipvio_vod`), so they survive an engine restart. Engine state 3 with 0 known downloads was seen in the log; not explained yet. Not device tested. Release blocker still open: translations (see above).

RELEASE BLOCKER (maintainer, 30 Nov 2026): before any release, every new text in the code is translated into all dictionary languages. Not allowed: English copies or German text in other languages. Affected so far: DictT082 and DictT083 (English is copied into the other columns), and every new text of T-085 in DownloadUi.kt and SettingsHub.kt. Check with the dictionary check before the release.

Last update: 2026-11-28. Branch `claude/bold-dirac-dsl4fq`. Maintainer approved T-082 (`docs/tasks/T-082-edit-main-server-and-phone-edit.md`): the main server (address, Xtream login) can be changed in the playlist edit window; settings move to the new address after the new address loads (`PlaylistStore.replaceAddress`). New phone page `/edit` and `/edit/save` (4-digit code only, maintainer decision) and the button "Edit with phone" next to "Add another playlist", "Reload active playlist" and "Reload playlist from scratch". New files `PhoneEditLogic.kt`, `PhoneEdit.kt`, `DictT082.kt`, test `PhoneEditLogicTest.kt`. Also in this session: focus-scroll off on movie and series detail pages (B-007), category return without jump (B-001), settings Down at the end stops while held (B-014). Checks: `PhoneEditLogicTest` 10/10; behaviour check 41 markers, 0 missing; syntax check of the changed Android files without parse errors. Not built, not device tested. Next: maintainer builds and runs B-021 and B-022 test steps; phone page texts are English only.
Last update: 2026-11-30. T-090 (`docs/tasks/T-090-trakt-sign-in-robustness.md`), branch `claude/busy-wright-a03ot6`: two users get "The sign-in was not accepted" on the Trakt phone sign-in, the maintainer does not. Cause not found in the code. Built a more robust sign-in (attempt stays open after a failed try, double send answers OK, tolerant paste, one text per reason, log lines with the HTTP status, "Try again" link). Changed: `TraktLogic.kt`, `TraktSignIn.kt`, `TraktAuth.kt`, `PhoneImport.kt`, `TraktLogicTest.kt`, CHANGELOG, behaviour register B-030. JVM `TraktLogicTest` 17/17. Not built, not device tested. Next: maintainer builds, runs the 6 steps, tests with a second Trakt account, asks the two users for the "Trakt sign-in" log lines. The branch is based on `main`; `dev` already has T-079..T-086 and B-027, so IDs T-090 and B-030 were chosen to avoid a clash.

Last update: 2026-11-26, fourth round. T-070 (`docs/tasks/T-070-device-performance-setting.md`): setting "Device performance" (Automatic / Weak device / Strong device) in Settings > General, maintainer's choices recorded in the task file. New files `DevicePerfLogic.kt`, `DevicePerf.kt`, `DictT070.kt`; `Look.motion` is now the level in use (stored choice `Look.motionChoice`, same key). New key `device_perf` in `ipvio_general`. JVM tests 15/15 (with T-069d/e). Not built, not device tested. Next: maintainer runs the 7 steps in the task file.

Last update: 2026-11-26. Branch `claude/nifty-pasteur-ubd26z` (from `dev` bc952a1). Maintainer's request: start, screen changes and scrolling as fast and smooth as possible without breaking anything.

- T-069 (`docs/tasks/T-069-screen-open-and-start-speed.md`): programme search off the main thread and without a map of the whole playlist; Live TV, its start view, the player's channel list, title lists (language choices) and category pages reuse the work of the last visit (`ScreenCacheLogic.kt`, `LastResults`); search index 3 s after the list is shown; 18 more settings files opened in parallel at start. New caches are emptied by `ScreenCaches.clear()` on low memory and on every playlist change.
- Changed files: `ScreenCacheLogic.kt` (new), `SearchScreen.kt`, `LiveTab.kt`, `PlayerLive.kt`, `BrowseScreen.kt`, `CategoriesScreen.kt`, `MainActivity.kt`, `StartupLogic.kt`, `Profiles.kt`, `Mem.kt`; test `ScreenCacheLogicTest.kt` (new); docs `CHANGELOG.md`, `docs/TESTING.md`, this file.
- Checks: `ScreenCacheLogicTest` + `StartupLogicTest` 10/10 (Kotlin 2.0.21 compiler bundled with Gradle 8.14.3, JUnit 4.13.2); syntax check of the 10 changed Kotlin files: no syntax errors. Not run: Gradle, type check of Android files, device test, measurements.
- 26 Nov, second round (maintainer asked to work on points 2 and 3 of the open decisions): T-069b home screen kept composed, hidden and not laid out, under a detail or person page (`HomeKeepLogic`, `KeepAliveBox` in `MainActivity`, `hidden` in `HomeScreen`, `FocusReturn` in `Nav.kt`; rollback `HomeKeepLogic.ENABLED = false`); tile images and "Because you watched" kept for the next build (`HomeLookCache`). T-069c movie source index for Play (`MovieSourcesLogic.kt`, `Sources` in `Playback.kt`). JVM tests 17/17 (`HomeKeepLogicTest`, `MovieSourcesLogicTest`, `ScreenCacheLogicTest`, `StartupLogicTest`); syntax check without errors.
- Highest risk: D-pad focus with the hidden home screen (test steps 11 to 16 in the task file). Not built, not device tested.
- 26 Nov, third round (maintainer: start with points 3 and 4 of the second idea list): T-069d fade-in 160/110 ms (before 380/220), scrolling 200/260 ms (before 280/380), `focusSoon` instead of fixed focus waits on the navigation path, Live TV panels follow sooner; T-069e start buffer 1.0/1.25/1.5 s (before 1.5/2/2.5 s), automatic buffer steps down after 5 clean playbacks (`BufferLogic.afterPlayback`, new key `buf_clean` in `ipvio_settings`, `PlayerScreen` reports each playback). JVM tests 7/7 (`MotionTimingTest`, `BufferRelaxTest`); syntax check without errors.
- Still open: Drive token decryption at start; idea list items 1 (prefetch series episodes), 5 (start snapshot), 6 (parallel home data), 7 (image prefetch), 8 (recorded baseline profile), 9 (jank counter); hint text of the buffer setting (new dictionary rows).
- Next: maintainer builds, runs the 26 device test steps in the task file, sends the "Start:" and "Opened …: N ms" lines from Settings > Diagnostics > Log.

Earlier entry, 2026-11-25:

Last update: 2026-11-25. Branch `claude/modest-johnson-415uuv` (from `main` f6270c3). Maintainer's priorities: 1. users see fewer channels, movies and series than the provider sends, and EPG matching; 2. speed (start, screen changes, playlist switch without loading screen).

- T-067 (`docs/tasks/T-067-missing-content-and-epg-matching.md`): same-name series no longer merged (first keeps its ID), partial Xtream `get.php` lists loaded through the API, load report in Settings > Diagnostics > Log, XMLTV matching by normalized ID and channel name.
- T-068 (`docs/tasks/T-068-instant-playlist-switch-and-parser-speed.md`): playlist switch keeps the screen when memory allows; parser about 30 % faster on the JVM.
- Checks: 491/491 tests of the 75 JVM-runnable test classes (Kotlin 2.0.21 compiler downloaded into the scratchpad, JUnit 4.13.2). Not run: Gradle, device. Android files not compiled here.
- Next: maintainer builds and runs the test steps in both task files; sends the "list has N entries" and "Playlist switch … ms" lines from the diagnostics log. Speed work after that only from device measurements ("Opened …: N ms" lines, T-056).
- ID note: T-055 to T-066 were taken by branch `claude/exciting-johnson-9gi5zn`; this work was renumbered from T-058/T-059 to T-067/T-068 on 25 Nov 2026.

Last update: 2026-11-23. Four user issues (Fire TV) analysed, no app code changed, plans only:

Last update: 2026-11-24 (issue review, branch `claude/exciting-johnson-9gi5zn`). Done: T-055 (#152, same cause as #67): a tap on a Live TV category or on "Search channels" now sets the category (`LiveTab.kt`, 2 lines). Not built, not device tested. Findings, no code change:
- **PR #40 and #70 (fork `browanoncoder`) were closed on 16 Nov without a merge.** Their issue comments say "fixed" for #67, #10, #25, #28, but `CuelessMkvExtractor`, `TapSeekLogic` and `MkvSeekLogic` do not exist in the code. #10 (MKV without Cues) and #25 (tap-to-seek) are therefore still open in the code. Porting touches the player core: needs approval (CLAUDE.md section 6).
- #109 is already fixed in the code (`HomeScreen.kt`, commits `fc824dc`, `494f00d`); close after a device check.
- #112 (playlist vanishes): `Secrets.key()` swallows every exception, so a short keystore failure at start looks like an empty list. T-027 only stops overwriting the unreadable list. Needs logcat from the Fire TV and approval for a storage change.
- No code yet for #125, #27, #23, #145, #131, #130, #151, #84, #146, #118 (a reply is enough).
- Done after that (branch `claude/exciting-johnson-9gi5zn`, all not built, not device tested):
  - T-056 (#112): `Secrets.key()` never replaces an existing key alias (`SecretsLogic`, 3/3 JVM tests); the empty home screen says when the saved playlist cannot be read (`PlaylistStore.unreadable`, row in `DictEn1`, 5/5).
  - T-057 (#130): alert delay options up to 120 s. The switch and delay already existed (Settings > Sports Hub). Per-team switch not done.
  - T-058 (#125): the home row "Recently added" uses the added date like the page (`RecentSortLogic.newestN`, 6/6).
  - T-059 (#27): the Genre pill shows the opened genre category. Switching category through the pill is not done.
  - Syntax check of the changed Kotlin files with the compiler bundled in Gradle: no syntax errors (no Android classes here, so no type check).
  - T-060 (#10, #25): ported from the closed PR #40: MKV seeking without Cues (`CuelessMkvExtractor`, `MkvSeekLogic`) and tap-to-seek on the timeline (`TapSeekLogic`); 10/10 JVM tests. Touches `PlayerScreen.kt`: needs a review. Only these two parts of #40 were taken over.
  - #131: no code change. On Live TV Left opens the channel list by design; Left/Right seeking is for movies and episodes. Decision for the maintainer.
  - T-061: search with the filter "Persons": Down reaches the people results (`firstKey` fallback "pe"). Not device tested.
  - T-062: implemented after the maintainer's decisions (24 Nov): fewer Live TV player buttons, rewind/forward buttons (seek step; archive for catch-up channels, buffer otherwise), own button list in Settings > Live TV (`ipvio_playerbtns`, in the backup). 11/11 JVM tests. Touches `PlayerScreen.kt`: needs a review. Several points are unverified on a device (see the file).
  - T-063 (#96): switch "Genre categories in Live TV" (Settings > Live TV, key `genres` in `ipvio_livetv`, default on). 3/3 JVM tests. Movies and Series already have "Automatic genres" (off by default).
  - T-064 (#145): M3U categories from `tvg-group`, other letter case, single quotes and `#EXTGRP:` lines (`M3uGroupLogic`, 6/6; parser tests 8/8). Cause not confirmed; Xtream/Stalker unchanged. Question for the reporter drafted in the file, not posted.
  - T-065 (#151): option "Combine seasons" (Settings > Playlists > Series, default off): Xtream series that a provider lists season by season become one series (`SeasonMergeLogic`, pseudo code `~merge` in the hidden set, `lazyParts`, `LazySeries`). Changes the series id while on. 26 JVM tests. Touches the IPTV core: needs a review. The reporter's provider type is unknown (hypothesis).
  - T-066 (#146): option "Tunneled playback (Live TV)" (Settings > Player > Source & quality, key `tunneling` in `ipvio_playback`, default off; `TunnelingLogic`; `applyTunneling()` in `PlayerScreen.kt`). Media3 API not compiled here. Needs a review and a device test.
  - #84: no code change. One sentence and a screenshot ("can't play series"); the maintainer asked on 22 Nov whether it works now, no answer. Needs the provider type and what is shown.
  - 25 Nov: replies posted on every open issue except #110 (28 comments, "update coming soon" where a fix is in the branch). Still no fix and no cause: #73 (memory estimate for a large Xtream list, persists on 1.4.9), #104/#84 (Strong8K: episodes of Xtream series do not show; look at `XtreamApi.walkEpisodes` / `episodeList` next), #108 (Connection lost). Open statements to check: #129 says the Play Protect review will be looked at.
  - 25 Nov (earlier): comment drafts for 15 issues in `docs/tasks/ISSUE-COMMENTS-2026-11-25.md` (not posted); device test plan in `docs/tasks/DEVICE-TEST-PLAN-2026-11-25.md`. 518 JVM tests ran green (15 test files need Android and were not run). English check: no German text in docs.
  - Comments posted on #131 and #118 (24 Nov 2026) as dictated by the maintainer.
- Open: #118 can be answered (the per-playlist reload button exists since 1.4.5); #131 not analysed; #130, #67, #109 can be closed after a device check.
- Next: maintainer decides on the PR #40 port (#10, #25) and tests T-055 to T-059 on the device.

Earlier entry, 2026-11-23. Four user issues (Fire TV) analysed, no app code changed, plans only:

- T-051 sound of the previous channel keeps playing: not reproduced, candidates listed (`docs/tasks/T-051-audio-after-channel-change.md`).
- T-052 setting for Up/Down in Live TV: plan, default proposed = current behaviour, maintainer decides (`docs/tasks/T-052-live-up-down-setting.md`).
- T-053 "Because you watched" row empty: needs playlist size and TMDB check from the user (`docs/tasks/T-053-because-you-watched.md`).
- T-054 Fire TV freeze while zapping: highest priority. Suspect is the per-channel 512 MB live buffer when zapping fast (unverified). Test steps for the maintainer in the file (`docs/tasks/T-054-freeze-when-zapping-history.md`).

Next: maintainer runs the T-054 test steps and answers the questions in T-051 and T-053. Then approve plans for the code changes (protected player core, CLAUDE.md section 5). Not built, not device tested.
T-051 stage 3 (branch `claude/adoring-noether-pf4asf`, based on `test/combined-2026-11-23`): fixes for the maintainer's test build of 23 Nov 2026 (missing movies on Xtream, playlist menu, edit window focus and scrolling, search layout). Details and test steps in `docs/tasks/T-051-section-playlists.md`, section "Stage 3". JVM tests 34/34 (run here with the compiler bundled in Gradle). Not built with Gradle, not device tested. Search screen rebuilt from the sketch uploaded in the chat (see `docs/tasks/T-051-search-handoff.md`, third round). **Open:** compare the search screen with the sketch on the device; confirm on the device whether the missing movies were the Xtream `get.php` case.


T-036 (done, committed `dd4c17a`): this file, the archive, `/start`, `/new-task`. Task file `docs/tasks/T-036-workflow-state-and-commands.md`.

T-037 (done, commit `5cdea91`): `/protected-check` and the release-notes skill, each with a check script in `.claude/scripts/`. Task file `docs/tasks/T-037-protected-check-release-notes.md`.

T-038 (done, in the branch commit after `5cdea91`): `/english-check`, report only, with `.claude/scripts/english-check.sh`. Task file `docs/tasks/T-038-english-check.md`. T-039 (done, in the branch commit after `7778f0f`): inventory of German text outside `Dict*.kt`, report `docs/quality/german-strings-2026-11-22.md`. About 700 lines outside the translation keys, by word-list estimate. T-040 (done, in the branch commit after `fff53a8`): option C of T-039 — 21 docs and the archive translated to the English dictionary labels. T-041 (stage 1 of option A, in the branch commit after `9638dba`): 16 English rows in `DictEn1.kt`, registered in `Lang.kt`, JVM test `DictEn1Test`, CHANGELOG entry. Not built, not device tested. T-042 (stage 2a, same branch, after the T-041 commit): 9 English patterns in `DictEn2.kt`, test `DictEn2Test`. T-043 (measurement, no code change): the lookup already covers nouns in templates and name-value fragments. Lookup port in `.claude/scripts/i18n-lookup.py`. T-044 (same branch): 2 rows for Stalker portal messages (`DictEn3.kt`), test `DictEn3Test`. T-045 (decided 22 Nov 2026, in the branch): `DictW` and `DictPlW` registered in `Lang.kt`, existing rows keep priority; no existing English value changes. Not built, not device tested. Decisions (22 Nov 2026): fallback for other languages stays English; the 7 CHANGELOG lines in released sections stay unchanged (section 18). T-046 (stage 3, in the branch): the 27 English-only rows are translated into 10 languages (drafted, not reviewed by a native speaker). Open: native review, build and device test of T-041 to T-046., and whether other languages should keep German as the fallback for new rows (currently English). And 7 CHANGELOG lines in released sections (section 18). No app code changed.

T-047 (faster start, branch `claude/pensive-galileo-i3tza8`): language dictionary parsed in a background thread, thread-safe `Lang` load, silent refresh 4 s and catch-up 5 s after the stored list is shown. Task file `docs/tasks/T-047-first-start-speed.md`. JVM tests ran (18/18). Not built with Gradle, not device tested, nothing measured. Next: maintainer builds, runs the steps in the task file, compares start time.

T-048a (playlist edit window, same branch): row with Reload + Edit, window with Apply/Cancel, Reload of other lists in the background. Task file `docs/tasks/T-048-playlist-manage-page.md`. T-048b (refresh plan per playlist) is in the same branch: new file `ipvio_plrefresh` (not in the backup, open decision), worker and start use the plan of each list. JVM tests 37/37. Not built, not device tested. Next: maintainer builds and runs the steps in the task file.

T-049 (sports alert jump, Sports Hub settings page, 26 more competitions off by default, own DNS) is in the same branch, see `docs/tasks/T-049-sports-vpn-dns-trakt-batch.md`. VPN and Trakt are not started. JVM tests 67/67, not built, not device tested.

Release 1.4.8 (versionCode 14) prepared on 22 Nov 2026 at the maintainer's request ("GO"): version bump, CHANGELOG section, `docs/release-notes/v1.4.8.md`, in-app What's new. **Open: Trakt** (T-049g, needs the maintainer's Trakt API app: client ID and secret; plan T-031). Not device tested.

## Release state (from git log, 2026-11-22)

- Latest release: **1.4.7** (`versionCode` 13), merged into `main` (PR #144, merge `ef3d17e`) and `dev` (PR #143, merge `09fcc2a`). Release notes: `docs/release-notes/v1.4.7.md`.
- Releases since the old log: 1.4.5 (category scrolling, Sublists page removed, T-034 performance), 1.4.6 (settings tabs, Reload button per playlist, refresh translation, Live TV addresses without `/live/`), 1.4.7 (Live TV playback over agreed http, instant playlist switch from memory, English diagnostics).
- The CHANGELOG marks these changes as "Not device tested yet". Device results are not recorded in the repository.

## Open device tests and decisions

The full list with test steps is in `docs/tasks/WORK_STATE-history.md`, section "Open problems". Its status is from 21 Nov 2026 and is not re-verified. Main items:

- Playlist mode switch, demo mode, favorites reorder (T-014/T-018), settings reset: device tests were pending in the old log.
- T-024 (R8 over the whole app): not built, not device tested when last recorded. Rollback is `enable = false`.
- T-015 (update check), T-014 (first-start update card), T-026 (playlist cache), T-028 (private categories), T-033 (stream info): device tests pending.
- T-006 and T-009 (backup): device checks pending.
- Maintainer decisions open: PR #40 (conflicts with `main`), T-010 and T-012 (Stalker, against on-demand loading), `ipvio_plmode` in the backup, T-004 (quality baseline: ktlint, detekt, Lint on the maintainer's machine), removal of the sublist load filter in the IPTV core (needs its own approval).

## Task IDs

- Highest ID in `docs/tasks/`: T-093 (checked 2026-11-30). **Next free ID: T-107** (use `/new-task`, which checks this).
- IDs used by more than one file: T-009, T-014, T-026, T-027, T-032. The files are not renamed here, because the old log and other task files refer to them by name. Renaming needs a decision.

## Conventions

- One branch and one PR per change, into `dev`. Merge into `main` only through release PRs (`CLAUDE.md` section 16).
- Protected areas (`CLAUDE.md` section 5) and approval list (section 6) apply before any change.
- The assistant cannot run Gradle or test on a device. Every change ends with test steps for the maintainer.

## Fork note (morphin88/IPVIO-Stream)

Branch `feature/bg-subtitles-1.5.1` = upstream `v1.5.1` + Bulgarian subtitles (subsunacs.net, subs.sab.bz; automatic search at playback start; notices on the player). Merge conflicts resolved in `SubSearch.kt` and `SubSearchLogic.kt` (`Hit` has both `pack` and `fps`). Checks that ran: see the task report. **Not run:** Gradle build locally (CI builds it), device test.

**Automatic upstream sync (fork):** branch `bg` is the maintained line. `.github/workflows/sync-upstream.yml` checks Emrodev/IPVIO-Stream for a new release every day, merges the tag into `bg`, runs the unit tests, builds the release APK, pushes and publishes a release `<tag>-bg` with the APK. A merge conflict or a failing build opens an issue and pushes nothing. Without the secrets `FORK_KEYSTORE_B64` and `FORK_KEYSTORE_PASSWORD` the APK is signed with a temporary key.
## T-109 update (tiles, default on)
- Done: step 2 as tiles sorted by entries, folder tiles (OK opens, OK held toggles), `choose_content` default on for fresh installs. Texts updated in `DictT109.kt`. Not device tested; CI build pending.

**Sync fix (8 Dec 2026):** `sync-upstream.yml` now settles the two harmless conflicts itself (workflow files: fork version kept; `docs/tasks/WORK_STATE.md` and `CHANGELOG.md`: both sides kept). Before, upstream v1.5.6 stopped the merge on `build.yml` and `WORK_STATE.md`. v1.5.6 was merged into `bg` by hand. GitHub Actions was found switched off for the fork, so no scheduled sync ran; it has to be switched on in the repository settings.
## HANDOFF 2026-12-09 - issue batch (issues from the list, one session per issue)

Rules kept: no push to `dev` or `main`, no PR, no comments or closing on GitHub. Each issue on `claude/issue-N` from `origin/dev`.

| Issue | Outcome | Branch / commit | Task / entry |
|---|---|---|---|
| #241 | fixed (option A), not device tested | `claude/issue-241` 0cbf3bf | T-161, B-139 updated |
| #242 | existing fix `734e174`, check only, to device test | `claude/issue-242` | not re-implemented |
| #185 | analysis, waiting for a sample VOD line | `claude/issue-185` | T-162 |
| #190 | plan only (approval needed) | `claude/issue-190` | T-163 |
| #210 | implemented, not compiled, translations missing | `claude/issue-210` 59bb9a8 / 7eed389 | T-164, B-156 |
| #211 | already on dev (ar-SA requested), no change | none | none |
| #216 | fixed, not compiled | `claude/issue-216` c75ee24 | T-165, B-157 |
| #217 | analysis, needs diagnostics log | `claude/issue-217` | T-166 |
| #219 | analysis, decision needed (A/B/C) | `claude/issue-219` | T-167 |
| #221 | plan, decided: option B, default off, no code before player plan approval | `claude/issue-221` | T-168 |

Next IDs: T-169, B-158. Still open from the list: #226, #227, #232, #233, #239, #243, #246, #248, #255 (in this order). #241 and #242 wait for the maintainer's device test. Overlap check before the big test branch: `CHANGELOG.md` and `docs/BEHAVIOUR-REGISTER.md` are touched by every issue branch (conflicts expected there, not in code).

## UPDATE - issue #241, task T-161 (branch `claude/issue-241` from `dev`)

Option A implemented: `DetailScreen.kt` sets `FocusScrollMode.off` for the embedded detail too. CHANGELOG line, B-139 updated, `docs/tasks/T-161-issue-241-embedded-detail-jitter.md`. Checks: behaviour-check 359 markers, 0 missing; protected-check no change; ui-check no new deviation. Not compiled, not device tested. Next: maintainer device test of B-139 steps; issue stays open until the maintainer confirms.

## HANDOFF 2026-12-10 - issue pass on `claude/issue-68-release-provenance`

Everything is in `docs/tasks/RECAP-2026-12-10.md` (code changes, decisions, release blockers, reply drafts). Branch from `dev` at `470c8d6`, 33 commits, T-184 to T-207, B-186 to B-200. Not compiled, no tests run, no device test. No PR, no comment, nothing closed. Next step: Gradle build and tests, device tests of B-186 to B-200, translations, merge into `dev` (resolve CHANGELOG and register conflicts), then the replies to the reporters.

## UPDATE - T-275i Discover redesign (working tree, not committed)
- Maintainer approved: no genre detection button, fixed TMDB genre ids, full layout critique and redesign.
- Done in code (see `docs/tasks/T-275i-discover-redesign.md`): genre row in the picker, "More like this" keeps cards and uses a genre fallback,
  actions hint and suggestions heading, DictT275 rows, tests, CHANGELOG, B-360.
- Checks: behaviour-check 2 missing markers in SettingsTabs.kt (pre-existing, not touched); ui-check 0 over baseline; JVM tests not run here.
- Open: device test; not committed (commit only on request).

## UPDATE - T-380 series page on TV, two columns (working tree)
- Maintainer approved implementation (screenshot of the current page, "no button may be missing"). Plan and risks: `docs/tasks/T-380-series-page-two-columns.md`; draft: `docs/design/series-detail-sketch*.png`.
- Done: `DetailScreen.kt` (two columns on TV only, buttons moved into lambdas, second row behind "Show more", compact episode rows, season chips), `DetailTouchLogic.twoColumn` + test, B-433, CHANGELOG, TESTING T243.
- Checks: behaviour-check 0 missing; ui-check 0 over baseline; protected-check no change; brace balance only. Not compiled, JVM test not run, not device tested.
- Open: compile in Android Studio, device test of B-433 (focus order season chips and episodes, trailer, long seasons); cast and similar rows are now in the left column (compact); check on the device that everything fits on one screen. Pushed to dev (e86e1b92); the cast change follows.

## UPDATE 2026-12-27 - T-659 categories page lost a further playlist, branch `claude/great-allen-tbl945`

- A rebuilt categories page was forgotten on leaving it; the request now carries what it was built from. B-987, TESTING T538.
  4,847 tests, 0 failed. No row for `docs/WEBSITE.md` (no page affected). **Not device tested.** Next: steps of the task file.
- Next free: T-662, B-990, TESTING T541.

## UPDATE 2026-12-29 - T-732 categories page takes over new genres, branch `claude/t-732-live-categories`

- Done: the open page and "New info" in a title list read again (B-1144, TESTING T732). 5,108 JVM tests, 0 failed, 3 skipped.
  No row for `docs/WEBSITE.md`: no page describes this. **Not device tested**; steps in the task file.
- Next: T-733 (TV guide, archive and search load again when a new guide is there) on its own branch from `dev`.
- T-730/T-731 are on `claude/great-gauss-bo4jx5`, T-713 to T-729 in pull request #652. Next free: T-734, B-1146.

## UPDATE 2026-12-29 - T-733 pages take over a guide that arrives later, branch `claude/t-733-guide-refresh`

- Done: TV guide, archive (page and player) and search read again when a new guide is there (B-1145, TESTING T733).
  5,105 JVM tests, 0 failed, 3 skipped. No row for `docs/WEBSITE.md`: no page describes this. **Not device tested**; steps in the task file.
- T-732 (categories page) is on `claude/t-732-live-categories`, T-730/T-731 on `claude/great-gauss-bo4jx5`, T-713 to T-729 in pull request #652.
  All of them add lines to the same documents: keep both sides when merging. Next free: T-734, B-1146.
