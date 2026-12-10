# T-191 – "Playlist deletes by itself" on Fire TV (issue #112): state check and one log line

## Goal
Compare all comments of #112 with the code on `dev` and say what is fixed and what is not. Docs and one log line.

## The comments (4, 21 Nov to 30 Nov 2026)
1. A second reporter loses the playlist only on a Fire TV, never on Google TV (1.4.4).
2. Our reply (25 Nov): a list that cannot be read is no longer overwritten (1.4.4); the app no longer creates a new key when the old one cannot be read for a moment. Hypothesis, not verified.
3. Closed on 30 Nov, then **reopened**: log of a 1.5.2 device, "The saved playlist list could not be decrypted" right at the start. The saved list is kept, but "the fix for this case is not done yet".
4. No answer from the reporters about restarts or a newer version since 25 Nov.

Related: #255 (contributor proposal, topic 2: the keystore is not ready right after a box restart), answered on 9 Dec; its fix is on `dev` as T-175.

## What the code does now (read on `dev`)
- `Secrets.key()` (`SecretsLogic.keyAction`): an alias that exists but cannot be read is never replaced by a new key (no silent new key, which would make the stored list unreadable for good). Present since 1.5.x.
- `PlaylistStore.ensureOnce`: when `lists_enc` cannot be decrypted, the app starts empty but keeps the copy (`unreadable`, log line "The saved playlist list could not be decrypted"), shows the notice on the empty home screen, and **retries about 12 times, 5 s apart, at the start and on every resume** (`retryUnreadable`, T-175, B-166). A recovered list is merged back with the playlists added in the meantime (`PlaylistListLogic.merge`); every unreadable copy is kept in `lists_enc_stash`, nothing is deleted unless it was read.
- Tests: `PlaylistListLogicTest`, `SecretsLogicTest` (pure logic). The keystore itself cannot be tested without a device.

So the 30 Nov case "the list does not come back by itself" is covered by T-175 **if the key returns** (box start, keystore late). The 30 Nov comment is outdated: that fix exists on `dev`, it is not released yet.

## Not fixable in code
If the key is gone for good (the keystore of that Fire TV lost it), the saved list cannot be decrypted by any retry. The only ways to bring it back are a copy outside the keystore (a backup file, or the optional Google Drive sync, which stores playlists encrypted with the user's sync password). A plaintext copy would weaken the protection of logins (CLAUDE.md section 10) and is not proposed. Whether the Fire TV loses the key permanently or only late is **unknown**; no report says which, and no log shows the retry result yet.

## Possible small improvements (not done)
- A log line when `retryUnreadable` gives up. **Done**: success already had one ("Playlists were read from an earlier stored copy"); `retryUnreadable` now writes "Saved playlists: still not readable after N tries (secure key late or missing)" when copies are left after its tries. No other change; no pure test possible (Android store), device step in B-166.
- On the empty home screen, point to "Restore backup" and to Google Drive sync when the list stays unreadable. UI text: needs your decision (new translated strings).

## Next step (needs the maintainer)
Post an update (draft, not posted): "The fix for the box restart case is in the next version: the app keeps the unreadable list, tries to read it again for about a minute at the start and every time you return to the app, and merges the playlists back. If your Fire TV lost its secure key for good, the list cannot be restored; please keep a backup (Settings > Storage) or turn on Google Drive sync. Please update, restart the box and tell us whether the playlist is still there; if not, paste the report from Settings > Diagnostics." Keep #112 open until a reporter confirms.

## Documentation
`CHANGELOG.md` (one internal line), this file.

## Test results
None: the one log line is not compiled or run; device step in B-166.

## Status
analysed; one diagnostics line added (`PlaylistStore.retryUnreadable`), not compiled. #112 stays open until the next release is tested on a Fire TV.
