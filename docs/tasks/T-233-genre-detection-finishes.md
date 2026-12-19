# T-233 – Genre detection: finish the pass, stop endless retries

## Goal

Make the automatic genre and country detection (TMDB, only with a TMDB key) finish for a playlist. It must stop searching the same titles again on every start. After the pass, a refresh only sends requests for titles that are new: unchanged titles already send none today (`Store.kt:880`, `todo` is empty).

This is part (a) of an agreed split, reviewed by two independent analyses on 11 Dec 2026:
- **(a) T-233** (this task): a bug fix with no format change.
- **(b) follow-up task (no ID yet; first planned as T-226, which `dev` gave to the focus work):** expiry by release year instead of the 30-day cliff. Needs approval.
- **(c)** later, only after a device run: a separate background gate, a 429 back-off, a key-set fingerprint.
- **Pruning** of titles that left the playlist: its own task, only once `meta3/` growth has been measured.

Measured on an Android TV box with a get.php list of 10,725 movies and series, 5 days after install:
- 1,331 titles had no genres;
- 6,638 titles had no countries;
- 28 titles were "not found".

Users without a TMDB key are not affected: `MetaRepo.enabled()` is false (`Meta.kt:183`).

## Changes

Files are under `app/src/main/java/com/ipvio/stream/`.

| File | Reason |
|---|---|
| `Store.kt` (`Classifier.run`) | Each title is finished in one step: `basic` and then `fillCountry` for the same title, inside the same batch. Remove the separate "Länder" (countries) pass, which only started after the whole first pass and rarely got to run. Series need no extra request, because the search result already carries `origin_country` (`Meta.kt:386`). |
| `Meta.kt` (`basic`) | When TMDB returns results but none matches (`MatchLogic.pick(...) ?: return null`, `Meta.kt:350`), store the title as "not found" in the existing miss format (`tmdbId -1`, `v = MATCH_V`, `ts`). Today such a title is searched again on every pass and on every card. A later `MATCH_V` raise retries it automatically. |
| `Meta.kt` (`fillCountry`) | When the per-title file is missing or expired (`memGet ?: load ?: return`, `Meta.kt:422`), use the slim entry's `tmdbId` and still make the details call. Do not write "--" without asking: that would store "no country" for titles that have one. The slim copy has no description, so it is marked as not extended (`extended = false`); otherwise opening the title would never load its description (found in review). Today such titles are retried on every start, forever. Send `&language=${Lang.tmdb()}` on the details call. |
| `Meta.kt` (`extended`) | Keep `production_countries` / `origin_country` from the details call it already makes (`Meta.kt:457`), so an opened title gets its countries at no extra cost. |
| `MetaBadge.kt` | Remove the branch for the countries phase (the "Adding countries" label, `MetaBadge.kt:63`), which is no longer used. Keep the dictionary keys. |
| `Store.kt` / `Diag` | One Diagnostics line after a pass: titles total, found, not found, without countries, requests sent. This provides the measurement for (b) and for pruning. |
| `app/src/test/java/com/ipvio/stream/` | Pure JVM tests for any logic moved out (for example the "no match counts as not found" rule, if it is put in a `*Logic.kt` file). |

## Not changed

- Request gate (6), batch size (4 or 12) and pauses: B-035 stays true as written.
- `BgWork.io` for `loadIndex`, `saveIndex` and `get`: not moved. They are already off the main thread, and lower priority could make covers appear later at start.
- The cache key `Item.mk`, the per-title file names in `meta3/`, and the line format of `_slim.idx`.
- The 30-day TTL. It is changed in follow-up (b).
- SharedPreferences names and keys, backup JSON keys, manifest components.
- Player and IPTV core; the pause while something plays.
- UI strings (no new text) and the behaviour without a TMDB key.

## Acceptance criteria

1. With a TMDB key, after one full pass every movie and series is either found with genres and countries (or countries "--" when TMDB has none), or stored as "not found". This is checked with the new Diagnostics line.
2. A start or refresh with no new titles sends 0 TMDB requests.
3. A refresh with N new titles sends at most 3 × N requests, usually 2 × N. Three happen with the #218 retry without the year.
4. A title whose search returns results but no match is stored as "not found" and is not searched again before its miss expires.
5. A title whose per-title file is missing gets its countries through the details call. It is not retried on every start, and it is not stored as "--" unless TMDB has no country.
6. Opening a movie stores its countries from the existing details call.
7. Descriptions are in the app language after a details call (`language` parameter).
8. Posters on screen load as before.
9. Without a TMDB key, behaviour and request count are unchanged (0 requests).
10. `.claude/scripts/behaviour-check.sh` reports no missing marker; B-035 is unchanged; a new register entry is added for "the detection finishes in one pass".

## Risks

- **Wrong "not found":** a title that TMDB has but the matcher cannot pick is now marked "not found" for the miss period, instead of being searched on every card. Its genre stays empty, the same as today, but with fewer requests. A `MATCH_V` raise retries it.
- **Request count in the first pass:** unchanged. Movies still need search plus details; only the order changes.
- **Ordering:** a pass interrupted by playback or a list change keeps the titles it finished complete, instead of leaving countries for later.
- **Not measured:** the effect on the 1,331 and 6,638 counts needs a device run.

## Documentation

- `docs/ARCHITECTURE.md`: the genre detection runs one step per title, no countries phase.
- `docs/BEHAVIOUR-REGISTER.md`: a new entry with markers and device test steps.
- `docs/TESTING.md`: new JVM tests, if any.
- `CHANGELOG.md`: one line under Unreleased.

## Test results

- JVM tests: `ClassifierLogicTest` 7/7 passed (Gradle, 11 Dec 2026).
- Full unit test run (`testDebugUnitTest`): 1533 tests, 0 failures, 0 errors (Gradle, local, 11 Dec 2026).
- `.claude/scripts/behaviour-check.sh`: 539 markers, 0 missing. `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no finding in this change (one allowed translation key).
- Device test (Smart TV Pro, Android 14, `fasttest` build, TMDB key, get.php list with 10,725 movies and series), 11 Dec 2026:
  - Pass after install: start 10,607 done, 91 without genres, 0 without country, 27 not found; end 10,696 done, 0 without genres, 0 without country, 29 not found; 174 TMDB requests (about 2 per title), 8 s.
  - Restart with no new titles: 0 TMDB requests, pass over 10,725 titles in 36 ms (criterion 2).
  - The large backlog measured in the morning (1,331 without genres, 6,638 without country) had already shrunk under the old logic before this build was installed, because the optimised build ran uninterrupted for about an hour. A comparison from an empty cache (old against new, with an interruption) has not been run.
- Comparison old against new, same TV, 11 Dec 2026: both `fasttest` builds started from the same cache with half the found titles removed (4,723 complete, 4,723 removed); app restarted after 2 minutes, stopped after 8 minutes.
  - Both finished: 9,400 titles complete with genres and countries, 36 not found, the same end state.
  - Time from the first to the last cache write: old 396 s, new 287 s (about 110 s or 28 % faster). The old build had a 180 s gap before its separate countries pass; the new one never paused longer than 7 s.
  - CPU after the work: both settle at about 35 % (the idle level of the home screen, not part of this task). The new build reached it about 100 s earlier.
  - Not measured: TMDB requests of the old build (it has no counter). The retry-for-ever cases (no match, missing file) do not occur in this test cache, so their gain shows only on caches that have them.
- Criteria 4–8 on device: not run separately.

## Status

implemented on branch `feature/t-225-genre-detection-finishes`, not committed
