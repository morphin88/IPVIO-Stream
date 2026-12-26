# Audit stage 14: settings and appearance studio

- Read at commit `0e6116b` (`origin/audit/night-2026-12-24`). Before writing, the branch had moved to `575b52a` (T-589). No file of this
  stage changed in between; the findings were not checked again against the other files T-589 changed (`MdbListLists.kt`).
- Read completely: all 29 files of stage 14 (`stage-files.py 14`). Files not read: none.
- Callers outside the stage were read in the parts that matter for a finding, not completely.
- Everything here comes from reading the code. Nothing was built or run on a device. **unverified** marks what is not proven.
- Paths are in `app/src/main/java/com/ipvio/stream/`. "Limit?": "yes" = a proposal or a plan, not a fix.

Findings: critical 0, high 0, medium 4, low 8.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S14-01 | `SettingsHub.kt:875`; `General.kt:293`, `306`; `Catalog.kt:601-605`; `BrowseDb.kt:111-112`, `207` | Bug, data (cache) | medium | Settings > Memory > "Clear" on the playlist cache deletes every `pl_*` file while the app runs, also the open database `pl_<key>.db` and the search keys. Every playlist is in the database mode (`CatalogDb.kt` `EVERY_PLAYLIST`). The next read finds no file, closes the database and falls back to the titles in memory, which on a large list are only a part. Movies, Series, categories and search then miss titles until the next load, without a message; the page says cleared data is loaded again when needed | After clearing this area, load the shown playlists again (`PlaylistStore.reloadActiveAsync` and the reload of the other shown lists), or keep the database and keys of shown lists | Medium: a reload downloads; keeping the files changes what "Clear" frees | no |
| S14-02 | `SettingsHub.kt:1297-1309`, `1381-1393`, `721-724` | Bug | medium (large lists only) | The category tab, the "ignore" tab and the adult count read `unfilteredChannels()`, which in the database mode is only the window in memory (newest movies and series within the budget). A category whose titles are all older is not listed, so it cannot be hidden there, "All off" leaves it visible, and the counts are too small. The categories page reads the database (T-108 E16); these tabs were not adapted | In the database mode take categories and counts from the database (`Catalog.categories`, off the main thread) | Medium: bundle tags (`IgnoredGroups.tagOf`) need the titles, so that tab needs a pass over the database | no |
| S14-03 | `SettingsHub.kt:1339-1342`, `1226` | Main thread | medium (time **not measured**) | Opening a kind in "Show and hide categories" composes one switch row for every category at once (the page is one item of the home `LazyColumn`), and every OK press composes all of them again, because `IgnoreDraft` and the row lambdas are new each time. Providers have hundreds to more than a thousand categories per kind: a freeze on a stick | Give each row `key(group)` and stable parameters so that only the switched row is composed again; compose the list in portions over several frames. No visible change | Low to medium; focus after a toggle must be checked on the TV | no |
| S14-04 | `SettingsReset.kt:22-69`, `77-82`; `SettingsResetLogic.kt:53`; `SettingsHub.kt:448`, `2122` | Bug | medium | Both reset buttons leave settings as they were. "Reset this page" on General keeps Continue watching on the TV home, recommendations row, straight to categories, keep awake, both trailer switches and device performance; on Audio it keeps the sound levelling; on Live TV "Use my own guide first" and "Prefer guide logos". "Reset all" also keeps the order and the hidden rows of Customize home (`HomeLayout.reset` runs only for page 17, which is not in `RESETTABLE`). Device performance is removed from storage by "Reset all" but stays in memory until a restart | Add the missing keys and calls, and `HomeLayout.reset` to `all`; test on the key lists. A fixed start channel is a choice, leave it | Low. The behaviour of the two buttons changes; the maintainer may want to keep single switches | no (ask for the switches on General) |
| S14-05 | `SettingsResetLogic.kt:36`; `SettingsReset.kt:19`; `Store.kt:193-194`, `230`; `AppearanceStudio.kt:231` | Bug | low | "Reset" on Design and colour sets the background to "IPVIO Navy", not to the default "Tiefblau". The reset removes `look_bg` but `look_ver` stays, so the start is not a fresh one and the fallback `LEGACY_BG` applies. "Reset all" gives Tiefblau (T-126 promises that for reset); after the page reset the style list says the IPVIO style would change the background | After the page reset of Design store `Look.DEFAULT_BG` | Low. The fallback for old installs must stay | no |
| S14-06 | `SettingsHub.kt:820`, `1282-1283`, `1399`, `1462-1463`, `1592`, `1906`, `2207`; `SettingsExtra.kt:110`, `131`, `163` | UI, focus | low (**not device tested**) | Buttons that remove themselves (or their last row) with the cursor on them: Apply and Discard of the filter and language drafts, "Turn all back on", "Remove start channel", "Show all content", "Remove keys", "Not private anymore", learned 4K "Reset", "Clear list" of broken links, "Delete" of a reminder. The cursor goes to the sidebar (the same mechanism as A5, T-227, which did not cover these) | `rememberFocusRemove` or move the cursor first | Low | no |
| S14-07 | `SettingsHub.kt:1906-1912`; `MdbListApi.kt:71-76` | Data | low | "Remove keys" (all services, two presses) also deletes the user's MDBList lists and says nothing. Deleting the single MDBList key warns about it (`SettingsHub.kt:1926`) | Show the same warning, or keep the list references | Low | yes: new text or changed behaviour |
| S14-08 | `SettingsHub.kt:358-362`; `SettingsSearchLogic.kt:52-54`; `I18nCore.kt:141` | Main thread | low (time **not measured**) | The first letter typed in the settings search builds the index in German, English and the app language. In every app language but English the English dictionary is not loaded yet, so all its main blocks are parsed on the main thread. Once per process | Prepare English in the background when the settings open (`I18nCore.prepare(1)`) | Low | no |
| S14-09 | `SettingsHub.kt:1066`, `1026-1061` | Main thread | low | The Diagnostics page builds the whole report while composing: every time the cursor enters or leaves the log box, and on every change of a value it reads (genre detection progress, title index). In the memory mode that is three passes over all titles (60,000 channels), plus stored values and the crash log | Build it in a `LaunchedEffect`/`produceState` off the main thread, or count the three kinds once per list | Low | no |
| S14-10 | `Look.kt:172-199`; `ThemeMath.kt:84-98` | Drawing cost | low | With own colours and colour 2 "automatic", every read of `Accent2` or `AccentMark` runs the contrast loops of `accentFromRgb` again: 28 to 154 `pow` calls per read for the 20 swatches on the deep blue background (counted with a copy of the formulas outside the app). Presets cost only a few | Keep the last result (`LastValueLogic`, as `DeepAccent` does since T-590) | Low; test that old and new give the same colours | no |
| S14-11 | `SettingsHub.kt:813` | UI | low | The chosen start channel is looked up with `remember(General.startChannel)` only. If the page is opened before the playlist is in memory (or the list is swapped), the row "Start channel" and its remove button stay missing until the page is opened again | Add the channel list as a key | None | no |
| S14-12 | `SettingsHub.kt:699-701`; `General.kt:229-240` | UI | low | Since T-590 the language is applied only when its dictionary is read, but the row "App language" still shows `General.lang`: right after a choice it shows the old language. `General.langChosen` exists for this and only the phone remote uses it | Show `langChosen` | None | no |

## Speed findings: how often, over how much

| ID | How often | Over how many entries |
|---|---|---|
| S14-03 | on opening a kind and on every OK on a row or "All off/All on" | all categories of that kind (provider dependent) |
| S14-08 | once per process, at the first letter | all main dictionary blocks, one language |
| S14-09 | on every composition of the Diagnostics page | all channels and titles in memory, three times |
| S14-10 | every composition or draw that reads the two colours, only with own colours | per element on screen |

## Seen again, already known (not counted)

- S13-02: the update button on Settings > Updates is cancelled when the page is left (`SettingsHub.kt:2166-2169`).
- S1-10 (screen-awake history in the report), S1-20 (a profile with a PIN can be deleted without it), S3-15 (profile removal on the main
  thread), S4-13 (identifier of the account end request, `SettingsHub.kt:1565`), S11-24 (MDBList key decrypted on the main thread).

## Unverified, one line each

- S14-01 while a playlist is loading: "Clear" also deletes the load's temporary files (`.part`, `.tmp`); what the load then reports was not traced.
- `SettingsHub.kt:1606`: the playlist edit window is opened by position; if the list of playlists changes while it is open it may show another one (stage 16).

## Checked, no finding

- Stored numbers that index a list in these pages (look, player, clock, refresh plan, menu order, row sizes) are clamped when they are read, so
  an old or restored value cannot crash them.
- Appearance studio: a value that is only marked is kept in memory and taken back on Back; stores that the undo snapshot reads are initialised
  before it is taken; undo writes only values that differ.
- "Reload playlist from scratch" runs in the store's own scope (T-580). The phone servers of Diagnostics and API keys stop when their page closes.
- The help links carry only topic, error code, language, version and device model.
