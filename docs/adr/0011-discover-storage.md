# ADR 0011: Discover storage – SharedPreferences per profile plus a cache file, in the backup

## Status

Accepted (maintainer, 14 Dec 2026: decisions D1 and D5 of the Discover plan). Implemented in T-275b (store), T-275c (cache file) and T-275h (backup). Not device tested.

## Context

IPVIO Discover (menu area "Discover", T-275) needs two kinds of data:

1. **Settings and a small recommendation profile per app profile**: eight switches (`on`, `menuOff`, `picker`, `personal`, `learn`, `explain`, `autoUpdate`, `useHistory`), liked and "not interested" titles (`liked`, `disliked`, at most 500 each), mood counts (`moods`), the last shown results (`history`, at most 50) and the last picker choice (`last`). Small, written rarely, user data that should survive updates and travel with a backup.
2. **A candidate pool per playlist**: the shown playlist titles with TMDB metadata, one per TMDB title, at most 12,000. Derived data that can be rebuilt from the playlist database and the TMDB slim index at any time; about 1 MB for 12,000 titles (estimate in T-275c, not measured).

Options in the plan (section 11, D1): SharedPreferences plus a cache file; plain SQLite like the playlist database (ADR 0007); Room (new dependency).

The app keeps its user data in SharedPreferences and files (ADR 0003), per profile with the suffix `_p<ID>` (profile 0 without a suffix). The backup (file, Wi-Fi transfer, Google Drive) covers exactly the SharedPreferences names in `Backup.NAMES`; restore skips names it does not know.

## Decision

- **Settings and profile:** one SharedPreferences file `ipvio_discover` per app profile through `Profiles.sp` (`ipvio_discover`, `ipvio_discover_p<ID>`). It is in `Profiles.SCOPED`, so deleting a profile clears its file. Formats (newline-separated lists, tab-separated signals) are in `DiscoverPrefsLogic`.
- **Candidate pool:** a cache file `files/discover/pool_<playlist key>.tsv` (tab-separated, header with a format version and a validity stamp), database mode only, at most one file (pool files of other playlists are removed). In the memory mode the pool lives only in memory. The file is a cache: deleting it costs one rebuild.
- **No Room, no new database, no new dependency.**
- **Backup (D5 = yes):** `ipvio_discover` is the last entry of `Backup.NAMES`. The pool cache is not backed up.

## Consequences

- No schema migration. No existing store name, key or file name changed; `ipvio_discover` and the `files/discover/` folder are new.
- The Discover file goes into the backup file, the Wi-Fi transfer and the Google Drive backup (manual and daily automatic), one file per profile. It is not part of the live sync of Google Drive (that sync only merges fixed favorites and history keys).
- On restore it belongs to the area "Settings, profiles and hidden items" (`SyncLogic.categoryOf` default): restoring only "Favorites and lists" or "History and continue watching" leaves it as it is. When the settings area is restored, the whole Discover file of each profile in the backup is replaced (switches, liked and "not interested" titles, history), like every other settings file.
- Older backups (without `ipvio_discover`) restore as before and leave the current Discover data untouched. An older app version that reads a newer backup skips `ipvio_discover` (unknown name) and restores the rest.
- Restoring `on` brings the main switch of the other device along, including a stored "off". With no stored value the D3 rule decides as before.
- Size: at most about 1,000 short signal lines and 50 ids per profile; far below the 4 MB limit of a backup file (estimate, not measured).
- The pool is rebuilt on another device or after a restore; Discover works without it until the first build finishes.
- Unknown: how long the first pool build takes and how much heap it uses on a Fire TV stick with a very large playlist (not measured).
