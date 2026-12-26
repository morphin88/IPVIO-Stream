# Stage 22: summary of the open findings

Written 2026-12-24 on `audit/night-2026-12-24`. Documents only: no code change, no build, no tests. "Open" = no merged task, not in the plans
of T-564, not in "Left for the maintainer" in `AUDIT-STATE.md`. Matched by finding ID against the task files of T-540 to T-596, then the open
rows read. Medium and high ones were checked against the code with targeted reads; low ones were **not** checked again. Nothing device tested.
A file:line is in the stage file of the finding (`docs/audit/stage-<N>-*.md`; `S8-...` = stage 8, `W-...` = stage 20). Severity: H, M, L.

**After the merge of `dev` (`d04ab02f`, pull request 514):** no finding listed below was closed by it. Two findings left out of this list
because they belonged to pull request 506 are still open: **S2-17** (M: a login that is known to work through the API still ends at 401 or
403 without trying the list, and the refusal is still recognised by its message text in one place) and **S6-10** (M, **unverified**: a movie,
episode or catch-up show ends at the first 401 or 403). Neither has a task number yet.

## Tasks (B = task number + 280, TESTING = task number - 120)

Numbers checked: `dev` ends at T-532, the open pull requests use up to T-462 and no B-877 or T477 or later. No two tasks share a file.
A task that finds a fault in a file of another task reports it and does not change that file.

### Crashes and lost data

**T-597 Playlist store and playlist forms** (B-877, T477): `PlaylistStore.kt`, `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt`, `PhoneEdit.kt`,
`ImportFiles.kt`, `ContentChoiceStore.kt`, `ContentChoiceLogic.kt`, `PlaylistMode.kt`, `PlaylistRefresh.kt`
- S16-13 M: "Add" with a saved address deletes its backup servers and sets its identifier back.
- S16-14 M: a new address of a playlist loses the content choice; categories left out come back.
- S16-15 M: a login file on a list that is not the main one shows its titles under the name of the main list.
- S15-05 M: content types and a new address saved together on the phone: the address is refused, the phone says "Saved".
- S16-19 L: the edit window is opened by position; a deletion from the phone swaps the playlist in it. Fix inside `PlaylistEditDialog.kt`.
- S16-18 L: files copied into `imports` by a cancelled or failed load stay for good.
- S16-20 L: after an interrupted entry the form forgets the box model and the identifier choice.
- S16-21 L: two regular expressions are built for every category name on the main thread.
- From T-580, L: with little memory `reapplyLanguages` empties the screen but keeps the titles in memory.
- S21-09 (part) L: the formula of the stored playlist settings key stands three times; the result must stay the same.
- S21-08 (part) L: unused functions in `PlaylistStore.kt`.

**T-598 Settings pages** (B-878, T478): `SettingsHub.kt`, `General.kt`, `SettingsReset.kt`, `SettingsResetLogic.kt`, `Look.kt`, `ThemeMath.kt`
- S14-01 M: Memory > "Clear" on the playlist cache deletes the open playlist database.
- S14-02 M: in the database mode the category and ignore tabs see only the titles in memory; older categories cannot be hidden.
- S14-03 M: a category switch list is composed all at once, and again at every OK.
- S14-05 L: "Reset" on Design sets another background than the default.
- S14-06 L: buttons that remove themselves lose the cursor.
- S14-08 L: the first letter of the settings search parses the English dictionary on the main thread.
- S14-09 L: the Diagnostics report is built while composing.
- S14-10 L: the accent colour of own themes is computed at every read.
- S14-11 L: "Start channel" stays missing when the page opened before the list was there.
- S14-12 L: "App language" shows the old language right after a choice.
- S1-10 L: the report shows "screen kept on: off" as on (compares with other words than are stored).
- S11-24 (rest) L: the MDBList key is decrypted on the main thread in `SettingsHub.kt`.
- S4-13 (part) M: `SettingsHub.kt` does not send the identifier chosen for the playlist.
- S21-08 (part) L: unused `General.FIT_STEPS`.

### Wrong behaviour and lost cursor

**T-599 Portal login and link** (B-879, T479): `StalkerApi.kt`, `StalkerLink.kt`, `StalkerLogic.kt`. Playlist source core: contained fixes with tests.
- S4-06 M: two callers can log in at once and end each other's token; a cancelled request goes on.
- S4-07 M: a live channel ignores "429" or "limit" and asks again at once.
- S4-11 M: the whole channel answer is read into one text and one JSON tree (memory, large portals).
- S4-17 L: a list read page by page ends at 800 pages without a note.
- S21-08 (part) L: unused `StalkerLogic.X_UA`.

**T-600 Guide data, identifier, reminders** (B-880, T480): `Epg.kt`, `EpgFull.kt`, `Live.kt`, `ProviderInfo.kt`, `Catchup.kt`, `PlaylistExpiry.kt`
- S4-13 (rest) M: guide, catch-up and account requests of another shown playlist send the active playlist's identifier (`ProviderCallLogic.playlistOf` fits).
- S4-22 L: the subscription reminder counts as sent without the notification permission.
- S8-27 L: a reminder due while the app is in front sets the alarm to now again and again.
- S8-22 L: a pattern pass over all entries after each guide publish, for a log line.
- S8-30 L: the guide cache limits channels, not shows (limit by number only; texts are not shortened).
- S21-08 (part) L: unused day label functions and `Xmltv.forChannel`.

**T-601 Windows and cursor** (B-881, T481): `RemoteUi.kt`, `EpgPicker.kt`, `LiveTab.kt`, `LiveQuality.kt`, `Profiles.kt`, `PlayerLive.kt`,
`PlayerGuide.kt`, `LiveTimeshift.kt`, `HomeScreen.kt`, `HomeParts.kt`
- S19-02 M: four windows do not hold the cursor; OK acts on what is behind them.
- S19-03 M: closing them leaves the cursor in the menu.
- From T-590, L: the reminder card asks for the cursor only once (`LiveTab.kt`).
- From T-577, L: removing the last favorite through the menu still moves the cursor to "All" (rest of S7-24); OK on a guide category ignores a refused request.
- From T-576, L, **unverified**: `LiveTimeshift.reconnect` starts playback for a viewer who had paused.
- From T-579, L, **unverified**: "Move to top" of a far favorite leaves the cursor on the old place.
- S8-28 (part) L: learned qualities are read while composing (no limit on the stored list: that would change stored data).
- S21-08 (part) L: unused `CardGridRows`, `guideCategories`, `LiveTimeshift.spanMs`, local `liveOrderKeys`.

**T-602 Phone remote, VPN, update, app start** (B-882, T482): `MainActivity.kt`, `RemoteHub.kt`, `RemoteMore.kt`, `PhoneImport.kt`, `BrowseDb.kt`,
`VpnSettings.kt`, `AppVpn.kt`, `AppUpdate.kt`, `Config.kt`
- S15-06 M: "Play" from the phone while the app is in the background starts hours later.
- S15-12 L: with a VPN the QR address can be the tunnel address.
- S15-13 L: searches from the phone are not stopped when typing goes on.
- S15-14 L: keystore work on the main thread (VPN page, MDBList key from the phone).
- S15-18 L: the downloaded update stays in the cache.
- S1-13 L: one more `frame-stats` thread per new activity.
- S1-17 L: a crash early in the start is not recorded.
- From T-585, L: after a playlist change smart rows and hubs keep their titles until shown (call in `MainActivity.kt`).
- S21-08 (part) L: unused `AppUpdate.autoCheck`.

**T-603 Sports game page and channel lists** (B-883, T483): `SportMatch.kt`, `SportChannelShows.kt`, `SportAllChannels.kt`
- S18-05 M: a game page opened before the start never shows statistics or events.
- S18-07 M: all sports shows and channels are classified again about once a minute.
- S18-06 (rest) L: most of it runs in the background since T-593; the channel filter is still not remembered.

### Speed and memory

**T-604 Download list** (B-884, T484): `DownloadStore.kt`, `DownloadUi.kt`
- S16-06 M: while a download runs every row is composed again each second and the stored list is decoded again.

**T-605 Category and browse pages** (B-885, T485): `CategoriesScreen.kt`, `StalkerMore.kt`, `BrowseScreen.kt`, `BrowseLang.kt`, `LangMergeLogic.kt`,
`ArchivePage.kt`
- S4-23 L: the first total of a portal playlist reads a file on the UI thread.
- S10-18 L: every visible category row scans all portal categories under a lock.
- S10-16 L: a poster list is built anew at every recomposition.
- S10-19 L: unused and untestable filter code in the browse screen (`BrowseLangPrefs.available`).
- S8-15 (rest) L: `ArchivePage.kt` compares the whole channel list as a key.

**T-606 Memory and background** (B-886, T486): `Mem.kt`, `WatchNext.kt`, `ScreenAwake.kt`, `SeriesMod.kt`, `LazySeries.kt`, `PreviewRow.kt`
- S1-22 = S9-12 L: Watch Next filters the whole list on the main thread.
- S10-15 L: the series date map is never freed and can keep an old state.
- S11-13 (rest) L: opened series are not freed on low memory or a new playlist.
- S1-11 L: the stored crash kind has a German addition that goes into the report.
- From T-585, L: `PreviewRow.kt` loads the Discover pool while Discover is closed.
- S21-08 (part) L: unused `Mem.imageDecoders`.

### Tests and dead code

**T-607 Tests and tools** (B-887, T487): test files, `docs/redesign/tools/*ShotTest.kt.txt`, `.gitignore`, `.claude/skills/app-audit/stage-files.py`
- S21-02 M: no test calls export, restore or undo of the backup.
- S21-04 L: 13 tests that read sources pass when the file is missing.
- S21-05 L: the sports answer parsers have no test.
- S21-06 L: some tests depend on the clock.
- S21-07 L: nothing checks that a new settings file is in the backup or deliberately left out.
- S21-14 L: `.kotlin/` and `__pycache__/` are not ignored.
- S21-15 L: the stage script misses 16 files.
- From T-579, T-586, T-588, T-593, L: the picture tools for app, Discover, detail and sports no longer run.

**T-608 Other dead code** (B-888, T488), after T-597 to T-606: `SublistStore.kt`, `SportData.kt`, `Components.kt`, `Dropdown.kt`, `DetailScreen.kt`, `Ui.kt`,
`BillboardSurface.kt`, `DiscoverScreenLogic.kt`, `DiscoverStore.kt`, `IgnoredGroups.kt`, `LangTagLogic.kt`, `Parental.kt`, `Store.kt`,
`TlsFallback.kt`, `TraktSignIn.kt`
- S21-08 (rest) L: the unused names listed in `stage-21-tests-debt.md`. Check each again: T-593 removed some already.
- From T-590, L: `String.format` for every rating badge (`Components.kt`).

**T-609 Documents** (B-889, T489): `docs/TECH-DEBT.md`, `docs/ARCHITECTURE.md`
- S21-11 L, S21-12 (part) L: line counts, solved points and versions are out of date. (`TESTING.md` belongs to the coordinator.)

## `t594`: merged after this summary

S18-01 H (crash in "Assign channel" after a playlist refresh), S18-02, 03, 04, 08, 09, 10 and 11 are fixed (commit `9fd5869e`, not device
tested). Found there and still open: the cursor is lost when the focused game itself leaves "Live" (L). The branch goes on with T-603.

## For the maintainer (visible, new text or key, stored format, authentication, workflow)

| ID | What | Severity |
|---|---|---|
| S16-02 | Queued downloads do not go on after a start (plan in T-592) | H |
| S19-01 | Back on Downloads and on several Discover states leaves the app at once | H |
| S16-09 | Downloads of one profile are listed in the others (plan in T-592) | M |
| S21-01 | The backup does not carry the own TV guide address and two switches | M |
| S21-03 | Which retry rule is meant: the tested one or the one the app uses | M |
| S15-08 | One code counter for all devices | M |
| S14-04 | Both reset buttons leave settings as they were | M |
| S17-09, S17-10 | Sports alerts ignore "Live results" off and switched-off leagues | M, L |
| W-02, W-03 | A menu path and a page name in the texts do not exist on screen | M |
| W-04 to W-12 | Wording, spelling, quote marks, unused dictionary rows (W-01 is fixed) | L |
| S19-05, S19-06 | Failed-playlist page gives no button the cursor; one text is keyed in English (= W-05) | L |
| S19-04 | The menu is drawn over the profile picker | L |
| S14-07 | "Remove keys" deletes the MDBList lists without saying so | L |
| S15-11, S15-15 | Phone page: hidden categories cannot be shown again; forms that nobody receives | L |
| S16-22 | Simple Mode picker lists private titles | L |
| S16-23 | "Hold Back" may not work on Android 16; needs a device | L |
| S16-24 | One press deletes a download on the detail page | L |
| S21-13 | `build.yml` has no `permissions:` block | L |
| S21-12 (part) | `CLAUDE.md` sections 5 and 12 are out of date | L |
| T-576, T-592 | "Record" before the portal answered, and a refused move, say nothing or no reason | L |
| T-591 | Pull request 381 needs a new version | - |

## Left out

| ID | Reason |
|---|---|
| S1-03 | T-555: reading behind the profile picker costs memory with no end on weak devices |
| S10-17 | Folder restore reads this on the first frame; the gain is small |
| S21-10 | Splitting the largest composables is a plan of its own, not a small fix |
| S21-09 (rest) | Duplicates without a fault; share them when the files are touched anyway |
| S12-08 | T-583 decided to leave it |
| S7-26 (`dbAlts`) | T-577: the proposed change would do harm |
| S6-06 | T-543 fixed it another way |
| S4-20 | No fault (T-573) |

## Dropped after the check

- S17-02 no longer holds: since T-593 equal channel lists share one result, and T-595 gives the phone one list per playlist state.
- S2-22: T-548 finds a changed address by the old address again.
- S4-13 in `LazySeries.kt` and `PlaylistStore.kt`: done in T-580; the rest is listed above.
