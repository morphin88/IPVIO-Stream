# T-498 Home computes again and again while the smart collections load (H9)

- Goal: far less work during the load, with the same rows, the same order and the same end result.
- Affected files: `SmartCatRefreshLogic.kt` (new), `SmartCatFetch.kt`, `SmartCatFetchLogic.kt`, `SmartCatTitles.kt`, `HomeDb.kt`, `HomeScreen.kt`, `HubHide.kt`, `Mem.kt`.
- Cause:
  - The loader stepped `SmartCatFetch.version` every 40 pages (29 steps and one at the end for 1156 pages). Each step matched all collections again, also on the Sports Hub.
  - The database Top lists were kept only for one Home data object, so every rebuild of that object computed them again, although they read nothing of the collections. In the code of today, "hide from Movies, Series, search and Home" rebuilt it with every step (`HubHide`). What rebuilt it in the build of the log could not be determined from the code.
- Change: steps 30 s, 60 s, 2 min, then 4 min apart; steps taken over only while the rows are on screen; lists, collections and hubs kept while their inputs are the same; titles of a TMDB id read once from the database; `HubHide` steps only when its rule inputs change.
- Acceptance: B-720, B-721, B-722.
- Risks: rows during a load are up to a few minutes behind (they are exact at the end). Metadata that changes without a new title or a step of the genre detection does not recompute the Top lists.
- Measurement (build host, Robolectric, invented playlist: 189,000 movies, 51,000 series, 56,000 channels, database mode, 2328 titles with metadata, 1156 pages; a throwaway test, not in the project). The "before" run asks for the Top lists at every step, as the diagnostics log showed. **These are host values, not device values.**

  | | steps | collections | Top lists | total |
  |---|---|---|---|---|
  | before | 29 | 3.2 to 3.3 s | 12.9 to 13.5 s | 16.1 to 16.8 s |
  | after | 6 | 0.6 s | 0.5 to 0.6 s | 1.1 to 1.3 s |

  The final collections (keys, titles, order; hash compared) were the same before and after. The run does not cover the rebuild of the Home data itself or `HubHide`.
- Test results: `testDebugUnitTest` 3638 tests, 0 failures, 2 skipped; `assembleDebug` ok; behaviour, UI, focus, translation and protected checks ok; Home drawn once with the screenshot tool.
- Status: done in code, **not device tested**.

## Device test steps

See B-720 to B-722 in `docs/BEHAVIOUR-REGISTER.md`.
