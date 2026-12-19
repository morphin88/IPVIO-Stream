# T-275a and T-275b: IPVIO Discover engine and settings store (not visible)

- **Status:** implemented on branch `claude/t-275ab-discover-logic` (from `dev` 4fdd07d). No pull request yet. Not used by the app: no menu, screen, dictionary row or call from `MainActivity` or `HomeScreen`.
- **Parent:** T-275 IPVIO Discover (MoodPicker). The plan is `docs/tasks/T-275-ipvio-discover-PLAN.md` on branch `claude/upbeat-darwin-bldxit` (not in `dev` yet); this file is the status of the two subtasks until the plan is merged.
- **Decisions used:** D1 (SharedPreferences `ipvio_discover` per profile, no Room, no new dependency), D2 (any working key; not used in code yet), D3 (reading **to be confirmed**: existing users with a working key on, new users asked; only `DiscoverPrefsLogic.effectiveOn`, visible from T-275e/g), D5 (backup comes in T-275h; `Backup.NAMES` unchanged).
- **Dependencies:** none. T-275c and later wait until `claude/vesper-refactor` is merged into `dev` (plan section 2a).

## Goal

T-275a: the pure recommendation engine. T-275b: the per-profile settings and learned profile, with "Reset recommendation profile" and "Clear recommendation history".

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/DiscoverLogic.kt` | new, no Android imports: mood table (10 moods, TMDB genre ids for movies and TV separately: core, supporting, contradicting genres), time slots (6), type (3), filters (type, watched and "not interested" by item id or TMDB key, restricted by the caller, adult titles via `ParentalLogic.isAdult`), score with named weights (genre 25, mood 25, personal 20, similar to liked 15, runtime 10, rating 5 weighted by votes), unknown runtime neutral, one card per TMDB title, at most 2 titles per main genre among 5, "Next" support, explanation keys, genre affinity from the profile. Output `Pick(itemId, reason)`: no TMDB id |
| `app/src/main/java/com/ipvio/stream/DiscoverPrefsLogic.kt` | new, no Android imports: file name, keys, defaults, D3 rule, learning gate, like / dislike / mood count / history (50) updates, reset and clear, text formats |
| `app/src/main/java/com/ipvio/stream/DiscoverStore.kt` | new: reads and writes `ipvio_discover` through `Profiles.sp` |
| `app/src/test/java/com/ipvio/stream/DiscoverLogicTest.kt` | new, 19 tests |
| `app/src/test/java/com/ipvio/stream/DiscoverPrefsLogicTest.kt` | new, 12 tests |
| `docs/TESTING.md` (T106), `CHANGELOG.md`, `docs/tasks/WORK_STATE.md` | docs |

## Stored data (new, nothing renamed)

File `ipvio_discover` (profile 0), `ipvio_discover_p<ID>` (other profiles). Keys: `on` (absent = no choice yet, D3), `menuOff`, `picker`, `personal`, `learn`, `explain`, `autoUpdate`, `useHistory` (booleans); `liked`, `disliked` (one line per title, `m:603|28,878` = TMDB key and genre ids, at most 500 each), `moods` (`funny=3,scary=1`), `history` (item ids of shown results, newest first, at most 50).

- Discover off: nothing is removed. Learning off (or Discover off): no update is written.
- "Reset recommendation profile" removes `liked`, `disliked`, `moods`. "Clear recommendation history" removes `history`. Both keep the switches.

## Acceptance criteria (of a and b)

1. Weights are named constants and add up to 100. Met (test).
2. Unknown runtime scores neutral. Met (test).
3. At most two titles per main genre among the five. Met (test).
4. Output carries only playlist item ids. Met (test checks the fields of `Pick`).
5. With `learn` off nothing is written; Discover off keeps the data. Met for the pure part (tests); `DiscoverStore.learn` checks `mayLearn` before it reads or writes.

## Test results

- `DiscoverLogicTest` 19/19 and `DiscoverPrefsLogicTest` 12/12 with kotlinc 2.0.21 and JUnit 4.13.2 (compiled with `ParentalLogic.kt`). Gradle not run.
- `DiscoverStore.kt` compiled with kotlinc 2.0.21 against small stubs of `Context`, `SharedPreferences` and `Profiles.sp` (type check only, no Android classpath): no error.
- `behaviour-check.sh`: 759 markers, 0 missing. `protected-check.sh origin/dev`: one addition, the new preferences name `ipvio_discover` (reason: decision D1); nothing removed or renamed. `english-check.sh origin/dev`: no finding.
- No register entry: nothing user-visible (CLAUDE.md section 7a). No device test possible or needed yet.

## Open points

- **Strict variety rule:** with "at most two per main genre", a mood whose titles mostly share one first genre (e.g. "Funny": comedies) can give fewer than five results. The plan's answer is the "show what exists, widen the choice" state (section 4). If five results should always be shown, decide whether to fill up beyond the limit. Constant `MAX_PER_MAIN_GENRE`.
- **Profile delete:** `Profiles.remove` clears only the files in `Profiles.SCOPED`. `ipvio_discover_p<ID>` is not in that list, so deleting a profile would leave its Discover file. Add it when Discover is wired in (T-275c or T-275h); not done here (no integration in this step).
- **Last picks** (preselected mood, time and type, plan section 4) and "saved via Discover" are not stored yet; the enums have stable `key`s for it. Add in T-275f if wanted.
- **Explanation texts:** `Reason.key` values are stable ids (`discover.reason.*`). T-275d maps them to dictionary rows (the app uses the German text as the key).
- **Mood table:** a product choice; the genre sets can be tuned without a storage change, only `Mood.key` is stored.
