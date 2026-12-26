# T-614: Back on Downloads and Discover no longer leaves the app

Status: done, not device tested.

Goal: audit finding S19-01 (`docs/audit/stage-19-ux.md`). Back on the Downloads page and in several Discover states left
the app at once, without "Press Back again to quit".

Files: new `SidePageBack.kt`, new `SidePageBackLogic.kt`, `DownloadUi.kt`, `DiscoverScreen.kt`,
`DiscoverFlowLogic.kt` (comment only), new `SidePageBackLogicTest.kt`.

## Done

- Both pages have their own Back handler: on TV from the page to the menu, from the menu to Home; on phone and tablet to
  Home in one step (as Movies and Series, B-230). "Confirm exit" then applies on Home as before.
- The handler is composed first, so open episodes, the Discover questions, "My profile" and a trailer still close first.
- A menu that cannot take the cursor does not swallow the key: Back goes to Home.

## Decisions (safer choice, without asking)

- Back inside the Discover questions and results is unchanged, also when the cursor is in the menu (the finding is only
  about leaving the app).
- No new texts, nothing stored, no change to the Home screen or Search.

## Acceptance criteria

1. No state of Downloads or Discover leaves the app with one Back.
2. Inner Back steps work as before.

## Risks

Which handler comes first depends on the order of composition. Only a device can confirm it (test steps below).

## Test results

`testDebugUnitTest` and `assembleDebug` successful: 599 classes, 4524 tests, 0 failures, 2 skipped. behaviour-check (no missing marker), protected-check and
english-check against `origin/claude/amazing-hamilton-vmsji1`, ui-check, focus-check, untranslated-check: no finding.
No device test.

## CHANGELOG

- Back on the Downloads page and in Discover no longer closes the app: it goes to the menu and then to Home (on phone and
  tablet straight to Home).

## Behaviour register

### B-894 Back on Downloads goes to the menu, then Home (T-614)
- Expected: on TV, Back on "Downloads" puts the cursor into the menu; Back there opens Home. On phone and tablet Back opens Home at once. With a series' episodes open, the first Back still closes them (B-244).
- Marker: `SidePageBack(inSidebar, sideFocus, onTab)   // T-614: first, so an open series closes before` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Device test: see T-614, manual test steps 1 to 3.
- **not device tested**

### B-895 Back leaving Discover goes to the menu, then Home (T-614)
- Expected: on the welcome screen, on the results with the mood choice off, and in the states without a key, switched off or showing the intro, Back goes to the menu and then to Home (touch: Home at once). No single Back closes the app.
- Marker: `SidePageBack(inSidebar, sideFocus, onTab)   // T-614: first, so the flow, "My profile" and a trailer come before` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Marker: `fun step(touch: Boolean, inSidebar: Boolean): Step` in `app/src/main/java/com/ipvio/stream/SidePageBackLogic.kt`
- Device test: see T-614, manual test steps 4 and 5.
- **not device tested**

### B-896 Inner Back steps of Downloads and Discover come first (T-614)
- Expected: open episodes, the Discover questions and results (backwards), "My profile" and a trailer close or step back before the page is left.
- Marker: `BackHandler(enabled = back != null && !ses.showProfile)` in `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt`
- Device test: see T-614, manual test step 6.
- **not device tested**

## TESTING

| T-614 | Back on Downloads and Discover: page to menu, menu to Home, touch straight to Home (`SidePageBackLogicTest`) |

## Website

No page affected.

## WORK_STATE

T-614 done (branch `claude/amazing-hamilton-vmsji1-t614`), device test open (B-894 to B-896).

## Manual test steps

1. Fire TV, menu > Downloads, cursor on a row or button: Back puts the cursor into the menu. Back again opens Home. On
   Home, with "Confirm exit" on, Back twice leaves the app.
2. Downloads, open a series ("Show episodes"): Back closes the episodes, then menu, then Home.
3. Empty Downloads page: the same two steps.
4. Discover welcome screen: menu, then Home. The same without a TMDB key, with Discover switched off, and on the intro.
5. Settings > Discover, mood choice off: on the results Back goes to the menu, then Home.
6. Discover with the mood choice on: Back walks results > questions > welcome > menu > Home. In "My profile" the first
   Back closes it. With a trailer running the first Back ends it.
7. Phone: Back or the back gesture on Downloads and on the Discover welcome screen opens Home.
