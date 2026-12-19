# T-307 – Home and app start: less memory and less time on weak devices (plan)

**Status:** plan (16 Dec 2026). Nothing is implemented yet. T-307a (measurement) needs no approval; T-307b to T-307g wait for the maintainer (CLAUDE.md section 6: visible behaviour, start order).
**Branch:** `claude/pensive-feynman-4k6z11`.
**Related:** T-292 to T-297 (billboard GPU load), T-285 / T-288 (home snapshot, small start window), T-298 / T-302 (lean window for the playlist load), `docs/quality/perf-trace-2026-12-16.md`.

## Question of the maintainer

Is the billboard / Home problem already solved? Home seems to use a lot of memory, and opening the app takes a long time according to the tests.

## Where it stands (checked in the code)

- **T-292 to T-297 are about GPU time per frame, not memory.** They lower the fill rate (baked picture, cheap fades, covered backgrounds, own layer as an experiment). Built, **not device tested and not measured**. The baked picture even adds memory: up to four pictures of up to 1280 x 720 ARGB in an LRU cache (`BillboardBakeLogic.CACHE_SIZE` = 4, about 3.7 MB each, about 15 MB), plus a decode of the same size for each bake.
- **No plan so far for the memory at the start or on Home.** The memory of the app after opening was never measured (the trace of 16 Dec has frame times and GC counts only).
- The "time to open" (S1, U1) was planned as gate G0 but **never measured**. The traces show the render thread worse in S2 and S4 / nav unchanged at 33 to 38 ms per `DrawFrame`.

## What holds memory at the start and on Home (found in the code; sizes are estimates, **not measured**)

| # | Holder | Where | Why it matters on a weak device |
|---|---|---|---|
| 1 | Stored playlist window | `PlaylistStore.preread` / `fromLocal`, `CatalogModeLogic.windowBudgetFor` | Lists up to 60,000 movies and series keep every title in memory (`holdsAll`, up to `budget * 5`); only larger lists get the small start window (T-288). About 600 B per title (`TITLE_BYTES`): 60,000 titles ≈ 36 MB, plus live channels. The biggest holder. |
| 2 | TMDB slim index | `MetaRepo.loadIndexLocked` (`_slim.idx`) | Read whole at every start, one `JSONObject` per line, one `Meta` object per title with strings and lists, no limit except the age (TTL). For lists up to 60,000 genre detection fills it for every title. Shared by all profiles and playlists. Estimate several hundred bytes per entry → tens of MB for large libraries; parse time on the weak CPU at the start. |
| 3 | Images on Home | Coil memory cache (`Mem.imageCachePercent`), card images, billboard | In "Automatic" a 1 GB device does **not** get the small images (`DevicePerfLogic.profile`: `smallImages = true` only with "Weak device" chosen by hand): posters w342, landscape cards w780. The billboard bake cache adds about 15 MB, the hero cross-fade holds two pictures for 1.1 s. |
| 4 | Home kept in memory | `DevicePerfLogic.profile` `keepHome = true` in "Automatic" | Home's rows and their images stay while another page is open, also on a 1 GB device. |
| 5 | Live preview on Home | `LivePreview.kt` (`TextureView` and a second player) | A second decoder and its buffers while Home is open; also the likely source of the idle frames (perf trace, idle_live, unverified). |
| 6 | Start threads at the same time | `MainActivity.onCreate`: list preread, meta index, translation prewarm, Trending, updater | On a weak 4-core CPU they run next to the first frame and the list read; each allocates at once (GC pressure). |

## Subtasks

| ID | Subject | Approval | Expected effect |
|---|---|---|---|
| T-307a | Measure: one Diagnostics line "Memory after Home" | not needed (diagnostics only) | numbers for every row of the table above; baseline for the rest |
| T-307b | Slim index: read lean, only for titles of the shown playlist | yes (start behaviour; the file format stays) | less heap and a shorter start |
| T-307c | Weak device in "Automatic" gets the small images and does not keep Home | yes (visible: image sharpness) | smaller Coil cache use and less decode time |
| T-307d | Billboard bake smaller on weak devices | yes (visible: picture sharpness on Home) | bake cache 15 MB → about 4 MB on tier 0 |
| T-307e | Small start window on weak devices for every list size | yes (visible: Home rows from the database earlier); same rule as T-302 | heap at the start independent of the list size |
| T-307f | Start work one after the other on weak devices | yes (start order) | first frame and list read get the CPU first |
| T-307g | Live preview on Home off by default on weak devices | yes (visible, a default changes) | no second decoder on Home; fewer idle frames |

Recommended order: T-307a first (it decides which of b to g pay off), then T-307e (with T-302), T-307b, T-307c, T-307d, T-307f, T-307g.

### T-307a – Measurement line (no approval needed)

- **What:** once per process, about 3 s after the first Home rows (U1): "Memory after Home: heap used … of … MB, native … MB, total PSS … MB, window … titles, slim index … entries, image cache … of … MB, baked pictures …, live preview on/off". Sources: `Runtime`, `Debug.getNativeHeapAllocatedSize`, `Debug.MemoryInfo` (once, off the main thread), `PlaylistStore` window size, `MetaRepo.slim.size`, Coil `memoryCache.size` / `maxSize`, `BillboardBake` cache size.
- **Files:** new `HomeMemoryLogic.kt` (line text, JVM test), a call next to the U1 timing line (T-286), register entry, TESTING row.
- **Measurement protocol:** bench build, the same playlist, 5 cold starts each on the Fire TV Stick 4K and on the weak device; also `adb shell dumpsys meminfo com.ipvio.stream` after Home. Record the build head with the numbers.

### T-307b – Slim index lean (plan)

- Read only the fields Home and the cards need at the start (poster, backdrop, rating, year, genre ids) into compact objects; the rest (countries, language, votes, links) when the detail page asks.
- Replace the `JSONObject` per line with a small hand-written reader for this file's own format (same file, same writer), measured with the "stored covers read" timing line that exists (S1).
- Keep in memory only entries whose key belongs to the shown playlist (`Item.mk` of the window / database), the rest stays in the file.
- **Risk:** titles of another playlist or profile have no cover until their playlist is shown (read again on switch). File format unchanged: no data at risk.

### T-307c – Small images and no kept Home in "Automatic" on 1 GB devices (plan)

- `DevicePerfLogic.profile`, "Automatic" with detected tier 0: `smallImages = true` (w185 posters, w300 landscape) and `keepHome = false`, as "Weak device" already does. "Strong device" chosen by hand stays as it is.
- **Visible:** cards slightly less sharp on 1 GB devices; Home is built again after returning from another page.

### T-307d – Smaller billboard bake on weak devices (plan)

- Tier 0: bake at most 960 x 540 and keep 2 entries (`BillboardBakeLogic.MAX_W` / `MAX_H` / `CACHE_SIZE` per tier); the source decode may use RGB_565 for opaque pictures. Tier 1 and 2 unchanged.
- Measure with T-307a and the `bb_mask` switch before and after.
- **Visible:** the billboard picture is softer on a 1080p TV with a weak box (it is scaled up from 960 x 540).

### T-307e – Small start window on weak devices (plan; with T-302)

- On tier 0 every list uses the small start window of T-288 (newest titles plus the user's titles in memory, the rest from the database), not only lists above 60,000. Home rows, "Show all", categories, Live TV and Search already read from the database (T-287 to T-291).
- **Visible:** the same paths as above 60,000 titles today.

### T-307f – Start work in order on weak devices (plan)

- On tier 0 the meta index, the translation prewarm, Trending and the updater start one after the other after the list read and the first Home rows (`StartupLogic.ORDER`, `Calm`), not all at once in `onCreate`.
- **Risk:** covers and ratings come a moment later on the first rows (they are read after the list). Measure U1 and "stored covers ready" before and after.

### T-307g – Live preview on Home off by default on weak devices (plan)

- Tier 0: `PlaybackPrefs.homePreview` defaults to off for new installs and for users who never changed it; a user who switched it on keeps it. Needs a decision whether "never changed" can be told apart without a new stored key (if not: a new key = storage change).

## Acceptance (for the whole task)

- T-307a numbers recorded before and after each subtask.
- On the weak device: the app opens without being ended by the system, Home shows its first rows, and the heap after Home is lower than before by an amount the maintainer accepts (target to be set after T-307a).
- No change for "Strong device" chosen by hand.

## Documentation and tests

- Each subtask: register entry, TESTING row, CHANGELOG, the measurements in a dated file in `docs/quality/`.
- JVM tests for every new rule in a `*Logic.kt` file (tier rules, line text, index reader).
- Device tests: Fire TV Stick 4K and the weak device; nothing is device tested yet.
