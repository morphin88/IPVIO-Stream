# ADR 0007: Playlist titles in an on-device SQLite database

## Status

Accepted (2026-12-01, after the measurements of T-108a; choices left to the assistant by the maintainer). Supersedes ADR 0003 for
playlist titles only.

## Context

- All shown titles of a playlist are held in working memory as one `List<Item>` (`PlaylistStore.rawChannels`).
- The playlist may use at most `maxHeap * 0.40 / 0.65` bytes of list (`LoadLogic.budget`). On TV sticks with a 256 MB heap limit
  that is about 157 MB of list, fewer than 500,000 titles. Users then get "The chosen content is too big for this device's
  memory. Please choose fewer languages." and many read it as a full disk.
- `android:largeHeap` is already on; more heap is not available.
- Well-known IPTV apps keep titles in SQLite and page through them (common knowledge, not verified in their closed code).

## Decision

- Movies and series of a playlist are stored in one SQLite database per playlist (`pl_<key>.db`), written by the existing parser,
  read by screens in pages.
- Android's framework SQLite (`SQLiteOpenHelper`) is used, no new dependency (Room would need approval and an annotation processor).
- The database is a rebuildable cache of the provider's list, not user data: it is not in the backup.
- User data (favorites, history, resume positions, settings) stays in SharedPreferences and files (ADR 0003 still applies there).
- Item ids stay `url.hashCode().toString()` and `"s_" + key`.
- Live channels are loaded from the database into memory at start (proposal, confirmed in T-108a).
- Speed is a hard requirement: no point of the app may get slower (targets S1–S10 and Rule 0 in `docs/tasks/T-108-playlist-database.md`).
  Keyset paging, read-ahead page cache, results precomputed at load time, no database access on the main thread.

## Measurements (T-108a, 2026-12-01)

JVM and host measurements, no device (details: `docs/tasks/T-108-playlist-database.md`, "T-108a results"):
- Today about 570 B of heap per title on Android 7 and about 400 B on Android 8+ (plus the search key). With a 256 MB heap about
  160,000 to 230,000 titles fit; 500,000 cannot fit.
- With the database about 27 MB stay in memory at 500,000 titles (live channels, packed search keys, page cache).
- Database on disk about 290 B per title with episodes stored as one block per series and address prefixes split.
- Android 7 ships SQLite 3.9.2 (Android documentation): no row values, UPSERT, window functions or FTS5. Paged sort orders use
  precomputed rank columns.
- Search: packed search keys recommended instead of FTS4 or `LIKE` (same results as today, faster than `LIKE`).

Decided: the proposed final schema and packed search keys (task file, "Decisions after T-108a").

## Implementation notes (T-108b, 2026-12-01)

- The item id index is **not unique**: the same address can be listed in several categories, and `hashCode` ids can collide.
- The finished file has no journal (built with `journal_mode=OFF` in `pl_<key>.db.tmp`, flushed, then renamed over the old
  file in one step). It is never written after that, so readers can open it read-only and no `-wal` file can belong to an
  older copy.
- Rank columns are filled after the insert: one sorted read per order, then one update pass in rowid order (measured on the
  host: about as fast as a separate rank table, and rows are inserted with placeholder ranks of the same size).
- `merge_key` holds the lower-case title and the year (separator U+0001); it gives `Item.mk` and the title order. There is no
  `title_norm` column; search uses packed keys (T-108c).

## Implementation notes (T-108c, 2026-12-01)

- Read access goes through `Catalog`: one read-only connection per file, never on the main thread, closed before the file is
  replaced or deleted. Pages use keyset paging on `ord` (category) or the rank columns; positions follow from the keys where
  they are dense, so no `OFFSET` is needed.
- Android binds every query argument as text. Number arguments are written as `CAST(? AS INTEGER)`: a column with a unary
  `+` (used to steer the index choice) has no affinity and would never match a text argument.
- Packed search keys are a separate file `pl_<key>.keys`, tied to the database by a stamp in `meta`. They are memory-mapped
  and searched in 64 KB pieces copied into one array (same speed as arrays on the host, about 0.1 MB instead of 11 MB of Java
  heap at 500,000 titles); arrays are the fallback.
- A category sorted by a rank order uses `(kind, grp, ord)` and a temporary sort; a `(kind, grp, rank_*)` index is added in
  T-108e only if the device measurement asks for it.

## Consequences

- RAM use for movies and series no longer grows with list size; the memory-driven language question goes away.
- New schema with a version number; a schema change rebuilds the database from the stored list or the provider (no migration of
  user data needed).
- Screens that today filter and sort a full list in Kotlin need queries; this is the bulk of the work (T-108e).
- More disk use than the gzip copy; a free-space check before the load is required.
- `PlaylistCacheIO` (`pl_*.bin`) is retired in T-108f/T-108g after an update path that keeps user data.

## Amendment (T-108e rest, T-108f, T-108g, 2026-12-01)

The maintainer left the choices of these stages to the assistant ("best balance"). Recorded in detail in
`docs/tasks/T-108-playlist-database.md` (decisions E13–E21, F1–F12, G1–G6). Changes to the decision above:

- **Two modes instead of one switch.** A playlist that fits the memory budget stays in the **memory mode** (today's path,
  `pl_<key>.bin`, every screen unchanged). A playlist that does not fit (the case that asked for languages or failed) uses the
  **database mode**: all titles in `pl_<key>.db`, and memory keeps a bounded **window** (live channels, the newest movies and
  series up to half of the budget, every title the user refers to). Reason: Rule 0 (never slower) and "same results as the old
  path" can only be guaranteed where the old path still runs; 54 readers of the in-memory list keep working on the window,
  and the screens that need the whole list (categories, Browse, search, detail sources and versions, list import) read the
  database. The test build uses the database mode for every playlist.
- **`pl_<key>.bin` is not retired.** It stays the fast-start snapshot in both modes (memory mode: the list; database mode: the
  window, the same idea as D7). The clean-up (T-108g) deletes only the stored whole list `pl_<key>.m3u.gz` after a verified
  database and is switched off until a version with the database was released once.
- Home rows, genres, Top lists, Trakt sync and the phone remote use the window in the database mode (documented limits).
