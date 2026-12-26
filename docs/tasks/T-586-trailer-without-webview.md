# T-586 A trailer on a device without a working WebView does not close the app

Finding S11-01 (`docs/audit/stage-11-detail-metadata.md`).

## Goal
On a device whose WebView package is missing, switched off or being updated, the still picture stays where a trailer would play.
The app goes on.

## Cause (from the code)
`TrailerPreview` created its `WebView` without a guard, in the layout step on the main thread. Without a provider the constructor
throws, and nothing above it catches that. Trailers start by themselves on the detail page and on Home, so the crash could come back
after every start.

## Change
- New `TrailerWebLogic.create`: makes and sets up the view and catches everything (`Throwable`, because a broken package can fail while
  its native library loads). A view that was made but could not be set up is removed and destroyed.
- After a failure the trailer ends (`done = true`), the same way as one that does not play. A trailer asked for by the button then opens
  outside the app, as it does today when nothing plays. One line goes to Diagnostics: "Trailer: no WebView on this device (...)", with
  the class of the error only.
- After a failure no trailer starts by itself for 10 minutes (`TrailerWebLogic.PAUSE_MS`). Reason: in the Android source
  (`WebViewUpdateServiceImpl2`, `WAIT_TIMEOUT_MS`) the request for a missing package waits up to 1 s, on the main thread here, at every
  try. Without the pause every title on Home would freeze the screen for that time. The button always tries, and the pause ends with
  the app, so a finished WebView update is picked up.
- When the trailer is over but the page is not recomposed yet, a further layout no longer creates a second WebView.

## Affected files
`TrailerPreview.kt`, `TrailerWebLogic.kt` (new), `TrailerWebLogicTest.kt` (new).

## Acceptance criteria
Steps of B-866 pass. With a working WebView nothing changes.

## Risks
- Low: with a working WebView the same calls run in the same order.
- Any other error while the WebView is set up now also ends the trailer quietly; Diagnostics names its class.

## Test results
- Reproduced in a throwaway copy (Robolectric, `TrailerPreview` alone, a `WebView` whose constructor throws), three JVMs each. Old code:
  3 of 3 end with the exception from `TrailerPreview.kt:191`. New code: 3 of 3 pass (one try, trailer ended, no hole; the next title
  makes no second try; the button tries again and reports the failure). This test needs Robolectric, which the project does not have,
  so it is not in the repository.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,184 tests (7 new), 0 failed, 2 skipped; debug build ok.
- Pictures before and after, compared pixel by pixel: the movie page (7) and Discover with a playing trailer and after "Stop trailer"
  (2) are identical. The Home billboard was not drawn.
- behaviour-check (1,982 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: device, a WebView package that is really missing, the length of the wait on a device.
- Seen on the way, not changed: `docs/redesign/tools/DiscoverShotTest.kt.txt:66` calls `MetaRepo.memPut` with two parameters, it has
  three now (`fetched`), so the Discover pictures fail. Adjusted in the throwaway copy only.

## Status
Done in code, not device tested.

## Texts for the shared files

### CHANGELOG.md
- Trailers: on a device without a working Android System WebView (missing, switched off or just being updated) the app no longer closes when a trailer starts by itself; the still picture stays. The "Trailer" button then opens the trailer outside the app (T-586, B-866). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-866 A device without a working WebView keeps the still picture (T-586)

- Expected: when the WebView of a trailer cannot be created, the picture stays and the app goes on, on Home, on the detail page and in Discover. Diagnostics shows "Trailer: no WebView on this device". No trailer starts by itself for the next 10 minutes. The "Trailer" button still tries and then opens the trailer outside the app. With a working WebView trailers play as before.
- Marker: `TrailerWebLogic.create(make = { WebView(content.context) }` in `app/src/main/java/com/ipvio/stream/TrailerPreview.kt`
- Marker: `if (TrailerWebLogic.mayTry(asked, SystemClock.elapsedRealtime(), webViewFailedAt)) started = true else done = true` in `app/src/main/java/com/ipvio/stream/TrailerPreview.kt`
- Marker: `} catch (e: Throwable) {` in `app/src/main/java/com/ipvio/stream/TrailerWebLogic.kt`
- Test steps (**not device tested**): 1. Normal device: a trailer plays on Home, on the detail page and with the "Trailer" button, and "Stop trailer" works. 2. Test device only: `adb shell pm disable-user --user 0 com.google.android.webview` (the package name differs, see `adb shell dumpsys webviewupdate`), start the app, rest on a title with a trailer on Home and on its detail page for 5 seconds: the picture stays, the app goes on. 3. Press "Trailer": it opens outside the app, or a message says that no app was found. 4. Switch the package on again (`adb shell pm enable com.google.android.webview`), restart the app: trailers play.
- Status: JVM `TrailerWebLogicTest`; reproduced and checked in the picture tool with a WebView that throws; **not device tested**.

### docs/TESTING.md
| T466 | Trailer without a WebView (T-586): `TrailerWebLogicTest` (exception and error at the creation, a view that cannot be set up is discarded, a failure while discarding, pause of 10 minutes for automatic trailers, the button always tries). Device steps: B-866 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-586 (B-866, TESTING T466): a missing or broken WebView package ends the trailer, not the app; automatic trailers pause for 10 minutes after a failure. Open: device test with the WebView package switched off.
