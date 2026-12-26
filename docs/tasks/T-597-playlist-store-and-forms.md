# T-597 - Playlist store and playlist forms

## Goal
Settings and choices of the user are no longer lost or wrong when a playlist is added, edited or moves to a new address
(audit findings S16-13, S16-14, S16-15, S16-18, S16-19, S16-20, S16-21, S15-05, S2-17).

## Affected files
`AddPlaylistScreen.kt`, `PlaylistStore.kt`, `PlaylistEditDialog.kt`, `PhoneEdit.kt`, `ContentChoiceStore.kt`,
`ContentChoiceLogic.kt`, `ImportFiles.kt`, `XtreamFirstLogic.kt`, new `PlaylistFormLogic.kt`, tests. No stored name, key or format changed.

## What changed
- S16-13: "Add" with a saved address writes backup servers and identifier only when the user changed them in the form.
- S16-14: a new address takes the content choice along when it is certainly the same playlist: Xtream with the same user on the
  same server, or the same user and password on another one; a portal with the same address and MAC; any Xtream login while a
  login file is set. Otherwise nothing is carried (another user on the same server, another M3U address, another portal).
- S16-15: a login file set on another list than the main one refreshes that list; it is no longer shown under the main name.
- S15-05: content types are stored first, the address is checked next; the list is rebuilt only if no switch does it.
- S16-19: the edit window follows its playlist by address.
- S16-20: the add form starts with the stored box model and identifier after an interrupted entry.
- S16-21: two constant regular expressions.
- S16-18: a copy in `imports` made in this app run that never became a playlist is removed at a later import (after 10 minutes).
- S2-17: a login known to load through the API tries `get.php` once after 401/403. A list without movies and series does not
  replace a stored copy. When `get.php` refuses as well, it is not asked again until the app ends.

## Not done
- S16-19, rest: when the edited playlist is the last one and another one is deleted from the phone, the window closes (it no
  longer opens by itself later). Following it needs the condition in `SettingsHub.kt:1606` (not a file of this task).
- S16-18, rest: older leftovers in `imports` stay. A sweep of the whole folder could delete files that an unreadable stored
  list or "Undo last restore" still names.
- `reapplyLanguages` (from T-580): unchanged. Freeing the titles for real also removes the way back after a cancel (S2-24).
- S21-08, S21-09: left out as ordered.

## Risks
- S2-17: one more request (`get.php`) for a login the provider refuses with 401/403 only; once per app run when both refuse.
  As in T-529, a success keeps the login on `get.php`.
- Merge review, S16-18 (closed afterwards): a copy that was ever stored as a playlist in this run is no longer looked at, so a
  playlist that a restore removes keeps its file for "Undo last restore".

## Test results
Full suite 4445 tests, 0 failures, 2 skipped (before: 4435); `assembleDebug` built. `protected-check` (origin/dev), `ui-check`,
`focus-check` and `untranslated-check` pass. `behaviour-check` misses one marker, of B-021 (the line got a parameter, see below).
Not device tested.

## Test steps for the maintainer
1. Settings > Playlists > add a playlist that is already saved and has a backup server: after "Add" the backup server is still there.
2. Choose categories for an Xtream playlist, then change its password in "Edit": the left-out categories stay left out.
3. Set a login file on a list that is not the main one: the main list stays on screen.
4. On the phone page change the content switches and the address of the main list together and save: both are applied.
5. Open "Edit" for the second of three playlists and delete the first from the phone: the window still shows the second.

## Status
Done in code.

## Texts for the shared files

### CHANGELOG.md
- Adding a playlist that is already saved no longer removes its backup servers or changes its identifier.
- A new password or server of a playlist keeps the categories you left out.
- A login file on a second playlist no longer shows its titles under the name of the main playlist.
- Content switches and a new address saved together are both applied, on the TV and from the phone.
- The "Edit" window stays with its playlist when another playlist is deleted from the phone.
- A login that always loaded through the provider's API now tries the playlist address when the API refuses it.
- After an interrupted entry the form keeps the box model and the identifier choice.
- Copies of playlist files from failed or cancelled loads are cleaned up.

### docs/BEHAVIOUR-REGISTER.md
### B-877 Playlist settings and choices survive adding and editing
- Expected: "Add" with a saved address keeps backup servers and identifier unless changed in the form. A new address of the
  same playlist keeps the content choice. Content types and address saved together are both applied. A login file on another
  list does not change what is shown. The edit window stays with its playlist.
- Code markers: `PlaylistFormLogic.writesBackups`, `PlaylistFormLogic.samePlaylist`, `ContentChoiceStore.carry`,
  `typesChanged` in `replaceAddressAsync`, `loginFileSet`, `PlaylistFormLogic.follow`, `triesListAfterBlock`.
- Test steps: see `docs/tasks/T-597-playlist-store-and-forms.md`. Not device tested.

Changed marker of B-021, to replace the old one:
- Marker: `if (addressChanged) PlaylistStore.replaceAddressAsync(ctx, index, newAddress, typesChanged = ch.mode)` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`

### docs/TESTING.md
| T477 | Playlist forms and store: saved address on "Add", content choice on a new address, edit window, blocked API (`PlaylistFormLogicTest`, `XtreamFirstLogicTest`) | JVM | Device steps in T-597 |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-597 (B-877, T477): S16-13/14/15/18/19/20/21, S15-05 and S2-17 done in code, not device tested. Open: S16-19 last-position case (`SettingsHub.kt`), `reapplyLanguages`.
