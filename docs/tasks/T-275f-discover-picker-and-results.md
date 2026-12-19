# T-275f: Discover picker and results, actions

- **Status:** implemented on branch `claude/t-275-discover` (own commit, no pull request, on request). **Not device tested.**
- **Parent:** T-275 IPVIO Discover. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`, sections 2/2a, 3, 4, 5, 6, 9, 10. Previous steps: `T-275ab-…`, `T-275c-discover-pool.md`, `T-275d-discover-settings.md`, `T-275e-discover-menu-and-screen.md`.
- **Depends on:** T-275a (engine), T-275b (store), T-275c (pool), T-275e (screen shell). Used by T-275g (first-run intro), T-275h (backup of `ipvio_discover`, docs, release notes).

## Goal

Plan section 7, row f: the ready state of `DiscoverScreen` becomes the picker (mood, time, type) and the results (billboard-like focus area, explanation, actions Play, More like this, Not interested, My list, Next, five poster cards). All computing off the main thread, cancellable, only while the screen is open; nothing at app start, nothing with Discover off.

## What was built

- **Picker** (design brief section 4, DESIGN 4.3 Steps): three numbered steps joined by a line ("Mood" 10 pills, "Time" 6, "Type" 3) using the existing `Step` and `ModeTab` of `AddPlaylistScreen.kt` (made `internal`, look unchanged; dot in front of the chosen pill, white focus). OK marks a pill and moves the focus to the next row; Up goes back a row (focus lands on the row's chosen pill); Back leaves. The last choice is preselected (stored `last`, see below; without it the most picked mood, else "Surprise me" / Any / Movies and series), so three OK presses reach the results. After the third OK an accent `Spinner` shows under the steps while the picker stays usable; a new OK cancels the running request.
- **Results:** `BillboardBackdrop` of the focused card (reading shade, as Home) and `BillboardInfo` (title, meta line, description), the explanation as a Notice (accent stripe, DESIGN 4.3) when "Show explanations" is on, five `PillButton`s (Play focused on open), a row of up to five `PosterCard`s (moving along changes the billboard; OK opens the detail page). Back returns to the picker (only with the picker on). The header subtitle shows the choice ("Funny · 60–90 min · Movies").
- **States:** calculating = spinner only (DESIGN 4.5); no pool = "No suggestions yet" (`EmptyState`); no hit = "Nothing found" plus one widen pill; fewer than five = the cards plus the widen pill ("Show any length", then "Show movies and series"); coverage under 20 % = Notice "Titles with TMDB data: N %" in the picker and the share in the results header. "More like this" without hits keeps the cards and shows "No similar titles in your playlist".
- **Actions:**
  - Play: the callback from `MainActivity`, as "Play" on Home: a movie gets its detail page underneath and starts (`start(item, …)`), a series opens its detail page. No new play path; the stream is the playlist `Item`.
  - More like this: `CreditsRepo.credits(...).similar` matched by `DbMatch.matches` (database mode) or `LibMatch.matches` (memory), the same calls as "Because you watched"; a match in another language version counts through its TMDB key. `HomeScreen.kt` and `BecauseLogic.kt` are not changed (register entry of T-053 untouched). With "Learn from my reactions": `DiscoverStore.like`.
  - Not interested: `DiscoverStore.dislike` (written only with learning on) and the card is replaced; the title stays out for the rest of the visit in any case.
  - My list: `Library.toggleWatch` (same list as the detail page); adding counts as a like with learning on.
  - Next: the card is replaced by the next title of the ranking (`DiscoverScreenLogic.replacement`, at most two per main genre where possible).
- **Switches that now act** (plan section 6): `picker` (off = open on the results of the last choice, Back leaves), `personal` (off = profile not read: no affinity, no liked-similar boost, no stored "Not interested" filter, no mood count for the preselection), `learn` (off = nothing written: likes, dislikes, mood counts, result history, last choice), `explain` (explanation line), `useHistory` (started titles of `History` excluded, their genres feed the taste and "Surprise me").
- **Engine call:** pool (`DiscoverPool.get`) → private categories marked per request (`DiscoverScreenLogic.restricted`, same rule as `PrivateLogic`) → taste and exclusions → `DiscoverLogic.rank` → runtime top-up only when a time slot is chosen (`DiscoverPool.topUp`, at most 30 cached detail requests) → `diverse` → items resolved (`DiscoverPool.items`, database or memory) → explanation (`DiscoverLogic.reason`, `DiscoverSettingsLogic.reasonText`). Liked-similar titles: TMDB "similar" of the 3 most recent liked titles (6 s time limit). Parental control as Home (`Parental.adultOffHome`).
- **Lifecycle:** `DiscoverSession` (memory only) keeps the picker and the results while the detail page or the player is open over Discover; `MainActivity` clears it and calls `DiscoverPool.release()` when the tab is no longer Discover. The ready screen asks for the pool when it opens (built while the user picks); no work at app start; with Discover off or without a key the ready state is never shown (T-275e states), so nothing runs.

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/DiscoverScreenLogic.kt` | new, no Android imports: choice and its stored form, preselection, picker steps, start stage and Back, widen, coverage, private-category rule, exclusions, taste, replacement, texts |
| `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt` | ready state = picker and results; `DiscoverSession`, `DiscoverCard`; request, replacement and "More like this" off the main thread |
| `app/src/main/java/com/ipvio/stream/DiscoverPool.kt` | `coverage` (counted during a build), `items(ids)` public (was private `itemsOf`), header comment |
| `app/src/main/java/com/ipvio/stream/DiscoverPrefsLogic.kt` | new key `K_LAST = "last"` |
| `app/src/main/java/com/ipvio/stream/DiscoverStore.kt` | `lastChoice`, `setLastChoice` (writes only with learning on) |
| `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt` | `ModeTab` and `Step` `internal` instead of `private` (no change of look or behaviour) |
| `app/src/main/java/com/ipvio/stream/MainActivity.kt` | `DiscoverScreen(onPlay, onOpen)`; clear session and release pool when leaving the Discover tab |
| `app/src/main/java/com/ipvio/stream/DictT275.kt` | 26 new rows in all 15 languages |
| tests | new `DiscoverScreenLogicTest` (15); `DiscoverPrefsLogicTest` (key list), `DiscoverSettingsLogicTest` (orphan check knows the screen texts) |
| docs | `BEHAVIOUR-REGISTER.md` B-360 (new), B-364 wording, B-099 marker; `TESTING.md` T179; `CHANGELOG.md`; `WORK_STATE.md` |

## Stored data

- New key `last` in `ipvio_discover` (per profile; the file is new in this unreleased line of work, no existing key renamed or changed). Written only with "Learn from my reactions" on; "Reset recommendation profile" does not remove it (it is a convenience, not taste). Backup of the whole file is T-275h (D5).
- No other storage change. The pool cache file format (T-275c) is unchanged; `coverage` lives in memory only (after a pool read from the cache file it is unknown until the next build, so the hint may be missing then).

## English labels (for docs and release notes)

Steps "Mood", "Time", "Type". Moods "Funny", "Feel-good", "Romantic", "Exciting", "Action", "Scary", "Mind-bending", "Thoughtful", "Family", "Surprise me". Time "Under 30 min", "30–60 min", "60–90 min", "90–120 min", "Over 2 h", "Any". Type "Movies", "Series", "Movies and series". Actions "Play", "More like this", "Not interested", "My list" / "In my list", "Next". States "No suggestions yet", "Nothing found", "Show any length", "Show movies and series", "Titles with TMDB data", "No similar titles in your playlist".

## Design (ui-system, Impeccable Operate)

Only existing parts and tokens: `Step` and `ModeTab` (DESIGN 4.3 Steps, 4.1 tabs with a dot), Notice pattern of "Add playlist" (accent stripe, no surface), `BillboardBackdrop` + `BillboardInfo` (4.6 Home banner), `PillButton` (4.1, white focus), `PosterCard` (4.2), `EmptyState` (4.5 Empty), `Spinner` in accent (4.5 Loading), `SmallPill` for the widen action. No new colour, radius or token; no emoji; no carousel animation; no "match %". `ui-check.sh`: 0 over baseline. The design brief (plan section 4) was applied as written; no design interview was held in this chained session.

## Acceptance criteria (plan section 9)

2. Three steps; with remembered choices three OK presses reach the results. Met in logic (tested) and code; not run on a device.
3. Up to five results, all `Item`s of the current playlist and profile; Play uses the existing `start(item, …)` with the playlist URL. Met in code.
4. Learning on: "Not interested" removes the title from later results (tested with the exclusions); learning off: nothing written (`DiscoverStore.learn` / `setLastChoice` gate). Met.
5. Main switch off: the ready state is not shown, so no request and no pool (T-275e states; `DiscoverPool.get` also returns null and notes "Discover off, skipped"). Met in code.
6. Picker, personal, learn, explain, history use each act alone (see above). `autoUpdate` is **not wired** (open point below).

## Test results

- JVM (kotlinc 2.0.21, JUnit 4.13.2, scratch `Kind`/`Item` stub instead of `Models.kt`): `DiscoverScreenLogicTest` 15/15; all Discover tests 78/78 (`DiscoverLogicTest`, `DiscoverPrefsLogicTest`, `DiscoverPoolLogicTest`, `DiscoverSettingsLogicTest`, `DiscoverMenuLogicTest`, `DiscoverScreenLogicTest`).
- Compose files (`DiscoverScreen.kt`, `MainActivity.kt`, `AddPlaylistScreen.kt`) and `DiscoverPool.kt` not compiled here; CI `build.yml` run 50007282249 on bf93bf5b (all unit tests, debug build): green.
- Checks: see WORK_STATE (behaviour-check, english-check, protected-check, ui-check, focus-check, pre-release translation check, CI run).

## Open points

- Device test B-360 (and B-364 step 2/6 wording changed).
- `autoUpdate` ("Update automatically") is not wired: it would need a hook after a playlist update in `PlaylistStore`/`MainActivity` that builds the pool in the background; not small enough to add safely here. Proposal: own small task after the device test.
- "Start genre detection" with confirmation (plan section 4, low coverage) not added: the screen only shows the coverage. Running the genre detection on request touches the `Classifier` (IPTV core area), own task.
- Native-speaker review of the 26 new texts (Dutch "Romantisch"/"Spannend" became "Romantiek"/"Spanning" because the test forbids a copy of the German key).
- Time from the third OK to the cards on a large list (database mode) not measured.
- Carried over from T-275e, not decided here: D3 reading; place of "Discover" in the menu (in front of "Settings").
