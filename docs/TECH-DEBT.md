# Technical debt

Source: refactoring audit of 2026-11-11, section 6 (state at commit `b65e838`, tag `V1.3`), plus findings from sections 1, 3 and 5. Line counts, file counts and the status of rows 1, 5, 13 and 15 were checked on 2026-12-24 (T-609) against the audit integration branch (version 1.5.8 plus the fixes of the December audit); the audit numbers are kept in the text where they differ. The other rows were not re-checked. File references are to `app/src/main/java/com/ipvio/stream/`.

## Large files

Line counts measured on 2026-12-24 (audit value of 2026-11-11 in brackets where it was known). The dictionaries (`Dict*.kt`, up to 4,511 lines) are data and not listed.

| File | Lines |
|---|---|
| `PlaylistStore.kt` | 4089 (audit 1185) |
| `PlayerScreen.kt` | 2413 (audit 1870) |
| `SettingsHub.kt` | 2309 (audit 1356) |
| `HomeScreen.kt` | 1858 (audit 972) |
| `DetailScreen.kt` | 1653 (audit 813) |
| `MainActivity.kt` | 1313 |
| `SearchScreen.kt` | 1292 |
| `LiveTab.kt` | 1104 (audit 622) |
| `Store.kt` | 1038 (audit 676) |
| `HomeParts.kt` | 1005 (audit 891) |
| `StalkerApi.kt` | 912 |
| `PlayerGuide.kt` | 841 (audit 617) |
| `SportLeague.kt` | 683 (audit 857) |
| `Boomer.kt` | 562 (audit 679) |

Planned split order (P5, each with tests and approval): `SettingsHub`, `LiveTab`, `HomeScreen`/`HomeParts`, `PlaylistStore`, `PlayerScreen` last.

## Other items

| # | Item | Detail | Planned |
|---|---|---|---|
| 2 | Meaningless names | `Round17Logic.kt` contains `UpdateLogic`; tests `Round17Test` to `Round25Test` | P4 |
| 3 | Scattered storage access | 58 lines declare or call an own `prefs(c)` / `sp(c)` helper (rough name search, 2026-12-24); no central list of store names | later (see [ADR 0003](adr/0003-shared-prefs-no-database.md)) |
| 4 | ~~Incomplete backup~~ | Fixed in T-006: `ipvio_dual`, `ipvio_live`, `ipvio_newep`, `ipvio_importedlists`, `ipvio_resumelog` are now in `NAMES`. Still not in the backup: caches and secrets, and `ipvio_plmode` (content mode per playlist address, added in PR #41, not profile-scoped); whether it belongs in the backup is undecided | done (T-006) |
| 6 | R8 keep rules in a clean-up folder | `app/src/main/_to_delete_keepRules/` is committed; see [ADR 0001](adr/0001-no-r8-for-now.md) | later |
| 7 | German text outside UI strings | about 136 German comment lines in 44 files (counted 2026-11-30, not recounted; many in tests); also `AndroidManifest.xml`, `app/build.gradle.kts:41, 60-61`, `gradle/libs.versions.toml:1`, `res/xml/file_paths.xml:2`; some test names (e.g. `handySeiteInDerSpracheDesHandys`). Heuristic count; full list comes in P4 | P2, P4 |
| 8 | Global state | 678 top-level `object` declarations in 559 files (audit: 179 in 110; measured 2026-12-24 with a line-start grep, includes helper and logic objects); global Compose states; no ViewModel, no DI | later (no change planned) |
| 9 | Flat package | 865 Kotlin files (135,470 lines, 401 of them `*Logic.kt`) directly in one package (audit: 162 files; measured 2026-12-24) | later (target structure in [ARCHITECTURE.md](ARCHITECTURE.md)) |
| 10 | Dependencies declared inline | versions in `app/build.gradle.kts`; version catalog holds only two plugins | later |
| 11 | Undeclared direct use | `androidx.core` (FileProvider) and lifecycle are used without own declaration (`AppUpdate.kt:10`, `PlayerScreen.kt:74-75`) | later |
| 12 | Media3 and FFmpeg decoder versions differ | 1.11.1 vs `1.9.0+1`, not tested on a device; since T-379c the report shows "FFmpeg audio: available / not available (reason)" at the first player build, so a device report answers whether it loads | later |
| 14 | Lint check disabled | `UnsafeOptInUsageError` is off globally (`app/build.gradle.kts:109`) | later |
| 15 | CI | Java 21 in CI (`build.yml:22`, `release.yml:25, 57`) vs toolchain 25 (`gradle-daemon-jvm.properties`). The actions of `build.yml` and `release.yml` are pinned to commit SHAs | later (approval needed) |
| 16 | Lint findings | 9 errors (3 ByteOrderMark in `ListImport.kt:19, 38` and `XtreamLogic.kt:183`), 203 warnings, 10 hints (baseline 2026-11-11) | after baseline |
| 17 | Read-ahead for large movies | T-719: one connection, ring outside the Java heap, off by default, largest memory class only, device test reported as passed. Open: jumps inside what was read ahead (Media3 closes before a jump), the smaller memory classes, several connections (reference VesperTV `ReadAhead*`), default on after device tests | later |
| 18 | Still frame on channel switch | done with T-676 (#583, B-1030): the last picture stays while the next channel starts; **not device tested**, memory use on 1 GB devices not measured | device test |
| 19 | Buffer reserve after a seek not measured | T-269: the 5 s / 10 s reserve and the 64 MB default byte cap (largest memory tier) are taken from the reference and **not measured** on a device. Tune the constants in `VodBufferLogic.kt` if the wait feels too long on slow lines. The reference's larger movie byte cap (up to 256 MB) was not taken over. | after the device test |
| 20 | Probed frame rate not shown | the frame rate probe (T-270) knows the rate after 0.3 s, but the technical info overlay still shows the slower counter estimate (leading "≈", `FpsMeasure`) for streams without a declared rate; showing the probe value is a small visible change, needs approval | later (approval needed) |
| 21 | Queued live copy: open retries and Stalker | the reference retries the copy's first open in its data source (0/0.5/1/2/3/3 s) and splices nothing; IPVIO relies on `IptvLoadErrorPolicy` for this. Stalker portal channels get no copy (short-lived address). A device log decides whether either is needed (T-267) | after the device test |
| 23 | Live TS: resent seconds and program follow | T-268 smooths timestamp jumps inside one connection only. Not done: (a) `TsResend`: a provider that resends its last ~12 s to a new connection plays them again (after a Media3 load retry or at the join of the queued copy); a drop needs the last decode time per PID of the old connection (state across items, not allowed per `MediaItem`) and a TS packet filter in front of every live stream. (b) the reference's `ProgramFollower` / `Rejoin`: a source with other PIDs or another codec behind the same connection. Both need a provider that does this and a device log first; the Diagnostics lines `Live TS: ...` show how often jumps happen. | P3 |
| 24 | Live TV counts and bundles of a source-filtered list | T-264 indexes the groups once per list and keeps the source-filtered group maps for three source selections. Not done: (a) one pass over all channels when a source filter or a refresh creates a new `live` list (`liveAll.filter`, `LiveGenre.compute` with six patterns, `byId`); a per-source index built in the same pass as the group index would remove the filter pass; (b) `LiveHome` collects the recently watched channels with one pass over the list on every visit of the start row; (c) hidden categories hide only the category row (not the channels), so "All channels" still counts them: unchanged, a product decision. Nothing measured on a device yet: the "Frames:" lines (T-262) decide. | P3 |
| 25 | Held-key throttle: rows not covered yet | T-265 throttles held arrows in the Live channel list, the Live category column and the Movies / Series title grid (`HeldKeyLogic`). Not done: (a) the Home and Browse card rows (`HomeScreen`, `BrowseScreen`) still pass every repeat; (b) `CatRow` Right repeats pass; (e) the Movies / Series category column (`CategoriesScreen`) is not throttled: its `LazyColumn` line is a behaviour-register marker (B-246), so the change needs the marker moved first; (c) the reference also swallows the rest of a press after a hold has acted (`held_key_swallow.dart`, Left hold = back to the guide): IPVIO has no such hold on Left in the player, so it is not ported; (d) `LiveHold.lastStep` is no longer written by the Live channel list (the player lists still use it). | Later, after the device steps of B-280 |
| 26 | Lazy keys: Browse grid and card rows stay unkeyed | T-266 gave the Live, Home and Categories lists unique keys and content types. Left unkeyed on purpose: the Movies / Series title grid and poster row in `BrowseScreen` (focus restore and the database page skeletons work by index) and the Home card rows (`ItemsRow`, `ResumeRow`; `FocusRemoveLogic` assumes `slotKeeps = true` there). Keys would change where the cursor lands after a removal or a sort change; needs a device test first. |
| 27 | Database default (T-272): screens that differ in the database mode | A list that fits memory keeps every title in the window, so most screens see the same list as in the memory mode. Where a list does not fit, or a screen reads the database (T-108 E13 to E20), these differ: (a) the Movies duplicate rule "one title per name and year" (T-243 follow-up, `TitleYearLogic`) is not applied in the database Browse (`merge_key`, `BrowseDbLogic`), a movie with and without a year can show twice; (b) category counts are entries, not cards (E16); (c) Top lists and genres use the window. Not changed by T-272 | later (needs approval, T-243 follow-up) |
| 28 | Database default (T-272): migration not measured, no persistent "tried" mark | The one-time background build (60 s after the start) was never run on a device. It costs one parse of the stored list and disk (about 23 to 33 percent of the list text). A playlist whose build fails is tried again at every cold start (one try per run, no new preference key by design); the start of a playlist with a valid database also opens the database before the first frame ("Start: database checked in N ms"). The size of the whole-list window rests on `RAW_TO_HEAP = 3` for a list of unknown sizes (rounded from 600 B per title and about 330 B of text, **unverified**) | after the device test |
| 29 | Xtream parallel requests (T-273): not measured, a refused request is only recognised by its failure | The worker count follows `max_connections` (1 to 3, 3 unknown); the field name and the provider behaviour are **unverified** on real accounts. A category answered with something that is not a list is asked again twice (about 1.6 s of pauses), also when the provider answers an empty category that way. Not done: raise above 3 for accounts that allow more (the reference app stops at 3), count how often a provider really refuses. Playback: `refreshOthersDue` stops while something plays, a refresh of the main list is not blocked by playback, so during playback it can use up to the account limit in connections (a one-connection account can then drop the stream). Not changed here (playback is out of scope). |
| 30 | Xtream list streamed into the parse (T-274), gain unmeasured | Done on the small design: the get.php-format text goes through a pipe into the parser for a plain API load (`XtreamPipe`, switch `ENABLED`); raw file write and re-read are skipped. Movies and series still go through temporary files (parallel download), so only the channel part overlaps with the parse; the temporary files are copied into the pipe afterwards. A failed streamed load runs again through the file (time doubles on that rare path, also when the failure comes after the database was written). The size for the storage check is 12 times the stored list (estimate). A direct row-to-database write without text stays open (the stored `.m3u.gz`, byte sizes and ids need the text). Measure on device: load time and "list read and parsed" before and after. |
| 31 | Review follow-ups not done (review of 14 Dec 2026) | R-04 resent seconds after a live reconnect (only the VesperTV `TsResend` port fixes it, R-21); R-06 attempt counter for the migration (needs a stored key); R-10 root list collectors (no measurement, `snapshotFlow` dedup unconfirmed); R-21, R-23, R-24, R-25 (decisions); R-22 batched INSERT (measure first); R-26 group count delay (only with `Frames:` data). See `docs/tasks/REVIEW-vesper-refactor.md`. |
| 32 | Genre, sports and adult flags computed again per list (T-277 to T-280) | The ANR fixes move the passes over all channels (genre patterns, `SportLogic.isSportChannel`, `ParentalLogic.isAdult`) to the background, but they still run once per list after every start. Storing the three flags per channel in the playlist database would make them free after the first load. Changes the database content: needs its own plan and approval (CLAUDE.md sections 5 and 6). | follow-up, not started |

## Resolved since the audit

- Layer boundary (was row 1): `PlayerLogic.kt` imports no Media3, and `PlayerLogicTest`, `PlayerBufferTest` and `CoreLogicTest` import none either.
- Outdated "9 languages" comment in `PhoneImport.kt` (was row 5): gone.
- "Unused BuildConfig fields" (was row 13): `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` are used by `DriveSync.kt`.
- CI actions on `@v4` tags (part of row 15): pinned to commit SHAs in `build.yml` and `release.yml`.
- Root recomposition through `AppContent`'s per-composition `states` list (was row 22): the list is remembered (T-266, B-281).
- Documentation drift: `docs/REFACTORING-PROGRESS.md`, `docs/tasks/WORK_STATE.md` and `docs/SECURITY.md` did not exist; added in T-005.
- `PhoneImportTest` expectation for 10 languages (T-001).
- `Round25Test.parsesTraktJsonTolerantly` red because `org.json` is a stub in unit tests: test dependency added (T-001b, commit `75e1892`).
- `*.apk` not ignored in `.gitignore` (T-003).

Not debt (checked): `BuildStamp` in `Brand.kt` is already removed.
