# ADR 0012: Smart category storage – a small SQLite cache plus SharedPreferences per profile

## Status

Accepted (maintainer, 22 Dec 2026: decisions D1 to D3 of the plan `docs/tasks/T-276-smart-categories-PLAN.md`; the plan had the marks as a table, T-276b moved them to the preferences file because the backup covers only those). Implemented in T-276b, not called by the app yet. Not device tested.

## Context

Smart categories (T-276, issue #466) need two kinds of data:

1. **TMDB answers**: for each of the 60 keyword lists, movies and series, up to 500 TMDB ids in TMDB's order, how far the list is loaded, and the age rating per title and country for the Kids hub. The same for all profiles and playlists. Can be loaded again at any time, but costs up to 2,950 requests.
2. **What the user chose**: switches, age of the Kids hub, switched-off collections, marks by hand. Small user data, per profile.

Options for 1: a text cache file as for Discover (ADR 0011), plain SQLite as for the playlist (ADR 0007), Room (new dependency). The lists arrive page by page over a long time and must survive an interruption. A text file would be rewritten as a whole for every page.

## Decision

- **TMDB answers:** `files/smartcat.db`, plain SQLite, tables `coll_title`, `coll_state`, `age`. Statements in `SmartCatDbLogic` (pure, tested), run by `SmartCatStore`. One loaded page and its state are one transaction.
- **A cache:** another schema version drops and rebuilds the tables. Not in the backup. No user choice is stored there.
- **Refresh in place:** a page replaces only the titles in its place, so a collection does not shrink while it is loaded again. A changed rule (`version`) removes the old titles at once.
- **User choices:** SharedPreferences file `ipvio_smartcat` per profile through `Profiles.sp` (`ipvio_smartcat`, `ipvio_smartcat_p<ID>`), keys in `SmartCatPrefsLogic`. It is in `Profiles.SCOPED`, so deleting a profile clears it.
- **Marks** use the title key `Item.mk`, not the playlist id, so they survive a playlist refresh. At most 5,000 per profile; a further one is refused instead of dropping an old one.
- No Room, no new dependency.

## Consequences

- No existing file, key or table changes. No migration.
- The database file is created by the first call of `SmartCatStore`. While smart categories are off nothing may call it.
- A provider that renames a title gives it a new title key; its mark no longer applies.
- Since T-276h `ipvio_smartcat` is in the backup, without the consent keys (`SyncLogic` device-only keys); `smartcat.db` is not.
- 50,000 rows take about 2.5 MB (measured with desktop SQLite). Speed on a Fire TV is not measured.
