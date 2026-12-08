# Behaviour register

This file lists user-visible behaviours that must not disappear when code changes. It is the record the maintainer asked for after a
Left-key regression (25 Nov 2026): a change to one screen silently broke a behaviour that had worked before.

## Rules

1. **Every new feature or changed behaviour gets an entry** here, in the same change. Entry = expected behaviour, the code marker that
   must stay in the code, and the manual test steps for the device.
2. **Every change to code that has an entry is checked against it.** Run `.claude/scripts/behaviour-check.sh` (read only). It fails when a
   marker is no longer in its file. Then go through the test steps of the touched entries before the change is reported as done.
3. **Removing a behaviour** needs the maintainer's approval (CLAUDE.md section 6). Remove its entry in the same change, and say so in the CHANGELOG.
4. The markers are a tripwire, not a proof. They show that the code is still there; only the device test shows that it works.
   Mark entries that have no device test yet as **not device tested**.

## Entries

Format used by `behaviour-check.sh`: one line `- Marker: \`text\` in \`path\`` per marker. The path is relative to the repository root.

### B-001 Movies and Series, list view: Left from the grid returns to the same category

- Expected: in a category (e.g. "Romance") press Down into the titles grid, then Left in the first column. Focus goes back to the
  category "Romance", not to a neighbour such as "Mystery". Fixed in 25 Nov 2026 with an explicit handler (the spatial focus
  search picked the row at the same height).
- Marker: `fun backToCategory()` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `ev.key == Key.DirectionLeft && i % cols == 0` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Expected (28 Nov 2026): going back from the grid to the category list does not move the list when the category is on screen (no jump).
- Test steps: Movies > Categories (list view). Move to "Romance", Down into the grid, Left. Expect "Romance", and the category list stays still. Repeat with Series, with a category that is not first, and after moving Down through the list so the category is in the middle.
- Status: fixed 25 Nov 2026, not device tested.

### B-002 Movies and Series: the selected category is remembered by name

- Expected: leaving a list and coming back restores the category that was selected, also after the list was rebuilt (#65).
- Marker: `CatMemory.selName` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps: select a category other than the first, open a title, go back. The same category is selected and the focus is in it.

### B-003 Live TV: Left from the grid returns to the same category

- Expected: same as B-001 for Live TV. Works since 1.4.x; checked on 25 Nov 2026.
- Expected (wrap, 25 Nov 2026): Up on the first category ("Playlist" or "Home") goes to the last category; Down on the last goes to the first. Same as the channel list and TV guide.
- Marker: `backToCategory()` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `GuideWrapLogic.wrapTarget(catFocusIdx, names.size` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `onFocus = { catFocusIdx = i }, onRight` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps: Live TV, category "Sport", Down, Left. Expect "Sport". Wrap: on the first category press Up, expect the last one; on the last press Down, expect the first. Not device tested.

### B-004 Search: picking a recent search keeps the focus in the search screen

- Expected: pick a recent search chip; focus stays on the search screen, not in the sidebar (#101).
- Marker: `Same as #101 above` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Test steps: Search, empty field, pick a chip. Focus stays in the search screen.

### B-005 Search: "Show all hits" is reachable on an empty category

- Expected: on a category with no hits, Down from the category tiles goes to "Show all hits"; OK shows all hits.
- Marker: `noHitsBtn` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Test steps: Search "xyzabc"-type word with hits only in another category; select the empty category; Down; OK.

### B-006 Home: "Top rated" shows each TMDB title once

- Expected: the same film from several provider entries appears once, with its best-rated copy (T-073).
- Marker: `TopRatedLogic.distinctByKey` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps: Home, "Top rated" row: no title twice (e.g. The Godfather).

### B-007 Lists: the focused row stays in the middle of the screen

- Expected: moving Up/Down keeps the focused row centred until the list ends (T-074). Not on the full detail pages of movies and series: there the page keeps Compose's default scrolling (switched off by `DetailScreen`, 28 Nov 2026).
- Marker: `FocusCenterLogic.scrollDistance` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `FocusScrollMode.off = true` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps: any long vertical list; move Down and Up; no row jumps or is cut off. Movie and series detail page: move Up and Down through the buttons and episodes; the picture must not jump.

### B-008 Home and Billboard: the kicker above the title shows only the picture quality

- Expected: FHD, 2K or SD above the title, no "Movie"/"Series" word (25 Nov 2026).
- Marker: `qualityOf(c)?.let { Kicker(it.uppercase()) }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `qualityOf(c)?.let { Kicker(it.uppercase()) }` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Test steps: Home hero and Billboard with a title of known quality.

### B-009 Trakt: automatic sync interval setting

- Expected: "Automatically sync" in the Trakt panel with six choices; default every 6 hours; "Only manually" never syncs at app start (T-075).
- Marker: `TraktSyncLogic.autoDue(System.currentTimeMillis(), lastSyncMs(app), autoInterval(app))` in `app/src/main/java/com/ipvio/stream/TraktSync.kt`
- Marker: `TraktSync.setAutoInterval(ctx, ms)` in `app/src/main/java/com/ipvio/stream/ListImportUi.kt`
- Test steps: T-075 in `docs/tasks/T-073-T-074-user-issues-batch.md`.

### B-012 Movies and Category grids: the same film is shown once (T-076)

- Expected: the same film from several provider entries (e.g. "Der Pate" and "The Godfather", both TMDB 238) appears once in a
  category grid and in "Top rated". The provider's TMDB id is used when it is sent; the metadata cache is the fallback.
  Titles without any id stay as they are. Series are not covered yet (see T-076).
- Marker: `TopRatedLogic.collapse(l, { it.tmdb }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `TopRatedLogic.keyOf(t.first.tmdb` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `(f["tmdb"] ?: f["tmdb_id"])` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Marker: `const val VERSION = 7` in `app/src/main/java/com/ipvio/stream/PlaylistCacheIO.kt`
- Test steps: reload the Xtream playlist once (the cache is rewritten in version 7). A category with a film in German and English
  shows it once. Old caches (version 6) still load; the titles are then shown as before until the playlist is reloaded.
- Status: JVM tests of the logic pass (T-076). Not device tested.

### B-013 Search: Up from the number row goes to the recent searches; no kind word on result covers (T-077)

- Expected: pressing Up on the on-screen number row (the keyboard's top row) focuses the first recent search, not the category tiles.
  Result covers under a category heading show no "Movie"/"Series" word (the heading already says it).
- Marker: `onUp: () -> Boolean = { false }` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `PosterCard(x, { onOpen(x) }, Modifier.width(sk(168)).restoreFocus(x.id).then(fr), kindBadge = false)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `else if (kindBadge) Badge(kindLabel(item.kind), DS.Scrim)` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Test steps: Search with recent searches; on "1" press Up: the first recent search is focused. Open a category (e.g. Movies) with hits: the covers show no kind word.
- Status: not device tested.

### B-014 Settings: the page moves only when a control is cut off; Down at the last control goes to the Back arrow (T-077)

- Expected: on a settings page the page does not move while the focused control is visible; Down at the last control moves
  the focus to the Back arrow next to the page title (no wrap, no jump of the page, cursor stays visible).
- Expected (28 Nov 2026): holding Down stops at the last control and does not jump on; a new press of Down (after releasing the key) goes to the Back arrow.
- Marker: `if (FocusScrollMode.edgeOnly) FocusCenterLogic.edgeDistance(offset, size, containerSize)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `if (!fm.moveFocus(FocusDirection.Down) && !repeat) runCatching { backFocus.requestFocus() }` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `val repeat = e.nativeKeyEvent.repeatCount > 0 || now - lastDownAt < 350L` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt` (T-085: remotes without repeat count)
- Test steps: Settings > General: press Down to the last control: the page stops moving before it, the Back arrow gets the focus on the next Down. Hold Down at the end of the list: it stops and does not jump to the top; release and press Down once more: the Back arrow gets the focus. Same on Design > Colors and Sports Hub.
- Status: not device tested. Known limit: the hints under the last control are no longer scrolled into view by Down.

### B-015 Live TV: genre rows (Sport, Movies, Documentaries, Kids, News, Music) can be moved (T-077)

- Expected: a genre row can be moved with Up/Down (floating) or with the menu ("Move up", "Move down", "To the top", "To the bottom").
  The default order is unchanged: genres, favourites, provider categories.
- Marker: `val liveMoveKeys = (liveOrderKeys + groupsAll.keys.toList()).distinct()` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `val moveCat = plainCat || LiveGenre.isGenreKey(n)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps: Live TV, on "Sport" press OK and hold or the menu key; move it down two places; restart the app: it keeps the place. The default order is as before.
- Status: not device tested. The switch "Genre categories in Live TV" still turns all of them off.

### B-016 Playlist lists: Left or Right closes them, like Back (T-077)

- Expected: the playlist list opened from the top bar ("Playlist" button on Home, Movies and Series) closes with Left or Right, as well as with Back.
- Marker: `closeOnSide = true` in `app/src/main/java/com/ipvio/stream/Header.kt`
- Marker: `if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionLeft || e.key == Key.DirectionRight)) { onDismiss(); true } else false` in `app/src/main/java/com/ipvio/stream/SectionPlaylistUi.kt`
- Test steps: open the "Playlist" list on Home, press Left: it closes. Same on Movies and Series (the area playlist pill).
- Status: not device tested.

### B-017 Sports Hub: the games of each league appear as soon as the league answers (T-077)

- Expected: the day view shows the games of the leagues that have already answered, instead of waiting for all leagues.
- Marker: `got[l.path] = part` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps: open Sports Hub with several leagues on; the first games appear before the slowest league has answered.
- Status: not device tested. Known: the first open after an app start still waits for the first answer (no start-up prefetch yet).

### B-018 Profiles: a new profile can get a PIN at once (T-078)

- Expected: "Add profile" asks for an optional 4-digit PIN, entered twice. With a PIN the new profile is locked: it asks for the PIN
  when it is opened from the picker, and adult content is hidden there. Back leaves it without a PIN.
- Marker: `Parental.setPinFor(ctx, pinFor, p)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `fun confirmed(first: String, second: String): Boolean` in `app/src/main/java/com/ipvio/stream/ParentalLogic.kt`
- Test steps: Settings > Profiles > Add profile: enter 1234, then 1235: "PINs do not match". Enter 1234 twice. Back to the picker, open the new profile: the PIN is asked. Wrong PIN refused. Add another profile and press Back at the PIN step: it opens without asking.
- Status: JVM tests of the check pass (`ParentalLogicTest`, `DictT078Test`). Not device tested.

### B-019 Profiles: PIN per profile, lock icon, change PIN (T-079)

- Expected: "Add profile" does not ask for a PIN any more. Each profile row has "Add PIN" (or "Change PIN" when it has one). A profile
  with a PIN shows a lock icon. The PIN prompt names the profile, e.g. "New PIN for „Profile 4“". Change PIN asks the current PIN first.
- Marker: `SmallPill(if (Parental.hasPinFor(ctx, p.id)) "PIN ändern" else "PIN hinzufügen")` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `if (Parental.hasPinFor(ctx, p.id)) AppIcon(AIcon.Lock, Accent2, size = 22.dp)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: Settings > Profiles > Add profile: no PIN prompt. Profile row: "Add PIN", enter a PIN twice; the lock icon appears. "Change PIN": the old PIN first, then the new one twice. A wrong old PIN is refused.
- Status: texts tested (`DictT079Test`). Not device tested.

### B-020 Diagnostics: report to the phone; the log is one scroll area (T-079)

- Expected: "Open on phone" shows an address, a QR code and a code. The address opens the report page on the phone; after the code from the TV it shows the whole report as text to copy (T-134; before, the address opened the transfer page, which this server does not offer, and the phone said "Input incomplete or invalid.").
  The log is one focus stop: Down and Up scroll it, and at the end or the top the focus leaves the box.
- Marker: `PhoneImport { }.apply { crash = { phoneDiagReport(ctx) } }` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `if (down && scroll.value >= scroll.maxValue) false` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `PhoneImportLogic.DIAG_PATH` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: Settings > Diagnostics: "Open on phone", scan the QR code on the phone (same Wi-Fi), type the code from the TV and press "Show": the whole report is there. On the TV, Down reaches the log box in a few presses and scrolls to the end.
- Status: not device tested.

### B-010 Trakt sign-in on the phone: the login link opens in its own tab

- Expected: the code page stays open; the paste works after the login (not "The sign-in was not accepted").
- Marker: `target="_blank" rel="noopener"` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps: scan the Trakt QR code on the phone, sign in, paste the code.

### B-011 Sports Hub settings: one "Live results" switch

- Expected: one switch "Live results" on the Sports Hub settings page (25 Nov 2026).
- Marker: `ToggleRow("Live-Ergebnisse"` in `app/src/main/java/com/ipvio/stream/SportSettings.kt`
- Test steps: Settings > Sports Hub: the switch appears once.

### B-F01 Fork: Bulgarian subtitles are downloaded automatically at playback start

- Expected: opening a movie or episode (not live TV) with Bulgarian as the subtitle language and the mode not off searches subsunacs.net and subs.sab.bz, downloads the best hit and shows it. The player shows a notice with the steps or the reason when nothing is found. A subtitle chosen or saved earlier is not replaced.
- Marker: `SubSearch.auto(ctx, autoSubKey, q)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `fun autoWanted()` in `app/src/main/java/com/ipvio/stream/SubSearch.kt`
- Test steps: fresh install, play a movie with a Bulgarian subtitle on subsunacs.net: a notice "Bulgarian subtitles: searching ..." appears, then the subtitles show. Play a title with no Bulgarian subtitle: the notice names the reason.
- Status: not device tested.

### B-F02 Fork: the manual subtitle search always includes the Bulgarian sites

- Expected: "Search subtitles online" lists Bulgarian hits without any API key, also when another subtitle language is set (after the chosen languages). A small details line under the list names the searched title and the answer of each site.
- Marker: `query.copy(langs = query.langs + "bg")` in `app/src/main/java/com/ipvio/stream/SubSearch.kt`
- Marker: `result?.details?.takeIf` in `app/src/main/java/com/ipvio/stream/SubSearchUi.kt`
- Test steps: open the panel for a movie without API keys: hits from SubsUnacs or SabBz and a details line appear. Tap a hit: the subtitle shows.
- Status: not device tested.

### B-F03 Fork: Stalker portal form on the phone and computer page

- Expected: the transfer page (http://TV-IP:8765) has a form "or Stalker portal" (portal address, MAC address, optional serial number and device IDs); the playlist loads on the TV like the other forms. Since upstream 1.5.4 (T-082) this is upstream's own form and code; the fork added it first in 1.5.2-bg and now carries no code of its own for it.
- Marker: `name="portal"` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps: Add playlist on the TV, open the address on a phone, fill the Stalker form with the code from the TV: the playlist loads on the TV.
- Status: unit tested by upstream (`PhoneImportTest`). Not device tested.

### B-F04 Fork: a fresh install defaults to Bulgarian subtitles for foreign audio

- Expected: with no earlier subtitle language or mode stored, the language is Bulgarian and the mode is "foreign audio only". An existing choice is never overwritten.
- Marker: `BgSubLogic.DEFAULT_LANG` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Test steps: fresh install, Settings > Subtitles shows Bulgarian. Change the language, restart: the choice stays.
- Status: not device tested.

### B-F05 Fork: the update check reads the fork's releases

- Expected: the app looks for updates in github.com/morphin88/IPVIO-Stream releases ("v1.5.2-bg" counts as 1.5.2), not in the upstream project, whose APK has another package name.
- Marker: `repos/morphin88/IPVIO-Stream/releases/latest` in `app/src/main/java/com/ipvio/stream/AppUpdate.kt`
- Test steps: with a newer fork release published, the update bell appears; an up-to-date app shows "You have the latest version".
- Status: version rule unit tested. Not device tested. The update installs only when signed with the same fixed key.

### B-F06 Fork: R8 keeps libarchive (RAR and 7z subtitle archives)

- Expected: RAR archives from subsunacs.net and subs.sab.bz are read in the release build.
- Marker: `-keep class me.zhanghai.android.libarchive.** { *; }` in `app/src/main/keepRules/reflection.keep`
- Test steps: in the release APK, download a subtitle whose archive is RAR: the subtitle shows. Not device tested.
### B-021 Playlist edit: the main server (address, Xtream login) can be changed; the settings move with it (T-082)

- Expected: in the edit window of a playlist the address can be changed. The new address is checked first (its list is loaded);
  if that fails, nothing changes and the message stays in the playlist settings. On success the content mode, refresh plan,
  backup servers, "shown additionally" state, user-agent option and sublists stay as they were. An active playlist is shown from the new address.
- Marker: `if (addressChanged) PlaylistStore.replaceAddressAsync(ctx, index, newAddress)` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Marker: `multi = (multi - key(old)) + (if (shown) setOf(key(u)) else emptySet())` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: Settings > Playlists > Edit: change the address of the active playlist to a working one: the list reloads from the new address, the name, content mode and backup servers stay. Enter an invalid address: a message appears and the playlist stays. Enter an address that does not answer: the message "The new address could not be loaded" appears and the old list stays.
- Status: not device tested.

### B-022 Playlist settings: "Edit with phone" edits all playlists on the phone (T-082)

- Expected (T-085): the content modes on the phone page are English: "Live TV + movies & series", "Live TV only", "Movies & series only" (marker: `val modes = PhoneEditLogic.MODE_LABELS`).
- Expected: the phone page also takes a Stalker portal (portal address and MAC address) and edits Stalker playlists with their own fields (28 Nov 2026).
- Expected: "Edit with phone" appears next to "Reload active playlist" and below "Reload playlist from scratch". It shows an address and a four-digit code. On the phone the page "/edit" lists all playlists; name, address, content and backup servers can be saved with the code. Saving applies the change on the TV.
- Marker: `PillButton("Mit Handy bearbeiten", light = true) { phoneEdit = true }` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `"POST /edit/save" -> {` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps: Settings > Playlists: "Edit with phone", scan or type the address on the phone, enter the code: all playlists are listed. Change the name and the content of one playlist and save: the TV shows the new name after a moment. A wrong code is refused.
- Status: not device tested. Phone page texts are English only (as on the other phone pages). Stalker: the phone page sends the stored portal address; the TV shows it like any playlist.

### B-023 Playlist edit for Stalker portals; diagnostics lines in the log; Stalker EPG probe (T-083)

- Expected: the edit window of a Stalker playlist shows portal address, MAC address, serial number and device IDs (no raw address). Invalid values show "Portal address or MAC address is not valid." and nothing changes.
- Expected: the playlist lines (cache, parsed, stored list, load failed) appear in Settings > Diagnostics > Log.
- Expected: after a Stalker playlist has loaded, the log has one line "Stalker EPG probe: …" with the shape of the portal's programme answer. The guide is not shown yet (diagnostics only).
- Marker: `if (stalker == null) Field(address, { address = it; addressErr = null }, "Adresse der Playlist")` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Marker: `Diag.note("$step: $msg")` in `app/src/main/java/com/ipvio/stream/PlaylistDiag.kt`
- Marker: `StalkerApi.probeEpg(u)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: Settings > Playlists > Edit on a Stalker playlist: the four fields are there; change nothing and press Apply. Open Settings > Diagnostics > Log after a start: "parsed", "cache" or "stored list" lines are there, and after a Stalker load one "Stalker EPG probe" line.
- Status: not device tested.

### B-024 Downloads: storage place can be chosen (internal storage or SD card / USB stick); moving them restarts the app (T-084)

- Expected: Settings > Storage shows "Download location" with the places and their free space. Choosing another place shows the
  move button. Moving copies all downloads of the profile, then the app restarts and the downloads play from the new place.
  Refused while a video plays or a download runs ("Stop playback before moving the downloads." / "Pause or wait for the running downloads…").
  If the copy fails, the downloads stay at the old place.
- Marker: `suspend fun moveTo(c: Context, base: File): String?` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `if (chosen != current) {` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Test steps: Settings > Storage: with a finished download, choose the SD card, press "Move and restart": the app restarts; the download is still listed and plays. Choose the internal storage again: same result. With a download running, the move is refused with the message. Check the free space on the SD card: the downloads are there in the app folder of the SD card.
- Status: not device tested.

### B-025 Downloads page: one row per series (episodes below), play from the list; pause and resume keep the focus (T-085)

- Expected: the Downloads tab shows one row per series ("Folgen anzeigen" opens its episodes, sorted by season and episode) and one row per movie with "Abspielen". Pause and resume are one button: "Pausieren" becomes "Fortsetzen" at once and back, and the focus stays on it.
- Marker: `if (DownloadGroupLogic.seriesName(list.first().title) != null) {` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Marker: `run { DownloadStore.version }` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Expected (T-085 fix): when a series opens, the cursor is on the first episode; OK on its title plays it.
- Test steps: Downloads tab with a series and a movie: the series is one row; "Folgen anzeigen" lists its episodes, the cursor is on the first episode; Back returns. Movie: "Abspielen" starts it. In Settings > Storage, press "Pausieren" on a running download: the focus stays on the button, it reads "Fortsetzen"; press it: it reads "Pausieren" again without leaving the page.
- Status: not device tested.

### B-026 Series: back from the player opens the season and episode that played last (T-085)

- Expected: after playing an episode and pressing Back, the detail page shows that season and highlights that episode (as Live TV keeps the last channel).
- Marker: `val retVer = DetailReturn.version` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps: play episode 5 of season 3, press Back: season 3 is open and episode 5 is focused. Play another season first, then open the series again: the last played episode is still used.
- Status: not device tested.

### B-027 Downloads: finished downloads stay in the list after a restart; they play and can be deleted (T-086)

- Expected: every finished download is listed in the Downloads tab and in Settings > Storage, also after the app restarts. "Abspielen" plays it from its file; "Löschen" removes it from the list and its file. A download whose file is gone shows "Datei fehlt" and cannot be played.
- Marker: `val fromList = DoneListLogic.missingFrom(` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `if (d.state == Download.STATE_COMPLETED) recordDone(d)` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Test steps: finish a download, restart the app: it is still listed. Play it from the Downloads tab. Delete it: it disappears, and after a restart it is still gone. An entry whose file was removed by hand shows "Datei fehlt".
- Limit: for HLS downloads, deleting a download the engine no longer knows removes only its playlist from the cache; the segment files may stay until the cache is cleared.
### B-030 Trakt sign-in on the phone: a failed try can be repeated, the reason is named (T-090)

- Expected: a wrong or late paste does not end the sign-in on the TV; "Try again" on the phone page reuses it. A second send after a successful sign-in says "Signed in". The pasted text may be `code|state` or the whole helper page address. The page names the reason.
- Marker: `TraktLogic.checkAttempt(p, returnedState, nowMs)` in `app/src/main/java/com/ipvio/stream/TraktSignIn.kt`
- Marker: `TraktLogic.isTemporaryHttp(r.code)` in `app/src/main/java/com/ipvio/stream/TraktAuth.kt`
- Marker: `fun traktFailure(` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps: see `docs/tasks/T-090-trakt-sign-in-robustness.md`.
- Status: not device tested.

### B-031 TV guide: the stored guide is there right after a start; it is downloaded only when needed (T-093)

- Expected: after a start the TV guide is shown from the stored copy within about 2 s. The guide file is downloaded again only when the copy is older than 12 h, the guide addresses or the channels changed, or "Reload" is pressed in Settings > Live TV & guide. A failed download keeps the shown guide. On a weak device the guide is only cut ("truncated, memory tight") when memory really in use is short, not because of garbage (T-108, F39).
- Marker: `EpgCacheLogic.decide(head, uk, sig, System.currentTimeMillis(), force)` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `PlaylistStore.channels, force = true)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `if (++seen % 5000 == 0 && gate.tight(0.70)) { truncated = true; return }` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Test steps: 1 to 4 in `docs/tasks/T-093-start-speed-and-live-stability.md`.
- Status: not device tested.

### B-032 Live TV: short drop-outs recover quietly; long sessions keep reconnecting (T-093)

- Expected: the first two errors of a live channel are retried at once with only the loading circle; the "Connection lost" text appears from the third try. Falling behind the live window returns to the live picture without a message. A stream the server ends is reconnected; the limit of 30 counts ends in a row and starts again after a minute of clean playback. Movies and episodes keep the message at the first error.
- Marker: `LiveRecoverLogic.showMessage(liveNow, retries, e.errorCode)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `LiveRecoverLogic.nextEnds(liveEnds, readySince, System.currentTimeMillis())` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps: 6 to 8 in `docs/tasks/T-093-start-speed-and-live-stability.md`.
- Status: not device tested.

### B-033 Start and screen changes: data and screens without waiting (T-093)

- Expected: a new screen is visible from its first frame (70 % opacity, short settle), not faded in from black. Covers, ratings and genre rows from the stored metadata are on the home screen a few seconds after the start, not after up to a minute. Background jobs (genres, search index, movie sources) wait for a running playlist load and run at a lower priority.
- Marker: `Animatable(ThemeMath.SCREEN_ENTER_FROM)` in `app/src/main/java/com/ipvio/stream/Visuals.kt`
- Marker: `LaunchedEffect(MetaRepo.indexReady)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `awaitListIdle()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps: 5, 9 and 10 in `docs/tasks/T-093-start-speed-and-live-stability.md`.
- Status: not device tested.

### B-034 The app does not close after the playlist has loaded (T-095)

- Expected: after a cold start the playlist loads and the app stays open (1.5.3 closed with "Unsupported concurrent change during composition"). The diagnostics log still shows the load lines; the "Downloads" sidebar entry still appears when a download exists.
- Marker: `onMain { history = DiagLogic.append(history, now, msg) }` in `app/src/main/java/com/ipvio/stream/Diag.kt`
- Marker: `if (manager == null) startSoon(c)` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Test steps: see `docs/tasks/T-095-crash-after-playlist-load-1.5.3.md`.
- Status: not device tested.

### B-035 Background work waits while the viewer presses keys (T-096)

- Expected: while the viewer moves through the menus (a key within the last 3 s), the genre detection makes no TMDB requests (at most 30 s per batch, then one batch runs). The home screen takes new genre data over at most every 45 s and only after 8 s without a key, so rows do not change order while they are used. Start jobs (movie sources, search index, genres, sports alerts, Trakt, update check, other playlists) start in a fixed order and each waits for 2 s without a key (at most 60 s). With a stored guide on screen, the guide download waits the same way. On weak devices the genre detection asks 4 titles at once (before 12) with a 400 ms pause.
- Marker: `if (event.action == android.view.KeyEvent.ACTION_DOWN) Calm.onKey()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `Calm.await(CalmLogic.QUIET_MS, CalmLogic.PAUSE_MAX_MS)` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `while (!Calm.isCalm(CalmLogic.HOME_QUIET_MS)) delay(2_000)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (!force && progs.isNotEmpty()) Calm.await()` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Test steps: see `docs/tasks/T-096-calm-background-and-recomposition.md`.
- Status: not device tested.

### B-036 Picking "Weak device" by hand switches Movies/Series to the grid view (T-097)

- Expected: Settings > General > Device performance: changing to "Weak device" saves the Grid view for Movies and Series once. "Automatic" (also on a weak device) and "Strong device" never change the view; the view can be switched back.
- Marker: `if (DevicePerfLogic.switchesToGrid(was, it))` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: see `docs/tasks/T-097-weak-device-grid-view.md`.
- Status: not device tested.

### B-037 Categories page of Movies and Series: playlist choice (T-098)

- Expected: with more than one playlist, the categories page shows the "Playlist" pill (checkbox per playlist, same selection as the home screen of the section). A change rebuilds the categories of the page.
- Marker: `if (section != 0 && PlaylistStore.lists.size > 1) SectionPlaylistPill(section)` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `internal suspend fun catReqFor(ctx: Context, tab: Int): CatReq` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps: see `docs/tasks/T-098-categories-playlist-choice.md`.
- Status: not device tested.

### B-038 The same movie or series in several languages is one card (T-099)

- Expected: rows, "Popular", genres, Top lists, "All", categories and search show a movie or series once, in the app language when it exists. The other languages are on the detail page ("Source" for movies, "Language" for series); the Movies/Series language filter shows the version in the chosen language. Playback never switches the language by itself.
- Marker: `val movies = LangVersions.merge(PrivateCats.filter(moviesAll))` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val f = inLanguage(ofSource(items, k.source), k.lang)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `val sameLang = variants.filter { it.lang == lang }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps: see `docs/tasks/T-099-merge-language-versions.md`.
- Status: not device tested.

### B-039 Reload in the settings shows a live status (T-100)

- Expected: "Reload" in Settings > Playlists shows "Loading playlist" with the phase and progress below the buttons, and "Done" for a few seconds after a load without error. Settings > Diagnostics shows the same status while a load runs; it has no reload button any more (T-102).
- Marker: `PlaylistLoadInline()` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: see `docs/tasks/T-100-reload-live-status.md`.
- Status: not device tested.

### B-040 Sports Hub: games find their channel on every channel of the playlist (T-101)

- Expected: the TV guide shows of all channels are compared with the games (before: only about the first 1,200 shows in playlist order). Team names also match in other spellings and languages ("Köln" for "Cologne", "Man Utd", "Muenchen"); at the same start time (within 20 minutes) one clearly named team is enough. The "Now" and "Soon" lists of the Sport tab stay capped as before.
- Marker: `fun collect(channels: List<Item>, progs: (Item) -> List<EpgEntry>, nowSec: Long): List<Slot>` in `app/src/main/java/com/ipvio/stream/SportLogic.kt`
- Marker: `fun matchesAt(g: Game, text: String, startDiffSec: Long?): Boolean` in `app/src/main/java/com/ipvio/stream/SportData.kt`
- Marker: `if (timeOk && showMatches(g, s.prog.title + " " + s.prog.desc, diff))` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Test steps: see `docs/tasks/T-101-sports-hub-channel-matching.md`.
- Status: not device tested.

### B-041 Home: the big preview stays in every title row, smaller title, trailer on (T-103)

- Expected: while the focus is in a movie or series row (also Continue watching, My list, Recently watched), the big preview shows the focused title with a smaller title (64 / 52 / 42 design points), the meta line and up to three description lines. Without TMDB pictures the provider's cover is shown. The trailer plays after 2 s unless "Trailer on the home screen" is switched off. The slideshow at the top keeps its buttons; quick tiles show no preview (Live TV row: see B-042).
- Marker: `BillboardLogic.showsFor(row.key as? String, General.homeClassic)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val tsz = BillboardLogic.titleSp(c.title.length)` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `trailerHome = p.getBoolean("trailer_home", true)` in `app/src/main/java/com/ipvio/stream/General.kt`
- Test steps: see `docs/tasks/T-103-home-preview-stage-1.md`.
- Status: not device tested.

### B-042 Home: Live TV in the big preview, muted channel preview (T-104)

- Expected: a channel card of the home "Live TV" row shows LIVE, the channel name, the show running now with time and progress and the next show in the big preview. After 1.5 s of rest the channel plays without sound in the big picture. The preview ends when the focus leaves the channel, when a page opens over the home screen, when the app goes to the background and before the full player starts. No preview with "Weak device".
- Marker: `LivePreview(it0, liveOn, Modifier.fillMaxSize())` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `LivePreviewHub.stopNow()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `.setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)` in `app/src/main/java/com/ipvio/stream/LivePreview.kt`
- Marker: `T-104: marks the big preview like the title cards` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps: see `docs/tasks/T-104-home-preview-stage-2-live.md`.
- Status: not device tested.

### B-043 Home Live TV cards show the last picture seen of the channel (T-105)

- Expected: after a live channel played for 15 s (and every 2 minutes, and 3 s after the home preview shows a picture), a small still picture is stored in the cache; the channel's card in the home "Live TV" row and the big preview show it. Without one the logo is shown, as before. Black pictures are not kept.
- Marker: `if (sv != null && player.isPlaying) runCatching { LiveStills.captureSurface(ctx, sv, cur.itemId) }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `val still = remember(item.id, LiveStills.version, General.homeClassic) { if (General.homeClassic) null else LiveStills.model(ctx, item) }` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps: see `docs/tasks/T-105-live-stills.md`.
- Status: not device tested.

### B-044 Settings > View: home screen "Big preview" or "Classic" (T-106)

- Expected: Settings > View, tab "Start page", offers "Start page: Big preview / Classic"; in the live preview of that tab the home shows the big preview with a sample movie so the choice is visible at once. "Big preview" (default) is the home screen of B-041 to B-043. "Classic" restores the earlier preview: bigger title (84 / 66 / 54), two description lines, no preview in Continue watching, My list, Recently watched and the Live TV row, no live preview, the logo on the live cards. "Trailer on the home screen" stays its own switch.
- Marker: `Chips(listOf("Große Vorschau", "Klassisch"), if (General.homeClassic) 1 else 0, hHome)` in `app/src/main/java/com/ipvio/stream/ViewSettings.kt`
- Marker: `if (item.kind == Kind.LIVE && !BillboardLogic.liveInPreview(General.homeClassic)) return` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `homeClassic = p.getBoolean("home_classic", false)` in `app/src/main/java/com/ipvio/stream/General.kt`
- Test steps: see `docs/tasks/T-106-classic-home-choice.md`.
- Status: not device tested.

### B-045 Home: first view with the Live TV row under the big picture, calm trailer (T-107)

- Expected: in "Big preview" the Home start page shows the big picture (title of the big preview, meta line, description, buttons) with the Live TV row directly below; there are no quick tiles (Classic keeps them). The home trailer fills the screen, centred. Classic is unchanged. While the home trailer is on the screen and no key is pressed for 3 s, rows, info and sidebar fade out; "Watch now" and "Stop trailer" stay (Left/Right choose, OK activates); any other key brings everything back.
- Marker: `for (blockId in BillboardLogic.homeOrder(HomeLayout.order, General.homeClassic)) {` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (bbTab) CalmButtons(calmA,` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `var trailerStopped by mutableStateOf(false)` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Test steps: see `docs/tasks/T-107-home-first-view-and-calm-trailer.md`.
- Status: not device tested.


### B-046 Settings > Diagnostics: "Speed" timing lines, numbers only (T-108b)

- Expected: Settings > Diagnostics > Log shows lines starting with "Speed" for app start to first titles (once per start), category list filtered and sorted, search index built, search, list downloaded (T-134), list checked (T-134, only when the languages are counted first), list read and parsed, stored list written, language choice applied, database written (database mode). They contain numbers only: never an address, a title or a search text. Nothing else changes.
- Marker: `SpeedLog.firstTitles(items.size)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `SpeedLog.since("S7", "list read and parsed"` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `SpeedLog.since("S4", "search", t0` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `SpeedLog.since("S2", "category list filtered and sorted"` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108b device test steps".
- Status: not device tested.

### B-047 Playlist database: written by the test build and by the database mode (T-108b, changed in T-108f)

- Expected: the release app writes `pl_<key>.db` only for a load in the database mode (B-051); a playlist that fits the memory budget is loaded exactly as before and no database is written. The test build (debug, own app id) writes `pl_<key>.db` while a playlist is parsed. A cancelled or failed load, a full disk or any error leaves the previous file and the shown playlist unchanged. Removing a playlist deletes its database.
- Marker: `val write: Boolean get() = BuildConfig.DEBUG && WRITE_IN_TEST_BUILD` in `app/src/main/java/com/ipvio/stream/CatalogDb.kt`
- Marker: `if (!CatalogSwitch.write && !dbMode) return null` in `app/src/main/java/com/ipvio/stream/CatalogWriter.kt`
- Marker: `val cw = CatalogWriter.start(c, key(url), useDb)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `CatalogDb.filesOf(db)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, sections "T-108b device test steps" and "T-108f device test steps".
- Status: not device tested.

### B-048 Playlist database read test and search keys: test build only, numbers only (T-108c)

- Expected: the release app shows and does nothing new. The test build writes the packed search keys `pl_<key>.keys` next to `pl_<key>.db` and, after a load and once per app start, writes the Diagnostics lines "Database: … MB, search keys … MB, … rows …", and after a load "Database read test: …" and "Search keys test: …". Numbers only: never an address, a title, a category name or a user's search. The lines are written in the background; the shown playlist, the screens and the search work exactly as before. Removing a playlist deletes its key file too.
- Marker: `if (!CatalogSwitch.write) return` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `Catalog.report(c, key(u), force = false)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `CatalogDb.filesOf(db) + Catalog.keysFile(c, key(url))` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (BuildConfig.DEBUG) throw IllegalStateException("Playlist database read on the main thread")` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108c device test steps".
- Status: not device tested.

### B-049 Playlist database live test: test build only, numbers only (T-108d)

- Expected: the release app shows and does nothing new; Live TV, EPG, zapping, the player guide, Sports Hub, live stills and Live TV genres work from the in-memory list exactly as before. The test build stores the live channel range, the EPG addresses and the catch-up details in the database and, after a load and once per app start, writes the Diagnostics line "Database live test: N channels in N ms (… ms per 1,000, range|index), …"; after a load it also says "same as list: yes" when every live channel read from the database equals the in-memory list (same order, every field), and whether the EPG addresses and catch-up details are the same. Numbers only: never an address or a channel name. The read stops (line "… not read (memory check …)") instead of risking an out-of-memory error.
- Marker: `CatalogProbe.live(cat, live)` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `if (!CatalogLiveLogic.fits(n, rt.maxMemory(), used())) return null` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `Catalog.report(c, key(url), force = true, live = ref)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108d device test steps".
- Status: not device tested.

### B-050 Browse pages from the playlist database in the test build only (T-108e, first part)

- Expected: the release app's Browse view ("All movies", "Newly added", a provider category) works exactly as before (old path). In the test build, Browse lists of a provider category or a whole kind in the orders "Newly added", "A–Z", "Z–A" and "Playlist" come from the database: the same titles in the same order and the same count as the old path, the first screen without placeholders, the remembered title is focused again when coming back from the detail page, series cards show seasons and episodes, and holding a direction key shows no placeholders at normal key repeat. Before the list is shown the test build compares it with the old path; any difference writes "Browse database check: … same as list: no (position N), old path used" and the old list is shown. Filters and sorts the database cannot give (rating, year, genre, country, language, source, popularity, rating and year sorts, parental control, hidden broken titles, ignored or private categories, several playlists, a sublist, a portal) keep the old path ("Browse database: old path (…)"). Numbers only in the log.
- Marker: `val browse: Boolean get() = write && BROWSE_IN_TEST_BUILD` in `app/src/main/java/com/ipvio/stream/CatalogDb.kt`
- Marker: `Diag.note(BrowseDbLogic.checkLine(ids.size, diff, full))` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Marker: `LaunchedEffect(paged, state.focused) { paged?.want(state.focused) }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `if (paged != null && paged.at(idx) == null)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108e device test steps".
- Status: not device tested.

### B-051 Database mode: a playlist too big for memory loads without the language question (T-108f)

- Expected: a playlist whose shown languages do not fit the memory budget loads completely: no forced language question and no "The chosen content is too big for this device's memory" message. All titles go into the playlist database; memory keeps every live channel, the newest movies and series up to half of the budget, and every title in favorites, My list, history, resume points and imported lists. Settings > Diagnostics shows "Database mode: N live, N movies, N series; N titles in memory (…), N only in the database". A playlist that fits is loaded exactly as before (memory mode). A language question the user asks for still appears. Too little free storage for the database gives the existing "not enough free storage" message. Any failure of the database mode loads the playlist on the old path (old behaviour, old messages). The test build uses the database mode for every playlist.
- Marker: `var useDb = dbAllowed && (dbNow || CatalogSwitch.forced || stillTooBig)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (!wantAsk && over && dbAllowed) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (!CatalogModeLogic.enoughStorage(c.filesDir.usableSpace, raw)) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private const val DB_MODE = true` in `app/src/main/java/com/ipvio/stream/CatalogDb.kt`
- Marker: `fun adopt(c: Context, id: String) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108f device test steps".
- Status: not device tested.

### B-052 Database mode: screens that need the whole playlist read the database (T-108e rest)

- Expected: in the database mode Movies and Series > Categories list every provider category with its number of entries and a preview read from the database; opening a category, "All movies"/"All series" and "Newly added" page through the database with every filter and sort (filters and the popularity, rating and year sorts in one pass); search finds movies and series in the whole playlist (at most 2,000 per kind); the detail page shows every source and language version. Home rows other than the Top lists and the trending row work on the titles in memory (B-055 for the rest). In the memory mode every screen works exactly as before.
- Marker: `val db = if (PlaylistStore.dbKey != null) withContext(BgWork.io)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (dbMode && BrowseDbLogic.needsPass(want) && pass != null) ids = runPass(cat, ids, pass())` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Marker: `val db = SearchDb.find(ctx, q)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `val r = MovieSourcesLogic.fromRows(item, rows.filter(filter))` in `app/src/main/java/com/ipvio/stream/Playback.kt`
- Marker: `val fromDb by produceState<List<Item>?>(null, cur?.first) {` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108e (rest) device test steps".
- Status: not device tested.

### B-053 Update path: database built from the stored list, old files kept (T-108g)

- Expected: after the update a playlist in the database mode whose database is missing or not valid is rebuilt from the stored whole list (`pl_<key>.m3u.gz`) without a download; when that fails, the stored list is used as before. No user data changes (same title ids: favorites, history, resume points, My list). Old files (`pl_<key>.bin`, `pl_<key>.m3u.gz`) are **not** deleted: the clean-up is built but switched off until a version with the database was released once.
- Marker: `CatalogModeLogic.Start.BUILD_FROM_STORED -> {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `const val CLEANUP_OLD_FILES = false` in `app/src/main/java/com/ipvio/stream/CatalogDb.kt`
- Marker: `if (r == Local.FAILED && skipStored && marker == 0L && head != null) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108g device test steps".
- Status: not device tested.

### B-054 Database mode: every language in the database, language change without a new parse (T-108, F10)

- Expected: in the database mode the playlist database keeps every language; memory and every screen show only the chosen languages. Changing "Content languages" is applied from the database without reading the playlist again when the database can serve the choice exactly (log: "Database mode: language choice applied from the database, …"); when a series name exists in several languages that the change would show together for the first time, the playlist is read again as before. Titles, ids, favorites, history, resume points and My list are the same as after a full read. When memory gets tight while every language is read, the database keeps the shown languages only. In the memory mode nothing changes.
- Marker: `if (windowFromDb(c, u, head, hidden, marker)) return Local.OK` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val all = useDb && allLangs && CatalogSwitch.allLangs` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun servesChoice(written: Set<String>, all: Boolean, cross: List<Set<String>>?, now: Set<String>): Boolean {` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `val acc = series.getOrPut(part + key) {` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `val rows = BrowseDbLogic.withoutLids(cat.browseIds(db.kind, grp?.id), cat.lidsOf(cat.hiddenLangs(PlaylistStore.hiddenNow)))` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "Device test steps (final test …)", steps 1–5.
- Status: not device tested.

### B-055 Database mode: Top lists, trending, similar titles, person pages, Trakt and the phone remote see the whole playlist (T-108, E19/E20)

- Expected: in the database mode "Top rated · Movies/Series" and "Top 10 today" are built from the whole playlist (in the background, a few seconds after Home appears), the row of similar titles after watching something, the similar titles on the detail page and the person pages find titles of the whole playlist, the Trakt sync and list imports match the whole playlist, and the phone remote searches, lists categories and starts titles of the whole playlist. Automatic genres are allowed only when the whole playlist has at most 60,000 movies and series. "Newly added", the first provider category rows and the big preview stay on the titles in memory. In the memory mode nothing changes.
- Marker: `val dbLists by produceState(HomeDb.cached(data), data) {` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `homeSafe((DbMatch.matches(c.similar, 40) ?: LibMatch.matches(PlaylistStore.channels, c.similar, 40)).filter` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val find: (Ref) -> Item? = DbMatch.finder() ?: LibMatch.indexFor(all).let { idx -> { r: Ref -> idx.find(r) } }` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Marker: `val hits = DbMatch.hits(c) ?: { rows: List<ListImportLogic.Row> -> ListImportLogic.hitsChunks(rows, sequenceOf(items)) }` in `app/src/main/java/com/ipvio/stream/TraktSync.kt`
- Marker: `val db = appCtx?.let { runCatching { SearchDb.find(it, text) }.getOrNull() }` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `PlaylistStore.dbVodTotal?.let { if (!supported(it)) return@launch }` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "Device test steps (final test …)", steps 6–12.
- Status: not device tested.

### B-056 Database mode: categories page counts cards, as the memory mode (T-108, E16/E29)

- Expected: in the database mode Movies and Series > Categories show for each category the number of cards it opens with (one entry per title and language for movies, one card per title across languages, shown languages), counted in the background a few seconds after the start; until then the number of entries of the shown languages. Opening the page never waits for the count. The preview shows the same cards as the category list. In the memory mode nothing changes.
- Marker: `val shown = DbCats.shown(ctx, cat, kind)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `CatCounts.prefetch(c)   // T-108 (E16): card counts of the categories page in the background (database mode only)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun cardCounts(r: Rows, grp: IntArray, movies: Boolean, prefLids: IntArray): Map<Int, Int>? {` in `app/src/main/java/com/ipvio/stream/BrowseDbLogic.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "Device test steps (final test …)", step 13.
- Status: not device tested.

### B-057 Database mode: episodes moved to storage when memory gets tight while reading (T-108, F21/F22)

- Expected: in the database mode a playlist whose episodes or titles do not fit into memory while it is read still loads: the collected episodes are moved to a temporary file (removed afterwards) and, if still needed, fewer of the newest titles are kept in memory. Series, episodes, ids, favorites, history and progress are the same as without it. Only when nothing more can be freed does the old message appear. Lists that fit are read exactly as before.
- Marker: `val raw = if (sp == null || acc.moved == 0) acc.raw()` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `private fun dbGuard(w: CatalogModeLogic.Window, spill: SpillCtl?, gate: GcGate, askable: Boolean, release: () -> Unit): () -> Unit {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `class EpisodeSpillDb private constructor(private val file: File, private val db: SQLiteDatabase) : EpisodeSpill {` in `app/src/main/java/com/ipvio/stream/EpisodeSpillDb.kt`
- Test steps: load the large Xtream list of the maintainer's emulator test; Settings > Diagnostics > Log shows "episodes moved to storage" and "N episodes kept in storage while reading", then "Database mode (test build): …"; open a series with many episodes: every episode is there; Continue watching works.
- Status: not device tested.

### B-058 An added playlist that is already shown stays added when its update fails (T-108, E31)

- Expected: while a playlist is being added (also when the add continues after a crash or restart), once its stored list is read and shown, the playlist is in Settings > Playlists even if the following download or read fails; the failure is shown as an update error, not as the loading error. A playlist that never showed any title is not added (as before).
- Marker: `if (LoadLogic.keepAfterFailedAdd(save, usedCache, rawChannels.isNotEmpty())) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun keepAfterFailedAdd(save: Boolean, usedCache: Boolean, shown: Boolean): Boolean = save && usedCache && shown` in `app/src/main/java/com/ipvio/stream/LoadLogic.kt`
- Test steps: add a playlist, let it load once, close the app during "adding" of a second load or switch off the network after the stored list is shown: Settings > Playlists lists it; Diagnostics shows no loading error, Settings > Playlists the update error.
- Status: not device tested.

### B-059 A playlist that was just loaded is not loaded again at the next start (T-108, E32)

- Expected: after a playlist was added or reloaded by hand, closing and opening the app shows the stored list and does not download or read it again until its next planned update (Settings > Playlists > update plan; daily by default). The start's own update and the background job work as before.
- Marker: `runCatching { PlaylistRefresh.markFor(c, u) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: clear the test app's data, add a playlist and wait until it is loaded; close the app completely and open it again: no loading screen and, in Settings > Diagnostics > Log, no new "download: …" line after the start (only "Speed S1 …"). Then Settings > Playlists > reload: one download; close and open again: no download.
- Status: not device tested.

### B-060 Memory checks while reading decide on the memory really in use (T-108, F26)

- Expected: a playlist that fits into memory loads without "The selected content is too large for this device's memory"; the check runs a real memory clean-up before it gives up, at most every few seconds, so reading does not slow down. In the database mode the same with a 15 s gap.
- Marker: `if (gate.tight(0.85)) throw ParseStop("Speicher")` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `class GcGate(private val minGapMs: Long, private val usedShare: () -> Double, private val now: () -> Long, private val collect: () -> Unit) {` in `app/src/main/java/com/ipvio/stream/GcGateLogic.kt`
- Test steps: load a playlist close to the device's limit (or the large test list in the test build): no "too big"; the Diagnostics log shows "Database mode: N forced memory collections while reading" with a small N (about one per 15 s of reading) and "Speed S7: list read and parsed" clearly below the previous 331 s on the same device.
- Status: not device tested.

### B-061 Database mode: your titles stay in their rows, database series play (T-108 review R1–R3)

- Expected: in the database mode a title added to favorites, My list or the history (from its detail page, with a long press, from the phone, by a list import or a Trakt sync) shows in its row at once or within seconds, and still after a restart; a series opened from search, a Top list or a person page shows its seasons and episodes and plays; the phone remote shows episodes of a series in a shown language.
- Marker: `fun syncRefs(c: Context) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private fun fromDb(i: Item): Boolean = i.kind == Kind.SERIES && i.episodes.isEmpty() && PlaylistStore.dbKey != null` in `app/src/main/java/com/ipvio/stream/LazySeries.kt`
- Marker: `fun byIdsShown(ids: Collection<String>, hidden: Set<String>): List<Item> {` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Test steps: test build with the large list: search an old series, open it (episodes appear after a moment), play an episode; add an old movie to favorites with a long press on its card in "All movies": Favorites row shows it; close and reopen the app: still there, log line "Database mode: N of your titles read from the database into memory".
- Status: not device tested.

### B-062 Database mode: a reload while the list is shown finishes, and the TV guide comes back (T-108, F34, F36, F37, T-132)

- Expected: in the database mode a reload of the shown playlist (Settings > Playlists, or the planned update) finishes without "too big" on a weak device. While it reads, Live TV, Movies, Series, categories and search keep working; the Home rows are thinner. On devices with little memory (or when memory gets short) the TV guide is freed for the time of the reload and comes back from its stored copy after the reload, also when the reload fails or is cancelled: at once when memory allows it, otherwise the stored copy is read again for about 15 minutes (30 s, then 60 s, then 120 s apart) until it is complete (T-132). On a device with less than 400 MB of app memory the titles kept in memory leave room for the guide (half the window budget, about the size of a first load; the other movies and series stay in the database and are shown from there), so the whole guide fits beside them after a reload and after a restart (T-132, option B). After the reload Movies and Series hold as many titles as after a first load; when memory was short while reading, the missing titles come back about 30 s later in the background (F53). A reload that finds the same titles as before still replaces the reduced list (F44).
- Marker: `private fun slimForReload(c: Context, u: String) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val (ch, shows) = Xmltv.release()` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private fun restartGuide(c: Context) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `?: run { releaseCaches(c); releaseGuide(); readWindow(wb) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (CatalogModeLogic.freeGuideOnReload(Runtime.getRuntime().maxMemory())) releaseGuide()   // F43` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val shownById = primaryItems.associateBy { it.id }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (b.quarter) topUpLater(c, u)   // T-108 (F53)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val wait = EpgCacheLogic.retryDelayMs(tries + 1) ?: break` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `private fun windowBudget(): Long = CatalogModeLogic.windowBudget(budget(), Runtime.getRuntime().maxMemory())` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (CatalogModeLogic.showAfterLoad(sig(list) == before, usedCache, b.hidden == shownHidden, (b.db != null) == (dbKey != null), slimmed == u))` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: test build with the large list, data cleared; add the playlist and wait until the guide is loaded (the guide line on the Diagnostics page shows the loaded channels); reload the playlist. Log: "memory keeps N titles … while the playlist is read again", no "window at its minimum, load stopped", no "load failed", then "window of N titles read from the new database" (ideally without "quarter budget"; when it says "quarter budget", about 30 s later with the remote untouched the log shows "whole window read again, N titles in memory (before M)" and Movies and Series show as many titles as after the first load; a reload started in that minute starts at once). If "TV guide freed from memory while reading" appears, Live TV shows the guide again after the reload; the Diagnostics page shows the full channel count within 5 min ("stored copy read again after memory got free" with the full count when the first read was short; "still read only in part after N tries" means it did not come back). Cancel a second reload halfway: the stored list and the guide come back.
- Status: automatic device test (T-110) PASS on 13945ae, 2026-12-04 (reload, cancel, restart; guide complete). Screens not device tested by hand.

### B-063 Automatic device test: test build only (T-110)

- Expected: the release app ignores the start extra `autotest` and never loads a playlist by itself. The test build runs the T-108 sequence only when started by `tools/device-test/t108-autotest.sh`, and reads the playlist address only from its private file, which it deletes at once.
- Marker: `if (!BuildConfig.DEBUG) return` in `app/src/main/java/com/ipvio/stream/AutoTest.kt`
- Marker: `AutoTest.maybeStart(this, intent)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps: run the script against the test APK: report with RESULT lines. Release build: `adb shell am start -n com.ipvio.stream/com.ipvio.stream.MainActivity --es autotest 1`: the app starts normally, no load, no files `autotest-*` in its folder.

### B-070 One focus look for the shared controls and cards (T-113)

Numbered B-070 because B-046 to B-063 are used on the open playlist branches.

- Expected: every focused element grows by at most 4 % (less with "Motion: Subtle", none with "Off" or "Weak device"), without a shadow and without bouncing. Buttons, small pills and header tabs are glass with a thin line at rest and white with dark text on focus. Posters and live tiles get a 4 dp white frame on focus, 6 dp corners, and a thin progress line at the bottom. Badges (LIVE, 4K, rating, list) are outlines. Input fields show a thin line and, on focus, a white ring around the field. Rows in a dropdown list turn white with dark text on focus. Round header buttons show only the icon until focused.
- Marker: `const val FOCUS_SCALE_MAX = 1.04f` in `app/src/main/java/com/ipvio/stream/ThemeMath.kt`
- Marker: `fun Modifier.focusGlow(focused: Boolean, shape: androidx.compose.ui.graphics.Shape): Modifier = this` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `.drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { border.value }` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Marker: `.background(if (f) DS.FocusFill else Color.Transparent)` in `app/src/main/java/com/ipvio/stream/Dropdown.kt`
- Test steps: see `docs/tasks/T-113-design-stage-a.md`.
- Status: not device tested.

### B-071 Live TV with the new look (T-114)

- Expected: in Live TV the focused category row and the focused channel row are white with dark text and icons (readable, no shadow). Quality marks and "+N" are outlines, the guide progress is a thin line without a track, the LIVE badge is a red outline. Behaviour is unchanged: keys, focus order, scrolling, menus.
- Marker: `private class RowInk(val hi: Color, val mid: Color, val acc: Color, val gold: Color)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `DS.LiveRed.copy(alpha = 0.6f)` in `app/src/main/java/com/ipvio/stream/LiveNow.kt`
- Test steps: see `docs/tasks/T-114-design-stage-b-live-tv.md`.

### B-072 Home parts with the new look (T-115)

- Expected: cards on the home screen have a 4 dp white focus frame and small corners, no shadow; the other cards of the row stay dimmed. Progress is a thin line without a track, LIVE and "NOW" marks are outlines. The big preview picture at the top fades into the background from the bottom only. Behaviour is unchanged: focus order, preview, trailer, edit mode.
- Marker: `.drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value }` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `one fade from the bottom only` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Test steps: see `docs/tasks/T-115-design-stage-b-home-parts.md`.

### B-073 Sports Hub with the new look (T-116)

- Expected: in the Sports Hub the focused game, sport and channel cards have a 4 dp white frame and small corners, no shadow and no green frame; the focused sport row is white with dark text. LIVE is a red outline. Standings and tables have striped rows. The game alert is a glass pill at the bottom, centred, and takes no focus; the mini score is a glass pill in the chosen corner. Behaviour is unchanged: keys, focus order, alerts, jump to the game.
- Marker: `.drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value }` in `app/src/main/java/com/ipvio/stream/SportTab.kt`
- Marker: `contentAlignment = Alignment.BottomCenter) {` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Test steps: see `docs/tasks/T-116-design-stage-b-sport.md`.

### B-074 View settings previews with the new look (T-117)

- Expected: the design preview panel in Settings > Design and color shows a sample card with a white focus frame; the chosen colour shows in the progress line, the outline "4K" badge and the play icon. The mini pictures in Settings > View use small corners, and the banner and cinema pictures fade from the bottom only. Behaviour is unchanged: highlighting a choice shows the preview, OK applies it, "Start live preview" opens the real app.
- Marker: `.border(DS.PictureFocusBorder, DS.FocusFill, card)` in `app/src/main/java/com/ipvio/stream/DesignPreview.kt`
- Marker: `fade from the bottom only` in `app/src/main/java/com/ipvio/stream/ViewSettings.kt`
- Test steps: see `docs/tasks/T-117-design-stage-b-view-settings.md`.

### B-075 Simple mode and downloads with the new look (T-118)

- Expected: in the simple-mode channel picker and in the episode download dialog the focused row is white with dark text and icons; a chosen episode is green with a dark check mark. The simple-mode tile highlight (user colour, thickness, inner line, enlargement 1.06) is unchanged. The channel name in the player is a glass pill. Behaviour is unchanged: selecting, starting, switching, downloading.
- Marker: `if (on && Boomer.anim) 1.06f else 1f, focusTween(), label = "boomerTile")` in `app/src/main/java/com/ipvio/stream/Boomer.kt`
- Marker: `DS.SuccessSoft` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Test steps: see `docs/tasks/T-118-design-stage-b-simple-mode-downloads.md`.

### B-076 Add playlist, edit dialog and import with the new look (T-119)

- Expected: the add playlist screen has the theme colour with slightly darker edges and no coloured glow; the "Important to know" box is a green stripe with text; the phone card shows the steps as outline numbers joined by a thin line, and the QR code still takes the focus (white 4 dp frame) and opens the big QR on OK. The edit dialog and the import boxes have small or 22 dp corners; warnings are gold, errors red. Behaviour is unchanged: adding, editing, loading, phone transfer, import.
- Marker: `DS.PictureFocusBorder else 0.dp, DS.FocusFill` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Marker: `.background(Tok.GlassStrong).border(DS.Line, DS.Hairline, RoundedCornerShape(DS.RadiusPanel)).padding(24.dp)` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Test steps: see `docs/tasks/T-119-design-stage-b-playlist-import.md`.
- Status: not device tested.

### B-077 Dialogs and language list with the new look (T-120)

- Expected: update, what's new, phone edit, remote and slow-load windows have 22 dp corners and a thin line. In the language list the focused row is white with dark text; chosen languages keep the accent surface. Warnings are gold, errors red. Behaviour unchanged.
- Marker: `val bgC by animateColorAsState(if (f) DS.FocusFill else if (checked) lerp(Surf, Accent1, 0.18f) else Surf, focusTween(), label = "langBg")` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `.background(Tok.GlassStrong).border(DS.Line, DS.Hairline, RoundedCornerShape(DS.RadiusPanel)).padding(32.dp)` in `app/src/main/java/com/ipvio/stream/UpdatePrompt.kt`
- Test steps: see `docs/tasks/T-120-design-stage-b-dialogs.md`.

### B-078 Search window, multi view, dual view and sidebar with the new look (T-121)

- Expected: the guide search window has 22 dp corners; the focused hit row is white with dark text. The sidebar keeps its white focus row. Multi view tiles keep the white 4 dp focus frame. Behaviour unchanged.
- Marker: `val rowBg by animateColorAsState(if (f) DS.FocusFill else DS.Overlay1, focusTween(), label = "hitBg")` in `app/src/main/java/com/ipvio/stream/GuideSearch.kt`
- Marker: `.border(if (f) 4.dp else 0.dp, if (f) Color.White else Color.Transparent, RoundedCornerShape(DS.RadiusCard))` in `app/src/main/java/com/ipvio/stream/MultiView.kt`
- Test steps: see `docs/tasks/T-121-design-stage-b-overlays.md`.
- Status: not device tested.

### B-079 Home, detail, search and browse screens with the new look (T-122)

- Expected: wide cards on Home, episode pictures on the detail page and sport cards in the search have the white 4 dp focus frame; the episode row has no shadow; the focused season entry is white with dark text. Behaviour unchanged.
- Marker: `val fb = animateColorAsState(if (f) DS.FocusFill else Color.Transparent, focusTween(), label = "epFb")` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `.drawnBorder(DS.PictureFocusBorder, DS.RadiusCard) { fb.value }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps: see `docs/tasks/T-122-design-stage-c-screens.md`.
- Status: not device tested.

### B-080 Settings rows, chips and tiles with the new look (T-123)

- Expected: toggle rows (22 dp) and select rows (6 dp) are white with dark text on focus; OK still toggles or opens the list. Chips are white on focus, swatches get a white 4 dp border, settings tiles have 6 dp corners.
- Marker: `val bgC by animateColorAsState(if (f) DS.FocusFill else Surf, focusTween(), label = "toggleBg")` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `val bgC by animateColorAsState(if (f) DS.FocusFill else Surf, focusTween(), label = "selectBg")` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: see `docs/tasks/T-123-design-stage-c-settings.md`.
- Status: not device tested.

### B-081 Messages as a glass pill and empty lists with ghost posters (T-124)

- Expected: short messages (back to exit, list changes, download started, import result) appear as a glass pill at the bottom centre and disappear after about 2 s (3.5 s for long ones); the text is unchanged. Empty lists (favourites, my list, continue watching, no hits) show three dashed poster outlines with the icon in the middle.
- Marker: `AppToastHost()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `const val LONG_MS = 3500L` in `app/src/main/java/com/ipvio/stream/AppToastLogic.kt`
- Marker: `private fun Modifier.ghostOutline(): Modifier` in `app/src/main/java/com/ipvio/stream/Visuals.kt`
- Test steps: see `docs/tasks/T-124-design-stage-c-toasts-empty.md`.
- Status: not device tested.

### B-082 Error states and status colours (T-125)

- Expected: a failed load in the Sports Hub is large text on the left with a warning icon and the retry button (which still works). Failure text is red, warnings orange-yellow, good states green; stars, 4K and ratings stay gold.
- Marker: `val Error = Color(0xFFFF4D4F)` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `val Warning = Color(0xFFFFB020)` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `fun ErrorState(` in `app/src/main/java/com/ipvio/stream/Visuals.kt`
- Test steps: see `docs/tasks/T-125-design-stage-c-errors-status.md`.
- Status: not device tested.

### B-083 Default background of a new install (T-126)

- Expected: a fresh install starts with the deep blue background ("Tiefblau"). An install that already has a stored background keeps it after the update; a chosen background stays after a restart.
- Marker: `const val NEW_DEFAULT_BG = 4` in `app/src/main/java/com/ipvio/stream/LookDefaultsLogic.kt`
- Marker: `val freshLook = LookDefaultsLogic.isFreshInstall(` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Test steps: see `docs/tasks/T-126-design-stage-c-default-background.md`.
- Status: not device tested.

### B-084 Season numbers and download ring (T-127)

- Expected: the season list on a series page shows round numbers; Right or OK on a number shows that season and jumps to its first episode, Left from the episodes returns to the numbers. The download list shows a filling ring in front of the status while a download runs or is paused.
- Marker: `// Serien-Detail (B-135): playback options` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `fun ProgressRing(fraction: Float` in `app/src/main/java/com/ipvio/stream/Visuals.kt`
- Test steps: see `docs/tasks/T-127-design-stage-c-seasons-ring.md`.
- Status: not device tested.

### B-085 Calibration corners and phone pairing layout (T-128)

- Expected: the screen margin test draws red corner marks at the picture edge and white corner marks with a green dot at the safe frame; the arrow keys still change the margin and OK saves. The phone card on the add playlist screen has the QR code on the left (focusable, OK opens the big QR) and the steps on the right.
- Marker: `// T-128 (DESIGN.md 4.6): corners only. Outer edge of the picture: four red corner marks` in `app/src/main/java/com/ipvio/stream/FitCalibration.kt`
- Marker: `// Layout: the QR code sits on top, the steps and the address run underneath` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps: see `docs/tasks/T-128-design-stage-c-calibration-pairing.md`.
- Status: not device tested.

### B-086 New logo in the icons, banner and loading screen (T-129)

- Expected: the app icon, the themed icon, the TV banner and the mark on the loading screen show the remote mark with the round hole and the white play sign; the app still starts from the launcher and the banner shows on the TV home screen.
- Marker: `def mark(px: int, mono: bool = False)` in `docs/brand/make_assets.py`
- Marker: `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` in `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Test steps: see `docs/tasks/T-129-design-stage-c-logo.md`.
- Status: not device tested.

### B-087 Simple mode channel numbers and grey error code (T-131)

- Expected: in the simple mode the channel row shows the position in the row as a big number with the name below (or a number pill on the logo); OK still plays the channel. A failed Sports Hub load shows a grey technical code under the text and the retry button still works.
- Marker: `// T-131 (DESIGN.md 4.6): big channel number, name below.` in `app/src/main/java/com/ipvio/stream/Boomer.kt`
- Marker: `@Volatile var lastError = ""` in `app/src/main/java/com/ipvio/stream/SportData.kt`
- Test steps: see `docs/tasks/T-131-design-stage-c-open-points.md`.
- Status: not device tested.

### B-088 Neon remote logo in the app and on the loading screen (T-136)

- Expected: every in-app mark (sidebar, home screen, add playlist dialog and the picker dialog of the loading screen) shows the neon ring with the remote and the coloured keys. The loading screen shows that mark with the bold "IPVIO" wordmark next to it, pulsing while a load moves on, as before. Nothing else changes.
- Marker: `fun BrandLockup(modifier: Modifier = Modifier)` in `app/src/main/java/com/ipvio/stream/Brand.kt`
- Marker: `BrandWordmark(Modifier.height(34.dp))` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt` (T-137: the emblem and the wordmark are two images now)
- Marker: `STOPS = [` in `docs/brand/make_neon_logo.py`
- Test steps: see `docs/tasks/T-136-neon-logo-in-app.md`.

### B-089 Loading screen: turning emblem and entry counts (T-137)

- Expected: on the loading screen the neon emblem turns slowly (one turn in 12 s) and stays still with "Motion: off". The bold "IPVIO" wordmark stands beside it, not under it. Below the status text a line shows one total of the entries loaded so far ("N entries loaded", T-140; before: separate counts for channels, movies and series). The remote is centred in the ring in the emblem and in the lockup image.
- Marker: `val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "spin")` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `BrandMark(Modifier.size(96.dp).rotate(if (moving) spin else 0f))` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `fun BrandWordmark(modifier: Modifier = Modifier)` in `app/src/main/java/com/ipvio/stream/Brand.kt`
- Marker: `rc = (512, 512)` in `docs/brand/make_neon_logo.py`
- Test steps (not device tested): 1. Start a playlist load: the emblem turns slowly, the wordmark sits to its right. 2. Settings > View > Motion off: the emblem stays still. 3. While the list loads, one total line ("N entries loaded") grows every few seconds. 4. Check on a 1080p TV that the emblem is sharp and the remote sits in the middle of the ring.

### B-090 Language from the script of a category name (T-109a)

- Expected: a category whose name has no language code or language word (for example Arabic, Cyrillic, Greek, Hebrew, Hindi, Thai, Chinese, Korean or Japanese letters) gets the language of its script instead of "?". Latin names without a code stay "?". A name needs more than half of its letters in one script. Codes and words still win.
- Marker: `fun detectScript(text: String): String?` in `app/src/main/java/com/ipvio/stream/LangTagLogic.kt`
- Marker: `?: detectScript(group) ?: UNKNOWN` in `app/src/main/java/com/ipvio/stream/LangTagLogic.kt`
- Test steps (not device tested): 1. Load a playlist with Arabic or Cyrillic categories. 2. Settings > Languages: they appear under their language, not under "?". 3. Hide "?" (if you did): these titles now follow their language, not "?".
- Open (T-109a, maintainer decision 4): a one-time migration of a hidden "?" is not done yet.

### B-091 Player focus is white, live red and pills use the design tokens (T-138)

- Expected: the focused control button, archive row, guide row and guide block in the player have a white border (not green). The LIVE badge uses the error red. Round buttons and pills keep their round shape. Playback, guide content and keys are unchanged.
- Marker: `if (f) DS.FocusFill else Color(0x59FFFFFF), shape)` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `val Live = DS.Error` in `app/src/main/java/com/ipvio/stream/PlayerTheme.kt`
- Test steps (not device tested): see `docs/tasks/T-138-player-look.md`.

### B-092 Content choice logic: folders, search and selection (T-109a, no screen yet)

- Expected: no user-visible change yet. Pure logic only: the choice screens (T-109b) and the load flow (T-109c) are not built.
- Marker: `fun folders(names: List<String>, minSize: Int = 2)` in `app/src/main/java/com/ipvio/stream/ContentChoiceLogic.kt`
- Test steps: not applicable until T-109b.

### B-093 Choose content before loading (T-109c, switch on for new installs, off for existing users)

- Expected: the switch Settings > Playlists > "Choose content before loading" is on from the start for everyone who has not switched it by hand, so the first playlist already asks without any setting. With it on, adding a playlist asks every time, whatever its size, once the list is downloaded and before it is read. Step 1 "Which languages do you watch?": one tile per language found in the category names (app language and English start selected; if the list has neither, every language starts selected); "Load", "Next", "Select all", "Select none", "Load everything". Step 2 "Select categories": tiles like the language tiles (four per row, compact buttons and search field), the biggest first (most entries; a folder by the sum of its categories): folder tiles by common beginning ("DE", "FR", "4K" ...) first, then single categories, each with its entry count and language code. OK on a folder tile opens it (heading "Select categories · DE", Back closes), OK held selects or drops the whole folder, OK on a category tile unchecks it; a search field finds characters and prefixes ("24/7", "DE |", "|"); filter All / Live TV / Movies / Series; "Select all" / "Select none" act on what the search shows. A search shows the matching categories as tiles without folders. A language tile and the categories are one choice: a tile drops or keeps all categories of that language, and single categories can be changed afterwards. Everything without a language starts selected. "Load" reads only the chosen categories; the playlist shows no category that was left out. Back from step 2 returns to step 1; Back on step 1 shows a hint, the second press cancels the load. With the switch off, or for a playlist added before, nothing changes. The choice is stored per playlist and applies to every later reload of that playlist.
- Marker: `fun scanCategories(reader: java.io.Reader` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `private suspend fun askContent(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun ContentPicker(` in `app/src/main/java/com/ipvio/stream/ContentChoiceScreen.kt`
- Marker: `object CategoryCut` in `app/src/main/java/com/ipvio/stream/ContentChoiceLogic.kt`
- Test steps (**not device tested**): 1. Fresh install (or clear the data): no setting changed. 2. Add a playlist: after the download the screen "Which languages do you watch?" shows. 3. Uncheck a language, press "Load": the playlist shows no title of that language's categories. 4. Add the same list again, press "Next", type "24/7" in the search, "Select none", "Load": no 24/7 category in Live TV. 5. Type "DE |": only the categories with that prefix show; "Select all" selects exactly those. 6. Back on step 1 twice: the load is cancelled, the playlist is not added. 7. Switch off, add a playlist: no question, everything loads as before. 8. Reload the first playlist: no question, the same categories stay out.

### B-096 Change the content choice of a loaded playlist (T-109c)

- Expected: Settings > Playlists > (a playlist) > "Choose content" reads the stored whole list (no download; the button shows "Reading categories ..." meanwhile) and opens "Select categories" with the current choice (not the language step). Back cancels. "Load" stores the choice and the list is read again from the stored list; favorites, history and resume points stay. Categories that were not in the list when the choice was made are counted ("N new categories ...", filter "New categories") and stay selected. Without a stored whole list a message asks to reload the playlist once.
- Marker: `suspend fun rechoose(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. A playlist added with a choice. 2. Settings > Playlists > "Choose content": the categories show, the dropped ones unchecked. 3. Check one, "Load": it appears in Movies / Series / Live TV after the re-read. 4. Uncheck another: it disappears. 5. Press Back in the screen: nothing changes.

### B-097 One-time migration of a hidden "?" (T-109a, decision 4)

- Expected: a profile that had the language "?" (no tag) hidden gets the script languages (Arabic, Russian, Greek, Hebrew, Hindi, Thai, Chinese, Korean, Japanese) hidden once as well, because categories in those scripts used to be "?". Done once per profile at the start; later changes are the user's.
- Marker: `script_migrated` in `app/src/main/java/com/ipvio/stream/LangFilter.kt`
- Test steps (**not device tested**): 1. Hide "?" in Settings > Sprachen der Inhalte (old build), update. 2. The script languages are hidden too, the list shows no title of those categories. 3. A profile that never hid "?" is unchanged.

### B-094 Open folder on the category page: focus on its first category, heading names it (T-139)

- Expected: in Movies or Series > Categories, OK on a folder row ("ES  ›") opens it with the first category of the folder selected and focused; the sidebar does not open and the list starts at the top. The heading reads "Movies · Categories · ES". Back closes the folder and the folder row is selected again.
- Marker: `val folderFirst = remember { booleanArrayOf(true) }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**): 1. Movies > Categories with a list that has folders. 2. Scroll down, press OK on a folder: the first category inside is highlighted, no sidebar. 3. The heading shows the folder name after "Categories". 4. Back: the folder row is highlighted again.

### B-095 Favorite categories of Movies and Series, hint (T-139)

- Expected: hold OK (or the menu key) on a category opens its menu; "Add to favorites" puts it at the very top of the list with a star, newest favorite first; "Remove from favorites" puts it back. The choice is kept per profile and per area (Movies, Series) and is in the backup. A hint "Hold OK = favorite category" shows at the top right of the page (list view). Recently watched and My list cannot be marked.
- Marker: `object VodCatFavs` in `app/src/main/java/com/ipvio/stream/VodCatFavs.kt`
- Marker: `fun split(names: List<String>, favOrder: List<String>)` in `app/src/main/java/com/ipvio/stream/CatFavLogic.kt`
- Test steps (**not device tested**): 1. Movies > Categories, hold OK on "DE": menu with "Add to favorites". 2. Choose it: "DE" is the first row, with a star. 3. Mark a second one: it stands above "DE". 4. Leave and reopen the page, restart the app: the order stays. 5. Series has its own favorites. 6. Menu on a favorite: "Remove from favorites".

### B-098 Xtream: the question comes during the download, optionally only the chosen categories are downloaded (T-109e, T-109d)

- Expected: with "Choose content before loading" on and an Xtream login that is just added, the question shows at once after "Add" (the categories come from the provider's interface, three small requests; entry counts are not known and not shown), while the whole list (get.php) downloads in the background. The choice is applied when the list is read. Cancel (Back twice) stops the running download. With the second switch "Download only the chosen categories" on, the question comes first and the download then takes only the chosen categories through the provider's interface (`player_api.php`): up to 60 chosen categories of a kind one by one, more: the whole kind is read and the dropped ones skipped. Series then load their episodes when opened (as for logins that use the interface). Every later reload of that playlist does the same; "Choose content" asks the provider for the categories and downloads again after a change. If the interface fails, the whole list (get.php) is loaded and the choice is applied while reading. M3U addresses, files and Stalker portals keep the question after the download. With both switches off nothing changes.
- Marker: `private suspend fun downloadAsking(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun categoryChoices(a: XtreamLogic.Acct)` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Marker: `private fun streamKind(` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Marker: `class CutSet(` in `app/src/main/java/com/ipvio/stream/ContentChoiceLogic.kt`
- Test steps (**not device tested**): 1. Switch "Choose content before loading" on, "Download only the chosen categories" off. Add the Xtream login: the language question shows within seconds, the download progress runs behind it; after "Load" the list is read without the dropped categories. 2. Press Back twice on the question: the load stops, nothing is added. 3. Switch "Download only the chosen categories" on, add the login again: the question first, then a smaller download (see the Diagnostics log line "only the chosen categories through the provider's API"); Live TV, Movies and Series show only the chosen categories; open a series: its episodes load. 4. Settings > Playlists > "Choose content": the categories come from the provider; change one, "Load": the list downloads again. 5. Compare the load time of 1 and 3 with the 562 MB list (log lines "list downloaded", "list read and parsed").

### B-101 App language Hebrew, right to left (T-142)

- Expected: Settings > Language & region > App language lists "עברית" as the last entry. Choosing it shows the menus in Hebrew with the layout mirrored (sidebar on the right), like Arabic. Devices set to Hebrew (also reported as the legacy code "iw") get Hebrew with "Automatic (device)". The other languages keep their stored choice.
- Marker: `"he")` in `app/src/main/java/com/ipvio/stream/I18nCore.kt`
- Marker: `Lang.code() == "he"` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `I18nCore.CODES.indexOf("he"), DictHe1` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Test steps: see `docs/tasks/T-142-hebrew-app-language.md`.
- Status: device tested (NVIDIA SHIELD Android 11, Android TV 14 emulator), 4 Dec 2026.

### B-099 Add Playlist on TV: two steps, the phone first (T-140 step 3)

- Expected (TV only; tablet and phone keep the old one-screen layout until T-140 step 4): step 1 shows the large QR code (220 dp) with the address and the code, the line "Waiting for your phone …", and on the left the buttons "Enter manually", "Restore backup from another device" and "Continue without playlist" (or "Cancel" when a playlist already exists). Focus starts on "Enter manually". Step 2 (manual entry) shows three mode choices (M3U link, Xtream-Login, Stalker portal; the chosen one has a dot) and only the fields of that mode; "Advanced" opens the user agent ("Identifier: VLC"), the box model (Stalker) and the backup servers (Xtream); "Add" adds, "Back" returns to step 1. Back in step 2 returns to step 1; Back in step 1 cancels only when a playlist already exists. An interrupted entry opens step 2 with its fields filled in. A login sent from the phone fills the fields, switches to step 2 and starts loading as before. The screen is no longer shrunk (no density override on TV); the notice "Good to know" is unchanged and sits at the bottom of the left column.
- Marker: `object AddPlaylistStepLogic` in `app/src/main/java/com/ipvio/stream/AddPlaylistStepLogic.kt`
- Marker: `private fun PhoneCardTv(` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Marker: `private fun ModeTab(` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. First start (no playlist): step 1 shows, focus on "Enter manually", QR on the right is readable from the sofa; the phone page opens from the QR and sends a login: loading starts. 2. OK on "Enter manually": step 2; M3U, Xtream and Stalker each show only their fields; the chosen mode has a dot. 3. Xtream: "Advanced" shows the user agent, "+ Backup-Server" and its hint; "Add" with a wrong login shows the error under the fields. 4. Back in step 2: step 1, not the home screen; Back in step 1 does nothing (no playlist yet). 5. Add a playlist, then Settings > Playlists > add another: step 1 shows "Cancel"; Back and Cancel return to the app. 6. Kill the app while a list loads, reopen: step 2 with the fields filled in, loading resumes. 7. "Restore a backup" and "Continue without playlist" work as before. 8. Compare the text size with the old build: hints and notice are larger.
- Also (T-140, maintainer decision): the "Check for updates" card of the first start is gone, so nothing covers the QR code or the phone code on step 1. All buttons of the TV screen have one size and the phone card starts at the same height as the left column. Test step: first start without a playlist: no card appears over the phone code; Settings still has "Check for updates automatically".
- Also (T-140, maintainer request): step 2 keeps the phone card on the right and shows all fields in one column; the eye inside the password field toggles the password (focusable, white round fill); "Advanced" turns into "Simple" while the expert fields are open; Stalker serial number and device IDs sit behind "Advanced". On a device without a file picker, "Restore backup from another device" and "File from device" open a window with the QR code and address of the phone page; the phone main page then links to "Upload backup" (`/restore`, a page that only restores, with the code from the TV; no download of a backup on this screen).
- Marker: `"GET /restore" -> if (restore != null)` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `private fun EyeToggle(` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Step 2, Xtream: the eye at the right end of the password field shows and hides the password; Right from the field reaches the eye. 2. "Advanced" opens fields and the button reads "Simple"; "Simple" closes them. 3. Stalker: serial number and device IDs only under "Advanced". 4. Step 1, "Restore backup from another device": a window with a QR code; scan it, the phone page shows "Upload backup"; choose a backup JSON, enter the code from the TV: the app restarts with the data. 5. The same with "File from device" (M3U mode): upload a playlist file from the phone. 6. Without Wi-Fi the error text about the missing connection shows instead of the window.
- Also (T-140, maintainer pick "D" of the button drafts): on the TV Add playlist screen all buttons are `ListButton` rows (dark row, label left, arrow right, minimum height 52 dp). The main action ("Enter manually" in step 1, "Add" in step 2) is filled with the accent colour; focused, it keeps its fill and gets a white ring. All other buttons turn white with dark text when focused. Step 2: "Add" stands alone full width, "Advanced" / "Simple" and "Back" sit side by side below it, "Choose languages" below that when offered.
- Marker: `fun ListButton(` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Test steps (**not device tested**, Fire TV): 1. Step 1: "Enter manually" is green, the other rows dark with an arrow, all the same height and width. 2. Move focus over the rows: a dark row turns white; "Enter manually" stays green with a white ring. 3. Step 2: the three modes are equal thirds, no text cut off; "Add" is green and full width; "Advanced" and "Back" below it side by side. 4. Long labels ("Restore backup from another device") wrap inside the row instead of being cut.

### B-100 Loading screen: more readable, no quotes or sayings (T-140)

- Expected: the loading screen keeps its calm centred layout (turning emblem, wordmark, status text, counts, progress bar). Texts are larger and brighter (status text and counts 15 sp or more, hints and the footer line clearly readable), the progress bar is wider and thicker. The quotes (from 5 minutes) and sayings (from 10 minutes) no longer appear, however long the load takes. From 15 minutes the hint about the language selection still appears with two list buttons ("Choose languages" main action, "Keep waiting"). Removal approved by the maintainer.
- Marker: `val showHint = LoadFun.stage(elapsed) >= 3 && !hintClosed && !PlaylistStore.askRequested` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `ListButton("Sprachen wählen", Modifier.weight(1f).focusRequester(first), primary = true, center = true)` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Test steps (**not device tested**, Fire TV): 1. Start a playlist load: the text is easy to read from the sofa, the bar is clearly visible. 2. Let a slow load run past 5 and 10 minutes: no quote or saying appears. 3. Past 15 minutes: the language hint shows two rows side by side; OK on "Choose languages" opens the picker, "Keep waiting" closes the hint. 4. Back twice cancels within a second or two, also while the counts of an Xtream login are still loading (reported: nothing happened); the Add playlist screen comes back with the message that loading was cancelled.
- Marker: `runCatching { client.dispatcher.cancelAll() }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`

### B-102 Buttons are pills; data-removing actions have a red outline (design decisions, 7 Dec 2026)

- Expected: list buttons (`ListButton`, e.g. the Add playlist buttons) are full pills; the mode tabs of the Add playlist screen are pills too. A focused button turns white with dark text (unchanged). A data-removing action (`ConfirmPill`, default) shows a red outline and red text at rest; the first press asks "Wirklich? OK zum Bestätigen" (the question expires after 4 s), the second press runs it. "Verschieben und neu starten" (download folder) keeps the normal outline. The load-error screen of the home screen shows a warning icon in an outline circle above the text instead of the brand mark. No radius 8 dp is left in the app.
- Marker: `fun ListButton(` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `val redAtRest = danger && !light && !f` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Marker: `fun ConfirmPill(label: String, danger: Boolean = true` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `"Verschieben und neu starten", danger = false` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Marker: `Modifier.size(72.dp).clip(RoundedCornerShape(DS.RadiusPillPercent))` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Add playlist (TV, step 1 and 2): buttons are pills, the main action is green at rest, focus turns any button white. 2. Settings > Playlists > delete a playlist: the "Delete" button is red-outlined; OK once asks "Wirklich?", OK again deletes. 3. Settings > Downloads > move folder: the button is not red. 4. Home with no network (wrong playlist address): the error text has a warning icon in a circle above it; "Try again" still works.
- Status: not device tested. Code only; no build here (CLAUDE.md section 3).

### B-103 Switch and select rows are pills; poster and landscape cards grow to 1.04 on focus (UI loop, queue A1, A3, A12)

- Expected: switch rows (`ToggleRow`) and selection rows (`SelectRow`) have the full pill shape. Poster and landscape cards on focus scale to 1.04 with the existing white 4 dp frame. Focus colour unchanged (white).
- Marker: `// B-132: switch rows are rectangles` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `focusScale(1.04f) else 1f, focusTween(), label = "ptile")` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `focusScale(1.04f) else 1f, focusTween(), label = "land")` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings: a switch row and a selection row are pills; focus turns them white. 2. Home: move across a poster row and a landscape row; the focused card grows only slightly.
- Status: not device tested. Code only; no build here.

### B-104 New-episode badge is outline-only (UI loop, queue C14)

- Expected: the "Neue Folge" badge on a series poster (a favourite series with a new episode) is an outline badge with the sparkle icon, no filled background.
- Marker: `Badge("Neue Folge", fg = Accent2, icon = AIcon.Sparkle)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps (**not device tested**, Fire TV): 1. Favourite a series that has a new episode (or use the bell test data). 2. Home row: the badge is outlined, not filled; the text stays readable.
- Status: not device tested. Code only; no build here.

### B-105 Filter tiles are pills; TLS consent dialog uses the 22 dp panel radius (UI loop, queue C7, B9)

- Expected: the filter tiles (`FilterTile`, with the arrow for the drop-down) are full pills. The TLS consent dialog has the same 22 dp corner as the other dialogs.
- Marker: `// B-132: filter tiles are rectangles` in `app/src/main/java/com/ipvio/stream/Dropdown.kt` (inside `FilterTile`, line 81)
- Marker: `Modifier.width(720.dp).clip(RoundedCornerShape(DS.RadiusPanel))` in `app/src/main/java/com/ipvio/stream/TlsConsentDialog.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Movies > filter tiles: pills with the arrow; focus turns white. 2. Settings that show the TLS consent dialog: the corners match the other dialogs.
- Status: not device tested. Code only; no build here.

### B-106 Demo mode shows an outline DEMO badge on the home screen (UI loop, queue C4)

- Expected: when the app runs in demo mode ("Continue without playlist"), the home screen shows an outline badge "DEMO" at the top centre. Outside demo mode nothing is shown.
- Marker: `if (DemoMode.active) Box(Modifier.fillMaxSize().padding(top = dpx(22)), contentAlignment = Alignment.TopCenter) { Badge("DEMO", fg = Accent2) }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Add playlist > "Continue without playlist": the home screen shows the outlined DEMO badge at the top centre. 2. Add a real playlist: the badge is gone.
- Status: not device tested. Code only; no build here.

### B-107 Person photos in the cast row: white focus ring (UI loop, queue C1)

- Expected: the round person photo in the cast row keeps its circle; on focus its ring is white (was accent), like every other focus.
- Marker: `.border(3.dp, if (f) DS.FocusFill else Color.Transparent, CircleShape),` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Test steps (**not device tested**, Fire TV): 1. Detail page of a movie with cast: move focus along the cast row; the ring is white.
- Status: not device tested. Code only; no build here.

### B-108 Small text is 15 sp in all screens outside the player (UI loop, queue B13, C30)

- Expected: texts that were 12, 13 or 14 sp are 15 sp on every screen outside the player (settings, sport, browse, detail, add playlist, loading, downloads, drive, view settings and others). Player screens (`Player*.kt`, `DualView.kt`, `MultiView.kt`) are unchanged.
- Marker: `fontSize = 15.sp` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `fontSize = 15.sp` in `app/src/main/java/com/ipvio/stream/SportTab.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings: all hints and labels are 15 sp; check that no line is cut off. 2. Sport hub and sport table: text fits in the cards. 3. Add playlist and loading screen: text fits. 4. Player: unchanged.
- Status: not device tested. Code only; no build here. Tight layouts may need a second look on the device.

### B-109 Bell and profile share one glass group in the header (UI loop, queue A6)

- Expected: the bell and the profile circle in the top-right header sit in one glass capsule (`DS.Overlay1`, hairline `DS.GlassLine`). Each icon keeps its own white focus circle; the focus order and the profile focus request are unchanged. The View button, the playlist button and the clock stay outside the group.
- Marker: `// A6: bell and profile share one glass group` in `app/src/main/java/com/ipvio/stream/Header.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Home screen: the bell and profile look like one capsule at rest. 2. Move focus with the remote: bell, then profile; each shows the white circle, and the capsule does not move. 3. Open the bell list and the profile: both still open. 4. With several playlists and the clock on: the header row still fits on one line.
- Status: not device tested. Code only; no build here.

### B-110 Home rows show an arrow at the right edge while more titles follow (UI loop, queue C24)

- Expected: when a home row can scroll further to the right, a round dark button with an arrow sits at the right edge of the row. It disappears at the end of the row. The soft fade is gone.
- Marker: `// C24: arrow at the row edge` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Home screen: a row with more titles than fit shows the arrow at its right edge. 2. Move to the last title: the arrow disappears. 3. Short rows show no arrow. 4. Focus, scrolling and the card expansion work as before.
- Status: not device tested. Code only; no build here.

### B-111 Channel card without a programme title shows a red dot before "Live" (UI loop, queue C17)

- Expected: a channel card on the home screen without a known programme title shows a red dot and "Live" in the line where the programme would be. The dot is static, not pulsing, so the card does not redraw every frame.
- Marker: `// C17: red dot plus` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Live TV row on the home screen: a channel without an EPG entry shows the red dot and "Live". 2. A channel with an EPG entry shows the programme title as before. 3. Text and dot fit in the card.
- Status: not device tested. Code only; no build here.

### B-112 Add playlist on TV: phone pairing has the QR code on the left and the steps on the right (UI loop, queue C22)

- Expected: in the phone card of Add playlist, the QR code sits on top and the text underneath (B-122); the text "Wartet auf das Handy …", the network note, the address and the code sit on the right. Pressing OK on the QR code still opens the large QR dialog. Update: the QR code is 150 dp (as in the phone card T-128) and the gap is 20 dp, so the text column is wide enough to read.
- Marker: `// Layout: the QR code sits on top, the steps and the address run underneath` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Add playlist on the TV: the QR code is left, the text and address right. 2. The address and the code are fully visible, also on a small TV. 3. OK on the QR code opens the large QR code. 4. Without a network the warning text still shows.
- Status: not device tested. Code only; no build here.

### B-113 Settings: the phone-open information has an accent stripe and no box (UI loop, queue C16)

- Expected: after "Am Handy öffnen" in Settings > Diagnostics, the information about the address, the QR code and the code sits beside a thin accent stripe on the left. The grey box around it is gone. The text is unchanged.
- Marker: `// C16: info notice = accent stripe` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings > Diagnostics > "Am Handy öffnen": the stripe shows on the left, no box. 2. The address, the QR code and the code are all visible. 3. Without a Wi-Fi connection the warning text still shows.
- Status: not device tested. Code only; no build here.

### B-114 Colour choice: each swatch has a small preview pill (UI loop, queue C36)

- Expected: under each colour swatch of the custom colours (Settings > Design) a small pill in the same colour shows the word "Aa" in a matching readable colour. Choosing and focusing work as before.
- Marker: `// C36: the swatch plus a small app preview` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings > Design > custom colours: each swatch has a pill with "Aa". 2. The pill matches the swatch colour; the "Aa" is readable on dark and light colours. 3. Choosing a colour still applies it. 4. The swatch rows fit the screen.
- Status: not device tested. Code only; no build here.

### B-115 Phone pages follow the phone's light or dark theme (UI loop, queue C18)

- Expected: the phone pages (remote control, import, edit playlists) keep their dark look when the phone uses the dark theme. With the light theme they use light backgrounds and dark text; the green buttons keep their colours. The routes (`/r`, `/b/CODE`) and their parameters are unchanged.
- Marker: `@media (prefers-color-scheme: light)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `@media (prefers-color-scheme: light)` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `@media (prefers-color-scheme: light)` in `app/src/main/java/com/ipvio/stream/PhoneEditLogic.kt`
- Test steps (**not device tested**, phone with light and dark theme): 1. Phone in dark theme: the pages look as before. 2. Phone in light theme: the remote page, the import page and the edit page are light, text is readable, input fields are visible. 3. The green buttons still work. 4. The routes open as before.
- Status: not device tested. Code only; no build here. The browser tab colour (`theme-color`) stays dark.

### B-116 Player: "IM ARCHIV" in the TV guide is an outline badge (UI loop, queue C2)
- Marker: `// C2: "IM ARCHIV" is an outline badge` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`

- Expected: in the TV guide of the player, a show that can be played from the archive shows "IM ARCHIV" as an outline badge with no fill. "JETZT" keeps its accent fill; other statuses keep their translucent fill. The text and the playback are unchanged.
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Live TV, TV guide, a channel with archive: a past show that can be played shows the outline "IM ARCHIV". 2. The current show still shows "JETZT" with the accent fill. 3. Opening the archive show still starts playback from the archive.
- Status: not device tested. Visual change in a protected file, approved by the maintainer on 2026-12-08 (visual items only).

### B-117 Player: skip and next-episode pills use the theme's glass colour (UI loop, queue C15)
- Marker: `// C15: glass token of the theme` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Status: not device tested. Approved by the maintainer on 8 Dec 2026 (CLAUDE.md section 6).
### B-118 Player timeline: 6 dp accent track, no growth on focus; time bubble stays (UI loop, queue A7)
- Marker: `// A7: the track is 6 dp at rest and on focus` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Status: not device tested. Approved by the maintainer on 8 Dec 2026 (CLAUDE.md section 6).
### B-119 Settings overview: neutral tiles instead of a coloured gradient per area (UI loop, queue C28)

- Expected: the nine tiles of the Settings overview are neutral dark glass with a hairline border and a 6 dp radius. The icon is in the accent colour on a soft circle. The title, the description and the arrow are white. On focus the tile turns white with dark text and a white frame, as the other tiles do. The per-area colour gradients are gone. Each tile still opens its own page.
- Marker: `Settings tile: neutral dark glass with a hairline` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings overview: all tiles look the same (neutral), no colour gradients. 2. Move focus across the tiles: the focused tile turns white with dark text. 3. Each tile opens its page; the page numbers are unchanged. 4. The Back button works as before.
- Status: not device tested. Visual change; the per-area colour gradients were removed in the same change (`catColors`).

### B-109 Changes found in protected player files and in Add playlist (recorded after the fact, 8 Dec 2026)

- Found in the working tree without a register entry. The three player changes were reverted on 8 Dec 2026 (maintainer decision). Add playlist (TV) change kept, plan approval still open for it.
- PlayerGuide (guide header): the search, now, settings and zoom pills use the compact size (`compact = true`). Found without a register entry; kept by the maintainer's decision. Approved by the maintainer on 8 Dec 2026.
- Marker: `SmallPill(zoomNames[GuidePrefs.zoom], Modifier.focusRequester(first), compact = true)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Add playlist (TV) (C22): QR code left, steps and address right. Marker: `// Layout: the QR code sits on top, the steps and the address run underneath` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Add playlist (TV) step 1: QR left, steps right, nothing cut off.
- Status: not device tested. Code only.

### B-120 Settings: one type scale, one page title size, no second frame, 48 dp touch targets (impeccable audit, typeset, layout, polish, harden)

- Expected: all hints in Settings are 15 sp (were 14 sp). Section headings are 26 sp (were 22 sp). The page title is 38 sp on the overview and on every page (pages were 36 sp), and it stays on one line with an ellipsis if the title is too long. The settings content sits directly on the page, without the extra frame around it. The last row of the overview (Reset all and Donate) is set apart from the settings above it. Colour swatches and choice chips are at least 48 dp high.
- Marker: `// Typeset: hint text is 15 sp` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings overview and any page: the title is the same size on both. 2. Any hint text: 15 sp, nothing cut off. 3. A section heading is larger than before but fits. 4. Focus moves across the rows and chips as before; the swatches and chips are easy to hit on a phone. 5. Settings > Storage or Diagnostics: the long German titles stay on one line.
- Status: not device tested. Code only; no build here.

### B-121 Colour choice: the "Aa" sample in each swatch is 15 sp (UI loop, impeccable typeset on the settings pages)

- Expected: the small "Aa" pill under each custom colour swatch (Settings > Design) shows its word at 15 sp (was 10 sp) and is 22 dp high. The colour and the choice are unchanged.
- Marker: `// Typeset: the sample word is 15 sp` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings > Design > custom colours: the "Aa" in each pill is readable from the sofa. 2. The pills do not overlap the next swatch row. 3. Choosing a colour still applies it.
- Status: not device tested. Code only; no build here.

### B-122 Add playlist: phone cards show the QR code on top and the text underneath (both cards); settings type roles 16/18 sp (UI loop, layout and typeset)

- Expected: in the phone card of Add playlist (the card with the four steps and the first TV card), the QR code is on top and the steps, the address and the code are underneath at full width. Pressing OK on the QR code still opens the large QR dialog. In the settings, row labels and row values are 18 sp (were 17 sp), and the tab labels of the view settings are 16 sp (were 17 sp).
- Marker: `// Layout: the QR code sits on top, the steps and the address run underneath` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Add playlist, second step with the four steps: the QR code is on top, the steps below it, all lines readable without scrolling sideways. 2. The first TV card: same order (QR, then text). 3. OK on the QR code opens the large QR code. 4. Settings: row labels and values are 18 sp, the view tabs 16 sp; nothing is cut off.
- Status: not device tested. Code only; no build here.

### B-123 Movies, series, categories, sports, Live TV search: error text, chip labels and touch heights (UI loop, audit and typeset pass)

- Expected: the error text of a category or browse screen is 15 sp (was 11 sp). The search chip labels are 15 sp (were 14 sp). The search rows and the category filter pills are at least 48 dp high (were 30, 42 and 44 dp). The "LIVE" and "JETZT" badges on the home screen are 12 sp (were 10 and 11 sp); they sit on a picture and are the only exception to the 15 sp rule for small text, because they are badges and not running text.
- Marker: `// Typeset: error text 15 sp` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `// Typeset: chip label 15 sp` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Search: type a word, the chips show 15 sp text and are easy to hit. 2. A category with an error (e.g. no connection): the error text is readable. 3. Home screen: "LIVE" and "JETZT" on the channel cards fit their badges. 4. Browse filter pills: no overlap with the next row.
- Status: not device tested. Code only; no build here.

### B-124 Sports: long team names and opponent names are cut with an ellipsis, not wrapped (UI loop, layout and polish)

- Expected: in the sports match rows, the team names in the 110 dp columns of the match comparison, the team name with the formation in the lineup, and the opponent in the league list stay on one line and end with "…" when they are too long. Nothing else changes.
- Marker: `// Layout: a long team name is cut with an ellipsis` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Sports hub: a match with a long team name shows the name on one line, cut with "…". 2. Open a match: the team name and formation are on one line. 3. League page: an opponent with a long name is cut, the time next to it stays visible. 4. Short names are unchanged.
- Status: not device tested. Code only; no build here.

### B-125 Settings overview in five groups with headings (UI loop, impeccable critique of the hub)

- Expected: the Settings overview has five headings with their tiles below: "Aussehen" (Ansicht, Design und Farbe, Startseite anpassen, Menü), "Wiedergabe" (Player, Ton & Untertitel, Live-TV & Guide, Boomer Mode), "Inhalte" (Genres & Kategorien, Playlists, Import & Trakt, Sports Hub), "Konto" (Profile, API-Schlüssel, Jugendschutz), "System" (Allgemein, Sprache & Region, Speicher, Diagnose). "Über IPVIO Stream", "Alles zurücksetzen" and "Spende" stay at the bottom, set apart (see B-126). Every tile still opens the same page. The focus starts on the top left tile ("Ansicht").
- Marker: `internal object SettingsGroups` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Open Settings: five headings, all 22 tiles present, footer with Reset all and Donate at the bottom. 2. Focus starts on "Ansicht" (top left). 3. Move down and across each group: focus moves to the next tile, the group headings are not focusable. 4. Open one tile from each group: the right page opens, Back returns to the overview at the same tile. 5. The headings are translated in the app language (they reuse existing translations).
- Status: not device tested. Code only; no build here.

### B-126 Settings overview: balanced rows, a search field, and the reset tile in danger style (impeccable critique, F1, F2, F4)

- Expected: the groups are balanced: "Aussehen", "Wiedergabe", "Inhalte" and "System" have four tiles each, "Konto" three. "Boomer Mode" is under "Wiedergabe". "Über IPVIO Stream" moved to the footer with "Alles zurücksetzen" and "Spende". A search field "Suche" above the groups filters the tiles by title and subtitle and shows the matches in one list without headings; "Keine Treffer" shows when nothing matches. "Alles zurücksetzen" has a red outline at rest, as the confirm buttons do. Every tile still opens its page.
- Marker: `// Search in the overview (polish of the hub critique, F1)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings overview: four tiles per row in the first groups, the footer with About, Reset all (red outline) and Donate. 2. Type "Trakt" in the search: only Import & Trakt appears. 3. Type something that matches nothing: "Keine Treffer" appears. 4. Clear the search: the groups come back. 5. Reset all still asks for confirmation. 6. Boomer Mode opens from the Wiedergabe group.
- Status: not device tested. Code only; no build here.

### B-127 Categories screen (movies and series): page title 38 sp, the source switch is called "Quelle" (impeccable critique and polish)

- Expected: the page title of the categories screen (and the folder name after the dot) is 38 sp, the same size as the Settings titles. The first pill of the toolbar is called "Quelle" (was "Filter"); it switches between the provider categories and the automatic genres. Its options, the sort, the view and the columns work as before.
- Marker: `// Polish: the switch picks the source of the categories, so it is called "Quelle"` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Movies > Categories: the title is 38 sp and fits on one line. 2. Open a folder: the folder name after the dot is the same size. 3. The first pill reads "Quelle"; switching between "Anbieter-Kategorien" and "Auto-Genres" changes the list. 4. The sort, view and column pills still open and apply.
- Status: not device tested. Code only; no build here.

### B-128 Page titles of the browse, sports and search screens are 38 sp; a long browse title is cut with an ellipsis (UI loop, typeset pass over the movies, series, sports and Live TV screens)

- Expected: the page title of a category (browse), the sports hub ("Sport"), a sports league page and the search ("Suche") is 38 sp, the same size as the Settings titles and the categories screen (were 26, 34, 34 and 36 sp). A long category name in the browse screen ends with "…" on one line.
- Marker: `// Typeset: page title 38 sp, as on the categories screen and in Settings` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Open a category: the title is 38 sp on one line; a long name ends with "…". 2. Sports hub: the "Sport" title is the same size as the settings title. 3. Open a league: the league name fits on one line. 4. Search: the "Suche" title is 38 sp and does not overlap the field.
- Status: not device tested. Code only; no build here.

### B-129 Home and browse: one row heading size (26 sp), 48 dp hero buttons outside the home screen, the browse title yields to its counter (impeccable critique, home and browse screens)

- Expected: the row headings on the home screen ("Weiterschauen" and the other rows) are 26 sp, the same as section headings (were 23 and 25 sp). The hero buttons on the detail and other screens are 48 dp high (were 46 dp). In the browse screen header, a long category title is cut before the counter, the hint and the pills are pushed out.
- Marker: `// Typeset: row heading 26 sp, the same as section headings` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `// Polish: 48 dp minimum touch height on the other screens` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `// Layout: the title takes the space it needs and is cut` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Home: "Weiterschauen" and the other row headings are the same size. 2. Detail page: the buttons are easy to hit, no overlap. 3. Browse with a long category name: the name is cut with "…", the "N Titel" counter and the "Zurück = Filter" hint stay visible.
- Status: not device tested. Code only; no build here.

### B-130 Settings pages: one heading size, the reset buttons in danger style, profile actions on their own line, error messages in the warning colour, German hints (impeccable critique of the settings pages)

- Expected: the section headings "Untertitel-Stil" (Audio) and "TV-Programm (EPG)" (Live TV) are 26 sp like the other section headings. "Alle Einstellungen zurücksetzen" (Reset) has the red outline at rest. In Profiles, each profile shows its name on one line and its actions on a line underneath, which scrolls sideways when they do not fit. A failed key check on the API page is shown in the warning colour; a valid key stays in the accent colour. The three hints of the filter page, the reset hint and the language hint of the playlist page, and one sentence of the Trakt sign-in are German (they were English).
- Marker: `// Typeset: section heading like the others (26 sp, SectionTitle)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `// Layout: the name on its own line, the actions underneath` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `// Polish: the hints of this page were English in a German screen` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings > Audio: "Untertitel-Stil" is a section heading. 2. Settings > Live TV: "TV-Programm (EPG)" is a section heading. 3. Settings > Reset: the reset button has a red outline; OK opens the confirmation. 4. Settings > Profiles: each profile shows the name, the buttons underneath; on a narrow screen they scroll sideways. 5. Settings > API keys: enter a wrong key and check it: the message is red, a valid key shows the accent colour. 6. Settings > Filter: all three hints are German.
- Status: not device tested. Code only; no build here. The small pills (`SmallPill`) are now 48 dp high with 15 sp text by default (see B-131); the player guide and multi view keep the old look.

### B-131 Small pills: 48 dp touch height and 15 sp text by default; the player keeps the old look (decision of the maintainer, delegated)

- Expected: every small pill ("SmallPill", for example "Prüfen", "Umbenennen", "Neu laden", "Wechseln", "Hoch", "Runter") is at least 48 dp high with 15 sp text. The player guide (search, now, settings, zoom, row height, past shows) and the multi view (layout, close) keep the old 14 sp look (`compact = true`), so the protected player looks as before.
- Marker: `// Decision (B-131): the default is a touch target of 48 dp` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Marker: `compact = true) { onClose() }` in `app/src/main/java/com/ipvio/stream/MultiView.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings: the small pills (Umbenennen, Wechseln, Neu laden, Hoch, Runter) are taller and their text is 15 sp; the rows still fit. 2. Live TV guide in the player: the pills look as before (small). 3. Multi view: the layout and close pills look as before. 4. Profiles: the actions still scroll sideways on a narrow screen.
- Status: not device tested. Code only; no build here. The protected files only get the `compact = true` argument; no look change there.

### B-132 Pills limited to actions: chips, filters, switch and select rows, tags, small buttons and the toast are rectangles (impeccable critique of the pill shapes)

- Expected: pill shapes (fully round ends) are used only for actions and navigation: the main buttons (PillButton, the list buttons, the hero buttons), the header tabs, the header bell and profile group, the switches and the carousel dots. Everything else has a 12 dp rounded rectangle: the choice chips of the settings and the view popup, the filter pills and tiles (Quelle, Sortierung, Ansicht, Spalten, the sport and browse filters, year chips), the switch and select rows, the small buttons (SmallPill, for example Prüfen, Umbenennen, Neu laden), the mode tabs of Add playlist, the toast and the sports alert, the counter badges and the preview chips of the design page. The search field in the header is a rectangle, like the other input fields.
- Marker: `// B-132: small buttons are rectangles` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Marker: `// Pill style reduced (B-132): chips are rectangles` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Settings: the choice chips and the switch and select rows are rounded rectangles; the main buttons are still pills. 2. Movies > filter: the filter pills (Quelle, Sortierung, Ansicht) are rectangles. 3. Sports hub: the filter and table tags are rectangles and readable. 4. Live TV: the channel chips are rectangles. 5. The toast and the sports alert are rectangles. 6. The focus still turns the element white.
- Status: not device tested. Code only; no build here. The player is not changed by this entry.

### B-133 Sports hub: the top-level tabs are underlined square tabs, not pills; the league and filter chips below stay chips (UI loop, two levels)

- Expected: the top row of the sports hub (Live, Spiele, Spielplan, Ligen, Teams, and so on) uses square-cornered tabs (6 dp) with an accent underline on the chosen one, not pills. The league and filter chips below stay rounded rectangles (B-132), so the two levels look different. Focus still turns the tab white.
- Marker: `// B-133: the top-level tabs are TopTab` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `Top-level navigation tab (B-133)` in `app/src/main/java/com/ipvio/stream/TopTab.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Sports hub: the top tabs are square with a thin accent line under the chosen tab. 2. Open a team: the top tabs and the league row below look clearly different. 3. Move focus across the tabs: the focused tab is white with dark text. 4. The chosen tab opens its page as before.
- Status: not device tested. Code only; no build here.

### B-134 Detail screen (movies and series): one primary action, the other actions are square buttons; names and jumps are chips; cast tabs are tabs (impeccable critique of the detail screen)

- Expected: on the detail page, the primary action ("Abspielen", "Erneut abspielen", "Trailer stoppen") is a pill in the accent colour with dark text. The other actions ("Von vorn", "Meine Liste", "Favorit", "Trailer", "Extern", "Gesehen", "Staffel gesehen", "Als gesehen markieren", "Aus Zuletzt geschaut entfernen") are 12 dp square buttons with a fine outline and white text. Actor names, "Mehr lesen" and "Zu Folge springen" are square chips; "Springen" (the primary jump action) stays a pill. The cast tabs (Alle, Darsteller, Crew) are top-level tabs, and the film/series filter is a chip. The same hero buttons also appear on the home screen.
- Marker: `// Button hierarchy (B-134)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `// B-134: the cast tabs are top-level tabs` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Open a movie: "Abspielen" is the one accent pill; the other buttons are square outlined buttons. 2. Focus moves across the buttons; the focused one is white. 3. A series: "Gesehen" and "Staffel gesehen" are square; the episode list still works. 4. Cast: the tabs look like tabs, the film/series filter like chips. 5. The home screen hero: "Jetzt ansehen" is the accent pill, the other hero buttons are square.
- Status: not device tested. Code only; no build here.

### B-135 Series detail: season tabs with progress, one "Gesehen" choice, playback options behind one button, episode numbers with the season, short information line

- Expected: the season list shows square tabs with "Staffel N", the seen and total episodes ("3 / 12") and a thin progress line. The shown season has the accent colour. The "Gesehen" button always opens the choice (this season or the whole series), also when the series has one season. The source, quality and language rows are hidden behind the button "Wiedergabe-Optionen" (and "Optionen ausblenden" when open). An episode row shows "S2 · E4  Title". Above the episode list the line shows the number of episodes of the season ("12 Folgen in dieser Staffel") instead of the navigation help. The "Zu Folge springen" field is unchanged.
- Marker: `// Serien-Detail (B-135): playback options` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `private fun SeasonEntry(season: Int, selected: Boolean, count: Int, seen: Int` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Open a series: the season tabs show "Staffel N", "x / y" and a line; the shown season is in the accent colour. 2. Focus moves between seasons; Right opens the season. 3. "Gesehen" opens the choice even for one season; "Staffel" and "Serie" toggle as before. 4. "Wiedergabe-Optionen" shows and hides the source, quality and language rows; a film with several sources has the same button. 5. Episode rows read "S2 · E4  Title". 6. The line above the episodes shows the episode count. 7. The jump field still works.
- Status: not device tested. Code only; no build here.


### B-136 Home: own row "Zuletzt geschaut · Live TV" with larger channel cards; "Zuletzt geschaut" shows movies and series only

- Expected: "Zuletzt geschaut" lists only movies and series. The new row "Zuletzt geschaut · Live TV" (block "histlive" in the home layout, visible by default; can be moved or hidden in Settings > Startseite anpassen) lists the recently watched live channels with a channel card about 15 % wider and 128 dp high. "Show all" opens Live TV. Other channel rows keep their size.
- Marker: `fun LiveRecentRow(title: String, list: List<Item>, onOpen: (Item) -> Unit, onAll: () -> Unit)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `"histlive" -> { if (histLiveRow.isNotEmpty())` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `LayoutBlock("histlive", "Zuletzt geschaut · Live TV"` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Watch one live channel and one movie. Home: "Zuletzt geschaut" shows only the movie; "Zuletzt geschaut · Live TV" shows the channel with a larger card. 2. "Show all" on the live row opens Live TV. 3. Settings > Startseite anpassen: the new block can be hidden and moved. 4. "Meine Sender" and "Live TV gerade" keep their size.
- Status: not device tested. Code only; no build here. Note: the title is German text; translations are open (queue D3).

### B-137 Detail screen (series): season download with the episode picker; quiet description; readable "Down" hint (polish P1, P3, P4)

- Expected: on a series detail page the "Download season" button sits in the row with "Pick episodes" and "Watched" (not in the row with My list, Favorite, Trailer, External). Without a description and with a TMDB key, no "not found" line is shown; without a TMDB key the tip stays. The "Down for details and playback" hint on the big picture is 15 sp in the normal text colour.
- Marker: `// T-052a / T-055 (polish P1): season download sits with the episode picker` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `// polish P3: without a description and with a TMDB key, nothing is shown` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `// polish P4: readable hint` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Open a series: the row with Pick episodes, Download season and Watched is one row. 2. A series without a description (with a TMDB key): no "not found" line. 3. Big picture: the hint "Down for details and playback" is readable.
- Status: not device tested. Code only. Translation of the German texts still open (queue D3).

### B-138 Detail screen (movie): the file download sits with the watched buttons (polish P1 for films; P3 and P4 as in B-137)

- Expected: on a movie detail page the "Download" button for the file is in the row with "Mark as watched" and "Remove from recently watched", not in the row with My list, Favorite, Trailer, External. The other polish (quiet description, readable hint) is as in B-137.
- Marker: `// T-052a: download of a movie file (step 1); polish P1 (film): with the watched buttons` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Open a movie: the download button is in the row with the watched button. 2. The download still starts as before.
- Status: not device tested. Code only.

### B-139 Detail page inside the category list: no own scroll on focus (jitter fix)

- Expected: a series or movie opened from a category list (embedded detail) no longer jitters when focus moves through the page. The detail page does not scroll itself to the top when the header gets focus, and does not scroll itself to the episodes area when the episodes area gets focus; the list above does the scrolling. The normal series and movie screens are unchanged.
- Marker: `if (heroFocused && !embedded) repeat(4)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (it.hasFocus && !embedded) scope.launch { listState.animateScrollToItem(EP_PANE) }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Categories > Series > open a series with several seasons. Move Up and Down through the header, season list and episodes: no jitter. 2. Series tab > open the same series: unchanged.
- Status: not device tested. Code only; the jitter was seen on the emulator only as movement between frames, not confirmed on a device.

### B-140 Settings search also finds single settings and shows the page they are on

- Expected: in Settings, the search field matches the tile names and, in addition, single settings by name and search words (for example "Untertitel", "Trailer", "Zeitzone", "PIN"). Each hit is a row "setting · page"; a click opens that page. "Keine Treffer" only when nothing matches.
- Marker: `val itemHits = SETTING_HITS.filter` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `private val SETTING_HITS = listOf(` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV): 1. Settings: type "untertitel". The row "Untertitel-Stil · Ton & Untertitel" appears; OK opens that page. 2. Type "pin": "PIN · Jugendschutz". 3. Type "xyz": "Keine Treffer".
- Status: not device tested. Code only. The index is maintained by hand; new settings must be added to SETTING_HITS.

### B-141 TV banner and launcher icon: centred loading-screen mark and wordmark

- Expected: the TV banner shows the mark and the "IPVIO" wordmark (the same images as the loading screen) as one group, centred, about 80 % of the width. The launcher foreground shows the mark alone, centred. The old images are in the working tree backup only; the loading screen images are unchanged.
- Asset (binary, not checked by behaviour-check): app/src/main/res/drawable/banner.png (640 x 360, centred group)
- Asset (binary, not checked by behaviour-check): app/src/main/res/drawable/ic_logo_fg.png (432 x 432, centred mark)
- Test steps (**not device tested**, Fire TV): 1. Launcher: the IPVIO tile shows the mark on black, centred. 2. Launcher banner row: mark and wordmark centred in the tile. 3. Loading screen: unchanged.
- Status: not device tested. Legacy launcher images (mipmap webp, pre-Android 8) are not regenerated.

### B-142 Texts without a new dictionary entry: existing keys are translated (queue D3)

- Expected: the home row title "Zuletzt geschaut · Live TV" is built from the translated keys "Zuletzt geschaut" and "Live TV". The episode count on the detail page reads "<n> Episoden" (translated word "Episoden") instead of "<n> Folgen in dieser Staffel"; the loading hint uses the key "lade Infos …".
- Marker: `Lang.tr("Zuletzt geschaut") + " · " + Lang.tr("Live TV")` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `"${eps.size} " + Lang.tr("Episoden")` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**): 1. Switch the app language to English: the row title reads "Recently watched · Live TV", the detail page reads "12 Episodes". 2. German: unchanged.
- Status: not device tested. No new dictionary keys were added; the block name in the home layout settings still uses the German text.

### B-143 Translations for the texts added in the UI loop (DictUi.kt, all 15 languages)

- Expected: the 23 texts that were missing in the dictionaries (settings search labels, the home layout block description, the sidebar and player labels) are shown in the chosen app language. The settings search row shows "label · page", each part translated on its own. Texts that are identical in all languages (for example "OMDb (IMDb, Rotten Tomatoes)") need no column.
- Marker: `fun loadUiTexts()` in `app/src/main/java/com/ipvio/stream/DictUi.kt`
- Marker: `loadUiTexts()` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Test steps (**not device tested**): 1. Settings: switch the app language to English; search "trailer": the labels read in English, the page name too. 2. Switch to Turkish or Arabic: the same search shows the translated labels. 3. German: unchanged.
- Status: not device tested. The translations were written by the assistant and need a native speaker's review (queue D3). Remaining German in the app is outside this change.
