# T-275i: Discover picker, actions and layout (redesign)

- **Status:** implemented in the working tree, **not committed**, **not device tested**, no Gradle run (no Android SDK here).
- **Parent:** T-275 (Discover), follows T-275f (picker and results), T-275g (intro).

## Goal
From the first device test: the picker had no genre choice (moods only), "More like this" left the screen unchanged
(spinner replaced the cards, no similar titles found, cards kept), the actions acted on the title in the billboard
(only the first card changed), and the row of suggestions had no label.

## Decisions (maintainer, approved)
1. Genre detection is not started from Discover. It normally ran before; no button was added.
2. Genre choice uses fixed TMDB ids (movie and series ids, see `DiscoverLogic.GenreChoice`).
3. Full layout critique and redesign of the Discover screen.

## Changed files
- `DiscoverLogic.kt`: `GenreChoice` (11 genres, TMDB movie and series ids), `Request.genre`, `genreMatches`, filter in `rank`.
- `DiscoverScreenLogic.kt`: `Choice.genre` (optional 4th part of the stored `last` value; a 3-part value still reads), 4 steps
  (Genre, Mood, Time, Type), `widen` drops the genre last (`WIDEN_GENRE`), `genreNeighbours` (fallback for "More like this"),
  `genreText`, `ACTION_HINT`, `SUGGESTIONS`.
- `DiscoverScreen.kt`: genre row first, mood second; cards stay while busy; the spinner only when there are no cards; "More like this"
  uses the genre fallback; a genre filter applies to browse requests only; secondary actions as small pills, Play stays primary;
  hint line and "Suggestions" heading.
- `DictT275.kt`: 3 new keys (Genre, Show all genres, The actions apply to the large title above.) in all 16 language columns.
  Genre names reuse existing dictionary rows.
- Tests: `DiscoverScreenLogicTest` (steps 4, 29 new texts), new `DiscoverGenreTest` (genre match, round trip, widen, neighbours, labels).
- Docs: `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-360.

## Storage
`ipvio_discover`, key `last`: values with a fourth part (genre) are new. Older 3-part values still read. No key renamed.

## Checks
- Brace and parenthesis balance of changed Kotlin files: OK.
- `behaviour-check.sh`: 1159 markers, 2 missing in `SettingsTabs.kt`, a file this change does not touch (pre-existing).
- `ui-check.sh`: 0 entries over baseline.
- `english-check.sh`: not run (base ref `origin/main` missing here).
- JVM tests: **not run** (no Gradle/Android SDK in this container). Expected to be run in CI and by the maintainer.

## Open / known limits
- Series have no TMDB genre id for Romance, Horror and Thriller; such a genre finds no series (documented in code).
- The visual redesign is **unverified on a device**; the layout changes are as described above, not screenshotted.
- "More like this" fallback uses only the pool's genre tags (no extra network calls).

## Test steps (maintainer, Fire TV)
1. Discover on, TMDB key, choose Genre "Comedy", Mood "Surprise me", Time "Any", Type "Series": results are series with a comedy id only.
2. Choose Genre "Any": results come from all genres (as before).
3. "More like this" on a card: cards stay visible while loading; the focus stays on the pressed pill; the list changes or shows "No similar titles in your playlist".
4. "Not interested" and "Next" act on the large title (the hint line says so); the card row updates.
5. Fewer than five results: the widen pill offers "Show any length", "Show movies and series", then "Show all genres".
6. Older install with a stored choice: the picker shows the stored mood and time; the genre row shows "Any".
