# T-170: Partial update of playlist credentials without re-adding (issue #227)

**Status:** ids checked and implemented as an id alias (approved by the maintainer; not compiled, not device tested). Earlier: analysed, plan only. Not implemented: changing the address of a stored playlist changes its storage key, and favourites, resume positions and the cache are keyed by it (CLAUDE.md sections 5 and 6: storage format, user data).
**Issue:** #227, "Feature request: partial update of playlist credentials without re-adding the playlist".
**Behaviour entries:** none yet; a new entry is needed with the decision.

## Goal

A stored Xtream playlist can change host, user, password or backup servers without deleting it. Favourites, resume positions, my list and the cache stay.

## Checked on origin/dev (a791ba3)

- The playlist is stored under the key `key(url)` of its address (`PlaylistStore`). The address contains the login (`XtreamLogic`, `…/get.php?username=…&password=…`).
- Favourites and resume data are keyed by item id. Movie ids come from `e.url.hashCode()` (`Models.kt`, movie branch), so an address change can change the ids of movies. Series keys come from the cleaned title (`SeriesKeyLogic`), not the address.
- **Correction (later session, code read):** an address edit exists. Settings > Playlists > Edit ("Edit playlist") has the field "Playlist address" (Xtream: the get.php address with user and password), and "Apply" runs `PlaylistStore.replaceAddress` (T-082, B-021, `PlaylistEditDialog.kt`). It checks the new address first, moves mode, refresh plan, backup servers, shown state, user-agent option and sublists to the new key, then deletes the old files and starts the new list. Backup servers are editable in the same dialog.
- **What is still open:** (1) `replaceAddress` does not move favourites, resume positions, "my list" or watched marks. Their keys are item ids, and movie ids derive from `e.url.hashCode()`, so a changed user or password changes the id (unverified on a device, see the next bullet). (2) The Xtream login is one address field, not separate host, user and password fields (done later, see below). (3) The cache is rebuilt (the new list is downloaded), which the issue accepts as long as user data stays.
- The original text of this plan said: "There is no edit of the address in the app: the playlist is added again (`AddPlaylistScreen.kt`, the Xtream fields user, password, server, backup servers). The phone edit (T-082, `PhoneEditLogic.kt`) edits names and settings, not the login.
- Backup servers exist (`HostFailover`, `AddPlaylistScreen.kt:295`).

## Affected files (if approved)

- `PlaylistStore.kt`: a "change address" step that moves the stored list, cache, favourites, resume and "my list" entries from the old key and old item ids to the new ones. This is the risky part.
- `AddPlaylistScreen.kt` or the playlist edit dialog: an "Update credentials" action (new texts in 15 languages).
- `PhoneEditLogic.kt` (phone edit, optional).
- `Backup.kt`: stored keys are in the backup; a changed key must not orphan a backup entry.
- Tests: pure logic for the key and id mapping (JVM).
- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`.

## Risks

- User data: favourites, resume positions and "my list" would be lost or point to the wrong title if the item ids change. Movie ids depend on the address.
- Storage format: the cache and the database (database mode) are keyed by the address; a migration has to be exact or the stored data must be rebuilt.
- Wrong login saved by mistake: the old login is gone. A confirmation and a test login before the change are needed.

## Options

**A (recommended, smallest): keep the old playlist and add a new one with the same name, moved over.** Option "Update credentials" that tests the new login first, then re-keys only the stored list and the playlist's own settings (name, plan, favourites by title key). Items whose ids change are re-linked by title. Needs the migration logic and tests.

**B: an "Update credentials" action that only changes the saved login for the same key.** The key includes the address, so this is only possible if the key ignores the login. Changing the key rule is a storage format change (CLAUDE.md section 6). Not recommended without a migration.

**C: no change; add the new login as a new playlist and remove the old one (the current way).** No risk; the issue is not met.

**Recommendation:** C now, and A only after a migration plan with the maintainer. Do not implement the migration without a test on real data.

## Open questions for the maintainer

1. Approve option A (migration with re-linking), or keep C?
2. Should favourites and resume positions be moved by title (lossy for titles that changed) or only kept when the ids are unchanged?
3. Does the phone edit need the same action (T-082)?

## Test steps for the maintainer (once implemented)

1. Add an Xtream playlist, mark two favourites, start one movie to a position.
2. Use "Update credentials" with the same server and a new password: the test login is checked, the favourites and the resume position stay.
3. Enter a wrong password: the old playlist stays unchanged, an error is shown.
4. Restart the app: the playlist still loads with the new login.

## Documentation needed after a decision

- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/IPTV.md`, `docs/tasks/TRANSLATION-QUEUE.md`.

## Test results

- Checks run: code read on `origin/dev` (a791ba3). No build, no JVM test, no device test (no Android SDK or device here).

## ID check and implementation (later session)

**Checked (code read):** the id of a movie and of a live channel is `e.url.hashCode()` (`Models.kt`, movie and live branches). The Xtream API download builds the same kind of text with `XtreamLogic.liveUrl/movieUrl` (`base/live/user/pass/id.ts`), so the id contains server, user name and password. A change of any of them changes every movie and channel id. Series use a key from the cleaned title and are not affected. So favourites, history and resume points of movies and channels were lost on an address change (`replaceAddress` moved only mode, refresh plan, backup servers, sublists).

**Decision (option compared with a data migration):** a migration would have to rewrite about 40 preference stores with different formats (`Backup.NAMES`), each a risk for user data. Instead an id alias keeps the ids: `IdAliasLogic.stable` rewrites the stream address back to the login the ids were first made from before the hash is taken; playlists without an alias are untouched and no stored data is rewritten.

**Files:** `IdAliasLogic.kt` (pure), `IdAlias.kt` (holder, key `id_alias_enc` in the `ipvio` preferences, encrypted with `Secrets`, plain fallback like the list), `Models.kt` (two lines: ids via `IdAlias.idOf`), `PlaylistStore.kt` (`IdAlias.load` at start; `replaceAddress` sets the alias before the new list is parsed, takes it back when the new address fails, saves it on success; refuses while stored aliases cannot be read yet), `IdAliasLogicTest.kt` (9 tests, not run), B-170, CHANGELOG.

**Not done:** separate fields for host, user name and password in the edit window (the address field stays; a UI change with new texts in 15 languages, not part of this step). Non-Xtream M3U and Stalker playlists. Ids lost by earlier address changes. Backup of the alias.

**Risks:** the stream addresses in the list must start with the get.php host (true for the Xtream API path; a provider that lists streams on another host keeps the old behaviour). The alias holds logins: encrypted like the playlist list; with no keystore it is plain text, as the list is. A late keystore after a box start: the alias is read again every 2 s while it cannot be read, so ids made in that window could differ (unverified; same cause as #255 topic 2).

## Separate fields (approved by the maintainer, later session)

- `PlaylistEditDialog.kt`: for an Xtream get.php address three fields (server, user name, password with eye) replace the address field; Apply builds the address with `XtreamLogic.withLogin`; unchanged fields keep the address byte for byte (no spurious reload). `AddPlaylistScreen.kt`: `EyeToggle` made `internal` (no other change).
- `XtreamLogic.withLogin` (pure): keeps the script and the other parameters and their order; uses `PlaylistLogic.xtreamUrl` to check the server. `XtreamWithLoginTest.kt`: 6 tests, not run.
- No new UI text: "Server (z. B. http://server.tld:8080)", "Benutzername" and "Passwort" are the keys of the add screen, already in all languages.
- B-171, CHANGELOG. Not changed: the phone edit page (`PhoneEditLogic`, `/b`); it still edits the address as one field. Open: layout of three fields in the 760 dp window on phone and tablet (unverified).
