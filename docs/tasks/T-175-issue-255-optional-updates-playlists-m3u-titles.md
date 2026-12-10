# T-175: Optional updates, playlists lost after a box restart, M3U titles cut at a comma (issue #255)

**Status:** topic 3 (M3U comma) approved as its own task and implemented (not compiled, not device tested). Topic 2 (playlist loss after restart) approved and implemented as well (not compiled, not device tested). Topic 1 (updates): the soft option is approved and implemented (not compiled, not device tested). The issue bundles three topics. All three touch protected areas or need a product decision (CLAUDE.md sections 5 and 6): the update flow (removal of features), the stored playlist list (user data, keystore), the M3U parser (IPTV core). Split into three tasks, one per topic, as the reporter offers.
**Issue:** #255 by an outside contributor, with a branch on a fork (not read or merged here; not trusted until reviewed).
**Behaviour entries:** B entries for the update flow, the playlist list and M3U parsing must be checked before any change.

## Topic 1: updates feel forced (product decision)

- Facts on dev: `update.json` carries `minSupportedCode` and `mandatory` (`AppUpdate.kt`, `UpdateInfo`); a window, a bell entry and a check at start exist (`MainActivity.kt` starts `AppUpdate.startCheck` after `UPDATE_CHECK_DELAY_MS`).
- The proposal removes the window, the bell entry, the auto-check switch and required updates, and deletes three files. That removes features and touches signing-adjacent update checks: approval needed (section 6). `release.yml` copies the highlights into `update.json` (section 18), so the notes flow is affected too.
- **Recommendation:** the soft option first: no update window while a channel is playing, and `mandatory` ignored unless the maintainer sets it for a broken release. Smaller, keeps the safety net. Decision is the maintainer's.

## Topic 2: playlists disappear after a box restart (bug)

- Claim: right after boot the Android keystore is not ready, `PlaylistStore.ensureOnce` cannot decrypt `lists_enc`, starts empty, and a later `persist()` overwrites the stored list. Not verified here; the code of `ensureOnce`, `persist` and `lists_enc_unreadable` has to be read before a plan is final.
- Touches user data and `Secrets`. A new additive key (`lists_enc_stash`) is a storage change: approval needed. No existing key may be renamed.
- **Recommendation:** treat as a high-value bug. First: do not write over an unreadable stored list (the smallest safe change), then the retry. Needs the code read and a pure-logic test.

## Topic 3: M3U title cut at a comma (bug)

- Verified on dev: `Models.kt` line 504, `name = l.substringAfterLast(',').trim()` takes the text after the last comma of `#EXTINF`. "Twilight, chapitre 2 : Tentation" becomes "chapitre 2 : Tentation". The reporter's idea (first comma outside quoted attributes) is sound.
- Risk: item ids and the series key must not change (favourites, history, resume). The reporter keeps kind, season/episode and series key from the old name. Needs a test with real lines (commas inside `tvg-name="..."`, no attributes, empty name).
- **Recommendation:** implement after approval as its own task with a pure `M3uNameLogic.kt` and tests. Check how many existing titles change (ids for movies derive from the address, not the title, per T-170).

## Next step

1. Maintainer: decide topic 1 (soft option or removal), approve topics 2 and 3 as separate tasks (suggested T-176, T-177).
2. Answer the contributor (the maintainer's call; I did not comment).

## Test results

Code read only (Models.kt, AppUpdate.kt). No build, no JVM test, no device test. The fork branch was not fetched.

## Topic 3 implementation (approved by the maintainer)

- `M3uNameLogic.kt` (new, no Android imports): `titleOf` (text after the first comma outside double quotes), `displayTitle` (falls back to the old name). `M3uNameLogicTest.kt`: 6 tests, not run.
- `Models.kt`: `Entry.title()`; used for the movie title and the live channel name. The movie year is read from the old name first, then from the full title. Kind detection, season/episode and the series key still use `Entry.name` (text after the last comma), so TV show keys, Resume and My list do not change.
- Ids: movie and channel ids come from `e.url.hashCode()`, unchanged. `Item.mk` (kind|title|year) of a movie with a comma changes with its title; unverified what reads `mk` (checked: only the title text differs for these movies).
- Not changed: titles of TV shows with commas stay cut (changing them would change the series key). A later task could add the whole title for display only.
- B-165, CHANGELOG.

## Topic 2 implementation (approved by the maintainer)

- Verified in the code first: `ensureOnce` read `lists_enc`; if `Secrets.decrypt` failed, `unreadable = true` and the list started empty; `persist()` kept only the first unreadable copy in `lists_enc_unreadable`, which nothing read back; one damaged entry stopped the whole parse (`getJSONObject` in a single try block). All as the issue describes.
- `PlaylistListLogic.kt` (new, org.json only): `parse` (skips damaged entries), `merge` (by address), stash helpers, `toJson`. `PlaylistListLogicTest.kt`: 8 tests, not run.
- `PlaylistStore.kt`: tolerant parse in `ensureOnce`; `persist()` also appends every unreadable copy to the new key `lists_enc_stash` (additive; `lists_enc_unreadable` kept and read) and writes with `commit()`; `retryUnreadable` (start: 12 tries, 5 s apart, started from `ensureOnce`; resume: one pass) and `recoverUnreadable` (decrypts waiting copies, merges, persists, removes only the copies that were read).
- `MainActivity.kt`: `onResume` calls `retryUnreadable`.
- Not changed: no key renamed, `Secrets.kt` untouched, plain-text fallback unchanged.
- Risks: `commit()` writes on the calling thread (a few small preference values). Merge appends recovered playlists at the end; `active` index is unchanged. A playlist the user deleted while a copy was unreadable can come back from that copy. Unverified on a box with a late keystore.

## Topic 1 implementation (soft option, approved by the maintainer)

- `Round17Logic.kt` (`UpdateLogic`): `HONOUR_REQUIRED = false`; `isRequired(..., honour = HONOUR_REQUIRED)` returns false by default; `promptVisible(available, dismissed, playing)`.
- `AppUpdate.kt`: `playbackActive`. `MainActivity.kt`: sets it from `playing != null`. `UpdatePrompt.kt`: the dialog uses `promptVisible`.
- `UpdateLogicTest.kt`: the required-update test passes `honour = true`; two new tests (optional by default, window waits for playback). Not run.
- Not changed: `update.json` format, `AppUpdate.kt` parsing, the bell entry, manual check, SHA-256 and signer checks, no file deleted. The full removal proposed in the issue is not done.
- Risk: a broken release can no longer force an update; the maintainer flips `HONOUR_REQUIRED` in a new release (older installs would then not honour it either, as they run the old code). The dialog appears right after the player is closed.
