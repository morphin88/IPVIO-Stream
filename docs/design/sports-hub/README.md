# Sports Hub layout draft (T-262)

> **Superseded (December 2026):** the look described here is not current. [DESIGN.md](../../DESIGN.md) is the binding design system.

Static export of the layout draft the maintainer approved on 16 Dec 2026. It is the visual reference for
`docs/tasks/T-262-sports-hub-layout-PLAN.md`.

## How to view

- **PNG screenshots**: open them directly on GitHub.
- **HTML pages**: download the folder and open `overview.html` in any desktop browser. The tab bar links to the
  other pages. The pages load the fonts Outfit and Inter from Google Fonts; without a network they fall back to
  a system font.

| Screen | HTML | Screenshot |
|---|---|---|
| Overview (taller than a TV screen on purpose, to show the whole scroll content) | `overview.html` | `overview.png` |
| Live | `live.html` | `live.png` |
| Schedule | `schedule.html` | `schedule.png` |
| Archive (new tab, decision D5) | `archive.html` | `archive.png` |
| Leagues | `leagues.html` | `leagues.png` |
| Teams | `teams.html` | `teams.png` |
| Favorites | `favorites.html` | `favorites.png` |
| Channels | `channels.html` | `channels.png` |
| Team Match Center | `team-center.html` | `team-center.png` |
| Quick settings panel (opened from the button at the end of the tab bar) | `quick-settings.html` | `quick-settings.png` |
| Shared parts: tab bar with sport bar, sidebar | `part-tab-bar.html`, `part-sidebar.html` | – |

## What this draft is and is not

- **Layout only.** Colours, fonts, focus and spacing follow `docs/DESIGN.md`. The corner radius of buttons and
  chips (6 px, no pill shapes) is a maintainer request and conflicts with DESIGN.md: see decision D1 in the plan.
- **Scale:** 1280 × 720 px = TV 960 × 540 dp × 1.33. Divide pixel values by 1.33 to get dp or sp.
- **Focus:** on every screen one element is shown in the focused state (white fill with dark ink, or a white
  border on cards). It marks where focus lands, nothing else.
- **Sample data:** teams, scores, times, channels and counts are invented. Crests are text placeholders; the app
  uses its real logos (`LogoTile`).
- **Labels:** the texts are the English labels from the dictionaries. New labels that do not exist yet in the app
  must be added to all UI languages during implementation.
- The pages are hand-made HTML, not generated from the app. If the plan and the draft disagree, the plan wins.
