# IPTV sources (loading)

Only the parts that were checked against the code are listed here. Everything else about playlist sources is described in `ARCHITECTURE.md`; unknown details are not listed.

## Xtream loading: parallel requests (T-273)

- `XtreamApi.verify` reads `max_connections` from `user_info` (text or number; missing, zero or unreadable = unknown). `XtreamWorkersLogic.workers` turns it into 1 to 3 parallel requests, 3 when unknown (same rule as the reference app).
- `XtreamApi.write`: the channels run on the calling thread, movies and series on a pool of `workers - 1` threads. With one connection the pool is absent and movies and series are fetched after the channels. A semaphore with `workers` permits holds every list request, so the per-category requests and the kind requests together never exceed the limit.
- Per-category path (content choice, at most 60 categories kept per kind): rounds of up to `workers` categories; the first of a round is read straight into the list, the others into buffers on helper threads, handed over in the original order. A failed category request is asked again at most twice (pauses 0.4 s and 1.2 s), only while none of its entries has arrived.
- A part that fails in parallel is asked again alone (unchanged).
- Diagnostics: one line "Xtream: N parallel requests, max_connections M, K refused or repeated" per load. Numbers only.
- Open: the field name `max_connections` is the standard Xtream one and **unverified** against our providers; load time not measured (TECH-DEBT row 29).

## Xtream loading: list streamed into the parse (T-274)

- A load that goes straight through the provider's API (login marked for the API, or categories chosen before the download), with a stored list, without a pending or requested question and without a fresh raw file to reuse, does not write `pl_<key>.m3u`: `PlaylistStore.buildStreamed` starts `XtreamApi.write` on a thread whose Writer is a `LinePipe` (`XtreamPipeLogic.kt`), and `buildOnce` reads the pipe instead of the raw file (`readThrough`, the same code as the file read: the compressed copy `pl_<key>.m3u.gz` is made from the same text). The producer starts with the first read, so a load that is turned down before the parse makes no request.
- Same text, same result: `M3uParser`, ids, byte sizes (`Stats`), `CatalogWriter` (temporary file, rename at the end) and the connection gate of T-273 are unchanged. Lone surrogates become `?` in the pipe, as the UTF-8 file did. JVM test: `XtreamPipeTest`.
- The end of the stream is only given after `write` returned, the list has entries and the series times are saved. Any producer or parse error, a refused start (language count, memory mode) or a database failure drops the new database file and the same load runs through the file path (`download*`, `build`) with its retries and questions. A cancel ends the load as before.
- Sizes: `src.length()` is replaced by 12 times the stored list (`XtreamPipe.sizeEstimate`) for the storage check and the window size; the real size is not known while streaming. The loading screen shows the growing size without a percentage.
- Movies and series are still fetched in parallel into temporary files and copied into the pipe after the channels: only the channel part overlaps with the parse. Rollback: `XtreamPipe.ENABLED = false`. Gain **not measured** (TECH-DEBT row 30).

## M3U header tags (T-379a)

The M3U parser (`Models.kt`, `entries()` with `StreamHeaderLogic.Collector`) reads these tags for the next address line and resets
them after it: `#EXTVLCOPT:http-user-agent=`, `http-referrer=` / `http-referer=`, `http-origin=`;
`#KODIPROP:inputstream.adaptive.stream_headers=` and `...common_headers=` (URL-encoded `k=v&k=v`); `#EXTHTTP:{flat json}`; the
`#EXTINF` attributes `http-user-agent="..."`, `http-referrer="..."`; and a `|k=v&k=v` suffix on the address itself. Priority: suffix in
the address, then the tag lines, then the `#EXTINF` attributes. Only User-Agent, Referer, Origin and Cookie are kept (values without
control characters, at most 512 characters, at most 4 headers). They are stored with the address as a normalized suffix
`url|User-Agent=<encoded>&Referer=<encoded>` (also in the playlist cache and in history). The item id is the hash of the address as the
playlist wrote it, before the suffix is added, so favourites and history stay. Xtream and Stalker lists carry no such tags.
