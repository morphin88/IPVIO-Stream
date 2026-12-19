# T-321 Sports Hub: device test list (B-366 to B-374)

One list for the maintainer. Source: the test steps of the register entries `docs/BEHAVIOUR-REGISTER.md` B-366 to B-374 (T-321a to T-321i), in tab order, plus the checks of the final pass (T-321j). **Nothing here has been run: no Gradle build, no device or emulator was available in any session of the chain.** Mark each step in the table at the end.

## Before you start
- Build `claude/t-321j-final-r2` in Android Studio and install it on a Fire TV or Android TV (1080p) and, for the touch steps, on a phone or tablet.
- Playlist with sports channels and, for Archive, catch-up. A German UI first, then one run in English and one in Dutch (new texts: B-373 step 7).
- Reference images: `docs/design/sports-hub/<screen>.png` and the real-app screenshots in `docs/design/sports-hub/real-app-2026-12-17/`. Send a screenshot of any screen that does not match.
- Order below: A shared bars, B Live, C Schedule, D Overview, E Archive, F Leagues and Teams, G Favorites and Channels, H Quick settings, I Team Center, J final pass.

## A. B-366: Sports Hub shared bars after the draft: transparent tab bar with underline, rectangular sport chips with counts, square quick settings button (T-321b)

_Setup: Fire TV, **not device tested**_

- [ ] A1. Open the Sports Hub on Live: no filled bar, every tab has an icon, "Live" has an accent underline.
- [ ] A2. Move Right along the tabs: the tab with the cursor is white with dark text, no underline on it; the quick settings button at the end is a square, the last Right lands on it, OK opens the panel, Back closes it.
- [ ] A3. Down from a tab: the cursor lands on the chosen chip ("All" at first).
- [ ] A4. Chips: the chosen one has a green outline, the number follows the name in grey; a sport with no games has no chip. Choose another sport: the outline moves.
- [ ] A5. Channels tab with many sports: the chip row ends in a fade before "Favorites only", no half chip.
- [ ] A6. "Favorites only" on: green outline, star filled; the numbers change.
- [ ] A7. Compare with `docs/design/sports-hub/live.png` (tab bar and chip row).
- [ ] A8. Hide a tab in Settings > Sports Hub: the bar still fits.
- [ ] A9. Phone: tabs and chips can be tapped, the bar is at least 48 dp high.
- [ ] A10. Large font setting: the chips grow, nothing overlaps the button.

## B. B-367: Sports Hub Live after the draft: heading, card rows, readable cricket scores, channel count, key hints (T-321a)

_Setup: Fire TV, **not device tested**_

- [ ] B1. Open Sports Hub > Live with cricket games running: heading "Live games" and the count on the left, the dropdown on the right.
- [ ] B2. Every row has a faint card background; no row is taller than the others unless it has a long score.
- [ ] B3. Cricket row: the middle shows "vs", the scores sit under the team names, nothing wraps to three lines.
- [ ] B4. A football game: "2 : 0" in the middle, a green minute badge.
- [ ] B5. A game with a channel: green play mark and "2 channels" or "1 channel"; without: grey "No channel".
- [ ] B6. A long status (cricket day text): badge shows "LIVE", the text sits under the competition name.
- [ ] B7. Move the cursor down the list: the row turns white with dark text and crest, the badge and channel text turn dark too.
- [ ] B8. OK on a row with a channel starts it; OK on a row without opens the Match Center; Back returns to the same row.
- [ ] B9. Hold OK on a row: the Match Center opens.
- [ ] B10. Right from the chips to "Favorites only", Down: the dropdown is reached; OK opens the list, a pick filters the rows and the count. From the first row Up must reach the dropdown or the chips.
- [ ] B11. Hint line at the foot of the screen; not shown on a phone.
- [ ] B12. Compare with `docs/design/sports-hub/live.png` and the real screenshot of 17 Dec
- [ ] B2026.
- [ ] B13. A phone: rows are at least 48 dp high, a long press opens the Match Center.

## C. B-368: Sports Hub Schedule after the draft: two-line day chips, heading "Today – Saturday", card rows, one first column, key hints (T-321c)

_Setup: Fire TV, **not device tested**_

- [ ] C1. Open Sports Hub > Schedule: the day chips have two lines, Today is outlined in green, the heading reads "Today – <weekday>, <date>" with no count.
- [ ] C2. Pick Tomorrow, then a weekday chip: the heading changes ("Tomorrow – ...", then only the date); leave the tab and come back: same day (B-353).
- [ ] C3. The calendar button opens the list of days; pick one 10 days ahead: it gets its own chip.
- [ ] C4. Every row is a card; the first column of a not-yet-started game is the time, of a running game a green badge, of a finished game "Finished" in grey, never a cut word like "Cent..." and never plain text like "Kuwait won by".
- [ ] C5. A finished cricket game: badge "FT", the result text small under the competition name, the scores under the team names, no row wraps to three lines.
- [ ] C6. A game with channels: green "2 channels"; without: grey "No channel".
- [ ] C7. OK on any row, also a running game with a channel, opens the Match Center; Back returns to the same row (B-249).
- [ ] C8. Menu on a game that has not started: toast "Reminder set" and a bell in the row; again: removed (B-356).
- [ ] C9. The foot shows "OK: Match Center | Menu: Remind me" on TV and nothing on a phone.
- [ ] C10. Down from the sport bar reaches the day chips, Down again the first row; Right moves along the day chips and the calendar button.
- [ ] C11. 12-hour clock (Settings): the time still fits the first column.
- [ ] C12. "Hide results" on: finished games show "– : –" (B-357).

## D. B-369: Sports Hub Overview after the draft: two-sided hero, "Your games today" beside it, card grids, league tiles, rows, headings with a button each (T-321d)

_Setup: Fire TV, **not device tested**_

- [ ] D1. Open Sports Hub > Overview: the featured game fills the left, "Your games today" the right, both the same height; the heading of "Your games today" is not in a separate box.
- [ ] D2. Hero: status and competition on one line; a very long competition title ends with "..." before the edge; the names are left, the crests and the score right; "Watch live" is green, "Match Center" is a glass button.
- [ ] D3. A cricket game as the featured game: "vs" between the crests, both scores under them, no text wraps.
- [ ] D4. A game without a channel: the hint replaces "Watch live", the venue replaces the channel line.
- [ ] D5. "Your games today" with no favourite game: one muted line under the heading; "All" opens Favorites.
- [ ] D6. "Live now": the number next to the heading equals the number on the Live tab (same sport choice); cards have equal height, a cricket card shows "240/4" without overs; "Show all" opens Live.
- [ ] D7. "Popular leagues": the tiles are 4 per row and fit the screen, no logo overlaps a text, no letters show behind a logo; with a running game the live part is red; OK opens the League Center, Back returns to the same tile (B-249).
- [ ] D8. "Coming up": three rows with the same columns; "2 channels" green, a game without a channel shows grey "No channel"; OK opens the Match Center.
- [ ] D9. "Today's results": cards with names and score; a cricket result has the score on a second line; "Watch in the archive" opens Archive.
- [ ] D10. "Hide results" on (Quick settings): the finished-game cards show "– : –".
- [ ] D11. Focus: Down from the sport bar reaches the hero buttons (Right goes to "All" and the first row of "Your games today"), Down again the "Live now" heading button, the cards, and so on; Back from a game returns to the same card or row.
- [ ] D12. Choose Football in the sport bar: the page keeps its layout and does not flash empty.

## E. B-370: Sports Hub Archive after the draft: day chips, "Hide results" switch, card rows with capitals badge, search spinner, two-part hint line (T-321e)

_Setup: Fire TV, playlist with catch-up, **not device tested**_

- [ ] E1. Open Sports Hub > Archive: day chips are rectangles, today has a green outline; at the right "Hide results" with a switch (off: knob left).
- [ ] E2. OK on "Hide results": the switch turns green with the knob at the right, every score reads "– : –"; a cricket game has NO score under the team names. OK again: scores are back, the cricket score is under the names.
- [ ] E3. The badge reads ARCHIVE (capitals) in every row, dark on the white row under the cursor.
- [ ] E4. Move down the rows: the row under the cursor is white with dark ink and grows slightly; no text is white on white.
- [ ] E5. While the search runs: spinner and "Searching the archive ..." under the rows.
- [ ] E6. The foot shows two hint parts with a thin line between them and is not on the screen edge.
- [ ] E7. Choose Yesterday: the list changes; OK on a row plays the show from its start; Back returns to Archive.
- [ ] E8. A game with a long competition name: ends with "..." and does not push the teams.
- [ ] E9. A phone/tablet: no hint line; a tap plays the show.

## F. B-371: Sports Hub Leagues and Teams after the draft: crest tiles, wrapping chips, table with dropdown on the heading line, full-width search (T-321f)

_Setup: Fire TV, **not device tested**_

- [ ] F1. Open Sports Hub > Leagues, sport Football: 4 tiles per row, every tile has a round crest with the logo and the name below; no dark letters behind a logo (Premier League, Champions League, LaLiga). A favourite league has the star badge.
- [ ] F2. Move the cursor onto a tile in the left column: white frame, slight zoom, the frame is not cut at the screen edge.
- [ ] F3. "Other competitions": the chips wrap into lines, nothing is cut at the right edge; OK opens the League Center; Back returns to the same chip.
- [ ] F4. Right half: "Table" at the left, the dropdown with the league name at the right on the same line; open it, pick another league: the table changes.
- [ ] F5. Table: header muted, rows striped, the points column bold, the row under the cursor white; a league with six columns (Premier League) keeps the team names readable ("Bournemouth", "Nottm Forest" may end with "...").
- [ ] F6. A sport with conferences (NBA): the conference names are small headings.
- [ ] F7. OK on a row opens the Team Center, Back returns to the row.
- [ ] F8. "Favorites only" and a sport with no top leagues: no "Popular leagues" heading, the chips start at the top.
- [ ] F9. Open Teams: search field over the full width with a magnifier, the dropdown at the right; OK in the field, type part of a name (also with the phone keyboard): the grid is filtered, "My teams" is hidden while typing.
- [ ] F10. A user with favourite teams: "My teams" grid first, then the league name heading and the grid; without favourite teams: no heading at all.
- [ ] F11. Names of two lines ("Borussia Monchengladbach") do not push the grid out of line; OK on a tile opens the Team Center, Back returns to the tile.
- [ ] F12. Touch: tiles and chips are reachable and at least 48 dp high.

## G. B-372: Sports Hub Favorites and Channels after the draft: team cards with the add tile, game rows, channel tiles, broadcast rows (T-321g)

_Setup: Fire TV, **not device tested**_

- [ ] G1. Open Sports Hub > Favorites with at least two favourite teams: heading "My teams", three cards and the dashed "Add" tile fill the width; with five or more teams the line "3 of 5 · Right: more" follows the heading.
- [ ] G2. Move onto a card: white frame, slight zoom, the frame is not cut at the left edge; Right scrolls to the other cards, the "Add" tile ends the row and opens Teams.
- [ ] G3. A card shows crest, name, position and league, five form squares (hidden with "Hide results"), and LIVE with the score or the next game.
- [ ] G4. Choose Competitions, Players, Sports at the right of the heading: tiles 6 per row, the last cell is "Add"; OK on a sport tile adds or removes it (star badge).
- [ ] G5. Below: next games as cards with the channel count in light green; OK opens the Match Center; Back returns to the same row.
- [ ] G6. A user without favourites: the empty state as before.
- [ ] G7. Open Channels: heading and the button "All sports channels" on one line (OK opens the earlier page, Back returns); 4 tiles per row, the progress line at the foot, OK plays the channel.
- [ ] G8. Upcoming broadcasts: every row is a card with a gap; a show of tomorrow has the day under the time; Menu key or long OK sets and removes the reminder (bell turns green and grey).
- [ ] G9. Choose a sport and "Favorites only": both parts follow; with many sports the chip row ends in a fade, not in a half chip.
- [ ] G10. Touch: tiles and rows are at least 48 dp high; long press on a broadcast row sets the reminder.

## H. B-373: Sports Hub quick settings panel after the draft: narrower panel, stronger shade, compact rows with description lines and NEW badges (T-321h)

_Setup: Fire TV, **not device tested**_

- [ ] H1. Open the quick settings button at the end of the tab bar: the panel is about a third of the screen wide, the hub behind it is clearly dark, the first row ("Alerts for games of your teams") is white with dark ink and only slightly larger than the others.
- [ ] H2. All seven rows fit without scrolling on a 1080p screen (or scroll with Down); each has a title and a muted line under it except the last.
- [ ] H3. "Reminder for games you marked" and "Hide results" show the gold "NEW" badge after the title; no other row does.
- [ ] H4. Switch rows: OK flips the switch (knob and colour change, nothing else moves); with the cursor on an off switch the track and knob are still visible on the white row.
- [ ] H5. Delay, Score overlay, Start area: the value stands at the right in green (score overlay "Off" in grey), OK opens the list below the row, picking a value closes the list and changes the value; the Settings page shows the same values.
- [ ] H6. Back closes the panel; the score overlay example is shown while it is open (a corner on the left is easier to see, the panel covers the right side).
- [ ] H7. Switch the app language (for example Dutch): titles, description lines and the badge are translated.
- [ ] H8. A long German title (for example "Reminder for games you marked" in a narrow translation) wraps to two lines and the badge stays next to it.

## I. B-374: Sports Hub Team Center after the draft: header with crest, "Follow" button, underline tabs, facts boxes with form strip, latest results with W / D / L (T-321i)

_Setup: Fire TV, **not device tested**_

- [ ] I1. Open Sports Hub > Teams, a football team with data (for example a Bundesliga club): the Back button is alone on the top row; crest, name, the line "Bundesliga | 4th | <stadium>" and "Follow" at the right.
- [ ] I2. Right and Left on the tabs: the underline follows the chosen tab; the tab under the cursor is white.
- [ ] I3. Down from the tabs: focus goes into the Overview (the box "Next game" first); OK on it opens that game.
- [ ] I4. The four boxes have the same height; the record numbers are green, white, red; the form squares show the last five games with the newest at the right.
- [ ] I5. "Latest results": date, teams, score, square; OK opens the game; "Show all" opens the Results tab with the same rows.
- [ ] I6. Switch "Hide results" on: the rows show "– : –" and no square.
- [ ] I7. "Follow" toggles the favourite (star turns gold, text "Favorite") and the team appears in Favorites.
- [ ] I8. A basketball or hockey team: two record numbers (green, red), label "Record W · L".
- [ ] I9. A team with no ESPN data: the message with "Try again" still shows, the header still shows the name.
- [ ] I10. Back returns to the page before. Not checked: row heights with a large font, the crest on a transparent logo, long team names, the focus path from the tabs into the first box.

## J. T-321j final pass (focus and consistency)
- [ ] J1. Team Center, Down from the tabs, then Up: the cursor goes back to the chosen tab; opening the page puts the cursor on the first tab (not on the Back button). (Fixed in T-321j: the first tab had two focus requesters.)
- [ ] J2. On every tab press Down from the chosen tab: the cursor lands on the chosen sport chip (Live: Down from "Favorites only" reaches the competition dropdown; Archive: the day row; Schedule: the day chips).
- [ ] J3. From any list or grid press Up until the tab bar: the cursor lands on the chosen tab, not on a neighbour.
- [ ] J4. Open Match Center, League Center, Team Center, Back: the cursor is on the card, row or tile you came from (all tabs).
- [ ] J5. Quick settings: open (cursor on the first row), change a switch, Back: the cursor is on the quick settings button.
- [ ] J6. One run through all eight tabs with a remote only, no touch: no tab leaves the cursor on a hidden or cut element.
- [ ] J7. Same sport chip and "Favorites only" on every tab: the numbers in the chips agree where they should (Live count equals the Overview "Live now" number).

## Result table
| Part | Passed | Failed / notes |
|---|---|---|

| A | | |
| B | | |
| C | | |
| D | | |
| E | | |
| F | | |
| G | | |
| H | | |
| I | | |
| J | | |
