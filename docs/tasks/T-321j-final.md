# T-321j: Sports Hub final pass (chain T-321, last task)

- **Status:** done in code, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321j-final-r2` (from `claude/t-321i-team-center-r2`). The chain ends here.
- **Goal:** `/impeccable` over the whole hub (hub-only, no new colours or radii), focus path check by reading, docs consistency, one device test list.
- **Affected files:** `SportTeam.kt` (`TeamTabs`: one focus requester on tab 0), `SportBar.kt` (`HubChip`: unused variable removed), docs only otherwise.
- **Device test list:** `docs/tasks/T-321-device-test-list.md` (104 steps, B-366 to B-374 plus part J).

## 1. /impeccable critique
The skill ran as a single review (native platform: Assessment A only; the detector reads web markup and was not used). Source of truth: the draft PNGs, the real-app screenshots, `docs/DESIGN.md`. Nothing was rendered: no build exists.

| # | Area | Finding | Decision |
|---|---|---|---|
| 1 | Hierarchy | One language on every tab: 22.5 sp bold headings, 15 sp body, muted counts, green only for status and the chosen chip, red only for live | holds, no change |
| 2 | Focus state | White fill with dark ink on every control (tabs, chips, rows, cards, tiles, buttons, quick rows) | holds |
| 3 | Shapes | Everything uses `DS.RadiusHub` (4.5 dp); no pills left in the hub; `ui-check` 0 over baseline | holds, D1 (app-wide) stays open |
| 4 | Small text | 12 sp is used for notes under a competition, the archive badge, form letters; 10.5 sp for the NEW badge. All match the draft sizes, none carries a task | kept; to confirm on a TV at 3 m (device list B1, H3) |
| 5 | Touch | all hub controls use `touchHeight` | holds |
| 6 | Copy | Labels are the draft's; every new text has 16 languages (`untranslated-check` 0) | holds; native check of the new texts open |
| 7 | **Focus (real defect)** | `TeamTabs`: tab 0 had `focusRequester(first)` **and** `trackFocus()` (two requesters on one node; `Nav.kt` says this breaks `requestFocus`). `HubPageFrame` then falls back to the Back button, so the page would not open on the first tab | **fixed:** tab 0 uses `trackFocus(first)`, the others `trackFocus()` |
| 8 | Code | `HubChip` had an unused value `ink` | removed |
| 9 | Empty / loading | every tab has loading, empty and error states from the older code; Archive and Favorites empty states are older design | not part of the draft, left |
| 10 | Consistency | hint lines exist on Live, Schedule, Archive only (the draft has them there) | holds |

No new colour, radius or dependency was added.

## 2. Focus path check (by reading the code, not run)
| Path | Result |
|---|---|
| Sidebar to the tabs | `ContentFocus.req` on the chosen tab (`SportHub.kt`), the channel tab with the old page has its own requester: OK |
| Tab to the sport bar (Down) | `focusProperties { down = sportReq }` on every tab while the bar is used: OK; `HubChip` of the chosen sport carries `sportReq` |
| Sport bar to content | geometric Down: Live and Schedule reach the competition dropdown or the day chips by position (Live: from "Favorites only" only; from the other chips Down goes to the first row, as listed in B-367 step 10); unverified on a device |
| Content to tab (Up) | `tabChoice.target` brings the cursor to the chosen tab: OK |
| Quick settings | button at the end of the tab row (outside the scroll row), dialog, first row has the requester itself, Back closes (`onDismissRequest`): OK |
| Team page | Back button alone on top; tab 0 takes the focus (fixed); next-game box is focusable only when there is a next game; tabs to content by geometry: OK after fix |
| Back from a page | `HubFocusRestore` and `HubMemory.keep` unchanged since T-262: OK |
| Double requesters | grep of the hub files: no other node has two (`SportUi.kt` HubTabs uses the one-requester pattern) |

Not verifiable by reading: the geometric choice of the focus search in the card grids, in the table next to the tiles and under zoom.

## 3. Docs consistency
Register B-366 to B-374 all present with expected behaviour, markers and test steps; B-373 had no status line (added); B-374 got the fixed focus step. TESTING T185 to T193 and CHANGELOG lines for T-321a to i present; T194 and a CHANGELOG line added for this task. Task files T-321a to i state "not built, not device tested". WORK_STATE entries 46 to 54 present, entry 55 added.

## 4. Checks
See the WORK_STATE entry 55. Not run: Gradle, lint, device.

## 5. Open for the maintainer
- D1 app-wide radius (6 px, no pills) open; the hub uses `DS.RadiusHub` (4.5 dp).
- Reminder: decided, keep the switch.
- T-321i: button text "Favorite" (draft "Follow"); five result rows (draft two); the form strip still shows W / D / L while "Hide results" is on.
- Native-speaker check of all new texts of the chain (about 20 texts).
