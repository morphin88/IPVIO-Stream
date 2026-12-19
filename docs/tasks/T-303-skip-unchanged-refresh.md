# T-303 - Skip an unchanged refresh

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 5; plan in `docs/tasks/T-298-weak-device-playlist-import.md`.

## Goal
A refresh that downloads the same list does not parse it and does not rewrite the database (a weak device spends minutes and memory on that for nothing).

## Files
- `ListSignatureLogic.kt` (new, pure Kotlin): `storedSig` (CRC32 and length from the gzip trailer), `fileSig` (CRC32 over the downloaded file), `unchanged`.
- `PlaylistStore.kt`: `sameListAsStored(...)`, one early exit in `loadInner` between the download and `build`.
- `ListSignatureLogicTest.kt` (new): 7 tests.

## Decisions
1. **No new stored value.** The plan asked for a stored signature next to the playlist (needing approval). The stored whole list `pl_<key>.m3u.gz` is written from the exact parsed text and every gzip file ends with CRC32 and length of its text, so the trailer is the signature. Reason: no storage change, nothing to keep in step, nothing to back up or migrate; a missing or foreign file simply means "run the normal load".
2. **Compared after the download, before the parse.** The CRC32 is read from the finished file (one sequential read, no memory), not computed while it is written. Reason: the download code has several paths (M3U, Xtream file path, Stalker, upload); one check after them covers all with a small change.
3. **Skip only when everything matches:** the stored list is what the app shows (loaded from the stored copy, or already in memory for this playlist), the language selection with content mode equals the one the shown list was made with (`PlaylistMode.withMode(..) == shownHidden`), no language or content question is due, the list is not slimmed (F36), the download is UTF-8. Reason: any other case could show a stale or wrongly filtered list.
4. **Not done for the streamed Xtream path** (T-274: no file exists before the parse) **and not for `refreshCacheOnly`** (background refresh while the app is closed, no shown-language state to compare). Reason: a skip there needs a different design (a signature over the pipe, or a request before the stream); outside "smallest change". Open for a later task, measure first how often the streamed path sees an unchanged list.
5. **On a skip:** the raw download file is deleted (as `commitGz` does), the further shown playlists are renewed, the pending job is cleared (`finishSave`), the refresh counts as done (`PlaylistRefresh.markFor`). Not refreshed: the category order fetch (`fetchOrder`) and the EPG addresses, which come from the same list text.

## Acceptance (device)
Reload the same M3U address twice: the second time Diagnostics shows "list unchanged since the last load, parse and database write skipped" and the list is as before; a changed list or language selection runs the full load.

## Risks
- A provider that only reorders entries gives a new signature: only a lost saving.
- A provider that changes the category order but not the list: the order is not refreshed until the list changes (unverified how often).
- The check reads the downloaded file once more (a CRC pass; no memory).

## Test results
- `ListSignatureLogicTest` 7/7 (kotlinc 2.0.21 embeddable compiler + JUnit 4.13.2, not Gradle). Not run: the change in `PlaylistStore.kt` (not compiled here), Gradle, device.

## Follow-up 16 Dec 2026 (weak1 emulator test): streamed refreshes were never skipped
- Finding (autotest-1 of the weak1 run): the reload of the Xtream login parsed all 297,008 entries again ("Xtream: list streamed into the parser … 2757984 ms"), no line "list unchanged since the last load". Cause in the code: the skip lives in the file path (`sameListAsStored` after `downloadWithRetry`), but `buildStreamed` (T-274) runs first and, with a stored list and a login marked for the API (every Xtream login since T-300), always streams. A streamed load parses while it downloads and cannot compare first.
- Change: `XtreamPipe.eligible(..., storedSigKnown)`: no streaming when the stored list has a gzip signature; the load takes the file path and T-303 can skip. `XtreamPipe.ENABLED` unchanged. Test: `eligible` with `storedSigKnown = true` is false (scratch run with kotlinc: OK; `XtreamPipeTest` itself needs org.json and runs in CI).
- Cost: a changed list takes the file path (raw file written and read again, as before T-274) instead of the stream. The saving of the stream was never measured; an unchanged refresh (the usual one at the start) now costs one download and a CRC32 instead of a full parse and database write.
- Unverified: whether the provider's API text is the same between two downloads (a field that changes per request would give a new signature every time; then the file path only costs a little). Device test: B-312, second refresh must show "list unchanged since the last load".
