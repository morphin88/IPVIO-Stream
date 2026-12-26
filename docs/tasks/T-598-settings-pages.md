# T-598 Settings pages

## Goal
Fix the findings of audit stage 14 (and S1-10, S4-13 part, S21-08 part) on the settings pages without a visible change.

## Affected files
`General.kt`, `SettingsHub.kt`, `SettingsReset.kt`, `Look.kt`, new `StorageClearLogic.kt`, `FilterCountLogic.kt`, `AwakeReportLogic.kt`, three tests.

## Acceptance criteria and result
| Finding | Result |
|---|---|
| S14-01 "Clear" deleted the open database | Fixed. The database and search keys of the shown playlist stay, and while a load runs its files. Everything else is freed. After "Clear" the row shows the size of what stays, not 0 |
| S14-02 filter tabs saw only the titles in memory | Fixed. Database mode: movie and series categories, bundles and the adult count are read from the database, off the main thread |
| S14-03 category rows composed all at once and at every OK | Fixed. One composable per row with stable values; 40 rows per frame. Time not measured |
| S4-13 (part) identifier in `SettingsHub.kt` | No change: the only request there (account end) has used the playlist's identifier since T-580 |
| S14-06 lost cursor | Fixed for the six buttons in `SettingsHub.kt`. Not device tested |
| S14-05, S14-08, S14-10, S14-11, S14-12, S1-10 | Fixed |
| S21-08 (part) `General.FIT_STEPS` | Removed |

## Left out
- S14-09 (report built while composing): needs the report's state reads restructured; a rarely opened page.
- S11-24 rest (MDBList key on the main thread): read late, the field is empty for a moment, and "Save" then would remove the stored key and lists.
- S14-06 rows in `SettingsExtra.kt` (reminder "Delete", broken links "Clear list", learned 4K "Reset"): file not part of this task.

## Not done
- `General.clearArea` asks whether a load is running before it lists the files: a load that starts in that instant could lose a temporary file (the stored list stays).

## Proposals (visible, maintainer's decision)
- "Clear" could free the database too if the page then loaded the shown playlist again. That downloads and shows the loading state, and without a network the titles are gone until the next load.

## Risks
- S14-02 reads every movie and series of categories without a bundle tag when the "ignore" tab or the parental page opens (background; time not measured).
- S14-06 cursor targets are untested on a device.

## Documentation needed
Shared files below. No website page is affected.

## Test results
`testDebugUnitTest assembleDebug`: 4,403 tests, 0 failed, 2 skipped. behaviour-check, ui-check, focus-check, untranslated-check, protected-check clean; english-check reports only existing keys on changed lines. Not device tested.

## Status
Done on `audit/night-2026-12-24-t598`.

## Texts for the shared files

### CHANGELOG.md
- Settings > Memory: "Clear" on the playlist cache no longer removes the data the app is using, so movies, series and search stay complete.
- Filter settings: on large playlists, older categories and titles are listed and counted too.
- Filter settings: switching a category is much lighter on long lists.
- The cursor no longer jumps to the sidebar when a button on a settings page removes itself.
- "Reset" on Design sets the default background; "Start channel" and "App language" show the current choice; the diagnostics report shows "screen kept on: off" correctly.

### docs/BEHAVIOUR-REGISTER.md
### B-878 Settings pages keep the data and the cursor (T-598)

- Expected: "Clear" on the playlist cache frees it without touching the database of the shown playlist or the files of a running load. The filter tabs and the adult count cover the whole playlist. A button that removes itself leaves the cursor in the page.
- Marker: `private fun playlistFileInUse(c: Context): (String) -> Boolean {` in `app/src/main/java/com/ipvio/stream/General.kt`
- Marker: `private fun <T> fromDatabase(c: Context, raw: List<Item>, kind: Kind, read: (Catalog) -> T): T? {` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `private fun CategoryRow(title: String, note: String, on: Boolean, draftKey: String, draft: State<IgnoreDraft>) {` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `private fun rememberStepOff(` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, large playlist): 1. Settings > Memory, "Clear" on the playlist cache, then open Movies, an old category and the search: everything is there. 2. Restart the app: it starts, at most with one download. 3. Filter page, categories: a category with only old films is listed; "All off" for Movies hides all. Switch a few rows in a long list: the cursor stays, no stutter. 4. "Apply", "Discard", "Turn all back on", "Remove start channel", "Show all content", "Remove keys", "Not private anymore": the cursor stays in the page. 5. "Reset" on Design: default background.
- Status: JVM `StorageClearLogicTest`, `FilterCountLogicTest`, `AwakeReportLogicTest`; **not device tested**.

### docs/TESTING.md
| T478 | Settings pages (T-598): `StorageClearLogicTest` (what "Clear" keeps, also during a load), `FilterCountLogicTest` (bundle counts equal a pass over every title), `AwakeReportLogicTest`. Device steps: B-878 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no website page is affected.

### docs/tasks/WORK_STATE.md
- T-598 (settings pages) done on `audit/night-2026-12-24-t598`; not device tested. Open: rows in `SettingsExtra.kt` lose the cursor (S14-06), S14-09, S11-24 rest.
