# Stage 2 – Playlist store and refresh

- Read at commit `498b127fa66e5e7b9797e39b33f3bcb089fb7281` (`origin/audit/night-2026-12-24`).
- All 24 files of the stage were read completely. Callers in other stages were read only where a finding needs them.
- Not read: `parseStream` in the playlist parser (stage 5), so what a cut raw list does inside the parser is **unverified**.
- Method: code reading only. No build, no unit test, no device test. Nothing here is measured.
- Line numbers without a file name are in `PlaylistStore.kt`.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S2-01 | `Updater.kt:30-31`, 3565, 3294, `MainActivity.kt:638` | Bug, #367 candidate | high | The hourly job takes `loadLock` at process start; the start load then gives up and Home stays on "No channels yet" although the playlist is stored | The start load shows the stored list first, or waits for the lock and tries again; or the job gives way to it | Two loads at once if the lock is only skipped; keep one owner | Playlist core: contained fix |
| S2-02 | 1162-1167, 2467-2469, 1115-1116 | Data safety, #367 candidate | high | Stored list and whole list are deleted, then the temporary file is renamed, without a sync; a power cut can leave no file or an empty one | `fd.sync()`, then rename over the target, delete only as fallback (as `CatalogWriter.kt:181-187` does) | Sync costs time on slow storage; runs on IO | No: same names and formats |
| S2-03 | 3341, 3121, 3424-3445 | Bug, #367 candidate | high | When the download fails, the whole list stored on the device is not tried, so the app is empty although it has the data | After a failed download with an empty list, try `fromLocal` once with the stored whole list allowed | Long parse on weak devices after an error; must not hide the error for a wrong login | Playlist core: contained fix |
| S2-04 | 682-688, 745-749, `MainActivity.kt:545-546`, 630-638 | Bug, #367 candidate | high | Keystore not ready at power on: the playlists come back later, but the active one is reset to the first and nothing loads it | Keep the stored index until recovery is done; load once after recovery when nothing is shown | Must not load while the user is adding a playlist | No: same keys |
| S2-05 | 1741-1745, 1780, 1807-1809, 1891 | Data safety | medium | A finished raw list is reused by age and length > 0 only; the rename has no sync, so after a power cut a cut list can be taken as complete | Sync before the rename. A size in `.info` would prove completeness, but is a format addition | Small | Sync: no. Size field: plan |
| S2-06 | `PlaylistEditDialog.kt:146-153`, 1011 | Bug, race | high | "Delete" on the TV for the active playlist passes by the lock; the deleted playlist can stay on screen under the name of the next one | Use `removeAsync` (2788) as the phone path does | Low; the path exists and is in use | No |
| S2-07 | 461, 869-870, 2784, 2848, 3006, 3516 | Bug, race | high | While the silent refresh only waits, reload and a playlist sent from the phone are dropped, and other changes arrive late | Do not count the silent wait as `userBusy`; call `yieldToMigration` in the three functions that only try the lock | A changed wait order; test with `RefreshCalmLogic` | Playlist core: contained fix |
| S2-08 | 3291, 2672, `Updater.kt:30-32` | Race, speed | medium | The background job ends the calm wait and refreshes at full speed; when a real load holds the lock, `load` returns true and the job marks a refresh it did not do | Scheduled loads leave when the lock is held or a silent wait runs, and report "not done" | Refresh a little later | No |
| S2-09 | 2621-2634, 3294, 1308, 1358 | Race | medium | `switchTo` checks the lock, empties the list and sets `loading`, then `load` can find the lock taken by a background job: empty list and endless loading | Take the lock before the list is emptied, or reset `loading` and try again | Low | Playlist core: contained fix |
| S2-10 | 2865-2884, 2493, 2887 | Race | medium | `appendItems` is synchronized, `show` and `rebuild` are not; the address is checked only at its start. Titles of the old list can be written over a new one, or added titles are lost. Small window, not reproduced | Same lock around the field writes in `show` and `rebuild` | Lock order with `resetIds`; keep parsing outside | Playlist core: contained fix |
| S2-11 | 2866-2880, 228 | Speed | medium | When `syncRefs` or `restoreFound` adds titles, `appendItems` builds a set of all ids and up to three list copies on the main thread. Once per new list with missing titles, over all entries in memory (up to about 120,000) | Build set and copies in the background, publish on the main thread | Needs S2-10 first | No |
| S2-12 | 69-75, 288-308 | Bug, speed | medium | `setItems` publishes the filter fields before `rawChannels`. With a filter on (adult, broken, ignored) a reader in between gets an empty list. If the new list equals the old one, the state keeps the old object, so the list is empty until a needless new filter run ends. The visible effect is **unverified** | One state object with raw and filtered list, compared by reference | Readers rely on `rawChannels ===`; check all of them | No |
| S2-13 | 1014-1037, 3395-3397, 2991, 3574 | Bug | medium | `fetchOrder` turns every failure into an empty map, which is then stored over the last good category order | Keep the stored order when the answer is empty | Low | No |
| S2-14 | 2715 | Crash | medium | `switchScope` has no `BgWork.guard`, unlike the two other scopes; an OutOfMemoryError in `show` or `rebuild` during a switch would end the app. **Unverified** on a device | Add the guard and reset `loading` | Low | No |
| S2-15 | 772-787, 2818 | Speed | medium | `persist` encrypts, decrypts the earlier token and calls `commit()` on the main thread, on activate, rename, show and remove; `showAsync` does it once per playlist | One write in the background, in order | A lost write at process end; keep `commit()` | No |
| S2-16 | 1657, 767 | Storage | medium | The `.liveonly` file is in no clean-up list; a process end during that API load leaves a whole raw list on storage for good | Add the suffix to `cleanupStale` and `deleteFiles` | Low | No |
| S2-17 | branch of PR #506: `apiOrList`, `apiInstead` | Bug | medium | The fix for #478/#479 is incomplete, see below | See below | Low | Playlist source: contained fix |
| S2-18 | `Meta.kt:166-193` | Data safety, #367 candidate | medium | The auto genre index is written without a sync, and an IOException while reading is swallowed without `indexIncomplete`, so a partly read index can be saved over the full one. Belongs to stage 11, **unverified** there | Sync before the rename; mark the index incomplete on every read error | Low | No |
| S2-19 | 3398-3401 | Data | low | Window counts are stored before `afterStore` writes the real ones; a cut in between leaves a wrong library size | Write once | Low | No |
| S2-20 | 3397-3401 | Data safety | low | First load in database mode: the stored window is in place before the marker; a cut in between starts with missing titles until the migration has run | Marker and window in a safe order | Needs care | Playlist core |
| S2-21 | 3360 | Speed | low | `sig(primaryItems)` over the whole list runs on the caller's thread, for the start load the main thread; once per load that downloads | Move into the background block | Low | No |
| S2-22 | 2741-2765 | Race | low | `replaceAddress` uses its index after a long wait; wrong only when a playlist is removed meanwhile, which S2-06 allows | Look up by address again | Low | No |
| S2-23 | 2621 | Operation | low | A playlist switch during a running download is ignored without a message | Finding only (operation) | – | UI |
| S2-24 | 3525 | Bug | low | `reapplyLanguages` empties the list on a tight heap; a cancel after that leaves it empty | Restore from the stored list on cancel | Low | No |
| S2-25 | `Catchup.kt:104`, `ProviderInfo.kt:71` | Data safety | low | Same delete-then-rename as S2-02; both files are filled again by the next refresh | Same helper as S2-02 | Low | No |
| S2-26 | `remove()` | Storage | low | Counts, API marker, content choice, mode and sublist keys of a deleted playlist stay | Remove them with the playlist | Must not hit a playlist added again | Stored keys: plan |

Totals: 0 critical, 6 high, 12 medium, 8 low.

## High findings in detail

**S2-01 The background job blocks the start load.**
Input: the box was off at the daily refresh time and the app is opened. The overdue `UpdateWorker` runs in the same process.
Path: the list is still empty, so `Updater.kt:30-31` picks `refreshCacheOnly`, which holds `loadLock` for the whole download and parse
(3565). The start load (`MainActivity.kt:638`) reaches `if (!loadLock.tryLock()) return rawChannels.isNotEmpty()` (3294) and returns false.
`startupPending` and `loading` are false and `error` is null, so Home shows "No channels yet" and "Add playlist".
Why nothing catches it: `refreshCacheOnly` never fills the list in memory, the start effect runs once, and Home offers a retry only with an
error. I found nothing that loads again when the job ends. The next app start is fine.
Known: seen on a device after a reinstall and left open in `docs/tasks/T-285c-home-snapshot.md:100`. It also breaks B-287. That the
same happens after power on follows from the code; it was not reproduced.

**S2-02 A power cut can remove the stored lists.**
Input: power off during or within seconds after a refresh.
Path: `writeCache` (1162-1167) and `commitGz` (2467-2469) call `delete()`, then `renameTo()`. A cut in between leaves only the `.tmp` file,
which nothing reads. There is no sync either, so a cut soon after can leave both files empty. `commitGz` also deletes the raw file at once,
the last other copy. At the next start `readHeader` deletes the unreadable list (1181) and the rebuild from the empty whole list fails.
Why nothing catches it: only the download is left. Without network the app is empty, although the database, which is synced, may be
complete. How long the data stays unwritten depends on the file system of the box (**unverified**).

**S2-03 A failed download ends with an empty app although the data is there.**
Input: cold start with a refresh due, network not up yet, and a stored list that is missing, unreadable or written for another language choice.
Path: 3341 passes `allowGz = skipNetworkWhenCached`, which is false when a refresh is due. `fromLocal` returns `NONE` before the whole
list is tried (`!useGz`). The download fails, and the catch block (3424-3445) only sets `error`.
Why nothing catches it: no second local try exists. With a readable stored list the case does not occur, so this mostly makes S2-02 worse.
Related: with the database marker set but the stored list missing, the window is not taken from the valid database, because `windowFromDb`
needs the header of the stored list.

**S2-04 Keystore late after power on.**
Input: the keystore cannot decrypt the playlist list in the first moments after power on (the case of T-175), several playlists saved.
Path: `ensureOnce` starts with an empty list and coerces `active` to 0 (688). `MainActivity.kt:546` has then already set `adding = true`, and
the start effect has ended because `savedUrl` was null. `recoverUnreadable` (745-749) fills `lists` later, and `persist` stores `active = 0`.
Why nothing catches it: no caller loads after a recovery; a load follows only when the user leaves "Add playlist". The choice of the active
playlist is lost for good. The T-175 file says the index stays unchanged; the code does not do that.

**S2-06 Deleting the active playlist on the TV.**
Input: two playlists, "Delete" on the active one, and the download of the next one fails or another load is running.
Path: `PlaylistEditDialog.kt:146-153` calls `remove()` and then `load(ctx, u, false)`. The old list is still in memory, so the stored copy of the
next playlist is not read and it is downloaded instead. On failure, or when the lock is held (3294), the old titles stay.
Why nothing catches it: `remove()` empties the list only when no playlist is left (1011). A refresh of the deleted playlist that is still
running also writes its files again (3397-3401). The phone path `removeAsync` (2788) yields, checks the lock and uses `switchTo`.

**S2-07 The silent wait swallows actions.**
Input: a start with a refresh due, then a viewer action in the first 80 seconds or later; the wait lasts up to 10 minutes, longer while
something plays.
Path: `awaitCalmRefresh` waits while `loadLock` is held and `loading` is false. `userBusy` (461) is therefore true. `reloadActiveAsync` (869-870)
returns false and `addAsync` (2784) drops the playlist from the phone. `applyMode` (2848), `applyMulti` (3006) and `reapplyLanguages` (3516)
only try the lock; their callers give up after about 30 seconds.
Why nothing catches it: `loading` is false, so no screen shows that something is busy. This contradicts B-331 and decision 2 of T-318d, which
say that a user action ends the wait. `yieldToSilentWait` exists, but these paths never reach it.

## #367: what a power cut leaves

The reporter gave no details, so the cause is open. These are candidates from the code, not a proven cause.

| Step of a refresh | Cut here leaves | Next start |
|---|---|---|
| Download to `.part` | Old files intact | Old list; download resumes 64 KB back |
| Rename of the raw file, no sync | Raw file possibly short | S2-05 |
| Database written (`CatalogWriter`, synced) | Old or new database, both whole | Fine |
| `writeCache`: delete, rename | No stored list, or an empty one | Rebuild from the whole list if allowed, otherwise download (S2-02, S2-03) |
| `commitGz`: delete, rename, raw file deleted | No whole list, or an empty one | Download only |
| `afterStore`: marker | New window, old marker | S2-20 |

- **Playlist gone, but back after another start:** S2-01 fits best. It needs no damaged file.
- **Playlist gone until the network works:** S2-02 with S2-03.
- **"Add playlist" shown after power on:** S2-04.
- **Auto genres gone:** the index is in `filesDir/meta3`, not in a cache folder, and entries are dropped only after 180 days. S2-18 is the only
  way to lose it that I found.
- A profile switch restarts the process, so a kill between delete and rename opens the same gap as S2-02.

## T-520: are steps 1 and 2 safe?

**Step 1 is safe**; the inventory is below. **Step 2 is safe in a small form:** `liveOf` (`MainActivity.kt:455-456`) returns the previous live list
object when the new one has the same elements, and only the live-only jobs are keyed on it. Conditions:

- It is derived from the filtered `channels`, never from the raw list (parental control, ignored groups).
- An added or changed live channel gives a new object. Compare element by element; unchanged entries are mostly the same objects.
- The comparison runs in the background, once per new list, over the live channels only.
- Readers that also need titles stay on the whole list. **Step 3 stays a plan.**

Extra cost today: `LaunchedOnList` (`MainActivity.kt:466-470`) compares whole lists with `==`. For lists with equal content that is a full
comparison per collector.

Readers of `PlaylistStore.channels` (* = seen only as a search hit, not opened):

| Need | Readers |
|---|---|
| Live only | `MainActivity` 458, 690, 692, 869 and the `live` argument at 1103; `SettingsHub` 1485; `RemoteMore` 142*; `RemoteHub` 342*; `SettingsHub` 813*; `Xmltv.start` from `AddPlaylistScreen` 116 and `SettingsHub` 1511, 1514, 1521* (gets the whole list, probably needs live only: **unverified**) |
| Only empty or size | `AddPlaylistScreen` 125; `MainActivity` 607, 608, 610, 676, 1005; `LoadingOverlay` 111, 420; `PreviewRow` 84; `MdbListLists` 107; `TraktSync` 56; `WatchNext` 55 |
| Titles or both | `MainActivity` 595, 699, 701, 703, 706, 741, 878, 903, 964, 1024 and the `all` argument at 1103, 1150, 1156, 1165, 1201; `HomeScreen` 276, 381, 648; `CategoriesScreen` 835; `SearchScreen` 180; `DiscoverPool` 116, 160, 194; `DiscoverScreen` 637; `ListImportApply` 98, 103; `MdbListLists` 132; `PreviewRow` 63; `PrivateCats` 96; `RemoteBrowse` 61, 88, 96; `RemoteHub` 133; `RemoteMore` 148, 164; `RemoteNow` 18; `StalkerFind` 477; `TraktSync` 101; `SettingsHub` 720, 1028, 1260; `BoomerSettings` 158 |
| Identity key only | `HomeDb` 67; `SmartCatTitles` 80, 224 |

## Pull request #506 (S2-17)

Read as a diff against `dev`. Nothing in it makes `PlaylistStore.kt` worse than before, but two cases stay open:

- A login marked as "loads through the API" still ends with an error on 401 or 403, because `e.incomplete` is false there. A login that once
  loaded through the API never tries get.php, although it may work.
- `apiInstead` still decides by the message text. After an API 403 and a failed get.php the API is asked a third time, and its 403 hides the
  get.php error.

The tests in the pull request cover the pure functions, not these two paths. Proposal: decide both by the error type.

## Checked, no finding

- `CatalogWriter` syncs and renames over the target.
- The migration keeps the stored list when it is stopped.
- The interrupted download steps back 64 KB before it resumes.
- The duplicate category requests of `fetchOrder` are known (T-522).
