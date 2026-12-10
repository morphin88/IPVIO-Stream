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
