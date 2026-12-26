# Architecture decision records

| ADR | Title | Status |
|---|---|---|
| [0001](0001-no-r8-for-now.md) | No R8 for now | Superseded by 0005 |
| [0002](0002-german-text-as-i18n-key.md) | German text is the translation key | Accepted |
| [0003](0003-shared-prefs-no-database.md) | SharedPreferences and files, no database | Accepted; for playlist titles superseded by 0007 once accepted |
| [0005](0005-r8-whole-app.md) | R8 over the whole app, own code kept | Accepted (released in 1.4) |
| [0006](0006-branch-model-and-release-pipeline.md) | Branches main and dev, release pipeline, tests per change | Accepted |
| [0007](0007-playlist-titles-in-sqlite.md) | Playlist titles in an on-device SQLite database | Accepted (T-108) |
| [0008](0008-playlist-database-default.md) | Playlist database as the default for every playlist | Proposed (T-271) |
| [0009](0009-database-first-start.md) | Database-first start, usable within 2 s | Proposed (T-284) |
| [0010](0010-xtream-categories-in-background.md) | Xtream categories filled in the background | Proposed (T-306), plan only |
| [0011](0011-discover-storage.md) | Discover storage: SharedPreferences per profile plus a cache file, in the backup | Accepted (T-275, decisions D1 and D5) |
| [0012](0012-smart-category-storage.md) | Smart category storage: a small SQLite cache plus SharedPreferences per profile | Accepted (T-276, decisions D1 to D3) |

Number 0004 was never merged into `main`. It existed only on the old branch `perf/T-007`. Number 0010 is used on the branch `claude/pensive-feynman-4k6z11` (not in this branch yet). Numbers are not reused.

One record per architectural decision, not per small change. Format: Status, Context, Decision, Consequences.
