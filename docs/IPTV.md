# IPTV sources (loading)

Only the parts that were checked against the code are listed here. Everything else about playlist sources is described in `ARCHITECTURE.md`; unknown details are not listed.

## Stalker portals: serial number and device IDs (T-738)

- `StalkerLogic.profileExtra` sends `sn`, `device_id` and `device_id2` with `get_profile`. A value entered by the user is always sent unchanged.
- "Automatic" (default): an empty `sn` is the first 13 characters of the MD5 of the MAC address, an empty `device_id` its SHA-256, an empty `device_id2` the value of `device_id`. Always the same values, nothing random.
- "Send empty": each empty field is sent as an empty parameter, looked at on its own. The parameters stay in the request.
- Stored only for "Send empty", as `#ids=empty` at the end of the stored login; any other value means "Automatic". Phone field: `ids`.
- `Source.key`, the number in the play addresses, leaves the choice out. Ids of channels and movies are the hash of these addresses, so favorites, history and resume points stay when it is changed. `StalkerApi` therefore compares the whole login before it uses a session again.
- The same portal stored twice, once per choice, has one key: a play address uses the login of the main playlist, otherwise the first one in the list.
- Changing the serial number, a device ID, the box model or the MAC address still changes the key and with it these ids (as before T-738; the aliases of T-170 are for Xtream only).
- Backups with playlists and the live sync carry the choice in the address. A version without T-738 ignores and drops it and sends the automatic values.

## Jellyfin

A window of its own under Settings > Playlists > "Own servers" (T-709, T-713), not a playlist: movies, series and episodes with posters, direct play (`/Videos/<id>/stream?static=true`), no conversion by the server, no Quick Connect, no progress sync.

## Tvheadend

Add the server's channel playlist as an M3U address, for example `http://<server>:9981/playlist/channels`. The guide `/xmltv/channels` of the same server is then loaded by itself (T-708). Works with open access or with an access code in the address (`?auth=…`, Tvheadend "persistent authentication"; not tested). Login with user name and password, channel tags as categories and recordings on the server are not supported.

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

## ClearKey DRM in M3U lists (T-680, #347)

Read from `#KODIPROP:inputstream.adaptive.drm=` (JSON) and `...drm_legacy=` (`org.w3.clearkey|second|headers`), following the
[Kodi DRM guide](https://github.com/xbmc/inputstream.adaptive/wiki/Integration-DRM). `drm` wins over `drm_legacy`. Code:
`ClearKeyLogic.kt` (parser, pure Kotlin), `ClearKeyDrm.kt` (Media3).

| Given | Supported |
|---|---|
| `license.keyids`, or `kid:key[,kid:key]` (32 hex digits each, a KID also with dashes) | yes |
| `data:` URI with a W3C Clear Key license (`server_url` or second legacy field) | yes |
| ClearKey license server (`http`/`https`), with `req_headers` or the third legacy field | yes |
| No keys and no server (address named in the DASH manifest) | passed on to Media3, untested |
| Widevine, PlayReady, WisePlay | no; the entry plays as before |
| `req_params`, `req_data`, `init_data`, `priority`, `force_single_session` and other `drm` fields | ignored |
| Old `license_type` / `license_key` properties | no |
| ClearKey with HLS | no (Media3 has no HLS ClearKey; plain HLS AES-128 works as before) |

The data is stored with the address as further suffix parameters `x-ipvio-clearkey=...` (also `-url`, `-headers`), in the same
places as the header suffix: playlist cache, playlist database and the resume points on this device. No new key, file or column.
Older app versions cut these parameters off. Backups and sync carry resume points without their address (T-622), so the keys do
not leave the device through them. The stored whole list (`pl_<key>.m3u.gz`) holds the playlist text as before, keys included.
`LangTagLogic.RULES` was raised to 3, so every playlist is read again once at its next refresh.

Keys are not written to logs or diagnostics. Encrypted entries cannot be downloaded. An external player gets the address without keys.
