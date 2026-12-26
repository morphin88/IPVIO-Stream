# T-276 Smart categories: collections, Anime hub, Kids hub (PLAN, version 3)

GitHub issue: #466.

Status: **version 3 approved** (maintainer, 22 Dec 2026, with the recommendations D13 to D15). T-276a to T-276e are done in code (section 14),
T-276d is the first visible part. T-276f (Anime hub) and T-276g (Kids hub) are done in code. Next: T-276h.
Version 1 (approved 14 Dec 2026, decisions D1 to D10) is on branch `claude/serene-lamport-jxs5wk`; section 10 lists what
of it still holds.

Maintainer wishes of 22 Dec 2026, which this version follows:

1. Many more categories: 30 to 50.
2. **Only what an API really delivers.** A category that cannot be filtered well is left out completely. No hand-picked lists.
3. Anime hub and Kids hub in the sidebar. A hub looks like the Movies page, but holds only its own movies, series and categories.
4. Kids hub with an age setting (up to 6, 12 and so on).

## 1. Result in short

- **53 collections** pass the filter test (section 4), plus own categories inside the two hubs.
- **"Mind-bending" is left out.** It failed the test (section 5). "Psychological thrillers" and "Time travel and time loops"
  cover much of it with real TMDB data.
- No Horror hub: its nine sub-genres are collections.
- Opt-in, needs the user's own TMDB key, never changes the playlist.

## 2. Where categories come from

Large streaming services employ people who watch titles and tag them; software combines the tags into categories. That data
is not public. The nearest public source is TMDB, where volunteers add **keywords** to titles, next to genre, language,
country and year.

| Source | Use here |
|---|---|
| TMDB keywords and genres | Yes, the only source of the collections |
| TMDB age ratings | Yes, for the Kids hub |
| OMDb | No: only broad genres and the US rating, one title per request |
| MDBList, Trakt lists | No: lists of single users, can change or vanish. Users can already import lists themselves |

## 3. How it works: ask for the list, not for every title

TMDB lists all titles with a keyword (`/discover/movie`, `/discover/tv` with `with_keywords` and `with_genres`; comma = and,
pipe = or). One answer holds 20 titles. The app loads the best-known titles of each collection and compares the TMDB ids with
the playlist on the device.

- Cost depends on the number of collections, not on the playlist: at most 25 pages x 2 types x 60 lists, without the types a list does not have = **2,950 requests** (with the list lengths of 22 Dec 2026: 1,962),
  less in practice because short lists end earlier. One request per title would be up to 48,000 for 48,000 titles.
- First pass: 5 pages of every list (at most 570 requests), so all categories fill quickly. The rest follows in the background.
- Refresh after 30 days, spread out. New playlist titles need no request, only a comparison.
- TMDB id of a playlist title: `Item.tmdb` (T-076, many Xtream providers send it), else `MetaRepo.cached(item).tmdbId` from the
  genre detection. A title with neither is in no collection.
- Limit: 500 best-known titles per list and type. Very unknown titles can be missing.

## 4. The collections

**Test (22 Dec 2026):** every rule ran over a public TMDB extract of 4,803 well-known movies with their real keyword ids. The
best-known hits were read by hand. Raw keywords are often useless: "ghost" alone starts with The Lord of the Rings. The genre
condition fixes that. Limits of the test: movies only, data from about 2017, no series.

Condition = at least one of these genres. "not" = excluded genre. `*` = genres only, no keyword and no request needed.

| # | Collection | Keyword ids | Condition | Examples from the test |
|---|---|---|---|---|
| | **Horror** | | | |
| 1 | Slasher | 12339 | Horror | Scream, Halloween |
| 2 | Zombies | 12377 | Horror, Action, Comedy; not Animation | World War Z, 28 Days Later |
| 3 | Vampires and werewolves | 3133, 12564 | Horror, Fantasy, Action; not Family | Underworld, Blade |
| 4 | Haunted houses and ghosts | 3358, 162846 | Horror | The Conjuring, The Others |
| 5 | Possession and exorcism | 2626, 9712, 15001 | Horror | The Exorcist, Evil Dead |
| 6 | Found footage | 163053 | Horror, Thriller, Sci-Fi | Paranormal Activity, [REC] |
| 7 | Creature horror | 1299, 13031, 11100, 15097 | Horror | Jaws, The Mist |
| 8 | Horror comedies * | - | Horror and Comedy | Shaun of the Dead |
| 9 | Sci-fi horror * | - | Horror and Sci-Fi | Alien, The Thing |
| | **Crime and thriller** | | | |
| 10 | Psychological thrillers | 12565 | - | The Silence of the Lambs, The Number 23 |
| 11 | Serial killers | 10714 | Thriller, Crime, Horror | Se7en, Zodiac |
| 12 | Heists | 10051, 191845, 15363 | Crime, Thriller, Action | Ocean's Thirteen, Inside Man |
| 13 | Mafia and gangsters | 10391, 3149, 10291 | Crime | The Godfather, GoodFellas |
| 14 | Prison | 378 | Drama, Crime, Thriller; not Animation | The Shawshank Redemption |
| 15 | Spies | 470, 4289 | Action, Thriller; not Family | Skyfall, Mission: Impossible |
| 16 | Hitmen | 2708, 782 | Action, Thriller; not Family | The Equalizer, Wanted |
| 17 | Courtroom | 33519 | Drama, Thriller | 12 Angry Men, A Time to Kill |
| 18 | Film noir | 9807, 207268 | - | Sin City, Casablanca |
| | **Science fiction and fantasy** | | | |
| 19 | Time travel and time loops | 4379, 10854 | - | Back to the Future, Source Code |
| 20 | Dystopia | 4565 | Sci-Fi | The Hunger Games, The Matrix |
| 21 | After the apocalypse | 4458 | - | Mad Max: Fury Road, I Am Legend |
| 22 | Robots and AI | 310, 14544 | Sci-Fi | Ex Machina, I, Robot |
| 23 | Space | 9882, 3801 | Sci-Fi | Interstellar, The Martian |
| 24 | Aliens | 9951, 14909 | Sci-Fi | Alien, Men in Black |
| 25 | Cyberpunk and virtual worlds | 12190, 4563 | Sci-Fi | The Matrix, Blade Runner |
| 26 | Superheroes | 9715 | - | The Dark Knight, The Avengers |
| 27 | Dragons | 12554 | Fantasy, Adventure | The Hobbit, Eragon |
| 28 | Magic and witches | 2343, 616 | Fantasy | Harry Potter |
| 29 | Fairy tales | 3205 | - | Maleficent, Cinderella |
| 30 | Dinosaurs | 12616 | - | Jurassic Park |
| | **Action, sport, history** | | | |
| 31 | Martial arts | 779, 780, 10278 | Action; not Family | Kill Bill, Ninja Assassin |
| 32 | Car racing | 830, 9666 | Action, Drama; not Family, Sci-Fi | The Fast and the Furious |
| 33 | Sport | 6075 | Drama | Rush, Million Dollar Baby |
| 34 | World War II | 1956 | War, Drama, History; not Sci-Fi | Saving Private Ryan, Fury |
| 35 | Vietnam War | 2957 | War, Drama | Platoon |
| 36 | Ancient Rome | 5049, 1394 | - | Gladiator, Pompeii |
| 37 | Pirates | 12988 | Adventure | Pirates of the Caribbean |
| 38 | Disasters | 10617 | Action, Thriller, Drama | 2012, Twister |
| 39 | Action comedies * | - | Action and Comedy; not Animation, Family | 21 Jump Street, RED |
| | **True and adapted** | | | |
| 40 | Based on a true story | 9672 | - | 127 Hours, Apollo 13 |
| 41 | Biographies | 5565 | - | The Imitation Game |
| 42 | Video game adaptations | 41645 | - | Resident Evil, Warcraft |
| 43 | Young adult book adaptations | 246466 | - | The Maze Runner, Divergent |
| | **Comedy and feeling** | | | |
| 44 | Romantic comedies * | - | Romance and Comedy; not Animation | Crazy, Stupid, Love. |
| 45 | Dark comedies | 10123 | - | Carnage, A Serious Man |
| 46 | Parodies | 9755, 11931 | Comedy | Airplane!, Spaceballs |
| 47 | High school | 6270 | Comedy | Mean Girls, Superbad |
| 48 | Coming of age | 10683 | Drama, Comedy | Stand by Me, Boyhood |
| 49 | Road trips | 7312 | - | Little Miss Sunshine |
| 50 | Christmas | 207317 | Comedy, Family, Romance | Home Alone, Elf |
| 51 | Musicals | 4344 | - | Les Misérables, Grease |
| 52 | Dance | 1691 | not Animation | Step Up, Footloose |
| 53 | LGBTQ+ | 158718 | - | My Own Private Idaho |

Weaker but still useful: 14 (also lists Ocean's Eleven), 17 (also Good Will Hunting), 41 and 49. They stay only if the check
with current data confirms them. Number 10 had only 5 hits in the old extract; the TMDB page lists about 1,200 movies today,
among them Shutter Island, Memento and Gone Girl.

**Series:** TMDB has no Horror, Thriller or Romance genre for series and joins Sci-Fi with Fantasy (10765) and Action with
Adventure (10759). Each collection gets its own series rule. A collection whose series rule fails shows movies only.

**Quality gate (T-276c, with a real key):** for each collection and type the 30 best-known hits are read. At least 25 must fit,
otherwise the rule is tightened once and then dropped. A collection appears only with at least 8 titles in the playlist.

## 5. Tested and left out

| Category | Result |
|---|---|
| **Mind-bending** | Two rules from up to 20 keywords (memory loss, nonlinear timeline, plot twist, surrealism ...). Narrow rule: 2 of 21 typical titles found, and Hulk and Star Trek among the hits. Wide rule: 7 of 21, but also The Hunger Games and three Bourne movies. Not usable Tested again on live TMDB data in T-276c (22 Dec 2026) with plot twist, unreliable narrator, nonlinear timeline and surreal: 7 of 25 typical titles; Inception, Fight Club and Shutter Island are missing. |
| Revenge, Kidnapping, Conspiracy | Too broad: Inception as a kidnapping movie. Partly spoilers |
| Home invasion | Nightcrawler and The Fugitive among the first hits |
| Drug crime | Mostly the same titles as Mafia and Serial killers |
| Body horror, Samurai, Boxing | Four hits each in the test, usually an empty row |

## 6. The hubs

A hub is **the Movies page with a filter**: same big picture, rows, cards, focus and Back behaviour (`HomeScreen.kt`, branch
`1, 2 ->`). Differences:

- Movies **and** series, with a switch at the top: All, Movies, Series.
- Rows: Popular, Continue watching, My List, Recently watched, Recently added, Top rated, then the hub's categories.
- The "Categories" button shows **only the hub's categories**; "All" shows only the hub's titles.
- Every row uses only the hub's titles. Search stays global in this task.

Sidebar: "Anime" (id 14) and "Kids" (id 15) after Series, hidden until switched on, per profile.

For T-276f and T-276g: the rows are now `vodPage` in `HomeScreen.kt` (T-276e). The hubs still need their own lists for `VodPage`,
the area tabs and big picture candidates (today `tab in 1..2`), a scroll state per hub, and the row keys `hero14`, `top14`,
`hint14` (and `15`) in `BillboardLogic.HIDDEN_ROWS` and `CLASSIC_HIDDEN_ROWS`; without those the big preview covers the hub's picture.

### 6.1 Anime

Rule: Animation genre and (language `ja`, or JP as the **only** country, or on TMDB's list for keyword 210024 "anime"). JP next to
other countries does not count: Western cartoons drawn in Japan have that too (tightened in T-276a). Genre, language and
country are already on the device. This replaces the score of version 1, which put every Japanese live-action movie on the "To check" list.

Categories: Shounen (207826), Seinen (195668), Isekai (237451), Mecha (10046), Anime movies, and by genre: Action and
adventure, Fantasy and sci-fi, Comedy, Drama, Mystery, Family. The four keyword ids were found on TMDB pages with titles that
fit. Shoujo (206437), Slice of life (9914) and School (190116)
passed the check in T-276c and are in.

### 6.2 Kids

Rule: genre Kids, Family or Animation, **and** an age rating within the setting. Always out: Horror, adult animation (keyword
161919), and what `ParentalLogic.isAdult` recognises.

**Age setting: up to 0, 6, 12, 16.** Default 6.

- The rating comes from the user's country (`AgeRatingLogic.country`). The setting shows the matching name, FSK in Germany.
- No rating in that country: the US rating is converted (G and TV-G = 0, PG and TV-Y7 = 6, PG-13 and TV-PG = 12, R and
  TV-14 = 16). The mapping is a proposal (D14). Countries with other steps use the next stricter one.
- No rating at all: the title stays out. A switch "Show titles without an age rating" is off by default.
- If the profile has a PIN, a higher age needs the PIN.

Where ratings come from:

- **Movies:** TMDB can filter by rating (`certification_country`, `certification.lte`), so the reverse lookup works.
- **Series:** no such filter is documented. One details request per series, only for series with a matching genre, stored for 180 days.
- Movies the lookup missed are asked the same way. The dialog before the start shows the real number.

Categories: Animated movies, Animated series, Family movies, Talking animals (11477), Princesses and fairy tales (7376,
3205), Dragons, Dinosaurs, Superheroes, Christmas, Music, Anime for kids.

**Not a lock:** the hub only collects titles, the rest of the app stays open. The settings page says so and links to the
profile PIN.

## 7. Where collections appear

- Movies and Series > Categories: own groups next to the automatic genres.
- Movies and Series page: rows after the genre rows. Home: one block "Collections" with up to 5 rows that change daily.
- Settings > Genres & categories > tab "Smart categories" (changed in T-276d: the overview grid has no free place for a tile): main switch, one switch per collection and hub, age setting, progress, "Update now".
  Nothing is requested before the user agrees in a dialog that shows the number of requests.
- Title page: "Categories..." to add or remove a title by hand. This wins over every rule.

## 8. Technical design

New files: `SmartCatLogic.kt` (hub rules, ages, marks, comparison) and `CollectionRules.kt` (table of section 4), both without
Android imports; `SmartCatStore.kt` (`smartcat.db`, plain SQLite); `SmartCatFetch.kt` (loading through the `MetaRepo` request
gate, pauses during playback); `SmartCatSettings.kt` (new preferences file `ipvio_smartcat`, per profile); `SmartCatPage.kt`.

Tables in `smartcat.db`:

- `coll_title(coll, is_tv, tmdb_id, rank)` and `coll_state(coll, is_tv, version, pages, total, fetched_at)`
- `title_id(kind, merge_key, tmdb_id, flags)` for titles whose provider sends no id: **dropped in T-276c**. The genre detection
  already keeps the TMDB id per title key in its index (`MetaRepo.cached(item).tmdbId`), reliably since T-381
- `age(is_tv, tmdb_id, country, age, fetched_at)`

Changed in T-276b: the marks by hand are not a table here but the key `marks` in `ipvio_smartcat`. The backup covers preferences
files only (D3), and so the database holds no user data and can be deleted at any time.

| Changed file | Change |
|---|---|
| `HomeScreen.kt` | The Movies and Series branch moves into a function that takes its lists, **without a visible change**; the hubs call it with their own |
| `MenuLogic.kt`, `Sidebar.kt`, `MainActivity.kt` | Ids 14 and 15, shown like Discover (`DiscoverMenuLogic.entry`) |
| `Meta.kt`, `Store.kt` | A function for `/discover` pages that reports a failed request as failed; ids and flags after each detection batch |
| `HomeLayout.kt`, `HomeDb.kt`, `CategoriesScreen.kt`, `BrowseDb*.kt` | Home block, collection groups, database lists |
| `DetailScreen.kt`, `SettingsHub.kt`, `Backup.kt`, `Dict*.kt` | Marks, settings, backup key, texts in all languages |

The playlist database, the TMDB cache format, the player, playlist sources and EPG do not change.

## 9. Subtasks

| ID | Content | Depends on | Visible |
|---|---|---|---|
| T-276a (done in code) | `SmartCatLogic`, `CollectionRules`, JVM tests | - | no |
| T-276b (done in code) | `smartcat.db`, settings store, ADR 0012 | a | no |
| T-276c (done in code) | Quality gate with a real key (script for the maintainer), loading with consent, pause, continue | b, PR #468 | no |
| T-276d (done in code) | Collections in Categories, on Movies and Series, on Home; settings page | c | **yes** |
| T-276e (done in code) | Split of the Movies branch in `HomeScreen.kt`, no visible change | - | no |
| T-276f (done in code) | **Anime hub** | d, e | **yes** |
| T-276g (done in code) | **Kids hub** with age setting | f | **yes** |
| T-276h (done in code) | Marks on the title page, backup of the marks | d | yes |
| T-276i (done in code) | Hide hub titles from Movies, Series, search and Home (switch per hub, off by default) | f, g | yes |
| T-276j (setup line done; device measurement open) | Measurement on a large playlist, setup row | all | partly |

Each subtask: own branch from `dev`, own pull request, register and TESTING entries, CHANGELOG, device test steps.
T-276c waits for PR #468, which changes the same places in `Classifier.run` and `Meta.kt`.

## 10. Decisions

Still valid from version 1: D1 plain SQLite, D2 marks per profile, D3 marks in the backup, D4 meaning of "regular lists",
D5 setup row only with a key, D6 genre "Anime" stays, D7 an anime is not "Animation". Replaced: the anime score, D8, D9, D10.
Decided on 22 Dec 2026: hubs Anime and Kids, 30 to 50 categories, nothing that cannot be filtered, age setting.

| # | Question | Decision (approved 22 Dec 2026) |
|---|---|---|
| D13 | Default age in the Kids hub | 6 |
| D14 | Convert US ratings when the own country has none? | Yes, with the mapping in 6.2 |
| D15 | All 53 collections on at the start? | Yes; rows are limited, the full list is under Categories |

## 11. Risks

- **Old test data:** the ids are real, but the hits must be confirmed with current data and for series (T-276c).
- **Few TMDB ids:** M3U playlists depend on the genre detection. The settings page shows how many titles have an id.
- **Kids:** ratings can be missing or wrong. Hence "out when unknown", and the text that it is not a lock.
- **`HomeScreen.kt`** is large and sensitive (focus, big picture). Therefore the split is its own step without a visible change.
- **Existing users:** `BlockLayout` shows a new Home block to everyone with a stored layout, so it must be gated by the main
  switch, with a test. Same for an old stored menu order.
- **TMDB request limit** is unverified. Loading uses the existing gate and stops on repeated errors.
- **Translations:** about 75 category names plus settings texts in every UI language.

## 12. Acceptance criteria

- Main switch off: no request, no new entry, all lists as today.
- Every collection passed the quality gate; none is based on a hand-picked list.
- The Anime hub shows only anime, in every row, in "All" and in "Categories".
- The Kids hub shows no title above the chosen age and, by default, none without a rating, unless marked by hand.
- A failed request is not stored as "empty"; an interrupted load continues.
- Marks survive a playlist refresh, an app update and a restore.
- Movies, Series and Home look and behave as before the split (T-276e).

## 13. Documentation to update

`FEATURES.md`, `SETTINGS.md`, `ARCHITECTURE.md`, `adr/0012-...`, `BEHAVIOUR-REGISTER.md`, `TESTING.md`, `PRIVACY.md` (extra
TMDB requests), `CHANGELOG.md`, `TRANSLATION-QUEUE.md`. Open pull requests use register numbers up to B-448: take the next
free number when a subtask starts.

## 14. Test results

- Filter test of section 4 and 5 on 4,803 movies (planning).
- T-276a: `CollectionRulesTest` 7/7 and `SmartCatLogicTest` 19/19, run with kotlinc 2.2.10 outside Gradle. The 53 movie rules, read
  from the compiled code, give the same titles on the extract as in planning.
- T-276b: `SmartCatDbLogicTest` 7/7, `SmartCatPrefsLogicTest` 7/7 (kotlinc). The statements ran against a real SQLite 3.46 on a PC:
  load, refresh in place, shorter list, changed rule, ratings, prune, clear, rebuild. `SmartCatStore` and `SmartCatSettings` compile
  against the Android 7.0 classes, with stand-ins for `Profiles` and the Compose state.
- T-276c, quality gate on the live TMDB API (22 Dec 2026): page 1 of every list for movies and series, best-known titles read by
  eye, not by a second source. Four keywords no longer exist at TMDB (13142, 156786, 195402, 223438): replaced by gangster (3149),
  film noir (9807) and based on young adult novel (246466); prison works with 378 alone. Weak spots that stay: "Film noir" is
  mostly neo-noir thrillers, "Road trips" has a Harry Potter film, "Slashers" has only 15 series. Not checked: later pages,
  matches with a real playlist.
- T-276c, loader: `SmartCatFetchLogicTest` 6/6 (kotlinc). `SmartCatFetch.kt` and `MetaRepo.discoverPage`, taken from the source, ran on
  a PC with stand-ins for Android and a real SQLite: no request and no database without consent, a failed page is asked again, pause
  while playing, stop and continue, 404 skips one list, a refused key ends the pass. Live: 8 lists, 75 requests, 14 s.
  Age ratings for the Kids hub are not loaded yet: they come with T-276g, the only part that needs them.
- T-276d: matching in `SmartCatTitles.kt`, texts in `SmartCatTexts.kt` / `DictT276.kt` (16 languages, not checked by native speakers).
  Only the lists of the general collections are requested (at most 2,400 requests) while `SmartCatPrefsLogic.HUBS_READY` is false.
  **T-276f must ask the user again** before it loads the hub lists. The age setting and the hub switches come with the hubs.
  Large playlists (database mode): a title counts with the provider's TMDB id or one found by the genre detection; the settings page
  shows no number of recognised titles there.
- T-276e: old and new page code, both taken from the source text, ran with stand-ins for Compose on 7,680 combinations of filled and
  empty lists: same rows, keys, titles, focus targets and click results. `VodPageLogicTest` 4/4 (kotlinc). Recomposition and
  speed are not covered by this.
- T-276f: `AnimeHubLogic.kt`, `SmartCatTitles.anime`, the hub's `VodPage`. `HUBS_READY` is replaced by the stored consent
  `consentAnime`: the anime lists (at most 2,800 requests in total) are loaded only after that second question; the Kids lists stay
  unrequested (T-276g asks with its own key). The switch All / Movies / Series is three header buttons and is not stored. The hub's
  categories are a fixed list on the categories page: no provider source, no database paging and no Stalker loading by name.
  Gradle: 3,197 tests, 0 failed, 2 skipped; debug build. Not checked: any live TMDB request, device.
- Not run: Gradle, full Android compile, device. Not done: any request to the TMDB API, any check of series rules.
- T-276g: `KidsHubLogic.kt`, ratings loaded by `SmartCatFetch`, `SmartCatTitles.buildKids`, the hub's `VodPage`. **Deviation from 6.2:**
  no reverse lookup of movies with TMDB's certification filter; every suitable title gets one request for its ratings
  (`release_dates`, `content_ratings`). The filter could not be checked without a key, and a wrong filter would put
  unsuitable titles into the hub. It costs more requests; the dialog shows the counted number. Titles found by the genre
  detection later are asked at the next start of the app. Decided on 23 Dec 2026: one request per title stays, best-known titles
  first, movies and series in turn; TMDB's rated lists only if this is still too slow on a device. Build: 3,261+ unit tests, debug build. Not checked: live TMDB, device.
- T-276h: `SmartCatMarks.kt` (button "Categories" on the title page: hubs and general collections; the hubs' own categories cannot
  be marked), marks applied in `SmartCatTitles`, `ipvio_smartcat` in `Backup.NAMES` without the consent keys, `SmartCatMarksTest`.
  Because a restore leaves no consent, nothing of the smart categories is shown until the user switches them on again.
- T-276i: `HubHide.kt`. The viewer's own rows (continue watching, My List, recently watched, favorites) are not filtered, and nothing
  is hidden while the hub is off. Known gaps: previews and counts of provider categories in very large playlists can still
  include the titles; TV home screen recommendations, Discover and Boomer Mode are not filtered. Right after the start the
  titles can show for a moment until the rule is built.
- T-276j: setup line (a hint, not a switch, D5) in the Discover setup step. Measurement of the pure logic only, 100,000 synthetic
  titles on the build machine's JVM (best of 5): 56 lists of 500 ids matched 11 ms, one local list 5 ms, anime rule 2 ms, kids rule
  3 ms, order of the age requests 8 ms, 5,000 marks read 2 ms. A TV is many times slower, and the database reads, `MetaRepo`
  lookups and Compose are not included. Requests: at most 2,950 for all lists, plus one per title with the genre Kids, Family or
  Animation for the Kids hub (at 150 to 400 ms pause plus the request, 10,000 titles take about an hour or more; estimate).
  **Open:** measurement on a device with a large playlist.

