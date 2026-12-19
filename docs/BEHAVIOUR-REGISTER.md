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

### B-002b Movies and Series: the open subgroup is remembered

- Expected (T-329, T-344): in Categories, a group with subgroups (for example EN, then Comedy) is opened, and a title is opened from the list. Back returns to the same subgroup, not to the parent group, and the focus lands on the last selected title (not the sidebar, also in database mode). A subgroup left with Back stays left (the parent group shows). Works for Movies and Series.
- Marker: `CatFolderMemoryLogic.folderToRestore` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps: Movies > Categories > a group with subgroups > a subgroup. Open a title, press Back: the subgroup is shown with the title focused. Repeat in Series. Back to the group, open another group and subgroup, open a title, Back: that last subgroup is shown.
- Status: not device tested.

### B-397 Detail page: Back while the trailer plays stops the trailer (T-345)

- Expected: on the detail page, while a trailer plays, Back does what "Trailer stoppen" does: the trailer stops and the detail page stays with its buttons. A second Back leaves the page as before. Back on a detail page without a playing trailer leaves as before.
- Marker: `BackHandler(enabled = !embedded && trailerVisible && !trailerPaused) { trailerPaused = true }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Detail page of a title with a trailer, trailer plays. Press Back: the trailer stops, the page stays, the button reads "Trailer weiter". 2. Press Back again: the detail page closes. 3. Press "Trailer stoppen" then Back: the page closes at once.
- Status: not device tested. Compose change, no JVM test possible.

### B-401 Resume: the language chosen on the detail page is played (T-346, issue #389)

- Expected: on the detail page the "Sprache" pill chooses the source of that language. The language also replaces the audio track remembered for this title in the player, so "Fortsetzen" plays the language chosen last. Subtitles remembered for the title stay as they were. "Automatisch" changes nothing.
- Marker: `fun withAudio(old: Pair<String?, String?>?, audio: String)` in `app/src/main/java/com/ipvio/stream/PlaybackLogic.kt`
- Marker: `chosen?.let { c -> TrackMemory.setAudio(ctx, item.id, c) }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, Fire TV, tablet, phone): 1. Play a title in language A, switch to language B in the player. 2. Leave, open the title, set "Sprache" to A, press "Fortsetzen": playback is in A. 3. Set "Sprache" to B and resume: B. 4. Subtitles chosen earlier for the title are still on or off as before.
- Status: not device tested. JVM test `PlaybackLogicTest` (3 new asserts) written, not run here.

### B-398 Home: a thin progress line while a playlist reloads (T-347, issue #387)

- Expected: while a playlist reload runs and the list stays on Home, a thin line (3 dp) at the top shows the progress: the share of the bytes read against the size the server reports; without a size a short part is filled. It disappears when the load ends. With no list on screen the full loading screen is shown as before.
- Marker: `if (all.isNotEmpty()) HomeReloadBar(Modifier.align(Alignment.TopCenter))` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `fun HomeReloadBar(modifier: Modifier = Modifier) {` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Test steps (**not device tested**, Fire TV, phone): 1. With a list on Home, Settings > Playlists > "Reload": the thin line at the top appears and grows; it disappears at the end. 2. The Home rows do not move and the focus stays. 3. Without a list (first load) the loading screen appears as before.
- Status: not device tested. The fraction logic is the existing `ReloadStatusLogic` (JVM tested before).

### B-399 Bell: new episodes of favorite series are found also for series never opened (T-348, issue #333)

- Expected: a favorite series (Xtream or Stalker) that was never opened is checked too. When a new episode appears after a playlist load, the bell at the top right shows a notice and a system notification is sent (as before). The first check of a series only sets its episode count and gives no notice. A series whose episodes cannot be read right now keeps its last count and its notice.
- Marker: `suspend fun checkLoading(c: Context, favSeries: List<Item>) {` in `app/src/main/java/com/ipvio/stream/NewEpisodes.kt`
- Marker: `NewEpisodes.checkLoading(ctx, Library.favs.mapNotNull { byId[it] }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, Xtream playlist, Android TV): 1. Add four series to favorites and do not open them. 2. Start the app and wait until the list is loaded. 3. Next day or after the provider adds an episode: reload the playlist; the bell shows a notice for the series whose count rose. 4. Open the series: the notice is removed. 5. Diagnostics shows no error for these series.
- Status: not device tested. The counting logic `NewEpisodeLogic.detect` is unchanged and already JVM tested; the loading and the Home effect are unverified.

### B-402 Home: quick menu on title cards (Menu key or long OK) with favorite, my list and seen (T-351)

- Expected: on the Home screen, a title card in a row opens a small menu with the Menu key or a long OK (on touch: a long press). The menu has three entries: the favorite ("Zu Favoriten hinzufügen" or "Aus Favoriten entfernen"), my list ("Meine Liste" or "In Meiner Liste") and seen ("Als gesehen markieren" or "Als ungesehen markieren" for a movie; "Serie gesehen" or "Serie zurücksetzen" for a series, which loads its episodes first if needed). Marking a movie as not seen does not change its resume point beyond removing "Continue" when it is marked seen. A short OK still opens the title. Before this change, a long OK on these cards did nothing. Only the Home rows use the menu; Favorites keep their own move menu.
- Marker: `fun HomeQuickMenu(item: Item, onClose: () -> Unit)` in `app/src/main/java/com/ipvio/stream/HomeQuickMenu.kt`
- Marker: `style == CARD_LAND -> LandscapeCard(it, track.width(g.land).restoreFocus(it.id).then(fr), quick = true)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `expand = false, quick = true) { onOpen(it) }` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. On Home, move to a title in a row and press the Menu key: the menu opens with three entries. 2. Choose "Zu Favoriten hinzufügen": the title appears in Favorites. Open the menu again: it now says "Aus Favoriten entfernen". 3. Choose "Meine Liste": the title appears in "Meine Liste" on the detail page. 4. Long OK on another title: the same menu opens; a short OK still opens the title. 5. Choose "Als gesehen markieren" on a movie: it shows as seen on its detail page. 6. Series: "Serie gesehen" marks all episodes of a series that was never opened. 7. Phone or tablet: a long press on a title card opens the same menu.
- Status: not device tested. Compose change; the label logic has a JVM test (`HomeQuickLogicTest`). Not run: Gradle.

### B-400 Detail page: the trailer plays only while the cursor is still (T-349)

- Expected: on the detail page the trailer behind the header starts only when no key was pressed for 3 seconds. While the cursor moves (any key, or a held arrow), a trailer that plays stops within about a quarter second and starts again after 3 seconds of rest. "Trailer stoppen" and Back keep working as before (B-392 / T-345).
- Marker: `val previewActive = trailerAuto && !trailerPaused && cursorStill && (if (touchInput) headerTop else heroFocused)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `LaunchedEffect(Unit) { while (true) { delay(250); cursorStill = Calm.isCalm(CalmLogic.QUIET_MS) } }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Open a movie with a trailer, do not press anything: the trailer starts after about 5 seconds. 2. Press Down once: the trailer stops at once. 3. Hold Down or Left/Right: no trailer while the key is held. 4. Stop: after 3 seconds the trailer starts again. 5. "Trailer stoppen" still stops it and stays stopped.
- Status: not device tested. Compose change, no JVM test possible.

### B-002c Movies and Series: category search

- Expected (T-330): in Categories, the magnifier (first button) opens a search field "Search category" at the top, not the global search. Typing filters groups and subgroups by name, case-insensitive; titles are not searched. A group stays when one of its subgroup names matches. Back closes the search and shows the Categories screen again. The global search stays on Home and in the main menu.
- Marker: `CatSearchLogic.filter` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps: Movies > Categories > magnifier: the field "Search category" appears. Type "Comedy": matching groups and subgroups remain. Open one, then Back. Press Back with the search open: the full list returns. Repeat in Series. Home search still opens the global search.
- Status: not device tested.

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
  Titles without any id stay as they are. Series: see B-241 (the id reaches the series item, but the merge of series is not done yet). The merge now also runs in the lists of B-038 (B-240, T-227a).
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
- Marker: `val liveMoveKeys = layout.moveKeys` in `app/src/main/java/com/ipvio/stream/LiveTab.kt` (moved by T-264, B-279: the same list, now built in `LiveCatLayoutLogic`)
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

### B-403 Diagnostics log: one day at most, repeated lines counted (T-352)

- Expected: Settings > Diagnostics > Log (and the copy sent to the phone) keeps the messages of the last 24 hours and at most 300 lines. The same message written again right after itself is one line with a counter, "text (×12)", with the time of the newest repeat. Other messages are unchanged. The log stays in memory only and is still empty after an app restart.
- Marker: `const val MAX_AGE_MS = 24L * 60 * 60 * 1000` in `app/src/main/java/com/ipvio/stream/DiagLogic.kt`
- Marker: `fun append(list: List<Pair<Long, String>>, at: Long, msg: String, max: Int = MAX): List<Pair<Long, String>> {` in `app/src/main/java/com/ipvio/stream/DiagLogic.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Open Settings > Diagnostics > Log after a playlist load: the lines are there, the same line repeated is shown once with (×n). 2. Press "Open on phone" and check the same lines on the phone.
- Status: not device tested. JVM tests `DiagLogicTest` (including the day limit and the counter) not run here.

### B-404 Sidebar in Arabic and Hebrew: dimming and edge line on the bar's own side (T-353)

- Expected: in Arabic and Hebrew the sidebar sits at the right edge. When it is open over the content ("icons only" mode), the dark shade lies behind the bar on the right, and the edge line is on its left side toward the content. The content next to the bar is not covered by the dark shade in an unreadable way. English, German and the other languages are unchanged (the left-side bar keeps its shade and line).
- Marker: `fun sideOnRight(barRight: Boolean, rtl: Boolean): Boolean = if (rtl) !barRight else barRight` in `app/src/main/java/com/ipvio/stream/SidebarWidthLogic.kt`
- Marker: `val physRight = SidebarWidthLogic.sideOnRight(right, SidebarWidthLogic.isRtl(Lang.code()))` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Settings > Language: set Arabic. Settings > View: "Icons only". Move Left into the sidebar so it opens: the sidebar is on the right, the dark shade is behind it on the right side, and the settings text on the left is readable up to the bar. 2. Same with Hebrew. 3. Set English: the bar on the left and its shade are as before.
- Status: not device tested. JVM test `SidebarWidthLogicTest` 8/8 run with the bundled Kotlin 2.0.21 compiler (Sidebar.kt itself not compiled here).

### B-405 API keys: MDBList key with the other keys, also from the phone (T-354)

- Expected: Settings > API keys has no separate "Save MDBList key" button. The MDBList key field is saved by the bottom button "Save and check", together with the other keys; an empty field keeps the stored key. The phone key page (/keys) has an "MDBList" field next to the other keys; a key sent from the phone is stored at once (encrypted, in its own store, never in the other keys) and the TV field stays empty. "Remove keys" still removes the MDBList key.
- Marker: `val mdbSaved = mdbTyped.isEmpty() || MdbListApi.saveKey(ctx, mdbTyped)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `"sd", "mdb")` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `<h2>MDBList</h2><input name="mdb"` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps (**not device tested**): 1. TV: Settings > API keys: no "Save MDBList key" button; type an MDBList key and press "Save and check": the status shows "Key valid" and "An MDBList key is saved". 2. Phone: open the API keys page (code from the TV), the MDBList field is there; send a key: the TV shows "An MDBList key is saved" and the detail page of a title shows the extra ratings. 3. Remove keys: the MDBList key is gone.
- Status: not device tested. JVM tests `PhoneImportTest` (2 new cases) written; not run here (the file needs the Android-free parts of MdbListLogic, not compiled in this container).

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
- Marker: `if (event.action == android.view.KeyEvent.ACTION_DOWN) { Calm.onKey(); StartKeys.onKey(event.keyCode) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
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

- Expected: rows, "Popular", genres, Top lists, "All", categories and search show a movie or series once, in the app language when it exists. The other languages are on the detail page ("Source" for movies, "Language" for series); the Movies/Series language filter shows the version in the chosen language. Playback never switches the language by itself. Since T-227a titles with the same provider TMDB id are merged under different names too (B-240).
- Marker: `val movies = mergeMovies(PrivateCats.filter(moviesAll))` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt` (movie title and year key since T-240, B-259)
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
- Marker: `if (timeOk && slotMatches(kind, keys, s, diff))` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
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

- Expected: a channel card of the home "Live TV" row shows LIVE, the channel name, the show running now with time and progress and the next show in the big preview. After 1.5 s of rest the channel plays without sound in the big picture. The preview ends when the focus leaves the channel, when a page opens over the home screen, when the app goes to the background and before the full player starts. No preview with "Weak device". T-342b (b3): with the handover switch on (release default) the preview is built like the main player (same sources and retry policy; a channel that did not preview before may now preview) and OK on the previewing channel keeps its picture running (B-394); the preview itself looks and sounds the same (no sound, 720p, small buffer).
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
- Touch (T-224d, B-230): on phone and tablet the calm mode is off; the trailer plays but nothing fades out.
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
- Marker: `CatalogProbe.live(cat, if (waitedTest > 0) null else live)` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `if (!CatalogLiveLogic.fits(n, rt.maxMemory(), used())) return null` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Marker: `Catalog.report(c, key(url), force = true, live = ref)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108d device test steps".
- Status: not device tested.

### B-050 Browse pages from the playlist database in the test build only (T-108e, first part)

- Expected: the release app's Browse view ("All movies", "Newly added", a provider category) works exactly as before (old path). In the test build, Browse lists of a provider category or a whole kind in the orders "Newly added", "A–Z", "Z–A" and "Playlist" come from the database: the same titles in the same order and the same count as the old path, the first screen without placeholders, the remembered title is focused again when coming back from the detail page, series cards show seasons and episodes, and holding a direction key shows no placeholders at normal key repeat. Before the list is shown the test build compares it with the old path; any difference writes "Browse database check: … same as list: no (position N), old path used" and the old list is shown. Filters and sorts the database cannot give (rating, year, genre, country, language, source, popularity, rating and year sorts, parental control, hidden broken titles, ignored or private categories, several playlists, a sublist, a portal) keep the old path ("Browse database: old path (…)"). Numbers only in the log.
- Marker: `val browse: Boolean get() = write && BROWSE_IN_TEST_BUILD` in `app/src/main/java/com/ipvio/stream/CatalogDb.kt`
- Marker: `Diag.note(BrowseDbLogic.checkLine(ids.size, diff, full))` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Marker: `LaunchedEffect(paged, readRange) { paged?.want(readRange.first, readRange.last) }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `if (paged != null && paged.at(idx) == null)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Test steps: see `docs/tasks/T-108-playlist-database.md`, section "T-108e device test steps".
- Status: not device tested.

### B-051 Database mode: a playlist too big for memory loads without the language question (T-108f)

- Expected: a playlist whose shown languages do not fit the memory budget loads completely: no forced language question and no "The chosen content is too big for this device's memory" message. All titles go into the playlist database; memory keeps every live channel, the newest movies and series up to half of the budget, and every title in favorites, My list, history, resume points and imported lists. Settings > Diagnostics shows "Database mode: N live, N movies, N series; N titles in memory (…), N only in the database". A playlist that fits is loaded exactly as before (memory mode). A language question the user asks for still appears. Too little free storage for the database gives the existing "not enough free storage" message. Any failure of the database mode loads the playlist on the old path (old behaviour, old messages). The test build uses the database mode for every playlist.
- Marker: `var useDb = dbAllowed && (dbNow || stillTooBig ||` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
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

- Expected: in the database mode "Top rated · Movies/Series" and "Top 10 today" are built from the whole playlist (in the background, a few seconds after Home appears), the row of similar titles after watching something, the similar titles on the detail page and the person pages find titles of the whole playlist, the Trakt sync and list imports match the whole playlist, and the phone remote searches, lists categories and starts titles of the whole playlist. Automatic genres of a list up to 60,000 movies and series come from the in-memory list; above that the detection runs for a bounded target (B-297) and the genres are built from the database (B-298). "Newly added", the first provider category rows and the big preview stay on the titles in memory. In the memory mode nothing changes.
- Marker: `val dbLists by produceState(HomeDb.cached(data), data) {` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `homeSafe((DbMatch.matches(c.similar, 40) ?: LibMatch.matches(PlaylistStore.channels, c.similar, 40)).filter` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val find: (Ref) -> Item? = DbMatch.finder() ?: LibMatch.indexFor(all).let { idx -> { r: Ref -> idx.find(r) } }` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Marker: `val hits = DbMatch.hits(c) ?: { rows: List<ListImportLogic.Row> -> ListImportLogic.hitsChunks(rows, sequenceOf(items)) }` in `app/src/main/java/com/ipvio/stream/TraktSync.kt`
- Marker: `val db = appCtx?.let { runCatching { SearchDb.find(it, text) }.getOrNull() }` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `val items = ClassifierLogic.target(` in `app/src/main/java/com/ipvio/stream/Store.kt`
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
- Marker: `private fun windowBudget(): Long = windowBudgetFor(langBytes, shownHidden)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (CatalogModeLogic.showAfterLoad(sig(list) == before, usedCache, b.hidden == shownHidden, (b.db != null) == (dbKey != null), slimmed == u))` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: test build with the large list, data cleared; add the playlist and wait until the guide is loaded (the guide line on the Diagnostics page shows the loaded channels); reload the playlist. Log: "memory keeps N titles … while the playlist is read again", no "window at its minimum, load stopped", no "load failed", then "window of N titles read from the new database" (ideally without "quarter budget"; when it says "quarter budget", about 30 s later with the remote untouched the log shows "whole window read again, N titles in memory (before M)" and Movies and Series show as many titles as after the first load; a reload started in that minute starts at once). If "TV guide freed from memory while reading" appears, Live TV shows the guide again after the reload; the Diagnostics page shows the full channel count within 5 min ("stored copy read again after memory got free" with the full count when the first read was short; "still read only in part after N tries" means it did not come back). Cancel a second reload halfway: the stored list and the guide come back.
- Status: automatic device test (T-110) PASS on 13945ae, 2026-12-04 (reload, cancel, restart; guide complete). Screens not device tested by hand.

### B-063 Automatic device test: test build only (T-110)

- Expected: the release app ignores the start extra `autotest` and never loads a playlist by itself. The test build runs the T-108 sequence only when started by `tools/device-test/t108-autotest.sh`, and reads the playlist address only from its private file, which it deletes at once.
- Marker: `if (!TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)) return` in `app/src/main/java/com/ipvio/stream/AutoTest.kt` (T-318a: debug and bench builds)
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
- Marker: `val spinP = rememberLoopPhase(12000, stepMs = LoopAnimLogic.BAR_STEP_MS)` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `BrandMark(Modifier.size(96.dp).graphicsLayer { rotationZ = if (moving) spinP.value * 360f else 0f })` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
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
- Marker: `internal fun ModeTab(` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt` (internal since T-275f: also the choice pills of the Discover picker; look unchanged)
- Test steps (**not device tested**, Fire TV): 1. First start (no playlist): step 1 shows, focus on "Enter manually", QR on the right is readable from the sofa; the phone page opens from the QR and sends a login: loading starts. 2. OK on "Enter manually": step 2; M3U, Xtream and Stalker each show only their fields; the chosen mode has a dot. 3. Xtream: "Advanced" shows the user agent, "+ Backup-Server" and its hint; "Add" with a wrong login shows the error under the fields. 4. Back in step 2: step 1, not the home screen; Back in step 1 does nothing (no playlist yet). 5. Add a playlist, then Settings > Playlists > add another: step 1 shows "Cancel"; Back and Cancel return to the app. 6. Kill the app while a list loads, reopen: step 2 with the fields filled in, loading resumes. 7. "Restore a backup" and "Continue without playlist" work as before. 8. Compare the text size with the old build: hints and notice are larger.
- Also (T-140, maintainer decision): the "Check for updates" card of the first start is gone, so nothing covers the QR code or the phone code on step 1. All buttons of the TV screen have one size and the phone card starts at the same height as the left column. Test step: first start without a playlist: no card appears over the phone code; Settings still has "Check for updates automatically".
- Also (T-140, maintainer request): step 2 keeps the phone card on the right and shows all fields in one column; the eye inside the password field toggles the password (focusable, white round fill); "Advanced" turns into "Simple" while the expert fields are open; Stalker serial number and device IDs sit behind "Advanced". On a device without a file picker, "Restore backup from another device" and "File from device" open a window with the QR code and address of the phone page; the phone main page then links to "Upload backup" (`/restore`, a page that only restores, with the code from the TV; no download of a backup on this screen).
- Marker: `"GET /restore" -> if (restore != null)` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `internal fun EyeToggle(` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Step 2, Xtream: the eye at the right end of the password field shows and hides the password; Right from the field reaches the eye. 2. "Advanced" opens fields and the button reads "Simple"; "Simple" closes them. 3. Stalker: serial number and device IDs only under "Advanced". 4. Step 1, "Restore backup from another device": a window with a QR code; scan it, the phone page shows "Upload backup"; choose a backup JSON, enter the code from the TV: the app restarts with the data. 5. The same with "File from device" (M3U mode): upload a playlist file from the phone. 6. Without Wi-Fi the error text about the missing connection shows instead of the window.
- Also (T-140, maintainer pick "D" of the button drafts): on the TV Add playlist screen all buttons are `ListButton` rows (dark row, label left, arrow right, minimum height 52 dp). The main action ("Enter manually" in step 1, "Add" in step 2) is filled with the accent colour; focused, it keeps its fill and gets a white ring. All other buttons turn white with dark text when focused. Step 2: "Add" stands alone full width, "Advanced" / "Simple" and "Back" sit side by side below it, "Choose languages" below that when offered.
- Marker: `fun ListButton(` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Test steps (**not device tested**, Fire TV): 1. Step 1: "Enter manually" is green, the other rows dark with an arrow, all the same height and width. 2. Move focus over the rows: a dark row turns white; "Enter manually" stays green with a white ring. 3. Step 2: the three modes are equal thirds, no text cut off; "Add" is green and full width; "Advanced" and "Back" below it side by side. 4. Long labels ("Restore backup from another device") wrap inside the row instead of being cut.

- Also (T-224c): on tablet and phone the screen is no longer drawn smaller and its button rows wrap; see B-229.

### B-100 Loading screen: more readable, no quotes or sayings (T-140)

- Expected: the loading screen keeps its calm centred layout (turning emblem, wordmark, status text, counts, progress bar). Texts are larger and brighter (status text and counts 15 sp or more, hints and the footer line clearly readable), the progress bar is wider and thicker. The quotes (from 5 minutes) and sayings (from 10 minutes) no longer appear, however long the load takes. From 15 minutes the hint about the language selection still appears with two list buttons ("Choose languages" main action, "Keep waiting"). Removal approved by the maintainer.
- Marker: `val showHint = LoadFun.stage(elapsed) >= 3 && !hintClosed && !PlaylistStore.askRequested` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `ListButton("Sprachen wählen", Modifier.weight(1f).focusRequester(first), primary = true, center = true)` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Test steps (**not device tested**, Fire TV): 1. Start a playlist load: the text is easy to read from the sofa, the bar is clearly visible. 2. Let a slow load run past 5 and 10 minutes: no quote or saying appears. 3. Past 15 minutes: the language hint shows two rows side by side; OK on "Choose languages" opens the picker, "Keep waiting" closes the hint. 4. Back twice cancels within a second or two, also while the counts of an Xtream login are still loading (reported: nothing happened); the Add playlist screen comes back with the message that loading was cancelled.
- Marker: `runCatching { client.dispatcher.cancelAll() }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`

- Also (T-224c): on tablet and phone the loading screen has a "Cancel" button and scrolls; see B-229.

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

### B-269 Changes found in protected player files and in Add playlist (recorded after the fact, 8 Dec 2026)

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
- Marker: `HubTab(t, tab == i, if (SportFilterLogic.usesBar(tab)` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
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

- Expected: the Categories screen has a round search button with the search icon as the first item of its pill row. OK on it opens the category search (changed by T-330, see B-002c); before T-330 it opened the global search. Left/Right and Up/Down reach it like the other pills. The icon has no text, so it is not translated.
- Marker: `SearchIconPill { searching = true }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Movies > Categories: the search button is the first item of the pill row. 2. Move to it with Left from the first pill and press OK: the field "Search category" opens. 3. Back returns to the full categories list. 4. Same on Series and on Live TV categories (if shown there).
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

- Expected: with the controls hidden, the clock (own settings) and the end time (own settings: switch, corner, opacity, size, background; default bottom right) show on the picture, each only when its switch is on. In the same corner they stack in one column, clock first. The control-bar line "Endet um" is unchanged The "Ends at" text in front of the end time can be switched off (T-258, row "End time: text" under "Endzeit im Bild"): then only the time shows. Default on. All end-time texts (picture, control bar, settings) are translated (T-258).
- Marker: `fun BoxScope.POverlays(` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `fun stacked(` in `app/src/main/java/com/ipvio/stream/ClockLayoutLogic.kt`
- Marker: `14 -> openPanel(Panel.ENDOV, Panel.MENU)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `"endov_on"` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `fun endTimeText(` in `app/src/main/java/com/ipvio/stream/ClockLayoutLogic.kt`
- Marker: `"endov_label"` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `fun loadT258Texts(` in `app/src/main/java/com/ipvio/stream/DictT258.kt`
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
- Marker: `NonIdrHlsMediaSourceFactory(` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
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

- Expected: the red, green, yellow and blue keys have no function at first. Each key gets one binding on press and one on hold (longer than 0.6 s). Bindings: Last channel, Continue watching, Favorites, My list, History, TV guide, Live TV, Movies, Series, Start page, Sports, Mute, Phone remote, Surprise me (a random movie of the list, with the same filters), None, and with an argument: one channel (quick channel key), the movie or series categories page, or one category of Live TV, movies or series. They are set on the phone (Setup > Color keys: per colour "Press" and "Hold", then the action, "A channel …" with a channel search, "Movie categories", "Series categories" or "A category …") (the Settings > General "Color keys" section was removed in T-332). Pressing an empty key on the phone shows a sheet "This key has no function yet." with "Assign now" (opens the choice for that key) and "Close"; nothing is sent to the TV. The phone's keys show the press binding ("Not set" when empty) and "Hold: …". The same binding runs from a TV remote with colour keys; an empty key there is passed on as before. Last channel zaps back in the player on a live channel (like the 0 key) and starts the last watched channel elsewhere. Press and hold never both run. Stored as one new key `colour_keys` in `ipvio_general` (one slot per line) and included in the backup.
- Marker: `val colour = RemoteNav.colourOf(event.keyCode)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `ColourKeyLogic.Action.CATEGORY -> {` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `fun setColourKey(c: Context, slot: Int, b: ColourKeyLogic.Binding) {` in `app/src/main/java/com/ipvio/stream/General.kt`
- Marker: `colourKeys = ColourKeyLogic.parse(p.getString("colour_keys", null))` in `app/src/main/java/com/ipvio/stream/General.kt`
- Marker: `"ckset" -> {` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `function unset(k,hold)` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `LaunchedEffect(AppNav.liveSel)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps (**not device tested**): 1. New install or no stored choice: all four keys on the phone read "Not set". 2. Tap red on the phone: the sheet appears; "Assign now" opens "Red · Press"; pick "A channel …", search a channel and pick it: the red key shows the channel name; tap red: the channel plays on the TV. 3. Set green hold = "A category …" > Movies > a category: holding green opens that category on the TV. 4. Set yellow press = Live TV category "Sport": the Live TV tab opens with that category selected. 5. Set blue press = "Series categories": the series categories page opens. 6. (Removed in T-332: the Settings > General section no longer exists.) 7. Remote with colour keys (Android TV / Google TV): same results as on the phone; an empty key does nothing special. 8. Backup, change a key, restore: the stored bindings come back.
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
- Marker: `tabBarEntersChosen(requestedFocusDirection` in `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`   // markers updated: commit 27d5d8bc removed focusGroup() and the second returnLevel()
- Test steps: Settings > Player: all six tabs are in one row; Right from the first tab reaches the last one, the row scrolls. Open "Extra picture", go down into its settings, press Up: the focus is on "Extra picture", not on the tab above the focused row ("Clock on screen"). Same on Storage, Design and Color, Genres and Categories, Sports Hub. Settings > View: open "Cards", go down to "Start live preview", press Up: the focus is on "Cards", not on "Sidebar"; same from "Categories". View page (tabs switch on focus) still switches when you move along the tabs.
- Status (T-225): the return to the open tab never worked before T-225 (the row was no focus group, so Compose ignored `onEnter`; found by `.claude/scripts/focus-check.py`). Fixed, **not device tested**.
### B-177 Phone remote: colour key popup on a plain press (T-165)
### B-270 Phone remote: colour key popup on a plain press (T-165)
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

### B-380 Subtitle search list: the subtitle names are smaller than before (T-325, issue #223)

- Expected: in Player > Subtitles > search results, every name is drawn at 15 sp (before 17 sp, the same as the rest of the player menu). The download count and the provider stay on the right as before, the list order is unchanged, and the row under the cursor is still white with dark text. Other player menus keep 17 sp.
- Marker: `nameSize: TextUnit = 17.sp` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `nameSize = 15.sp` in `app/src/main/java/com/ipvio/stream/SubSearchUi.kt`
- Test steps (**not device tested**, Fire TV or Android TV): 1. Play a film, open the subtitle menu and start a search with a valid key. 2. Compare the names with a Movies or Settings row: the subtitle names are visibly smaller, the download count (for example "↓1.2k") stays readable. 3. Move the focus over the rows: the focused row turns white with dark text. 4. OK on a result still loads the subtitle.
- Status: not device tested. No JVM test: the size is a Compose parameter; the marker check confirms the value is set.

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

### B-271 Playlist end date with reminders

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

- Expected (T-354): see B-405. Section "MDBList (more ratings)" with a masked key field; the key is saved with "Save and check" at the bottom (not a separate button); "Remove MDBList key" appears when a key is stored. Storage, checks and removal as described in T-211.
- Marker: `private const val PREFS = "ipvio_mdblist"` in `app/src/main/java/com/ipvio/stream/MdbListApi.kt`
- Marker: `val enc = Secrets.encrypt(k) ?: return false` in `app/src/main/java/com/ipvio/stream/MdbListApi.kt`
- Marker: `SectionTitle("MDBList (weitere Wertungen)")` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `mdbKey = ""; mdbStatus = ""; MdbListApi.clearKey(ctx)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps: see `docs/tasks/T-211-mdblist-integration.md` (phase A, steps 1, 3, 6 and 8).
- Status: not device tested.

### B-207 Detail screen: extra MDBList ratings line (T-211 phase A)

- Expected: with an MDBList key, the detail screen of a movie or series with an IMDb or TMDB ID shows the MDBList ratings in the IMDb and Rotten Tomatoes row (since T-240, see B-258), e.g. "Metacritic 82 Letterboxd 4.5 Trakt 91%". IMDb, Rotten Tomatoes and TMDB values are never taken from MDBList (OMDb and TMDB show them). A second opening within 7 days uses the cache (no new call). Without a key, with a wrong key, without network, on an HTTP error or when the daily limit is reached, no line is shown, no error text, no spinner, and the rest of the screen is unchanged. The cinema preview without buttons and Live TV do not show the line.
- Marker: `val mdbChips = MdbListLogic.chips(rememberMdbRatings(meta, enabled = showActions && item.kind != Kind.LIVE && !trailerVisible))` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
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
- Marker: `val ink = if (f) DS.FocusInk else if (active) AccentMark else if (dimmed)` in `app/src/main/java/com/ipvio/stream/Sidebar.kt` (T-275e added the dimmed Discover entry after `active`; the active entry still uses `AccentMark`)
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

- Expected (T-326a): on the phone remote page, the Setup tab has a row "API keys". It opens a page that asks only for the 4-digit code shown on the TV; the keys form for the TMDB, OMDb, OpenSubtitles and SubDL keys appears only after the code is typed (the code is not pre-filled from the browser). A wrong code shows "Wrong code" and no form; five wrong codes lock the page for one minute. "Send to TV" stores the keys on the TV; empty fields keep the stored key, keys the phone did not send stay as they are. The keys are never shown on the phone. Settings > API keys > "Enter on phone" works as before.
- Marker: `s.onKeys = { keys -> main.post { appCtx?.let { Config.savePhoneKeys(it, keys) } } }` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `var ky=row(L.keys,null,null,function(){location.href='/keys'})` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `"POST /keys/open" -> {` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `fun keysLoginPage(li: Int): String =` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `fun mergeKeys(stored: Map<String, String>, got: Map<String, String>)` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps (**not device tested**, TV and phone in the same Wi-Fi): 1. Open the phone remote (QR on the TV), enter the code. 2. Setup > "API keys": the page opens and shows only the code field, no key fields (T-326a). 3. Type the code: the keys form appears. 4. Paste a TMDB key only, "Send to TV": the phone shows the success message; on the TV, Settings > API keys shows the new TMDB key, OMDb and the subtitle keys are unchanged. 5. Posters and descriptions load (after a restart, as the hint says). 6. Wrong code (five times): the phone shows "Wrong code", then the page is locked for one minute; nothing changes.
- Status: not device tested. JVM tests: `RemoteLogicTest` 20/20 run with kotlinc 2.0.21; the new `PhoneImportTest` cases need Android classes in their compile path and run in CI.

### B-219 Home banner: reading shade behind the text (T-220)

- Expected: on the home screen and the Movies, Series and Live TV start pages (big preview and classic), a soft shade in the theme's background colour runs from the left edge to about 88 % of the width behind the title, meta line and description of the banner. It is darkest at the left and fades out to the right, so the right part of the picture stays free. Title, year, genre, runtime and description stay readable on bright pictures. While the trailer plays calmly (text faded out), the shade fades out too. The search screen keeps its own darkening.
- Marker: `if (readShade && !BbSwitch.off(BillboardPerfLogic.NO_READ_SHADE)) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - calmFade() }` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `val READ_SHADE: List<Pair<Float, Float>>` in `app/src/main/java/com/ipvio/stream/BillboardLogic.kt`
- Marker: `cinema = !General.homeClassic, readShade = true)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Home with a bright banner picture (e.g. a snowy or daylight scene): title, meta line and description are clearly readable. 2. A dark picture: the banner looks as before at the right, slightly darker at the left. 3. Movies and Series tab banners and "Classic" start page: same. 4. Let the trailer start (calm mode): text and shade fade out together, the trailer is seen as it is. 5. Change the colour background (e.g. "OLED black"): the shade follows it.
- Status: not device tested. JVM test `BillboardLogicTest` 21/21 run with kotlinc 2.0.21; checked in a browser mock with a bright picture.

### B-228 Phone and tablet: full screen with swipe-back bars, camera cut-out padded (T-224b)

- Expected: on phone and tablet the app runs full screen. Status and navigation bars are hidden; a swipe from the screen edge shows them for a moment and they hide again by themselves. They are hidden again after an app switch, standby, a dialog or the keyboard (on resume and on window focus). The window reaches into the camera cut-out and the app pads its content by the cut-out, so no text or button sits under the camera. TV and Fire TV: no change (no hidden bars, no padding).
- Marker: `fun applySystemBars(a: Activity)` in `app/src/main/java/com/ipvio/stream/MobilePrefs.kt`
- Marker: `ctl.hide(WindowInsetsCompat.Type.systemBars())` in `app/src/main/java/com/ipvio/stream/MobilePrefs.kt`
- Marker: `windowInsetsPadding(WindowInsets.displayCutout)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `if (hasFocus) MobilePrefs.applySystemBars(this)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `fun immersive(c: SizeClass): Boolean` in `app/src/main/java/com/ipvio/stream/SystemBarsLogic.kt`
- Test steps (**not device tested**, phone in landscape, then TV): 1. Start the app: no status bar and no navigation bar; header clock, profile and bell are fully visible. 2. Swipe from the top edge: the status bar shows for a moment and hides again. Same from the bottom or side edge for the navigation bar (3-button mode). 3. On a phone with a camera hole or notch, rotate to both landscape positions: no text or button under the camera, the picture may leave a dark strip beside it. 4. Open a dialog (for example Settings > a text field with the keyboard), close it: the bars are hidden again. 5. Home key, return to the app: bars hidden. 6. Play a channel: bottom controls not under the gesture area. 7. Rotate to portrait (not a target): no crash. 8. TV or Fire TV: looks and behaves exactly as before.
- Status: not device tested. JVM test `SystemBarsLogicTest` 3/3 run with kotlinc 2.0.21; Gradle compile of `MobilePrefs.kt` and `MainActivity.kt` not run. Compose dialogs have their own window and may show the bars while open (**unverified**).

### B-220 Player: a planned retry or live reconnect only acts on the stream that failed (T-222, F5)

- Expected: after a playback error the player retries the same stream after a short pause (live: quietly, as in B-032). When the viewer zaps to another channel, picks another quality or starts another title during that pause, the planned retry does nothing: the new stream starts normally, without an extra reconnect, stall or jump to the live edge a few seconds after the zap. The same holds for the quick reconnect after the server ended a live stream. Retries for the failed stream itself are unchanged (count, pauses, texts).
- Marker: `h.postDelayed({ if (cur.url == forUrl) { if (liveNow) LiveTimeshift.reconnect(player) else player.prepare() } }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `h.postDelayed({ if (cur.url == endedUrl) LiveTimeshift.reconnect(player) }, 800L)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Live TV with "Rewind live TV" on: on a channel that drops now and then (or pull the network cable for 3 s), zap to another channel at once with Up/Down: the new channel plays without a stall or reconnect a few seconds later. 2. Same with the live buffer off. 3. Movie: pull the network for 5 s, the text "(1/3)" appears, plug it in: playback continues as before.
- Status: not device tested. No JVM test (handler timing in the player); checked by reading the code.

### B-221 Player: no resume write every 5 seconds while paused (T-222, F1)

- Expected: while a movie or episode plays, the resume position is still saved every 5 seconds. While it is paused or stays at the same place, the 5-second save is skipped because nothing changed. Pausing, going to the background, starting the next episode and leaving the player still save at once. "Continue watching", the episode progress bars and the stored format are unchanged.
- Marker: `if (fromTick && !ProgressSaveLogic.tickSaveNeeded(savedUrl[0], savedAt[0], savedAt[1], cur.url, p, d)) return` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `saveProgress(fromTick = true)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `url != lastUrl || posMs != lastPosMs || durMs != lastDurMs` in `app/src/main/java/com/ipvio/stream/PlayerTuningLogic.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Play a movie for 2 minutes, pause for 1 minute, press Back: "Continue watching" shows the paused position; Play resumes there. 2. Play an episode for 1 minute, press Home (background), return: it resumes. 3. Pull the power during playback after 2 minutes, restart: the resume point is at most about 5 s before the place where the power went off.
- Status: not device tested. JVM test `PlayerTuningLogicTest` (tick rule) 9/9 run with kotlinc 2.0.21.

### B-222 Extra players use less memory on low-RAM boxes (T-222, F3)

- Expected: on devices with less than about 1.5 GB of memory (or flagged as low-RAM), the muted live preview (home screen and TV guide) keeps at most 4 MB in its buffer (before 6 MB) and the second picture (picture-in-picture or split) at most 6 MB (before no own limit); the second picture always fills its minimum of 4 seconds first, also above 6 MB, so a high bitrate keeps a cushion. The tiles of the multi view keep 4 MB. On all other devices the values are the same as before. Durations (seconds buffered) are unchanged everywhere.
- Marker: `val bp = PreviewBufferLogic.homePreview(Mem.tier(ctx))` in `app/src/main/java/com/ipvio/stream/LivePreview.kt`
- Marker: `val bp = PreviewBufferLogic.secondStream(Mem.tier(ctx), small)` in `app/src/main/java/com/ipvio/stream/DualView.kt`
- Marker: `.apply { if (PreviewBufferLogic.secondStreamTimeFirst(Mem.tier(ctx), small)) setPrioritizeTimeOverSizeThresholds(true) }` in `app/src/main/java/com/ipvio/stream/DualView.kt`
- Marker: `else intArrayOf(4_000, 15_000, 1_000, 2_000, if (tier <= 0) 6 * MB else -1)` in `app/src/main/java/com/ipvio/stream/PlayerTuningLogic.kt`
- Test steps (**not device tested**, a 1 GB box and a Fire TV stick): 1. Home: rest on a Live TV card: the muted preview starts after 1.5 s as before. 2. Live channel, second picture as PiP and as split: both play; the main picture does not stutter more than before. 3. Four-tile view: as before. 4. Android Studio memory profiler on the 1 GB box during step 2: the app's memory stays below the value of the previous version.
- Status: not device tested. JVM test `PlayerTuningLogicTest` (buffer values per tier) run with kotlinc 2.0.21.

### B-223 Live control bar: the LIVE chip updates without redrawing the whole bar (T-222, F2)

- Expected: with the control bar open on a live channel that runs behind the live edge (e.g. HLS channels, or after a pause), the chip "LIVE −m:ss" counts as before. Only the chip is redrawn when the value changes, not the info block, the recent channels and the buttons, so moving between the buttons stays smooth on weak boxes.
- Marker: `if (cur.live) LiveChipSlot { behindSec }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**, Fire TV stick): 1. Live HLS channel, open the control bar, pause 20 s, play: the chip shows "LIVE −0:20" and counts. 2. "Back to live": the chip shows "LIVE". 3. Leave the bar open 30 s and move Left/Right between the buttons: no lag. 4. Optional: Layout Inspector recomposition counts: the button row does not recompose once a second.
- Status: not device tested. No JVM test (Compose scope).

### B-224 Settings > Player: "Automatic retries" (T-222, F6)

- Expected: Settings > Player > "Network and frame rate" has "Automatic retries" below the buffer, with "Fewer – give up sooner", "Normal" (default) and "More – keep trying longer". "Normal" keeps the old limits: after an error a movie or episode retries 3 times ("Connection lost – retrying (n/3)"), a live channel 50 times; a movie stuck in buffering reconnects twice ("(n/2)"). "Fewer": 1 and 20, watchdog 1. "More": 6 and 100, watchdog 4; the messages show the chosen limit ("(n/6)", "(n/4)") in every language. Live reconnects after a stall stay without limit. The value is stored device-wide (`ipvio_playback`, key `retry_level`) and "Reset settings" for the player sets it back to "Normal".
- Marker: `val maxTries = PlaybackTuningLogic.errorRetries(PlaybackPrefs.retryLevel, liveNow)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `wdTries < PlaybackTuningLogic.watchdogTries(PlaybackPrefs.retryLevel)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `retryLevel = PlaybackTuningLogic.clamp(p.getInt("retry_level", PlaybackTuningLogic.NORMAL))` in `app/src/main/java/com/ipvio/stream/Playback.kt`
- Marker: `SelectRow("Automatische Neuversuche", retryNames[PlaybackPrefs.retryLevel], retryNames, PlaybackPrefs.retryLevel)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. After the update the row shows "Normal". 2. Movie, pull the network cable: "(1/3)" … "(3/3)", then the source switch or the error text, as before. 3. Choose "More", repeat: the text counts to 6. 4. Choose "Fewer": one retry. 5. App language English and Arabic: the message is translated with the right numbers. 6. Settings > About > reset the player settings: back to "Normal".
- Status: not device tested. JVM tests `PlaybackTuningLogicTest` 6/6 and `DictT222Test` 7/7 run with kotlinc 2.0.21.

### B-225 Settings > Player: "Live preview on the home screen" (T-222, F8)

- Expected: Settings > Player > "Network and frame rate" has the switch "Live preview on the home screen", on by default. On: as B-042 (a highlighted channel plays muted in the big preview after 1.5 s). Off: the big preview shows only the last still picture (B-043) or the logo; no second connection is opened. The TV guide preview has its own switch and is not affected. Stored in `ipvio_playback`, key `home_preview`; the player reset turns it on again.
- Marker: `liveOn = full && !hidden && PlaybackPrefs.homePreview, calmFade = calm` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `ToggleRow("Live-Vorschau auf der Startseite"` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**, TV and Fire TV): 1. Default: Home, rest on a Live TV card: the muted preview plays. 2. Turn the switch off, back to Home, rest on the card: still picture or logo only, no video. 3. TV guide preview (if on in Live TV settings): still works. 4. Turn it on again: the preview returns.
- Status: not device tested. No JVM test (one condition in a Composable).

### B-226 Settings > Player: "Live TV: other quality on stutter" (T-222, F7)

- Expected: Settings > Player > "Source & quality" shows "Live TV: other quality on stutter" below "Switch source on trouble" while that switch is on; off by default. Off (and for everyone after the update): a live channel that stutters or fails reconnects as before (B-032). On: when a live channel stutters several times (the same rule that raises the automatic buffer) or finally fails, and the same channel exists in other qualities (the "Quality" button of the live bar lists them), the player plays the next quality from the live picture and shows "Stutters – switching to …". It stays on that quality until the viewer switches channels; the hint under the switch says so. Archive shows are never switched this way. Live switches do not count toward the learned 4K limit of movies. Stored in `ipvio_playback`, key `live_fallback`; the player reset turns it off.
- Marker: `if (!PlaybackTuningLogic.mayFallback(PlaybackPrefs.autoFallback, PlaybackPrefs.liveFallback, cur.live, cur.archive != null)) return false` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (!cur.live) switchSource("Ruckelt") else if (!switchSource("Ruckelt")) stalls = emptyList()` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `autoFallback && (!live || (liveFallback && !archive))` in `app/src/main/java/com/ipvio/stream/PlayerTuningLogic.kt`
- Marker: `"Live TV: bei Ruckeln andere Qualität",` in `app/src/main/java/com/ipvio/stream/SettingsExtra.kt`
- Test steps (**not device tested**, Fire TV stick on a weak line): 1. Default: the row is off; a stuttering live channel only reconnects. 2. Turn it on; play a channel that has several qualities; limit the bandwidth (or use a weak Wi-Fi): after repeated stutter the notice appears and the next quality plays from the live picture. 3. Channel with one quality: only reconnects. 4. Turn "Switch source on trouble" off: the live row disappears and no switch happens. 5. Movies with several sources: switching on stutter works as before.
- Status: not device tested. JVM test `PlaybackTuningLogicTest` (switch rule) run with kotlinc 2.0.21.
### B-227 Touch: controls are 48 real dp, a long press does what the long OK does (T-224a)

- Expected: on a phone or tablet every shared control (buttons, small pills, filter pills and tiles, dropdown rows, plus/minus buttons, top tabs, header search, tabs and round buttons, sidebar entries) is at least 48 real dp high (on a phone in landscape about 67 app dp, because the UI is drawn at 0.72). On a card a long press does what the long OK / Menu key does on TV: toggles the favourite (Home channel cards, Live cards, channel detail cards), opens the move menu in a favourites row (poster, landscape and channel detail cards) and removes a title from "Continue watching". A short tap opens as before. On TV nothing changes: same sizes, long OK and Menu as before.
- Marker: `fun touchMinAppDp(c: SizeClass, uiFactor: Float): Int` in `app/src/main/java/com/ipvio/stream/SizeClassLogic.kt`
- Marker: `fun Modifier.tapOrHold(onLong: (() -> Unit)?, onClick: () -> Unit): Modifier` in `app/src/main/java/com/ipvio/stream/Keys.kt`
- Marker: `LocalUiFactor provides factor,` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `Modifier.width(g.wide).restoreFocus(item.id).then(cardFocus.target(item.id)).favKeys(remove), onLong = remove` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Phone: Settings, Home, Movies: buttons, pills, header buttons and sidebar entries are easy to hit (about a fingertip, 9 to 10 mm). 2. Phone, Home: long press on a channel card: the star appears or goes; long press on a "Continue watching" card: the toast "Removed from Continue watching" shows and the card is gone. 3. Phone, Home favourites row: long press on a poster opens the move menu. 4. A short tap on each card still opens it. 5. Movies filter pills and a dropdown list: rows are tappable without hitting the neighbour. 6. Fire TV: Home, Settings and Movies look exactly as before; long OK on a card still toggles the favourite, Menu opens the move menu.
- Status: not device tested. JVM test `SizeClassLogicTest` 9/9 run with kotlinc 2.0.21. The near-miss tap help (`minimumTouchTargetSize`) is unverified. The sidebar overflow this caused on a phone is fixed in T-224d (B-230).


### B-230 Touch: Home shell without the calm trailer, scrolling sidebar and tabs, short Back path (T-224d)

- Expected: on a phone or tablet (not on TV) 1. the home trailer never starts the "calm" mode: rows, info and sidebar stay visible and a tap opens a title (audit H1); 2. the sidebar entries scroll by swipe, so "Settings" at the bottom is reachable, and the "Phone search" entry is not shown (audit H2); 3. the header tabs scroll sideways when they do not fit, so the last tab can be tapped (M24); 4. "Show all" next to a row title is at least 48 real dp high (M13), and the round arrow at the right edge of a home row is not drawn on touch (M14); 5. Back on Movies or Series goes to Home in one step, Back on Home shows "Press Back again to quit" once (if "Confirm exit" is on) and the second Back within 2.5 s leaves; no focus ring walks through tabs and sidebar (G5). TV and Fire TV: unchanged (calm trailer after 3 s, Back walks the focus up to the sidebar first, Phone search entry at the bottom of the sidebar).
- Marker: `fun calmWanted(trailerVisible: Boolean, previewShown: Boolean, hidden: Boolean, touch: Boolean = false): Boolean =` in `app/src/main/java/com/ipvio/stream/BillboardLogic.kt`
- Marker: `fun backStep(tab: Int, confirmExit: Boolean, msSinceLastBack: Long): BackStep = when {` in `app/src/main/java/com/ipvio/stream/HomeTouchLogic.kt`
- Marker: `HomeTouchLogic.backStep(tab, General.confirmExit, now - lastBack)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (!touch) PhoneSearchItem(true, Modifier, horizontal = true)` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `(if (touch) Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier),` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `if (isTouch()) Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier` in `app/src/main/java/com/ipvio/stream/Header.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Phone, Home with the trailer on: wait 10 s, nothing fades out; tap a row title: it opens. 2. Sidebar (left): swipe up and down; "Settings" is reachable and opens; there is no "Phone search" entry. 3. Settings > Menu: show all entries, the sidebar still scrolls to the last one. 4. Movies: with several header tabs and the playlist pill, swipe the tab row sideways: the last tab opens when tapped. 5. Tap "Show all" on a row title: it opens; no round arrow at the right edge of a row. 6. Movies, Back gesture: Home. Home, Back: the notice "Press Back again to quit", second Back within 2.5 s: app closes (with "Confirm exit" off: closes at once). 7. Fire TV: trailer fades out after 3 s, Back walks up to the sidebar, "Phone search" is at the bottom of the sidebar.
- Status: not device tested. JVM tests `HomeTouchLogicTest` (6) and `BillboardLogicTest` (21) 27/27 run with kotlinc 2.0.21. Row sizes of sidebar and header buttons come from B-227 (T-224a).
- Status: not device tested. JVM test `SizeClassLogicTest` 9/9 run with kotlinc 2.0.21. The near-miss tap help (`minimumTouchTargetSize`) is unverified. Known side effect until T-224d: the taller sidebar entries make the sidebar overflow on a phone sooner (it has no scroll yet, audit H2).


### B-231 Touch: Live TV menus by long press, own-list header, search, scrims and Back (T-224e)

- Expected: on a phone or tablet (not on TV) 1. a long press on a channel row opens the channel menu (favorites, move, own lists, quality, "Choose TV guide") and a long press on a category row opens the category menu or toggles the favorite category, as the Menu key and a long OK do on the remote (audit L1, L2, L11); a tap still starts the channel (D7). 2. The category menu has no "Move with Up/Down" entry on touch; "Move up", "Move down", "Move to the top" and "Move to the bottom" do the same (L2). 3. The empty Favorites and empty own-list hints and the "add channels" bar say "touch and hold" and "tap" instead of "hold OK" (L1). 4. In an own list the name is on one line and the buttons "Add channels", "Rename" and "Delete list" are below it and scroll sideways, none is cut off (L4). 5. The Live TV search shows the device keyboard and no TV keyboard, so the results get the room (L6). 6. The name dialog and the "Choose TV guide" picker close with a tap next to the card; the picker has a "Close" button (L7). 7. Back in the channel list leaves Live TV at once instead of first moving a focus (L8). Category rows and guide rows are at least 48 real dp high. TV and Fire TV: unchanged (menus by Menu key or long OK, "Move with Up/Down" in the menu, TV keyboard unless the setting is on, Back first goes to the category column).
- Marker: `.tapOrHold(onLong = { menu = true }, onClick = onClick)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `.tapOrHold(onLong = { onFav() }, onClick = onClick)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `val catKeep = LiveTouchLogic.menuIndices(catAll.size, 3, isTouch())` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `fun menuIndices(size: Int, floatIndex: Int, touch: Boolean): List<Int> =` in `app/src/main/java/com/ipvio/stream/LiveTouchLogic.kt`
- Marker: `Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) { listButtons() }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `if (LiveTouchLogic.deviceKeyboard(AppSettings.systemKeyboard, isTouch())) Field(` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `BackHandler(enabled = LiveTouchLogic.backToCategory(isTouch(), inChannels, addTo != null))` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `.touchScrim { close() }` in `app/src/main/java/com/ipvio/stream/EpgPicker.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Live TV, long press a channel: the menu opens; choose "Add to favorites"; a short tap on a channel still starts it. 2. Open Favorites with no favorite: the hint says to touch and hold a channel. 3. Long press a category (for example one of the provider categories): the menu opens, there is no "Move with Up/Down"; "Move up" changes the place. 4. Create a list ("New channel list"), open it: the name is on its own line, swipe the buttons row sideways to reach "Delete list". 5. "Add channels", then tap channels: the bar says "tap a channel"; "Done" ends it. 6. Open "Search channels": the device keyboard opens on a tap into the field, no TV keyboard, results are visible below the field. 7. Channel menu > "Choose TV guide": tap next to the card closes it; the "Close" button closes it; tap a row inside: it is chosen. 8. Rename a list: tap next to the dialog closes it. 9. After tapping a category and a channel list: one Back gesture leaves Live TV. 10. Fire TV: long OK or Menu opens the same menus, "Move with Up/Down" is in the menu, the TV keyboard is shown, Back from the channel list goes to the category column, no "Close" button in the guide picker.
- Status: not device tested. JVM tests `LiveTouchLogicTest` (5) and `DictT224eTest` (7) 12/12 run with kotlinc 2.0.21. New texts in `DictT224e.kt` (16 languages, no native review yet). Not done here: L3 (kept as decided D7), L5 and L10 (minor).

### B-232 Touch: Movies / Series lists load every card by scrolling, year popup, cinema hint, category menu, pill row and Back (T-224f)

- Expected: on a phone or tablet (not on TV) 1. In a large list (database mode) and in a Stalker category, the pages of the list are read for the **visible** cards, not only for the focused one: scrolling by touch to the end shows real cards (no skeleton that never loads), and the Stalker "load more" starts near the end of what is shown (audit M1). 2. In the year popup the newest years show both rows and the popup scrolls when it is taller than the screen; chips are at least 48 real dp (M3). 3. In the cinema view the hint under the row says "Tap for details and play" and is a button that opens the detail of the shown title (M2). 4. In the category list a long press on a category opens its menu (favorite category, move, "Make private") as long OK / Menu do; the menu has no "Move with Up/Down" entry on touch, the other four move entries do the same; rows are at least 48 real dp; the header hint says "Touch and hold a category = favorite" (M6). 5. The pill row (search, Source, Sort, View, Columns, playlist, count) scrolls sideways (M8). 6. Back in the title list and in the category list leaves at once instead of first moving a focus to the filter or "Source" pill (M5). TV and Fire TV: unchanged (pages and "load more" follow the focused card, the hint "Down for details and play" is only a hint, menu by long OK / Menu with "Move with Up/Down", the pill row does not scroll, first Back moves the focus to the filter pill or "Source" pill, the second leaves).
- Marker: `val readRange = BrowseDbLogic.readRange(touch, state.focused, seen.first, seen.second, list.size)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `LaunchedEffect(paged, readRange) { paged?.want(readRange.first, readRange.last) }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `BrowseDbLogic.nearEnd(readRange.last, list.size, StalkerMore.AHEAD)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `fun readRange(touch: Boolean, focused: Int, firstVisible: Int, lastVisible: Int, total: Int): IntRange {` in `app/src/main/java/com/ipvio/stream/BrowseDbLogic.kt`
- Marker: `BackHandler(enabled = BrowseTouchLogic.backFocusesFilter(isTouch(), inFilters, inSidebar))` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `val newestH = BrowseTouchLogic.yearGridHeightDp(touch, touchHeight(48.dp).value.toInt()).dp` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `BrowseTouchLogic.hintOpensDetail(true, shown != null, open)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `.tapOrHold(onLong = onMenu?.takeIf { !floating }, onClick = onClick)` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `Row(Modifier.then(if (isTouch()) Modifier.horizontalScroll(rememberScrollState()) else Modifier), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `val moveKeep = LiveTouchLogic.menuIndices(allMoves.size, 0, isTouch())` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Open a large category or "All movies" (database mode, thousands of titles) and fling to the end: the cards fill in, none stays a grey skeleton; tap one near the end: it opens. 2. On a Stalker playlist, scroll a category to its end: more titles appear and the list grows. 3. Open the year filter: both rows of the newest years are visible, "Older" shows a scrollable list, a tap on a year applies it. 4. Switch the view to cinema: the hint at the bottom says "Tap for details and play"; tap it: the detail of the shown title slides up; a tap on a poster does the same. 5. Movies > categories: long press a category: the menu opens (favorite, move up/down/top/bottom, "Make private"), no "Move with Up/Down"; swipe the pill row sideways to reach the last pills. 6. In both screens one Back gesture leaves. 7. Fire TV: the category menu by long OK / Menu has "Move with Up/Down", the first Back in the list goes to the filter pill, the cinema hint is text only, paging unchanged.
- Status: not device tested. JVM tests `BrowseTouchLogicTest` (9) and `DictT224fTest` (7) run with kotlinc 2.0.21 together with `LiveTouchLogicTest` (21/21; the paging functions were compiled from the real `BrowseDbLogic.kt` text in a scratch copy, because the full file needs Android classes). New texts in `DictT224f.kt` (16 languages, no native review yet). Not done here: M4 and M13 (shared control sizes, T-224a), M7 (accepted).

### B-233 Touch: detail page without trailer autoplay, wrapping button rows, episode menu by long press, scrolling person page (T-224g)

- Expected: on a phone or tablet (not on TV) 1. The trailer behind the header does **not** start by itself (decision D6); the buttons stay visible. The "Trailer" button asks "Play in app" or "Open with YouTube" (also when the automatic trailer setting is on) (audit M9). 2. The button rows (Play / Continue, My list, Favorite, Trailer, External, episode picker, season download, Watched, movie download, "Remove from Continue watching") and the option rows (quality, language, source) wrap onto the next line instead of being cut off at the right edge (M10). 3. A long press on an episode opens a small menu with "Mark as watched" / "Mark as unwatched" and "Download"; the first episode of the list shows the hint "Touch and hold an episode = watched or download"; a tap still plays (M11). 4. On the person page the left column (photo, name, facts, biography, "Read more") scrolls, so the biography is never cut off (M23). TV and Fire TV: unchanged (the trailer starts after 2 s when the setting is on, the "Trailer" button always asks (see B-262), single-line button rows, long OK marks an episode watched and the Menu key starts its download, the person column does not scroll).
- Marker: `val trailerAuto = trailerOk && DetailTouchLogic.autoTrailer(touchDevice)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `ActionRow(Modifier.onFocusChanged { topRowFocused = it.hasFocus }, dpx(12)) {` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `.tapOrHold(if (touchMenu != null) ({ menuOpen = true }) else null, onClick)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (DetailTouchLogic.trailerButtonAsks()) trailerMenu = true else openTrailer(ctx, meta?.trailerKey, item.title)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (DetailTouchLogic.profileScrolls(isTouch())) Modifier.verticalScroll(profileScroll) else Modifier` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Marker: `fun autoTrailer(touch: Boolean): Boolean = !touch` in `app/src/main/java/com/ipvio/stream/DetailTouchLogic.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Settings: automatic trailer on. Open a movie with a trailer: the header stays still, the three button rows are visible, no "Stop trailer" button. Tap "Trailer": the choice "Play in app" / "Open with YouTube" appears. 2. On a series with many buttons (episode picker, season download, "Watched", "Remove from Continue watching") every button is reachable; none is cut at the right edge; open "Playback options": the dropdown pills wrap. 3. Open a series, long-press an episode: menu with "Mark as watched" and "Download"; "Mark as watched" shows the "Watched" badge on the picture, a second long press offers "Mark as unwatched"; "Download" starts the download (toast); a plain tap plays. The first episode shows the touch hint. 4. Tap a cast member: on the person page scroll the left column to the end of the biography, tap "Read more" and "Less". 5. Fire TV (D-pad): the trailer starts after 2 s, "Trailer" opens YouTube at once, the button rows are single lines, long OK on an episode marks it watched, Menu starts the download, the person column does not scroll.
- Status: not device tested. JVM tests `DetailTouchLogicTest` (6) and `DictT224gTest` (4) run with kotlinc 2.0.21 (10/10). New text: `DictT224g.kt` (1 text, 16 languages, native review open).

### B-234 Touch: player with channel list and guide buttons, pause, closing by tap, scrolling panels, guide and archive by touch (T-224h)

- Expected: on a phone or tablet (not on TV) 1. The live control bar starts with "Channel list" and "TV guide" buttons (the remote opens them with Left and Right); on a channel with a working live buffer a "Pause" / "Play" button sits between rewind and fast-forward. All round buttons, the skip pill and the seek bar are at least 48 real dp. 2. Two double-taps in a row on the right edge switch to the next channel twice (not twice to the same one); the double-tap seek step follows a changed jump size. 3. A tap on a control button, the seek bar or while scrolling the channel list keeps the control bar (and the channel list, 15 s) open; the bar still hides after the set time without touch. 4. A tap on the picture closes an open panel or the channel list; a tap inside a panel or list (padding, title) does not. In the TV guide a tap on the picture does nothing; its header has a close button. 5. Panels are as high as the screen allows (before about 60 %); Subtitle style, Clock, End time and the two delay panels scroll when higher. 6. The channel list header has a "Categories" pill that opens the category column; a tap on a category selects it. 7. In the TV guide a tap on a category selects it and a horizontal drag on the grid moves the time window (right = earlier). 8. In the archive panel a tap on a channel or a day selects it. On TV and Fire TV nothing of this appears or changes: no extra buttons, the same panel height, tap on the picture toggles the bar only while nothing is open.
- Marker: `PRoundButton(label = "Senderliste", onLabel = setLabel, onClick = { controls = false; openChannels() }) {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `PRoundButton(label = "TV-Guide", onLabel = setLabel, onClick = { controls = false; showGuide = true }) {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `PRoundButton(label = if (playing) "Pause" else "Abspielen", onLabel = setLabel, onClick = { togglePlay() }) {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `Modifier.fillMaxSize().pointerInput(cur.live, PlayerTouchLogic.gestureKey(touchUi, cur.itemId, step)) {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `.touchInteract { interact = System.currentTimeMillis() }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `PlayerTouchLogic.TapAction.CLOSE_PANEL -> { panelParent = Panel.NONE; panel = Panel.NONE }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `val maxH = PlayerTouchLogic.panelMaxDp(touch, LocalConfiguration.current.screenHeightDp, LocalUiFactor.current, 64, 240).dp` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `if (touch && scroll) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `.size(maxOf(size, touchMin()))` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `if (touchList) item { FilterPill("Kategorien", showCats, aicon = AIcon.Categories) { onShowCats(true) } }` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Marker: `.tapOrHold(onLong = onFav) { if (touch) onFocus(); onClick() }` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt` (T-224m: the V7 tap moved from `clickable` into `tapOrHold`, same action)
- Marker: `winStart = PlayerTouchLogic.dragWindow(winStart, dx, pxPerMin, minStart, base + maxSpan - viewMin * 60L)` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `if (touch) { inCats = true; catIdx = ci } else runCatching { focus.requestFocus() }` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `if (touch) SmallPill("", icon = AIcon.Close, compact = true) { onClose() }` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `onClick = { if (touch) selDay = d else moveFocus(progFirst, progState, progTarget) }` in `app/src/main/java/com/ipvio/stream/PlayerArchive.kt`
- Marker: `fun gestureKey(touch: Boolean, itemId: String, stepMs: Long): String = if (touch) "$itemId|$stepMs" else ""` in `app/src/main/java/com/ipvio/stream/PlayerTouchLogic.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Open a live channel, tap the picture: the bar shows "Channel list", "TV guide", (with a buffer) rewind / pause / fast-forward, then the chosen buttons. Tap "Channel list": the list opens; tap another channel: it plays; tap the picture next to the list: it closes. 2. Double-tap the right edge twice with a pause of one second: two channels forward, not the same one twice. Change the jump size in the player menu, double-tap the edge during a movie: the new step. 3. Tap "Pause": the picture stops and the button turns into "Play"; tap again: it continues. 4. Keep the bar open: tap buttons for longer than the hide time: it stays; stop touching: it hides. Open the channel list and scroll it for 20 s: it stays open. 5. Open Settings > Subtitle style (and Clock, End time): the panel fits the screen, a tap on its title does not close it, scrolling shows every row; tap the picture next to it: it closes. 6. In the channel list tap "Categories", tap a category: the list shows its channels. 7. Tap "TV guide": tap a category on the left: the rows change; drag the grid sideways: the time window moves; tap the close button: the guide closes and the channel keeps playing. 8. Open the archive panel (channel with catch-up): tap another channel, tap a day: the programme column follows. 9. On a Fire TV or TV: the live bar has no "Channel list" / "TV guide" / "Pause" button, Left and Right open the list and the guide, the panels look as before.
- Status: not device tested. JVM tests `PlayerTouchLogicTest` (9) run with kotlinc 2.0.21. No new text (the labels are existing keys). Protected area `PlayerScreen.kt`: maintainer review required. Not done here: audit V8, V11, V12, V14, V16, V18 to V21 (see `docs/tasks/T-224h-player.md`).

### B-235 Touch: search with the device keyboard, touch sizes, scrolling panel, guide search dialog that fits, Back (T-224i)

- Expected: on a phone or tablet (not on TV) 1. The search always uses the device keyboard (Gboard & co.), whatever the setting "Device keyboard in search" says; the app keyboard is not shown, so the left panel (field, hit count, suggestions or last searches) fits the screen and scrolls when it is taller. On TV and Fire TV the setting still decides (app keyboard by default). 2. Suggestion rows, the "Clear history" and "Show all" links, the last-search chips, the clear (X) button and the "Details" / "Watchlist" buttons are at least 48 real dp high. 3. A long press on a last-search chip removes just that search (the TV keeps long OK / Menu); a tap searches again. 4. "Show all" last searches and the TV guide search dialog fit the screen (the guide search fills it with a margin and has a "Close" button at the top right); the guide search uses the device keyboard on touch. 5. Back leaves the search at once (to Home) instead of walking hit, field, sidebar. TV keeps the three steps.
- Marker: `val sysKb = SearchTouchLogic.deviceKeyboard(AppSettings.systemKeyboard, touch)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `if (SearchTouchLogic.backLeavesAtOnce(touch)) { onTab(0); return@BackHandler }` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `if (SearchTouchLogic.panelAreaScrolls(touch)) Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `.tapOrHold(onLong, onClick)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `val sysKb = SearchTouchLogic.deviceKeyboard(AppSettings.systemKeyboard, touch)` in `app/src/main/java/com/ipvio/stream/GuideSearch.kt`
- Marker: `PillButton("Schließen") { onClose() }` in `app/src/main/java/com/ipvio/stream/GuideSearch.kt`
- Marker: `fun deviceKeyboard(setting: Boolean, touch: Boolean): Boolean = LiveTouchLogic.deviceKeyboard(setting, touch)` in `app/src/main/java/com/ipvio/stream/SearchTouchLogic.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Open Search (sidebar or header): the field is there and no app keyboard; tap the field, Gboard opens, type "mat": hits, suggestions and category tiles appear, nothing is cut at the bottom. 2. Tap a suggestion, a hit card and "Details": each reacts at the first tap. 3. Empty the field: last searches show; long press one chip: only it disappears; tap another: it searches again; "Clear history" empties the list. 4. With more than 3 searches tap "Show all": the dialog fits the screen and scrolls. 5. Player > TV guide > search: the dialog fills the screen, Gboard opens on a tap in the field, the hits are reachable (scroll if the keyboard covers part), "Close" closes it. 6. Back in Search: one press goes to Home. 7. TV / Fire TV: Search shows the app keyboard (setting off), Back needs three steps, the guide search dialog looks as before.
- Status: not device tested. JVM tests `SearchTouchLogicTest` (4) run with kotlinc 2.0.21. No new text ("Close" is the existing "Schließen" entry). Unverified: whether the device keyboard covers the hit list of the guide search dialog on every device.

### B-236 Touch: settings for setting up the app on a phone or tablet (T-224j)

- Expected: on a phone or tablet (not on TV) 1. Settings > View > Clock has no "Adjust screen" button (an overscan tool for TVs that works with the arrow keys only); the saved margin is kept. 2. (Settings > General has no "Colour keys" section on any device since T-332; the saved key bindings are kept.) 3. The rows of long pills wrap onto a second line instead of being cut off: "Clear search history" / "Clear recently watched" / "Clear continue watching", the three backup buttons (two rows), "Add another playlist" / "Reload active playlist" / "Edit with phone", the "Reset" row of the learned 4K limit and the reminder rows. 4. In Settings > Downloads the title of a download takes the free width, so "Play", "Pause" and "Delete" stay on screen. 5. The Live view panel (chips, segments, "Done", plus and minus) is at least 48 real dp high. 6. The phone search card scrolls and "Close" can be reached. 7. The hints that named long OK or the Menu key (fixed start channel, "Bundle channel qualities", wrong or missing programme, favourites, own channel lists) say "touch and hold" instead. On TV and Fire TV all of this looks and works as before.
- Marker: `fun showEdgeCalibration(touch: Boolean): Boolean = !touch` in `app/src/main/java/com/ipvio/stream/SettingsTouchLogic.kt`
- Marker: `if (SettingsTouchLogic.showEdgeCalibration(isTouch())) {` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `internal fun PillRow(verticalAlignment: Alignment.Vertical = Alignment.Top, content: @Composable () -> Unit) {` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `Hint(SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.FAVS_TV))` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `Hint(SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.LISTS_TV))` in `app/src/main/java/com/ipvio/stream/SettingsExtra.kt`
- Marker: `if (SettingsTouchLogic.titleFillsRow(isTouch())) Modifier.weight(1f) else Modifier.width(420.dp)` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Marker: `Modifier.height(touchHeight(SettingsTouchLogic.LIVE_CONTROL_DP.dp))` in `app/src/main/java/com/ipvio/stream/ViewLive.kt`
- Marker: `if (SettingsTouchLogic.cardScrolls(isTouch())) Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()) else Modifier` in `app/src/main/java/com/ipvio/stream/RemoteUi.kt`
- Marker: `fun loadT224jTexts() {` in `app/src/main/java/com/ipvio/stream/DictT224j.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Settings > View (Clock tab): no "Adjust screen" button. Settings > General: no "Colour keys" section. 2. Settings > Data: the three "Clear ..." pills wrap, none is cut at the right edge. Settings > Backup: all three "Save backup ..." / "Load backup ..." pills are fully visible. Settings > Playlists: the three buttons below the list are visible. 3. Settings > Downloads (with a download): the title is shorter, "Play" / "Pause" / "Delete" are visible and tappable. 4. Home > Live TV > Settings (view panel): every chip, segment, "Done" and the plus / minus buttons react at the first tap. 5. Settings > Live TV: the hints about favourites, the guide and the bundle toggle say "touch and hold"; Settings > General with a start channel set or not: same. 6. Open the phone search card (tablet, sidebar entry): it scrolls, "Close" works. 7. TV / Fire TV: "Adjust screen" is there, the hints name long OK and the Menu key, the pill rows are one line, the downloads title is as wide as before.
- Status: not device tested. JVM tests `SettingsTouchLogicTest` (6) and `DictT224jTest` (4) run with kotlinc 2.0.21. Five new texts in `DictT224j.kt` (16 languages, not yet checked by native speakers). Not done here: the update card row (P4, `UpdateCard.kt`, not in the file list of this task), P5, P8 to P16 (see `docs/tasks/T-224j-settings.md`).

### B-237 Touch: sports hub on a phone or tablet (T-224k)

- Expected: on a phone or tablet (not on TV) 1. A goal or kick-off alert that has a channel for the game shows "Tap: to the game"; a tap on the card opens the channel (before only OK did, and the card said "OK: to the game"). 2. The action row of a match page ("Watch live", channel, both teams, league, score overlay, alerts on/off, team mutes) scrolls sideways, so no button is cut off. 3. The news dialog of a league scrolls, "Close" stays below the text. 4. Rows of the hub (game rows, channel rows in "Assign channel" (the German label has no English entry in the dictionaries I checked: **unverified**, use the on-screen text), the sport list on the left, the "Fix channel" rows) and the "Close" button of a table are at least 48 real dp high. On TV and Fire TV the alert says "OK: to the game" and only OK jumps, and all rows, the action row and the news dialog look as before. Preferences `ipvio_sportfavs`, `ipvio_sportleagues`, `ipvio_sporthub` are untouched.
- Marker: `fun alertTapJumps(touch: Boolean, hasTarget: Boolean): Boolean = touch && hasTarget` in `app/src/main/java/com/ipvio/stream/SportTouchLogic.kt`
- Marker: `if (SportTouchLogic.alertTapJumps(touch, canJump)) Modifier.pointerInput(a) { detectTapGestures { SportAlerts.jump() } }` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `if (SportTouchLogic.actionRowScrolls(isTouch())) Modifier.fillMaxWidth().horizontalScroll(actionScroll)` in `app/src/main/java/com/ipvio/stream/SportMatch.kt`
- Marker: `if (SportTouchLogic.newsScrolls(isTouch())) {` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Marker: `.heightIn(min = touchMin())   // T-224k (T5): 48 real dp on touch, 0 on TV` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `.touchTarget().padding(horizontal = dpx(14), vertical = dpx(8))` in `app/src/main/java/com/ipvio/stream/SportTable.kt`
- Marker: `fun loadT224kTexts() {` in `app/src/main/java/com/ipvio/stream/DictT224k.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Sports > Settings: alerts on, a favourite team with a live game and a channel assigned; when its alert appears tap the card: the channel opens. Without a channel the card has no hint and a tap does nothing. 2. Open a game (match page) of a favourite team: swipe the action row sideways, reach "Alerts" buttons at the end; tap "Watch live". 3. League page > News: open a long article; scroll the text, tap "Close". 4. Tap game rows, "Assign channel" (the German label has no English entry in the dictionaries I checked: **unverified**, use the on-screen text) rows and the sport list on the left at the first try; open a table and tap "Close". 5. TV / Fire TV: the alert says "OK: to the game" and OK opens the channel; the action row is one fixed row; rows and the news dialog look as before.
- Status: not device tested. JVM tests `SportTouchLogicTest` (3) and `DictT224kTest` (4) run with kotlinc 2.0.21. One new text in `DictT224k.kt` (16 languages, not yet checked by native speakers). Not done here: T6, T7, T8, T9 (minor, see `docs/tasks/T-224k-sports.md`); T2 was done by T-224a (`FilterPill`).

### B-238 Touch: archive page by tap, simple mode overlay, downloads Back, update dialog, donation links, layout editors (T-224l)

- Expected: on a phone or tablet (not on TV) 1. Archive page: a tap on a channel selects it and its shows appear at once (before, a tap jumped to the shows of the old channel); a long press on a show shows its description, a tap plays it; rows are at least 48 real dp high. 2. Simple mode: the PIN overlay takes the taps next to the pad, so no tile below starts; in Settings the appearance chips use the whole width (no preview). 3. Downloads: Back closes an opened series first (before it left the tab). 4. The update dialog scrolls long release notes, the buttons stay on screen; the What's new dialog no longer shows the "Up / Down" key hint; the diagnostics report box is 300 dp high. 5. Settings > About: a tap on the PayPal or Ko-fi link opens the existing link in the browser (D8), the text next to the QR code no longer asks to scan it with the phone camera; if no app can open the link a message says so. 6. Menu editor and Home layout editor: hint names taps ("Tap: pick up or drop ...") and the miniature next to the rows is hidden. On TV and Fire TV all of this looks and works as before (OK / Back / key hints unchanged, links are plain text). No preference key, file name or route is touched.
- Marker: `fun archiveTapSelects(touch: Boolean): Boolean = touch` in `app/src/main/java/com/ipvio/stream/RestTouchLogic.kt`
- Marker: `fun downloadsBackClosesSeries(touch: Boolean, seriesOpen: Boolean): Boolean = touch && seriesOpen` in `app/src/main/java/com/ipvio/stream/RestTouchLogic.kt`
- Marker: `fun donateTapOpens(touch: Boolean, url: String): Boolean = touch && url.startsWith("https://")` in `app/src/main/java/com/ipvio/stream/RestTouchLogic.kt`
- Marker: `onSelect = if (RestTouchLogic.archiveTapSelects(isTouch()))` in `app/src/main/java/com/ipvio/stream/ArchivePage.kt`
- Marker: `.tapOrHold(onLong = onHold, onClick = onClick)` in `app/src/main/java/com/ipvio/stream/ArchivePage.kt`
- Marker: `val takeTaps = RestTouchLogic.boomerOverlayTakesTaps(isTouch())` in `app/src/main/java/com/ipvio/stream/Boomer.kt`
- Marker: `if (RestTouchLogic.boomerPreviewShown(isTouch())) BoomerPreview(Modifier.width(dpx(560)))` in `app/src/main/java/com/ipvio/stream/Boomer.kt`
- Marker: `androidx.activity.compose.BackHandler(enabled = FocusReturnLogic.episodesBackCloses(openKey, open != null)) { closeEpisodes() }` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt` (since the merge with T-226 one handler closes an open series on every device, B-244; the touch-only handler of T-224l was dropped, `downloadsBackClosesSeries` is no longer called)
- Marker: `if (RestTouchLogic.updateNotesScroll(isTouch()))` in `app/src/main/java/com/ipvio/stream/UpdatePrompt.kt`
- Marker: `RestTouchLogic.donateTapOpens(touch, url)` in `app/src/main/java/com/ipvio/stream/Donate.kt`
- Marker: `RestTouchLogic.logBoxHeightDp(isTouch())` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `RestTouchLogic.whatsNewKeyHintShown(isTouch())` in `app/src/main/java/com/ipvio/stream/WhatsNew.kt`
- Marker: `if (RestTouchLogic.layoutPreviewShown(mobile)) BlockPreview(` in `app/src/main/java/com/ipvio/stream/HomeLayout.kt`
- Marker: `if (RestTouchLogic.layoutPreviewShown(mobile)) MenuPreview(` in `app/src/main/java/com/ipvio/stream/MenuEditor.kt`
- Marker: `fun loadT224lTexts() {` in `app/src/main/java/com/ipvio/stream/DictT224l.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Settings > Menu: show "Archiv"; open it on a playlist with archive channels: tap the third channel: its days and shows appear; tap another channel: its shows replace them; long press a show: the description appears below; tap a show: it plays from the archive. 2. Simple mode: Settings > Simple mode, "Appearance": the chips fill the width, no preview. Start the mode, hold the title to open the PIN pad, tap next to the pad: no tile starts. 3. Downloads: open a series ("Folgen anzeigen"), press Back: the series closes and the list stays; Back again leaves. 4. Install an old build and let it offer an update with long notes (or open What's new): the notes scroll, the buttons stay visible; What's new shows no "Up/Down" hint. 5. Settings > About: tap "PayPal: ..." and "Ko-Fi: ...": the browser opens the same link as the QR code; the text above says to tap a link. 6. Settings > Menu and Home layout: the hint says "Tap: ...", no miniature, "Up" / "Down" pills move rows. 7. TV / Fire TV: archive page, simple mode, About links (plain text), both editors with the old hints and miniatures look and work as before; downloads Back now closes an open series on TV too (B-244).
- Status: not device tested. JVM tests `RestTouchLogicTest` (7) and `DictT224lTest` (4) run with kotlinc 2.0.21. Four new texts in `DictT224l.kt` (16 languages, not yet checked by native speakers). Unverified: how a long press on an archive show is discovered (no hint text); the 160 dp cap of the update notes on a small phone.

### B-242 TMDB search without a bare end language code (T-227e)

- Expected: the title that is searched at TMDB (`MatchLogic.searchTitle`, also used by `sameTitle` and `pick`) loses a bare language code at its end: "The Godfather DE" is searched as "The Godfather", so it gets the right TMDB id and can later merge with "Der Pate". The code must be upper case and known to the language list (`LangTagLogic.isCode`), the title must have more than one word, and the rest must not be all upper case ("AMONG US", "THE GODFATHER DE" stay). Word-like codes (IT, US, AT, UK, DE, ES) count too, but only in upper case: "Among Us" and "Stranger Things It" are never cut. A trailing dash or colon in front of the code goes with it ("The Godfather - DE"). Not touched: the shown title, the cleaned title and the id of a series, the language filter, the metadata cache format and version. Titles that were already matched keep their old result until they are matched again.
- Known cost: a real title that ends in an upper case code word ("Stephen King's IT") is searched without it; its TMDB hit is then probably not the exact one.
- Marker: `private fun stripEndCode(t: String): String {` in `app/src/main/java/com/ipvio/stream/MatchLogic.kt`
- Marker: `fun isCode(word: String): Boolean = CODES.containsKey(word.uppercase())` in `app/src/main/java/com/ipvio/stream/LangTagLogic.kt`
- Test steps (**not device tested**, needs a playlist with such titles and a TMDB key): 1. Find a movie shown as "<title> DE" in the playlist (provider name, upper case code at the end). Open its detail page after the background matching: poster, rating and overview of the right movie appear. 2. A title such as "Among Us" or a title ending in a year ("Wonder Woman 1984") still gets its old match. 3. Titles matched before this update keep their old picture until the next re-match (not a bug here).
- Status: not device tested. JVM tests `MatchLogicTest` (12, four new) run with kotlinc 2.0.21 and scratch stubs for `Kind`. Merging with the other language version is done by T-227a / T-227g, not here.
### B-240 The same movie or series under different names is one card (T-227a)

- Expected: a movie or series that the provider lists under different names with the same TMDB id (e.g. "Der Pate" and "The Godfather", both movie 238) is one card wherever the language versions are merged (B-038): Home rows, "Popular", genres, Top lists, "All", categories, search, Movies and Series screens. The card shows the version in the app language, else the first one in playlist order; two entries with the same id in the same language also collapse to one. Only the **provider's** TMDB id is used (Xtream movies; the ids of the metadata cache are not trusted yet, T-227g; series get an id with T-227d). Hyphen, en dash and em dash in the title count as one dash (grouping key only; `Item.mk` is unchanged); no other name rule (subtitles, years). Titles without an id keep the old rule: same name and same language stay two cards (two series called "The Office", T-067); a language version without an id still merges with its siblings that have one. Every version keeps its id (history, progress, "My list", downloads). The other names are not on the detail page yet (T-227b). Memory mode only; large playlists in database mode are unchanged (T-227f). No stored data, cache format or id changes.
- Marker: `fun trustedCachedId(cachedId: Int, exact: Boolean): Int = 0` in `app/src/main/java/com/ipvio/stream/TitleKeyLogic.kt`
- Marker: `fun <T> grouper(list: List<T>, key: (T) -> String, idKey: (T) -> String?)` in `app/src/main/java/com/ipvio/stream/LangMergeLogic.kt`
- Marker: `LangMergeLogic.merge(list, { it.mk }, { it.lang }, pref(), ::idKey)` in `app/src/main/java/com/ipvio/stream/LangVersions.kt`
- Test steps (**not device tested**): 1. Xtream playlist with a film listed twice under two names and the same TMDB id (provider data; check with Settings > Diagnostics or the provider panel): after the playlist is loaded, Home rows, a category and search show one card. 2. With the app language German the German version is shown; with English the English one. 3. Open the card, play: history and "Continue watching" of the other version still resume. 4. Two films with the same name and no TMDB id: both cards stay. 5. An M3U playlist (no provider ids) looks as before. 6. A playlist above the database limit looks as before.
- Status: not device tested. JVM tests `TitleKeyLogicTest` (6) and `LangMergeLogicTest` (12 new, 20 in all) run with kotlinc 2.0.21 (Gradle not run). Known limit: two different series without an id that share a name, where one language version has an id, are merged into the group of that id.

### B-239 Touch: long press in the player channel list, lower TV guide header without picture (T-224m)

- Expected: on a phone or tablet (not on TV) 1. Player channel list: a long press on a category toggles it as a favourite category (as long OK; only provider groups, as on TV); a long press on a channel toggles the favourite with a "Added to favorites" / "Removed from favorites" message, or opens the channel menu when own channel lists exist (as long OK / Menu); a long press on a "Recently watched" chip removes it. A tap still picks the category (and shows its channels), starts the channel or switches to the recent channel. 2. TV guide: no picture and no preview window in the top right corner, the dark layer covers the whole screen; the header is lower, so at least five channel rows fit below it on a phone in landscape (where the screen allows; never lower than the title row); title, date and time, "Search", "Now", the close button and the view button stay in the header; the show details below the title appear only when there is room for them. A tap on a channel in the guide switches to it directly (no preview step on touch). On TV and Fire TV the guide header is 238 dp with the 400 x 225 picture and the preview as before, and long OK / Menu in the channel list work as before. No preference key, file name or route is touched.
- Marker: `const val GUIDE_HEADER_TV_DP = 238` in `app/src/main/java/com/ipvio/stream/PlayerTouchLogic.kt`
- Marker: `fun guideShowsDetail(touch: Boolean, headerDp: Int, titleDp: Int, minDetailDp: Int = 64): Boolean =` in `app/src/main/java/com/ipvio/stream/PlayerTouchLogic.kt`
- Marker: `val previewOn = !touch && LiveSettings.guidePreview && !DevicePerf.reduceVisuals` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `if (touch) { drawRect(shade); return@drawBehind }` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `Row(Modifier.fillMaxWidth().height(headerH.dp)) {` in `app/src/main/java/com/ipvio/stream/PlayerGuide.kt`
- Marker: `.tapOrHold(onLong = onFav) { if (touch) onFocus(); onClick() }` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Marker: `.tapOrHold(onLong = onLong, onClick = onClick)` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Marker: `.tapOrHold(onLong = { removeRecent(ctx, item) }, onClick = onClick)` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Test steps (**not device tested**, phone in landscape, then TV / Fire TV): 1. Play a live channel, open the channel list ("Channel list" button), tap "Categories", long press a provider group: the star appears (long press again: gone); tap a group: its channels show. 2. Long press a channel: favourite message and star (with own channel lists: the channel menu opens); tap a channel: it plays. 3. Open the control bar: long press a "Recently watched" chip: it disappears; tap another chip: that channel plays. 4. Open the "TV guide": no picture top right, at least five channel rows visible, title, date, "Now", the view (gear) and close buttons reachable; "Now" and close work; tap a channel: it plays at once. 5. Tablet in landscape: the header may keep 238 dp but has no picture. 6. TV / Fire TV: the guide looks as before (picture top right, 238 dp header, preview on OK when enabled), long OK on a group / channel / recent chip and the Menu key on a channel work as before.
- Status: not device tested. JVM tests `PlayerTouchLogicTest` (13, four new) run with kotlinc 2.0.21. Unverified: the 110 dp estimate for the guide's paddings, time row and key hints; on touch the full player picture stays shrunk behind the dark layer while the guide is open (sound plays as on TV).
### B-241 Xtream series carry the provider's TMDB id (T-227d)

- Expected: an Xtream series whose `get_series` entry has `tmdb` or `tmdb_id` (digits only, above 0) gets that number in its series item (`Item.tmdb`), as movies do (B-012). Without a usable value (missing, not digits, 0, too large) `tmdb` stays 0. The series id (`"s_" + cleaned title`), the title, the episodes, the cache version (7) and the database schema are unchanged; the value travels in the series placeholder line (`tmdb="…"`), is stored by the existing playlist cache field and the existing database column, and is not lost when the episodes are loaded. When several entries make one series (seasons joined, #151), the first non-zero value wins. Nothing is merged yet: the merge by this id is T-227a. Unverified: whether every panel sends `tmdb` in `get_series`.
- Marker: `fun tmdbOf(f: Map<String, String>): Int? =` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Marker: `if (s.tmdb > 0) sb.append(" tmdb=\"").append(s.tmdb).append('"')` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Marker: `if (acc.tmdb == 0) acc.tmdb = attr(e.info, "tmdb")` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Marker: `acc.q, lang = acc.lang, tmdb = acc.tmdb))` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Test steps (**not device tested**): 1. Reload the Xtream playlist once (Settings > Playlists; the placeholder lines are rewritten). 2. Series and Movies still show the same cards as before, Continue watching and My list entries of series still resume (the series ids did not change). 3. Open a series, play an episode: works as before. 4. Restart the app: the series list loads from the cache without a reload. The id itself is not visible on screen until T-227a; a panel that sends no `tmdb` behaves exactly as before.
- Status: not device tested. JVM tests `XtreamLogicTest` (5 new) and `SeriesTmdbParseTest` (5) run with kotlinc 2.0.21. Unverified: which panels send `tmdb` for series.

### B-229 Touch: first start without the remote (Add playlist, loading, content choice) (T-224c)

- Expected (phone and tablet only, except the TV button rows of Choose content, T-343): **Add playlist** is no longer drawn a second time smaller (no x0.92 or x0.85 density on top of the app factor), so text and fields are the design size; the mode buttons, the "Paste from clipboard" / "File from device" buttons and the action row ("Add", "Cancel" or "Continue without playlist") wrap into more lines instead of scrolling sideways, and every button is 48 real dp high (B-227). **Loading** shows a "Cancel" button under the footer text that cancels at once (the load stops, the entered details stay saved, as with the second Back); the column scrolls, so the slow-load hint and its buttons cannot be pushed off the screen. The **language step** of a very large playlist has "Cancel" (intro) and "Back" (selection) buttons. **Choose content** has "Cancel" on the language step and "Back" (to the languages) or "Cancel" (when opened from the settings, or when there is no language step) on the category step; inside an open folder "Back" closes the folder. On the category step the heading, help text, buttons, search field and filter row scroll away with the grid (one grid, the header is its first full-width item), button rows wrap, the search field and the tiles are 48 real dp high, and a long press on a folder tile selects or drops the whole folder (the touch twin of long OK). Back (gesture or key) behaves as before everywhere.
- Marker: `fun addPlaylistDensity(c: SizeClass, compact: Boolean): Float = 1f` in `app/src/main/java/com/ipvio/stream/FirstStartTouchLogic.kt`
- Marker: `FocusButton("Abbrechen") { PlaylistStore.cancel() }` in `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt`
- Marker: `val header: @Composable ColumnScope.() -> Unit = {` in `app/src/main/java/com/ipvio/stream/ContentChoiceScreen.kt`
- Marker: `.tapOrHold(onLong, onClick)` in `app/src/main/java/com/ipvio/stream/ContentChoiceScreen.kt`
- Marker: `FlowRow(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Test steps (**not device tested**, phone in landscape, then Fire TV): 1. Phone, first start: Add playlist text and fields are clearly larger than before; every button is easy to hit; on a narrow phone the buttons wrap into lines, none sits off screen; scroll the form by swiping. 2. Choose "Xtream-Login", type a server, user and password by touch, tap "Add". 3. While it loads: tap "Cancel": the load stops within a second or two and Add playlist is back with the entered details. 4. Load a very large list (or a slow one): the screen scrolls by swiping; after 15 minutes the hint buttons are reachable. 5. With "Choose content before loading" on: the language step has "Cancel"; "Next" goes to the categories; there "Back" returns to the languages; open a folder, "Back" closes it; swipe: the heading scrolls away with the list; long press a folder tile: all its categories are selected or dropped; "Load" starts the load. 6. Settings > Playlists > "Choose content": the category step shows "Cancel" and it closes the screen. 7. Fire TV: Add playlist, loading and content choice look and behave as before (no extra buttons, header fixed above the grid, Back twice cancels, long OK on a folder).
- Status: not device tested. JVM test `FirstStartTouchLogicTest` 4/4 run with kotlinc 2.0.21. Not changed on purpose: the help text of the folder step still names the OK key (a touch wording needs a new dictionary file, audit S5, minor); the QR phone card stays hidden on a compact screen (audit A4).

### B-243 Detail page and cinema view: the cursor goes back to the director, stays in the right row and never flashes in the sidebar (T-225)

- Expected: 1. On the detail page of a movie or series (full page and cinema view) OK on a name next to "Director" opens the person page; Back puts the cursor on that director again (before: "Play", or the title row in the cinema view; in the cinema view the detail opens again by itself). Cast cards and similar titles keep going back to the card as before. 2. In the "Cast" row Down always leaves the row (to "Similar titles in your playlist" or further down); it never moves to the next person, also when that person's name has two lines or a role. 3. In the cinema view Back or Up at the top of the detail puts the cursor on the title in the row at once; the sidebar icon does not light up in between.
- Marker: `FocusReturnLogic.detailKey(FocusReturnLogic.DetailTarget.DIRECTOR, d.id.toString())` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (!showActions) { onRestoreOpen?.invoke(); return@LaunchedEffect }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `onRestoreOpen = { open = true }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `val moved = runCatching { posterReq.requestFocus() }.getOrDefault(false)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `modifier.width(116.dp).focusZoom { s }` in `app/src/main/java/com/ipvio/stream/CastUi.kt` (T-229: the shared drawn zoom replaced the layer after `clickable`)
- Test steps (**not device tested**, Fire TV): 1. Home > a movie with a director: OK on the director's name, Back: the cursor is on the director. 2. Series > Categories > a category in the cinema view: Down to the detail, OK on a director, Back: the detail is open and the cursor is on the director. 3. Same detail page: Down to "Cast", Down to "Similar titles in your playlist", Up, Up to the director, Down to the first person, Down: the cursor is in "Similar titles in your playlist", not on the second person. Repeat from a person with a short name next to one with a two-line name. 4. Cinema view: Down to the detail, then Back; again Down, then Up at the top button: the cursor goes straight to the title in the row, the "Series" icon of the sidebar never lights up. 5. Cast card: OK, Back: still lands on the card (unchanged).
- Status: not device tested. JVM test `FocusReturnLogicTest` (4) run with kotlinc 2.0.21. Known limit: on the full detail page a trailer that already plays in the header hides the director chips; then Back falls back to "Play" after 5 s as before.

### B-244 Cursor stays on screen when Downloads episodes close, after "Remove from “Recently watched”", and in the search people row (T-226)

- Expected: 1. Downloads tab: open the episodes of a series; the first episode is focused at once. "Back" (button) or the Back key closes the list and the cursor is on that series' button again; the Back key no longer leaves the Downloads tab while episodes are open. 2. Detail page of a title in "Recently watched": "Remove from “Recently watched”" removes it and the cursor is on the button to its left (or on "Play"), not in the sidebar. 3. Search with people hits: Down in the people row leaves the row; it never moves to the next person.
- Marker: `androidx.activity.compose.BackHandler(enabled = FocusReturnLogic.episodesBackCloses(openKey, open != null)) { closeEpisodes() }` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Marker: `PillButton("Folgen anzeigen", rowFocus.target("s:$key"), light = true) { park.park(); openKey = key }` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt` (integration of T-227 and T-230: Back returns through the row focus of T-227, and the focus is parked on the "Total" line while the rows are swapped, see B-248)
- Marker: `val moved = runCatching { fm.moveFocus(androidx.compose.ui.focus.FocusDirection.Left) }.getOrDefault(false)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `modifier.width(w).focusZoom { s }` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt` (T-229: the shared drawn zoom replaced the layer after `clickable`)
- Test steps (**not device tested**, Fire TV): 1. Download two episodes of a series. Downloads tab: OK on the button next to the series: the first episode has the cursor (no sidebar flash); press "Back": the cursor is on the same series button. Open again, press the Back key: the list closes, the tab stays open; Back again leaves the tab as before. 2. Watch a movie briefly, open its detail page, OK on "Remove from “Recently watched”": the button goes away, the cursor is on the button to its left. 3. Search for an actor's name: in the people row press Down from each person: the cursor leaves the row.
- Status: not device tested. JVM test `FocusReturnLogicTest` (5) run with kotlinc 2.0.21.

### B-245 Cursor moves to a neighbour before a row removes itself (Downloads, profiles, MDBList lists, VPN, favourites, "Continue watching") (T-227)

- Expected: after a delete or remove the cursor is on a neighbouring element, never in the sidebar. 1. Downloads tab and Settings > Downloads: the second press on "Delete" ("Really? OK to confirm") removes the download and the cursor is on "Delete" of the next row, else of the row before; the last download of the settings list gives the cursor to the element above ("Download only on Wi-Fi"). In an open series, deleting an episode puts the cursor on "Delete" of the next (or previous) episode; deleting its last episode closes the list (the series is gone) and the cursor goes to the row after the series in the overview (else the one before). 2. Settings > Profiles: "Delete" puts the cursor on "Rename" of the next profile (else the previous one). 3. Settings > API keys > MDBList lists: "Remove list" puts the cursor on "Remove list" of the next list (else the previous one); the last list gives it to "Add list". 4. Settings > VPN: "Delete VPN configuration" moves the cursor down to "Start import over Wi-Fi" (or the button of the running import) before the configuration goes. 5. Favourites tab: "Remove from favorites" on the last card of a section (channels, movies, series) puts the cursor on the card before it; on other cards the next card moves into the slot and keeps the cursor, as before. 6. Home > "Continue watching": long OK on the last card puts the cursor on the card before it; on the only card the cursor goes to the row below (else above); other cards work as before. The confirm state ("Really? OK to confirm") stays with its own download or profile row.
- Marker: `fun targets(index: Int, count: Int, slotKeeps: Boolean): List<Int>? {` in `app/src/main/java/com/ipvio/stream/FocusRemoveLogic.kt`
- Marker: `fun before(keys: List<String>, removed: String, fallback: () -> Boolean = { false }): Boolean {` in `app/src/main/java/com/ipvio/stream/FocusRemove.kt`
- Marker: `ConfirmPill("Löschen", modifier = deleteMod) { beforeDelete(); DownloadStore.removeId(ctx, r.id) }` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Marker: `val next = FocusRemoveLogic.targetKeys(overviewKeys, "s:" + open.first, slotKeeps = false)?.firstOrNull()` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt` (since the T-230 integration the focus is parked first, so the list can close without a flash)
- Marker: `profileFocus.before(profileKeys, p.id.toString())` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `listFocus.before(listKeys, r.key) { addList.takeFocus() }` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `fm.moveAway(androidx.compose.ui.focus.FocusDirection.Down)` in `app/src/main/java/com/ipvio/stream/VpnSettings.kt`
- Marker: `FavFocus.request(prev)` in `app/src/main/java/com/ipvio/stream/FavReorder.kt`
- Marker: `val cardFocus = rememberFocusRemove(slotKeeps = true)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**, Fire TV): 1. Download three movies. Downloads tab: "Delete" twice on the middle one: the cursor is on "Delete" of the next movie; delete the last movie: the cursor is on "Delete" of the one above. Same in Settings > Downloads; delete the last download there: the cursor is on "Download only on Wi-Fi". 2. Download two episodes of one series and one movie below it. Open the episodes, delete the first: the cursor is on "Delete" of the other episode; delete that one: the episode list closes and the cursor is on the movie's "Delete" (a short sidebar flash can remain, see status). Check that "Back" and the Back key in an open series still work as in B-244. 3. Create three profiles, Settings > Profiles: delete the middle one: the cursor is on "Rename" of the next profile; delete the last one: "Rename" of the profile above. 4. With an MDBList key add two lists, remove the first: the cursor is on "Remove list" of the other; remove it: the cursor is on "Add list". 5. Settings > VPN with a configuration: "Delete VPN configuration" twice: the cursor is on "Start import over Wi-Fi". 6. Favourites tab with three favourite movies: Menu key (or long OK) on the last one > "Remove from favorites": the cursor is on the card before it; on the first card: the next card takes its place with the cursor (as before). Repeat for the channels section. 7. Home > "Continue watching" with three titles: long OK on the last card: the cursor is on the card before it; with one title left: long OK: the cursor is in the row below. 8. Phone (touch): delete and remove still work by tap and long press; no focus frame appears.
- Status: not device tested. JVM test `FocusRemoveLogicTest` (6) run with kotlinc 2.0.21. Known limits: when the last episode of a series is deleted, the overview is built new, so the cursor is set right after the change (one frame in the sidebar may remain, same limit as B-244 until the shared "park the focus" helper of T-230); when the last favourite of a section or the only download in the Downloads tab goes, nothing else in that section can take the cursor (the Downloads tab then has only the sidebar left). Download and profile rows now have keys, so the "Really? OK to confirm" state stays with its row.

### B-246 Sidebar: Right goes back to the element the cursor came from (T-228)

- Expected: on every screen with a sidebar, move the cursor into the content, press Left (Right for a sidebar on the right, Up for a sidebar at the top) into the sidebar, optionally move Up or Down there, then press Right (the "out" key): the cursor is on the element it came from, not on the element next to the sidebar icon. Covered: Home and "Recently watched" (rows as before via the remembered card), the settings tab and its open pages (rows and tabs; on a page with tabs Right lands on the open tab, B-180), Movies / Series ("All Movies" grid, filter pills and active-filter chips, cinema view title row), the category pages (category list, titles next to it, category tiles), Search (result rows and people row) and the Downloads tab. Picking a sidebar entry still goes to the new screen's start element. Elements outside these lists (search panel on the left, search tiles and hero buttons, header buttons, category pills) keep the old behaviour.
- Marker: `SidebarReturnLogic.firstThatWorks(` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `if (it.hasFocus && !focusIn) SidebarReturn.memory.sidebarEntered(Calm.keyCount)` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `SidebarReturn.memory.reset()` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `fun Modifier.returnLevel(): Modifier` in `app/src/main/java/com/ipvio/stream/Nav.kt`
- Marker: `fun onKey() { lastKeyMs = SystemClock.uptimeMillis(); keyCount++ }` in `app/src/main/java/com/ipvio/stream/Calm.kt`
- Marker: `{ LazyColumn(Modifier.returnLevel().fillMaxSize()` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `Row(Modifier.fillMaxWidth().returnLevel().horizontalScroll(rememberScrollState())` in `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`   // second returnLevel removed in 27d5d8bc (Fire TV)
- Marker: `modifier = Modifier.returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the card` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `modifier = Modifier.returnLevel().fillMaxSize()   // T-228: Right from the sidebar back to the title` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `LazyColumn(Modifier.returnLevel().width(250.dp).fillMaxHeight(), state = catState,` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `LazyColumn(Modifier.returnLevel().fillMaxWidth(), state = state, contentPadding = PaddingValues(bottom = sk(48)))` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `.returnLevel().verticalScroll(rememberScrollState()),   // T-228` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Test steps (**not device tested**, Fire TV, sidebar on the left; then once with the sidebar on the right and at the top): 1. Settings > View (a page with tabs): Down to the fourth row, Left into the sidebar, Down twice, Right: the cursor is on the fourth row (before: the row next to the icon). Same from a tab other than the first: Right lands on the open tab. 2. Settings start page: on a tile, Left, Right: the same tile (unchanged). 3. Movies > "All Movies": Down to the third row of the grid, a card in the third column, Left until the sidebar opens, Right: the same card. Repeat in the cinema view (title row). 4. Movies > Categories (list view): on a category in the middle, Left into the sidebar, Right: the same category (before: the category at the height of the icon). Left from the first column of the titles still goes to the category (B-001). Tile view: on a tile in the second row, Left until the sidebar, Right: the same tile. 5. Search "star": Down into a result row, Right three times, Left until the sidebar, Right: the same result card, not the search field. People row: the same person. 6. Downloads tab (one download needed): on the second row's button, Left, Right: the same button. 7. Home: a card in the second row, Left, Right: the same card (unchanged). 8. Pick another sidebar entry: the new screen opens with the cursor on its usual first element. 9. Live TV: Left from a channel to the category and to the sidebar, Right: as before (B-003 unchanged). 10. Search: from the search field Left to the sidebar, Right: the search field (old behaviour).
- Status: not device tested. JVM test `SidebarReturnLogicTest` 7/7 run with kotlinc 2.0.21.

### B-247 Zoomed buttons, pills and cards: the cursor moves by the real size, the zoom looks the same (T-229)

- Expected: every button, pill, tab, chip, row and card that grows on focus looks exactly as before (same zoom, pulse, white fill, borders, rounded corners and press overlay; lists scroll as far as before so the zoomed card is not cut off). The D-pad now moves by the real size: on a page with stacked buttons of different widths (settings, dialogs) Right on a short button moves to the element to its right or does nothing, it no longer jumps down to a wider button; Down in a row of cards of mixed heights leaves the row instead of moving sideways. List rows that zoom from their left edge (episode rows, channel rows in Live TV) still grow to the right.
- Marker: `fun Modifier.focusZoom(pivotX: Float = 0.5f, scale: () -> Float): Modifier =` in `app/src/main/java/com/ipvio/stream/FocusZoom.kt`
- Marker: `.focusZoom { s }` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `modifier.focusZoom { s * pulse.scale }` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Marker: `.focusZoom(pivotX = 0f) { sc }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `ZOOM BEFORE FOCUS NODE` in `.claude/scripts/focus-check.py`
- Test steps (**not device tested**, Fire TV): 1. Home: move along a poster row, a channel row and the hero buttons; the zoom, the white frame and the pulse look as before; at the right end of a row the focused card is fully visible. 2. Settings: find a page with buttons of different widths stacked above each other, focus the shorter upper one and press Right on a short button: the cursor does not jump down to the wider button below. 3. Detail page of a series: episode rows grow to the right as before; Down from the last button above the episodes reaches the first episode. 4. Live TV: channel rows and category rows zoom as before; in the move mode of a category (long OK) the lifted row looks as before. 5. Search: keyboard keys, the "Sports" card, the hero buttons and the people row zoom as before; Down from a person leaves the row. 6. Settings > View: "Cards" / theme cards and colour swatches zoom as before. 7. Press OK on any zoomed button: the short press overlay keeps the shape of the button (no square corners).
- Status: not device tested. JVM test `FocusZoomLogicTest` 5/5 run with kotlinc 2.0.21. The player buttons followed in T-231 (B-251).

### B-248 No sidebar flash when content under the cursor is replaced (T-230)

- Expected: when a screen replaces the element under the cursor, the cursor goes straight to the new content; the sidebar never lights up (or opens) in between, and the cursor never stays in the sidebar. Cases: 1. Settings: open a page from a tile, Back (key or arrow) to the overview: the cursor is on the page's Back arrow, then on the same tile again. 2. Movies / Series > Categories (list view): open a folder row ("FR ›"), Back: the cursor is on the first row of the folder, then on the first row of the list. 3. Choose content (step 2): open a folder tile, Back: the cursor is on the folder's first tile, then on the folder tile again. 4. Add playlist (TV): the button for the manual entry, Back: the cursor is on the first mode choice, then on that button again. 5. Downloads tab: the episodes button of a series, Back: first episode, then the series button again (B-244). 6. the "Live preview" bar of the view settings: the first control is focused as soon as the bar shows.
- How: `FocusPark.park()` moves the focus to an invisible anchor of the screen before the change, `FocusPark.land()` moves it to the new target as soon as it is laid out (`FocusPark.kt`, reasons from the Compose 1.12.1 sources in its KDoc).
- Marker: `fun Modifier.focusParkAnchor(park: FocusPark): Modifier =` in `app/src/main/java/com/ipvio/stream/FocusPark.kt`
- Marker: `if (FocusSwapLogic.swapParks(page, p)) park.park()` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `BackHandler(enabled = folder != null) { park.park(); folder = null }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `BackHandler(enabled = openFolder != null) { park.park(); openFolder = null }` in `app/src/main/java/com/ipvio/stream/ContentChoiceScreen.kt`
- Marker: `if (back == AddPlaylistStepLogic.Back.TO_STEP_ONE) { park.park(); manual = false }` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Marker: `val closeEpisodes: () -> Unit = { park.park(); backKey = openKey; openKey = null }` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Test steps (**not device tested**, Fire TV; best with the sidebar showing its labels, so a flash is easy to see): run cases 1 to 6 above several times with quick key presses, also with the sidebar on the right. Watch the sidebar: no icon lights up, the bar does not start to open. After each step press Down once: the cursor moves inside the new content (it was not left on an invisible element). Settings: also open "Playlists" and use its link to "Genres & categories" (page switch from inside a page), and "Profiles" / "Parental control" / "Boomer Mode" actions that return to the overview.
- Status: not device tested. JVM test `FocusSwapLogicTest` run with kotlinc 2.0.21. Known limit: on touch the content choice heading can scroll out of view; then the swap works as before (focus set after the change).

### B-249 Rows remember the chosen element: cast / similar titles, person tabs, Sports Hub tabs, filter pills, header tabs (T-230)

- Expected: 1. Detail page: in "Cast" move right to the third person, Down to "Similar titles in your playlist", right to the fourth title, Up: the cursor is on the third person again; Down: on the fourth title again (before: the card that happened to be above / below). Back from a person page or a similar title still lands on the card that was opened (DetailFocus, B-243). 2. Person page: with "Filmography" open, Down into the titles, Up: the cursor is on "Filmography", also when the first title sits under "Overview". 3. Sports Hub: with a tab open (e.g. "Schedule"), Down into the content, Up: the cursor is on that tab. On "Live", Down from the tab still goes to the sport filter first. 4. Movies / Series > a title list: focus "Genre" in the filter row, Down into the grid, scroll, Up from the first grid row: the cursor is on "Genre". Back still goes to "Sort" ("Back = Filters"), Menu too. 5. Movies / Series home: focus "Top rated" in the header, Down into the rows, Up into the header from below the tabs: the cursor is on "Top rated". Back from "All Movies" still highlights the tab that opened it.
- Sideways (Left / Right) and direct jumps (sidebar Right, "Back = Filters", return from a sub page) keep their own target.
- Marker: `fun Modifier.enterRemembered(choice: FocusChoice): Modifier =` in `app/src/main/java/com/ipvio/stream/FocusPark.kt`
- Marker: `fun rowEntersRemembered(dir: Dir): Boolean = dir == Dir.UP || dir == Dir.DOWN` in `app/src/main/java/com/ipvio/stream/FocusSwapLogic.kt`
- Marker: `Modifier.offset(x = -RowEdge).focusRestorer(), state = state,` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Marker: `Row(Modifier.fillMaxWidth().enterRemembered(tabChoice), horizontalArrangement = Arrangement.spacedBy(8.dp)) {` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Marker: `tabChoice.target = if (!oldChannels) ContentFocus.req else channelTabReq` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `Modifier.offset(x = (-14).dp).enterRemembered(pillChoice)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `Row(Modifier.enterRemembered(tabChoice), horizontalArrangement = Arrangement.spacedBy(dpx(8)), verticalAlignment = Alignment.CenterVertically) {` in `app/src/main/java/com/ipvio/stream/Header.kt`
- Test steps (**not device tested**, Fire TV): cases 1 to 5 above; in each row also press Left / Right at both ends (the sidebar and the neighbouring elements are reached as before) and come from the sidebar with Right (the sidebar's own target, unchanged).
- Status: not device tested. JVM test `FocusSwapLogicTest` run with kotlinc 2.0.21. `focus-check.py` 0 findings.

### B-250 Own channel lists: the cursor stays on a moved channel; dialogs take the focus at once (T-230)

- Expected: 1. Live TV > an own channel list: menu on a channel, "Move up" (or "Move down"): the channel moves and the cursor stays on it (before: the rows were rebuilt and the cursor could land elsewhere). 2. Dialogs that put the cursor on their first button (update prompt, "What's new", loading screen buttons, trailer, guide picker, playlist edit, playlist selection, phone remote, screen fit, sports alerts, Boomer Mode, content choice, "Reset all", the name dialog of own lists, the big QR code): the button is focused as soon as the dialog shows; an OK pressed right after opening works on it (before: a fixed wait of 50 to 300 ms).
- Marker: `val ownKeys = remember(list, curList != null) { if (curList != null) FocusSwapLogic.uniqueKeys(list.map { it.id }) else emptyList() }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `fun waitMs(oldDelayMs: Long): Long = maxOf(oldDelayMs, MIN_WAIT_MS)` in `app/src/main/java/com/ipvio/stream/FocusSwapLogic.kt`
- Marker: `LaunchedEffect(upd) { focusSoon(FocusSwapLogic.waitMs(150))` in `app/src/main/java/com/ipvio/stream/UpdatePrompt.kt`
- Test steps (**not device tested**, Fire TV): 1. Make an own list with three channels, move the middle one up and down several times: the cursor stays on it, no sidebar flash. A list with the same channel twice still opens (no crash). 2. Open each dialog above and press OK at once: the first button reacts. On a slow box the dialogs still get their focus (the request keeps trying for at least 300 ms).
- Status: not device tested. JVM test `FocusSwapLogicTest` run with kotlinc 2.0.21. Not changed on purpose: "Continue watching" and the home card rows keep index keys (a keyed row follows its first visible title, so a title moved to the front would be hidden; see `docs/tasks/T-230-focus-swaps-memory.md`).

### B-251 Player buttons and skip pill: the cursor moves by the real size, the zoom looks the same (T-231)

- Expected: in the player the focused round button (control bar) and the skip pill ("Skip intro", "Next episode") grow and look exactly as before. The remote moves between them by their real size: Left and Right along the bar go to the next button, Up from the bar reaches the skip pill when it shows, Down goes back to the bar.
- Marker: `// T-231 (focus audit B5): zoom drawn inside the focus node, so the focus search sees the real size (see FocusZoom.kt)` in `app/src/main/java/com/ipvio/stream/PlayerControls.kt`
- Marker: `# T-231: the player buttons (PRoundButton, PSkipPill) use focusZoom now; nothing is open` in `.claude/scripts/focus-check.py`
- Test steps (**not device tested**, Fire TV): 1. Play a movie, show the controls: move Left and Right along the whole bar: each button grows and turns white as before, no button is skipped. 2. Play an episode with an intro marker: when "Skip intro" shows, press Up from the bar: the pill takes the cursor and grows a little; OK skips. Down: back on the bar. 3. Near the end of an episode: "Next episode" pill: same check. 4. Live channel: "Channel list" and "TV guide" still open their panels.
- Status: not device tested. Script check `focus-check.py` 0 findings, 0 known open.

### B-252 Sports Hub with a very large playlist: no freeze while the sports channels are found (T-232)

- Expected: opening the Sports Hub, a game list, "Watch live", or pressing OK on a goal or kick-off alert never blocks the remote, also with 56,000 live channels or more. The sports channels of the playlist are filtered once per channel list in the background; until that is done (a few seconds after a new list on a slow box) a game may show no channel when its only match is a channel name, then the same channels appear as before. TV guide matches and channels you assigned by hand show at once. The matching rules, the channel order and the hits are unchanged.
- Marker: `if (Looper.myLooper() == Looper.getMainLooper()) {` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `if (sportCh == null) { sportReady; return out.distinctBy { it.ch.id } }` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `class SigOnce<T : Any> {` in `app/src/main/java/com/ipvio/stream/SportWatchLogic.kt`
- Marker: `remember(a, SportWatch.version, SportWatch.sportReady) { SportAlerts.jumpTarget(a) }` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Test steps (**not device tested**, Fire TV): see `docs/tasks/T-232-sport-hub-anr.md`.
- Status: not device tested. JVM test `SportWatchLogicTest` 7/7 (kotlinc 2.0.21).

### B-253 Genre detection finishes: genres and countries in one step, no endless retries (T-233)

- Expected: with a TMDB key, the automatic genre detection works on the titles that are new or still without a country. Each title gets its genres (search) and its countries (details) in the same step; there is no separate countries pass any more. A title whose search returns results but no match is stored as "not found" and is not searched again until its miss expires. A title whose stored file is missing gets its country from the cached TMDB id, and its description still loads when it is opened. Opening a movie stores its countries. A list with no new titles sends no TMDB request. Each pass writes a line to Settings > Diagnostics and to the log (tag `IPVIO-META`): titles, done, without genres, without country, not found, and at the end the TMDB requests and the time. Without a TMDB key nothing runs (unchanged).
- Marker: `ClassifierLogic.needsWork(states[x])` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `MetaRepo.basic(ctx, it); MetaRepo.fillCountry(ctx, it)` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `val best = MatchLogic.pick(i.title, if (tv) null else i.year, cands) ?: run {` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Marker: `val m = memGet(k) ?: load(ctx, k) ?: slim[k]?.copy(extended = false) ?: return` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Marker: `fun needsWork(s: State): Boolean` in `app/src/main/java/com/ipvio/stream/ClassifierLogic.kt`
- Test steps: 1. With a TMDB key and a large list, leave the app on the home screen (nothing playing) until the badge "Detecting genres" is gone. 2. Settings > Diagnostics: the "Genre detection end" line shows 0 without genres and 0 without country (or only titles whose request failed), and some "not found". 3. Restart the app: the "start" line shows 0 without genres and 0 without country, and no new end line with requests. 4. Movies > filter > country: the list of countries is complete. 5. Without a TMDB key: no "Genre detection" line. 6. Open a movie whose description was never loaded: the description appears.
- Status: not device tested.

### B-254 A stalled movie reconnects at the same place; streams use the playlist's identifier (T-235)

- Expected: a movie, episode or catch-up show that keeps buffering for 30 s on a slow connection reconnects ("Connection stalled – trying again (1/2)") with a new request and continues at the same place, not from the start. A hard stall (no data) still reconnects after 15 s as before. Every stream request (player, picture in picture and split view, live preview, live rewind buffer and recordings, the format line on the detail page, downloads) carries the identifier the playlist was loaded with: "VLC/3.0.21 LibVLC/3.0.21" by default, "IPVIOStream/<version>" when the playlist uses "Identifier: IPVIO", the MAG box value for a Stalker portal; a stream on another host gets the VLC value.
- Marker: `if (cur.live && cur.archive == null) LiveTimeshift.reconnect(player) else reconnectStalled(player)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `StallReconnectLogic.Action.RESTART_AT_POSITION -> {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `val http = PlayerUaHttp.wrap(ctx, plainHttp)` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
- Marker: `DefaultDataSource.Factory(app, PlayerUaHttp.wrap(http) { PlayerUaHttp.sources(app) })` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `val ua = PlayerUaLogic.forStream(url, PlayerUaHttp.sources(c), BuildConfig.VERSION_NAME)` in `app/src/main/java/com/ipvio/stream/LiveTap.kt`
- Test steps (mock provider, `docs/testing/mock/README.md`): 1. `{"vod_stall_after_kb": 2048, "vod_trickle": true}`, play a movie: after the message the log shows a second request for the same URL and playback goes on from about the same second. 2. `{"vod_stall_after_kb": 2048}`: reconnect after 15 s with `Range: bytes=2097152-`. 3. `{"require_ua": "VLC/"}`: movie, episode, live channel, zapping, live with "Rewind live TV" on, the detail page format line and a download all work; the log shows `VLC/3.0.21 LibVLC/3.0.21`. 4. Playlist with "Identifier: IPVIO" and `{"require_ua": "IPVIOStream/"}`: live plays, the log shows `IPVIOStream/<version>`.
- Status: emulator tested (Android TV API 34, mock provider, 12 Dec 2026); not tested on a real device.
### B-255 Guide matching: decorated channel names find their guide channel (T-237)

- Expected: a live channel without a usable tvg-id gets the programme of the guide channel with the same plain name when its name carries decoration: superscript quality letters ("DAZN 1 ᴴᴰ", "Sky Sport 1 ᵁᴴᴰ"), a trailing country or language tag in brackets or after a bar or dash ("DAZN 1 (DE)", "DAZN 1 [DE]", "DAZN 1 | DE", "DAZN 1 - DE"), or a leading tag with symbols ("⚽ DE: DAZN 1"). The Sports Hub then finds the game on that channel through its programme. Names that merely end in another word ("DAZN | Extra", "Sport (1)") and different channels ("Eurosport 2") are not merged. A name that several guide channels share is still taken only when the guide ID's country fits the channel language. Stored guide data is matched again once after the update.
- Marker: `internal fun foldDecorative(s: String): String` in `app/src/main/java/com/ipvio/stream/EpgMatchLogic.kt`
- Marker: `private fun stripTrailingTag(t: String): String` in `app/src/main/java/com/ipvio/stream/EpgMatchLogic.kt`
- Marker: `EpgMatchLogic.RULES` in `app/src/main/java/com/ipvio/stream/EpgCacheLogic.kt`
- Test steps (**not device tested**, TV and Fire TV, needs a playlist without tvg-ids or with wrong ones and a guide address): 1. Settings > Live TV: set a guide address, load the playlist. 2. Open the TV guide on a channel named like "DAZN 1 (DE)" or "DAZN 1 ᴴᴰ": it shows the programme of "DAZN 1" (before: empty). 3. Open the Sports Hub with a game that DAZN shows: the game offers that channel. 4. A channel such as "Eurosport 2" still shows its own programme, not that of "Eurosport". 5. Update from the previous version with a stored guide: the guide reloads once, nothing is lost.
- Status: not device tested. JVM tests `EpgMatchLogicTest` and `EpgCacheLogicTest` and `EpgOverrideLogicTest` run with kotlinc 2.0.21 (11 + 14 + 14 cases, all passed); Gradle not run. Related: B-040 (games find their channel on every channel).
### B-256 Subtitle languages chosen freely, apart from the app language (T-238)

- Expected: Settings > sound and subtitles: "Subtitle language" lists every language of the subtitle services, named in the app language; "Second subtitle language" and "Third subtitle language" add more in order; "Search only my subtitle languages" leaves the app language and English out of the subtitle search. The app language does not change. The rows show also when subtitles are off.
- Marker: `AppSettings.subSearchLangs()` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `SubLangLogic.named(Lang.locale())` in `app/src/main/java/com/ipvio/stream/SettingsExtra.kt`
- Test steps (**not device tested**): 1. App language English, subtitle language Finnish, second Swedish. 2. Play a movie > Audio & subtitles > search subtitles: Finnish results first, then Swedish, then English. 3. Switch "Search only my subtitle languages" on: only Finnish and Swedish. 4. The app stays in English. 5. Settings reset of the audio and subtitle group clears the second and third language and the switch.
- Status: not device tested.
### B-257 Technical info shows the frame rate also when the stream does not announce one (T-239)

- Expected: the player's technical info shows "Video: <codec> <width>×<height> <fps> fps". When the stream announces its frame rate, that number is shown. When it does not (typical live channels), the app measures the shown frames per second and shows it with "≈" in front (e.g. "≈ 50 fps"), rounded to a common rate. While paused, buffering or right after a seek, and during the first seconds, it shows "?".
- Marker: `FpsMeasure.measure(samples)` in `app/src/main/java/com/ipvio/stream/PlayerTech.kt`
- Marker: `TechText.fpsOrMeasured(vf.frameRate, measured)` in `app/src/main/java/com/ipvio/stream/PlayerTech.kt`
- Test steps (**not device tested**): 1. Settings: turn on technical info. 2. Play a live channel: within about 3 s the Video line shows "≈ 25 fps" or "≈ 50 fps" instead of "?". 3. Play a movie that announces its rate: the plain number (e.g. "24 fps") shows, no "≈". 4. Pause: the number falls back to "?" and returns after resuming. 5. Switch channels: no stale number from the previous channel.
- Status: not device tested.

### B-262 Trailer button always asks: play in app or open with YouTube, also on TV and with automatic trailers on (T-244, #339)

- Expected: the "Trailer" button on the detail page (also from the cinema view) opens a small menu on every device with "Play in app" and "Open with YouTube". On TV it no longer opens YouTube at once when "Play trailers automatically" is on. That setting still controls only the preview behind the header (after 2 s, while the header buttons are selected), as in B-233. "Play in app" starts the trailer in the app; "Open with YouTube" opens YouTube; Back returns to the detail page. This reverses the direct YouTube path of T-032 on purpose (issue #339, maintainer decision: option A).
- Marker: `if (DetailTouchLogic.trailerButtonAsks()) trailerMenu = true else openTrailer(ctx, meta?.trailerKey, item.title)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (**not device tested**): 1. Settings: "Play trailers automatically" on (default). Open a movie with a trailer and press "Trailer": the menu "Play in app" / "Open with YouTube" appears. 2. "Play in app": the trailer plays in the app; Back returns to the detail page. 3. "Open with YouTube": YouTube opens; Back returns to the detail page. 4. Setting off: "Trailer" shows the same menu. 5. Cinema view: open a title, press "Trailer": the menu appears and both choices work. 6. Fire TV: the menu fits the button row, the first entry has focus, Back closes the menu without starting anything.
- Status: not device tested.
### B-258 MDBList ratings in the IMDb and Rotten Tomatoes row on the detail page (T-240, issue #338)

- Expected: on the detail page, with an MDBList key, the MDBList ratings (Metacritic, Letterboxd, Trakt, Roger Ebert, MyAnimeList, in that order) are in the same row as IMDb and Rotten Tomatoes, after a divider, as text with English labels, e.g. "IMDb 7.1 | tomato icon 92% | Metacritic 75 Letterboxd 4.0 Trakt 78%". No logos. The ratings are not focusable on TV. Without a key, while loading or on a failed call the row shows only IMDb and Rotten Tomatoes, as before. Home cards and the big picture do not show MDBList ratings.
- Marker: `ScoreRow(m, 17, mdb)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `mdb: List<Pair<String, String>> = emptyList()` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `fun chips(ratings: List<Rating>): List<Pair<String, String>> =` in `app/src/main/java/com/ipvio/stream/MdbListLogic.kt`
- Test steps (**not device tested**): 1. Settings > API keys: save an MDBList key. 2. Open a movie that has Metacritic and Letterboxd ratings: IMDb, Rotten Tomatoes and the MDBList values are in one row. 3. On a phone in portrait and landscape: the row wraps or fits, no button is pushed out of view. 4. On a TV or Fire TV: moving the focus over the detail page is unchanged. 5. Remove the MDBList key: the row shows only IMDb and Rotten Tomatoes. 6. Home rows and the big picture show no MDBList values.
- Status: not device tested. JVM tests `MdbListLogicTest` 28/28 run with kotlinc 2.0.21 (not Gradle). Compose files parse; full type check needs Gradle.

### B-264 Home "Recently added" row: database lists, undated lists spread over the categories (T-246, #219)

- Expected: the home row "Recently added" of Movies and Series shows the first titles of the "Recently added" page: in the database mode it reads the whole database in the page's order (`HomeDb.newest`), not the in-memory window. With provider dates, the newest titles come first across all categories. Without any date (provider without an added date, M3U), the row spreads its titles over the provider categories in turn (one title per category, round robin), so it no longer shows only the last category block. Adult titles stay out of the row when parental control keeps them off the home pages. Assumption: the playlist type of the reporter of #219 is unknown; the rule is chosen so that it fits both cases.
- Marker: `// T-246 (#219): home row reads the database lists in the database mode (HomeDb.newest)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `// T-246 (#219): undated lists spread over the provider categories (round robin)` in `app/src/main/java/com/ipvio/stream/RecentSortLogic.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Xtream playlist with dates, Movies: the first cards of the home row "Recently added" match the first titles of the "Recently added" page (header tab). Same for Series. 2. Large playlist in the database mode: the row shows titles of more than one provider category at the front and matches the page. 3. Undated playlist (M3U, or Xtream without the added date): the row shows titles from several categories, not only the last one of the playlist. 4. Open "More" on the row: the page opens with the same first titles. 5. Parental control "never on the home pages": no adult title in the row.
- Note: for undated lists the page "Recently added" keeps the old order (last playlist entries first), so the row and the page can differ there. Intended for now; the maintainer decides whether the page follows.
- Status: not device tested. JVM `RecentSortLogicTest` 11/11 run with the bundled Kotlin 2.0.21 compiler (the Android files are not compiled here).


### B-265 Texts without a row are English in the English UI, and a check finds new ones (T-247)

- Expected: in the English UI no screen shows German text. The 23 texts found for issue #284 (catch-up page, layout hints, Genres & categories hints, end-time hints, "Account" group, "Category" dropdown, "As before (per tab)" and others, see `docs/tasks/T-247-untranslated-texts.md`) show their English rows. The German UI is unchanged. New lines of the "Continue watching" log (Settings > Diagnostics) and the Stalker notes are English in every language; lines stored earlier stay German. Every other language shows its own translation (written by the assistant, not checked by native speakers). `.claude/scripts/untranslated-check.py` reports 0 findings.
- How: rows in `DictT247.kt`, registered by `loadT247Texts()` in `Lang.kt`; the German key is the text of the code, unchanged.
- Marker: `loadT247Texts()` in `app/src/main/java/com/ipvio/stream/Lang.kt`
- Marker: `fun loadT247Texts() {` in `app/src/main/java/com/ipvio/stream/DictT247.kt`
- Test steps (**not device tested**, Fire TV): set the app language to English and open the screens listed under "Device test" in the task file; none shows German. Switch to German: the texts are as before.
- Status: not device tested. `DictT247Test` 7/7 and `untranslated-check.py` 0 findings run in the session.


### B-259 Start explains in the log why the stored playlist was not used from the cache (T-241, #217)

- Expected: at every start Settings > Diagnostics shows a line "Start: refreshMode=… skipDownload=… dbMode=… listMode=… contentChoice=… mergeSeasons=… hidden=[…]". When the stored list is used straight from the cache, the log also has the line "cache: …". When it is not, a line "Start: stored list not used from cache (<reason>)" follows: no cache file, header unreadable, language/content set differs (with both sets), old cache too big, cache could not be read, database mode download, or the stored list could not be written. The playlist address is never logged. Nothing else changes: the same files, formats and decisions as before.
- Marker: `CacheStartLogic.miss(CacheStartLogic.HIDDEN_DIFFERS` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `CacheStartLogic.context(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Settings > Playlist > refresh: "Daily" with a set hour before now. 2. Open the app, let the list load, close it fully, open it again. 3. Settings > Diagnostics: a "Start:" settings line and a "cache:" line, no "parsed:" line. 4. Delete the playlist's stored data (or clear app data except the login) and start: "stored list not used from cache (no cache file)". 5. Change the language choice, restart: the cache is rebuilt once; the log may show "language/content set differs". 6. Mode "At every start": "parsed:" at each start is expected.
- Status: not device tested.

### B-263 Sidebar: open width fits the translated labels in Arabic and Hebrew (issue #331, T-245)

- Expected: with the app language set to Arabic or Hebrew, the open sidebar ("always with text" or expanded on focus) is as wide as its longest translated entry, not as wide as the German keys. All labels are fully visible and the content next to the bar keeps its margin. English, German and the other languages: width unchanged.
- Marker: `fun labelsToMeasure(` in `app/src/main/java/com/ipvio/stream/SidebarWidthLogic.kt`
- Marker: `SidebarWidthLogic.labelsToMeasure(MENU_LABELS` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Settings > Language: set Arabic. Move Left from the content into the sidebar: the bar is narrower than in the screenshot of issue #331 and all entries, including the phone search at the bottom, are readable without cut-off. 2. Same with Hebrew. 3. Settings > View: "Always with text" on: the content starts right after the bar, no overlap. 4. Set English and then German: the sidebar width is the same as before this change (compare with the previous build).
- Status: not device tested. JVM test `SidebarWidthLogicTest` 7/7 run with kotlinc 2.0.21 (Gradle distribution). The Compose measurement and the font difference are **unverified** on device.

### B-272 A provider movie category lists each of its titles once, also when another category has the title (T-240, issue #220)

### B-261 A provider movie category lists each of its titles once, also when another category has the title (T-243, issue #220)

- Expected: Movies > Categories > a provider category (e.g. "4K") shows every title it holds, once per title (versions in HD and 4K and the same title in several languages count as one). A title that is also in an earlier category appears in both categories. The count in the category row equals the number of titles listed. Settings > Show and hide categories is unchanged (it counts raw entries). "All movies", Top rated and the home rows by genre keep one card per title across the playlist. Home rows by provider category are unchanged.
- Marker: `CategoryTitlesLogic.firstPerKeyInGroup(movies0, { it.group })` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val rowMP = if (rm === movies) movieGlobalP else providerGroups(rm)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `fun <T> firstPerKeyInGroup(list: List<T>, group: (T) -> String, key: (T) -> String): List<T> {` in `app/src/main/java/com/ipvio/stream/CategoryTitlesLogic.kt`
- Marker: `fun keepFirstPerLanguage(rowid: IntArray, grp: IntArray?, mkid: IntArray, lid: IntArray, n: Int): BooleanArray {` in `app/src/main/java/com/ipvio/stream/CategoryTitlesLogic.kt`
- Marker: `if (!keepRow[i]) continue` in `app/src/main/java/com/ipvio/stream/BrowseDbLogic.kt`
- Marker: `categoryOnly = grp != null)` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Marker: `BrowseDbLogic.Order.PROVIDER, 0, categoryOnly = true)` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Test steps (**not device tested**, Phone and Fire TV): 1. Note the count of "4K" in Settings > Genres & categories > Show and hide categories > Movies. 2. Movies > Categories > "4K": the list has no title twice; titles that also sit in another category appear there too; the row count equals the number of titles listed. 3. Open one of those titles from both categories: the detail page and the source choice work. 4. Movies > All movies and the home rows: one card per title, as before. 5. Series > Categories: unchanged.
- Database mode (large playlists, option B): the category list, its count and the category preview use the same rule per category (first entry per title and language inside the category). "All movies" in database mode and the stored order of the whole kind keep the whole-playlist rule. No storage format change.
- Status: not device tested. JVM test `CategoryTitlesLogicTest` 10/10 with kotlinc 2.0.21 (the rule on database numbers and on the list). `BrowseDbLogic.kt` and `BrowseDb.kt` only parse-checked here: `BrowseDbLogicTest` (CI) and the device steps are open.

- Status: not device tested. JVM test `CategoryTitlesLogicTest` 6/6 with kotlinc 2.0.21 (the function itself). The database mode (large playlists) is not changed yet (T-243 follow-up).

### B-266 A movie is one title when its name and year are equal; a year-less copy joins the known year (T-243 follow-up, issue #220)

- Expected: "All movies", the provider categories and the home rows by genre show a movie once per title. The same title with the same year is one card, also when one copy has no year in the playlist ("Title" and "Title (2021)" are one card; the year is taken from the other copy). Remakes with two known, different years ("Dune" 1984 and "Dune" 2021) stay two cards. Names that differ only in case, spaces or dash type are the same title. Titles that differ in any other way (for example "Dune" and "Dune Part Two") stay apart. Inside one title the version in the app language is shown (the other languages are on the detail page, "Source"). Provider categories keep a title in every category that holds it (B-261). Series, Top lists and Search are unchanged by this entry.
- Marker: `val titleKey = TitleYearLogic.keyFn(movies0, { it.title }, { it.year })` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val mergeMovies: (List<Item>) -> List<Item> = { LangVersions.mergeByTitle(it, titleKey) }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val movieP = mergeGroups(providerGroups(CategoryTitlesLogic.firstPerKeyInGroup(movies0, { it.group }) { titleKey(it) + "|" + it.lang }), mergeMovies)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `fun <T> keyFn(list: List<T>, title: (T) -> String, year: (T) -> Int?): (T) -> String {` in `app/src/main/java/com/ipvio/stream/TitleYearLogic.kt`
- Marker: `fun mergeByTitle(list: List<Item>, key: (Item) -> String): List<Item> = LangMergeLogic.merge(list, key, { it.lang }, pref(), ::idKey)` in `app/src/main/java/com/ipvio/stream/LangVersions.kt`
- Test steps (**not device tested**, Phone and Fire TV): 1. Find a title that the playlist lists with a year in one copy and without a year in another (or search for "Dune" and look at the years). 2. Movies > All movies: the title is one card. 3. Movies > Categories > a provider category that holds both copies: the title is one card. 4. Open the card: the source list and the language choice on the detail page work as before (same year copies; a year-less copy in another language may not be offered on the detail page, see the status). 5. Remakes: two titles with the same name and different years are both shown. 6. Home rows and "Top rated": one card per title.
- Status: not device tested. JVM test `TitleYearLogicTest` 14/14 with kotlinc 2.0.21 and JUnit 4.13.2 (the key and the merge with `LangMergeLogic`). **Open:** `LangVersions` (detail page, `others`, `inLang`, `langsOf`) still finds the other languages by `Item.mk`. A year-less copy and a copy with a year therefore share a card, but the detail page of the shown copy may not offer the other copy's language. Database mode (large playlists, `merge_key`) is not changed and needs approval.

### B-267 Stalker live streams on the portal host carry the MAC cookie (T-259, #309)

- Expected: a live channel of a Stalker login plays when the portal's stream server needs the same cookie as its own requests. Streams on the portal's host get `Cookie: mac=…` with the login's MAC; streams on any other host (CDNs, backup servers) get no cookie. Movies, series and Xtream playlists: unchanged, since they are on other hosts or already carry their own values. A header set by the caller is kept.
- Marker: `StalkerStreamLogic.cookieFor(spec.uri.toString()` in `app/src/main/java/com/ipvio/stream/PlayerUaHttp.kt`
- Marker: `fun cookieFor(streamUrl: String` in `app/src/main/java/com/ipvio/stream/StalkerStreamLogic.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Stalker login with a portal whose live channels did not play (issue #309): open a live channel. 2. It plays, or the Diagnostics log no longer shows HTTP 401 for it. 3. A movie and a series from the same login still play. 4. An Xtream playlist: live channels play as before.
- Status: not device tested. JVM test `StalkerStreamLogicTest` written, **not run** in this session (no Gradle/Android SDK; the Kotlin compiler on the machine could not build the dependency closure).
### B-273 Frame time log: a "Frames:" line per janky 10 s window (T-262)

- Expected: while the app is in the foreground, Settings > Diagnostics shows one line `Frames: n=<frames> >16ms=<count> >50ms=<count> max=<ms>ms` for each 10-second window that had a frame over 50 ms or five or more frames over 16 ms. A smooth window writes nothing. No visible change otherwise. The listener is removed when the app stops.
- Marker: `if (line != null) Diag.note(line + LoopAnimLogic.logSuffix(LoopAnimCount.active.get()))` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `class FrameStats(` in `app/src/main/java/com/ipvio/stream/FrameStatsLogic.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Open Settings > Diagnostics, note the log. 2. Scroll a large category grid quickly for 20 s. 3. Reopen Diagnostics: one or more "Frames:" lines with plausible numbers appear (only if the device dropped frames). 4. Leave the app on a still screen for 30 s: no new "Frames:" line. 5. Home key and back into the app: the app works as before.
- Status: not device tested. JVM test `FrameStatsLogicTest` 7/7 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. The listener in `MainActivity` is not compiled here (no Android SDK): **unverified**.

### B-274 Movies, episodes and catch-up: playback resumes after a seek only with a buffer reserve (T-269)

- Expected: in a movie, an episode or a catch-up (archive) show, after a seek that leaves no buffer the picture resumes only once about 5 s are buffered, and after the buffer ran empty during playback (spinner) only once about 10 s are buffered (both in playback time: at 2x speed twice as much media). The wait never goes beyond the buffer's byte limit: on a high-bitrate stream with a small buffer (tier 0 box, 4K remux) playback resumes when the byte limit is full, as before. The first start of every stream is not changed (still the short start threshold), also the first start of the next episode, the next movie or a catch-up show opened from a live channel on a player that is already running (R-01: "started" is kept per stream, not per `prepare`), nor a seek while paused (the picture shows as before). Live channels and the extra players (home preview, second picture, multi view) are unchanged.
- Marker: `val reserve = VodBufferLogic.reserveUs(onDemand, started, parameters.playWhenReady, parameters.rebuffering, maxBufferUs)` in `app/src/main/java/com/ipvio/stream/OnDemandLoadControl.kt`
- Marker: `loadControl.setOnDemand(!cur.live || cur.archive != null)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `return OnDemandLoadControl(b.build(), p[1] * 1000L, bytes)` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Test steps (**not device tested**, Fire TV and Android TV): 1. Play a movie, seek forward 10 minutes with the remote: the spinner may stay a moment longer than before, then the picture runs without a new stall in the following 30 s. 2. Repeat on a slow line (or a distant source): after the seek the picture runs smoothly instead of "play 1 s, stall, play 1 s". 3. Pause, seek, stay paused: the picture appears as quickly as before. 4. Start a movie: the start time is the same as before the change. 5. Play a live channel and a catch-up show: live starts and zaps as before; a seek inside the catch-up show behaves like a movie. 5a. (R-01) Play a movie, then the next episode or another movie without leaving the player, and a catch-up show from a live channel: each starts as fast as on `dev` (no 5 s wait). 6. 4K remux on a 1 GB stick: after a seek playback resumes (no endless spinner). 7. Playback speed 2x: seek, the picture resumes without a long wait.
- Status: not device tested. JVM test `VodBufferLogicTest` 15/15 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. `OnDemandLoadControl` is not compiled or run here (no Android SDK, no Gradle): see CI.

### B-275 Frame rate from the first frames' timestamps for streams without a declared rate (T-270)

- Expected: with "Match frame rate" on, a stream whose format reports no frame rate (typical live MPEG-TS) gets its rate from the presentation times of the first 16 rendered frames, snapped to 23.976, 24, 25, 29.97, 30, 50, 59.94 or 60, and the app asks the display for it (`Surface.setFrameRate`, only if seamless, Android 11 and newer). On a 50 fps channel this happens after about 0.3 s. Uneven timestamps (17 and 23 ms in turn) still give 50. A stream that is too irregular, or a rate outside the list, requests nothing and takes back a rate set for the previous channel. Streams that report their own rate are not touched (Media3 handles them). With "Match frame rate" off nothing is requested. Playback, buffers and the decoder are not changed. Log line `IPVIO-FPS` (logcat) shows the rate and the gaps.
- Marker: `FrameRateProbe.install(player) { stillView[0] }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `surface.setFrameRate(fps, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)` in `app/src/main/java/com/ipvio/stream/FrameRateProbe.kt`
- Marker: `if (!AppSettings.autoFps) return` in `app/src/main/java/com/ipvio/stream/FrameRateProbe.kt`
- Marker: `object FrameRateProbeLogic` in `app/src/main/java/com/ipvio/stream/FrameRateProbeLogic.kt`
- Test steps (**not device tested**, Fire TV or Android TV with a display that has 24, 25, 50 and 60 Hz modes, Android 11 or newer; on Fire TV also the device setting for the original frame rate): 1. Settings > Player: "Match frame rate" on. 2. Open a live channel that is 25 fps and declares no rate (the technical info shows "?" or a value with a leading "≈" for the rate): within about 1 s the TV reports a 25 Hz or 50 Hz mode (TV info or display mode overlay); logcat `IPVIO-FPS: probe: 25.0 fps`. 3. Zap to a 50 fps channel: the mode follows within about 0.5 s; `probe: 50.0`. 4. Zap to a 25 fps channel again, then to a movie that reports its rate (24 fps): the movie switches as before. 5. Switch "Match frame rate" off, zap between the channels: the mode stays and logcat shows the probe line but the display is not changed. 6. A channel with a very uneven picture: no switch, logcat `probe: no trustworthy rate`. 7. Pause and resume, seek in a recording: picture and sound are not affected. 8. (R-09, **not device tested**) 25 fps live `.ts` channel with "Match frame rate" on, press Home and come back within 5 s: the TV is in the 25/50 Hz mode again (logcat shows the probe line once, the mode is set again at the first frame of the new surface). Expected (R-09): a new video surface keeps the rate found for the stream. 9. (R-20, **not device tested**) A live channel without a declared rate at 1x: the probe sets its rate; in the speed menu choose 1.25x or 2x (a catch-up show or a recording without a declared rate): the probe stands down and takes back its rate, logcat shows no new probe line; back to 1x: the probe measures again. Expected (R-20): the probe works only at normal speed.
- Marker: `override fun onRenderedFirstFrame() {` in `app/src/main/java/com/ipvio/stream/FrameRateProbe.kt`
- Status: not device tested. JVM test `FrameRateProbeLogicTest` 23/23 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. `FrameRateProbe.kt` and the hook in `PlayerScreen.kt` are compiled only by CI: **unverified** on a device (surface rate call, thread hand-over, 25 fps and 50 fps channels).
### B-276 Live: a queued copy of the channel continues the picture when the provider ends the stream (T-267)

- Expected: while a live channel from a plain stream address (MPEG-TS, not HLS, not DASH) plays, the player holds a second copy of the same channel as the next playlist item. The copy opens its connection only after the first connection has ended, so an account never has two connections for one channel. When the provider closes the stream, the buffered seconds play out and the picture continues on the copy without the loading circle and without a jump back to the live edge; Settings > Diagnostics shows `Live: continued on the queued copy of the channel (n)`. The finished item is removed and a new copy is queued. Never for movies, episodes, catch-up shows, an active live buffer ("Rewind live TV" on, a recording), HLS/DASH channels and Stalker portal addresses. Channel up/down, the channel list, the guide, quality switch, rewind and recording replace the whole playlist, so the copy never survives a channel change. If the provider ends three streams within 30 s, no further copy is queued and the old path takes over (B-032: `STATE_ENDED`, 0.8 s, reconnect at the live edge, at most 30 ends in a row). The old path is also the fallback whenever no copy is waiting.
- Marker: `LiveCopyLogic.wanted(` in `app/src/main/java/com/ipvio/stream/LiveCopy.kt`
- Marker: `val liveCopy = LiveCopy(player, h)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `fun tooFast(` in `app/src/main/java/com/ipvio/stream/LiveCopyLogic.kt`
- Test steps (**not device tested**, Fire TV and Android TV): 1. Playlist with plain `.ts` live addresses and "Rewind live TV" off. Open a live channel and keep it for 30 minutes on a provider that ends streams now and then (or restart the provider's proxy, or kill the connection on the router): the picture continues without a blip or a jump to "now"; Diagnostics shows the `Live: continued …` line. 2. Account with one connection: press Up/Down ten times quickly, then leave a channel playing for 10 minutes: no "maximum connections" error and no second connection in the provider panel at any time. 3. Provider restart (connection refused for 10 s): the buffer plays out, then the loading circle, then the picture returns by itself; no error text unless it lasts for long. 4. Up/Down, the channel list, the guide, quality menu, "Back to live", catch-up show, movie, episode: all start as before; the channel name, the clock and the stats overlay stay right after a continue. 5. "Rewind live TV" on: no copy (no `Live: continued` line), the old reconnect as before. 6. HLS channel and a Stalker channel: as before. 7. Home key for 20 s, return: the channel reconnects as before. 8. (R-05, **not device tested**; mock provider of T-236 if possible) End the stream and answer the next open once with HTTP 403: the channel continues after about a second, Diagnostics shows "Live: the queued copy could not open, reconnecting like after an end of the stream", the channel is not marked as a dead link and no other source is tried. Expected (R-05): an I/O error of the queued copy is handled like an end of the stream (reconnect after 0.8 s, counted with the ends in a row), not as a failed channel.
- Marker: `if (LiveCopyLogic.errorIsLiveEnd(liveNow, player.hasNextMediaItem(), e.errorCode)) {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Status: not device tested. JVM test `LiveCopyLogicTest` 27/27 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. `LiveCopy` and its wiring in `PlayerScreen` are not compiled here (no Android SDK; CI builds them): **unverified**. That the copy opens only after the end of the first stream is read in the Media3 1.11.1 sources (`MediaPeriodQueue.shouldLoadNextMediaPeriod`, `ProgressiveMediaPeriod.onLoadCompleted`), not measured on a device.

### B-277 Calm root: a list change recomposes only the screen that shows the list (T-263)

- Expected: the root screen (`AppContent`) no longer reads the channel list or the loading flag while composing. Nothing changes for the user: after a playlist refresh, a profile switch, hiding or unhiding categories or a parental control change, the home screen, Live TV, Movies, Series, Search, the detail and person pages, the category pages and the player still show the new list. Background jobs that follow the list (search index, genre detection, language versions, private categories, source index, sport alerts, phone play request, colour keys, reminder tap, start channel) still run again after a list change. The screen still stays awake while a playlist loads.
- Marker: `private fun LaunchedOnList(` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `private fun WithChannels(` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `private fun PlaylistKeepAwake()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `class IdentityMemo<K : Any, V>` in `app/src/main/java/com/ipvio/stream/RootListLogic.kt`
- Test steps (**not device tested**, Android TV or Fire TV): 1. Start the app on Home with a playlist, open Settings > Playlists and refresh it: the home rows and tile counts show the new list when the refresh ends (no restart needed). 2. During the refresh the loading state shows as before, and the screen does not go to the screensaver while it runs. 3. Open a movie detail page, press Back, open Search and type a title: results come from the current list. 4. Settings > hide a category (or parental control on): Home, Live TV and Movies drop it without a restart; unhide: it comes back. 5. Switch profile (if more than one): the screens show the other profile's list. 6. From the phone remote start a title or press a colour key set to a channel: it starts. 7. While a live channel plays, refresh the playlist in the background: the player stays on the channel and the channel list in the player is the new one afterwards. 8. In Settings > Diagnostics look at the "Frames:" lines (T-262, B-273) while moving in the menu during a refresh: fewer or shorter slow windows than before (not measured).
- Status: not device tested. JVM test `RootListLogicTest` 5/5 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. `MainActivity.kt` and `HomeScreen.kt` are not compiled here (no Android SDK): the Compose behaviour is **unverified**.

### B-278 Live: sample times stay continuous when the provider's clock jumps inside one stream (T-268)

- Expected: while a live channel from a plain stream address (MPEG-TS, no length) plays, a jump of the stream's timestamps (an encoder restart, a provider switching its source) no longer freezes the picture. A time more than 1.5 s back for video (1 s for audio), or more than 5 s ahead of the newest sample, is moved so that the stream continues right after the newest sample; picture and sound get the same shift and stay in step. Settings > Diagnostics shows `Live TS: timestamps jumped -14.0 s on video, continued`. A stream without such a jump is read exactly as before (only the sample times are looked at, never the bytes). Never for movies, episodes, catch-up shows, files with a known length, HLS and DASH. The state belongs to one connection: the queued copy of B-276 starts clean. Seconds that a provider resends after a reconnect are not dropped (they play again), see TECH-DEBT row 23.
- Marker: `class TsSpliceExtractor(` in `app/src/main/java/com/ipvio/stream/TsSpliceExtractor.kt`
- Marker: `fun map(t: Track, rawUs: Long): Long` in `app/src/main/java/com/ipvio/stream/TsSpliceLogic.kt`
- Marker: `tsSplice.on = cur.live && cur.archive == null` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `TsSpliceExtractor.Factory(CuelessMkvExtractor.Factory(), tsSplice)` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
- Test steps (**not device tested**, Fire TV and Android TV): 1. Plain `.ts` live channels, "Rewind live TV" off. Watch a channel from a provider that switches sources or restarts encoders (a Tuliprox failover group, or a stream that is restarted by hand) for an hour: at a source switch the picture keeps moving with the sound, no still picture while the sound plays; Diagnostics shows a `Live TS: timestamps jumped ...` line per jump. 2. Healthy channels for 30 minutes (SD, HD, an HEVC one, a radio-like stream with audio only, a channel with two audio languages): no `Live TS:` line, picture and lip sync as before, channel zapping as fast as before. 3. Movie, episode and catch-up show (also `.ts` files): start, seek, skip as before; no `Live TS:` line. 4. HLS channel: as before. 5. "Rewind live TV" on, pause for a minute, resume, rewind: no stutter or jump at the pause and resume. 6. Provider ends the stream (B-276): the copy continues without a `Live TS:` line at the join. 7. A recording and its replay: as before.
- (R-18) Diagnostics gets a line for the first 3 jumps of a connection only; the rest is one line "Live TS: N more timestamp jumps smoothed over, not listed" when the connection ends or restarts. The smoothing itself is unchanged.
- Status: not device tested. JVM test `TsSpliceLogicTest` 27/27 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. `TsSpliceExtractor` and its wiring in `PlayerScreen` are not compiled here (no Android SDK; CI builds them): **unverified**. That Media3's TS reader keeps one time base after a jump, and which sample times it hands over, is taken from the reference and the Media3 sources, not measured.

### B-279 Live TV: channels per group are indexed once, the category column is built once (T-264)

- Expected: nothing changes for the user. The category column of Live TV (rows, order, counts, hidden and favourite categories, own lists, playlist chooser, recordings, "Hidden" row), the channels of every category, the counts next to the category names and the playlist source filter show exactly what they showed before. What changed is when the work is done: the channels of each provider group are collected once per channel list and category order (also when the home data is rebuilt for another reason, such as genre progress, trending titles or the adult filter), the source-filtered group maps are kept for the last three source selections, and the rows of the category column are built once and reused while the highlight moves over the categories. They are built again when the groups, the genre rows, the favourite or hidden categories, the own lists, the category order, the "Genre categories in Live TV" switch, the number of playlists or the recordings row change.
- Marker: `class GroupIndex<T> private constructor(val groups: Map<String, List<T>>)` in `app/src/main/java/com/ipvio/stream/GroupIndexLogic.kt`
- Marker: `object LiveCatLayoutLogic` in `app/src/main/java/com/ipvio/stream/GroupIndexLogic.kt`
- Marker: `private object LiveHomeCache` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val layout = remember(IdentityKey(groups), IdentityKey(genres), IdentityKey(groupsAll)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `LiveListCache.groups.get(groupsAll) { GroupIndex.of(groupsAll) }.forSources(srcK) { it.src }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Test steps (**not device tested**, Fire TV and Android TV, a playlist with many live channels and categories; B-001, B-003 and B-015 are the entries this change touches): 1. Live TV: the categories, their order and the counts next to the names are as before; the first row after "All channels" is the first category of your order. 2. Hold Down in the category column over many categories: the channel column follows after the pause, no category is skipped or repeated, the counts match the number of channels shown. 3. Press Right into the channels, then Left: the same category is highlighted (B-003); Back from the channels goes to the category too. 4. Press OK on a category, play a channel, press Back: the same category and channel (focus restore). 5. Hide a category (menu on the category): it leaves the column at once and a "Hidden" row appears at the end; open it, show the category again: it comes back at its place. 6. Mark a category as favourite: it moves up to the favourites block; remove it: it goes back. 7. Move a category with the menu ("Move up", "To the top"): the column follows at once; restart the app: the order is kept (B-015). 8. With a genre row hidden or moved (Sport, News ...): same. 9. With two or more playlists: step the playlist chooser through every playlist and back to "All": each shows only its categories, the counts match, stepping back to a source seen before is quicker. 10. Create an own channel list, rename it, delete it: the row appears, renames and goes. 11. Settings > Live TV: switch "Genre categories in Live TV" off and on: the genre rows leave and return. 12. Refresh the playlist while Live TV is open: the column shows the new groups; a group that disappeared is gone. 13. Settings > Diagnostics, "Frames:" lines while holding Down in the category column: fewer or shorter slow windows than before (not measured).
- Status: not device tested. JVM test `GroupIndexLogicTest` 18/18 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2 (old and new computation compared on sample data). `LiveTab.kt` and `HomeScreen.kt` are not compiled here (no Android SDK): the Compose behaviour, in particular that no input of the remembered category column is missing, is **unverified**.

### B-280 Held arrows: steady repeat rate in the Live lists and the Movies and Series title grids; quick re-presses count as repeats (T-265)

- Expected (R-13: the edge wrap at the first and last row fires only for a single press, also on remotes that send a held arrow as new presses with repeat count 0): holding Up or Down in the Live channel list or the Live category column moves the focus at a steady rate (at most one step per 110 ms, so about seven to nine steps per second with a usual remote). A single press always moves the focus at once. Holding an arrow in a title grid of Movies or Series moves the same way. A key pressed again within 90 ms after its release counts as a repeat of the held key (some remotes send a held key as presses); a press after 90 ms, or of another arrow, is a new press. R-12: the first such quick re-press after a let-through press always passes (a fast double tap is two steps); only the second quick re-press in a row and the later ones are throttled. The rate is shared per list, not per key press. Unchanged: Left in the first grid column goes back to the category (B-001), Left/Right and category memory (B-002, B-003), Left/Right closing the playlist lists (B-016), Archive columns (B-154), TV guide keys (B-148), sidebar return (B-246), long OK (B-164, B-268), colour keys (B-153), the Live hold jump (`LiveHold`, `holdJump`) and the Live list scroll (B-279).
- Marker: `fun press(keyCode: Int, repeatCount: Int, nowMs: Long): Boolean` in `app/src/main/java/com/ipvio/stream/HeldKeyLogic.kt`
- Marker: `!liveChanHeld.isRepeat(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `!liveCatHeld.isRepeat(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `liveChanHeld.press(code, e.nativeKeyEvent.repeatCount, now)` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `liveCatHeld.press(code, e.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `catGridHeld.press(code, ev.nativeKeyEvent.repeatCount, android.os.SystemClock.uptimeMillis())` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `ev.key == Key.DirectionLeft && i % cols == 0` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**, Fire TV or Android TV): 1. Live TV, a list with many channels: a single Down moves one row. Hold Down: the focus moves at a steady pace, stops at the last channel, the list does not jump. 2. Live TV category column: hold Down and Up in the same way; the category wrap still works (single press on the first row, Up). 3. Movies > Categories: a single Down in the category column moves one row (not throttled yet, TECH-DEBT 25). 4. Movies > a category: hold Right and Down in the title grid; a single Left in the first column goes back to the category, and that category stays selected (B-001, B-002). 5. Quick double press of Down in a list (two presses with a short pause): both steps happen; a fast double tap (down, up, down again within about 0.1 s) now also gives two steps (R-12); 5b. (R-19, **not device tested**) Same remote, hold Down in the channel list: the list jumps row by row without a running scroll animation, as with a remote that sends repeat counts. 5a. (R-13, **not device tested**) Fire TV remote and an Android TV remote: hold Down in the Live channel list and in the category column: the focus runs to the last row and stops there (no wrap to the first row while the key is held); release, press Down once on the last row: it wraps to the first row; a remote that fakes a hold with a long series of quick presses gives one extra step at the start and then one step per 110 ms. 6. Left in Live TV from the channel list goes back to the same category (B-003); long OK on a channel still jumps to the last channel (B-164).
- Status: not device tested. JVM test `HeldKeyLogicTest` 17/17 run with the Kotlin 2.0.21 compiler and JUnit 4.13.2 (the Kotlin compiler was run with stub annotation classes, see TESTING T98). The Compose handlers in `LiveTab.kt` and `CategoriesScreen.kt` are not compiled here (no Android SDK): their behaviour is **unverified** until the CI build and the device steps.

### B-281 Lazy lists: unique keys and content types; one scroll-state list in the root (T-266)

- Expected: nothing changes for the user. Live TV (category column, channel rows on the start page), Home (hint texts, category rows) and Categories (category column, tiles, title preview) use unique list keys and a content type per row kind. A playlist with the same channel, category or title twice shows both and does not crash. Focus restore after Back, the remembered category in Movies / Series and Live, and Left / Right / Back behave as in B-001, B-002 and B-003. The main screen keeps one list of scroll states for its whole life (scroll positions of the screens are kept as before).
- Marker: `object LazyKeysLogic` in `app/src/main/java/com/ipvio/stream/LazyKeysLogic.kt`
- Marker: `val states = remember { statesRaw }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `val rowKeys = LazyKeysLogic.unique(rows.map { it.first })` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `val tileKeys = remember(entries) { LazyKeysLogic.unique(entries.map { it.first }) }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Marker: `val favCats = LazyKeysLogic.favouriteCategoryRows(CatFavs.list, liveP.keys)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val prevKeys = remember(prev) { LazyKeysLogic.uniqueBy(prev) { it.id } }` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- (R-16) The Favourites page shows each favourite live category once, also when the stored list holds a name twice (the row key is the name; a repeated key would crash the lazy list). Not reproducible without a synced duplicate: JVM test only.
- Test steps (**not device tested**, Fire TV and Android TV; B-001, B-002, B-003 are the entries this change touches): 1. Movies, list view: open a category, move into the grid, press Left: the same category is selected; leave the screen and come back: the category is remembered. 2. Same for Series and for Live TV (Left from the channel list lands on the same category). 3. Open a title from a row, press Back: the focus is on the same card. 4. Scroll the Home rows and the Live TV start page down and up: no crash, no jump, cards keep their place. 5. Movies / Series category tiles view and the Live TV category column: open, move categories, scroll fast: no crash. 6. Switch tabs back and forth: each tab keeps its scroll position.
- Status: not device tested. JVM test `LazyKeysLogicTest` 8/8 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2. The Compose call sites are not compiled here (no Android SDK): **unverified** until CI is green.

### B-282 The playlist database is the default for every playlist; an existing playlist builds it once in the background (T-272, ADR 0008)

- Expected: every playlist keeps its titles in the playlist database (`pl_<key>.db`), also small ones, in every build. Memory keeps the window; a list that fits the memory budget and has at most 60,000 movies and series keeps every title in the window (T-288: a list with more than 60,000 movies and series keeps the small window instead, B-296), so Home, Movies, Series, search and favourites look as before. The first start after the update shows the stored list as before. About a minute later (and only when no load runs, the free storage is enough, one playlist is shown without a sublist) the database is built once from the stored whole list in the background, without a download and without a visible change; the next start uses the stored window and the database. Favourites, My list, history and resume points still match (ids unchanged). No existing file is deleted or renamed. A playlist whose database cannot be written (low storage, writer) stays on the memory path.
- Marker: `CatalogModeLogic.useDatabase(CatalogSwitch.dbMode, CatalogSwitch.forced,` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private fun migrateLater(c: Context, u: String)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun migrate(everyPlaylist: Boolean, forced: Boolean, marker: Long,` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `val everyPlaylist: Boolean get() = DB_MODE && (EVERY_PLAYLIST || forced)` in `app/src/main/java/com/ipvio/stream/CatalogDb.kt`
- Device test (**not device tested**): 1. Update over a build with a playlist in the memory mode (small and large list, Settings > Diagnostics open). First start: the list shows as before; "Start: stored list N items read in X ms" is there. About a minute later Diagnostics shows "Database mode: migration done, used from the next start". 2. Restart: "Start: database checked in N ms (valid)", the list shows, favourites, My list, history and Continue watching are the same, a resume point still resumes. 3. Compare the "Start:" times before and after the update (read X ms and shown Y ms). 4. Playlist refresh (reload by hand): the list is shown, Diagnostics shows "Database mode: N live, N movies, N series". 5. Low storage (fill the device so that less than the list needs): Diagnostics shows "migration skipped, not enough free storage", the list still works. 6. Movies "All movies" and a category: no title is missing against the old build (known gap, see TECH-DEBT row 27). 7. No file `pl_<key>.bin` or `pl_<key>.m3u.gz` is gone. 8. (R-02, **not device tested**) Big list on a memory-mode playlist: start, wait 70 s while Diagnostics shows the migration running, then switch to another playlist and press refresh in the playlist settings: both work at once, Diagnostics shows "migration stopped for a playlist action, stored list kept"; the next start tries the migration again. 9. (R-03, **not device tested**) Fill the storage until the migration's database write stops: Diagnostics shows "Database mode stopped (...)" and "migration stopped" and no second parse follows; no crash, the shown list stays. 10. (R-07, **not device tested**, weak box) Start a channel right after the app start and keep watching for 3 minutes: no stutter from the migration; Diagnostics shows the migration only after the player was closed; home rows and search are not rebuilt by it. 11. (R-08, review only, hard to force) With little free memory the migration may read a quarter window: Diagnostics shows "migration stopped, memory too tight for a whole window", the stored list and the memory mode stay, the next start tries again. Expected (R-08): a migration never stores a quarter-budget window as the stored list. Expected (R-07): the migration waits while the player is open and does not free the screen caches. Expected (R-03): when the database writer stops during the migration, the stored list is not parsed again into memory. Expected (R-02): a switch, a refresh, a reload, adding or removing a playlist or changing an address stops a running migration instead of being ignored.

### B-283 Xtream requests follow the account's connection limit; failed categories are asked again twice (T-273)
- Expected: an Xtream playlist never runs more requests at the same time than the login allows (`max_connections` of `user_info`, 1 to 3 requests, 3 when the provider gives no number). With one connection the channels, movies and series load one after the other; with two, one of movies and series runs next to the channels. With a content choice of up to 60 categories per kind, up to that many categories are asked for at once; the titles keep the order of the sequential load. A failed category request is asked again at most twice, only while none of its entries has arrived. A part that fails in parallel is still asked again alone. Diagnostics shows one line "Xtream: N parallel requests, max_connections M, K refused or repeated" after a load (numbers only, no address, no login data). The list is the same as before.
- Marker: `fun workers(maxConnections: Int): Int =` in `app/src/main/java/com/ipvio/stream/XtreamWorkersLogic.kt`
- Marker: `maxConnections = XtreamWorkersLogic.parseMaxConnections(ui?.opt("max_connections"))` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Marker: `gate = java.util.concurrent.Semaphore(w, true)` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Marker: `private fun ask(url: String, each: (Map<String, String>) -> Unit): Boolean {` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Device test (**not device tested**): 1. Refresh an Xtream playlist of an account with one connection, Settings > Diagnostics open: the line says "1 parallel requests, max_connections 1"; the list is complete; note the load time. 2. Same on an account with several connections: "3 parallel requests" (or the limit), complete list, compare the load time with step 1 and with the old build. 3. With a content choice of a few categories per kind: all chosen titles are there, order as before. 4. A provider without `max_connections`: "max_connections unknown", 3 requests. 5. No address or login in the Diagnostics line. 6. (R-15, **not device tested**) Account with `max_connections` 1 or 2, refresh: Diagnostics `Xtream: ... refused or repeated` stays at 0 and the provider answers no "max connections" error. 7. (R-17, **not device tested**) Xtream login with a wrong password (or an expired subscription) on a playlist with a content choice: the load fails at once with the refusal text, Diagnostics shows `refused or repeated` of at most the number of categories started in parallel, not three times each; a provider that answers a parallel request with an own code (for example 884) is still asked again. Expected (R-17): a category answer of 401, 403, 404, 410 or 451 is not asked again; other failures are, up to two times. Expected (R-15): the category lists and the login check take a permit of the same gate as the list requests, so never more requests than the account allows run together.

### B-284 A plain Xtream API load streams its list into the parse; the raw file is skipped (T-274)
- Expected: when a playlist loads straight through the provider's API (the login is marked for the API, or categories were chosen before the download), has a stored list, no question is pending or requested and no finished raw file is reused, the text list from the API goes through a pipe into the parser. No raw file is written or read again. Everything else is as before: the list, ids, order, byte sizes and the stored compressed copy are made from the same text; the database is written with its temporary file and renamed at the end. Any error while streaming (connection lost, provider answer, storage, memory, no entries) drops the new database file and loads the same list again through the file, with all its retries and questions. A cancel ends the load as before. Every other load (new playlist with the content question, language question, reuse of a finished raw file, get.php first, low storage, memory mode, other list kinds) takes the file path unchanged. Diagnostics shows "Xtream: list streamed into the parser (no raw file), N entries, M MB, T ms" or "Xtream: streaming stopped (...), loading through the file". While streaming the loading screen shows the growing size without a percentage (the total is not known). Rollback: `XtreamPipe.ENABLED = false`.
- Marker: `const val ENABLED = true` in `app/src/main/java/com/ipvio/stream/XtreamPipeLogic.kt`
- Marker: `private suspend fun buildStreamed(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `buildStreamed(c, u, ask, gzTmp, forceAsk, questionPending = xt != null) ?: run {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (pipe != null) readThrough(pipe.reader, teeTo, parse) else readFile(src, gz, cs, teeTo, parse)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Device test (**not device tested**): 1. Refresh a large Xtream playlist that loads through the API (marked after an earlier get.php failure, or with a content choice), Settings > Diagnostics open: the line "list streamed into the parser (no raw file)" appears; compare load time and the "list read and parsed" line with the previous APK; the list is complete. 2. Change the language and the content choice: both still work (they read the stored list). 3. Favourites and resume points still match their titles after the refresh. 4. Switch on airplane mode in the middle of a load: the line "streaming stopped" appears, the load runs through the file and ends with the usual error or a complete list; the old list stays usable. 5. Add a new Xtream playlist (content question) and a refresh with the language question: both load as before (no "streamed" line). 6. (R-14, **not device tested**) Xtream login with a wrong password after a first good load: one error text ("Zugang abgelehnt" in the app language), Diagnostics shows no "streaming stopped" line and the provider panel one login attempt, not two. Expected (R-14): a refusal or missing list from the provider ends the load with its error at once; the file path is not tried a second time.

### B-285 Category title grid: back to the first row when titles arrive in front (R-11)

- Expected: on a category page of Movies or Series (list view), when the first title of the grid changes while the focus is not in the grid (the portal prefetch after 0.6 s adds the newest titles in front, or the database preview replaces the memory preview), the grid shows its first row again, so the new first title is at the top and not hidden above. While the focus is in the grid, and while a stored scroll position is being restored (coming back from a title), the grid does not move by itself. Each category starts at the top as before.
- Marker: `if (PreviewGridLogic.scrollToTop(before, firstKey, inPreview, restoreIdx)) previewState.requestScrollToItem(0)` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (**not device tested**, Fire TV and Android TV): 1. Stalker portal, Movies > Categories, list view: stay on a category for one second without pressing a key: the grid shows its first title at the top (the newest). 2. Large playlist in the database mode: open a category: the grid shows the first title at the top when the database preview replaces the first one. 3. Press OK on a title, close the detail page with Back: the grid is where it was (the position is restored). 4. Move into the grid and scroll down while the prefetch lands: the grid does not jump under the focus. 5. Switch to another category: it starts at the top.
- Status: not device tested. JVM test `PreviewGridLogicTest` 6/6 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2; the Compose wiring is compiled by CI only. Certainty of the cause: the code path (id keys, new titles in front) is clear; the lazy grid's key behaviour is taken from Compose's documented behaviour, not seen on a device.

### B-286 Live TV, Sports and Search do not freeze with a very large playlist (T-277 to T-283)

- Expected: with a playlist of about 57,000 live channels, Live TV, its genre rows, the Sports Hub, "Watch live", the search and switching parental control never block the screen: passes over the whole channel list (genre patterns, quality bundles, sports filter, search index, parental filter) run in the background. Until a result is ready the screen shows what it showed before for the same list, or nothing for that part (no genre rows, unbundled channels, the hub's loading text); it never shows a result of another list. Genre rows, bundles and sports channels are the same as before.
- Marker: `value = live to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LiveGenre.split(live) }` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `fun cached(items: List<Item>): Result? = synchronized(this) { cache.firstOrNull { it.first === items }?.second }` in `app/src/main/java/com/ipvio/stream/LiveBundle.kt`
- Marker: `value = live to withContext(Dispatchers.IO) { SportWatch.sportChannelsInBackground(live) }` in `app/src/main/java/com/ipvio/stream/SportTab.kt`
- Marker: `val hitsOrNull = SportWatch.hitsShown(g, hub.live)` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `fun chansShown(g: SportData.Game): List<Item> = SportWatch.hitsShown(g, live)?.map { it.ch }.orEmpty()` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `return when (ListWorkLogic.interim(raw === filteredFor, ver == filteredVer, Parental.hideAdult, filteredAdult)) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `return synchronized(buildLock) { idx.get(t) { SearchIndex(t) } }` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Test steps (**not device tested**, Fire TV with the 56,632-channel Xtream playlist, "Load everything"): 1. Open Live TV and scroll fast through the channel list several hundred times. 2. Switch categories and genre rows (Sport, Movies, News …) back and forth. 3. Open the Sports Hub, scroll the game lists of a league, open a game, "Watch live" (loading text first, then the channels) and "Assign channel" (the German label has no English entry in the dictionaries I checked: **unverified**, use the on-screen text); OK on a running game still starts its channel. 4. Settings > Parental control: switch it on, go back to Live TV and Home at once: no adult channel or title shows, not even for a moment (the lists may be empty for a moment); switch it off: the adult content comes back. 5. Start the app and open Search at once, while the playlist is still being prepared: the screen reacts at once (results appear when the index is ready). 6. Check after `adb shell dumpsys dropbox --print data_app_anr` that no new ANR was written.
- Status: not device tested. JVM tests `LiveGenreBackgroundTest`, `SportBackgroundTest`, `ParentalInterimTest`, `SearchCacheLockTest` (60,000 generated channels) run with kotlinc 2.0.21 and JUnit 4.13.2; the Compose wiring is compiled by CI only.

### B-287 A cold start with a saved playlist never shows "No channels yet" or "Add playlist" (T-285a)

- Expected: with a saved playlist, a cold start goes from the window straight to the loading skeleton and then to the home screen. It never shows "No channels yet" with the "Add playlist" button, and never opens the "Add playlist" screen, for any part of a second. A load error is still shown (never hidden behind the skeleton). Without a saved playlist the app opens "Add playlist" as before; an interrupted add is still resumed on the "Add playlist" screen; when the saved list cannot be read right after a box start (secure key late), "Add playlist" opens as before.
- Marker: `if (!pick) PlaylistStore.savedUrl(this)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `var startupPending by remember { mutableStateOf(StartupLogic.startupPending(PlaylistStore.savedUrl(ctx) != null, resumeAdd)) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `val ok = try { PlaylistStore.load(ctx, u, false, skip, startup = true) } finally { startupPending = false` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartupLogic.showSkeleton(PlaylistStore.loading, startupPending, PlaylistStore.error != null, all.isEmpty(), computing) -> SkeletonHome()` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `fun startupPending(hasSaved: Boolean, resumeAdd: Boolean): Boolean = hasSaved && !resumeAdd` in `app/src/main/java/com/ipvio/stream/StartupLogic.kt`
- Test steps (TV): 1. With a saved playlist, force-stop the app and start it from the launcher; repeat 10 times, at least 5 of them while the TV is busy (for example with a screen recording running). 2. Each start: no "No channels yet", no "Add playlist" screen; the skeleton, then the home. 3. Settings > Playlists: delete the last playlist, restart: "Add playlist" opens. 4. Turn the network off, remove the stored copy (or use a playlist whose server is down) and restart: the error text shows, not an endless skeleton.
- Status: steps 1–2 device tested on a Smart TV Pro (debug build, 10 recorded starts, 13 Dec 2026); steps 3–4 **not device tested**. JVM test `StartupLogicTest` 19/19.

### B-288 While the home rows are built, the home shows the skeleton, never the "no movies or series" hint (T-285b)

- Expected: after the playlist is ready at a start, the home shows the loading skeleton until its rows are built, then the rows. It never shows a page with only "Customize home" and the hint "This playlist contains no movies or series. You'll find Live TV on the left." for a playlist that has movies or series. A playlist that really has no movies or series still shows that hint once its rows are built.
- Marker: `StartupLogic.homeComputing(listEmpty, rowsEmpty) || (partial && tab != 0 && !(tab == LIVE_TAB && liveEarly))` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt` (T-285c routes the rule through `HomeSnapshotLogic.computing`)
- Marker: `fun homeComputing(listEmpty: Boolean, rowsEmpty: Boolean): Boolean = !listEmpty && rowsEmpty` in `app/src/main/java/com/ipvio/stream/StartupLogic.kt`
- Test steps (TV): 1. With a saved playlist that has movies or series, force-stop the app and start it; repeat 5 times. 2. Each start: skeleton, then the home rows; no page with only "Customize home" and the no-movies hint. 3. With a Live-only playlist (or the content mode "Live TV only"): the hint shows once the home is built.
- Status: steps 1–2 device tested on a Smart TV Pro (release-like build, 8 starts, 13 Dec 2026); step 3 **not device tested**. JVM test `StartupLogicTest` 23/23.

### B-289 At a cold start the home page shows its last rows before the whole list is read (T-285c)

- Expected: with a saved playlist (one playlist, no sublist) the home page shows the rows of the last session about 1.5 s after launch, from a small home snapshot, instead of the loading skeleton; the whole list replaces them about 2 s later without a page change. While the rows come from the snapshot: a title chosen on a row opens once the whole list is there (T-287, B-295: at once when the playlist database can be read); "Show all" and the categories do nothing (T-287: not when the playlist database can be read and the list is a database list); genre rows and "Because you watched" are not shown; the other pages (Movies, Series, Live TV) show the skeleton. The snapshot is not used when the playlist was changed, deleted, has other languages or a content mode chosen, a sublist or several playlists, or while the loading screen, a language question or a load error has to be shown. Parental control applies to it.
- Marker: `val useSnap = HomeSnapshotLogic.use(` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `readHomeSnapshot(c, u, hidden)   // T-285c` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun writeHomeSnapshot(c: Context, all: List<Item>, picked: List<Item>, profile: Int)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val items = if (Parental.hideAdult) Parental.filter(r.items) else r.items` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun fileName(key: Int, profile: Int): String` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt`
- Marker: `runCatching { PlaylistStore.deleteProfileHomeFiles(c.applicationContext, id) }` in `app/src/main/java/com/ipvio/stream/Profiles.kt`
- Marker: `if (all.isEmpty() || all !== channels || profile != Profiles.active) return` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (TV): 1. Start the app, stay on the home page for 15 s, force-stop it. 2. Start it 5 times: the home rows show without a long skeleton; no crash. 3. Right after the rows show, press OK on a movie: its page opens about 2 s later. 4. Switch parental control on (hide adult content) with an adult title on a home row, restart: the title is not shown. 5. Delete the playlist: no snapshot rows of it at the next start. 6. Profile with its own history: its own rows at its start. 7. Delete a second profile, add a new one, switch to it and restart: none of the deleted profile's rows show. 8. With two profiles whose home rows differ, stay on one profile's home page for 3 s, switch to the other at once, then restart the app twice: each profile always shows its own rows.
- Status: steps 1–2 device tested on a Smart TV Pro (release-like build, 25 starts without a crash plus 5 recorded, 13 Dec 2026). On a second Smart TV Pro (13 Dec 2026): step 3 tested for "Watch now" (held, then played); step 4 tested only without an adult title on a home row (6 starts, no crash, list filtered); step 6 tested (each profile read only its own snapshot); step 7 tested after the fix (the new profile showed its own rows). Step 5 **not device tested**. JVM test `HomeSnapshotLogicTest` 17/17.


### B-290 The stored covers are read at launch, before the cached home rows (T-285d)

- Expected: at a cold start the stored covers, backdrops and ratings are read on their own thread next to the playlist. The cards of the first home rows show their info at their first frame; the big picture takes titles it knows from them. Settings > Diagnostics > Log shows "stored covers ready", "trending titles received" and "first big picture found" with the time since the app started.
- Marker: `}, "meta-index").start()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `MetaRepo.indexReady; Classifier.version; Diag.history` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `val quick = MetaRepo.cached(c)?.takeIf { it.backdrop != null }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (TV): 1. Start the app 10 times from cold: no crash, home page as before. 2. Settings > Diagnostics > Log: the three timing lines are there; "stored covers ready" comes before the home rows. 3. With the profile picker on: start, pick a profile, no crash.
- Status: step 1 device tested (5 starts, Smart TV Pro, 13 Dec 2026, timing read from a test build's log); steps 2–3 **not device tested**.

### B-291 Stored trending list; the big picture keeps its titles (T-285e)

- Expected: the trending titles ("Top 10 today" and the first titles of the big picture) come from the list stored on the device (`trending_v1.txt`, at most 7 days old) at the first frame of the home page; when it is older than 6 hours it is fetched again once per app start, 15 s after the start, not while the player is open, and used at the next start. While the app runs the trending list does not change. The big picture keeps the titles it shows when its candidate list changes (the whole list replaces the cached rows) as long as they are all still candidates of the same tab, and only adds missing ones; otherwise its old titles stay until the first new one is found. Titles the stored cover index knows are taken first (no network).
- Marker: `fun claimRefresh(): Boolean = MetaRepo.enabled() && cache != null &&` in `app/src/main/java/com/ipvio/stream/Trending.kt`
- Marker: `var trend by remember { mutableStateOf(HomeVer.trend.ifEmpty { Trending.known().also { HomeVer.trend = it } }) }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val kept = TrendingLogic.keepHero(ready.map { it.id }, ids, HeroCache.shownTab == tab).mapNotNull { byId[it] }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `runCatching { Trending.loadStored(applicationContext) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (TV): 1. Start the app twice from cold: at the second start "trending titles received" in Settings > Diagnostics > Log is under 1 s. 2. Watch the big picture for 5 s after start: it does not change to another title or vanish before its slideshow moves on. 3. Home → Movies → Series → Home: each tab shows its own big picture. 4. Without a TMDB key: no "Top 10 today" row. 5. Start a film within 15 s of the app start: it plays without stutter.
- Status: steps 1–2 device tested (Smart TV Pro, 13 Dec 2026, 12 cold starts, log and screenshots); steps 3–5 **not device tested**. JVM test `TrendingLogicTest` 8/8.

### B-292 The big picture is drawn with the first home rows (T-285f)

- Expected: at a start with stored covers, the big picture is in the same frame as the first home rows (the cached rows at a cold start), with the first titles (up to 6, in candidate order) the stored cover index has a backdrop for; the rows do not move down when it appears. The lookup that follows takes the same titles first, so the picture does not change, and a full list arriving in between cannot stop the first titles from being taken.
- Marker: `TrendingLogic.quickPick(candidates) { MetaRepo.cached(it)?.backdrop != null }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val heroItems: List<Item> = if (ready.isEmpty()) heroSeed else ready.toList()` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `fun <T> quickPick(candidates: List<T>, max: Int = HERO_MAX, hasPicture: (T) -> Boolean): List<T>` in `app/src/main/java/com/ipvio/stream/TrendingLogic.kt`
- Test steps (TV): 1. Start the app twice from cold: the big picture is there as soon as the first rows show; the rows do not jump down. 2. Watch for 5 s: the picture keeps its title until the slideshow moves on. 3. Clear the app's data (or a new playlist without stored covers): the big picture comes later, as before, and the page works. 4. Home → Movies → Series → Home: each tab shows its own picture.
- Status: steps 1–2 device tested (Smart TV Pro, 13 Dec 2026, 6 cold starts with timing log, screenshots at 1.2–5 s); steps 3–4 **not device tested**. JVM test `TrendingLogicTest` 11/11.

### B-293 Start-up focus: the sidebar stays closed until the first key; no focus move after it (T-285g)

- Expected: at a start the sidebar does not open by itself: until the first D-pad, OK or Back key (volume, media and colour keys do not count; the OK on the start-up profile picker does not count) a focused sidebar entry stays in the closed bar, filled white, without the dark shade over the content. The first such key opens it as before. The start-up step moves the focus to "Watch now" as soon as the big picture is drawn (also the one picked from the stored covers), only until the first such key; after it nothing is moved again in this app run. Never on touch. "Always show labels" and the bar at the top are unchanged. The cached home rows wait at most 0.3 s for the stored covers, so rows, info and the big picture come in one frame.
- Marker: `val opened = focusIn && StartKeys.pressed && !ViewLive.active` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `if (opened && !SidebarPrefs.labels) Box(` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `if (StartKeys.pressed) { HomeFlags.heroDone = true; return@LaunchedEffect }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (hidden || tab != 0 || touch || HomeFlags.heroDone || LastFocus.pending != null) return@LaunchedEffect` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (all === snap && !MetaRepo.indexReady) withTimeoutOrNull(HomeSnapshotLogic.INDEX_WAIT_MS)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `StartKeys.reset(); picked = true` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (TV): 1. Cold start, no key: the sidebar never opens; the focus ends on "Watch now". 2. Cold start, press Up within the first second: the sidebar opens and keeps the focus (not pulled to "Watch now"). 3. Settings > sidebar "always show labels": the bar is open at the start as before. 4. With two profiles and the start-up picker: after choosing a profile the sidebar does not open by itself. 5. Back from the player to Home: the focus returns to the card as before. 6. Without a TMDB key (no big picture): the focus stays on the closed bar's Home entry, visible.
- Status: steps 1–2 device tested (Smart TV Pro, 13 Dec 2026, 8 cold starts with log, screenshot bursts with and without a key); steps 3–6 **not device tested**. JVM tests `StartKeysLogicTest` 2/2, `HomeSnapshotLogicTest` (wait limit).

### B-294 Start timing lines U1 to U4; the category counts start after Home (T-286)

- Expected: Settings > Diagnostics > Log gets one line each, once per app process, numbers only: "Speed U1: home rows shown (since app start) …" when the first Home rows (snapshot or whole list) are drawn, "Speed U2: detail page shown (since screen opened) …", "Speed U3: live channels shown (since screen opened) …", "Speed U4: search hits ready (since screen opened) …". The card counts of the categories page start only after Home's database lists finished or failed (at most 20 s after their 8 s delay): the log shows "Home (database): Top lists …" before "Category counts (database): started after Home" and the "categories … counted" lines. The categories page, opened earlier, starts the counts at once and shows entry counts until they are there, as before. The numbers shown on the categories page once counted do not change. While a long background read of the database runs (card counts, stored order), a read of a screen that takes more than 200 ms writes "Speed D1: database read during a background read … ms, … rows" (at most 20 lines per process).
- Marker: `if (HomeDb.cached(data) != null) { CatCounts.homeDone(); return@produceState }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (cards == null) CatCounts.prefetch(c, 0L, afterHome = false)` in `app/src/main/java/com/ipvio/stream/HomeDb.kt`
- Marker: `val settled = kotlinx.coroutines.withTimeoutOrNull(HOME_WAIT_MS) { homeSettled.await() } != null` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Marker: `SpeedLog.milestone("U1", data.byId.size` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `SpeedLog.milestone("U2", t0 = openedAt)` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `SpeedLog.milestone("U3", liveAll.size` in `app/src/main/java/com/ipvio/stream/LiveTab.kt`
- Marker: `SpeedLog.milestone("U4", ` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `SpeedLogic.slowRead(ms, bgAtStart || bgReads.get() > 0)` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Test steps (Fire TV, large database playlist, **not device tested**): 1. Force-stop, cold start, wait for Home, open Settings > Diagnostics > Log: "Speed U1" exists once. 2. Open a title with OK: "Speed U2" once; open another: no second line. 3. Open Live TV: "Speed U3" once. 4. Open Search, type "news": "Speed U4" once. 5. In a cold start without opening the categories, "Home (database): Top lists" is above "Category counts (database): started after Home" and the "counted" lines. 6. Open the categories page of Movies right after the start: it shows at once, counts appear later, the counts equal those of before this change. 7. Note every "Speed D1" line and the heap line.
- Status: **not device tested**. JVM test `SpeedMilestoneTest` 5/5 (kotlinc 2.0.21, JUnit 4.13.2); the wiring is compiled by CI only.

### B-295 Home usable over the snapshot: a click, "Show all" and the categories read the database (T-287)

- Expected: with a saved playlist in the database mode (valid database, one playlist, no sublist) the database can be read from about 0.25 s after the start, while the stored list is still being read. While Home shows the snapshot rows: OK on a card opens the detail page (or plays, for "Watch now" and the big picture's play button) without waiting for the whole list; the title is looked up by its id in the database (the language choice, parental control, broken-title and ignored-category filters and private categories apply; a series comes with its episodes). "Continue watching": the stored resume entry is used as before (same title, same episode, same position). "Show all" on a row that is a database list (the "Newly added" rows) opens the database pages; rows built from the snapshot only (Top lists, trending, history) stay closed until the whole list is there, as before. The categories page opens from the database; over the snapshot it has no genre groups and no imported lists (they come with the whole list). When the title is not found, the click stays held and opens once the whole list is there (B-289). Without a valid database nothing changes (clicks held, "Show all" and the categories closed). The detail page's other language versions are read from the database as soon as it can be read. The same title as the whole list would give: the same id gives the same title; versions and languages may differ until the list is there. Log: "Start: database readable before the stored list" and "Speed U2a: home click resolved from the database".
- Marker: `fun route(partial: Boolean, dbReady: Boolean): Route` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt`
- Marker: `fun browseAllowed(partial: Boolean, dbReady: Boolean, pagedFromDb: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt`
- Marker: `private fun snapshotTitle(id: String): Item?` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `SpeedLog.since("U2a", "home click resolved from the database", t0)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `private fun enterEarlyDb(c: Context, u: String, hidden: Set<String>)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private fun leaveEarlyDb()` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `item, PlaylistStore.dbKey) {` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Test steps (Fire TV, large database playlist with a snapshot, **not device tested**): 1. Cold start, press OK on the first Home card within 2 s of the rows showing: the detail page opens with that title, no wait for the whole list; Diagnostics shows "Speed U2a" and "Speed U2". 2. Same with a series: its seasons and episodes are there; play an episode. 3. A card of "Continue watching": the detail page opens at the same episode as before this change; playing resumes at the stored position. 4. Press the play icon of the big picture or "Watch now": the title plays. 5. On a "Newly added" row press "Show all" at once: the list opens (database pages), the first titles equal the list opened after the whole list is there. On a Top list "Show all": nothing happens until the whole list is there. 6. Turn parental control on with an adult title in the snapshot, restart, press OK on a neighbour card: it opens; the adult title is not shown on a row. 7. Delete the database file (or use a profile without one): clicks are held as before, no crash. 8. Open the detail page of a series that exists in two languages right after the start: the language choice appears. 9. Compare the title, year and picture of the opened page with the one opened after the whole list is there.
- Status: **not device tested**. JVM test `HomeSnapshotLogicTest` 25/25 (kotlinc 2.0.21, JUnit 4.13.2); the wiring in `HomeScreen`, `PlaylistStore` and `DetailScreen` is compiled by CI only.

### B-296 Small start window for lists of more than 60,000 movies and series (T-288, ADR 0009)

- Expected: a playlist in the database mode with more than 60,000 movies and series (real counts of the shown languages, the limit of the automatic genres) keeps the small window in memory: every live channel, the newest 3,000 movies and 2,000 series and every title you refer to (favourites, My list, history, resume points, imported lists). Lists up to 60,000 movies and series keep the whole window as before (B-282): no change for them, genres unchanged. The first start after the update reads the stored whole window once as before. About 45 s later (list shown, calm, not while playing, no load running, valid database) the small window is chosen from the database and written to the same stored list file; the list of that session is not replaced. From the next start "Start: stored list N items read" falls with N and Home, Movies, Series, Live TV, favourites, Continue watching and search work as before (titles outside the window come from the database). A list with a missing or invalid database keeps the full read. A list of at most 60,000 whose stored window was made small by an earlier test build gets its whole window written again from the database (next start whole). Diagnostics lines: "Start: window of N titles read in X ms" at every start from the stored list, and "Database mode: stored start window rewritten, N titles (before M), R rows read in X ms" once.
- Marker: `fun smallStart(vodTotal: Int?, weak: Boolean = false): Boolean` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `const val SMALL_START_LIMIT = 60_000` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `fun growStored(stored: Int, live: Int, vodTotal: Int): Boolean` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `private fun shrinkStoredLater(c: Context, u: String, hidden: Set<String>, storedSize: Int)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val holdsAll = CatalogModeLogic.wholeWindow(CatalogModeLogic.holdsAll(knownEstimate, rawSize(), budget), vodTotal, weakWindow())` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `Diag.note(CatalogModeLogic.startWindowLine(cached.items.size, t1 - t0))` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (Fire TV, playlist with more than 60,000 movies and series and a valid database, **not device tested**; do B-261, B-262 and B-282 first): 1. Update over a build with the whole window, start, open Settings > Diagnostics > Log: "Start: window of N titles read in X ms" with N about the whole list. Stay about a minute: "Database mode: small start window stored". 2. Force-stop, start: "Start: window of N titles" with N about 56,000 live channels plus about 5,000 movies and series and a shorter X; the first Home rows show; note S1 and U1 to U4. 3. Favourites, My list, history and Continue watching: every title is there (a title that was not in the small window comes from the database within a few seconds); a resume point resumes the same episode. 4. Live TV: every channel, zapping and the guide as before. 5. Movies and Series: "All", categories and "Newly added" show the same counts as before the update (database pages). 6. Search a movie that is old (not in the small window): it is found. 7. Open the detail page of an old movie and play it. 8. A playlist with at most 60,000 movies and series: no "stored start window rewritten" line, the start window as before, genre rows as before. On a device that ran the earlier test build `87e272c9` with such a playlist: one start later the whole window is back ("stored start window rewritten" with a larger N). 9. Delete the database file: the next start reads the full list as before, no crash.
- Status: **not device tested**. JVM tests `CatalogModeLogicTest` (limit, budgets, `shrinkStored`, `growStored`, lines): the pure rules ran with kotlinc 2.0.21 and JUnit 4.13.2 against a stub of the logic; the `Window` test and the wiring are compiled by CI only. Device tests of B-261, B-262, B-282 and this entry are mandatory before `dev`, together with gates G0 and G1.

### B-297 Genre detection target above 60,000 movies and series (T-291b)

- Expected: a playlist in the database mode with more than 60,000 movies and series (the limit `Classifier.MAX_TITLES`) no longer skips the genre detection. The detection works on a bounded target: every title the user refers to (favorites, My list, history, resume points, imported lists) plus the newest 6,000 other movies and series of the start window (`GENRE_TARGET`, a proposal; newest first, series before movies as before). Lists up to 60,000 keep every title (B-253 unchanged). Settings > Diagnostics shows one line "Genre detection target: <n> of <total> titles, <r> TMDB requests so far" before the pass; the existing "Genre detection end" line gives the requests and time of the pass. The badge "Detecting genres" now also appears for these lists. The genre rows of Home and the "Auto genres" page show them since T-291c (B-298).
- Marker: `const val GENRE_TARGET = 6_000` in `app/src/main/java/com/ipvio/stream/ClassifierLogic.kt`
- Marker: `fun <T> target(` in `app/src/main/java/com/ipvio/stream/ClassifierLogic.kt`
- Marker: `ClassifierLogic.targetLine(dbTotal, items.size, MetaRepo.tmdbRequests.get())` in `app/src/main/java/com/ipvio/stream/Store.kt`
- Marker: `internal fun userRefIds(c: Context): Set<String> = userRefs(c)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (Fire TV, playlist with more than 60,000 movies and series, TMDB key, **not device tested**): 1. Start the app, leave Home idle (nothing playing) until the badge "Detecting genres" is gone. 2. Settings > Diagnostics: the "Genre detection target" line shows at most about 6,000 plus your own titles of the total; the "Genre detection end" line shows the TMDB requests and seconds. 3. Home: the genre rows follow in B-298. 4. Use a list of up to 60,000 titles: no "target" line, detection as before (B-253). 5. Without a TMDB key: nothing runs.
- Status: **not device tested**. JVM test `ClassifierLogicTest` (7 new, 13/13): list up to the limit unchanged, newest first, user titles on top of the limit, unknown dates last, size bound, line. The `Classifier.restart` wiring is compiled by CI only.

### B-298 Automatic genres from the database above 60,000 movies and series (T-291c)

- Expected: a playlist in the database mode with more than 60,000 movies and series (with a TMDB key and "Auto genres" on) shows genre rows on Home ("Movies · <genre>", "Series · <genre>", the first three) and on the Movies and Series start pages, and the "Auto genres" page of Movies > Categories lists the genres. They are built in the background from the titles that have metadata (the titles the genre detection of B-297 has covered, in playlist order, with the Top lists' filters: shown languages, private categories, parental control, one card per title across languages), a few seconds after Home appears. Until they are there, or while no title has a genre yet, Home shows the provider categories as before and the "Auto genres" page shows its explanation. Titles without a genre are left out: there is no "Sonstige" group for these lists. A genre list page ("Show all" of a row, or a folder of the "Auto genres" page) shows the titles of that genre as a plain list (no paging from the database). Lists up to 60,000 movies and series work exactly as before (B-261, B-262, B-253). Known limit: the explanation of the "Auto genres" page (shown while no genre exists yet) still names the limit of 60,000 titles for these lists; the text changes in T-291d.
- Marker: `fun genresFromDatabase(dbTotal: Int?, max: Int)` in `app/src/main/java/com/ipvio/stream/HomeDbLogic.kt`
- Marker: `fun genreGroups(` in `app/src/main/java/com/ipvio/stream/HomeDbLogic.kt`
- Marker: `fun genres(kind: Kind, noAdult: Boolean)` in `app/src/main/java/com/ipvio/stream/HomeDb.kt`
- Marker: `HomeDb.lists(data, trend, noAdult, genres = data.genresDb && wantIpvio)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (Fire TV, playlist with more than 60,000 movies and series, TMDB key, genres detected as in B-297, **not device tested**): 1. Start, wait until the badge "Detecting genres" is gone. 2. Home (and Movies / Series tab): up to three genre rows ("Movies · Drama" and so on) appear a few seconds after the Top lists; no "Sonstige" row. 3. OK on a row's "Show all": the page lists the titles of that genre. 4. Movies > Categories > "Auto-Genres": the genres are listed with their titles, none called "Sonstige"; open one. 5. Before any title has a genre (fresh playlist, key just set): Home shows the provider rows, the "Auto genres" page its explanation. 6. Settings > Parental control "never on the home pages" on: no adult title in the genre rows; private categories: their titles are not in a genre. 7. Use a list up to 60,000 titles: genre rows and the "Sonstige" group as before. 8. Settings > Diagnostics: the line "Home (database): Top lists ..." still appears; note its time (the genres are built in the same read). 9. Back from a genre page: focus returns to its row.
- Status: **not device tested**. JVM test `HomeDbLogicTest` (3 new, run with a scratch stub): database groups equal the memory groups of the detected titles. The `HomeDb` / `HomeScreen` wiring is compiled by CI only. The movie rule of the database path (one card per title by `merge_key`, T-243) differs from the in-memory title-and-year key; it is the rule the Top lists already use.

### B-299 Text of the "Auto genres" page for lists above 60,000 movies and series (T-291d)

- Expected: with a TMDB key and a playlist in the database mode with more than 60,000 movies and series, the "Auto genres" page of Movies > Categories, while no genre exists yet, shows the heading "Detecting genres" and says that genres are detected first for the newest titles and your own titles (about 6,000), in the background, appearing gradually. It no longer says that the limit for automatic genres is 60,000. Lists up to 60,000 and lists in the memory mode keep the old text about the limit and the content languages; without a TMDB key the text about the API key is unchanged.
- Marker: `val bigDb = MetaRepo.enabled() && HomeDbLogic.genresFromDatabase(` in `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt`
- Test steps (Fire TV, playlist with more than 60,000 movies and series, TMDB key, genres not yet detected, **not device tested**): 1. Movies > Categories > "Auto genres" right after the first start of the build: the page says "Detecting genres" and the text about the newest titles (no "limit 60,000"). 2. Set the app language to German and another language (for example Dutch): the text is translated. 3. After the detection, the page lists the genres (B-298). 4. A list of up to 60,000 titles with the language filter off: the old text with the limit appears only if no genre exists. 5. Remove the TMDB key: the API key text appears.
- Status: **not device tested**. Texts: one new row in 8 dictionary files (all 15 translations); `pre-release-check.py` section 2: all new texts translated. Translation quality not reviewed by a native speaker.

### B-300 Live TV opens from the playlist database while only the home snapshot is on screen (T-289)

- Expected: with a saved playlist in the database mode (valid database, one playlist), opening Live TV right after a cold start, while Home still shows its snapshot rows, shows the groups and channels at once instead of the loading skeleton. The channels are read from the playlist database in one background query (same channels, same order, same addresses as the stored list, T-108d) and grouped by the same code as the in-memory list. OK on a channel starts it (the click is looked up by id in the database, as for other snapshot clicks) and the channel list of its group is the zapping list (CH+ / CH- inside the group, as before). Favorite channels come from the database list. When the stored list arrives, Live TV switches to it without a visible change (same order, same position). Guide data (now playing), Sports Hub, Archive and the genre rows may appear a few seconds later, when the stored list is there. Movies, Series, Archive and Sports keep the loading skeleton over the snapshot. If the database cannot be read or the memory is tight, Live TV waits for the stored list as before.
- Marker: `fun liveEarlyWanted(partial: Boolean, tab: Int, dbReady: Boolean)` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt`
- Marker: `fun earlyLive(c: Context): List<Item>?` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `PlaylistStore.earlyLive(ctx)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (Fire TV, playlist with about 56,600 channels, **not device tested**): 1. Force-stop the app, start it, press the Live TV key as soon as Home shows its rows. 2. Live TV shows the groups and channels (no skeleton); Settings > Diagnostics > Log has the line "U3a live channels read from the database" with the time, and later "U3". 3. Open a group, OK on a channel: it plays; CH+ and CH- zap inside the group. 4. Back to Live TV: the same group and channel have the focus. 5. Wait until the stored list is there (Diagnostics line "Start: stored list") while Live TV is open: the list does not jump, the focus stays. 6. Favorites and private categories: favorite channels are listed, private categories stay out of "All channels". 7. Open Movies right after the start: still the loading skeleton. 8. A list with several playlists or an own sublist: the old behaviour (skeleton until the list is there).
- Status: **not device tested**. JVM tests in `HomeSnapshotLogicTest` (4 new, 29/29 run with kotlinc and JUnit): the skeleton rule and when the early read runs. The grouping and order are the code of the in-memory list (`LiveHomeCache.build`, `GroupIndex.build`); the channel list equals the stored one by the T-108d probe (`Catalog.live`), not re-tested on a device here.

### B-301 Search right after the start: database hits first, the Search tab opens with the database (T-290)

- Expected: with a saved playlist in the database mode, the Search tab opens as soon as the playlist database is readable (about 0.25 s after the start), also while the stored list is not shown yet; before it showed the loading skeleton until the list was there. Typing at least two letters shows the movie and series hits from the playlist database after the usual typing pause, without waiting for the search index of the live channels. The live channel hits (and the programme hits) are added when the list and the index are there; the hits already shown stay and are completed without a new pause. In the end the hits and their order are the same as before. The list without private categories is no longer filtered on the main thread when the Search opens: until it is ready, the live and recent rows are empty. "Recently watched" and word suggestions may appear a few seconds later (they need the list). The memory mode is unchanged (the hits wait for the index).
- Marker: `fun openAllowed(hasChannels: Boolean, dbReady: Boolean)` in `app/src/main/java/com/ipvio/stream/SearchStartLogic.kt`
- Marker: `fun canSearch(indexReady: Boolean, dbReady: Boolean)` in `app/src/main/java/com/ipvio/stream/SearchStartLogic.kt`
- Marker: `fun visiblePeek(all: List<Item>)` in `app/src/main/java/com/ipvio/stream/PrivateCats.kt`
- Marker: `tab == 4 && searchOpen` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV, playlist with about 56,600 channels, 188,000 movies, **not device tested**): 1. Force-stop, start, press the Search key as soon as Home shows its rows: the search opens (no skeleton) and the field has the focus. 2. Type "news": movie and series rows appear; Settings > Diagnostics > Log has "U4" (time of the first hits since the tab was opened) and "S4 search". 3. A few seconds later (stored list shown) the row of live channels with "news" appears without the movie rows flickering. 4. Type the same text after the start is complete: the same hits as before this change (compare the first 10 titles of each row). 5. With a private category set (Settings > Private categories) open Search right after the start: no stutter; private titles are not found. 6. Memory mode (a list that fits memory, database mode off): Search behaves as before. 7. Phone remote search: unchanged.
- Status: **not device tested**. JVM test `SearchStartLogicTest` 5/5 (kotlinc + JUnit, not Gradle). The S6 trace after T-281 was not available: the cause of the 10.5 s first open is **unverified**; this change removes two waits visible in the code (the tab waited for the list; the hits waited for the index).


### B-302 Home billboard: changes after focus rests 300 ms, smooth navigation (T-293 to T-296)

- Expected: on the Home screen the billboard (background picture and the info at the top left) changes to a new title only after the focus has stayed 300 ms on one card. While a direction key is held, or keys come faster than every 300 ms, the old billboard stays; picture and info always change together (never the picture of one title with the text of another). Moving back to the title already shown within 300 ms changes nothing. With "Motion" off the change has no cross-fade. The trailer still starts 2 s after the title is shown (not after the first key); the live preview starts when the shown title is the channel; calm mode, "Stop trailer" and the held-key logic follow the focused title as before. Navigating the rows is smooth on the Fire TV (target: median `DrawFrame` at most 5 ms, at most 10 % janky frames; measured by the maintainer, see the task files T-293 to T-296).
- Marker: `const val SETTLE_MS = 300L` in `app/src/main/java/com/ipvio/stream/BillboardSettleLogic.kt`
- Marker: `BillboardSettleLogic.waitMs(bbItemState.value?.id` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (Fire TV, Home with the big preview, **not device tested**): 1. Press Right once and wait: after about 0.3 s picture and info change together. 2. Hold Right for 5 s: picture and info stay on the first title, then change once to the last title after the release. 3. Press Right, Left within 0.2 s: nothing changes. 4. Settings > View > Motion off: the change has no cross-fade. 5. Rest 2 s on a movie with a trailer: the trailer starts about 2 s after the picture changed. 6. Rest on a live channel card: the muted live preview starts. 7. While the trailer plays, wait 3 s: calm mode as before (B-045); "Stop trailer" works. 8. Diagnostics > Log: with a debug or bench build and `--ei bb_mask 1` the line `Billboard mask: 1 (focus rest off)` appears and the billboard follows every step.
- Status: **not device tested**. Stages T-294 to T-296 add markers for baking, cross-fade and covered backgrounds to this entry.

### B-303 Home billboard background: one baked picture, same look (T-294)

- Expected: the background of the Home billboard (and of the Search page, darkened) looks like before: the title's picture across the whole screen (classic: top right aligned; cinema view: centred), the reading shade from the left behind the text, the fade into the theme background from the bottom. The picture is made once per shown title in the background and drawn in one step; the old picture stays until the new one is ready (never a black or empty screen between two titles). With a trailer playing, the picture steps aside and the video shows through the hole; in calm mode the shades fade out as before. A live channel shows its box with the still or logo and the muted preview; a title without a picture shows the colour placeholder. The picture is made at most 1280 x 720 and scaled up (approved, maintainer's order); gradients show no stripes. A low-memory trim empties the stored pictures; the next title makes its picture again.
- Marker: `fun bakeSize(windowW: Int, windowH: Int, srcW: Int, small: Boolean = false, half: Boolean = false): Size` in `app/src/main/java/com/ipvio/stream/BillboardBakeLogic.kt`
- Marker: `val FADE_CINEMA: List<Pair<Float, Float>>` in `app/src/main/java/com/ipvio/stream/BillboardLogic.kt`
- Marker: `else BakedBackdrop(item, modifier, dim, trailerOn, liveOn, calmFade, cinema, readShade, fade)` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `ImageBitmap(size.w, size.h, ImageBitmapConfig.Argb8888, hasAlpha = false)` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Marker: `BillboardBake.clear()` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Test steps (Fire TV, 1080p, **not device tested**): 1. Home with the big preview (cinema view and, in Settings > View, Classic): same titles before and after, compare screenshots: no stripes in the gradient, text readable, picture not visibly softer. 2. A series and a movie: same. 3. A title without a picture: colour placeholder with the initials, shades over it. 4. A live channel card: box at the top right with still or logo, preview plays after 1.5 s. 5. Rest 2 s on a title with a trailer: the video plays through the hole, after 3 s calm mode hides rows and shades, any key brings them back. 6. Open Search, move over the results: the darkened picture follows. 7. Sidebar open and closed: the picture is the same. 8. With a debug or bench build and `--ei bb_mask 2` the old drawing way is used (same look). 9. At 4K output compare with a 1080p screenshot of the same title.
- Status: **not device tested**. JVM tests in `BillboardBakeLogicTest` (size, crop, cache key, gradient stops unchanged). Screenshots before and after: open (maintainer).

### B-304 Home billboard: cross-fade and fade in one draw step (T-295)

- Expected: when the shown title changes, the old picture fades into the new one over 600 ms (no fade with "Motion" off), without a dip towards the background in the middle. Entering and leaving the billboard (when the focus moves between the slideshow, the tiles and the title rows) fades it in and out over about 0.5 s as before. Calm mode, trailer hole and live channel look as in B-303.
- Marker: `fun modulateAlpha(cheap: Boolean, hole: Boolean, hasPicture: Boolean, fading: Boolean, shadeLive: Boolean = false): Boolean` in `app/src/main/java/com/ipvio/stream/BillboardBakeLogic.kt`
- Marker: `BillboardBackdrop(bi, Modifier.fillMaxSize(), fade = fade,` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (Fire TV, **not device tested**): 1. Step to the next card and wait: the picture changes with a soft fade of about 0.6 s, no flash of the background. 2. Settings > View > Motion off: the picture changes without a fade. 3. Move from a title row up to the slideshow and back: the billboard fades out and in, text and picture together. 4. Step from a movie to a live channel and back: no black or empty frame. 5. With a debug or bench build and `--ei bb_mask 4` the old layered fade is used (same look, more GPU work).
- Status: **not device tested**. JVM tests in `BillboardBakeLogicTest` (live shade share, when alpha goes into the draw).

### B-305 Covered backgrounds are not painted (T-296)

- Expected: nothing looks different. At the start of the app no other colour shows before the first screen. While the Home billboard picture fills the whole screen the app's own background fill underneath is not painted; as soon as the billboard fades, a trailer plays (the video shows through its hole), the picture is missing or the layout leaves an edge free (screen inset, sidebar position), the fill is painted again, in the same frame. A card picture hides the colour gradient behind it once it is loaded; a card whose picture is missing, still loading or not from TMDB still shows the gradient.
- Marker: `fun opaqueCover(` in `app/src/main/java/com/ipvio/stream/BillboardBakeLogic.kt`
- Marker: `holeBackground(Bg, skipWhenCovered = true)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `window.setBackgroundDrawable(if (draw) windowBg else null)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `private fun Modifier.cardUnderlay(` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Test steps (Fire TV, **not device tested**): 1. Force-stop and start: no flash of another colour, no black bars; Home shows its rows. 2. Home with the big preview: move over several titles; the billboard picture covers the whole screen, no gap at the edges (also with Settings > screen margin set, if present). 3. Move up to the slideshow and down again: the billboard fades out and in without a black frame. 4. A title with a trailer: the video shows through the hole, rows and text on top; when the trailer ends the picture returns. 5. Open Movies, Series, Live TV, Settings, Search, the player and go back: backgrounds as before. 6. Poster rows: a poster that loads late shows the gradient first, then the poster. 7. `--ei bb_mask 8` in a debug or bench build: the same look (the fills are painted again).
- Status: **not device tested**. JVM tests in `BillboardBakeLogicTest` (rule of the root cover).

### B-306 Home billboard on its own layer, experiment behind the measurement bit 16 (T-297)

- Expected: only in a debug or bench build started with `--ei bb_mask 16` (or with 16 added to another mask): the billboard picture is shown by a layer behind the app window and looks the same as without the bit; a title change is a cut (no cross-fade). Without the bit nothing changes and no extra view exists. If the layer is not ready, the picture is drawn as before (no hole).
- Marker: `fun layerShowing(` in `app/src/main/java/com/ipvio/stream/BillboardBakeLogic.kt`
- Marker: `BillboardSurface.sync(this)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV, **not device tested**, bench or debug build): 1. `--ei bb_mask 16`: Home, move over titles: the picture follows after the rest, no black or empty billboard. 2. Rest on a title with a trailer: the video shows, afterwards the picture. 3. Open a title (detail page) and go back; start a channel and go back; press Home and return to the app: the billboard is there. 4. Live channel card: box with the preview. 5. Diagnostics: `Billboard mask: 16 (own layer on)`. 6. Perfetto: sections `bb.surface` only on a title change.
- Status: **not device tested**; experimental.

### B-307 Diagnostics show device memory, earlier process ends and an unfinished playlist load (T-299)

- Expected: after a cold start, Settings > Diagnostics shows "Device memory: … RAM, … free, low-RAM device …, system low …, app heap …, playlist budget …". On Android 11 and later it also shows up to three "Previous end: …" lines of the last 7 days (for example "low memory, in front, 212 MB in use, 35 min ago"); Fire OS 7 (Android 9) shows none. If the app was ended while a playlist was loading, "Start: the last playlist load did not finish (attempt n of 3) …". When a load stops for memory, the "Device memory" line follows the failure. Nothing else changes.
- Marker: `fun exitLine(` in `app/src/main/java/com/ipvio/stream/ExitInfoLogic.kt`
- Marker: `ExitInfo.noteOnce(this)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Cold start: the "Device memory" line is there once. 2. On an Android 11+ device: end the app with `adb shell am kill com.ipvio.stream` while it is in the background, start it again: a "Previous end" line. 3. Start adding a large playlist, end the app with `adb shell am force-stop` while the titles are read, start again: the "did not finish" line. 4. On the weak device: add the large playlist and send the report.
- Status: **not device tested**.

### B-308 A new or unmarked Xtream login loads through the provider's API first (T-300)

- Expected: adding an Xtream login (or refreshing one with no stored decision) loads through the API; Diagnostics shows "loaded through the provider's API (first choice)". The list holds one entry per series; episodes appear when a series is opened. If the API does not deliver, the list loads through get.php as before. A login with an incomplete API stays on get.php afterwards. An address with extra filters stays on get.php.
- Marker: `object XtreamFirstLogic` in `app/src/main/java/com/ipvio/stream/XtreamFirstLogic.kt`
- Marker: `private fun apiFirst(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Add an Xtream login: the Diagnostics note names the API; Home, Movies, Series, Live TV fill. 2. Open a series: seasons and episodes load; play an episode; it appears in Continue watching. 3. Download an episode; check "Newly added" for series. 4. Use a login whose API fails: it loads through get.php. 5. Add an address with `&category=1`: it loads through get.php.
- Status: **not device tested**.


### B-309 A memory-tight load keeps no movies and series in memory instead of stopping and parsing again (T-301)

- Expected: when the heap stays tight at the smallest window, the load drops the movies and series held in memory (they stay in the database; live channels and your own titles stay) and goes on. Diagnostics shows "movies and series no longer kept in memory while reading". On a weak device (memory tier 0 or a heap of at most 256 MB) the database holds only the shown languages from the start (Diagnostics: "weak device, only the shown languages are written"); changing the language choice there needs a new load. At most one "list read and parsed" line per load.
- Marker: `fun dropVod(` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `fun leanLoad(` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Test steps (**not device tested**): 1. On the weak device add the large list; Settings > Diagnostics shows one "list read and parsed" line and no second parse. 2. Home, Movies and Series open from the database after the load (rows may come from the database, slower than from memory). 3. Your own titles (favourites, Continue watching) still show. 4. Change the language choice: a new load starts (weak device only).
- Status: **not device tested**.

### B-310 A load continued after the app was ended runs lean (T-305)

- Expected: when the app was ended while a playlist loaded and the load continues by itself (attempt 2 or 3), it writes only the shown languages and the genre detection, search index and movie source index wait for it (up to 15 minutes). Diagnostics shows "continued load (attempt 2), lean mode". A load started by hand is not lean on a normal device. At most three automatic attempts, as before.
- Marker: `fun leanResume(` in `app/src/main/java/com/ipvio/stream/LoadLogic.kt`
- Marker: `LIST_WAIT_RESUMED_MAX_MS` in `app/src/main/java/com/ipvio/stream/BgWorkLogic.kt`
- Test steps (**not device tested**): 1. Add a large list, force-stop the app while it loads, start it again. 2. The add screen continues the load; Settings > Diagnostics shows the "continued load" line. 3. The list finishes; Home, Movies and Series open. 4. Add the list again by hand: no "continued load" line.
- Status: **not device tested**.

### B-311 Weak devices use the small start window for every list (T-302, T-307e)

- Expected: on a weak device (memory tier 0, or heap of at most 256 MB) every list, also a first load whose size is not known yet and a list under 60,000 titles, keeps the small start window in memory (newest titles, live channels, own titles); other titles come from the database (Home rows, "Show all", categories, Search as above 60,000 titles). Other devices are unchanged.
- Marker: `fun weakWindow(` in `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt`
- Marker: `private fun weakWindow()` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. On the weak device add a small list (a few thousand titles) and a large one. 2. Home rows, Movies, Series, Search and own titles all show. 3. Diagnostics shows "Start: window of N titles". 4. A normal device with a small list still shows the whole list at once.
- Status: **not device tested**.

### B-312 An unchanged list is not parsed or written again at a refresh (T-303)

- Expected: when a refresh downloads exactly the text the stored list was made from (same CRC32 and length as the gzip trailer of the stored list), and the language selection is the one the shown list was made with, the load skips the parse and the database write; the shown list, Home and the database stay as they are, the refresh counts as done, Diagnostics shows "list unchanged since the last load, parse and database write skipped". A changed list, another language selection, a language or content question, a non-UTF-8 download or a failed signature read run the normal load. Not for the streamed Xtream path (no file before the parse) and not for the background refresh while the app is closed.
- Marker: `object ListSignatureLogic` in `app/src/main/java/com/ipvio/stream/ListSignatureLogic.kt`
- Marker: `private fun sameListAsStored(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Add an M3U address (or upload a file), wait until it is loaded. 2. Reload it by hand again without changing the list on the server: Diagnostics shows the "list unchanged" line, the list stays as it was. 3. Change one entry on the server (or use another list under the same address) and reload: the normal load runs and shows the change. 4. Change the language selection, reload: normal load. 5. Pull the plug or end the app during a reload: the old list is still complete.
- Status: **not device tested**.

### B-313 Diagnostics line "Memory after Home" (T-307a)

- Expected: once per app process, 3 seconds after the first Home rows are on screen, Diagnostics gets one line "Memory after Home: heap ... of ..., native ..., total PSS ..., window N titles, slim index N entries, image cache ... of ..., baked pictures N (... MB), live preview on/off". Numbers only; nothing is stored and nothing on screen changes. The reading runs on a low-priority thread. A value that cannot be read shows "unknown".
- Marker: `object HomeMemoryLogic` in `app/src/main/java/com/ipvio/stream/HomeMemoryLogic.kt`
- Marker: `HomeMemory.noteOnce(ctx)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**): 1. Start the app cold and wait on Home. 2. After about 5 seconds open Settings, Diagnostics: one "Memory after Home" line with all values. 3. Go to another page and back to Home: no second line. 4. Optional: `adb shell dumpsys meminfo com.ipvio.stream` at the same moment and compare the total PSS.
- Status: **not device tested**.

### B-314 TMDB cover index read lean (T-307b)

- Expected: at every start the stored cover index (`_slim.idx`) is read by an own flat reader and equal strings (genre names, country codes, language codes, years) are shared between titles, instead of one `JSONObject` per title. The file, its format and its writer are unchanged; covers, ratings, genres, countries and "not found" marks come back exactly as before. A damaged line is skipped, the others load. Diagnostics shows the existing "stored covers read" timing line.
- Marker: `object SlimIndexLogic` in `app/src/main/java/com/ipvio/stream/SlimIndexLogic.kt`
- Marker: `SlimIndexLogic.parse(line, t + 1, interner)` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Test steps (**not device tested**): 1. Use a build with a stored cover index from the previous version: start the app, Home shows covers and ratings as before, Movies sorted by genre and "Show all" by rating work. 2. Settings, Diagnostics: "stored covers read" with the same entry count as before and a shorter time. 3. Open a title that was not matched earlier: it is not asked at TMDB again (the "not found" marks were read). 4. Restart: the index written by this build loads again.
- Status: **not device tested**.

### B-315 Small images and no kept Home in "Automatic" on 1 GB devices (T-307c)

- Expected: with "Device performance" on "Automatic" and a detected memory tier 0 (about 1 GB), card posters and landscape images load in the smaller size (w185 / w300) and the home screen is not kept composed under a detail page. Tier 1 and 2 in "Automatic", "Strong device" (also on tier 0) and "Weak device" behave as before.
- Marker: `smallImages = low, searchOnDemand = false,` in `app/src/main/java/com/ipvio/stream/DevicePerfLogic.kt`
- Marker: `keepHome = !low,` in `app/src/main/java/com/ipvio/stream/DevicePerfLogic.kt`
- Test steps (**not device tested**): 1. On a 1 GB device in "Automatic": Home, Movies and Series cards show; Diagnostics "Memory after Home" shows a lower image cache use than before. 2. Open a title, go back: Home is built again and shows its rows. 3. Switch to "Strong device": cards are sharp again and Home stays kept. 4. On a device with more memory in "Automatic" nothing changes.
- Status: **not device tested**.

### B-316 Smaller billboard bake on devices with little memory (T-307d)

- Expected: with "Weak device", or "Automatic" on a device of about 1 GB, the baked Home billboard picture is made at most 960 x 540 and two pictures stay cached (about 4 MB). Every other device and "Strong device": at most 1280 x 720, four pictures, as before.
- Marker: `fun cacheSize(small: Boolean)` in `app/src/main/java/com/ipvio/stream/BillboardBakeLogic.kt`
- Marker: `fit(small)` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Test steps (**not device tested**): 1. 1 GB device, "Automatic": Home with the big preview shows the picture, a little softer on a 1080p TV, no gaps or stripes. 2. Diagnostics line "Memory after Home": the baked pictures are about 4 MB or less. 3. Set "Strong device": the picture is sharp again after a new title is baked. 4. Move over several titles: no black picture, the cross-fade works.
- Status: **not device tested**.

### B-317 Start jobs one after the other on weak devices (T-307f)

- Expected: on a weak device (memory tier 0 or a heap of at most 256 MB) the TMDB cover index is read after the stored list (at most 6 s later). Every other device: it starts at once, as before. Since T-318c the update check, Drive backup timer and expiry check (WorkManager setup) are a job of the start queue on every device (B-330), no longer a fixed 8 s on weak devices. Covers, ratings and the update check work as before, only a moment later.
- Marker: `fun indexKeepsWaiting(` in `app/src/main/java/com/ipvio/stream/StartupLogic.kt`
- Marker: `StartQueue.run(StartQueueLogic.RANK_UPDATER)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Weak device, cold start: the first Home rows appear; covers and ratings follow a moment later (Diagnostics "stored covers ready" later than on a normal device, U1 not later). 2. Wait 10 s: the update check and the backup still run (Settings shows the usual state). 3. Open the profile picker at the start: covers still load. 4. Normal device: start looks as before.
- Status: **not device tested**.

### B-318 Live preview on Home off by default on weak devices (T-307g)

- Expected: while the viewer never changed "Live preview on the home screen" (no stored `home_preview`), it is off with "Weak device" and with "Automatic" on a device of about 1 GB (memory tier 0), and on in every other case. A stored value (switched on or off by the viewer) always wins. The player reset writes the device default. Nothing else changes (B-042, B-043 as before when the switch is on).
- Marker: `fun homePreviewDefault(` in `app/src/main/java/com/ipvio/stream/DevicePerfLogic.kt`
- Marker: `DevicePerfLogic.homePreviewValue(` in `app/src/main/java/com/ipvio/stream/Playback.kt`
- Test steps (**not device tested**): 1. 1 GB device, fresh install or cleared data: Settings > Player shows "Live preview on the home screen" off; Home shows no playing preview. 2. Switch it on, restart: preview plays, switch stays on. 3. Player reset on the weak device: switch is off again. 4. Normal device: switch on by default, as before.
- Status: **not device tested**.

### B-319 `Frames:` lines limited in the Diagnostics log (T-311)

- Expected: the Diagnostics log gets at most one `Frames:` line per minute (several janky windows are summed, then `windows=N` is added), and none while a playlist download or parse runs; the first line after the load covers it. B-273 otherwise as before (janky windows only, same line text for a single window). A long load keeps its own start lines in the log.
- Marker: `class FrameLogGate(` in `app/src/main/java/com/ipvio/stream/FrameStatsLogic.kt`
- Marker: `frameGate.offer(` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Start a large playlist reload and wait until it ends: Diagnostics still shows the start lines of the load, no `Frames:` line between them, at most one `Frames:` line right after. 2. Move through the menus on a weak device for 3 minutes: no more than 3 `Frames:` lines. 3. Normal device: no jank, no `Frames:` line (as before).
- Status: **not device tested**.

### B-320 Automatic test build: no stack sampling and no read tests during a phase (T-312)

- Expected: test builds only (never the build for users). While an automatic test phase runs (`AutoTest.running`), the load profile writes only its counters (time, CPU, GC, heap; the line "stack samples off (automatic test), counters only") and takes no stack samples; the "Database read test", "Database live test" and "Search keys test" wait until the phase has written its report (at most 120 minutes) and then run without the comparison with the in-memory list. Outside the automatic test (manual debug use) the profile samples and the tests run as before.
- Marker: `fun sampleStacks(` in `app/src/main/java/com/ipvio/stream/AutoTestLogic.kt`
- Marker: `AutoTestLogic.readTestsWait(` in `app/src/main/java/com/ipvio/stream/Catalog.kt`
- Test steps (**not device tested**): 1. Run the weak1 autotest (debug build): the log of phase 1 has "Profile parse: stack samples off (automatic test), counters only" and no "Profile parse, loading thread" lines; "Load stats" lines are there. 2. The three read-test lines appear only after "phase 1 done" (progress file) and not between the load and the checks. 3. Phase 2: the read tests appear after its report. 4. Debug build started by hand without `--es autotest`: profile lines with stack samples and the read tests as before.
- Status: **not device tested**.

### B-321 Looping animations: off with Motion off, stepped on a weak device (T-310)
- Expected: with "Motion: off" the loading circle, the placeholder pulse, the loading emblem and the loading bars stand still and no endless transition runs. On a weak device ("Weak device", "Automatic" on a 1 GB device) they move in steps (circle and pulse 4 per second, emblem and bars 1 per second). The slideshow bar on Home no longer exists (T-318b, B-329: plain dots). On a strong device they move smoothly as before. Placeholder cards of database pages not read yet stand still unless the device is strong and motion is on. The `Frames:` line in Diagnostics ends with `loops=N` while looping animations are composed.
- Marker: `fun mode(motion: Int, lowMemory: Boolean)` in `app/src/main/java/com/ipvio/stream/LoopAnimLogic.kt`
- Marker: `fun rememberLoopPhase(` in `app/src/main/java/com/ipvio/stream/Ui.kt`
- Marker: `rememberItemShimmerAlpha()` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `fun barFill(elapsedMs: Long, totalMs: Long, stepMs: Long)` in `app/src/main/java/com/ipvio/stream/LoopAnimLogic.kt`
- Test steps (**not device tested**): 1. Weak device, start a large reload: the emblem and the bar move once per second, Diagnostics has no `Frames:` line inside the load. 2. "Motion: off": circle, emblem, bar, Home skeleton stand still. 3. Strong device: circle, pulse and bar move smoothly as before. 4. Open a large database category on a weak device: placeholder cards stand still, no pulse. 5. Idle on Home after the start: the next `Frames:` line (if any) shows `loops=` absent or 0. 6. (Replaced by B-329: the slideshow bar is gone.)
- Status: **not device tested**.


### B-329 Home slideshow: starts late, stops when nobody uses it, no endless animation (T-318b)
- Expected: the big picture on Home shows plain dots under it (the long dot is the current picture, no bar that fills). The slideshow starts 20 seconds after the first Home rows are shown, changes the picture every "Banner changes" seconds (setting unchanged, "Never" = no slideshow), and stops 2 minutes after the last key press; the current picture and text stay. Any key press runs it again for 2 minutes (the slide timer starts fresh). The picture is a cut on a device below memory tier 2 (about 3 GB RAM) and with "Motion: off"; on a strong device with motion on it fades in at most 300 ms. The text changes together with the picture (no own fade). Home idle (no keys, after the first 2 minutes) draws no frames from the slideshow.
- Marker: `fun running(nowMs: Long, u1Ms: Long, lastKeyMs: Long)` in `app/src/main/java/com/ipvio/stream/HeroSlideLogic.kt`
- Marker: `fun fadeMs(memTier: Int, motion: Int)` in `app/src/main/java/com/ipvio/stream/HeroSlideLogic.kt`
- Marker: `HeroSlideLogic.running(` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `StartGate.homeShownAtMs` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `fun lastKeyUptime()` in `app/src/main/java/com/ipvio/stream/Calm.kt`
- Test steps (**not device tested**): 1. Start the app, open Home, press nothing: the picture stays for about 20 s after the rows appear, then changes every n seconds (default 9) for 2 minutes, then stands still. 2. Press a key (arrow): the slideshow runs again for 2 minutes. 3. Fire TV stick / weak1: the picture is a cut, no fade; strong device: short fade. 4. "Motion: off": cut everywhere. 5. "Banner changes: Never": no change at all, stored value unchanged after an update. 6. Script idle check (`-Bench`): frames per minute 60 s after the start and 3 minutes later (target at most 20 per minute in the first 2 minutes, at most 2 afterwards).
- Status: **not device tested**.

### B-322 Xtream list entries keep only the fields the app reads (T-308, part 1)
- Expected: loading an Xtream login through the provider's API gives the same list as before (same channels, movies, series, groups, logos, catch-up, years, TMDB ids, episodes). Only the reading is lighter: values of fields the app never uses (plot, cast, director, genre, backdrops, ratings) are skipped instead of being read into texts.
- Marker: `fun wanted(key: String)` in `app/src/main/java/com/ipvio/stream/XtreamFieldsLogic.kt`
- Marker: `XtreamFieldsLogic.wanted(n)` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Test steps (**not device tested**): 1. Xtream login that loads through the API: load it and compare the Diagnostics entry count and the numbers of channels, movies and series with the build before. 2. Open a series with episodes, a movie with a year and a channel with catch-up: all as before. 3. On a weak device: the "Memory" lines of the load show less allocation (not measured yet).
- Status: **not device tested**.

### B-323 Playlist parser: fewer allocations per line, same titles (T-314)
- Expected: loading a playlist (M3U or Xtream) gives exactly the same entries as before: same titles (language prefix such as "DE: " or "EN | " removed, dash tag such as "EN - " removed, brackets and quality tags removed), same catch-up detection, same quality tags. Only the work per line is lighter on plain ASCII text; text with other characters runs the old code.
- Marker: `fun prefixEnd(s: String, out: IntArray)` in `app/src/main/java/com/ipvio/stream/ParseFastLogic.kt`
- Marker: `fun dashTag(s: String, out: IntArray)` in `app/src/main/java/com/ipvio/stream/ParseFastLogic.kt`
- Marker: `fun containsFold(s: String, needles: Array<String>)` in `app/src/main/java/com/ipvio/stream/ParseFastLogic.kt`
- Marker: `ParseFastLogic.containsFold(line, MENTION_WORDS)` in `app/src/main/java/com/ipvio/stream/CatchupLogic.kt`
- Marker: `internal fun trimEnds(t: String)` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Test steps (**not device tested**): 1. Load an M3U list and an Xtream login: entry counts, channel names without "DE:" or "EN -" prefixes, movies and series as before. 2. A channel with catch-up (catchup attribute) still shows past shows. 3. Names with accents or other scripts look as before. 4. Weak device: the parse time of a large list in the Diagnostics timing lines is not longer than before (a gain is expected, not measured).
- Status: **not device tested**.

### B-324 Weak device: background jobs wait for the first Home rows (T-313)
- Expected: the language versions of titles, the movie source index, the genre detection and the database migration and shrink of the stored list start only after Home showed its first rows. T-318c: this is the rule of the start queue (B-330) and holds on **every** device now (before: weak devices only). Waiting for the first rows is limited to 10 minutes on a weak device (memory tier 0 or heap up to 256 MB) and 3 minutes on others. Everything they feed (detail page languages, Play sources, genres) still appears, a little later. Private categories are NOT delayed (they hide private titles on Home).
- Marker: `fun homeKeepsWaiting(homeShown: Boolean, waitedMs: Long, weak: Boolean)` in `app/src/main/java/com/ipvio/stream/StartQueueLogic.kt`
- Marker: `StartGate.homeShown = true` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `StartQueue.run(StartQueueLogic.RANK_LANG)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Weak device, restart with a stored large list: the Diagnostics lines "Start: stored list ... read in" and the S1 and U1 times are not longer than before (a gain is expected, not measured). 2. After Home is shown, open a series detail page a minute later: other language versions are listed. 3. Play a movie that exists on several sources: sources are offered. 4. Normal device: start unchanged.
- Status: **not device tested**.

### B-325 Large guide preparation on the guide worker (T-315, PR #376)

- Expected: starting or reloading the guide with a very large playlist does not make the caller build the channel list. Exact guide ids match without display-name or normalised-id indexes; both are built only when a channel needs them. Programme text that is not stored is not read. Guide results and the stored guide copy are the same as before. A playlist without live channels still shows the "no channel ids" status and leaves a running guide load alone.
- Marker: `val byNormId by lazy(LazyThreadSafetyMode.NONE)` in `app/src/main/java/com/ipvio/stream/EpgMatchLogic.kt`
- Marker: `val chans = ArrayList<EpgMatchLogic.Channel>()` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Test steps (**not device tested**): 1. Large playlist with a guide: reload the guide (force). The menus stay responsive while it loads. 2. Channels with exact ids, near ids (country or quality suffix) and no id show the same programme as before. 3. Restart the app: the stored guide opens. 4. A playlist with movies only: status shows no channel ids.
- Status: **not device tested**. `EpgMatchLogicTest` 12/12 run with kotlinc; `Epg.kt` compiled only by CI.


### B-326 Additional playlists follow their own refresh plan (T-316, PR #374, issue 217)

- Expected: each additional playlist is refreshed by its own plan, or by the general plan when it is shown next to the main list, at the start and in the background job. A playlist set to "Manual only" is never downloaded automatically, also not when the main playlist is refreshed. "At every start" lists are refreshed once in the start pass, not by the background job. The refresh time of a downloaded additional playlist is kept per playlist. Reload by hand (main or other playlist), adding a playlist and the recovery of a missing stored copy still download.
- Marker: `fun automaticDue(plan: UpdatePlan` in `app/src/main/java/com/ipvio/stream/PlaylistRefreshLogic.kt`
- Marker: `loadExtras(c, network = !startup && !scheduled)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `fun markForExtra(c: Context, url: String)` in `app/src/main/java/com/ipvio/stream/PlaylistRefresh.kt`
- Test steps (**not device tested**): 1. Two playlists, main with plan "At every start" and the second shown next to it with plan "Manual only": restart; only the main list downloads (Diagnostics). 2. Reload the second list by hand: it downloads. 3. Second list with plan "Every 1 hour", shown: it refreshes at the start only when an hour has passed. 4. Second list with no own plan, shown, general plan "Daily": refreshes once a day, not at every main refresh. 5. Delete the stored copy of a second list (or add a new one): it is downloaded again. 6. Reload the main list by hand: shown extra lists download as before.
- Status: **not device tested**. `PlaylistRefreshLogicTest` 14/14 run with kotlinc; `PlaylistStore.kt`, `MainActivity.kt`, `Updater.kt` compiled by CI only.

### B-327 Crash handler is installed once per process (T-317, PR #378)

- Expected: recreating the main activity (rotation, theme change, memory) keeps one IPVIO crash handler for the process. It saves the crash type and the first app stack frames once and then passes the exception to the original handler. The stored crash record (`ipvio_crash`, keys `last`, `at`) is unchanged.
- Marker: `fun runOnce(install: () -> Unit): Boolean` in `app/src/main/java/com/ipvio/stream/CrashHandlerLogic.kt`
- Marker: `once.runOnce { installHandler(ctx) }` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Test steps (**not device tested**): 1. Open the app, rotate or change the theme several times so the main screen is recreated. 2. Cause one controlled crash in a test build: one record appears under the crash information in Diagnostics, and the system crash dialog or restart behaves as before. 3. The crash information still shows the type and place after the restart.
- Status: **not device tested**. `CrashHandlerLogicTest` 3/3 run with kotlinc 2.0.21 and JUnit; `Mem.kt` compiled by CI only.

### B-328 Bench build and honest start measurement (T-318a)

- Expected: the CI build also produces `ipvio-stream-bench`: optimized like the release (R8, not debuggable, baseline profile), debug key, test app ID `.test`. Only test hooks accept it (automatic device test, load profile, billboard mask); everything else behaves like the app for users (database guard, probes). The app writes one Diagnostics line per process: `Start: onCreate N ms, first frame N ms after process start` (numbers only). In the test builds the automatic test also writes its result, live and progress files to the app folder on shared storage so the PC script can read them from a non-debuggable build. The build for users is unchanged.
- Marker: `fun allowed(debug: Boolean, buildType: String): Boolean = debug || buildType == "bench"` in `app/src/main/java/com/ipvio/stream/TestBuildLogic.kt`
- Marker: `fun line(processStartUptime: Long, onCreateDone: Long, firstFrame: Long): String` in `app/src/main/java/com/ipvio/stream/TestBuildLogic.kt`
- Marker: `StartTimingLogic.line(` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)` in `app/src/main/java/com/ipvio/stream/AutoTest.kt`
- Marker: `create("bench")` in `app/build.gradle.kts`
- Test steps (**not device tested**): 1. In the app for users nothing changes (no new setting, no new line besides the Diagnostics entry). 2. Install the `ipvio-stream-bench` APK of a CI run next to the normal app: it starts, shows "IPVIO Stream", Settings > Diagnostics shows `Start: onCreate ... first frame ... after process start` once per start. 3. `tools\device-test\weak1-autotest.cmd -StartOnly -Bench -Run <id> -NoEmulatorStart -KeepAvdConfig` (Fire TV stick) writes `SUMMARY.txt` with the cold start (not compiled / compiled), the frame split (main thread, render thread, GPU), frames of 200 ms or more and `threads-*.txt` at 5, 15, 30 s. The playlist must have been added with the debug APK of the same CI run before.
- Status: **not device tested**. `TestBuildLogicTest` 6/6 and `BillboardPerfLogicTest` 7/7 run with kotlinc 2.0.21 and JUnit; Gradle, `MainActivity.kt`, `AutoTest.kt` and the PowerShell script not run here (CI compiles the app).

### B-330 One start queue for every device (T-318c)

- Expected: background work nobody waits for runs one job at a time, in this order: movie source index, search index, genre detection, language versions, database migration and shrink of the stored list, update check / Drive backup timer / expiry (WorkManager setup), sports alerts, Trakt sync and MDBList lists, update check on GitHub, refresh of the other playlists. Each job waits until Home showed its first rows (U1), then for its turn, then for a calm moment (3 s without a key, at most 60 s, then it runs anyway). A job that hangs frees its place after its hold time (45 s, 2 minutes for migration and shrink; 5 s for jobs that only start their own work); it is not stopped. This holds on every device, not only on weak ones. Not in the queue: the start-up load of the list, the stored guide copy (starts right after the list is shown), private categories (privacy), the cover index, category counts and top lists of Home. Everything the jobs feed appears, a few seconds later on strong devices.
- Marker: `fun nextId(waiting: List<Waiting>): Long` in `app/src/main/java/com/ipvio/stream/StartQueueLogic.kt`
- Marker: `fun slotFree(holderId: Long` in `app/src/main/java/com/ipvio/stream/StartQueueLogic.kt`
- Marker: `suspend fun enter(rank: Int` in `app/src/main/java/com/ipvio/stream/StartQueue.kt`
- Marker: `StartQueue.run(StartQueueLogic.RANK_SOURCES)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartQueue.run(StartQueueLogic.RANK_SEARCH)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartQueue.runSettled(StartQueueLogic.RANK_GENRE)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartQueue.run(StartQueueLogic.RANK_UPDATE_CHECK)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartQueue.run(StartQueueLogic.RANK_OTHERS)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartQueue.enter(StartQueueLogic.RANK_MIGRATE` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `StartQueue.enter(StartQueueLogic.RANK_SHRINK` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Normal device, cold start with a stored list: Home shows its rows (U1) as before; search, sources on Play, genres, language versions and the update check appear a few seconds later, one after the other (Diagnostics order of the start lines; no two heavy jobs at the same second). 2. Press keys continuously for 20 s after U1: no background job starts while keys are pressed (frame times in the bench script stay low). 3. Open Search 30 s after the start: it works (index built or built on open). 4. Play a movie that exists on several sources: sources are offered. 5. Weak device / Fire TV stick: U1 is not later than before; the jobs follow after U1. 6. Start the app and go straight into a channel (Home never shown): the jobs still run after at most 3 minutes (10 on a weak device). 7. B-031, B-033, B-294, B-317, B-324 as written.
- Status: **not device tested**. `StartQueueLogicTest` 11/11 and `StartupLogicTest` 26/26 run with kotlinc 2.0.21 and JUnit; `StartQueue.kt`, `MainActivity.kt`, `PlaylistStore.kt` compiled by CI only.

### B-331 The daily playlist refresh waits for a calm moment and pauses on keys (T-318d)

- Expected: when the app starts with a stored list on screen and the playlist is due for its refresh, the silent update no longer starts 4 seconds later. It starts at the earliest 60 s after Home showed its first rows, only after 20 s without a key, and never while a film or channel plays (it waits for the end of the playback). If Home never shows, it starts after 10 minutes at the latest (not while playing). While the update downloads, parses and writes the database, it pauses as long as a key was pressed in the last 1.5 s (one pause at most 10 s, all pauses together at most 3 minutes, then it runs on). While it waits the list does not count as loading (no spinner; the background jobs of B-330 are not held back by it). Reload by hand, adding, switching and removing a playlist start at once and are not paused: a waiting silent update gives way to them (the daily refresh is then done by the next start). Nothing else changes: B-163 (a failed update does not count as the day's refresh) and T-303 (an unchanged list is not parsed or written again) hold. Diagnostics: "Refresh: silent update started after N s" and "Refresh: silent update paused N times for keys, N s in total". Test builds only: `am start ... --ez refresh_due true` marks the refresh as due.
- Marker: `fun mayStart(nowMs: Long, homeShownAtMs: Long` in `app/src/main/java/com/ipvio/stream/RefreshCalmLogic.kt`
- Marker: `fun pauseStepMs(` in `app/src/main/java/com/ipvio/stream/RefreshCalmLogic.kt`
- Marker: `if (!awaitCalmRefresh()) return false` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private fun pauseForKeys()` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private suspend fun yieldToSilentWait()` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `RefreshTestHook.due` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): 1. Playlist due for refresh (or a test build started with `--ez refresh_due true`), cold start: Home shows its rows as before; Diagnostics shows "Refresh: silent update started after N s" with N at least 60 and no refresh spinner before that. 2. Press arrow keys continuously during the refresh: frame times stay low, the refresh only advances in the gaps (end line shows the pause count). 3. Start a movie 30 s after Home: the refresh does not start until the playback ended and 20 s have passed. 4. During the wait press "Reload" for the active playlist: it starts at once and finishes (no "already loading" and no wait of minutes). 5. Power cut or Home key during the wait: nothing is stored half; next start the refresh is due again. 6. Break the connection during the refresh: B-163 as written (the day is not marked). 7. Playlist unchanged on the server: Diagnostics "list unchanged ... skipped" (T-303). 8. Weak device (stick, weak1): U1 and the first keys are not slower than before, no frames over 200 ms during the first minute.
- Status: **not device tested**. `RefreshCalmLogicTest` 9/9 and `StartupLogicTest` run with kotlinc 2.0.21 and JUnit; `PlaylistStore.kt`, `MainActivity.kt`, `RefreshTestHook.kt` compiled by CI only.

### B-332 Cheaper Home frame: baked Hero, hardware copy of baked pictures, no fill under loaded posters (T-318e)

- Expected: the big picture (Hero) at the top of Home and of the Movies and Series tabs looks as before except for one change: the soft dark vignette towards the corners is gone; the left and bottom gradients, the title, buttons, dots and the parallax while scrolling are as before. The picture and its gradients are one baked picture (at most 1280 x 720, 960 x 540 on a weak device), made in the background; until it exists (or when a slide has no picture) the background and the two gradients are drawn live, never a hole. A slide change fades between two baked pictures (cut or at most 300 ms, B-329). Baked pictures (billboard and Hero) are copied to a hardware bitmap on API 26 and newer (outside the Java heap; on any failure the software bitmap stays). Poster cards (not live channel cards) draw the gradient and placeholder only until the poster has loaded; a poster that fails to load keeps them. Test builds: `bb_mask` bit 32 draws the old Hero layers, bit 64 keeps software bitmaps, bit 128 keeps the fills under loaded posters.
- Marker: `fun heroKey(url: String, w: Int, h: Int, bgArgb: Int): String` in `app/src/main/java/com/ipvio/stream/HomeFrameLogic.kt`
- Marker: `fun underlayVisible(live: Boolean, loaded: Boolean, lean: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/HomeFrameLogic.kt`
- Marker: `fun hardwareCopy(sdk: Int, enabled: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/HomeFrameLogic.kt`
- Marker: `suspend fun bakeHero(` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Marker: `Bitmap.Config.HARDWARE` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Marker: `internal fun HeroBakedPicture(` in `app/src/main/java/com/ipvio/stream/HeroBaked.kt`
- Marker: `if (baked) HeroBakedPicture(item, fadeMs, scrollY) else {` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `val underlay = HomeFrameLogic.underlayVisible(live, loaded, lean)` in `app/src/main/java/com/ipvio/stream/Components.kt`
- Test steps (Fire TV stick and weak1, **not device tested**): 1. Home, every slide of the Hero (let it run or press keys): picture, gradients, title and buttons look as before (no hole, no black flash at a slide change, no stripes in the gradients); compare with `--ei bb_mask 32` (old layers; the vignette in the corners is the only difference). 2. Scroll down and up: the picture moves slightly (parallax) and no light strip shows above it; "Motion: off": no parallax. 3. Movies and Series tabs: same Hero. 4. Open Search and a title list, move over the billboard titles: pictures are sharp as before, first frame of a new picture without a hitch (compare `--ei bb_mask 64`). 5. Poster rows: posters look as before; a poster that is slow to load shows the placeholder first, then the poster; a title with a broken poster address keeps its placeholder; live channel cards unchanged. 6. Low memory: Diagnostics "Memory after Home" counts the baked pictures (billboard plus Hero); after a memory trim they come back on the next slide. 7. Weak device: frames over 16.7 ms and `DrawFrame` median on Home idle and while moving between rows, bench build, with the mask 0 against 224 (32 + 64 + 128).
- Status: **not device tested**. `HomeFrameLogicTest` 8 and `BillboardPerfLogicTest` run with kotlinc 2.0.21 and JUnit; the Compose files compiled by CI only.

### B-333 Lighter first frame: reminders, audio levelling and live sync start after the first frame (T-318f)

- Expected: the app looks and behaves as before. Home's first frame no longer waits for the reminder alarm call, the audio levelling init and the live sync start; they run right after the first frame (once Home showed its rows, at the latest 4 s later). Reminders still fire (card in the app, notification when closed), the audio levelling mode and the reminder list in Settings show their stored values, and the live sync of favourites and history (only with Google Drive connected) still pulls and uploads. Diagnostics shows one line "Start: late init after N ms, took N ms".
- Marker: `fun ready(framesDrawn: Int, homeShown: Boolean, waitedMs: Long): Boolean` in `app/src/main/java/com/ipvio/stream/LateInitLogic.kt`
- Marker: `fun liveSyncMayStart(appInFront: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/LateInitLogic.kt`
- Marker: `runCatching { Reminders.init(ctx); Reminders.schedule(ctx) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `runCatching { LiveSync.start(ctx) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV stick and weak1, **not device tested**): 1. Cold start with a stored list: Home appears as before; Diagnostics has the line "Start: late init ...". 2. Set a reminder on a guide entry (lead time 5 min, entry starting in 6 min): with the app open a card with "Switch" appears at the time; close the app (Home button), set another one, a notification appears. 3. Force-stop and restart: the reminders are still in the list (bell, Settings) and the next alarm still fires. 4. Settings, audio levelling: the mode set before is shown after a restart. 5. With Google Drive connected and live sync on: change a favourite on the device, restart on a second device: the change arrives (and the other way). 6. Start the app from a reminder notification right after a restart: the channel opens and plays; the audio delay set before still applies.
- Status: **not device tested**. `LateInitLogicTest` 5/5 run with kotlinc 2.0.21 and JUnit; `MainActivity.kt` compiled by CI only.

### B-334 Device measurement: result files through logcat, key test stays on Home (T-319)

- Expected: **test builds only** (debug and bench; the app for users is unchanged). The automatic device test also writes every result file, live dump and progress line to logcat (tag `IPVIO-AUTO`, messages `AUTO1|<W or A>|<id>|<name>|<n>/<total>|<text>`, at most 3,000 characters of text per message, web addresses replaced by `<address>`), and writes an empty `.done` message when a phase starts. The device script reads the files from the app folder first and rebuilds them from its logcat capture when that gives nothing. A test-build intent extra `autotest_home` brings the running app to Home tab 0 with the focus on the content (existing `AppNav.homeSignal` path); `autotest_tab` writes the line "KEYTEST-END <name> tab=<N>" (log and Diagnostics). The script sends the first before each key test and every 15 s during it, and the second when the key test ends; the summary marks a key test "NOT ON HOME" when the tab is not 0. The release build ignores both extras and writes nothing to logcat.
- Marker: `fun reassemble(lines: List<String>): Map<String, String>` in `app/src/main/java/com/ipvio/stream/AutoLogLogic.kt`
- Marker: `fun messages(mode: Char, id: String, name: String, text: String): List<String>` in `app/src/main/java/com/ipvio/stream/AutoLogLogic.kt`
- Marker: `fun safeName(raw: String?): String` in `app/src/main/java/com/ipvio/stream/AutoLogLogic.kt`
- Marker: `emitLogcat(name, text, append)` in `app/src/main/java/com/ipvio/stream/AutoTest.kt`
- Marker: `fun keyTestExtras(intent: Intent?)` in `app/src/main/java/com/ipvio/stream/AutoTest.kt`
- Marker: `AutoTest.keyTestExtras(intent)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `else if (testHome) runCatching { ContentFocus.req.requestFocus() }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV stick, **not device tested, script not run**): 1. Add the playlist with the debug APK of the CI run of this change, then `tools\device-test\start-test.cmd -Bench -Run <run> -Restarts 3`. 2. `run.log` says "result files are read from: ..." (file path or logcat copy); `files-ls.txt` lists the app folder; `autotest-b-restart1.txt`, `progress.txt` and `autotest-live-last.txt` are not empty; phase b ends with PASS or FAIL, not TIMEOUT. 3. After each key test `key-early-1.png` and `key-settled.png` show Home, and SUMMARY.txt says "ended on Home (tab 0)" under each key test. 4. Press Home-key and open Settings by hand, then run `adb shell am start -n com.ipvio.stream.test/com.ipvio.stream.MainActivity --activity-single-top --ez autotest_home true`: the app shows Home with the focus on a card. 5. A normal build (release) gets the same command: nothing changes, and `adb logcat -s IPVIO-AUTO` stays empty.
- Status: **not device tested**. `AutoLogLogicTest` 19/19 run with kotlinc 2.0.21 and JUnit; `AutoTest.kt`, `MainActivity.kt`, `Nav.kt` compiled by CI only; `weak1-autotest.ps1` not run.

### B-335 Device measurement: drawing-step switches at the top of Home (T-320a)

- Expected: **test builds only** (debug and bench, `TestBuildLogic.allowed`; the app for users is unchanged and always uses mask 0). The existing `bb_mask` (intent extra `--ei bb_mask <n>`, property `debug.ipvio.bb`) has 14 new bits above 128: seven that remove a drawing step (Hero picture, Hero text, focus zoom, list layer, list clip, billboard info, billboard picture) and seven candidate fixes (Hero at half resolution, Hero cut at a slide change, slideshow waits 5 s after a key, no focus zoom on wide cards, no parallax, no Hero layer without a trailer hole, focus scroll without animation). Mask 0 draws everything as before. The app logs `BBMASK <n>` to logcat (tag `IPVIO-AUTO`) when a non-zero mask arrives. `tools/device-test/t320-gpu-sweep.ps1` measures every mask with the same key pattern.
- Marker: `const val NO_HERO_PIC = 256` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `const val SCROLL_CUT = 2097152` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `fun sweepMasks(): List<Int>` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `fun pausedByKeys(nowMs: Long, lastKeyMs: Long, enabled: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/HeroSlideLogic.kt`
- Marker: `BbSwitch.off(BillboardPerfLogic.NO_HERO_PIC)` in `app/src/main/java/com/ipvio/stream/HeroBaked.kt`
- Marker: `BbSwitch.off(BillboardPerfLogic.NO_CARD_ZOOM)` in `app/src/main/java/com/ipvio/stream/Look.kt`
- Test steps (Fire TV stick, **not device tested, script not run**): 1. Install the bench APK of the CI run, start it normally: Home looks and moves as before (mask 0). 2. `adb shell am start -n com.ipvio.stream.test/com.ipvio.stream.MainActivity --ei bb_mask 256`: the Hero shows no picture; `adb logcat -d -s IPVIO-AUTO:I` has `BBMASK 256`. 3. Mask 65536 or 4161536: Home is usable (picture, texts, buttons, rows, focus), slides cut, parallax gone. 4. `t320-gpu-sweep.cmd -Run <CI run>`: `SUMMARY-gpu.txt` has 16 masks with two rows each and no WARN. 5. A release build ignores the extra (no `BBMASK` line).
- Status: **not device tested**. `BillboardPerfLogicTest` and `HeroSlideLogicTest` run with kotlinc 2.0.21 and JUnit; the app code compiled by CI only; the script not run on Windows.

### B-336 Device measurement: billboard backdrop split (T-320b)

- Expected: **test builds only** (debug and bench; the app for users is unchanged and uses mask 0). The test-build mask `bb_mask` has eight more bits (4194304 and up). Five remove one part of the billboard backdrop: live preview video, trailer preview, the backdrop picture (the theme background is drawn instead), the cross-fade between titles (a cut), the reading shade. Three are candidate fixes for the live preview: it starts only after 3 s of rest, every key stops it until the rest is over, it is drawn in a SurfaceView instead of a TextureView (no shade over the video then). `all backdrop candidates` = those three plus the cut (973078528). Mask 0 behaves as before. `t320-gpu-sweep.ps1 -Preset Backdrop` measures 12 masks.
- Marker: `const val NO_LIVE_PREVIEW = 4194304` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `const val LIVE_SURFACE = 536870912` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `fun backdropSweepMasks(): List<Int>` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `fun keyEpoch(keyTick: Int, enabled: Boolean): Int` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `BbSwitch.off(BillboardPerfLogic.NO_LIVE_PREVIEW)` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `BbSwitch.off(BillboardPerfLogic.LIVE_SURFACE)` in `app/src/main/java/com/ipvio/stream/LivePreview.kt`
- Test steps (Fire TV stick, **not device tested, script not run**): 1. Bench APK, normal start: Home as before (mask 0), a focused live channel shows its still and then the muted video. 2. `adb shell am start -n com.ipvio.stream.test/com.ipvio.stream.MainActivity --ei bb_mask 4194304` and focus a live channel: still or logo only, no video; `BBMASK 4194304` in `adb logcat -d -s IPVIO-AUTO:I`. 3. Mask 536870912: the video plays (no shade over it). 4. Mask 268435456: the video stops at every key and starts again after the rest. 5. `t320-gpu-sweep.cmd -Run <CI run> -SkipAdd -Preset Backdrop`: `SUMMARY-gpu.txt` with 12 masks, no WARN. 6. A release build ignores the extra.
- Status: **not device tested**. `BillboardPerfLogicTest` and `HeroSlideLogicTest` run with kotlinc 2.0.21 and JUnit; the app code compiled by CI only; the script not run on Windows.
### B-365 Device measurement: billboard bake candidates (T-320c)

- Expected: **test builds only** (debug and bench; the app for users is unchanged and uses mask 0 and mask2 0). A second test-build mask `bb_mask2` (`--ei bb_mask2 <n>`, property `debug.ipvio.bb2`) has four candidate switches for the work done for each new billboard title: `BAKE_HALF` (1: the picture is baked at half the window width and height and drawn scaled; its own cache key), `SETTLE_LONG` (2: the billboard follows the focus after 700 ms of rest, not 300 ms), `SHADE_LIVE` (4: baked without the reading shade, the shade drawn as one gradient over the baked picture(s); the look stays the same), `BAKE_IDLE` (8: no decode or bake starts while keys keep arriving, the old picture stays, the info text follows as usual). An intent with `bb_mask` and without `bb_mask2` sets mask2 to 0, so every older command line means what it meant. `t320-gpu-sweep.cmd -Preset Bake` measures 10 runs. Mask 0 and mask2 0 behave as before.
- Marker: `object BillboardBakeMask` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `const val SETTLE_LONG_MS = 700L` in `app/src/main/java/com/ipvio/stream/BillboardSettleLogic.kt`
- Marker: `fun sweepPairs(): List<Pair<Int, Int>>` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `BbSwitch.on2(BillboardBakeMask.SETTLE_LONG)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `BbSwitch.on2(BillboardBakeMask.BAKE_HALF)` in `app/src/main/java/com/ipvio/stream/BillboardBackdropBaked.kt`
- Marker: `if (shadeLive) shades.drawRead(this, 1f)` in `app/src/main/java/com/ipvio/stream/BillboardBackdropBaked.kt`
- Marker: `if (bakeIdle) awaitKeyRest()` in `app/src/main/java/com/ipvio/stream/BillboardBackdropBaked.kt`
- Test steps (Fire TV stick, **not device tested, script not run**): 1. Bench APK, normal start: Home looks as before (mask 0). 2. `adb shell am start -n com.ipvio.stream.test/com.ipvio.stream.MainActivity --ei bb_mask 0 --ei bb_mask2 4`, focus a movie row: the billboard looks like mask 0 (the text on the left is as readable, also during the change between two titles and while the billboard fades in); `BBMASK2 4` in `adb logcat -d -s IPVIO-AUTO:I`. 3. `--ei bb_mask2 1`: the picture is a little softer, nothing else differs. 4. `--ei bb_mask2 2`: moving through a row, the billboard follows after a longer rest. 5. `--ei bb_mask2 8`: while a key is held or pressed repeatedly the picture stays, the title text changes; the picture follows when the keys rest. 6. `--ei bb_mask 64` alone after step 5: the second mask is back to 0. 7. `t320-gpu-sweep.cmd -Run <CI run> -SkipAdd -Preset Bake`: `SUMMARY-gpu.txt` with 10 runs, no WARN. 8. A release build ignores both extras.
- Status: **not device tested**. `BillboardPerfLogicTest`, `BillboardBakeLogicTest`, `BillboardSettleLogicTest` and `HeroSlideLogicTest` run with kotlinc 2.0.21 and JUnit; the app code compiled by CI only; the script not run on Windows.
### B-375 Measurement: Sports Hub timing lines in test builds (T-322 step 0)

- Expected: **test builds only** (debug and bench; the app for users logs nothing and behaves as before). Opening the Sports Hub writes short timing lines to logcat (tag `SportPerf`) and to Settings > Diagnostics: `feed` (leagues, leagues with stored games, sports channels ready), `first-league`, `all-leagues` (slowest league and its fetch time), `build#n` for each Overview build (total ms, games, games whose channels were checked and the time spent on that, sports channels ready at its start; at most 30 per opening), `shown` (first Overview model on screen), `sport-filter` (time, live and sports channel counts; "+?" when it ran before the hub opened) and `guide-slots`. Times are milliseconds after the feed start. The lines hold numbers and league paths only, no channel names. The hub shows the same games and channels as before. The test-build intent extra `--ez autotest_sport true` opens the Sports Hub like the menu entry (used by `tools/device-test/t322-sport-perf.cmd`, which builds, installs, opens the hub cold and twice warm and writes `SUMMARY-sport.txt`); a release build ignores it.
- Marker: `object SportPerfLogic` in `app/src/main/java/com/ipvio/stream/SportPerfLogic.kt`
- Marker: `SportPerf.feedStart(m.size, ls.size, cached.size, SportWatch.readySportChannels(live) != null)` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `if (m != null) LaunchedEffect(Unit) { SportPerf.shown(m.games.size) }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `SportPerf.filter(SportPerf.now() - ts, live.size, r.size)` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `const val EXTRA_SPORT = "autotest_sport"` in `app/src/main/java/com/ipvio/stream/AutoLogLogic.kt`
- Marker: `AppNav.focusTab = MenuLogic.SPORT` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV stick, **not device tested**): 1. Install the debug APK of this branch with the large playlist. 2. Close the app completely (`adb shell am force-stop com.ipvio.stream.test`), start it, wait for Home, open the Sports Hub on the Overview tab and wait until the games show. 3. Leave the hub and open it again. 4. Settings > Diagnostics: the `SportPerf` lines of both openings are there (or `adb logcat -d -s SportPerf:D`). 5. The hub shows the same games, play icons and featured game as before. 6. A release build writes no `SportPerf` line and ignores `autotest_sport`. 7. Or all at once: `tools\device-test\t322-sport-perf.cmd` (Sports Hub start tab "Overview"): `SUMMARY-sport.txt` with the rows cold, warm1, warm2 and a value in the "shown" column.
- Status: **not device tested**. JVM tests `SportPerfLogicTest` (5) and `AutoLogLogicTest` (20) run with kotlinc 2.0.21 and JUnit; the app code compiled by CI only; the script parsed with PowerShell 7.4 (0 errors) and dry-run with stand-in adb and gh, not run on Windows.

### B-376 Sports Hub: channel name match by word index, TV guide scan reused (T-322 steps A and B)

- Expected: the Sports Hub finds **the same channels in the same order** for every game as before (play icons, "Watch live", Match Center "Channels (n)", featured game), but the first pass after the app start no longer checks every sports channel for every game: a word index of the sports channel names is built once in the background after the sports channels are filtered (test builds log `chan-index`), and a game checks only the channels that hold a word of both teams, with the unchanged rule. On the UI thread the index is never built; until it exists, the old full check runs there as before. The scan of the TV guide for sports shows is stored per channel list and guide load for 30 minutes and reused when the hub opens again (before: a new scan of 8 to 12 s at every opening); an unchanged list of sports shows no longer drops the stored channel hits. A new guide load, a new channel list or 30 minutes start a new scan, as before while the hub stayed open.
- Marker: `constructor(names: List<String>) : this(Array(names.size) { SportMatchLogic.norm(names[it]) })` in `app/src/main/java/com/ipvio/stream/SportChannelIndexLogic.kt`
- Marker: `ix != null -> ix.matching(matchKeysOf(g.home).all, matchKeysOf(g.away).all).map { live[it] }` in `app/src/main/java/com/ipvio/stream/SportData.kt`
- Marker: `runCatching { SportData.prepareIndex(r) }` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `object GuideScanLogic` in `app/src/main/java/com/ipvio/stream/SportWatchLogic.kt`
- Marker: `val all = withContext(Dispatchers.Default) { SportWatch.guideScan(live, now) }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (Fire TV stick with the large playlist, **not device tested**): 1. Before updating, note for three running or upcoming games the play icon and the channels on "Watch live" and the Match Center ("Channels (n)"). 2. Install the new build; cold start; open the Sports Hub: the Overview with all games appears much sooner than before (`t322-sport-perf.cmd`: `full` column of the cold row far below 25 s; `chan-index` line in the test-build log). 3. The same three games show the same channels in the same order. 4. Leave the hub and open it again: no `guide-slots` line in that opening (scan reused), play icons stay. 5. Settings: reload the TV guide; open the hub: a new `guide-slots` line. 6. A game with a hand-assigned channel still shows that channel first. 7. Watch live on a game with an event channel ("DAZN 3: Arsenal – Spurs" style) starts it as before.
- Status: **not device tested**. JVM tests `SportChannelIndexLogicTest` (6: equal to the full scan for every team pair and on a generated list of 3,000 names with more than 50 hits, list order, folding) and `SportWatchLogicTest` (10, 3 new) run with kotlinc 2.0.21 and JUnit 4.13.2; the app code compiled by CI only.

### B-377 Sports Hub: guide show matching without string garbage, stale Overview builds stop (T-322 steps E and C)

- Expected: the same channels for every game as before, also from the TV guide (shows within ±3 hours, running shows, multi-day events, one strong team name at the same start time). The whole-word test of team names no longer builds new strings, and each show's "title and description" is folded once in the background when the guide is scanned, not again for every game. An Overview build of a hub that was left, or that a newer build replaced, stops between two games instead of running to the end (test builds log `build-stopped`). The Overview, its sections and focus are unchanged.
- Marker: `if ((i == 0 || text[i - 1] == ' ') && (end == text.length || text[end] == ' ')) return true` in `app/src/main/java/com/ipvio/stream/SportMatchLogic.kt`
- Marker: `fun folded(): String = folded ?: SportMatchLogic.norm(prog.title + " " + prog.desc).also { folded = it }` in `app/src/main/java/com/ipvio/stream/SportLogic.kt`
- Marker: `r.forEach { it.folded() }` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `buildOverview(feed.games, hub, sport, favOnly, quick, if (quick) null else pin.get()) { job.ensureActive() }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (Fire TV stick with the large playlist, **not device tested**): 1. `tools\device-test\t322-sport-perf.cmd -Push` (with `-Run <id>` of an installed build to keep the playlist): cold `full` about 3 s as with A/B; warm 1 `maxChMs` far below the 13 to 18 s of the 18:06 run; `guide-slots` shows `fold=` (time to fold the show texts). 2. Leave the hub while games still load and open it again: `build-stopped` lines may appear, the Overview shows all games. 3. Three games with a channel only from the TV guide (no channel name with the teams): same channels and order on "Watch live" and the Match Center as before. 4. A Formula 1, golf and UFC event: still found by the race, golf and fight patterns.
- Marker (T-322 step F): `guideIndex = GuideWordIndex(r.map { it.prog }, r.map { it.folded() })` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker (T-322 step F): `if (gate != null && !gate(s.prog)) continue` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Step F (same entry, same expected channels): for team games only the guide shows whose text holds a word of a team key are checked with the unchanged rule (word index built with the guide scan, test builds log `index=` in `guide-slots`); race, golf and fight games keep every show of the window. A show from another scan (the moment between two scans) is always checked in full. Device check: warm 1 of `t322-sport-perf.cmd` far below the 11.5 s of the 19:00 run; JVM test `SportChannelIndexLogicTest` (3 new: gate equal to the full check over 4,000 generated shows, with and without the same-start rule).
- Status: **not device tested**. JVM tests `SportMatchLogicTest` (2 new: `has` equal to the old string test on fixed cases and on 20,000 generated texts with more than 1,000 hits), `SportSlotsTest` (1 new: folded text equals the old folding and survives a live change) run with kotlinc 2.0.21 and JUnit 4.13.2; the app code compiled by CI only.

### B-378 Sports Hub: Back goes to the tab row first, then into the sidebar (T-323)

- Expected: with the focus in the hub content (a game, a card, the sport bar, a button) Back moves the focus to the chosen tab at the top (for example "Overview"); a second Back moves it into the sidebar, as before. On the "All Sports channels" page Back first returns to the "Channels" tab with its normal view. With a page (Match Center, league, team, player, Watch live) or the quick settings open, Back closes that as before. Same idea as Movies and Series.
- Marker: `fun back(hubFocused: Boolean, inTabRow: Boolean, pageOpen: Boolean, quickOpen: Boolean, allChannels: Boolean): Back` in `app/src/main/java/com/ipvio/stream/SportHubLogic.kt`
- Marker: `BackHandler(enabled = backStep != SportHubLogic.Back.PASS)` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (Fire TV, **not device tested**): 1. Sports Hub, Overview, move down to a game near the end: Back: the "Overview" tab is focused, the hub stays open. 2. Back again: the focus is in the sidebar. 3. "Live" tab, focus on the sport bar: Back: "Live" tab. 4. "Channels" > "All Sports channels", focus on a channel: Back: the normal channel view, focus on "Channels". 5. Open a game's Match Center, Back: the page closes, the focus returns to the game (as before). 6. Quick settings open: Back closes them. 7. Movies and Series: Back behaves as before.
- Status: **not device tested**. JVM test `SportHubLogicTest` (4 new) run with kotlinc 2.0.21 and JUnit 4.13.2.
### B-363 Settings > Discover: switches per profile, reset and clear (T-275d)

- Expected: Settings shows a tile "Discover" ("Suggestions by mood and time") in the group "Account", after "Parental controls". The page lists "Use Discover" first, then "Show the menu entry when Discover is off", "Mood choice (MoodPicker)", "Personal suggestions", "Learn from my reactions", "Show explanations", "Update automatically", "Use history and progress", then the section "Data in this profile" with "Reset recommendation profile" and "Clear recommendation history" (red outline; the first OK asks, the second OK within 4 s does it, then a short message). Every switch is stored per profile in `ipvio_discover` and is the same after leaving and opening the page again or restarting the app. Defaults: menu entry hidden when off, "Update automatically" off, all others on. "Use Discover" shows on when nothing is stored and a TMDB key works (decision D3, reading to be confirmed). Switching it off stops a running pool build (`DiscoverPool.off()`) and keeps all data. Reset removes likes, dislikes and mood counts; clear removes the result history; both keep every switch and work with Discover off. Without a working key the line "Discover needs a TMDB key (Settings > API keys)." shows under the main switch. The settings search finds "Discover". Since T-275h the switches and the profile are part of the backup and the Google Drive backup (B-362).
- Marker: `const val PAGE = 22` in `app/src/main/java/com/ipvio/stream/DiscoverSettingsLogic.kt`
- Marker: `if (L.stopsPool(on, v)) DiscoverPool.off()` in `app/src/main/java/com/ipvio/stream/DiscoverSettingsPage.kt`
- Marker: `SettingsNav.DISCOVER -> DiscoverSettingsPage(ctx)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Marker: `"Konto" to listOf(10, 11, 12, 22),` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (Fire TV, **not device tested**): 1. Settings: the group "Account" has four tiles, the last is "Discover"; the overview still fits one screen and Left/Right/Up/Down move as before. 2. Open "Discover": eight switch rows and two red pills; focus is white as on the other pages; Down at the last control goes to the Back arrow. 3. Toggle each switch, leave the page, open it again: the values stayed. Restart the app: still the same. 4. Switch profile: the other profile has its own values. 5. "Reset recommendation profile": first OK shows "Really? OK to confirm", second OK shows "Recommendation profile reset."; the same for "Clear recommendation history". 6. Settings > API keys: remove the TMDB key (or use a build without one): the hint line under "Use Discover" appears. 7. English and one other language (e.g. Ukrainian): no German text on the page. 8. Settings search "Discover": the hit opens the page.
- Status: **not device tested**. JVM tests in `DiscoverSettingsLogicTest`, `SettingsGroupsTest`.

### B-364 Menu entry "Discover" and the Discover screen shell (T-275e)

- Expected: the menu has a new area "Discover" (sparkle icon). It shows when Discover is on for the active profile ("Use Discover" on, or nothing stored and a TMDB key works, decision D3 reading to be confirmed). When Discover is off, the entry is hidden; with "Show the menu entry when Discover is off" switched on it is shown dimmed (grey icon and text) with "Off" next to the label when the bar is open. The menu order of existing installs is kept: Discover is added in front of "Settings"; the entries hidden under Settings > Menu stay hidden, and Discover can be hidden there as well. Opening Discover shows the header "Discover" with "Suggestions by mood and time" and a "Settings" pill that opens Settings > Discover. Without a working TMDB key: "No TMDB key", a short explanation and "Add a TMDB key", which opens Settings > API keys. Discover off (key works): "Discover is off" with "Turn on"; OK switches Discover on and the screen shows the ready state (since T-275f the picker, B-360), and the menu entry turns normal. Back goes to Home as on the other areas. Nothing is computed when the app starts; without a key or with Discover off nothing is computed when the screen opens either (no TMDB request, no candidate pool). Since T-275f the ready state starts the candidate pool when it opens (B-360).
- Marker: `const val DISCOVER = 13` in `app/src/main/java/com/ipvio/stream/MenuLogic.kt`
- Marker: `fun entry(on: Boolean, menuOff: Boolean): Entry` in `app/src/main/java/com/ipvio/stream/DiscoverMenuLogic.kt`
- Marker: `val visible = DiscoverMenuLogic.gate(` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `tab == MenuLogic.DISCOVER -> Box(Modifier.fillMaxSize().screenEnter(tab)) { DiscoverScreen(` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `L.Screen.NO_KEY -> EmptyState(` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Test steps (Fire TV, **not device tested**): 1. Update over an install with a TMDB key and a changed menu order (Settings > Menu): the order is the same, "Discover" sits in front of "Settings", hidden entries stay hidden. 2. Open "Discover" from the menu: header and, with Discover on, the picker with the focus on the chosen mood (B-360; with no stored choice the first-run intro shows first, B-361); Up reaches the "Settings" pill; Left goes back to the menu; Back goes to Home. 3. "Settings" pill: Settings > Discover opens. 4. Switch "Use Discover" off: leave Settings: the menu has no "Discover". 5. Switch "Show the menu entry when Discover is off" on: the entry is back, dimmed, with "Off" when the bar opens; focus on it is white as on the other entries. 6. Open the dimmed entry: "Discover is off", "Turn on" focused; OK: the picker shows and the entry is normal again. 7. Remove the TMDB key (Settings > API keys) with "Use Discover" on, switch to another area: the entry is still there; open it: "No TMDB key"; "Add a TMDB key" opens Settings > API keys. 8. Settings > Menu: "Discover" is listed and can be hidden and moved. 9. Bar on top and bar on the right (Settings > View): the entry, the dimmed look and the screen work the same. 10. English and Arabic: no German text on the screen; the dimmed label with "Off" is not cut. 11. Second profile: its own Discover switch decides its own menu.
- Status: **not device tested**. JVM tests `DiscoverMenuLogicTest` (9), `CoreLogicTest` and `Round17Test` menu tests, `HomeKeepLogicTest`.

### B-350 Sports Hub: one sport bar with "Favorites only" under the tabs, tab order with a reserved Archive index, quick settings button (T-262a)

- Expected: on Live and Schedule, a row under the tabs shows "All" and every sport that has games, each with its number, and "Favorites only" at the right. The numbers follow "Favorites only". The choice is kept while the app runs (also when you leave the hub and come back) and is never stored. Live and Schedule no longer have their own sport dropdown or star. Down from a tab lands on the chosen sport chip, not on the nearest one. The tab bar ends with an icon button that opens the quick settings panel (B-359) (the score overlay dialog is reachable there, as before). The stored tab numbers keep their meaning: `start` and `hidden` in `ipvio_sportset` (0 Overview, 1 Live, 2 Schedule, 3 Leagues, 4 Teams, 5 Favorites, 6 Channels); the new Archive tab has the number 7, sits after Schedule on screen and is not shown until it has content. The Overview has the bar since T-262b (B-351); Leagues, Teams (B-354), Favorites and Channels (B-355) have it too; only the reserved Archive (7) has none yet.
- Marker: `internal fun HubSportBar(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `HubSportBar(sport, counts, favOnly, sportReq` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `val ORDER: List<Int> = listOf(0, 1, 2, 7, 3, 4, 5, 6)` in `app/src/main/java/com/ipvio/stream/SportHubLogic.kt`
- Marker: `val BAR_TABS: Set<Int> = setOf(0, 1, 2, 3, 4, 5, 6, 7)` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Open the Sports Hub, tab Live: under the tabs are the sport chips with numbers and "Favorites only". 2. Down from the tab Live: focus is on "All" (or the chosen sport), not on the nearest chip. 3. Choose a sport: the list shows only that sport, the competition list follows. 4. "Favorites only" on: only games of your teams, leagues, sports or players; the numbers on the chips change. 5. Go to Schedule: the same sport and "Favorites only" are still chosen; the date stepper is below the bar. 6. Leave the hub, come back: both are still chosen. Restart the app: both are reset. 7. Up from the chips lands on the chosen tab. 8. The icon button at the end of the tab bar opens the quick settings panel (B-359); the score overlay is still reachable there. 9. Settings > Sports Hub > hide "Leagues", restart: it stays hidden, the start tab is the one chosen before the update (B-249, B-133).
- Status: not device tested. JVM tests `SportHubLogicTest` and `SportFilterLogicTest` 23/23 run with kotlinc 2.0.21. The Compose code is not compiled here (no Android classes): the focus path is **unverified**.

### B-351 Sports Hub Overview: featured game with "Today for you", compact live and result cards, your leagues, coming up, news (T-262b)

_Layout superseded by B-369 (T-321d: hero, cards, tiles, rows, headings); the contents, order, limits and filters hold._

- Expected: the Overview starts with the sport bar (B-350), then a row with the featured game (about two thirds, smaller crests, "Watch live" and "Match Center") and the panel "Today for you" (up to three games of your teams, leagues and sports: live first, then the next kick-offs, then results; OK on a row plays the live channel or opens the Match Center). Below, in this order: "Live now" (compact cards, 4 per row, up to 8, only games with a channel of yours), "Your leagues" (your favourite leagues with "N live · N today"; without favourite leagues the popular leagues under the title "Popular leagues"), "Coming up" (3 rows: time, competition, match, play mark when a channel shows it), "Today's results" (compact cards, 4 per row, up to 8), then the news row. The "Sports" row is gone (the sport bar replaces it). The sport bar and "Favorites only" filter every section; the chosen sport and "Favorites only" are the same as on Live and Schedule (session only). The data is still computed off the main thread; choosing a sport keeps the old page until the new one is ready. B-017 still holds (the page follows the feed as each league answers).
- Marker: `private fun CompactMatchCard(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `private fun YourGamesPanel(` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `quick: Boolean = false, keepTop: String? = null, alive: () -> Unit = {}` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `fun <T> yourGames(` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Open the Sports Hub, tab Overview: the sport bar is under the tabs; Down from the tab lands on the chosen chip. 2. The featured game is on the left, "Today for you" on the right; with no favourite game today it says "No games from your favorites today.". 3. OK on a row of "Today for you": a live game with your channel plays, every other game opens the Match Center. 4. "Live now" shows 4 cards per row; Down from the last card of a row goes to the row below, then to "Your leagues". 5. With favourite leagues: "Your leagues" shows them with "N live · N today"; without: "Popular leagues". OK opens the League Center. 6. "Coming up" shows 3 rows; OK opens the Match Center. 7. "Today's results": compact cards, OK opens the Match Center. 8. There is no "Sports" row; the news row is still at the end. 9. Choose Football in the bar: every section shows football only and the page does not flash empty; "Favorites only": only your games. 10. Go to Live: the same choice is active. 11. Back from the Match Center or from a started game returns to the Overview (B-249).
- Status: not device tested. JVM test `SportFilterLogicTest` (helpers `yourGames`, `leagueCounts`, `yourLeagues`, `rows`) run with kotlinc 2.0.21. The Compose code is not compiled here (no Android classes): focus path and layout widths are **unverified**.

### B-352 Sports Hub Live: one flat list with the competition in each row (T-262c)

- Expected (layout superseded by B-367: heading, dropdown on the right, row look; the rest holds): the Live tab shows the sport bar (B-350), then the dropdown "All competitions" with the text "Live now · N" (N = games in the current choice), then one flat list of running games. Each row: competition (logo and name), home team and crest, score, crest and away team, status badge (LIVE and minute) and on the right a play mark when one of your channels shows the game, otherwise the text "No channel", plus a star for your own games. Order as before: your games first, then by popularity of the competition, competition name, start time (no group headers any more). OK on a row plays the live channel, or opens the Match Center when there is none. The competition dropdown filters the list; the sport bar and "Favorites only" filter it too. With no live game the empty page and "Next up" stay as before. The list follows the feed as each league answers (B-017).
- Marker: `internal fun LiveRow(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `SportFilterLogic.liveOrder(` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `fun <T> liveOrder(` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Open Sports Hub > Live while games run: flat rows, no group headers, league name and logo in each row. 2. The order puts your teams' games first. 3. "Live now · N" matches the number of rows. 4. Pick a competition in the dropdown: only its rows remain, the number follows. 5. Choose a sport in the bar and "Favorites only": the list and the number follow. 6. OK on a row with a play mark starts the channel, OK on a row with "No channel" opens the Match Center. 7. Back returns to the same row (B-249). 8. Down from the dropdown reaches the first row; the dropdown stays reachable with Up. 9. With nothing live: the empty page and "Next up" show as before.
- Status: not device tested. JVM tests `SportFilterLogicTest` (`liveOrder`, `competitions`) run with kotlinc 2.0.21. The Compose code is not compiled here: focus path and column widths are **unverified**.

### B-353 Sports Hub Schedule: day chips, full-date heading and a flat list by kick-off time (T-262d)

_Layout and OK action superseded by B-368 (T-321c)._

- Expected: the Schedule tab shows the sport bar (B-350), then a row of day chips: Yesterday, Today, Tomorrow and the next four days by weekday and date, then a calendar button. A chosen day further away gets its own chip. The calendar button lists the whole range (7 days back to 14 days ahead). Below, a heading with the full date and the number of games, then one flat list ordered by kick-off time (then popularity of the competition). Each row: kick-off time (or LIVE, final), competition (logo and name), home team and crest, score (or a dash before the start), crest and away team, the number of your channels that show the game (play mark and number) or "No channel", a star for your own games. OK on a row plays the live channel or opens the Match Center (as before). The chosen day is remembered for the session (reopening the Schedule shows the same day). The sport bar and "Favorites only" filter the list. The games appear as each league answers (B-017). There is no bell marker and no "Remind me" (not approved).
- Marker: `internal fun ScheduleRow(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `SportFilterLogic.scheduleChips(` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `fun <T> scheduleOrder(` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Open Sports Hub > Schedule: the chip "Today" is chosen; the heading shows today's full date. 2. Pick Tomorrow, then a weekday chip: the heading and the list change; leave the tab and come back: the same day is shown. 3. Open the calendar button, pick a day 10 days ahead: it gets its own chip and is marked. 4. Pick a day 7 days back: it works, no day further back is offered. 5. The rows are ordered by kick-off time; each row has competition and logo, crests, time, channel count. 6. OK on a row with a channel plays it, OK on a row without opens the Match Center. 7. Choose a sport in the bar and "Favorites only": list and count follow. 8. Open the Schedule with several leagues on: the first games appear before the slowest league has answered (B-017). 9. Back from a game returns to the same row (B-249). 10. Focus: Down from the sport bar reaches the day chips, Down again the first row.
- Status: not device tested. JVM tests `SportFilterLogicTest` (`scheduleChips`, `dayChipKind`, `scheduleOrder`) 42/42 run later in T-262e with kotlinc 2.0.21. The Compose code is not compiled here: chip scrolling on a phone and the focus path are **unverified**.

### B-354 Sports Hub Leagues and Teams: league grid with standings, team crest grid with search (T-262e)

_Layout superseded by B-371 (T-321f: tiles, wrapping chips, table, search row); the contents, order, filters and the OK actions hold._

- Expected: **Leagues** shows the sport bar (B-350), then on the left a grid of the top leagues of the chosen sport (4 per row, logo, name, star on favourite leagues) and below it the other competitions as chips ("Other competitions"); on the right the standings of the chosen league with a league dropdown. The first top league is chosen at the start; when the sport bar changes to a sport that does not have the chosen league, the first league of that sport is used. OK on a tile or chip opens the League Center (as before), OK on a table row opens the Team Center (team leagues only). "Favorites only" shows favourite leagues only. **Teams** shows the sport bar, a search field and a league dropdown (leagues of the chosen sport), then "My teams" of all leagues (hidden while a search text is typed) and a crest grid of the chosen league, 6 per row, star on favourite teams, favourites first, then by name. The search matches name or abbreviation, ignoring case. "Favorites only" shows favourite teams only. OK on a crest opens the Team Center. On both tabs the numbers in the sport bar are the number of leagues per sport.
- Marker: `internal fun HubLeagues(hub: HubCtx, sport: String?` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Marker: `internal fun HubTeams(hub: HubCtx, sport: String?` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Marker: `fun <T> splitLeagues(` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun <T> teamsView(` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Open Sports Hub > Leagues: the top leagues are shown 4 per row with logos, the standings of the first league on the right. 2. Choose Football in the sport bar: only football leagues; the standings follow the first one. 3. Pick another league in the dropdown: the table changes. 4. OK on a league tile opens the League Center; Back returns to the same tile (B-249). 5. OK on a table row opens the Team Center. 6. A sport with few leagues (for example Tennis): the first eight leagues are tiles, the rest chips. 7. "Favorites only": only favourite leagues. 8. Open Teams: search field, league dropdown, crest grid 6 per row, favourite teams first with a star. 9. Press OK in the search field, type part of a name (also with the phone keyboard): the grid is filtered; "My teams" is hidden while typing. 10. Pick another league in the dropdown and a sport in the bar: the dropdown only lists leagues of that sport. 11. OK on a crest opens the Team Center, Back returns to the same crest. 12. Focus: Down from the sport bar reaches the search field or the first tile; Left and Right between grid and table.
- Status: not device tested. JVM tests `SportFilterLogicTest` (`splitLeagues`, `chosenLeague`, `teamsView`, `usesBar`) 42/42 run with kotlinc 2.0.21 (the compiler jar in the Gradle lib folder). The Compose code is not compiled here: widths of the grid and the table on a phone, and the focus paths, are **unverified**.

### B-355 Sports Hub Favorites and Channels: large team cards, sub-tabs kept, channels now and upcoming broadcasts (T-262f)

_Layout superseded by B-372 (T-321g: card sizes, headings, rows, tiles); the contents, sub-tabs, filters, reminders and the OK actions hold._

- Expected: **Favorites** shows the sport bar (B-350), then "My favorites" with the sub-tabs Teams, Competitions, Players and Sports (unchanged, still reachable). The Teams sub-tab shows large team cards (about three on a TV screen, Right scrolls on) and an "Add" card that opens Teams: crest and name, position and league (from the Team Center data, the league name until it has loaded), the last five results as small squares (W green, D grey, L red, oldest left), and either LIVE with minute and score ("0 : 1 at Bayern") or the next game ("Today 21:00 · Barcelona"). OK on a card opens the Team Center. Below: "Next games of your teams and leagues" (day and time, match, competition, number of channels in green), then, as before, "Live now" and "Latest results" when there are any. The sport bar filters cards, games and results; a favourite team of an unknown sport (saved before leagues were stored) stays visible. "Favorites only" changes nothing here (everything on this tab is a favourite). **Channels** shows the sport bar, then "Sports channels now" (tiles, 4 per row, up to 8: channel, show, start and end, progress line; OK plays the channel) with the action "All sports channels", then "Upcoming broadcasts" (rows: time, sport, show, channel; OK plays the channel). The sport bar filters both by the sport of the show (shows of sports without a chip appear under "All" only); "Favorites only" keeps the shows whose title or description names one of your teams. "All sports channels" opens the earlier channel page unchanged (sports list, calendar, My teams settings, league choice, game cards with channel matching and "Correct channel" by long OK, sports channel tiles); its "Back" button returns to the new view, and opening the Channels tab again shows the new view.
- Marker: `internal fun HubFavorites(` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Marker: `private fun FavTeamCard(` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Marker: `internal fun HubChannels(` in `app/src/main/java/com/ipvio/stream/SportChannels.kt`
- Marker: `fun <T> form(games: List<T>` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun mentionsAny(text: String, names: List<String>): Boolean {` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `} else HubChannels(hub, sport, favOnly, sportReq` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Open Sports Hub > Favorites with at least two favourite teams: the cards show crest, name, position and league; the form squares and the live or next game appear after a moment. 2. Right scrolls through the cards, the "Add" card opens Teams. 3. OK on a card opens the Team Center; Back returns to the same card (B-249). 4. The sub-tabs Competitions, Players and Sports still list their tiles. 5. Choose Football in the sport bar: only football teams, games and results; choose a sport without teams: the text "No teams for this sport". 6. Open Channels: tiles of the shows that run now, progress lines move on; OK plays the channel, Back returns here. 7. Football in the bar: only football shows; "Favorites only": only shows that name one of your teams. 8. "All sports channels": the earlier page with its sports list; long OK on a game card still offers "Correct channel"; "Back" returns. 9. With a very large playlist the tab opens without a freeze (B-252). 10. Games still find their channel in Live and Schedule (B-040).
- Status: not device tested. JVM tests `SportFilterLogicTest` (`form`, `outcome`, `sameTeam`, `matchesSport`, `sportKeyOfCat`, `mentionsAny`, `progress`) 62/62 and `DictT262fTest` 6/6 run with kotlinc 2.0.21. The Compose code is not compiled here: card width, the one-request-per-team load on a Fire TV Stick and the focus paths are **unverified**.

### B-356 Sports Hub: "Remind me" and the bell marker for single games and broadcasts (T-262f, decision D5)

- Expected: on the Schedule, on a game that has not started, the Menu key (or a long OK; a long press on touch) sets a reminder and shows the toast "Reminder set"; the same key again removes it ("Reminder removed"). A game with a reminder shows a bell in its row (Schedule, and on Live while the game runs). About ten minutes before the start an alert "Reminder" with "Home – Away · time" appears at the bottom (the same popup as the goal alerts; OK jumps to a channel when the game is known and a channel matches). It also appears when the team alerts are switched off, because it was asked for. A reminder that could not be shown (the app was closed, more than 30 minutes after the start) is dropped without a message. On Channels, the rows of the upcoming broadcasts have a bell (grey = none, accent = set) and the same Menu key or long OK sets a reminder for that show and channel. The Schedule shows the hint "OK: open game · Menu: remind me" on TV. Running and finished games get no "Remind me". At most 40 reminders are kept. Stored as the new key `reminders` in the existing file `ipvio_sportalerts` (one line per reminder); no existing key changed. The Menu key on a Schedule row no longer does nothing, but OK, favourites and the other rows are unchanged.
- Marker: `fun toggleReminder(c: Context, key: String, start: Long, label: String): Boolean {` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `val dueR = SportReminderLogic.dueIf(remindersOn, reminders.values, nowR)` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `fun due(list: Collection<Reminder>, now: Long): List<Reminder>` in `app/src/main/java/com/ipvio/stream/SportReminderLogic.kt`
- Marker: `internal fun toggleGameReminder(ctx: android.content.Context, g: SportData.Game) {` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `onMenu: (() -> Unit)? = null,` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Test steps (**not device tested**, Fire TV and one phone): 1. Schedule, tomorrow: put the focus on a game and press Menu (or hold OK): toast "Reminder set", a bell appears in the row. 2. Press Menu again: the bell is gone, toast "Reminder removed". 3. Set a reminder for a game that starts within ten minutes: within a minute the alert "Reminder" appears; OK jumps to a channel when one matches. 4. Set a reminder, close the app completely, start it again: the bell is still there (stored). 5. Switch "Alerts for games of your teams" off: the reminder alert still appears. 6. Channels > upcoming broadcasts: Menu on a row sets the bell; the alert shows the show and the channel. 7. On the phone: a long press on a Schedule row does the same. 8. A running or finished game: Menu does nothing. 9. Settings > Backup: a restore keeps the reminders.
- Status: not device tested. JVM test `SportReminderLogicTest` 14/14 (kotlinc 2.0.21). The alert loop and the key handling are Compose / Android code, not compiled here.

### B-357 Sports Hub: "Hide results" shows "– : –" instead of the scores of finished games (T-262f, decision D5)

- Expected: Settings > Sports Hub > "Sports Hub areas" has the switch "Hide results" (off by default). While it is on, finished games show "– : –" instead of the score on the Overview (results cards show "–" per team), the Schedule, the lists of the League Center and Favorites, and the Team Center (results, last games), and a finished game no longer shows a dimmed loser or a bold winner. The form squares on the Favorites cards are left out. Running games and upcoming games are not changed. The Match Center and the earlier channel page ("All sports channels") still show the score. Stored as the new key `hideResults` in the existing file `ipvio_sportset`; no existing key changed.
- Marker: `fun hidesScore(hideResults: Boolean, state: Int): Boolean` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun setHideResults(c: Context, v: Boolean)` in `app/src/main/java/com/ipvio/stream/SportHubPrefs.kt`
- Marker: `SportFilterLogic.HIDDEN_SCORE   // T-262f (D5): "Hide results"` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Test steps (**not device tested**): 1. Switch "Hide results" on. 2. Overview "Today's results": cards show "–" per team and no dimmed team. 3. Schedule, yesterday: finished games show "– : –". 4. Team Center > Results: "– : –". 5. Favorites: the cards have no coloured squares. 6. A running game still shows its score. 7. Switch it off: all scores are back.
- Status: not device tested. JVM test `SportFilterLogicTest` (`hidesScore`) 79/79 together with `SportReminderLogicTest` (kotlinc 2.0.21).

### B-358 Sports Hub: Archive tab with finished games from the catch-up archive of your channels (T-262g, decision D5)

_Layout superseded by B-370 (T-321e: day chips, switch, card rows, hint line); the contents, order, filters and the OK action hold._

- Expected: the Sports Hub has a tab "Archive" after Schedule (stored tab index 7; the other stored indices keep their meaning, hidden tabs and the start tab of older installs are unchanged, the new tab is simply shown). Under the sport bar are day chips (Today, Yesterday, then by weekday and date) back to the longest archive of your channels, at most 7 days, and the switch "Hide results". The list shows finished games of the chosen day that can be found in the TV guide of one of your sports channels that has catch-up: kick-off time, competition, teams, score, the channel and the outline badge "Archive". OK plays the show from its start in the player (the same hand-over as the Live TV Archive page; the player itself is unchanged). A game shows once, with the channel whose show starts nearest to the kick-off. The sport bar counts only games that have an archive show; "Favorites only" keeps your games. With "Hide results" the score reads "– : –". Providers: Xtream (`tv_archive`) and M3U with catch-up attributes work; **Stalker has no catch-up data in the app, so nothing is listed for it**. Without any channel with an archive the page says "No channel with archive"; with channels but no match it says "No games in the archive". The tab reads at most 120 channel guides per day (four at a time, matches appear as they arrive). The chosen day is kept for the session only. Nothing new is stored; the "Hide results" switch is the existing key `hideResults`.
- Marker: `const val ARCHIVE_READY = true` in `app/src/main/java/com/ipvio/stream/SportHubLogic.kt`
- Marker: `internal fun HubArchive(` in `app/src/main/java/com/ipvio/stream/SportArchive.kt`
- Marker: `AppNav.archiveShow = h.channel.id to h.show` in `app/src/main/java/com/ipvio/stream/SportArchive.kt`
- Marker: `fun bestShow(` in `app/src/main/java/com/ipvio/stream/SportArchiveLogic.kt`
- Marker: `7 -> HubArchive(` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `"Favoriten", "Sender", "Archiv")` in `app/src/main/java/com/ipvio/stream/SportSettings.kt`
- Test steps (**not device tested**, needs a playlist with catch-up, for example Xtream with `tv_archive` and an XMLTV or Xtream guide with past shows): 1. Open the Sports Hub: the tab "Archive" is after "Schedule". 2. Open it: "Searching the archive …", then finished games of today appear. 3. Choose Yesterday: the list changes; the chips go back as far as the archive reaches (at most 7 days). 4. OK on a row: the player starts the show from its beginning (a pre-match show may start before the kick-off); Back returns to the Archive tab. 5. Switch "Hide results" on: scores read "– : –", no bold winner; off: scores are back (B-357). 6. Choose a sport in the bar: only that sport, the numbers follow; "Favorites only": only your games. 7. Settings > Sports Hub > "Sports Hub areas": "Archive" is in the list; hide it, restart: it stays hidden; the start tab of an older install is unchanged. 8. Live TV > Archive (menu) still plays a show from the archive (unchanged). 9. A playlist without any archive channel: "No channel with archive". 10. A Stalker playlist: nothing is listed, the page says "No channel with archive".
- Status: not device tested. JVM tests `SportArchiveLogicTest` (19, with the tab visibility and old settings), `SportHubLogicTest`, `SportFilterLogicTest`, `SportReminderLogicTest` 111/111 and `DictT262gTest` run with kotlinc 2.0.21. The Compose code (`SportArchive.kt`) is not compiled here (no Android classes). Open: cost on a big playlist (unmeasured), matching depends on the team names in the guide (same limit as Watch Live).

### B-359 Sports Hub: quick settings panel and the switch "Reminder for games you marked" (T-262h, decision D5)

_Layout superseded by B-373 (T-321h: panel width, dim, row sizes, description lines); the "NEW" badges were removed (T-350); the rows, the stored settings and the Back and focus behaviour hold._

- Expected: the icon button at the end of the tab bar opens a panel on the right edge (glass, the first row has the focus, Back closes it). Rows in this order: "Alerts for games of your teams" (same switch as in Settings > Sports Hub), "Delay" (same value), "Reminder for games you marked" (new switch, on by default), "Score overlay" (off or one of the four corners; choosing a corner switches the overlay on, an example is shown while the panel is open), "Hide results" (B-357), "Start area" (start tab, only visible areas), and "All Sports Hub settings" (closes the panel and opens Settings > Sports Hub). Every row changes the same stored setting as before, so the Settings page and the panel always agree. The reminder switch is stored as the new key `remindersOn` of `ipvio_sportalerts` (missing = on, so old installs keep their reminders). With it off no reminder alert is shown; the reminders stay stored and show again when it is switched on, unless more than 30 minutes past the start (then they are dropped as before). The switch is also in Settings > Sports Hub > Alerts. Alerts for your teams (kick-off, goals) are not affected by it.
- Marker: `SportQuickSettings(onClose = { quickOpen = false }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `internal fun SportQuickSettings(` in `app/src/main/java/com/ipvio/stream/SportQuick.kt`
- Marker: `fun dueIf(on: Boolean` in `app/src/main/java/com/ipvio/stream/SportReminderLogic.kt`
- Marker: `prefs(c).edit().putBoolean("remindersOn", v)` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `val dueR = SportReminderLogic.dueIf(remindersOn, reminders.values, nowR)` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Test steps (**not device tested**): 1. Open the Sports Hub, move to the icon at the end of the tab bar, OK: the panel opens on the right, the first row ("Alerts for games of your teams") has the focus. 2. Down through all seven rows; the last one opens Settings > Sports Hub and the panel is gone. 3. Back closes the panel, focus returns to the icon (or the tab bar). 4. Change delay, score overlay corner, Hide results and start tab in the panel; open Settings > Sports Hub: the same values are shown. 5. Score overlay: choose "Off": no overlay; choose a corner: the example appears in that corner. 6. Mark a game with Menu on the Schedule (B-356), switch "Reminder for games you marked" off: no reminder alert comes about ten minutes before the kick-off; switch it on again before the kick-off: it comes. 7. Restart the app: the switch keeps its value; an older install shows it on. 8. On a phone or tablet: every row can be tapped.
### B-360 Discover picker and results with Play, More like this, Not interested, My list, Next (T-275f)

- Expected: with Discover on and a working TMDB key, the Discover screen shows the picker: four numbered steps joined by a line (T-275i): "Genre" (Any, Comedy, Drama, Action, Adventure, Crime, Thriller, Horror, Romance, Family, Animation, Documentary; TMDB ids for movies and series), "Mood" (Funny, Feel-good, Romantic, Exciting, Action, Scary, Mind-bending, Thoughtful, Family, Surprise me), "Time" (Under 30 min, 30–60 min, 60–90 min, 90–120 min, Over 2 h, Any) and "Type" (Movies, Series, Movies and series). The last choice is preselected (a dot in front of the chosen pill) and the focus starts on the first row with the chosen pill, so four OK presses reach the results. OK on a pill marks it and moves the focus to the next row; Up goes back a row; Back leaves. After the third OK an accent spinner shows under the steps while the picker stays usable; then the results show: the picture of the focused title fills the background (as the Home billboard), title, meta line and description at the top, the explanation as a line with an accent stripe ("Show explanations" on), the pill "Play" (focused) and the smaller pills "More like this", "Not interested", "My list" / "In my list" and "Next", the line "The actions apply to the large title above.", the heading "Suggestions" and below a row of up to five poster cards. Moving along the cards changes the picture and the text. "Play" starts a movie (its detail page underneath) and opens the detail page of a series, as "Play" on Home; OK on a card opens its detail page; Back from there returns to the same results. "Next" replaces the focused card with the next title; "Not interested" does the same and, with "Learn from my reactions" on, the title does not come back in later results. "More like this" shows the titles of the playlist that TMDB lists as similar; without such titles it shows titles of the same kind (movie or series) that share a genre with the focused title (T-275i). The cards stay on screen while the new request runs (no spinner replaces them, the focus stays on the pressed pill); "No similar titles in your playlist" when there are none. "My list" adds or removes the title (same list as the detail page). Back on the results returns to the picker; with "Mood choice (MoodPicker)" off the screen opens straight on the results of the last choice and Back leaves. Fewer than five hits: the cards that exist plus "Show any length", "Show movies and series" or "Show all genres" (T-275i). No hit: "Nothing found" with the same pill. No titles with TMDB data yet: "No suggestions yet". When under 20 % of the movies and series have TMDB data, the picker shows "Titles with TMDB data: N %" with a note that the suggestions come only from these titles, and the results header shows the share. Private categories, parental control (as on Home), hidden languages and ignored categories are respected; with "Use history and progress" on, started titles are not suggested. Leaving the Discover area clears the screen and frees the candidate pool; nothing runs at app start or with Discover off.
- Marker: `fun replacement(ranked: List<Scored>, cards: List<Scored>, index: Int, skip: Set<String>): Scored?` in `app/src/main/java/com/ipvio/stream/DiscoverScreenLogic.kt`
- Marker: `} else DiscoverReady(settings, on, onPlay, onOpen)` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Marker: `PillButton(S.PLAY, Modifier.focusRequester(ContentFocus.req), icon = AIcon.Play) { onPlay(card.item) }` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Marker: `LaunchedEffect(tab) { if (tab != MenuLogic.DISCOVER) { DiscoverSession.clear(); DiscoverPool.release() } }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV, **not device tested**): 1. Discover on, TMDB key set, a playlist whose genre detection has run: open Discover (with no stored choice answer the intro with "Turn on Discover" first, B-361): the picker shows, focus on "Surprise me" (first visit). 2. OK four times: spinner, then five cards; "Play" is focused; the picture and text belong to the first card. 3. Right along the cards: picture, title and explanation change; OK on a card opens its detail page; Back returns to the same five cards. 4. "Play" on a movie starts it; Back from the player shows its detail page, Back again the results. "Play" on a series opens its detail page. 5. "Next": the focused card is replaced, the focus stays on "Next". 6. "Not interested" on a title, Back, pick the same choice again: the title does not come back. With "Learn from my reactions" off (Settings > Discover) it may come back after leaving and opening Discover. 7. "More like this" on a known movie: similar titles of the playlist, or the line "No similar titles in your playlist". 8. "My list": the label turns into "In my list", the title is in My list on Home; OK again removes it. 9. Back on the results: the picker shows with the last choice marked; leave Discover and open it again: the last choice is still marked (only with "Learn from my reactions" on). 10. "60–90 min" and "Series": series with fitting episode lengths; a choice with few hits shows "Show any length". 11. Switch "Mood choice (MoodPicker)" off: Discover opens straight on the results; Back leaves. 12. "Show explanations" off: no explanation line. 13. Private category and parental control: their titles never show. 14. English and Arabic: no German text, the pills are not cut. 15. Discover off or no key: nothing is computed (Diagnostics shows no "Discover pool" line). 16. Large list (database mode): time from the third OK to the cards, heap in Diagnostics.
- Expected (T-275i): the button "My profile" next to Settings (picker and results) shows the counts of liked, "Not interested" and watched titles, points by genre (percent) and the moods picked; Back or the button again returns.
- Expected (T-275i, profile): liked and "Not interested" titles are listed by name (from the playlist; a title no longer there shows its key), each with "Undo" that removes it from the profile; the list scrolls with the D-pad.
- Expected (T-275i, genre row): "Any" and eight genres, then "Show more"; it opens the other genres. A hidden genre that is stored as the last choice opens the row at once.
- Status: **not device tested**. JVM tests in `DiscoverScreenLogicTest` and `DiscoverGenreTest` (T-275i). T-275i changed this entry: genre step, action hint, suggestions heading, "More like this" keeps the cards on screen.

### B-361 Discover first-run intro and setup step for new users (T-275g)

- Expected: **Intro in the screen.** With a working TMDB key and no stored Discover choice in the active profile (for example an existing user after the update, D3), opening Discover shows the intro instead of the picker: the empty-state picture with the sparkle icon, "Not sure what to watch?", three lines ("Discover suggests five titles from your playlist that fit your mood and your time.", "It learns from your reactions and your history, only in this profile.", "Discover is optional. You can change this any time in Settings > Discover.") and three pills "Turn on Discover", "Customize", "Skip for now". Nothing is computed while the intro shows (no candidate pool, no TMDB request). "Turn on Discover" stores "Use Discover" on and shows the picker (B-360). "Customize" stores it on and opens Settings > Discover. "Skip for now" stores it off: the screen shows "Discover is off" with "Turn on" focused, and after leaving, the menu entry is hidden (or dimmed, B-364). After any answer the intro does not come back in that profile; without a key the screen keeps "No TMDB key". **Setup step.** Only on a fresh install (installed, never updated) that started without a playlist: when the add screen closes with the first playlist loaded (after the content choice, if it was asked) and a TMDB key works and the profile has no Discover choice, the same intro shows full screen on the page background, "Turn on Discover" focused, before Home. "Turn on Discover" and "Skip for now" go to Home, "Customize" to Settings > Discover; Back counts as "Skip for now". Existing installs (updated at least once), a start with a playlist already saved, a cancelled add screen, no working key, or a profile with a stored choice never get the step, and neither does the automatic device test of a test build (`AutoTest.running`), so its playlist add ends on Home. The add screen and the content choice themselves are unchanged.
- Marker: `fun askInSetup(noPlaylistAtStart: Boolean, hasPlaylistNow: Boolean, freshInstall: Boolean, stored: Boolean?, keyWorks: Boolean, autoTest: Boolean = false): Boolean` in `app/src/main/java/com/ipvio/stream/DiscoverIntroLogic.kt`
- Marker: `fun showIntro(keyWorks: Boolean, stored: Boolean?): Boolean = keyWorks && stored == null` in `app/src/main/java/com/ipvio/stream/DiscoverIntroLogic.kt`
- Marker: `L.Screen.READY -> if (intro) DiscoverIntro(Modifier.focusRequester(ContentFocus.req)) { a ->` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Marker: `discoverSetup -> Box(Modifier.fillMaxSize().screenEnter()) { DiscoverSetupStep { a ->` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (Fire TV, **not device tested**): 1. Update over an install with a playlist and a TMDB key, Discover never switched in Settings: open Discover: the intro shows, Right from the menu lands on "Turn on Discover"; Diagnostics shows no "Discover pool" line yet. 2. "Turn on Discover": the picker shows with the focus on the mood row; leave and open Discover again: the picker, no intro. 3. Second profile (no choice yet): intro again; "Skip for now": "Discover is off" with "Turn on" focused; go to Home: the menu has no "Discover" (with "Show the menu entry when Discover is off" off). 4. Third profile: intro, "Customize": Settings > Discover opens with "Use Discover" on. 5. Uninstall the app, install the APK fresh (not `adb install -r`, which counts as an update), TMDB key in the build or entered later: add the first playlist (with "Choose content before loading" on: answer the content choice): after loading, the intro shows full screen, "Turn on Discover" focused; OK: Home, the menu has "Discover", opening it shows the picker. 6. Repeat 5 and press "Skip for now": Home, no "Discover" in the menu; Settings > Discover shows "Use Discover" off. 7. Repeat 5 and press Back on the step: same as 6. 8. Repeat 5 with "Customize": Settings > Discover opens; Back leads to the settings overview. 9. Fresh install without any TMDB key (no build key): no step after the first playlist; later, after adding a key, opening Discover shows the intro. 10. Existing install (updated): remove every playlist and add one again: no step. 11. App restarted after the step: no step again (answer stored). 12. Phone or tablet: the three pills wrap on a narrow screen and can be tapped; English and Arabic: no German text, nothing cut. 13. Add-playlist flow and content choice of an existing user (Settings > Playlists > add): unchanged, no step. 14. Test build, fresh install, `weak1-quick.cmd` (automatic playlist add): the run ends on Home, no Discover step.
- Status: **not device tested**. JVM tests `DiscoverIntroLogicTest` (6).

### B-362 Discover settings and profile travel with backup, Wi-Fi transfer and Google Drive (T-275h)

- Expected: the Discover data of every profile (the switches of Settings > Discover, liked and "Not interested" titles, mood counts, recent suggestions, the last picker choice) is part of "Create backup", the transfer over Wi-Fi and the Google Drive backup ("Back up to Drive now" and "Back up automatically every day"). Restoring a backup that contains it, with the area "Settings, profiles and hidden items" chosen, puts each profile's Discover data back as it was on the source (a stored "Use Discover" off stays off); restoring only "Favorites and lists" or "History and continue watching" leaves the Discover data as it is. A backup made before this change (no Discover data) restores as before and leaves the current Discover data untouched. "Undo last restore" puts the Discover data back too. The Discover title cache is never in a backup; after a restore or on another device it is built again when Discover opens. Deleting a profile still clears its Discover data. Not part of the Google Drive live sync (that sync only merges favorites and history).
- Marker: `"ipvio_discover"` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `private fun known(n: String) = n == Profiles.META || NAMES.any { n == it || n.startsWith(it + "_p") }` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `DiscoverPrefsLogic.FILE` in `app/src/main/java/com/ipvio/stream/Profiles.kt`
- Test steps (Fire TV, **not device tested**): 1. Profile 1: Settings > Discover, switch "Show explanations" off and "Show the menu entry when Discover is off" on; in Discover mark one title "Not interested" and pick a mood. Second profile: switch "Use Discover" off. 2. Settings > Storage > Backup: "Create backup". 3. Change everything back (profile 1: "Show explanations" on, "Reset recommendation profile", pick another mood; second profile: "Use Discover" on). 4. "Restore backup": the app restarts; profile 1 has "Show explanations" off, the title stays out of the results, the last mood is preselected; the second profile has "Use Discover" off and no (or a dimmed) menu entry. 5. "Undo last restore": the values of step 3 are back. 6. Google Drive (connected): "Back up to Drive now"; on a second device (or after changing the values again) "Show backups in Drive", pick the backup, choose only "Favorites and lists": the Discover values do not change; restore again with "Settings, profiles and hidden items": they do. 7. Restore a backup made with an app version before Discover (file or Drive): it restores, the Discover values stay as they were. 8. Transfer over Wi-Fi to a second device: the Discover values of each profile arrive. 9. After a restore, open Discover with a large list: the first results take as long as a first build (Diagnostics line "Discover pool: ..."); the backup file does not contain the title list (search the JSON for `pool`: no hit). 10. Delete the second profile: its Discover data is gone (a new profile with the same number starts with no Discover choice and shows the intro).
- Status: **not device tested**. JVM tests `DiscoverBackupTest` (6).

### B-366 Sports Hub shared bars after the draft: transparent tab bar with underline, rectangular sport chips with counts, square quick settings button (T-321b)

- Expected: the tab bar of the Sports Hub has no fill: each tab shows its icon and name, the chosen tab has a thin accent underline and brighter text, the other tabs are muted. The tab with the cursor turns white with dark ink and rounded top corners only. The quick settings button is a small square with a fine border at the right end of the bar (not a pill) and opens the quick settings panel (B-359). Below the tabs a hairline separates the sport bar: chips are rectangles with small corners, the chosen chip has an accent outline and a faint accent fill, the number is shown after the name in a muted weight ("Football 28"), and a chip with no games shows its name only. The chip row fades out at its right end, so no half chip shows next to "Favorites only"; the "Favorites only" button has the same shape and gets the accent outline when on. Focus paths are unchanged: Down from a tab lands on the chosen chip, Up from the chips lands on the chosen tab, Left and Right move along the tabs and on to the quick settings button. Only the Sports Hub changed; other screens keep their tabs and pills.
- Marker: `internal fun HubTab(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `internal fun HubChip(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `HubIconButton(AIcon.Sliders, Modifier.padding(end = DS.PageX).trackFocus()) { quickOpen = true }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `fun chipCount(n: Int): String? = if (n > 0) n.toString() else null` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Test steps (Fire TV, **not device tested**): 1. Open the Sports Hub on Live: no filled bar, every tab has an icon, "Live" has an accent underline. 2. Move Right along the tabs: the tab with the cursor is white with dark text, no underline on it; the quick settings button at the end is a square, the last Right lands on it, OK opens the panel, Back closes it. 3. Down from a tab: the cursor lands on the chosen chip ("All" at first). 4. Chips: the chosen one has a green outline, the number follows the name in grey; a sport with no games has no chip. Choose another sport: the outline moves. 5. Channels tab with many sports: the chip row ends in a fade before "Favorites only", no half chip. 6. "Favorites only" on: green outline, star filled; the numbers change. 7. Compare with `docs/design/sports-hub/live.png` (tab bar and chip row). 8. Hide a tab in Settings > Sports Hub: the bar still fits. 9. Phone: tabs and chips can be tapped, the bar is at least 48 dp high. 10. Large font setting: the chips grow, nothing overlaps the button.
- Status: **not device tested**. JVM tests in `SportFilterLogicTest` (3 new).

### B-367 Sports Hub Live after the draft: heading, card rows, readable cricket scores, channel count, key hints (T-321a)

- Expected: below the sport bar the Live tab shows the heading "Live games" with a red dot and the number of games of the current choice on the left and the competition dropdown ("Competition: All", with a caret) on the right. Each running game is a card row (faint background, small corners): competition (logo, name; a status that does not fit the badge is shown small under the name), home team with crest, score in the middle, crest and away team, a green minute badge ("41'", "Q3"; a longer status shows "LIVE" in the badge), and on the right the number of channels that show the game ("2 channels", "1 channel") or "No channel" in grey. The row under the cursor is white with dark ink and grows slightly. A cricket-style long score (more than 6 characters on a side) does not wrap: the middle shows "vs" and each team's score sits under its name, so every column stays in place. The hint line at the foot reads "OK: start channel | Long OK: Match Center" (not on touch). OK on a row plays the live channel (or opens the Match Center when there is none, as before); a long OK (long press on touch) opens the Match Center. Order, filters, empty page and "Next up" are unchanged (B-352).
- Marker: `internal fun LiveRow(g: SportData.Game, channels: Int, onLong: () -> Unit, onClick: () -> Unit)` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubDropdown(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `fun longScore(home: String?, away: String?): Boolean` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun liveBadge(status: String): String` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `LiveRow(g, hub.chansShown(g).size, { hub.open(g) }) { hub.select(g) }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (Fire TV, **not device tested**): 1. Open Sports Hub > Live with cricket games running: heading "Live games" and the count on the left, the dropdown on the right. 2. Every row has a faint card background; no row is taller than the others unless it has a long score. 3. Cricket row: the middle shows "vs", the scores sit under the team names, nothing wraps to three lines. 4. A football game: "2 : 0" in the middle, a green minute badge. 5. A game with a channel: green play mark and "2 channels" or "1 channel"; without: grey "No channel". 6. A long status (cricket day text): badge shows "LIVE", the text sits under the competition name. 7. Move the cursor down the list: the row turns white with dark text and crest, the badge and channel text turn dark too. 8. OK on a row with a channel starts it; OK on a row without opens the Match Center; Back returns to the same row. 9. Hold OK on a row: the Match Center opens. 10. Right from the chips to "Favorites only", Down: the dropdown is reached; OK opens the list, a pick filters the rows and the count. From the first row Up must reach the dropdown or the chips. 11. Hint line at the foot of the screen; not shown on a phone. 12. Compare with `docs/design/sports-hub/live.png` and the real screenshot of 17 Dec 2026. 13. A phone: rows are at least 48 dp high, a long press opens the Match Center.
- Status: **not device tested**. JVM tests in `SportFilterLogicTest` (9 new) and `DictT321Test` (7).

### B-368 Sports Hub Schedule after the draft: two-line day chips, heading "Today – Saturday", card rows, one first column, key hints (T-321c)

- Expected: below the sport bar the Schedule tab shows a day row: square-cornered chips with two lines (the day name in bold, "Today", "Monday", and the date under it, "Mon 21 Apr"), the chosen day with a green outline, and a square calendar button at the end that lists the whole range (7 days back, 14 ahead). Below it the heading "Today – Saturday, 19 April" (Yesterday and Tomorrow the same way; another day shows only "Monday, 21 April"); the number of games is not in the heading any more, it is on the sport chips. Each game is a card row like on Live (faint background, small corners, white with dark ink and a slight zoom under the cursor): first column, competition (logo, name), home team with crest, score or a dash before the start, crest and away team, bell (reminder set), star (your game) and the channel count in green ("2 channels", "1 channel") or "No channel" in grey. The first column is the same kind of thing in every row: the kick-off time for a game that has not started; one outlined badge for the others (green minute badge or "LIVE" for a running game, "Finished", "Postponed", "Cancelled"); a status that does not fit the badge ("Kuwait won by 5 runs") shows "FT" (or "LIVE", "PPD", "CANC") in the badge and the full text small under the competition name. A cricket-length score is shown under each team name with "vs" in the middle (as on Live), so no row wraps to three lines. OK on a row opens the Match Center for every game (before: a running game with a channel started it; that is the Live tab's job). Menu or long OK on a game that has not started sets or removes the reminder (B-356). At the foot on TV: "OK: Match Center | Menu: Remind me". The draft's third hint part (Left / Right in the day row) is not shown because Left / Right only moves the cursor, OK chooses the day. The day, the sport bar and "Favorites only" work as before (B-353); the rows are still ordered by kick-off time and appear as each league answers (B-017). This changes the layout and the OK action of B-353.
- Marker: `internal fun ScheduleRow(g: SportData.Game, channels: Int, onMenu: (() -> Unit)? = null, onClick: () -> Unit)` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubDayChip(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `internal fun HubDayBar(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `fun scheduleLead(kind: Int, status: String): Lead?` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun dayHeading(chipKind: Int, rel: String, date: String): String` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `{ hub.open(g) }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (Fire TV, **not device tested**): 1. Open Sports Hub > Schedule: the day chips have two lines, Today is outlined in green, the heading reads "Today – <weekday>, <date>" with no count. 2. Pick Tomorrow, then a weekday chip: the heading changes ("Tomorrow – ...", then only the date); leave the tab and come back: same day (B-353). 3. The calendar button opens the list of days; pick one 10 days ahead: it gets its own chip. 4. Every row is a card; the first column of a not-yet-started game is the time, of a running game a green badge, of a finished game "Finished" in grey, never a cut word like "Cent..." and never plain text like "Kuwait won by". 5. A finished cricket game: badge "FT", the result text small under the competition name, the scores under the team names, no row wraps to three lines. 6. A game with channels: green "2 channels"; without: grey "No channel". 7. OK on any row, also a running game with a channel, opens the Match Center; Back returns to the same row (B-249). 8. Menu on a game that has not started: toast "Reminder set" and a bell in the row; again: removed (B-356). 9. The foot shows "OK: Match Center | Menu: Remind me" on TV and nothing on a phone. 10. Down from the sport bar reaches the day chips, Down again the first row; Right moves along the day chips and the calendar button. 11. 12-hour clock (Settings): the time still fits the first column. 12. "Hide results" on: finished games show "– : –" (B-357).

### B-369 Sports Hub Overview after the draft: two-sided hero, "Your games today" beside it, card grids, league tiles, rows, headings with a button each (T-321d)

- Expected: the Overview shows, under the sport bar (B-366), a row of 189 dp: the featured game (left, takes the free width) and "Your games today" (right, 248 dp). The hero has two sides. Left: one line with the status (red dot, "LIVE" and the minute; before the start the day and time; "Finished", postponed or cancelled in their own colour), a thin divider and the competition (one line, cut with an ellipsis when long); the two names ("Home" and "vs Away"); one line with the first channel and "+N channels" (without a channel the venue); the buttons "Watch live" (green, or a short hint "No matching channel found" when no channel shows the game) and "Match Center". Right: the two crests with the score between them (the kick-off time before the start); a long cricket score shows "vs" between the crests and "AUS 240/4 (86 ov)" lines under them. "Your games today": heading with the button "All" (opens Favorites), up to three rows (minute, time or code; names; score); without games of your favourites one muted line "No games from your favorites today." stands under the heading, no extra box. Below, with 21 dp above and 9 dp below each heading: "Live now" with the number of all running games in the current choice and "Show all" (opens Live), cards 4 per row, up to 8, only games with one of your channels (competition, green minute badge, one line per team with crest, name and score; a long cricket score is cut to the runs, "240/4 (86 ov)" shows as "240/4"); "Your leagues" (or "Popular leagues") with "All leagues": tiles 4 per row, up to 8, round mark, name and "N live · N today" (the live part red while a game runs), star on favourite leagues; "Coming up": three rows with the same columns (time, competition, match, channel count in green or grey "No channel"); "Today's results" with "Watch in the archive" (opens Archive): cards 4 per row, up to 8, a long cricket result goes on a second line under the names; then the news row with the same heading style. OK: on a card or row of a running game with a channel plays it, every other game opens the Match Center (as before); "Watch live" plays the best channel, "Match Center" opens it. The sport bar and "Favorites only" filter every section (B-351). "Hide results" (B-357) still hides the scores of finished games. Focus: cards get a white frame, rows and buttons a white fill with dark ink.
- Marker: `internal fun HubHero(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubLiveCard(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubLeagueTile(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubResultCard(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubUpcomingRow(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubHead(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `fun cardScore(score: String?): String` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `HubGrid(liveMine.take(8))` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Test steps (Fire TV, **not device tested**): 1. Open Sports Hub > Overview: the featured game fills the left, "Your games today" the right, both the same height; the heading of "Your games today" is not in a separate box. 2. Hero: status and competition on one line; a very long competition title ends with "..." before the edge; the names are left, the crests and the score right; "Watch live" is green, "Match Center" is a glass button. 3. A cricket game as the featured game: "vs" between the crests, both scores under them, no text wraps. 4. A game without a channel: the hint replaces "Watch live", the venue replaces the channel line. 5. "Your games today" with no favourite game: one muted line under the heading; "All" opens Favorites. 6. "Live now": the number next to the heading equals the number on the Live tab (same sport choice); cards have equal height, a cricket card shows "240/4" without overs; "Show all" opens Live. 7. "Popular leagues": the tiles are 4 per row and fit the screen, no logo overlaps a text, no letters show behind a logo; with a running game the live part is red; OK opens the League Center, Back returns to the same tile (B-249). 8. "Coming up": three rows with the same columns; "2 channels" green, a game without a channel shows grey "No channel"; OK opens the Match Center. 9. "Today's results": cards with names and score; a cricket result has the score on a second line; "Watch in the archive" opens Archive. 10. "Hide results" on (Quick settings): the finished-game cards show "– : –". 11. Focus: Down from the sport bar reaches the hero buttons (Right goes to "All" and the first row of "Your games today"), Down again the "Live now" heading button, the cards, and so on; Back from a game returns to the same card or row. 12. Choose Football in the sport bar: the page keeps its layout and does not flash empty.
- Status: not device tested. JVM `SportFilterLogicTest` (`cardScore`, `leagueAbbr`, `splitLeagueLine`) and `DictT321Test` 105/105 run with kotlinc 2.0.21. The Compose code is not compiled here: the fixed 189 dp row of the hero, long names and scores in the 4-column cards and the focus path through the new "more" buttons are **unverified**.

### B-370 Sports Hub Archive after the draft: day chips, "Hide results" switch, card rows with capitals badge, search spinner, two-part hint line (T-321e)

- Expected: the Archive tab shows, under the sport bar (B-366), a day row: square-cornered chips (Today, Yesterday, then weekday and date, as many as the archive of your channels reaches, at most 7 days back; the chosen day has a green outline) and at the right the button "Hide results" with a small switch (green with a dark knob at the right when on, faint with a light knob at the left when off). OK on the button switches it (the same stored setting as before, `hideResults`, B-357). Every finished game is a card row (faint fill, white with dark ink under the cursor): kick-off time, competition (one line, 150 dp), home team with its crest, the score (or "– : –" while "Hide results" is on or when there is no score), away team, the channel name and the outlined badge in CAPITALS ("ARCHIVE" in English). A long cricket score ("277/5 (63.4 ov)") goes under the team names with "vs" in the middle, except while "Hide results" is on (then "– : –", nothing is revealed). OK plays the show from its start (unchanged, B-358). While the guides are still being read, a small spinner and "Searching the archive ..." sit under the rows found so far. The foot shows two parts with a hairline between them, "OK: play from the start" and "Only games on channels with an archive", 22.5 dp above the screen edge; not on touch. The empty area under a short list is not filled (two games leave the lower part empty).
- Marker: `internal fun HubArchiveRow(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubToggle(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `internal fun HubHint(` in `app/src/main/java/com/ipvio/stream/SportBar.kt`
- Marker: `fun archiveScoreBelow(hideResults: Boolean, state: Int, home: String?, away: String?): Boolean` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun archiveBadge(text: String): String` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `HubArchiveRow(g, ranked.first()) {` in `app/src/main/java/com/ipvio/stream/SportArchive.kt`
- Marker: `HubToggle("Ergebnisse verbergen"` in `app/src/main/java/com/ipvio/stream/SportArchive.kt`
- Test steps (Fire TV, playlist with catch-up, **not device tested**): 1. Open Sports Hub > Archive: day chips are rectangles, today has a green outline; at the right "Hide results" with a switch (off: knob left). 2. OK on "Hide results": the switch turns green with the knob at the right, every score reads "– : –"; a cricket game has NO score under the team names. OK again: scores are back, the cricket score is under the names. 3. The badge reads ARCHIVE (capitals) in every row, dark on the white row under the cursor. 4. Move down the rows: the row under the cursor is white with dark ink and grows slightly; no text is white on white. 5. While the search runs: spinner and "Searching the archive ..." under the rows. 6. The foot shows two hint parts with a thin line between them and is not on the screen edge. 7. Choose Yesterday: the list changes; OK on a row plays the show from its start; Back returns to Archive. 8. A game with a long competition name: ends with "..." and does not push the teams. 9. A phone/tablet: no hint line; a tap plays the show.
- Status: not device tested. JVM `SportFilterLogicTest` (`archiveScore`, `archiveScoreBelow`, `archiveBadge`) and `DictT321Test` 114/114 run with kotlinc 2.0.21. The Compose code is not compiled here: the 195 dp channel column with a long channel name, the focus path to the switch button and the two-line (cricket) row height are **unverified**.

### B-371 Sports Hub Leagues and Teams after the draft: crest tiles, wrapping chips, table with dropdown on the heading line, full-width search (T-321f)

- Expected: **Leagues:** under the sport bar (B-366) the left half has the heading "Popular leagues" (only when top leagues exist) and a grid of tiles, 4 per row: a round crest (39 dp) with the league logo, the name in up to two centred lines, a dark round badge with a gold star on favourite leagues. The abbreviation ("PRE", "CHA") shows inside the crest only until the logo has loaded; it never sits behind or beside a logo. Below, "Other competitions" and the other leagues as chips that wrap into several lines (no sideways scrolling; a favourite league has the green outline). OK on a tile or chip opens the League Center. The right half has the heading "Table" on the left and the league dropdown (league name and a caret) on the right of the same line; the table below has a muted header (#, Team, the columns of the provider), rows of 31.5 dp with rank, crest, team name, star for a favourite team and the numbers, every second row striped, the last column bold; the row under the cursor is white with dark ink; OK on a row opens the Team Center (team leagues only). With several groups (conferences) each group has its name as a small heading; with one group no name is drawn. **Teams:** under the sport bar one line with the search field over the full width (magnifier, hint "Search team ... (phone keyboard works)") and the dropdown "League: <name>" at its right; below the crest grid, 6 per row, 43.5 dp crests, the name in up to two lines, star badge on favourite teams, favourites first, then by name. While "My teams" of all leagues is shown (no search text) the grid has the heading "My teams" and the league name as sub-heading; otherwise no heading. OK on a tile opens the Team Center. All filters, the league choice, the first league per sport, "Favorites only", the search (name or abbreviation) and the numbers in the sport bar are as in B-354.
- Marker: `internal fun HubTile(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun LazyListScope.hubStandingsItems(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `fun standingsColDp(cols: Int): Int` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun showGroupName(groupCount: Int, name: String): Boolean` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `hubStandingsItems(it, gs.size, onTeam)` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Marker: `HubTile(t.name, t.logo, t.abbr,` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Test steps (Fire TV, **not device tested**): 1. Open Sports Hub > Leagues, sport Football: 4 tiles per row, every tile has a round crest with the logo and the name below; no dark letters behind a logo (Premier League, Champions League, LaLiga). A favourite league has the star badge. 2. Move the cursor onto a tile in the left column: white frame, slight zoom, the frame is not cut at the screen edge. 3. "Other competitions": the chips wrap into lines, nothing is cut at the right edge; OK opens the League Center; Back returns to the same chip. 4. Right half: "Table" at the left, the dropdown with the league name at the right on the same line; open it, pick another league: the table changes. 5. Table: header muted, rows striped, the points column bold, the row under the cursor white; a league with six columns (Premier League) keeps the team names readable ("Bournemouth", "Nottm Forest" may end with "..."). 6. A sport with conferences (NBA): the conference names are small headings. 7. OK on a row opens the Team Center, Back returns to the row. 8. "Favorites only" and a sport with no top leagues: no "Popular leagues" heading, the chips start at the top. 9. Open Teams: search field over the full width with a magnifier, the dropdown at the right; OK in the field, type part of a name (also with the phone keyboard): the grid is filtered, "My teams" is hidden while typing. 10. A user with favourite teams: "My teams" grid first, then the league name heading and the grid; without favourite teams: no heading at all. 11. Names of two lines ("Borussia Monchengladbach") do not push the grid out of line; OK on a tile opens the Team Center, Back returns to the tile. 12. Touch: tiles and chips are reachable and at least 48 dp high.
- Status: not device tested. JVM `SportFilterLogicTest` (`standingsColDp`, `standingsFontSp`, `showGroupName`) and `DictT321Test` (the search hint) 121/121 run with kotlinc 2.0.21. The Compose code is not compiled here: the 85 dp text width of a tile with long names ("Conference League"), the table with six columns on a half screen, the field with the magnifier and the focus path (search, dropdown, grid; tiles, chips, table) are **unverified**.

### B-372 Sports Hub Favorites and Channels after the draft: team cards with the add tile, game rows, channel tiles, broadcast rows (T-321g)

- Expected: **Favorites:** under the sport bar (B-366) the heading "My teams" (22.5 sp bold); with more than three favourite teams a muted line after it ("3 of 5 · Right: more"); at the right of the heading line the chips Teams, Competitions, Players and Sports (the chosen one has the green outline; the heading shows the chosen name instead of "My teams" for the last three). The Teams sub-tab shows three cards and the dashed "Add" tile across the width (Right scrolls to the other cards): 160 dp high, crest 42 dp with the logo (the abbreviation only until the logo has loaded), name, position and league, the form of the last five games as small squares (W green, D grey, L red; left out while "Hide results" is on), and either a red outlined "LIVE 34'" badge with the score ("0 : 1 at Bayern") or the next game ("Today 21:00 · Barcelona", "Tue 21:00 · Real Madrid"). OK on a card opens the Team Center; OK on the "Add" tile opens Teams (dashed outline, white with dark ink on focus). Competitions, Players and Sports show the same tiles as Leagues and Teams (6 per row, star badge on a favourite, the "Add" tile as the last cell: Competitions and Sports open Leagues, Players opens Teams); OK on a sport tile adds or removes the sport. Below: "Next games of your teams and leagues" as cards of 42 dp: day and time in bold (today: "Today 21:00", else "Tue 22 · 21:00"), match, competition, the number of channels in light green (nothing when there is none); then, as before, "Live now" (Live rows) and "Latest results" (Schedule rows) when there are any. OK on a row opens the Match Center. Nothing changes in what is listed. The empty state (no favourites at all) is unchanged. **Channels:** under the sport bar "Sports channels now" with the button "All sports channels" at the right (opens the earlier channel page as before), then tiles, 4 per row, up to 8, 112.5 dp high: the channel name centred on a faint field, a hairline, the show and its start and end, and a thin green line along the foot that shows how far the show is; OK plays the channel. Then "Upcoming broadcasts": rows of 45 dp as cards with a 6 dp gap (time, with a small day label under it when the show is not today; sport; show; channel; bell). The bell is muted, in the accent colour when a reminder is set. OK plays the channel, Menu key or long OK sets or removes the reminder. The sport bar and "Favorites only" filter both parts as before; the chip row is faded where it runs under "Favorites only" (B-366), so no half chip shows.
- Marker: `internal fun HubFavNextRow(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubAddTile(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubChannelTile(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `internal fun HubBroadcastRow(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `onMenu: (() -> Unit)? = null, content: @Composable RowScope.(Boolean) -> Unit` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `fun favSub(visible: Int, total: Int` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `HubChannelTile(s.ch.title,` in `app/src/main/java/com/ipvio/stream/SportChannels.kt`
- Marker: `onMenu = {` in `app/src/main/java/com/ipvio/stream/SportChannels.kt`
- Marker: `HubAddTile(160.dp,` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Test steps (Fire TV, **not device tested**): 1. Open Sports Hub > Favorites with at least two favourite teams: heading "My teams", three cards and the dashed "Add" tile fill the width; with five or more teams the line "3 of 5 · Right: more" follows the heading. 2. Move onto a card: white frame, slight zoom, the frame is not cut at the left edge; Right scrolls to the other cards, the "Add" tile ends the row and opens Teams. 3. A card shows crest, name, position and league, five form squares (hidden with "Hide results"), and LIVE with the score or the next game. 4. Choose Competitions, Players, Sports at the right of the heading: tiles 6 per row, the last cell is "Add"; OK on a sport tile adds or removes it (star badge). 5. Below: next games as cards with the channel count in light green; OK opens the Match Center; Back returns to the same row. 6. A user without favourites: the empty state as before. 7. Open Channels: heading and the button "All sports channels" on one line (OK opens the earlier page, Back returns); 4 tiles per row, the progress line at the foot, OK plays the channel. 8. Upcoming broadcasts: every row is a card with a gap; a show of tomorrow has the day under the time; Menu key or long OK sets and removes the reminder (bell turns green and grey). 9. Choose a sport and "Favorites only": both parts follow; with many sports the chip row ends in a fade, not in a half chip. 10. Touch: tiles and rows are at least 48 dp high; long press on a broadcast row sets the reminder.
- Status: not device tested. JVM `SportFilterLogicTest` (`favLiveBadge`, `favWhen`, `favSub`, `favCardWidth`) and `DictT321Test` (two new texts) 131/131 run with kotlinc 2.0.21. The Compose code is not compiled here: the card width from `BoxWithConstraints`, the fixed card height of 160 dp with long names or a large font, the 5 dp zoom space at the row ends, the dashed outline and the focus paths (heading chips, cards, "Add" tile, rows) are **unverified**.

### B-373 Sports Hub quick settings panel after the draft: narrower panel, stronger shade, compact rows with description lines and NEW badges (T-321h)

- Expected: the panel on the right edge is 352 dp wide (about 37 percent of the screen, before 380 dp); the hub behind it is shaded clearly (62 percent, before 25). Heading "Quick settings" 22.5 sp bold (before 26), the line "For the whole Sports Hub · Back closes" muted under it. Seven rows with 6 dp between them, each at least 49.5 dp high with small corners and a faint fill; title 15 sp semibold (up to two lines), a muted description line under it, at the right either a small switch (34.5 x 19.5 dp: green track and dark knob at the right when on, faint track and light knob at the left when off; no "On" / "Off" text) or the current value in green (muted when the score overlay is off, no caret). The three selection rows now have a description line like the switch rows: "Delay" ("Alert later, in step with the stream"), "Score overlay" ("Position on screen"), "Start area" ("Tab on opening"). "Reminder for games you marked" and "Hide results" carry a small gold outlined "NEW" badge after the title (static, in the language of the app). The row under the cursor is white with dark ink and grows slightly (1.03); the first row has the focus when the panel opens. OK on a switch row flips it, OK on a selection row opens the option list below it, OK on "All Sports Hub settings" closes the panel and opens Settings > Sports Hub. Order, settings, stored values and Back are unchanged (B-359); the Settings pages keep their own rows. Still a switch for the reminder (open decision D2: the draft shows a "15 min before" choice).
- Marker: `private fun QuickSwitchRow(` in `app/src/main/java/com/ipvio/stream/SportQuick.kt`
- Marker: `private fun QuickSelectRow(` in `app/src/main/java/com/ipvio/stream/SportQuick.kt`
- Marker: `setDimAmount(0.62f)` in `app/src/main/java/com/ipvio/stream/SportQuick.kt`
- Marker: `fun overlayPick(index: Int): Pair<Boolean, Int?>` in `app/src/main/java/com/ipvio/stream/SportQuickLogic.kt`
- Marker: `fun description(row: Row): String?` in `app/src/main/java/com/ipvio/stream/SportQuickLogic.kt`
- Test steps (Fire TV, **not device tested**): 1. Open the quick settings button at the end of the tab bar: the panel is about a third of the screen wide, the hub behind it is clearly dark, the first row ("Alerts for games of your teams") is white with dark ink and only slightly larger than the others. 2. All seven rows fit without scrolling on a 1080p screen (or scroll with Down); each has a title and a muted line under it except the last. 3. "Reminder for games you marked" and "Hide results" show the gold "NEW" badge after the title; no other row does. 4. Switch rows: OK flips the switch (knob and colour change, nothing else moves); with the cursor on an off switch the track and knob are still visible on the white row. 5. Delay, Score overlay, Start area: the value stands at the right in green (score overlay "Off" in grey), OK opens the list below the row, picking a value closes the list and changes the value; the Settings page shows the same values. 6. Back closes the panel; the score overlay example is shown while it is open (a corner on the left is easier to see, the panel covers the right side). 7. Switch the app language (for example Dutch): titles, description lines and the badge are translated. 8. A long German title (for example "Reminder for games you marked" in a narrow translation) wraps to two lines and the badge stays next to it.
- Status: not device tested. JVM `SportQuickLogicTest` (`isNew`, `title`, `description`) and `DictT321Test` 143/143 run with kotlinc 2.0.21. The Compose code is not compiled here: the first-row focus, the popup anchor and the zoom inside the scrolling column are **unverified**.

### B-374 Sports Hub Team Center after the draft: header with crest, "Follow" button, underline tabs, facts boxes with form strip, latest results with W / D / L (T-321i)

- Expected: a team page (OK on a team in Teams, Favorites, a table or a game) has the Back button on its own top row. Below it: a round crest (87 dp), the team name large and bold, under it one line "Competition | rank | venue" with dim bars between the parts (parts that are unknown are left out), and at the right the button "Follow" (star and text; "Favorite" with a gold star once followed; white with dark ink under the cursor). Then the tab bar: Overview, Table, Schedule, Results, Squad, Statistics as plain text tabs, the chosen one with a green underline, a hairline under the bar, the tab under the cursor white with dark ink; tabs with no content are not shown (as before). The Overview shows four boxes of equal height: "Position" (rank with a dot, points, for example "51 Pts"), "Record W · D · L" (wins in green, draws white, losses red; two numbers and "W · L" for sports without draws), "Last 5 games" (up to five W / D / L squares, oldest on the left, with the line "newest on the right") and "Next game" (crest, "vs" or "@" and the opponent, day and time). "Next game" can be focused: OK opens that game. Below: the heading "Latest results" with "Show all" (opens the Results tab) and up to five rows: date, "Home – Away", score, and a W / D / L square for the team (no square while "Hide results" is on, the score shows "– : –" as before). OK on a row opens the game. After that, as before, "Next games" with three rows. The Results tab uses the same rows. Squad, Statistics, Table and Schedule tabs, favourite toggle, retry when ESPN has no data, Back and the stored favourites are unchanged. Only the Sports Hub changed.
- Marker: `internal fun TeamFacts(` in `app/src/main/java/com/ipvio/stream/SportTeam.kt`
- Marker: `internal fun TeamTabs(` in `app/src/main/java/com/ipvio/stream/SportTeam.kt`
- Marker: `internal fun TeamResultRow(` in `app/src/main/java/com/ipvio/stream/SportTeam.kt`
- Marker: `fun teamResult(teamId: String` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `fun formStrip(newestFirst: List<Char?>` in `app/src/main/java/com/ipvio/stream/SportFilterLogic.kt`
- Marker: `heading = false` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Test steps (Fire TV, **not device tested**): 1. Open Sports Hub > Teams, a football team with data (for example a Bundesliga club): the Back button is alone on the top row; crest, name, the line "Bundesliga | 4th | <stadium>" and "Follow" at the right. 2. Right and Left on the tabs: the underline follows the chosen tab; the tab under the cursor is white. 3. Down from the tabs: focus goes into the Overview (the box "Next game" first); OK on it opens that game. 4. The four boxes have the same height; the record numbers are green, white, red; the form squares show the last five games with the newest at the right. 5. "Latest results": date, teams, score, square; OK opens the game; "Show all" opens the Results tab with the same rows. 6. Switch "Hide results" on: the rows show "– : –" and no square. 7. "Follow" toggles the favourite (star turns gold, text "Favorite") and the team appears in Favorites. 8. A basketball or hockey team: two record numbers (green, red), label "Record W · L". 9. A team with no ESPN data: the message with "Try again" still shows, the header still shows the name. 10. Back returns to the page before. 11. (T-321j) Opening the page puts the cursor on the first tab (not on Back): the first tab had two focus requesters before. Not checked: row heights with a large font, the crest on a transparent logo, long team names, the focus path from the tabs into the first box.
- Status: not device tested. JVM `SportFilterLogicTest` (`teamResult`, `formStrip`, `recordNumbers`, `teamHeaderParts`, `recordLabel`) and `DictT321Test` (four new texts) 149/149 run with kotlinc 2.0.21. The Compose code is not compiled here.


### B-379 Choose groups and languages of a new playlist on the phone (T-324)

- Expected: after a playlist is added, the TV shows the content choice. On a TV a card shows "Choose on the phone" with a QR code, the address (`/choose`) and the 4-digit code, and the TV waits: it never decides on its own. The phone page opens with what the TV has chosen so far, so nothing is chosen twice. It has a search field (group name or language code), language quick filters with counts ("DE" matches as a whole word, so "DEUTSCH" is not shown for "DE"), "Select shown" and "Clear shown", one clear On/Off switch per group, a summary "x of y groups on" and one big "Done" button that stays visible. "Done" sends the choice to the TV, which loads the playlist. "Choose on the TV" closes the card and the TV's own screens work as before; the button "Choose on the phone" on both screens opens the card again. A wrong code, five failed attempts, a choice with nothing on, numbers outside the list and bodies over 256 KB are refused. Phones and tablets (touch size class) do not start the server: they choose on the device as before. The choice from Settings > Playlists > "Choose content" does not open the card by itself (the button is there).
- Marker: `"GET /choose" -> {` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `"POST /choose" -> {` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `private fun PhoneChoiceCard(ip: String, server: PhoneImport, phoneOpen: Boolean, onClose: () -> Unit) {` in `app/src/main/java/com/ipvio/stream/ContentChoiceScreen.kt`
- Marker: `fun parseKeep(value: String?, n: Int): Set<Int> {` in `app/src/main/java/com/ipvio/stream/PhoneContentLogic.kt`
- Marker: `fun page(` in `app/src/main/java/com/ipvio/stream/PhoneContentPage.kt`
- Test steps (**not device tested**, Android TV or Fire TV and a phone in the same Wi-Fi): 1. Add a playlist with many categories. The TV shows the card with QR code, address and code. 2. Scan the QR code. The phone page opens with the TV's choice (the app language and English start on). The TV card says the phone is choosing. 3. Type "DE" in the search or tap the "DE" quick filter, then "Select shown": all shown groups are on; "Clear shown" turns them off. 4. Tap single groups: the switch shows On or Off at once, the summary changes. 5. Turn everything off: "Done" is disabled and the page says to choose one group. 6. Tap "Done": the page shows "Done", the TV loads the playlist with exactly that choice (Settings > Playlists > "Choose content" shows it). 7. Open the address without the code: the page asks for the code; a wrong code is refused. 8. On the TV press "Choose on the TV": the TV screens work, the phone stays usable and "Done" still applies. 9. Back on the card closes it. 10. Phone and tablet as the main device: no card, the choice works as before. 11. Remote page `/r`: tabs, category chips and filter buttons are easy to hit (44 px high).
- Status: not device tested. JVM tests `PhoneContentLogicTest` and `PhoneContentPageTest` written, **not run** in this session (no Gradle, no Kotlin compiler on the machine). The in-page script was run under Node with a stub page: language filter, whole-word code, search, "Select shown" and "Clear shown" gave the expected sets. Compose layout and focus of the card are **unverified**. Search covers group names and language codes only: titles and channels are not known before the playlist is loaded.

### B-380 Settings overview starts at the top after Back (T-331)

- Expected: after Back from any settings page (for example Audio & Subtitles, scrolled to the bottom) the overview shows its first tiles at the top. The overview itself does not scroll. Focus lands on the tile that was opened.
- Marker: `if (SettingsHubScrollLogic.resetsScroll(page)) runCatching { scrollTop?.invoke() }` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**): 1. Settings > Audio & Subtitles, scroll to the bottom, press Back: the overview shows from the top. 2. Repeat with two other pages, one with a long list. 3. Focus is on the tile that was opened.
- Status: not device tested. JVM `SettingsHubScrollLogicTest` written, not run (no Gradle). Compose change unverified.


### B-381 Sidebar: every entry fits on a TV screen (T-334)

- Expected: on a TV the vertical sidebar shows all visible entries, down to Settings, without scrolling. When the column is too short, item height and gap shrink in steps (56/10, 48/6, 44/4, 40/2, 36/2 design px). On a tall screen the sizes stay as before. Menu order, hidden entries, storage keys and D-pad focus are unchanged. On touch devices the list still scrolls.
- Marker: `val fit = if (touch) SidebarFitLogic.STEPS.first() else SidebarFitLogic.choose(` in `app/src/main/java/com/ipvio/stream/Sidebar.kt`
- Marker: `fun choose(availableDesignPx: Float, count: Int): Step` in `app/src/main/java/com/ipvio/stream/SidebarFitLogic.kt`
- Test steps (**not device tested**): 1. Open the sidebar on a 75-inch TV or Fire TV with default menu settings: all entries up to Settings are visible. 2. Press Down from the first entry: focus reaches Settings. 3. Settings > Menu: show every entry (Search, TV Guide, Archive, Downloads): the list still fits and the focus still reaches the last entry. 4. Hide one entry: the others still show and fit. 5. Settings > View > Display size: larger sizes still fit. 6. Move the bar to the right: same result.
- Status: not device tested. JVM `SidebarFitLogicTest` written, not run (no Gradle). Compose change unverified.

### B-382 Backup tab: Create and Restore, include choice, Drive buttons (T-335)

- Expected: Settings > Memory > Backup has two sections. "Create backup": three switches (Favorites and lists, History and continue watching, Settings, profiles and hidden items), all on by default, the last one on cannot be switched off; then "Create backup", "Save backup as ...", "Save backup with playlists ...". "Restore backup": "Restore backup" and "Restore backup from file ...". With all switches on the file is the same as before; with fewer, the unchosen parts are left out of the file and a restore leaves the matching local data untouched. Only when Google Drive is connected: "Save Backup to Google Drive" (Create, uses the same switches, no playlists) and "Import Backup from Google Drive" (Restore, lists the backups, then the existing restore flow with category choice and safety copy). On a device without a file picker the buttons that need one show a short message that points to "Create backup" or the Wi-Fi transfer.
- Marker: `fun includes(chosen: Set<SyncLogic.Category>, name: String): Boolean` in `app/src/main/java/com/ipvio/stream/BackupSelectLogic.kt`
- Marker: `if (!BackupSelectLogic.includes(chosen, n)) continue` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `SectionTitle("Restore backup")` in `app/src/main/java/com/ipvio/stream/BackupUi.kt`
- Marker: `PillButton("Import Backup from Google Drive")` in `app/src/main/java/com/ipvio/stream/BackupUi.kt`
- Marker: `if (tab == 2) BackupTab(ctx)` in `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- Test steps (**not device tested**): 1. Settings > Memory > Backup: two sections, Create above Restore. 2. Leave all switches on, "Create backup": the message shows the path; "Restore backup" restores it as before. 3. Switch History off, create, change a favourite and the history, restore: the favourite is back, the history is not. 4. Try to switch off the last switch: it stays on. 5. Fire TV: "Save backup as ..." shows the file picker message that mentions "Create backup". 6. Not connected to Drive: no Drive buttons. Connected: "Save Backup to Google Drive" shows "Backed up to Google Drive."; "Import Backup from Google Drive" lists the backups and restores one after the category choice. 7. Restore an old backup file made before this change: it still works.
- Status: not device tested. JVM `BackupSelectLogicTest` written, not run (no Gradle, no Kotlin compiler here). The new texts are English only for now (not in the dictionaries). Compose code unverified.

### B-383 Sports Hub Overview: games at once after a cold start, channel hits a moment later (T-336)

- Expected: right after the app start (sports channels not filtered yet, channel name index not built), opening the Sports Hub shows the Overview with today's games as soon as the games are loaded, without waiting for the channel match. "Live now" (only games with a channel), the channel counts in "Coming up" and the play icons fill in when the channel match is ready (about 13 s after the start on a list with 56,000 live channels). The featured game shown first stays (variant 1b) while it is listed and has not ended. While games are loaded but the Overview is not built yet, "Loading games" shows, never "No games found today". When the hub opens later (channel match ready), the Overview is built in one pass as before. The sports channels are the same as before; the category test now runs once per group.
- Marker: `if (!SportWatch.channelMatchReady(hub.live)) {` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `feed.loading || SportOverviewLogic.waitingForBuild(m.source, feed.games.size) -> item(key = "load")` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `val top = SportOverviewLogic.keptTop(keepTop, games, { it.key }, { it.state == 2 }) ?: featured(games) { ch(it) }` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `SportOverviewLogic.filterByGroup(list, { it.kind == Kind.LIVE }, { it.group }, { it.title }) { CHANNEL.containsMatchIn(it) }` in `app/src/main/java/com/ipvio/stream/SportLogic.kt`
- Marker: `SportLogic.sportChannels(live)` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Test steps (Fire TV stick with the large playlist, **not device tested**): 1. Force stop the app, start it, open the Sports Hub at once: "Loading games", then the games within a few seconds; never "No games found today" while games exist. 2. Wait: "Live now" and the play icons appear; the featured game does not change. 3. Leave the hub and open it again: everything at once, same games and channels as before this change. 4. Live TV > Sport row: same channels as before. 5. With `tools\device-test\t322-sport-perf.cmd`: the cold opening's first build with games logs `checked=0` within about 4 s, the next build has the channel checks.
- Status: **not device tested**. JVM tests `SportOverviewLogicTest` 5/5 and a filter equality check of `SportLogic.sportChannels` against the old filter on 80,001 generated channels run with kotlinc 2.0.21 (scratch `Item` stub); `SportBackgroundTest` new case written, runs in CI. `SportHub.kt` compiled by CI only.

### B-385 The home snapshot is written after a playlist load, whatever tab is open (T-338)

- Expected: after a playlist is loaded or reloaded (one playlist, no sublist, no area filter), the home snapshot (B-289) is written about 5 s after the full list is shown and the user was idle for 8 s, on every tab (Home, Movies, Series, Live TV, Sports, ...), not only on Home. It holds the same entries Home would show (big picture candidates, rows, live channels, personal rows). File name and format are unchanged; each profile writes its own file (`_p<ID>`). The next cold start shows the Home rows from the snapshot (log "titles (snapshot)") even when the app was left on another tab. Nothing changes on screen.
- Marker: `fun writeWanted(listEmpty: Boolean, partial: Boolean, sources: Int, sublist: Boolean, areaFiltered: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt`
- Marker: `fun <T> heroCandidates(trend: List<T>, rowMovies: List<T>, rowSeries: List<T>, id: (T) -> String): List<T>` in `app/src/main/java/com/ipvio/stream/HomeSnapshotLogic.kt`
- Marker: `if (!HomeSnapshotLogic.writeWanted(all.isEmpty(), data.partial,` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (Fire TV stick with the large playlist, **not device tested**): 1. Load or reload the playlist and switch to the Sports tab (or any tab other than Home) for a minute without pressing keys for the last 10 s. 2. Force stop the app and start it: the log shows "titles (snapshot)" and the Home rows appear in about 10 s, not 35 s. 3. Same while staying on Home: unchanged. 4. With two profiles: load in each; each profile gets its own snapshot and shows its own rows. 5. With two playlists or a sublist: no snapshot is written, start as before. 6. Run `perf-run.sh` with the debug APK of the merge commit; the expected times are **not measured**.
- Status: **not device tested**. JVM `HomeSnapshotLogicTest` 35/35 (6 new) run with kotlinc 2.0.21; `HomeScreen.kt` compiled by CI only.

### B-384 Sports Hub: no blocking channel jobs and no "no channel" text while the channel search runs (T-337)

- Expected: right after a cold start, while the sports channels are filtered and their word index is built, the Sports Hub rows ask for channels without starting a blocking job (the quick Overview builds, the guide scan and the search are not held back). In that time the hero, the "Live now", "Coming up" and Schedule rows and the Watch Live button show nothing where "No matching channel found" or "No channel" would stand. When the search is done, the play icons, channel counts, the hero button or the (true) "No channel" text show as before. A game with channels shows "N channels" as before. Sports channel lists in Live TV > Sport, the channel picker and the Archive page load as before (the wait for the filter runs on an IO thread).
- Marker: `if (matchPending(live)) { startFilter(live); return null }` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `CompositionLocalProvider(LocalMatchPending provides SportWatch.matchPending(live)) {` in `app/src/main/java/com/ipvio/stream/SportHub.kt`
- Marker: `else if (ChannelPendingLogic.showNone(chans.size, LocalMatchPending.current)) Row(` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `val order = withContext(Dispatchers.IO) {` in `app/src/main/java/com/ipvio/stream/SportArchive.kt`
- Test steps (Fire TV stick with the large playlist, **not device tested**): 1. Force stop the app, start it, open the Sports Hub at once: games appear within about 4 to 6 s, all of them. 2. While "Live now" and the play icons are still missing, no "No matching channel found" and no "No channel" is on screen. 3. After the channel search (about 10 to 15 s) the play icons and channel counts appear; a game with no channel then shows "No channel". 4. Open a game without a channel after that: "No matching channel found" shows. 5. Live TV > Sport row, the channel assignment on the Watch Live page and the Archive tab open and list the same channels as before. 6. Global search for a team in the first 10 s after the start: sport hits arrive (before: none after 10 s). 7. `perf-run.sh` with the debug APK of the merge commit: all games within about 4 to 6 s, filter and index below 7.9 s and 7.0 s.
- Status: **not device tested**. JVM test `ChannelPendingLogicTest` 4/4 run with kotlinc 2.0.21. `SportWatch.kt`, `SportHub.kt`, `SportUi.kt` compiled by CI only.


### B-386 Start timing lines in test builds (T-339)

- Expected: in the debug and bench builds the start writes timing lines to logcat (tag `StartPerf`): `onCreate-begin`, one summary of the init steps of `onCreate`, `first-composition-start`, `first-composition-applied`, `first-frame-drawn`, `stored-list-read`, `home-rows-shown`. The build for users writes nothing and behaves as before. No stored data and no behaviour change.
- Marker: `StartPerf.step("PlaylistStore.savedUrl (wait)")` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `StartPerf.event("first-frame-drawn")` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `private val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)` in `app/src/main/java/com/ipvio/stream/StartPerf.kt`
- Test steps (**not device tested**): 1. Install the bench APK, `adb logcat -c`, start the app cold, `adb logcat -d -s StartPerf:D`: the lines above appear once each. 2. Run `tools\device-test\t339-start-perf.cmd`: `SUMMARY.txt` holds three runs and a median. 3. In the release build (or any build of users) the tag has no lines. 4. The app starts and shows Home as before.
- Status: not device tested. JVM `StartPerfLogicTest` 7/7 (kotlinc), Compose and Android code unverified (no Gradle).

### B-387 "Keep screen awake while browsing" is on for everyone (T-339)

- Expected: Settings > General "Keep screen awake while browsing" (`keep_awake_browse`) is on on a new install. On an existing install it is switched on once at the first start of this version (every profile, once; marker key `keep_awake_browse_on_v1`). After that, a choice the user makes in Settings is kept (off stays off). The TV does not go to the screensaver while the app is open.
- Marker: `val awake = KeepAwakeDefaultLogic.resolve(` in `app/src/main/java/com/ipvio/stream/General.kt`
- Marker: `if (awake.writeNow) p.edit().putBoolean("keep_awake_browse", true)` in `app/src/main/java/com/ipvio/stream/General.kt`
- Test steps (**not device tested**): 1. Update over a build where the switch was off: after the first start the switch is on. 2. Switch it off, force stop, start: it stays off. 3. New install: on. 4. Another profile: on at its first start, then its own choice stays. 5. Leave the app on Home for the screensaver time of the TV: no screensaver.
- Status: not device tested. JVM `KeepAwakeDefaultLogicTest` 5/5 (kotlinc). A user who had switched it off on purpose is switched on once (maintainer decision, 18 Dec 2026).

### B-388 Main-thread stall log and frame statistics in test builds (T-340)

- Expected: in the debug and bench builds the main thread is timed: every main-looper message of 100 ms or more is written to logcat (tag `StartPerf`) as `stall at=... dur=... <handler and callback>`, and 30 s after the process start one line `frames first 30 s: total=... slow=... frozen=... p90=... p99=...`. The build for users writes nothing and installs no logger.
- Marker: `StallPerf.start()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `private val on: Boolean get() = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)` in `app/src/main/java/com/ipvio/stream/StallPerf.kt`
- Test steps (**not device tested**): 1. Bench APK, `adb shell setprop log.tag.StartPerf D`, `adb logcat -c`, cold start, wait 35 s, `adb logcat -d -s StartPerf:D`: one `frames first 30 s` line, and `stall` lines if the main thread blocked. 2. Run `tools\device-test\t340-main-thread-stalls.cmd`: `SUMMARY.txt` lists stalls and slow-frame % per run. 3. Release build: no `StartPerf` line.
- Status: not device tested. JVM `StallPerfLogicTest` 7/7 (kotlinc); Android code unverified (no Gradle).

### B-389 Live list preparation at background priority after the start (T-340)

- Expected: about 2.5 s after the list is there, Home prepares the Live TV genres, the quality bundles and the Sports Hub channel search in the background on the low-priority IO threads (`BgWork.io`), not at normal priority. Results, Live TV and Sports Hub content are the same as before.
- Marker: `withContext(BgWork.io) { runCatching { SportWatch.prewarm(live) } }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `runCatching { LiveGenre.split(live) }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (Fire TV stick with the large playlist, **not device tested**): 1. Cold start, press arrow keys on Home for 20 s: the screen follows the keys (compare janky % with `t340-main-thread-stalls.cmd -Keys`). 2. After 20 s open Live TV: genres, channel list and quality groups are as before. 3. Open the Sports Hub: games and channel hints appear as before. 4. Open Live TV within 5 s after the start: it opens (it may wait a little for the preparation).
- Status: not device tested. Gain **not measured**.
### B-390 Test extras of the launch intent are ignored when the system hands the intent back (T-341)

- Expected: in test builds the extras `autotest_home`, `autotest_sport`, `autotest_tab` act only on a new script start (`onCreate` of a new instance not started from history, or `onNewIntent`). Opening the app again from Recents or after the process was ended shows the start page, not the Sports Hub.
- Marker: `fun honourOnCreate(flags: Int, hasSavedState: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/AutoLogLogic.kt`
- Marker: `if (KeyTestLogic.honourOnCreate(intent.flags, savedInstanceState != null)) AutoTest.keyTestExtras(intent)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Test steps (**not device tested**): see `docs/tasks/T-341-test-extras-not-on-relaunch.md`.
- Status: not device tested. JVM `KeyTestHonourLogicTest` 4/4 (kotlinc).

### B-391 Test builds: light billboard background on Home (T-342a)

- Expected: release builds are unchanged (they never read `bb_mask2`). In a test build started with `--ei bb_mask2 16` (or the sweep `-Preset Light`), Home shows the picture of the focused title in a box at the top right (72 % of the width, 16:9) with a fade from the left and from the bottom; the rows lie on the plain theme background; a title change cuts to the new picture; no trailer plays under Home. A live channel shows its still, logo and muted preview in the same box. Title, meta line and description stay readable. Without the bit Home looks as before.
- Marker: `const val LIGHT_BACKDROP = 16` in `app/src/main/java/com/ipvio/stream/BillboardPerfLogic.kt`
- Marker: `internal fun LightBackdrop(item: Item?, modifier: Modifier, fade: (() -> Float)?, liveOn: Boolean)` in `app/src/main/java/com/ipvio/stream/LightBackdrop.kt`
- Marker: `BbSwitch.on2(BillboardBakeMask.LIGHT_BACKDROP)) LightBackdrop(` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Test steps (**not device tested**): see `docs/tasks/T-342-speed-programme.md`, T-342a "Test steps".
- Status: not device tested. JVM `BillboardPerfLogicTest` 24/24 (kotlinc).

### B-392 Test builds: timing line of a channel open (T-342b b1)

- Expected: release builds log nothing new (`ChannelOpenPerf` returns at once unless `TestBuildLogic.allowed`). In a test build (debug, bench) every open of a live channel writes one line with the tag `StartPerf` once the first picture shows: `channel-open from=<home|live|tab<N>> total=<ms> built=+a resolved=+b load=+c media=+d frame=+e` (`-` for a step not seen, `total=-` is never written). Playback is not changed in any way.
- Marker: `fun mark(stage: String)` in `app/src/main/java/com/ipvio/stream/ChannelOpenPerf.kt`
- Marker: `fun watch(player: ExoPlayer)` in `app/src/main/java/com/ipvio/stream/ChannelOpenPerf.kt`
- Marker: `class Trace(val source: String, okAt: Long)` in `app/src/main/java/com/ipvio/stream/ChannelOpenPerfLogic.kt`
- Marker: `ChannelOpenPerf.begin(NavState.tab)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `ChannelOpenPerf.mark(ChannelOpenPerfLogic.RESOLVED)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test builds only: `am start --activity-single-top --ei autotest_open <n>` opens the n-th live channel through the same `start` as OK (wraps around the list); a Home preview that shows a picture writes `preview-frame item=<id>` (tag `StartPerf`). Release builds ignore the extra and write nothing.
- Marker: `fun openIndex(n: Int, size: Int): Int` in `app/src/main/java/com/ipvio/stream/AutoLogLogic.kt`
- Marker: `KeyTestLogic.openIndex(AppNav.testOpenIndex, live.size)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `fun previewFrame(itemId: String)` in `app/src/main/java/com/ipvio/stream/ChannelOpenPerf.kt`
- Test steps (**not device tested**): see `docs/tasks/T-342b-timing-and-player-build.md`, "Test steps" (script `tools/device-test/t342b-channel-open.cmd`).
- Status: not device tested. JVM `ChannelOpenPerfLogicTest` and `PlayerHandoverLogicTest` (kotlinc).

### B-393 The main player is built by one function (T-342b b2)

- Expected: no change a user can see. Opening any stream (live, movie, episode, catch-up, recording) plays as before: same HTTP settings (redirects across http and https, 10 s connect, 15 s read), the playlist's User-Agent, the subtitle and audio delay renderers, the load control with the buffer values of `Mem.loadControl`, the live buffer (`tap://`), open-GOP HLS, MKV without Cues, the TS time splice for live, the retry policy, wake mode, and the frame rate switching that follows Settings > Player "automatic frame rate".
- Marker: `fun buildMainPlayer(ctx: Context): BuiltPlayer` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
- Marker: `class BuiltPlayer(` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
- Marker: `NonIdrHlsMediaSourceFactory(` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
- Marker: `PlayerSync.wrap(SoftAudio.factory(ctx))` in `app/src/main/java/com/ipvio/stream/PlayerBuild.kt`
- Marker: `val built = remember { PlayerHandover.obtain(ctx, req) }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**): see `docs/tasks/T-342b-timing-and-player-build.md`, "Test steps" (part B).
- Status: not device tested. Pure move; CI compiles it. Since b3/b4 `buildMainPlayer` also stores the fresh track selection and a settings signature in `BuiltPlayer` and `PlayerScreen` gets its player from `PlayerHandover.obtain` (B-394, B-395); the build itself is unchanged.

### B-394 Handover: the Home preview becomes the player on OK (T-342b b3)

- Expected: with the Home live preview on and a channel playing in it, OK on that same channel opens full screen with the picture still running (no black screen, no new connection), the sound starts within about a second, and the player screen shows no spinner and the right info banner. Not taken (opens as before, the preview is stopped first): other channel, preview not yet showing, preview failed, Stalker portal channel, catch-up, live buffer on (`LiveTimeshift.wanted`), a recording of that channel. Preview mode (before a take) keeps today's Home memory: no sound, no audio track, at most 720p and 4 Mbit/s, no frame rate switching, buffer of at most 8 s or 4 MB (tier 0) / 6 MB. After a take: volume 1, all tracks, no resolution cap, frame rate by "Adapt frame rate", audio and subtitle preferences as for any open, tunneling by the setting. Switch: constant `HANDOVER` in `PlayerHandoverSwitch` (release); test builds: `--ei ph_off 1` or `setprop debug.ipvio.ph_off 1`. With the switch off the Home preview is its own small player as before and OK stops it.
- Marker: `fun canTake(` in `app/src/main/java/com/ipvio/stream/PlayerHandoverLogic.kt`
- Marker: `fun afterTake(playbackState: Int, isPlaying: Boolean, playWhenReady: Boolean)` in `app/src/main/java/com/ipvio/stream/PlayerHandoverLogic.kt`
- Marker: `fun offer(item: Item, url: String): Boolean` in `app/src/main/java/com/ipvio/stream/PlayerHandover.kt`
- Marker: `private fun applyPreviewMode(ctx: Context, b: BuiltPlayer)` in `app/src/main/java/com/ipvio/stream/PlayerHandover.kt`
- Marker: `private fun undoPreviewMode(b: BuiltPlayer)` in `app/src/main/java/com/ipvio/stream/PlayerHandover.kt`
- Marker: `fun setPreview(on: Boolean, maxUs: Long, maxBytes: Long)` in `app/src/main/java/com/ipvio/stream/OnDemandLoadControl.kt`
- Marker: `if (!PlayerHandover.offer(item, url)) LivePreviewHub.stopNow()` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `PlayerHandoverLogic.afterTake(player.playbackState, player.isPlaying, player.playWhenReady)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (handEntry != null && PlayerHandover.isTaken(player)) return@onDispose` in `app/src/main/java/com/ipvio/stream/LivePreview.kt`
- Test steps (**not device tested**): OK on a channel that plays in the Home preview (picture keeps running, sound, no spinner, banner); OK before the preview started; OK on another channel than the previewing one; Stalker channel; live buffer on; recording running; tunneling on; Back and open again; frame rate switching on a 50 fps channel after a take; audio language after a take; weak device with the preview switched on (memory as before); compare with `t342b-channel-open.cmd -Compare` (`path=handover`). See `docs/tasks/T-342b-timing-and-player-build.md`.
- Status: timing measured on a Fire TV stick (12 of 12 handovers, median 234 ms against 2547 ms), but sound start, spinner, banner, audio language and frame rate after a handover are **not device tested** by eye. JVM `PlayerHandoverLogicTest` (kotlinc).

### B-395 Kept player after Back (T-342b b4) - switched OFF by default

- **Default OFF (18 Dec 2026):** constant `KEEP = false` in `PlayerHandoverSwitch`. The first device runs showed no gain (player build 13 to 26 ms). With the constant false the player is released on Back as before T-342b; the code stays for a later try. The rest of this entry describes the behaviour when the constant is true.
- Expected: after Back from a stream the player is stopped and kept (no connection, no picture); the next open of any stream uses it, so player build and start are skipped. Never two players hold a provider connection. The kept player is released when the app goes to the background, on low memory, before a second picture starts, after an error, when the player buffer plan, "Adapt frame rate" or the playlists' User-Agent rules changed since it was built, and it is never kept on a device with the 1 GB memory tier or while the app closes. A new Home preview uses the kept player instead of building one. A reused player behaves like a new one: audio and subtitle choice per title, playback speed 1x, volume 1, tunneling by the setting, live buffer and recording as before. Switch: constant `KEEP` in `PlayerHandoverSwitch`; test builds `--ei ph_off 2` (3 = both steps off). With the switch off the player is released on Back as before.
- Marker: `fun keep(ctx: Context, b: BuiltPlayer, hadError: Boolean, appVisible: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/PlayerHandover.kt`
- Marker: `fun keepAllowed(switchOn: Boolean, tier: Int, hadError: Boolean): Boolean` in `app/src/main/java/com/ipvio/stream/PlayerHandoverLogic.kt`
- Marker: `fun keptUsable(keptSignature: String?, nowSignature: String): Boolean` in `app/src/main/java/com/ipvio/stream/PlayerHandoverLogic.kt`
- Marker: `if (!PlayerHandover.keep(ctx, built, player.playerError != null, visible)) player.release()` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `PlayerHandover.releaseKept("stop")` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `PlayerHandover.releaseKept("trim")` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Marker: `PlayerHandover.releaseKept("second player")` in `app/src/main/java/com/ipvio/stream/DualView.kt`
- Test steps (**not device tested**): open a channel, Back, open another channel (second open `path=kept`, picture and sound normal, audio language and subtitles as set); open a movie, Back, open a movie (resume position, subtitles); a channel with 5.1 audio after a stereo one; speed 2x on a movie, Back, open a live channel (1x); app to the background and back (no kept player, next open normal); low memory (adb `am send-trim-memory`); 1 GB box (no kept player, `path=new`); change "Adapt frame rate" or the buffer mode, open again (new player); second picture (picture in picture) after Back; recording and live buffer after a kept player.
- Status: not device tested.

### B-396 Live 401 or 403 is retried a few times (#392)

- Expected: a live channel (not catch-up) that answers HTTP 401 or 403 is retried 4 times with pauses of 3, 5, 8 and 12 seconds (the loading circle shows first, "Connection lost - retry" appears from the third try). If the 4th try fails too, the error text and the source switch work as before. Movies, episodes and other HTTP codes keep their rules (401, 403, 404, 410, 451 are not retried there).
- Marker: `fun limitRetry(live: Boolean, status: Int, retries: Int): Boolean` in `app/src/main/java/com/ipvio/stream/LiveRecoverLogic.kt`
- Marker: `val limitTry = LiveRecoverLogic.limitRetry(liveNow, status, retries)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Test steps (**not device tested**): on an account with 1 connection, play a channel on a second device, then open a channel here (picture should start after the other device stops, within about 30 s, without a manual retry); wrong password (error text after about 30 s); a movie with a wrong password (error at once as before).
- Status: not device tested.

### B-406 Xtream: a reset of get.php loads the list through the API (T-355, issue #282)

- Expected: a login that loads through get.php (the address has a parameter besides username, password, type and output, or the API did not deliver first) and whose get.php resets before any part of the list arrives, loads through player_api.php if that works; later reloads use the API at once. A list that breaks off in the middle is retried and resumed as before. With the server unreachable the usual connection error shows.
- Marker: `fun apiAfterNoData(e: java.io.IOException, hasData: Boolean)` in `app/src/main/java/com/ipvio/stream/PlaylistLogic.kt`
- Marker: `if (!PlaylistLogic.apiAfterNoData(e, lastHasData)) throw e` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps: 1. Add a get.php address with one extra parameter whose get.php resets: the list loads; Diagnostics shows "get.php delivered nothing". 2. Reload: it loads through the API at once. 3. A normal login loads as before. 4. Back during a download: it stops, no API load starts. 5. Network off: the usual error, no hang.
