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
- Expected (wrap on special rows, issue #242): the wrap also works when the first row is the playlist chooser (several playlists) and when the last row is the hidden-categories row. Fixed in `LiveTab.kt` (`edgeMod`); not device tested yet.
- Marker: `val edgeMod = (if (i == 0) Modifier.focusRequester(firstCat) else Modifier)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps: Live TV, category "Sport", Down, Left. Expect "Sport". Wrap: on the first category press Up, expect the last one; on the last press Down, expect the first. Not device tested. With several playlists: on the playlist chooser row press Up, expect the last row; with hidden categories: on the "Hidden" row (English label) press Down, expect the first row. Wrap in the channel list still works.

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
- Marker: `for (blockId in BillboardLogic.homeOrder(HomeLayout.order, General.homeClassic, General.homeTiles)) {` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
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
- Marker: `val bgC by animateColorAsState(if (f) DS.FocusFill else if (checked) lerp(Surf, AccentMark, 0.18f) else Surf, focusTween(), label = "langBg")` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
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

- Expected: Settings > Language & region > App language lists "עברית" before "Українська" (Ukrainian is the last entry). Choosing it shows the menus in Hebrew with the layout mirrored (sidebar on the right), like Arabic. Devices set to Hebrew (also reported as the legacy code "iw") get Hebrew with "Automatic (device)". The other languages keep their stored choice.
- Marker: `"he", "uk")` in `app/src/main/java/com/ipvio/stream/I18nCore.kt`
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
- Marker: `internal fun EyeToggle(` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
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

- Expected: the groups are balanced: "Aussehen", "Wiedergabe", "Inhalte" and "System" have four tiles each, "Konto" three. "Boomer Mode" is under "Wiedergabe". "Über IPVIO Stream" moved to the footer with "Alles zurücksetzen" and "Spende". A search field "Suche" above the groups filters the tiles by title and subtitle and shows the matches in one list without headings; "Keine Treffer" shows when nothing matches. (T-163: the header search pill at the top left is hidden on the Settings tab; this search stays.) "Alles zurücksetzen" has a red outline at rest, as the confirm buttons do. Every tile still opens its page.
- Marker: `// Search in the overview: filters the tiles by title and subtitle and finds single settings (B-140)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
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
- Marker: `FocusScrollMode.off = true` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt` (T-161: also for the embedded detail, so the list above is not re-centred on every focus step; the normal series and movie screens were already like this)
- Test steps (**not device tested**, Fire TV): 1. Categories > Series > open a series with several seasons. Move Up and Down through the header, season list and episodes: no jitter and no jump of the list above. 2. Categories > Movies > open a film: no jump. 3. Series tab > open the same series: unchanged. 4. Leave the detail with Back: the category list scrolls normally again, rows are centred as before.
- Status: not device tested. Code only (T-161, issue #241). The first fix (the detail page's own scrolls) did not stop the jitter after 1.5.6; the centring rule of the list was the remaining cause (read in the code, unverified on a device).

### B-140 Settings search also finds single settings and shows the page they are on

- Expected: in Settings, the search field matches the tile names and, in addition, single settings by name and search words (for example "Untertitel", "Trailer", "Zeitzone", "PIN"). Each hit is a row "setting · page"; a click opens that page. "Keine Treffer" only when nothing matches.
- Marker: `val itemHits = SETTING_HITS.filter` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `private val SETTING_HITS = listOf(` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, Fire TV): 1. Settings: type "untertitel". The row "Untertitel-Stil · Ton & Untertitel" appears; OK opens that page. 2. Type "pin": "PIN · Jugendschutz". 3. Type "xyz": "Keine Treffer".
- Status: not device tested. Code only. The index is maintained by hand; new settings must be added to SETTING_HITS.

### B-205 Categories: search button in the pill row (issue #225)

- Expected: the Categories screen has a round search button with the search icon as the first item of its pill row. OK on it opens the same search as the header search of the other screens (tab 4). Left/Right and Up/Down reach it like the other pills. The icon has no text, so it is not translated.
- Marker: `SearchIconPill { onGoTab(MenuLogic.SEARCH) }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Movies > Categories: the search button is the first item of the pill row. 2. Move to it with Left from the first pill and press OK: the search screen opens. 3. Back returns to the categories. 4. Same on Series and on Live TV categories (if shown there).
- Status: not device tested. Compile and run not done here; no JVM test, because the change is only a button that calls an existing navigation function.

### B-204 TV guide: provider categories in the Live TV order (issue #216, T-165)

- Expected: in the TV guide the provider categories (the groups on the left) appear in the order set for Live TV (the category order, "Own order" or A–Z). Before, they were in playlist order. The other guide categories (current list, all channels, favourites, own lists) are unchanged. Hidden Live TV categories are still shown in the guide as before.
- Marker: `for ((g, l) in GuideGroupLogic.groups(all, order)) out.add(GuideCat(g, l, null))` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `fun groups(all: List<Item>, order: (List<String>) -> List<String>)` in `app/src/main/java/com/ipvio/stream/GuideGroupLogic.kt`
- Test steps (**not device tested**, Fire TV): 1. Live TV: move a category (for example to the top) in the category order. 2. Open the TV guide (OK on the guide or the sidebar tile): the same category is at the same place among the provider groups. 3. Set the order back to A–Z in Live TV: the guide follows.
- Status: not device tested. JVM test `GuideGroupLogicTest` written, not compiled or run here.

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

### B-201 Clock and end time on the picture: own switch, corner and style each (T-208)

- Expected: with the controls hidden, the clock (own settings) and the end time (own settings: switch, corner, opacity, size, background; default bottom right) show on the picture, each only when its switch is on. In the same corner they stack in one column, clock first. The control-bar line "Endet um" is unchanged.
- Marker: `fun BoxScope.POverlays(` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `fun stacked(` in `app/src/main/java/com/ipvio/stream/ClockLayoutLogic.kt`
- Marker: `14 -> openPanel(Panel.ENDOV, Panel.MENU)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `"endov_on"` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Test steps: see `docs/tasks/T-208-end-time-on-picture.md`, device test steps 1–10.
- Status: implemented, not compiled, **not device tested**.

### B-144 Score alerts can be muted per game and per team (T-151, issue #130)

- Expected: on the Sports Hub game page, the alert pill for this game (text: alerts on or off for this game) switches the alerts of that game on or off. For each favourite team in the game, the pill for that team (text: alerts on or off for the team) switches that team's alerts on or off. A muted game or team gets no "Dein Team spielt gleich", "Dein Team spielt jetzt" or "Punkte!" alert. The mini score window and the score overlay are not affected. Settings > Sports Hub lists muted teams and games in its section "muted" (see the code marker); switching an entry on turns its alerts back on. The global alerts switch still turns all alerts off. Existing settings are kept.
- Marker: `fun isMuted(g: SportData.Game) = SportAlertMuteLogic.isMuted(` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `if (!enabled || isMuted(g)) continue` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `"Stummgeschaltet"` in `app/src/main/java/com/ipvio/stream/SportSettings.kt`
- Marker: `loadT151Texts()` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Test steps (**not device tested**): 1. With a favourite team playing, open its game in the Sports Hub: press "Hinweise zu diesem Spiel: Aus"; the goal and start alerts for that game do not appear. 2. Press it again: the alerts come back. 3. Mute a favourite team from its game page: its games give no alerts; another favourite's game still does. 4. Settings > Sports Hub, alerts section: the muted game and team are listed under "Stummgeschaltet"; switch one on: it disappears from the list and its alerts return. 5. Restart the app: the muted items are still muted. 6. Turn "Hinweise bei Spielen deiner Teams" off and on: the muted items stay muted.
- Status: not device tested. Logic covered by `SportAlertMuteLogicTest` (not run here, no Kotlin compiler in this environment). The new texts are translated into all 15 app languages in `DictT151.kt` (T-151); the translations still need a native speaker's review (queue D3).

### B-155 Own TV guide: guide logos, fallback order and manual channel choice (T-153)

- Expected: a live channel without a logo shows the logo of its TV guide channel (`<icon>`); with "Prefer logos from the TV guide" on, the guide logo replaces the playlist logo. The own XMLTV addresses fill the gaps of the playlist's guide, or come first with "Use my own TV guide first". Hold OK on a channel > "Choose TV guide …" ties the channel to any guide channel ("Automatic" = as before, "No TV guide" = no XMLTV program). A manual choice wins over tvg-id and name matching and survives a restart and a backup.
- Marker: `EpgOverrideLogic.resolve(manual[i.id]` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `EpgPicker.open(item, variants)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `EpgPickerHost()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `ChannelLogo(Xmltv.logoFor(item)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps (**not device tested**): 1. Settings > Live TV: enter an XMLTV address with channel icons, "Save & load": channels without a logo get the guide logo. 2. Hold OK on a channel > "Choose TV guide …", pick a differently named guide channel: after the reload the channel shows that program. 3. "No TV guide", then "Automatic". 4. Restart: the choice is kept.
- Status: not device tested. Not compiled with Gradle.

### B-145 Live TV: HLS channels without IDR frames start playing (T-152)

- Expected: a live HLS channel whose segments contain no IDR frame (open GOP, typical for relayed broadcast channels) shows a picture and sound within a few seconds, like any other channel. Archive playback (catch-up) of such a channel also starts. Streams with IDR frames start as before.
- Marker: `DefaultHlsExtractorFactory(DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES, true)` in `app/src/main/java/com/ipvio/stream/NonIdrHlsMediaSourceFactory.kt`
- Marker: `NonIdrHlsMediaSourceFactory(` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps: see `docs/tasks/T-152-hls-non-idr-keyframes.md`.
- Status: device tested (NVIDIA SHIELD Android 11, Android TV 14 emulator), 4 Dec 2026.

### B-154 Archive panel: Left/Right reach every column, Up/Down picks the day (T-154, issue #231)

- Expected: in the player's Archive panel (channel with catch-up, Archive in the player menu) the D-pad moves between the three columns: Right from a channel goes to the Day column (also while the programme is still loading, the focus then moves to the selected day when the days arrive), Right from a day goes to the shows, Left goes back. Up/Down in the Day column selects another day and the show list starts at the playing show, or the newest of that day. Left in the first column closes the panel and Back closes it, as before. A channel without archive data shows its message and Left/Right still move away.
- Marker: `fun moveFocus(req: FocusRequester` in `app/src/main/java/com/ipvio/stream/PlayerArchive.kt`
- Marker: `fun programmeTarget(` in `app/src/main/java/com/ipvio/stream/ArchiveFocusLogic.kt`
- Test steps (**not device tested**, Fire TV Stick, a channel with 7 days of catch-up): 1. Open the channel, player menu, Archive: the show list has the focus. 2. Left: the Day column has the focus. 3. Up/Down: the day changes, the shows change. 4. Right: the first show (newest, or the playing one) has the focus; OK plays it. 5. Open the Archive again, Left twice to the channels, move Down through several channels quickly and press Right at once: the Day column gets the focus, also while it shows "loading". 6. Pick an old day with many shows, press Right: the focus is on a show. 7. Left in the channel column closes the panel; Back closes it.
### B-150 Phone remote page: three tabs and a new look (T-160a)

- Expected: the phone page (`/r`) has a bottom bar with three tabs: "Remote", "Search" and "Setup". It opens on Search on the first visit and keeps the chosen tab while the page stays open. Search has the search field and the buttons Movies, Series, Live TV, Sport and TV guide, as before. Setup shows the former gear page (Playlists, the three category pages, Import list, Favorite teams, Parental control, App language) plus a link "Stalker portal and more" to the import page. The gear button in the header is gone. The player strip (-30 s, -10 s, +10 s, +30 s, Stop) and the "now playing" line moved into the Remote tab. Look: dark navy, white for the chosen tab and pressed keys, green only for small signals and the one main button; light with the phone's light theme. No emoji. The routes (`/r`) and every existing api name and parameter are unchanged.
- Marker: `<nav id="nav">` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `const val DEFAULT_TAB = "s"` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `function settings(){head(L.set,null);` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Test steps (**not device tested**): 1. Scan the QR code of the phone remote: the page opens on Search. 2. Search a title and start it: it plays on the TV. 3. Open Setup: every former settings page works; the "Stalker portal and more" row opens the import page. 4. Open Remote: -10 s, +30 s and Stop act on the running player. 5. Switch the phone to the light theme: all three tabs are readable. 6. Reload the page: the last tab is shown again.
- Status: not device tested. Rendered in a desktop browser with test data (dark and light, 390 px wide); no build here.

### B-151 Phone remote: D-pad, Back, Play/Pause, channel keys, Mute and area buttons (T-160b)

- Expected: in the Remote tab the round D-pad moves the focus on the TV like the real remote; OK selects; holding an arrow repeats (first repeat after 450 ms, then every 160 ms). Back goes back one step, Play/Pause, CH+ and CH- act like the same keys of the remote, Mute switches the sound off and on, VOL+ and VOL- change the volume. The buttons Live TV, TV guide, Movies and Series open that area (TV guide = last channel with the guide, as in the menu). The keys reach only IPVIO Stream and only while it is in front; otherwise the phone shows "The app is not open on the TV.". Wrong or missing access code: nothing happens (as for every phone call). More than about 12 keys per second are dropped.
- Marker: `"key" -> key(q)` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `RemoteNav.attach(this)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `fun inject(a: Activity, code: Int, repeat: Int = 0): Boolean` in `app/src/main/java/com/ipvio/stream/RemoteNav.kt`
- Test steps (**not device tested**, Fire TV and a Google TV with Android 14 or newer): 1. Home: Right, Down, OK on the phone: the focus moves and the title opens; Back closes it. 2. Hold Down in a long list: it scrolls. 3. Settings: open a page with the D-pad and leave it with Back. 4. Live channel: CH+ and CH- switch the channel, Play/Pause pauses, Mute mutes. 5. Live TV, TV guide, Movies, Series open the area, also from the player. 6. Home key on the TV, then any key on the phone: nothing happens, the phone shows the note. 7. Repeat 1 and 3 on Android 16 if available (Back with predictive back).
- Status: not device tested. Unverified: whether every screen reacts to injected keys like to the real remote; Back on Android 16 and newer.

### B-152 Phone remote: browse movies and series with posters, rating and description (T-160d)

- Expected: in Search, Movies and Series without a search text show a "Continue watching" row with posters and progress, the categories as chips with their counts and a poster grid of the chosen category with year and rating; "Load more" adds the next titles. Search results of movies and series show the same cards. Tapping a card opens a sheet with backdrop, poster, title, year, rating, runtime, genres and description, and a main button: "Play on TV" (or "Continue watching" with the progress) for movies; "Continue watching" with season and episode plus "Episodes" for started series, "Episodes" for the others. Private and ignored categories, adult titles (with the adult filter on) and hidden languages do not appear. Works in the memory and the database mode. Live channels show their logo in the list.
- Marker: `"browse" -> {` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `fun info(c: Context, id: String): String?` in `app/src/main/java/com/ipvio/stream/RemoteBrowse.kt`
- Marker: `private const val IMG_REMOTE = "data: http: https:"` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `function browseView(){` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Test steps (**not device tested**): 1. Search > Movies with an empty field: categories and posters appear; scroll down and tap "Load more". 2. Tap a poster: the sheet shows the description (with a TMDB key or an Xtream provider); "Play on TV" starts it. 3. Series: tap one, "Episodes", start an episode. 4. Search "matrix": the results show posters. 5. Turn on the adult filter: adult categories are gone from the chips. 6. Without a TMDB key and with an M3U list: the cards show the playlist picture or the title, the sheet says "No description available.".
- Status: not device tested. Without a TMDB key and without provider info only the playlist picture and no description are shown.

### B-153 Color keys: shortcuts on press and hold, set on the TV or on the phone (T-160c)

- Expected: the red, green, yellow and blue keys have no function at first. Each key gets one binding on press and one on hold (longer than 0.6 s). Bindings: Last channel, Continue watching, Favorites, My list, History, TV guide, Live TV, Movies, Series, Start page, Sports, Mute, Phone remote, Surprise me (a random movie of the list, with the same filters), None, and with an argument: one channel (quick channel key), the movie or series categories page, or one category of Live TV, movies or series. They are set on the phone (Setup > Color keys: per colour "Press" and "Hold", then the action, "A channel …" with a channel search, "Movie categories", "Series categories" or "A category …") or in Settings > General > "Color keys" on the TV (the actions without an argument; a channel or category set on the phone stays as the first choice). Pressing an empty key on the phone shows a sheet "This key has no function yet." with "Assign now" (opens the choice for that key) and "Close"; nothing is sent to the TV. The phone's keys show the press binding ("Not set" when empty) and "Hold: …". The same binding runs from a TV remote with colour keys; an empty key there is passed on as before. Last channel zaps back in the player on a live channel (like the 0 key) and starts the last watched channel elsewhere. Press and hold never both run. Stored as one new key `colour_keys` in `ipvio_general` (one slot per line) and included in the backup.
- Marker: `val colour = RemoteNav.colourOf(event.keyCode)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `ColourKeyLogic.Action.CATEGORY -> {` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `private fun ColourKeysSection(ctx: Context)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `colourKeys = ColourKeyLogic.parse(p.getString("colour_keys", null))` in `app/src/main/java/com/ipvio/stream/General.kt`
- Marker: `"ckset" -> {` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `function unset(k,hold)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `LaunchedEffect(AppNav.liveSel)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps (**not device tested**): 1. New install or no stored choice: all four keys on the phone read "Not set". 2. Tap red on the phone: the sheet appears; "Assign now" opens "Red · Press"; pick "A channel …", search a channel and pick it: the red key shows the channel name; tap red: the channel plays on the TV. 3. Set green hold = "A category …" > Movies > a category: holding green opens that category on the TV. 4. Set yellow press = Live TV category "Sport": the Live TV tab opens with that category selected. 5. Set blue press = "Series categories": the series categories page opens. 6. Settings > General > Color keys on the TV shows the same bindings; pick Favorites for red hold; restart: still there. 7. Remote with colour keys (Android TV / Google TV): same results as on the phone; an empty key does nothing special. 8. Backup, change a key, restore: the stored bindings come back.
- Status: not device tested. Unverified: which remotes send the colour key codes (most Fire TV remotes have no colour keys); the focus after a Live TV category is opened by a key.
### B-147 Player: the decoder is released after 8 seconds in the background (T-157, #209)

- Expected: pressing Home while the full player is open pauses it as before. If the app stays in the background for 8 seconds, the player is stopped (decoder and buffers released; playlist and position stay). Coming back within 8 seconds changes nothing. Coming back later: a movie or episode continues from the same position after a short buffering (it plays again only if it was playing); a live channel reconnects at the live edge; archive playback prepares again. Settings > Diagnostics notes both steps. The home, browse and settings screens are not touched.
- Marker: `BackgroundReleaseLogic.shouldRelease(` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `BackgroundReleaseLogic.onResume(` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**, ideally a 2 GB TV): 1. Play a movie, press Home, return after 2 s: it continues at once. 2. Play a movie, press Home, wait 30 s, return: it continues at the same position after a short buffering; paused stays paused. 3. Same with a live channel: picture returns at the live edge. 4. Same with an archive (catch-up) programme. 5. Leave for several minutes several times in a row: the app always draws again. 6. Diagnostics shows "Player: decoder released ..." and "Player: back from the background ...".
- Status: not device tested. Code only; no build here.
### B-146 Series: a finished episode is replaced by the next one in "Continue watching" (T-153, issue #250)

- Expected: in "Continue watching" a series whose episode was watched to the end shows the next episode ("Up next" with its episode number) with no progress bar, also when the series was opened from a search result, a Top list or a category in the database mode. Opening the series and the episode list is unchanged. Finishing the last episode in the list removes the entry, as before.
- Marker: `SeriesLookupLogic.needsDatabaseLookup(` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `fun needsDatabaseLookup(` in `app/src/main/java/com/ipvio/stream/SeriesLookupLogic.kt`
- Test steps (**not device tested**, Fire TV, playlist in the database mode; settings > Diagnostics shows "Database mode"): 1. Find a series with at least 3 episodes through the search (not through Continue watching). Play episode 1 for about a minute, press Back: Home and the Series page show the series in Continue watching with the progress bar. 2. Play episode 1 to the end (or seek to the last minute and let it end), with "Next episode automatically" off, then press Back: the series is still in Continue watching and reads "Up next" with episode 2. 3. Same with auto-next on: episode 2 starts, press Back within 20 seconds: the series stays, "Up next" shows episode 2. 4. Restart the app: the entry is still there. 5. Finish the last episode of a short series: the entry is removed. 6. A playlist in the memory mode behaves as in step 2.
- Status: not device tested.

### B-184 Series: marking the resume episode as watched by hand offers the next one (T-183, issue #250)

- Expected: when the episode that "Continue watching" points to is marked as watched by hand (episode menu, "Watched" for a season or for the whole series), the entry moves on to the next episode that is not watched yet ("Up next", no progress bar). If nothing unwatched follows, the entry is removed. Marking other episodes leaves the entry alone. A movie marked as watched is still removed.
- Marker: `advanceResume(ctx, item, rk!!)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `fun nextUnseen(` in `app/src/main/java/com/ipvio/stream/ManualWatchedLogic.kt`
- Marker: `fun advance(c: Context, itemId: String, next: Entry?)` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Test steps (**not device tested**): 1. Play episode 2 of a series for a minute, press Back: it is in Continue watching. 2. Open the series, mark episode 2 watched (long OK or menu key on the row): Home shows "Up next" with episode 3. 3. Mark the whole season watched: the entry points to the first episode of the next season. 4. Mark the whole series watched: the entry is gone. 5. Mark an episode other than the resume one: the entry does not change. 6. Do the same with a second series.
- Status: not device tested.

### B-149 TV shows: sort "Last modified" puts series with new episodes first (T-159)

- Expected: TV shows > Sort offers "Last modified" as the last choice; Movies do not offer it. With it, series whose provider `last_modified` date is newest come first; series without a date follow in the "recently added" order. Works for Xtream API playlists and for get.php lists (matched by name to the provider's series list), and in database mode. The other sort choices keep their positions and their stored values.
- Marker: `internal const val SORT_LAST_MODIFIED = SeriesModLogic.SORT_INDEX` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `SORT_LAST_MODIFIED -> BrowseDb.Pass(all, { SeriesMod.of(it).toDouble() }, true)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `SORTS.indices.filter { it != SORT_LAST_MODIFIED || browseKind == Kind.SERIES }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `BrowseDbLogic.passBase(sort).takeIf { dbMode }` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Marker: `SeriesMod.save(c, key(u), acct.base, api.seriesMod)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `SeriesMod.fetchByName(c, key(u), XtreamApi(client, uaFor(c, u)), acct)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `const val SORT_INDEX = 9` in `app/src/main/java/com/ipvio/stream/SeriesModLogic.kt`
- Test steps: 1. Xtream API playlist: TV shows > Sort > "Last modified". Series with recently added episodes are at the top. 2. Movies > Sort: "Last modified" is not offered. 3. Switch back to another sort, leave and come back: the stored sort is the one picked (no shift). 4. Home and Search sorts unchanged. 5. A get.php (M3U from an Xtream panel) playlist: after the list has loaded, the same sort shows dated series first. 6. Switch the app language to English and to one other language: the label is translated. 7. If database mode is on: repeat step 1.
- Status: step 5 (get.php list from an Xtream panel) device tested by the contributor on Android TV (1.5.5 build). The other steps are not device tested, and nothing is device tested on 1.5.6.

### B-148 TV guide: steady time window, long shows keep their title, Left/Right between channel and running show (T-151)

- Expected: in the player's TV guide, moving Up/Down through the channels keeps the time window at the start of the current half hour; the grid and the "now" line do not jump with each channel's show times. A show that started before the window (e.g. a film 17:30–20:30 seen at 18:30) keeps its full width and shows its title and time at the window's left edge. Selecting a running show keeps the window at the current time; other shows are centred as before. Right on a channel name focuses the running show (or the next one). Left on a show that touches the window's left edge goes back to the channel name in one press; shows further right still go to their left neighbour. When a channel has no guide data, the info panel shows the channel name and "No guide data available" (or "loading …") instead of the general key hints. Back keeps its original behaviour.
- Marker: `GuideWindowLogic.nowAnchor(nowSec, minStart, base + maxSpan - viewMin * 60L)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `GuideWindowLogic.startForShow(e.start, e.end, nowSec, viewMin, minStart` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `wrapContentWidth(Alignment.Start, unbounded = true)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `val target = Epg.current(entries) ?: entries.firstOrNull { it.end > nowSec }` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `GuideWindowLogic.leftGoesToChannel(e.start, winStart())` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `private fun GuideDetailPanel(sel: EpgEntry?, ch: Item?, nowSec: Long, modifier: Modifier)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `fun leftGoesToChannel(showStart: Long, winStart: Long)` in `app/src/main/java/com/ipvio/stream/GuideWindowLogic.kt`
- Test steps: 1. Play a live channel, open the TV guide. Move Down and Up through ten channels: the time window and the now line stay put. 2. Find a show that started before the window (a film or a match): its block reaches the left edge and its title is readable. 3. Move onto that running show: the window stays at the current time. 4. On a channel name press Right: the running show gets the focus. 5. On the first show in the window press Left: the channel name gets the focus. On a later show Left goes to the show before it. 6. Pick a channel without guide data: the panel shows its name and "No guide data available". 7. Back closes the guide as before (channel, then category, then close). 8. Catch-up: past shows are still reachable with the seek keys (one day back).
- Status: device tested by the contributor on two Android TV devices (1.5.5 and 1.5.6 builds), Dec 2026. Not tested on Fire TV, a phone or a tablet.

### B-159 Settings overview: all groups on one screen as a grid (T-161)

- Expected: the Settings overview shows the five groups as five columns (heading, up to 4 tiles) and below it About and Reset all on the left and Donate alone at the bottom right, without scrolling. Left/Right moves between groups, Up/Down inside a group; the first tile is top left.
- Marker: `SettingsCard(CATS[idx], idx, Modifier.fillMaxWidth().focusRequester(cardFocus[idx]), compact = true)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: Settings: everything visible at once, no scrolling; move across all tiles; open a page and press Back: the same tile has the focus.
- Status: not device tested.

### B-160 Home layout editor: pick up, move, drop, live miniature (T-162)

- Expected: Settings > Startseite anpassen (and Boomer Mode > what the screen shows) lists one row per block. OK picks a row up, Up/Down moves it, OK or Back drops it; the pill at the right shows/hides it; the miniature on the right follows at once. The big slideshow stays on top. The home screen has no edit bars; its "Startseite anpassen" button opens this Settings page. Order and visibility are stored as before (`order`, `hidden`).
- Marker: `internal fun BlockRow(` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Marker: `private fun BlockPreview(` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Marker: `BackHandler(enabled = grabbed != null) { grabbed = null }` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Marker: `SettingsNav.openPage = SettingsNav.HOME; onTab(MenuLogic.SETTINGS)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `bringIntoViewRequester(follow)` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Test steps: Settings > Startseite anpassen: focus a row, press OK (accent fill), Up/Down a few times (also past the visible edge of the screen): the row moves, keeps the focus and the page scrolls with it, so the row is always in view; the miniature changes; OK drops it. Pick up a row and press Back: it is dropped, the page stays. Right on a row reaches the pill; OK hides it, the miniature loses the row. Leave and open the home screen: the order matches. At the end of the home screen the button "Startseite anpassen" opens this page; Back returns to the overview. Boomer Mode: same editor. Reset restores the default order.
- Status: not device tested.

### B-161 Settings: tab bar, Menu editor, colour cards, no search field (T-163)

- Expected: every settings page with sections (Design and Color, Player, Storage, Genres and Categories, Sports Hub, View) shows its sections as a tab bar: text tabs on a hairline, the chosen one bold with an underline, the focused one a white pill. On the View page highlighting a tab switches the page at once; on the other pages OK chooses it. Settings > Menu uses the same editor as "Customize home": OK picks an entry up, Up/Down moves it, OK or Back drops it, a pill shows or hides it; Start and Settings are marked "Immer sichtbar" and cannot be hidden. The miniature on the right shows the sidebar in its position (left, right, top), with or without text. Design and Color shows designs, colours and backgrounds as cards with a small app preview, 3 per row; focusing a card still drives the preview panel. The Settings tab has no header search pill at the top left (it has its own search for settings, B-126, B-140). The tabs of the View live bar are the same tab bar; its choices are segmented controls and "Fertig" is a white pill. On the new home screen the tile row "Kacheln" can be switched on in Customize home (default off); on the classic home it works as before.
- Marker: `internal fun SettingsTabBar(` in `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`
- Marker: `internal fun MenuEditorPage(` in `app/src/main/java/com/ipvio/stream/MenuEditor.kt`
- Marker: `internal fun ThemeCard(` in `app/src/main/java/com/ipvio/stream/ThemeCard.kt`
- Marker: `ThemeCard(d.name, ` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: Settings: the search for settings is under the title, no search pill at the top left. Design and Color: tabs look like the bar, Left/Right moves across them, OK opens one; theme cards: focus shows the preview, OK chooses (check mark). View: Left/Right across the tabs switches the page. Menu: pick up an entry, move it, drop it; hide one (the miniature loses it); Start and Settings show "Immer sichtbar"; change Settings > View > Sidebar position and check the miniature. "Standard-Reihenfolge wiederherstellen" restores the default.
- Marker: `showSearch = tab != MenuLogic.SETTINGS` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `override fun shown(id: String): Boolean = if (newHomeTiles(id)) General.homeTiles else super.shown(id)` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Marker: `private fun LSegment(` in `app/src/main/java/com/ipvio/stream/ViewLive.kt`
- Test steps (added): Customize home on the new home: "Kacheln" shows as hidden; switch it on: the tile row appears on the home screen at the chosen place; off: it is gone; on the classic home the tiles work as before. View > Start live preview: tabs side by side, choices as one segmented control, "Fertig" as a white pill.
- Status: not device tested.

### B-156 Phone page: access code dialog (no request without a code)

- Expected: opening `/r` without `?code=` shows a dialog "Code from the TV:" with a 4-digit field before any request goes out. After the right code the page loads on its own. A wrong code shows "Wrong code. Enter the 4 digits shown on the TV." and asks again. Scanning the QR code (code in the address) shows no dialog. After 5 wrong tries the page says "Too many attempts. Wait one minute." The server rules are unchanged.
- Marker: `function ask(wrong)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `return code?go():ask(false).then(go)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Test steps (**not device tested**): 1. Open the shown address without the code in a desktop browser: the dialog appears once. 2. Wrong code: message, dialog stays; right code: the page loads. 3. Reload in the same tab: no dialog. 4. Scan the QR code: no dialog.

### B-157 Phone remote: Sports Hub button, bottom bar on the Stalker page, Back outside the player

- Expected: the quick row of the Remote tab has "Sports Hub" (opens Sports Hub on the TV like the Sports action of a color key). "Stalker portal and more" (Setup) opens the classic page with the same bottom bar; a tap on a tab returns to the phone page on that tab. The Back button of the Remote tab goes back on every TV screen (lists, settings, details), closes dialogs and leaves the player as before.
- Marker: `Key.SPORT -> ColourKeyLogic.Action.SPORTS` in `app/src/main/java/com/ipvio/stream/RemoteKeyLogic.kt`
- Marker: `fun withNav(li: Int, html: String): String` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `a.window.superDispatchKeyEvent(down)` in `app/src/main/java/com/ipvio/stream/RemoteNav.kt`
- Test steps (**not device tested**): 1. Remote tab > Sports Hub: the TV opens Sports Hub. 2. Setup > "Stalker portal and more": the bar stays; tap "Remote": back on the phone page. 3. On the TV open Movies, then a category, then a detail page; press Back on the phone each time: one step back. 4. In the player: Back leaves the player as before. 5. On the home screen Back behaves like Back on the TV remote.

### B-158 Phone search: filters

- Expected: above the results (Movies, Series, Live TV) there are sort, rating, year and category choices. A chosen filter is highlighted and "Reset filters" clears all. Filters stay while you change the search text. Movies and Series also offer Genre, Country and Language, built from the titles found (genre and country only for titles whose info the TV already has, like the filters on the TV). Live TV offers sort and category only.
- Marker: `function fBar(a)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `function fOk(it)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `fun genres(i: Item): List<String>` in `app/src/main/java/com/ipvio/stream/RemoteBrowse.kt`
- Test steps (**not device tested**): 1. Search "the" in Movies. 2. Sort "Top rated", rating "7+", year "2010-2019", a category: the list shrinks accordingly. 3. Genre, Country and Language choices appear and narrow the list like the same filters on the TV. 4. "Reset filters": the full list returns. 5. Live TV: sort and category only.

### B-163 A failed start refresh does not count as the day's refresh (T-172, issue #233)

- Expected: when the planned refresh at the app start cannot download the playlist (no network, server down) and only the stored list is shown, the day is not marked as refreshed. The next start (or the hourly background job) tries again. A successful download marks the refresh as before.
- Marker: `StartupLogic.shouldMarkRefreshed(ok, skip, PlaylistStore.refreshError)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Refresh plan daily at 04:00. Network off, start the app after 04:00: the stored list shows. 2. Close the app, network on, start again: the list is refreshed at this start. 3. Start once more right after: no download.
### B-164 Live TV: long press on OK jumps to the last watched channel (T-173, issue #239)

- Expected: while a live channel plays with nothing open (no controls, menu, channel list, guide or typed number), holding OK for the system's long-press time and releasing it switches to the last watched channel. Holding OK again switches back (toggle). A short press on OK opens the controls as before. With no previous channel nothing happens. Not in Boomer mode, not for movies, series or archive playback.
- Marker: `LongOkLogic.jumpOnRelease(okArmed, okLong)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `fun jumpOnRelease(` in `app/src/main/java/com/ipvio/stream/LongOkLogic.kt`
- Test steps (**not device tested**, Fire TV and Google TV remote): 1. Watch channel X, then channel Y. Hold OK on Y, release: X plays. Hold OK again: Y plays. 2. Short press OK: the controls open as before. 3. First channel after the start (no previous): holding OK does nothing. 4. Channel list, menu or guide open: holding OK does nothing new. 5. Movie: holding OK does not change anything. 6. Check that the controls do not stay open after the jump and that no button of the controls fires on release.
### B-165 M3U: a title with commas stays whole (T-175, issue #255)

- Expected: in an M3U list the title of a movie or a live channel is the text after the first comma outside quoted attributes, so "Twilight, chapitre 2 : Tentation" is no longer cut to "chapitre 2 : Tentation". Commas inside `tvg-name="..."` or `group-title="..."` do not start the title. Ids of movies and channels (from the address) are unchanged. Kind, season, episode and the series key of TV shows still come from the old name, so their Resume and My list data stay; the title of TV shows is not changed.
- Marker: `M3uNameLogic.displayTitle(info, name)` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `fun titleOf(` in `app/src/main/java/com/ipvio/stream/M3uNameLogic.kt`
- Test steps (**not device tested**): 1. Load an M3U list with an entry `#EXTINF:-1 tvg-id="x" group-title="Films",Twilight, chapitre 2 : Tentation`: the movie shows the whole title. 2. A channel with a comma in the name shows it whole. 3. Favourites, history and resume points of existing movies and channels are still there. 4. Lists without commas in titles look the same. 5. A list from an Xtream login is unchanged.
- Status: not device tested. Not compiled with Gradle.

### B-166 Playlists survive a box restart when the keystore is late (T-175, issue #255)

- Expected: when the saved playlist list cannot be decrypted right after a start (keystore not ready), the app tries again about every 5 seconds for about a minute and on every return to the app. As soon as a copy can be read, its playlists are merged back (an address that is in the list already is not added twice). Every copy that could not be read is kept (new key `lists_enc_stash`; `lists_enc_unreadable` is still read) and removed only after it was read. A damaged entry in the stored list is skipped, the entries after it stay. Adding or removing a playlist is written to storage at once.
- Marker: `PlaylistListLogic.parse(json).forEach { lists.add(PL(it.name, it.url)) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun retryUnreadable(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `PlaylistStore.retryUnreadable(this)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**, needs a box where the keystore is slow after boot): 1. Several playlists saved. Restart the box, start the app at once: the playlists are there, at the latest after about a minute or after leaving and returning to the app. 2. If the list is empty at first, add a playlist, then wait/return: the older playlists come back and the new one stays. 3. Normal start (keystore ready): nothing changes, no duplicates. 4. Delete a playlist, restart the box: it stays deleted. 5. Settings > Diagnostics shows a line "Playlists were read from an earlier stored copy" after a recovery.
- Status: not device tested. Not compiled with Gradle.
- Also (T-191, issue #112): when copies are still unreadable after the retries at the start, the log has "Saved playlists: still not readable after N tries (secure key late or missing)". Device step: block the keystore (not possible without a rooted box); on a normal box the line must not appear after a restart.


### B-167 Updates are optional: no update window during playback, no required updates (T-175, issue #255)

- Expected: the start dialog "Update available" does not open while a channel, movie or episode is open in the player; it appears after the player is closed (unless "Later" was chosen). "Later" is always offered: the `mandatory` and `minSupportedCode` fields of update.json are still read but not honoured (`UpdateLogic.HONOUR_REQUIRED = false`), so no update is required. The bell entry, "Check for updates now" in Settings > About, SHA-256 and signer checks are unchanged.
- Marker: `UpdateLogic.promptVisible(true, AppUpdate.promptDismissed, AppUpdate.playbackActive)` in `app/src/main/java/com/ipvio/stream/UpdatePrompt.kt`
- Marker: `AppUpdate.playbackActive = playing != null` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `const val HONOUR_REQUIRED = false` in `app/src/main/java/com/ipvio/stream/Round17Logic.kt`
- Test steps (**not device tested**): 1. Start the app on an older version with a newer release available, open a channel within 15 seconds: no window appears while it plays. 2. Close the player: the window appears with "Later". 3. "Later": the window stays away until the next start. 4. An update.json with `mandatory: true`: the window still has "Later". 5. Settings > About > check for updates > download and install works as before.
### B-168 Search keyboard: Arabic letters when the app language is Arabic (T-176, issue #243)

- Expected: with the app language Arabic, the app's own search keyboard starts with an Arabic letter layer (three rows of 11, mirrored by the right-to-left layout so the first letter of a row is at the right). The layer key (bottom row) steps Arabic > Latin > special letters > Arabic and shows the name of the next layer: "ع", "abc" or "äöü". With every other app language the keyboard is as before: QWERTY first, the layer key switches between letters and special letters. Digits, symbols, space, phone input, voice and "Clear all" are unchanged. The TV guide and channel searches use the same keyboard and get the layer too. Hamza forms of alef (أ إ آ) are not on the keyboard because the search folds them to alef.
- Marker: `KeyboardLayersLogic.initial(Lang.code())` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `val ARABIC_ROWS = listOf(` in `app/src/main/java/com/ipvio/stream/KeyboardLayersLogic.kt`
- Test steps (**not device tested**): 1. App language Arabic: Search shows Arabic letters. Typing letters finds Arabic titles. 2. Layer key: Arabic > "abc" layer (QWERTY) > "äöü" layer > Arabic. 3. Typing ا finds titles with أ, إ or آ. 4. D-pad: Left and Right follow the visual order of a mirrored row; Right at the end of a row still reaches the results. 5. Another app language (for example English): the keyboard looks and works as before. 6. TV guide search and channel search keyboards.
### B-169 Home header: reload button for the active playlist (T-171, issue #232)

- Expected: the home header has a round reload icon as the first icon of the glass group (before the bell and the profile circle). OK on it reloads the active playlist like "Reload active playlist" in the settings (live channels, guide data, movies and series) and shows the toast "Reload active playlist". The loading overlay shows the progress. Pressing it while a load runs, or without a saved playlist, does nothing. Leaving the home screen does not cancel the reload. Focus order of the bell and the profile is unchanged (the new button comes before them).
- Marker: `ReloadButton()   // T-171 (#232)` in `app/src/main/java/com/ipvio/stream/Header.kt`
- Marker: `fun reloadActiveAsync(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Home: the reload icon sits left of the bell inside the same capsule. 2. Focus it with the D-pad (white circle), press OK: the toast shows and the playlist reloads with progress. 3. Press it again during the load: nothing starts twice. 4. Open Live TV after the reload: the channels and the guide are current. 5. Start a reload and leave the home screen: the load continues. 6. The bell and profile still open and keep their focus order.
- Status: not device tested. Not compiled with Gradle.
### B-170 Changing the login of an Xtream playlist keeps favourites, history and resume points (T-170, issue #227)

- Expected: when the address of an Xtream playlist (get.php address with user name and password) is changed in Settings > Playlists > Edit (new server, user name or password), movies and live channels keep their ids, so favourites, history, watched marks, resume points and per-channel settings stay. The new list is downloaded as before; if the new address does not load, nothing changes (B-021). A series keeps its key as before. Several changes in a row keep the ids of the first login. Playlists whose login was never changed are not touched. The alias is kept in the new additive key `id_alias_enc` of the `ipvio` preferences, encrypted like the playlist list.
- Marker: `val id = IdAlias.idOf(e.url)` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `IdAliasLogic.extend(aliasBefore, oldAcct, newAcct)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**, Xtream get.php playlist with favourites): 1. Add a few movies and channels to favourites, play a movie halfway. 2. Settings > Playlists > Edit: change the password (or the user name, or the server) and apply. 3. After the reload: the favourites, the history and the resume point are still there. 4. Change the login again and then back to the first one: still there. 5. An address that does not load: message, nothing changes. 6. A playlist that was never edited behaves as before.
- Status: not device tested. Not compiled with Gradle. Limits: only Xtream get.php addresses (other M3U and Stalker playlists are not rewritten); the stream addresses in the list must use the same server as the get.php address; ids of playlists whose login was changed before this change are already lost; the alias is not part of the backup.

### B-171 Playlist edit: an Xtream login has separate fields for server, user name and password (T-170, issue #227)

- Expected: Settings > Playlists > Edit of an Xtream playlist (get.php address) shows the fields "Server (e.g. http://server.tld:8080)", "Username" and "Password" (with an eye to show it) instead of one address field. "Apply" builds the address from them: the script (get.php or player_api.php) and the other parameters (type, output) stay. Only one field can be changed. Empty fields or an invalid server show the usual "address invalid" message. If none of the three was touched the address stays byte for byte and nothing is reloaded. A changed login behaves as in B-170 (favourites, history and resume stay) and as in B-021 (the new login is checked first). M3U links, Stalker portals and the phone edit page (`/b`) are unchanged.
- Marker: `XtreamLogic.withLogin(url, xHost, xUser, xPass)` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Marker: `fun withLogin(` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Test steps (**not device tested**): 1. Edit an Xtream playlist: three fields with the current server, user name and password. 2. Change only the password, Apply: the list reloads, favourites and resume stay. 3. Change only the server. 4. Clear the user name, Apply: the address-invalid message, nothing changes. 5. Open Edit and Apply without touching the fields: no reload. 6. Edit an M3U link playlist: still one address field.
- Status: not device tested. Not compiled with Gradle.

### B-174 Phone page: change the login of an Xtream playlist (T-170, issue #227)

- Expected: on the phone page (`/r`) under Setup > Playlists, each Xtream playlist has a "Change login" button next to "Rename". It opens three fields: server and user name (filled with the current values) and a password field that is empty. An empty field keeps the stored value, so the password stays unchanged when the field is left empty. The password is never sent to the phone. "Save" applies the change on the TV like the TV edit dialog (B-171): the new login is checked first, favourites, history and resume stay (B-170). Nothing is reloaded when nothing changed. M3U and Stalker playlists have no such button. The phone edit page `/edit` and the routes `/r` and `/b/CODE` are unchanged; only the new API name `plcred` was added.
- Marker: `"plcred" ->` in `app/src/main/java/com/ipvio/stream/RemoteMore.kt`
- Marker: `fun newAddress(` in `app/src/main/java/com/ipvio/stream/PhoneLoginLogic.kt`
- Test steps (**not device tested**): 1. Open the phone page, Setup > Playlists: an Xtream playlist shows "Change login". 2. Open it, change only the password, Save: the TV reloads, favourites and resume stay. 3. Change only the user name, then only the server. 4. Save with a server without a valid address: an error toast, nothing changes. 5. M3U playlist: no button. 6. Save without a change: no reload.
- Status: not device tested. Not compiled with Gradle.

### B-172 Xtream playlist: login from a JSON file (T-169, issue #226)

- Expected: in Settings > Playlists > Edit of an Xtream playlist the field "Login file address (JSON, optional)" takes the address of a file such as `{"type":"xtream","xtream_server":"http://example.com","xtream_user":"user","xtream_pass":"pass"}`. At the app start (when a refresh is due) and at every refresh the file is read first. If its login differs from the playlist's, the playlist's address is changed like in B-021 and B-170: the new login is checked first, favourites, history and resume stay, the stored list stays when the file or the new login does not work, and the message "The login file could not be read. The playlist stays unchanged." appears. Only `https://` is read; `http://` only inside the home network and only after "Allow unencrypted in the home network" is on; other addresses show "The address must start with https://. http:// works only in the home network and with your permission." The file is limited to 4096 bytes, only the four fields are used, nothing of it is logged. Playlists without the setting are not touched; the setting moves with the playlist when its address changes and is removed with it.
- Marker: `RemoteConfig.sync(c, url)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun mayRead(` in `app/src/main/java/com/ipvio/stream/RemoteConfigLogic.kt`
- Marker: `RemoteConfig.move(c, old, u)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Put the JSON on an https address, enter it in Edit of an Xtream playlist, Apply: nothing changes while the login in the file is the same. 2. Change the password in the file, then reload or restart after the planned refresh time: the new login is used and favourites and resume stay. 3. Make the file unreachable or invalid: the playlist stays, the message appears. 4. Enter `http://192.168.x.x/conf.json`: refused with the message until "Allow unencrypted in the home network" is on; then it works. 5. Enter `http://example.com/conf.json` with the switch on: still refused. 6. A file with extra keys or over 4096 bytes: extra keys ignored, large file refused. 7. Clear the field and Apply: the setting is gone.
- Status: not device tested. Not compiled with Gradle. Limits: the file is read before foreground refreshes and loads (start, manual reload, scheduled refresh in the app); the background job of the system does not read it. Only Xtream playlists. Not part of the backup.
### B-173 TV guide in the player: OK shows a muted preview first, a second OK opens the channel (T-168, issue #221)

- Expected: with Settings > Live TV > "Preview in the TV guide" on (default off), OK on a channel in the TV guide of the player shows that channel in the small window at the top right (where the running picture is), muted and at most 720p; the guide stays open and the running channel keeps playing. OK on another channel switches the preview. A second OK on the previewed channel opens it full screen as before; the preview is stopped first (one connection at a time before the full player opens its own). OK on the channel that plays now, OK on a show (reminder, archive) and everything else behave as before. With the switch off, or on a weak device ("Weak device" profile), OK opens the channel at once as before. Closing the guide ends the preview. "Reset all" switches it off again. The setting is stored in `ipvio_livetv` (key `guide_preview`).
- Marker: `GuidePreviewLogic.onOk(previewOn, previewItem?.id, ch.id, curId)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `fun setGuidePreview(` in `app/src/main/java/com/ipvio/stream/LiveTimeshift.kt`
- Marker: `startDelayMs: Long = BillboardLogic.LIVE_PREVIEW_DELAY_MS` in `app/src/main/java/com/ipvio/stream/LivePreview.kt`
- Marker: `LiveSettings.setGuidePreview(ctx, on)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Also in the gear popup of the TV guide: a row "Preview in the TV guide" with the pill "On" / "Off" switches the same setting; switching it off closes a running preview. On a weak device (Settings > General > "Device performance" set to "Weak device", or "Automatic" on a small box) the preview never starts; the switch row and the Live TV setting then show the hint "Off as long as ... \"Weak device\" is chosen".
- "Now" in the TV guide moves the time to now and also leads back to the channel that plays: a running preview closes, the category with that channel is shown, the list scrolls to it and the focus is on its row.
- Marker: `GuideNowLogic.categoryFor(` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Test steps (**not device tested**, a normal TV box and a weak one with 2 GB): 1. Settings > Live TV: the switch is off. 2. Off: in the TV guide OK on a channel opens it full screen as before. 3. Turn it on. Open the guide (Right in the player), OK on another channel: a muted preview appears top right, the guide stays open, the running channel keeps its picture and sound. 4. OK on a third channel: the preview switches. 5. OK on the previewed channel: it opens full screen. 6. With a provider that allows one connection only: check that the running channel is not cut off when the preview starts (known risk). 7. Weak device profile: no preview, OK opens at once. 8. Back closes the guide and the preview.
- Status: not device tested. Not compiled with Gradle. Limits: only the guide of the player (the channel list of Live TV follows later); the preview has no sound.
### B-180 Settings tab bar: one row, returns to the chosen tab (T-167)

- Expected: all tabs of a settings page sit in one row that scrolls sideways; Left/Right reaches every tab (for example Source & Quality on the Player page). When the focus goes up from the page into the tab bar it lands on the tab that is open, not on the nearest one.
- Marker: `focusProperties { onEnter =` in `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`
- Marker: `horizontalScroll(rememberScrollState())` in `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`
- Test steps: Settings > Player: all six tabs are in one row; Right from the first tab reaches the last one, the row scrolls. Open "Zusatzbild" (Extra picture), go down into its settings, press Up: the focus is on "Zusatzbild", not on the tab above the focused row. Same on Storage, Design and Color, Genres and Categories, Sports Hub. View page (tabs switch on focus) still switches when you move along the tabs.
### B-177 Phone remote: colour key popup on a plain press (T-165)
### B-163 Phone remote: colour key popup on a plain press (T-165)
### B-175 Phone remote: colour key popup on a plain press (T-165)

- Expected: on the Remote tab of the phone page a plain tap on an unassigned colour key opens the popup with "Jetzt zuweisen" at once (not only on hold). A tap on an assigned key sends it. The popup is not closed by the click that follows the tap.
- Marker: `function fireCol(k,hold){if(!CK)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `Date.now()-shAt>400` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Test steps: on the phone page, Remote tab, with a colour key that has no press action: tap it once, the popup "Jetzt zuweisen" stays open; tap "Jetzt zuweisen", the setup page opens on that slot. Reload the page and tap a colour key straight away: same result. Hold a key: the hold popup still appears after 0.6 s. Tap an assigned key: it fires on the TV.
- Status: not device tested.

### B-178 Phone remote tab: layout (T-166)
### B-176 Phone remote tab: layout (T-166)

- Expected: the Remote tab shows, top to bottom: the quick buttons (Live TV, TV guide, Movies, Series, Sports Hub, text only), the D-pad with VOL and CH, Back / Pause / Mute, the colour keys, then at the bottom the "now playing" card with the skip buttons (-30 s, -10 s, +10 s, +30 s) and Stop under it. The colour keys are round; each shows its press function and, under it, "Halten: <function>" (a dash when none is assigned). A key without a press function shows a "+".
- Marker: `.ck i{display:grid;place-items:center;width:52px;height:52px;border-radius:50%` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `b.querySelector('small').textContent=L.hold+': '+(h||'–')` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Test steps: open the phone page, Remote tab: the order is as above, nothing is cut off on a narrow phone. Assign a hold function to a colour key on the Color keys page: the key shows it under its name. Tap and hold a colour key, tap the skip buttons and Stop: they work as before.
- Status: not device tested.

### B-179 Archive page in the sidebar (T-178)

- Expected: the sidebar has an entry "Archiv" (hidden at first, also for existing installs; Settings > Menu shows it). The page lists the channels that offer a catch-up archive (with how many days), a row of days (Today, Yesterday, dates; newest first) and the past shows of the chosen day. The channel on the left follows the focus after a short pause; Right or OK goes to the shows; Up from the shows reaches the days. The description of the focused show is at the bottom. OK on a show opens the player on that channel and plays the show from the archive (the player's archive controls and "Next/Previous show" work as before). Without any archive channel an explanation is shown. Nothing is stored; the stored menu order and hidden list only gain the id 12 (hidden).
- Marker: `fun ArchivePage(` in `app/src/main/java/com/ipvio/stream/ArchivePage.kt`
- Marker: `tab == MenuLogic.ARCHIVE -> ArchivePage(live)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `AppNav.archiveShow = null; playArchive(ch, want.second)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (p.getInt("menu_ver", 1) < 3)` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Test steps: 1. Update from an older version: the sidebar looks as before (no Archive). 2. Settings > Menu > show "Archiv": it appears before Settings. 3. Open it on a playlist with archive channels: channels, days and shows are listed; move through the channels (the right side follows), through the days with Left/Right on the day row, through the shows; the description changes. 4. OK on a show: the player opens on the channel and plays that show; Back returns to the Archive page. 5. A playlist without archive: the explanation is shown. 6. "TV guide" in the player still shows the archive hint as before. 7. Hide "Archiv" again: the sidebar is as before.
- Status: not device tested. Unverified: a short live picture may show before the archive show starts.

### B-185 Update install: the status text says what happened (T-180, issue #204)

- Expected: after the download, the status line of the update (start dialog, bell, Settings > About) shows "Installation started" only when the system installer was opened; "Allow the app "Install apps" once, then try again." when the permission is missing (the unknown-sources settings page opens); "The installer could not be opened. Install the update by hand (see the FAQ on GitHub)." when neither the installer nor the settings page could be opened. The log (tag IPVIO-UPD) records `canRequestPackageInstalls`, the API level and the result. Download, SHA-256, signer checks and the installer intent are unchanged.
- Marker: `fun installResult(canInstall: Boolean, launched: Boolean, settingsOpened: Boolean)` in `app/src/main/java/com/ipvio/stream/Round17Logic.kt`
- Marker: `else status(UpdateLogic.installStatus(install(c, f)))` in `app/src/main/java/com/ipvio/stream/AppUpdate.kt`
- Test steps (**not device tested**): 1. "Install unknown apps" off for IPVIO Stream, start an update: the settings page opens and the status asks to allow "Install apps". 2. Switch it on, start again: the installer opens and the update installs; playlists stay. 3. Press Back on the installer: the app returns to the screen it started from. 4. On a Mi Box (issue #204): note which of the three texts appears and read the IPVIO-UPD log lines.

### B-182 Detail page: the playback options button is translated (T-181, issue #284)

- Expected: on the movie and series detail page the button that opens the playback options reads "Playback options" in English, and "Hide options" while it is open. In the other app languages it shows the translation, never the German source text. The dropdowns inside (Source, Quality) were already translated.
- Marker: `loadT181Texts()` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Marker: `val DictT181 = """` in `app/src/main/java/com/ipvio/stream/DictT181.kt`
- Test steps (**not device tested**): 1. Set the app language to English. 2. Open a movie with several qualities (or a series). 3. The button under the action buttons reads "Playback options". 4. Press OK: the options open and the button reads "Hide options". 5. Repeat in another language, for example Spanish: "Opciones de reproducción" and "Ocultar opciones".
- Status: not device tested. The translations of the 13 non-English languages are not checked by native speakers.

### B-183 Online subtitle search: Portuguese also finds Brazilian subtitles on SubDL (T-182, issue #208)

- Expected: when Portuguese is a wanted subtitle language (subtitle setting or app language), the SubDL request asks for both Portugal (`PT`) and Brazil (`BR_PT`). Brazilian results appear in the list as Portuguese. Other languages are requested as before.
- Marker: `fun sdLanguages(langs: List<String>): String` in `app/src/main/java/com/ipvio/stream/SubSearchLogic.kt`
- Test steps: 1. Set the app language (or the subtitle language) to Portuguese and enter a SubDL key. 2. Play a film that has Brazilian subtitles on SubDL and open the online subtitle search. 3. Brazilian Portuguese results are listed. 4. Repeat with English: results as before.
- Status: not device tested. Unverified: the OpenSubtitles search does not ask for `pt-br` (not changed).

### B-186 Stalker: box model on the phone pages; the log names the reason of a failed login (T-186, issue #75)

- Expected: the phone page "or Stalker portal" (add) has a box model list (default MAG250); the edit page of a Stalker playlist shows the list with the saved model selected. The chosen model is stored as `#stb=<model>` like on the TV (MAG250 is not written, so existing logins keep their key). Editing and saving without touching the list keeps the model.
- Expected: when a Stalker login fails, Settings > Diagnostics > Log has a line "Stalker login failed (<reason>), model <model>"; when the portal answers but sends no channels, "Stalker no channels (<reason>), model <model>". The reason is a code such as "HTTP 403" or "Authorization failed", never an address or MAC.
- Marker: `fun modelOptions(selected: String): String` in `app/src/main/java/com/ipvio/stream/PhoneEditLogic.kt`
- Marker: `Diag.note(StalkerModelLogic.failNote(src.model, seen))` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Test steps (**not device tested**): 1. Phone page from the TV QR code: the Stalker form has a model list; pick MAG424, send; the TV shows "STB MAG424" in the add screen or the playlist edit. 2. Settings > Playlists > Edit with phone, open a Stalker playlist: the list shows its model; save unchanged, open it again: same model. 3. Add a Stalker login with a wrong MAC: Settings > Diagnostics > Log shows "Stalker login failed (…), model …" and no address.
- Status: not device tested.

### B-187 Choose TV guide: the picker shows which guide address a channel comes from (T-188, issue #103)

- Expected: when Settings > Live TV has several guide addresses, "Choose TV guide …" (channel menu) shows under each guide channel its ID and the host of the address it was read from ("id · epg.example.com"). With one address, or a guide list stored before the update, only the ID shows. Only the host is shown, never the path or a token. Choosing, "Automatic" and "No TV guide" work as before.
- Marker: `fun mixesSources(all: List<GuideChannel>): Boolean` in `app/src/main/java/com/ipvio/stream/EpgOverrideLogic.kt`
- Marker: `EpgOverrideLogic.hostOf(u)` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Test steps (**not device tested**): 1. Settings > Live TV: enter two guide addresses from different hosts, "Save & load". 2. Hold OK on a channel > "Choose TV guide …": rows show "id · host" with both hosts in the list. 3. Pick a channel of the second host: the channel shows its programme after the reload. 4. Keep one address only and reload the guide: rows show the ID only. 5. Update from the previous version without a reload: the picker still opens and lists channels (no host yet), after the next guide download the hosts appear.
- Status: not device tested.

### B-188 Xtream series: the log says how many episodes arrived, or why the request failed (T-189, issue #104)

- Expected: when a series is opened and its episodes are read from the provider, Settings > Diagnostics > Log has one line "Series episodes: N in M season(s), file type mkv, mp4", or "Series episodes failed (HTTP 405)" (other reasons: "connection error", "not an object", "empty answer", "unreadable answer"). No ID, name or address in the line. The episodes themselves and their playback are unchanged.
- Marker: `fun episodeNote(urls: List<String>, seasons: Int): String` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Marker: `Diag.note(XtreamLogic.episodeNote(` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Test steps (**not device tested**): 1. Open an Xtream series (API playlist): the log shows the episodes line with a plausible count. 2. Switch the network off and open another series that was not opened yet: "Series episodes failed (connection error)" and the page "episodes could not be loaded". 3. Playback of an episode works as before.
- Status: not device tested.

### B-189 Series: a placeholder is never shown or played as an episode (T-189, issue #104)

- Expected: a series whose episodes were not loaded is never shown as "one season, one episode" and never reaches the player with its placeholder address (`….xtser`, answered 405 by providers). Opening it either loads the real episodes, or shows "The episodes could not be loaded. Check connection or access." with "Try again" (also in the database mode). Starting playback with a placeholder address does nothing but a toast with that text and a log line. Series with loaded episodes, movies and channels play as before.
- Marker: `fun hasPlaceholder(i: Item): Boolean` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Marker: `XtreamLogic.isPlaceholderUrl(url)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**, ideally with the reporter's provider): 1. Open a series of an Xtream API playlist (large list, database mode): the real seasons and episodes show, an episode plays. 2. Network off, open a series not opened before: the page "The episodes could not be loaded" with "Try again"; network on, "Try again": episodes show. 3. Series Continue watching from the home screen and the phone remote episode list still work. 4. Movies, channels and an M3U series play as before.
- Status: not device tested.

### B-190 Combine seasons: the log says how many provider series were joined (T-193, issue #151)

- Expected: with "Combine seasons" on, every playlist load that reads series writes one line to Settings > Diagnostics > Log: "Combine seasons: N provider series with a season marker joined". N = 0 although the playlist has series: the provider's series names have no season marker at the end ("Show S02", "Show - Staffel 2", "Show (Season 2)"), so nothing can be joined. The joining itself is unchanged.
- Marker: `fun note(joined: Int): String` in `app/src/main/java/com/ipvio/stream/SeasonMergeLogic.kt`
- Marker: `SeasonMergeLogic.note(M3uParser.lastSeasonJoins)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Settings > Playlists > Series > "Combine seasons" on, reload an Xtream playlist: the log has the line with N > 0 when the provider splits seasons by name. 2. Switch it off and reload: no such line.
- Status: not device tested.

### B-191 Person page: titles that are not in the playlist take focus; smaller cards (T-196, issues #206 and #269)

- Expected: on the person page, Filmography tab, every card can be reached with the D-pad, including the dimmed cards marked "Not in the playlist". A focused card of that kind gets the white frame and becomes brighter; OK does nothing (it is not playable). The cursor moves past them to the titles behind them and the grid scrolls on. The cards are smaller: four per row on a 960 dp wide TV screen (before three). Titles that are in the playlist open as before.
- Marker: `private val FILMO_CARD_MIN = 100.dp` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Marker: `.onFocusChanged { f = it.isFocused }` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Test steps (**not device tested**, TV with D-pad): 1. Open a title, pick an actor with titles that are not in the playlist, Filmography tab. 2. Move down through the grid: the cursor stops on each dimmed card and goes on to the cards behind. 3. OK on a dimmed card: nothing happens. 4. OK on a playlist card: the title opens. 5. Compare the number of cards per row with the earlier build (4 instead of 3 at 960 dp). 6. Check the phone/tablet layout and a Fire TV stick.
- Status: not device tested.

### B-192 Live TV: a fixed start channel (T-198, issue #210)

- Expected: menu key (or hold OK) on a channel offers "Als Startsender festlegen" (English "Set as start channel"); on the chosen channel the entry reads "Startsender entfernen". Settings > General, under "Play last channel at start", shows the chosen channel with a button to remove it, or a hint how to choose one. With a start channel chosen, the app starts on that channel every time, also when a movie or series ran last and whatever "Play last channel at start" says (decision of 10 Dec 2026). Without a choice nothing changes (last channel as before, the movie/series resume setting as before). A chosen channel that is no longer in the list is ignored (the last channel is used).
- Marker: `object StartChannelLogic` in `app/src/main/java/com/ipvio/stream/StartChannelLogic.kt`
- Marker: `StartChannelLogic.target(General.startChannel)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Hold OK on channel A in Live TV > "Set as start channel"; Settings shows A. 3. Watch channel B, close the app, start it: A plays. 4. Watch a movie, close, start: A plays. 5. "Remove start channel": the app starts on the last channel again. 6. With "Play last channel at start" off, A still plays (the start channel does not depend on it). 7. New texts are not translated yet.
- Status: not device tested.

### B-193 Metadata: a description in another region of the app language is used before English (T-199, issue #211)

- Expected: with a TMDB key and an app language other than English, when TMDB has no description for the exact language and region (for Arabic "ar-SA"), the app asks the title's translations and uses a description of any other region of the same language (for example ar-AE, ar-EG) before it falls back to English. Titles that have the exact text are unchanged; titles with no text in the language still show English. Applies to movies and series (not to single episodes).
- Marker: `object TranslationPickLogic` in `app/src/main/java/com/ipvio/stream/TranslationPickLogic.kt`
- Marker: `TranslationPickLogic.overview(it, Lang.code()` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Test steps (**not device tested**, needs a TMDB key): 1. App language Arabic, TMDB key set. 2. Open movies and series that showed an English description before: those with an Arabic text in any region now show it. 3. Switch the app to German and to English: unchanged. 4. Titles already opened before the update keep their stored text until their stored data is refreshed.
- Status: not device tested.

### B-194 Metadata: a year at the end of a series or movie name is tried as a second search (T-200, issue #218)

- Expected: a title such as "Tulsa King 2022" or "Tulsa King (2022)" that finds nothing at TMDB is searched again without the year (the year narrows a series search with `first_air_date_year`, a movie search with `year`). Titles that find something at the first try are unchanged, also titles that really end in a number ("Wonder Woman 1984", "Blade Runner 2049", "Apollo 13"). The match check (`sameTitle`) accepts the name without the year.
- Marker: `fun trailingYear(title: String): Pair<String, Int>?` in `app/src/main/java/com/ipvio/stream/MatchLogic.kt`
- Marker: `MatchLogic.trailingYear(MatchLogic.searchTitle(i.title))` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Test steps (**not device tested**, needs a TMDB key): 1. A playlist with a series named "Tulsa King 2022": before, no poster or description; now both. 2. A series without a year and a film that really ends in a number show as before.
- Status: not device tested.

### B-195 Playlists: subscription end of an Xtream login (T-201, issue #286)

- Expected: in Settings > Playlists, a playlist that is an Xtream login shows one more line under its name: "Abo bis <date> (noch <n> Tage)" (English "Subscription until <date> (<n> days left)"), "Abo abgelaufen (<date>)" in red when it has ended or the provider's status is expired, disabled or banned, or "Abo ohne Ablaufdatum" when the provider names no end date and the status is active. No line when the provider sends no user information or does not answer. M3U and Stalker playlists show nothing new. The page asks the provider once (a small request, as at login) and keeps the answer for 10 minutes in memory; nothing is stored.
- Marker: `object XtreamExpiryLogic` in `app/src/main/java/com/ipvio/stream/XtreamExpiryLogic.kt`
- Marker: `XtreamExpiryLogic.Cache.get(pl.url)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**): 1. Settings > Playlists with an Xtream login: the line shows the end date and the days left; compare with the provider's website. 2. An M3U playlist: no line. 3. Offline: no line, no error. 4. New texts are not translated yet.
- Status: not device tested.

### B-196 Player: a movie or episode that ends returns to its page (T-203, issue #224)

- Expected: when a movie or an episode ends and no next episode is started automatically (a movie, the last episode, "next episode" off, or the next-episode card was dismissed), the player closes like the Back key does and the movie or series page (or the screen it was started from) shows. The progress is saved as for Back. With "next episode" on and another episode following, it plays on as before. Live TV and the live archive are unchanged (archive continues with the next show or returns to live).
- Marker: `// #224: a movie or an episode that ended with nothing to play next` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**): 1. Play a short movie to the end (seek to the last seconds): the movie page shows, no black frame. 2. The last episode of a series: the series page shows. 3. An episode with "Next episode automatically" on: the next one starts. 4. With it off: the series page shows after the episode. 5. Continue watching: the finished title is marked as watched as with Back. 6. A live channel and an archive show behave as before.
- Status: not device tested.

### B-197 Player: aspect modes "16:9" and "Original size" (T-204, issue #285)

- Expected: the picture format list of the player (and the default format in Settings) has two more entries at the end: "16:9" (the largest 16:9 area, centred, bars where the screen is wider or taller; the picture is stretched into it) and "Original size" (the picture at its own pixel size, centred, never enlarged; a larger picture is reduced to fit). The earlier entries keep their positions, so a saved choice keeps its meaning. Before the video size is known, both fill the screen.
- Marker: `fun box169(w: Int, h: Int): Pair<Int, Int>` in `app/src/main/java/com/ipvio/stream/AspectLogic.kt`
- Marker: `AspectLogic.original(videoPx.first` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**): 1. Play a channel or film, open Picture format, pick "16:9": on a 16:9 TV it looks like Stretch; on a 21:9 or 16:10 screen the area keeps 16:9. 2. Pick "Original size" on an SD channel (720 x 576): the picture is small and centred, not scaled up. 3. On a 4K file: reduced to fit the screen. 4. The older formats and the saved default work as before. 5. New text "Originalgröße" is not translated yet.
- Status: not device tested.

### B-198 Google Drive: daily automatic backup (T-205, issue #279)

- Expected: Settings > Storage > Google Drive (when connected) has the switch "Täglich automatisch sichern" (English "Back up automatically every day"), off by default. When on, the app uploads the same backup as "Back up to Drive now" once a day in the background, only on a connection that is not metered (Wi-Fi or LAN). Playlists and API keys are included only when a sync password is saved (as for the button). A failed upload because of the network is tried again twice; any other failure is shown under the switch ("Last automatic backup failed: …"). "Last backup from this device" shows the time of the last upload, manual or automatic. Disconnecting from Google or switching it off ends the automatic backup. Nothing is uploaded without the switch.
- Marker: `class DriveBackupWorker` in `app/src/main/java/com/ipvio/stream/DriveAutoBackup.kt`
- Marker: `DriveAutoBackup.apply(app)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Connect Google Drive, switch the automatic backup on: "Last backup from this device" is unchanged at once. 2. After about a day (or with the WorkManager test tools / `adb shell cmd jobscheduler run`), the time of the last backup moves and the file in the Drive folder is newer. 3. Switch off: no more uploads. 4. Cellular-only device: no upload. 5. Sign out and in again with an unreachable network: the failure shows under the switch. 6. New texts are not translated yet.
- Status: not device tested.

### B-199 Recordings: copy to Google Drive (T-206, issue #280)

- Expected: with Google Drive connected, Settings > Live TV > Recordings has the switch "Aufnahmen in Google Drive kopieren" (English "Copy recordings to Google Drive"), off by default. When on, a finished recording (no error) is uploaded to the Drive folder "IPVIO Stream Sync" in the background, only on Wi-Fi or LAN. Each finished recording in the list also has "In Drive kopieren" (copy now). While it uploads the row shows the percent, afterwards "In Drive". The recording always stays on the device and is never deleted by this feature; "Löschen" deletes only the local file. A failed upload is tried again twice after a network failure, otherwise the reason shows under the switch. Without a Drive connection nothing about Drive shows.
- Marker: `class DriveRecUploadWorker` in `app/src/main/java/com/ipvio/stream/DriveRecUpload.kt`
- Marker: `suspend fun uploadFile(` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Test steps (**not device tested**): 1. Connect Drive, switch the copy on, record a short show (a few minutes) to its end: the row shows a percent and then "In Drive"; the file is in the folder in Drive and plays there. 2. Switch it off, record again: no upload; "In Drive kopieren" copies it by hand. 3. Large file (over 1 GB): the upload runs in pieces without a crash; with the network off in the middle it starts again from the beginning at the next try. 4. "Löschen" removes only the local file. 5. The recording info file gets one more key `drive`; old recordings still list and play. 6. New texts are not translated yet.
- Status: not device tested.

### B-200 Subtitle search: OpenSubtitles also asks for Brazilian Portuguese (T-197, issue #208)

- Expected: when Portuguese is a wanted language, the OpenSubtitles search asks for "pt-br" and "pt-pt" instead of "pt". If that request fails or finds nothing, the app asks again with the plain codes, so Portuguese search can never be worse than before. Results in Brazilian or Portugal Portuguese both count as Portuguese (they rank as "pt"). Other languages, SubDL (B-183) and the order of the parameters are unchanged.
- Marker: `fun osLanguages(langs: List<String>, regional: Boolean = true): String` in `app/src/main/java/com/ipvio/stream/SubSearchLogic.kt`
- Marker: `// #208: the regional Portuguese codes are not confirmed` in `app/src/main/java/com/ipvio/stream/SubSearch.kt`
- Test steps (**not device tested**, needs an OpenSubtitles key): 1. App language Portuguese: Player > Subtitles search for a film that has Brazilian subtitles on OpenSubtitles: Brazilian results appear. 2. A film with Portugal subtitles only: they still appear. 3. English or German app language: results as before.
- Status: not device tested.

### B-202 Sidebar: the open width fits the longest entry (issue #283)

- Expected: the expanded sidebar (on focus, or always with text) is as wide as its longest entry needs, instead of a fixed width. The width is measured from the entry labels in bold, the widest case, so no label is cut. The menu entries that are hidden or reordered do not change the width. Content on the left, right or top keeps its margin for the bar.
- Marker: `fun openWidthDp(longestLabelDp: Float, k: Float): Float` in `app/src/main/java/com/ipvio/stream/SidebarWidthLogic.kt`
- Marker: `SidebarPrefs.updateOpenW(SidebarWidthLogic.openWidthDp(longestLabelDp, Design.k).dp)` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Test steps (**not device tested**): 1. Android TV, Home: press Left to open the sidebar; the bar is narrower than before but every label is complete (check "Einstellungen" and "Meine Liste"). 2. Settings > View > Sidebar > "Always with text": the content starts after the bar and no label is cut. 3. Change the language to Ukrainian (after PR #294): the labels are complete or cut only with "…" as before. 4. Move the bar to the right and to the top: it still shows and the focus still moves into the content. 5. Hide some entries: the bar width does not change.
- Status: not device tested.

### B-203 App language Ukrainian (uk), almost all texts translated

- Expected: Settings > Language & region > App language lists "Українська" as the last entry. Choosing it shows the app in Ukrainian (dictionaries DictUk1.kt to DictUk7.kt, for example "Налаштування", "Зберегти", "Відтворити"). Every other text that has no Ukrainian row shows in English, never in German. Movie and series texts from TMDB are requested in "uk-UA". Devices set to Ukrainian get Ukrainian with "Automatic (device)". The other languages keep their stored choice.
- Marker: `"uk")` in `app/src/main/java/com/ipvio/stream/I18nCore.kt`
- Marker: `I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictUk1, DictUk2, DictUk3, DictUk4, DictUk5, DictUk6, DictUk7)` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Marker: `"uk" -> "uk-UA"` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Test steps (**not device tested**): 1. Settings > Language & region > App language: "Українська" is listed last; choose it. 2. The settings page, the main menu and the words "Filme", "Serien", "Favoriten" read in Ukrainian; a longer text without a row reads in English. 3. Open a movie: the description comes from TMDB in Ukrainian or English, not German. 4. Choose "Automatic (device)" on a device set to Ukrainian: the app starts in Ukrainian. 5. Switch back to German: nothing changed.
- Status: not device tested. 2,361 of 2,383 app texts are translated (DictUk1.kt to DictUk7.kt); the rest are language names and short technical labels that stay as they are, and they show English. The Ukrainian text was drafted by the assistant and needs a native speaker's review.

### B-204 Playlist end date with reminders

- Expected: Settings > Playlists > Edit (the playlist window) has an "End date" block. "+1 Week", "+1 Month", "+1 Year" set the date from today, or extend the set date (an ended date is extended from today). "No date" clears it. For an Xtream login the provider's end date is offered as a button when the playlist page has already read it; it is stored only after "Apply". The date is saved with "Apply" only; Cancel drops it. The date moves with the playlist when its address is changed and is removed with the playlist. It travels with a phone transfer and with the sync backup. A daily background job sends an Android notification when a date is 7 days, 1 day or 0 days away and once after it has passed ("Playlist-Ablauf" channel). Each step is sent once; a new date starts again.
- Marker: `ExpiryEditor(expiry, providerDay) { expiry = it }` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Marker: `if (expiry != expiryOrig) { PlaylistExpiry.set(ctx, url, expiry); PlaylistExpiry.apply(ctx) }` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Marker: `PlaylistExpiry.apply(app)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `PlaylistExpiry.move(c, old, u)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `PlaylistExpiry.get(c, l.url)?.let { o.put("expiry", it) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun checkAll(c: Context)` in `app/src/main/java/com/ipvio/stream/PlaylistExpiry.kt`
- Test steps (**not device tested**): 1. Settings > Playlists > Edit on a playlist: "+1 Week" shows "Ends on <date> (in 7 days)"; "Apply", reopen: the date is still there. 2. "Cancel" after setting a date: no date is kept. 3. Set the date to tomorrow, then run the reminder (Android 13+: allow notifications; or wait for the daily job): a notification "Ends tomorrow" arrives once, not again on the next run. 4. "No date" and "Apply": no notification ever comes for that playlist. 5. Change the address of the playlist (Edit > Server or address): the date stays. 6. Export a phone transfer and import it on another device: the date is there. 7. Xtream login: open the playlist page first, then Edit: "Take the date from the provider" is shown and sets the date only after "Apply". 8. Remove the playlist: no notice remains.
- Status: not device tested. JVM test `PlaylistExpiryLogicTest` (9 tests) passed on the compiler of this session; Gradle not run. Texts translated into all 16 app languages in `DictT210.kt` (drafted by the assistant, native review open).

### B-206 Settings: MDBList key on the API keys page (T-211 phase A)

- Expected: Settings > API keys has a section "MDBList (more ratings)" with a masked key field, "Save MDBList key" and, when a key is stored, "Remove MDBList key". Saving stores the key encrypted in its own file `ipvio_mdblist` (never in `ipvio_keys`), checks it with one call and empties the field. Saving or removing it does not change the TMDB, OMDb or subtitle keys. "Remove keys" (the existing button) also removes the MDBList key. The key is not in the backup file, not in the sync and not on the phone key page. A device without a keystore stores nothing and shows "This device cannot store the key securely. It was not saved."
- Marker: `private const val PREFS = "ipvio_mdblist"` in `app/src/main/java/com/ipvio/stream/MdbListApi.kt`
- Marker: `val enc = Secrets.encrypt(k) ?: return false` in `app/src/main/java/com/ipvio/stream/MdbListApi.kt`
- Marker: `SectionTitle("MDBList (weitere Wertungen)")` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `mdbKey = ""; mdbStatus = ""; MdbListApi.clearKey(ctx)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: see `docs/tasks/T-211-mdblist-integration.md` (phase A, steps 1, 3, 6 and 8).
- Status: not device tested.

### B-207 Detail screen: extra MDBList ratings line (T-211 phase A)

- Expected: with an MDBList key, the detail screen of a movie or series with an IMDb or TMDB ID shows one line below the meta line, e.g. "Metacritic 82 · Letterboxd 4.5 · Trakt 91%". IMDb, Rotten Tomatoes and TMDB values are never taken from MDBList (OMDb and TMDB show them). A second opening within 7 days uses the cache (no new call). Without a key, with a wrong key, without network, on an HTTP error or when the daily limit is reached, no line is shown, no error text, no spinner, and the rest of the screen is unchanged. The cinema preview without buttons and Live TV do not show the line.
- Marker: `if (!trailerVisible && showActions && item.kind != Kind.LIVE) MdbListLine(meta)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `val HIDDEN: Set<String> = setOf("imdb", "tomatoes", "popcorn", "tmdb")` in `app/src/main/java/com/ipvio/stream/MdbListLogic.kt`
- Marker: `const val CACHE_MS = 7L * 24 * 60 * 60 * 1000` in `app/src/main/java/com/ipvio/stream/MdbListLogic.kt`
- Test steps: see `docs/tasks/T-211-mdblist-integration.md` (phase A, steps 2 to 5 and 7).
- Status: not device tested. JVM tests `MdbListLogicTest` 25/25 run with kotlinc 2.0.21 (not Gradle).

### B-208 MDBList lists as categories in Movies and Series (T-211 phase B)

- Expected: with an MDBList key, Settings > API keys shows "MDBList lists" with a field "List address or list ID", "Add list" and, when lists exist, one row per list with "Remove list" and the button "Refresh lists now". A public list address (`mdblist.com/lists/<user>/<list>`, `<user>/<list>`) or a numeric list ID is checked with one call; an unknown list shows "The list was not found.", anything else "This is not an MDBList list address."; at most 10 lists. Each list becomes a category "MDBList · <name>" in Movies and in Series with the titles of the list that are in the playlist (matched by title and year, as the list import), after the Letterboxd, Trakt and MyAnimeList categories. The lists refresh at most once a day after the start-up wait; a failed refresh keeps the last titles. Removing a list removes its category; removing the MDBList key removes all lists. The list references are stored device-wide in `ipvio_mdblist` (not in backups); the matched title IDs are in `ipvio_importedlists` under new keys `MDBList|…` (in backups); existing keys there are unchanged.
- Marker: `const val KEY_PREFIX = "MDBList|"` in `app/src/main/java/com/ipvio/stream/MdbListListsLogic.kt`
- Marker: `const val MAX_LISTS = 10` in `app/src/main/java/com/ipvio/stream/MdbListListsLogic.kt`
- Marker: `for (r in MdbListLists.refs(c)) out.addAll(listIds(c, MdbListListsLogic.storeKey(r)))` in `app/src/main/java/com/ipvio/stream/ListImportApply.kt`
- Marker: `if (l.isNotEmpty()) out[MdbListListsLogic.categoryTitle(r)] = l` in `app/src/main/java/com/ipvio/stream/ListImportApply.kt`
- Marker: `runCatching { MdbListLists.autoRefresh(ctx) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `if (MdbListApi.hasKey) MdbListListsSection(ctx)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `MdbListLists.clearAll(c)` in `app/src/main/java/com/ipvio/stream/MdbListApi.kt`
- Test steps: see `docs/tasks/T-211-mdblist-integration.md` (phase B test steps).
- Status: not device tested. JVM tests `MdbListListsLogicTest` 14/14 run with kotlinc 2.0.21 (not Gradle).

### B-209 Settings: style choice on Design and color (T-212b, issue #300)

- Expected: Settings > "Design and color" opens on the new first tab "Style" with three cards: "IPVIO", "Minimal", "Modern dark". Each card shows the style's background with the user's own colour theme; the current style has a check ("IPVIO" on every install that never picked one). Highlighting a card shows the background and menu position in the preview panel, a one-line description and "Changes: …" with the settings that would change (or "This style is set."); nothing is written on highlight. OK applies the style through the existing settings and shows a toast. A style sets background, menu position, menu "Always with text", start page mode, "Banner changes", "Trailer on the home screen", card picture and "When highlighted"; it never changes the colour theme, animations, display size, fonts, card size, home rows or menu entries. With more than one profile, a line says that home screen settings apply to all profiles. The other tabs keep their content (one position further right).
- Marker: `SettingsTabs(listOf("Stil", "Farbthema", "Hintergrund", "Animationen", "Anzeigegröße", "Bildschirm anpassen", "Schriftart"), "design")` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `AppSettings.applyStyle(ctx, s.id)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `fun applyStyle(c: Context, style: Int)` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `Look.styleIdx = StyleLogic.sanitize(p.getInt(StyleLogic.KEY, StyleLogic.IPVIO))` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `val menuPos = DesignPreview.menuPos ?: SidebarPrefs.pos` in `app/src/main/java/com/ipvio/stream/DesignPreview.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Update over an install with its own colour theme, menu on the right and "Classic" start page: every screen looks as before; Design and color opens on "Style" with "IPVIO" checked; the line under the cards lists what "IPVIO" would change. 2. Highlight "Minimal": the preview shows Graphite; the line lists the changes; press Back: nothing changed. 3. OK on "Minimal": toast, Graphite, Classic start page, still banner, no trailer; the colour theme is unchanged; "This style is set." 4. OK on "Modern dark": menu at the top (preview and app), OLED black, still-image cards, wide preview on highlight; Up from the content reaches the menu on Home, Live TV, Movies, Series and Settings. 5. With a second profile: the profile line appears; switch profile: its background and menu are its own, start page, banner, trailer and card settings follow the device-wide choice. 6. OK on "IPVIO": defaults return, the colour theme stays. 7. "Reset" on Design and color: the style goes back to "IPVIO" (the other settings of the style are reset by their own pages). 8. Other tabs (Color theme, Background, Animations, Display size, Fit screen, Font) work as before.
- Status: not device tested. JVM tests `StyleLogicTest` and `DictT212Test` run with kotlinc 2.0.21 (not Gradle); the Compose code was not compiled here.

### B-210 Home: neutral quick tiles in some styles (T-212c, issue #300)

- Expected: with the style "Minimal" or "Modern dark" (Settings > "Design and color" > "Style"), the home quick tiles (Live TV, Movies, Series, Favorites, My list) use the theme surface fading into the background, with icon, motif and thin line in the colour theme's highlight colour, instead of their own orange, blue, violet, red and teal. Pictures and logos on the tiles stay. With "IPVIO" they look exactly as before. Focus (white frame, 1.04) is the same in every style.
- Marker: `fun tileTone(hue: TileTone): TileTone = if (Look.style.neutralTiles) TileNeutral else hue` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `val tLive = DS.tileTone(DS.TileLive)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Style "IPVIO", "Classic" start page with the tile row shown (Customize home): tiles in their own colours, as before. 2. Pick "Minimal": tiles neutral, icons in the highlight colour of the colour theme. 3. Pick "Modern dark", switch "Tiles" on in Customize home: tiles neutral. 4. Change the colour theme (e.g. "Ocean"): neutral tiles follow its highlight colour. 5. Focus each tile: white frame, OK opens Live TV, Movies, Series, Favorites, My list.
- Status: not device tested. The style flag is covered by `StyleLogicTest` (kotlinc 2.0.21, not Gradle); CI compiles the Compose code.

### B-211 Kicker without accent bar (T-213, finding F3 of the styles plan)

- Expected: the small label above banner and detail titles ("MOVIE", "SERIES", "LIVE", quality) shows only its text, in the colour theme's highlight colour, without the coloured bar in front of it. This holds in every style and on the home banner (Big preview and Classic), the live banner and the detail page. Text size, letter spacing and colour are unchanged, and the title below stays where it was (the label keeps the bar's height).
- Marker: `Box(Modifier.heightIn(min = dpx(24)), contentAlignment = Alignment.CenterStart)` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Home, "Big preview": the label above the banner title has no bar; the title is at the same height as before. 2. "Classic" start page: same. 3. Highlight a live channel on the home screen: "LIVE" label without bar. 4. Open a movie and a series: the "MOVIE" / "SERIES" label has no bar. 5. Repeat 1 with the style "Modern dark".
- Status: not device tested. No JVM test (a pure layout change in a Composable); CI compiles it.

### B-212 IMDb rating as text in the meta line (T-214, finding F4 of the styles plan)

- Expected: wherever the IMDb rating shows, it is text "IMDb 7.4" in the meta line, without the yellow box: the home banner meta line (after a divider), the info on highlighted posters ("Info on the poster"), the expanded card and the episode rows of a series page. Value and "IMDb" prefix are unchanged; the Rotten Tomatoes tomato with percent is unchanged; titles without an IMDb rating still show the TMDB rating with a star (on episode rows as before as a small badge). On a focused episode row the rating text turns brighter like the title.
- Marker: `Text(raw = true, text = "IMDb $it", color = Color.White, fontSize = spx(sp), fontWeight = FontWeight.Bold, maxLines = 1)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `em?.imdb?.let { Text(raw = true, text = "IMDb $it"` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, TV and Fire TV, needs ratings from TMDB/OMDb): 1. Home banner of a movie with an IMDb rating: "IMDb x.x" in the meta line after a divider, no yellow box; the line does not wrap with year, genre, runtime and Rotten Tomatoes. 2. Highlight a poster with "When highlighted: Info on the poster": IMDb as text. 3. Expanded card ("Wide scene image"): IMDb as text. 4. Series page: episode rows show "IMDb x.x" as text next to quality and runtime; focus an episode: the text gets brighter. 5. A title without IMDb rating: star with TMDB rating as before.
- Status: not device tested. No JVM test (Composable layout only); CI compiles it.

### B-213 Accent marks stay visible in every colour theme (T-215, finding F5 of the styles plan)

- Expected: accent marks on the page (the active menu entry's icon and tint, settings tile icons, the check and border of the chosen item in header popups, the outline in the menu and home editors, icons in Live TV, the stripe of notices and the step numbers on the add-playlist screen, loading and progress lines, the selected season and choice borders, the sports selection border, the archive stripe, the top-tab underline) use colour 1 of the colour theme where it stands out at least 3:1 from the background, otherwise colour 2. With IPVIO green nothing changes. With "Slate", "Purple" and on the lighter backgrounds "Vampire" and "Icebox" most themes now show these marks in their brighter colour 2. Buttons and checked boxes filled with colour 1 stay as they are. Player controls and the TV guide are not changed.
- Marker: `fun markRgb(fill: Int, high: Int, bg: Int): Int` in `app/src/main/java/com/ipvio/stream/ThemeMath.kt`
- Marker: `val AccentMark: Color get() = Look.accentMark` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `val ink = if (f) DS.FocusInk else if (active) AccentMark else SidebarInk` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Default colours: sidebar, settings tiles and progress lines look as before. 2. Colour theme "Slate" (Design and color > Color theme): the active sidebar entry and the settings tile icons are clearly visible (see B-216 for the new "Slate" colours). 3. "Purple" on "Deep blue": the marks show in the light purple. 4. "Ocean" on "Icebox": the marks switch to the light blue. 5. Buttons ("Watch now" at rest when filled, checked boxes) keep colour 1. 6. "Custom colours" with a dark colour 1: marks use colour 2.
- Status: not device tested. JVM test `AccentMarkTest` 6/6 run with kotlinc 2.0.21; the preset check in `CoreLogicTest` runs in CI (needs `Look`).

### B-214 Series page: options row only with a choice (T-216, finding F9 of the styles plan)

- Expected: on a series page the row with "Quality", "Language", "Source" and the hint "applies to all episodes" appears only when at least one of the three dropdowns has more than one choice. A series whose episodes have several versions but one quality, one language and one source shows no row and no lonely hint. With a choice the row looks and works as before.
- Marker: `DetailOptionsLogic.showOptionsRow(multi, qualities.size, langs.size, labels.size)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `multi && (qualityCount > 1 || langCount > 1 || sourceCount > 1)` in `app/src/main/java/com/ipvio/stream/DetailOptionsLogic.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. A series with episodes in two qualities: dropdowns and the hint show as before. 2. A series with several versions per episode that all have the same quality, language and source label: no row, no hint; Down from the action row reaches the seasons. 3. A series with one version per episode: no row (as before). 4. No detail page shows "Right = next season · Left = seasons" (finding F10; the text is no longer used in the code).
- Status: not device tested. JVM test `DetailOptionsLogicTest` 3/3 run with kotlinc 2.0.21.

### B-215 Home header keeps room for the genre detection card (T-217, finding F11 of the styles plan)

- Expected: while genres or countries are detected in the background, the card at the top right ("Detecting genres", count and percent) no longer covers the header buttons: the header keeps room for the card, so reload, bell and profile move left and stay visible and reachable with the remote. When detection ends, the header returns to its normal layout. Movies and Series browse pages keep their own room as before.
- Marker: `Spacer(Modifier.width(HeaderRoomLogic.reserveDp(MetaBadgeWidth.value, MetaBadgeEnd.value, dpx(36).value).dp))` in `app/src/main/java/com/ipvio/stream/Header.kt`
- Marker: `(cardWidth + cardEnd + gap - headerEnd).coerceAtLeast(0f)` in `app/src/main/java/com/ipvio/stream/HeaderRoomLogic.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Add or reload a large playlist so genre detection runs (Settings > Genres & categories, automatic genres). 2. Home: the card is at the top right; the reload, bell and profile buttons sit left of it with a small gap and can be focused and opened. 3. When the card disappears, the buttons return to the right edge. 4. With the clock shown and with it hidden: no overlap. 5. Movies > "All movies": as before.
- Status: not device tested. JVM test `HeaderRoomLogicTest` 3/3 run with kotlinc 2.0.21. The overlap was seen in a screenshot of 4 Dec; the current build was not checked on a device before the fix.

### B-216 Colour theme "Slate" in lighter colours (T-215)

- Expected: the colour theme "Slate" (Settings > "Design and color" > "Color theme") uses a lighter grey-blue for colour 1 (#7C8BA1, before #475569) and a softer colour 2 (#B8C2D0, before the almost white #E2E8F0). Buttons and chips filled with colour 1 show dark text instead of white. Accent marks (active menu entry, icons, progress lines) use colour 1 on every background. Highlighted text in colour 2 is clearly darker than the white focus. Users who had chosen "Slate" keep it (same position in the list) and see the new colours; no other theme changes.
- Marker: `AccentPreset("Schiefer", 0x7C8BA1, 0xB8C2D0)` in `app/src/main/java/com/ipvio/stream/Look.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Choose "Slate": the preview and the app use the lighter grey-blue; a filled button (e.g. "Watch now" at rest where it is filled) has dark text. 2. Active menu entry, settings icons and progress lines are clearly visible on "Deep blue", "OLED black" and "Icebox". 3. Highlighted texts (e.g. the kicker, the year in the meta line) are grey-blue and not mistaken for the white focus. 4. An install that had "Slate" before the update still has "Slate" after it.
- Status: not device tested. `AccentMarkTest` 7/7 run with kotlinc 2.0.21; the preset checks in `CoreLogicTest` run in CI.

### B-217 Settings tab bar jumps to the focused tab at once (T-218)

- Expected: on settings pages with tabs side by side (e.g. "Design and color", "Player", "View"), moving Left/Right to a tab that is outside the visible part of the row scrolls the row at once, so the focused tab is always fully visible; there is no slow sliding behind the cursor. The page content below keeps its usual scrolling. Everything else of B-180 stays (one row, back to the chosen tab).
- Marker: `CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec)` in `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Settings > "Design and color": press Right through all tabs to "Font": the row moves with each step at once and "Font" is fully visible. 2. Press Left back to "Style": same. 3. "Player" and "View" pages: same. 4. Down into the page and back up: the chosen tab gets the focus (B-180).
- Status: not device tested. No JVM test (focus scrolling of a Composable); uses the existing `InstantSpec` of the add-playlist screen.

### B-218 Phone remote: API keys under Setup (T-219)

- Expected: on the phone remote page, the Setup tab has a row "API keys". It opens the page for the TMDB, OMDb, OpenSubtitles and SubDL keys with the 4-digit code already filled in (from the remote page). "Send to TV" stores the keys on the TV; empty fields keep the stored key, keys the phone did not send stay as they are. The keys are never shown on the phone. Settings > API keys > "Enter on phone" works as before.
- Marker: `s.onKeys = { keys -> main.post { appCtx?.let { Config.savePhoneKeys(it, keys) } } }` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `var ky=row(L.keys,null,null,function(){location.href='/keys'})` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `fun mergeKeys(stored: Map<String, String>, got: Map<String, String>)` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps (**not device tested**, TV and phone in the same Wi-Fi): 1. Open the phone remote (QR on the TV), enter the code. 2. Setup > "API keys": the page opens, the code field is filled. 3. Paste a TMDB key only, "Send to TV": the phone shows the success message; on the TV, Settings > API keys shows the new TMDB key, OMDb and the subtitle keys are unchanged. 4. Posters and descriptions load (after a restart, as the hint says). 5. Wrong code: the phone shows "Wrong code", nothing changes.
- Status: not device tested. JVM tests: `RemoteLogicTest` 20/20 run with kotlinc 2.0.21; the new `PhoneImportTest` cases need Android classes in their compile path and run in CI.

### B-219 Home banner: reading shade behind the text (T-220)

- Expected: on the home screen and the Movies, Series and Live TV start pages (big preview and classic), a soft shade in the theme's background colour runs from the left edge to about 88 % of the width behind the title, meta line and description of the banner. It is darkest at the left and fades out to the right, so the right part of the picture stays free. Title, year, genre, runtime and description stay readable on bright pictures. While the trailer plays calmly (text faded out), the shade fades out too. The search screen keeps its own darkening.
- Marker: `if (readShade) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - calmFade() }` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `val READ_SHADE: List<Pair<Float, Float>>` in `app/src/main/java/com/ipvio/stream/BillboardLogic.kt`
- Marker: `cinema = !General.homeClassic, readShade = true)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Home with a bright banner picture (e.g. a snowy or daylight scene): title, meta line and description are clearly readable. 2. A dark picture: the banner looks as before at the right, slightly darker at the left. 3. Movies and Series tab banners and "Classic" start page: same. 4. Let the trailer start (calm mode): text and shade fade out together, the trailer is seen as it is. 5. Change the colour background (e.g. "OLED black"): the shade follows it.
- Status: not device tested. JVM test `BillboardLogicTest` 21/21 run with kotlinc 2.0.21; checked in a browser mock with a bright picture.
