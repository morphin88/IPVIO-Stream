# T-321 Sports Hub redo: one screen per session (chain)

Status: **chain finished with T-321j (17 Dec 2026), all in code, not built, not device tested.** Device list: `T-321-device-test-list.md`. Base: branch `claude/pensive-feynman-4k6z11` (contains the T-262 Sports Hub). Predecessor handoff:
`docs/tasks/HANDOFF-T-262-sports-hub-redo.md` (on `claude/relaxed-fermi-dslro4`). Reason: the maintainer says the T-262 result does not look like the draft.

## Reference
`docs/design/sports-hub/<screen>.png` and `.html` (also the artifact "Sports Hub layout draft"). 1280 x 720 px = 960 x 540 dp, divide px by 1.33.
The plan `T-262-sports-hub-layout-PLAN.md` wins over the draft where they disagree.

## Rules for every session in the chain
1. Read `CLAUDE.md`, this file, `docs/tasks/WORK_STATE.md` (top entries). Open the PNG of your screen with the Read tool and read its HTML for sizes, order and labels.
2. Use the skill `/impeccable` (polish and critique the finished screen against the PNG) and `/ui-system` (DS tokens, `ui-check.sh`).
3. Compare the PNG with the Compose code of the screen, list every difference (layout, sizes, order, labels, colours, focus state), close them. Hub-only changes: do NOT change shared components app-wide. Draft D1 (6 px corners, no pills) is applied through hub-local parameters or `DS.RadiusCard` (6 dp); an app-wide radius change is a separate decision of the maintainer.
4. New texts: German key plus 16 languages (`DictT321*.kt`, register in `Lang.kt`, test like `DictT262hTest`). Pure logic in `*Logic.kt` with JUnit tests. Protected keys and files unchanged (CLAUDE.md section 5).
5. Not possible here: Gradle, device. Say so. The maintainer sends a screenshot of the real app per screen; a session that gets one compares against it first.
6. Finish with: register entry (B-366 onwards), TESTING, CHANGELOG, task file `T-321<letter>-<screen>.md`, WORK_STATE entry, behaviour-check, protected-check, english-check, ui-check. Commit, push to the branch of the session.
7. **Hand-over:** the last step of the session is to start the next session of the chain (`create_session`, from the branch just pushed, prompt = this file plus "do task T-321<next>") and to say so to the maintainer. The approvals of the maintainer (this chain, hub-only changes, new texts, no PR, no push to `main` or `dev`) must be copied into the first prompt of the next session, because cross-session messages are not accepted as approval.

## Chain (order = priority)
| Task | Screen | Draft | Known gaps (from the T-262 hand-off and a first look) |
|---|---|---|---|
| T-321a | Live | live.png | Title "Live games" large (Outfit 34 px) with red dot and count on the left, competition dropdown right on the same line; rows: green minute badge with 6 px border, "2 channels" / "no channel" in green, no pills; key hint line (OK: start channel, Long OK: Match Center, Menu: Remind me, Favorite) |
| T-321b | Shared tab bar and sport bar | part-tab-bar.html | tab bar with icons and underline, chips with counts, "Favorites only" button, quick settings button; 6 px corners |
| T-321c | Schedule | schedule.png | two-line day chips, green channel count, heading "Today – Saturday", key hints, OK opens the Match Center |
| T-321d | Overview | overview.png | done in code (r2), see `T-321d-overview.md`; not device tested |
| T-321e | Archive | archive.png | done in code (r2), see `T-321e-archive.md`; not device tested |
| T-321f | Leagues, Teams | leagues.png, teams.png | |
| T-321g | Favorites, Channels | favorites.png, channels.png | |
| T-321h | Quick settings panel | quick-settings.png | NEW badges, description lines under select rows, panel width and dim, reminder selection |
| T-321i | Team Match Center | team-center.png | |
| T-321j | Final pass | all | `/impeccable` over the whole hub, focus path check by reading, update docs |

## Open decisions for the maintainer
- D1 radius app-wide (6 px, no pills): not applied; hub-only for now.
- Reminder: **decided by the maintainer on 17 Dec 2026: keep the switch** (no "15 min before" selection, no storage change).

## Real app screenshots (maintainer, 17 Dec 2026, 1920 x 1080, German UI, build of `claude/pensive-feynman-4k6z11` before T-321a to c)
Files: `docs/design/sports-hub/real-app-2026-12-17/<screen>.png`. Every session compares its screen with the PNG of the draft AND this screenshot. The screenshots are 1.5 x the draft scale (1920 px = 960 dp x 2).

Differences seen on all screens (shared parts, T-321b):
- Tab bar: the active tab is a light filled pill; the draft has a transparent bar with a green underline. Icons and spacing differ.
- Sport chips and buttons are rounded pills with a border; the draft has 6 px rectangles, the active chip with a green outline and green text.
- Quick settings button is a bordered pill in the real app; the draft has a small square button.

Per screen:
- **Overview:** hero panel has centred, cramped text and a long competition title that runs to the edge; the draft has a clear two-sided layout. The "Heute für dich" box sits detached at the top right. Cards of "Jetzt live" have a line of competition, then LIVE and status, then two team lines with scores: dense, no spacing hierarchy. "Beliebte Ligen" tiles are cut by the screen edge with logos that overlap (text behind the logo).
- **Live:** rows have no card background; score column is far too narrow so cricket scores wrap to 2 to 3 lines and the row height jumps; the status text is cut ("Start..."); "Kein Sender" repeated in every row, no channel count; competition column truncated ("CSA 3-Day Series Di..."). No heading "Live games", the count is a small "Jetzt live · 19". Long scores need a rule (shorten or second line below the teams).
- **Schedule:** two chip rows plus a heading with count; the draft has the day chips in two lines and the heading "Today – ...". The first column mixes the LIVE badge with a clipped status ("Cent...") and plain text ("Kuwait won by"): inconsistent. Same cricket score wrapping as Live.
- **Archive:** empty area below two rows; "Archive" badge in each row is green outlined (fine); "Search in archive ..." has no spinner; key hint line sits at the very bottom edge.
- **Leagues:** left tiles show the logo cut or overlapped by dark text ("CHA", "PRE" behind the logo) for Premier League, Champions League, LaLiga, NBA; table on the right is fine but the header "Tabelle" and the dropdown look detached.
- **Teams:** search field is large and the competition dropdown sits beside it; cards are fine but the first line spacing differs from the draft.
- **Favorites:** empty state works; draft shows no big dashed boxes, check the draft first.
- **Channels:** no row separation between the "Upcoming broadcasts" rows, title "Sportsender jetzt" and button "Alle Sportsender" are fine; the sport chip row is cut by the "Nur Favoriten" button ("C...").
- **Quick settings:** panel is wide (about 40 percent), the first row is focused white and very large; description lines exist already here (they are there in the real app, the T-262h gap list was outdated); the panel title is very large (Outfit about 28 sp).

## Restart (17 Dec 2026, after the screenshots)
The first run (branches `claude/t-321a-live`, `t-321b-*`, `t-321c-*`, built from the draft only) was stopped by the maintainer. Those branches are not merged; a session may read them for ideas but must check every change against the PNG of the draft and the real screenshot. New order: **T-321b (shared tab bar, sport bar, chips, quick settings button) first**, then T-321a Live, then c, d, e, f, g, h, i, j. Branch per session: `claude/t-321<letter>-<name>-r2`, each started from the branch of the session before it.

Chain ends after T-321h; i and j are not started. (Maintainer instruction relayed 17 Dec 2026: T-321h ends with the final report to the maintainer. Planned order: b, a, c, d, e, f, g, h.)
