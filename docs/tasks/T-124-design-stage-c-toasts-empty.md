# T-124 Design stage C, package 3: Toasts and empty states

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-2-toasts-empty` (from `ui/stage-c-1-screens`). Depends on T-122, T-123. Approved by the maintainer ("continue with toasts and empty states").

## Goal
DESIGN.md 4.4: toast = glass pill at the bottom. DESIGN.md 4.5: empty = ghost posters (dashed outlines). Messages keep their text and timing.

## Affected files
| File | Change |
|---|---|
| `AppToast.kt` (new) | `AppToast.show(ctx, text, long)` and `AppToastHost()`: glass pill, bottom centre, no focus, fades with `focusTween()`. Without a host on screen it falls back to the system toast, so no message is lost |
| `AppToastLogic.kt` (new) | Durations (2 s short, 3.5 s long) and one-line clean-up, no Android imports |
| `app/src/test/.../AppToastLogicTest.kt` (new) | JVM test of the two functions |
| `MainActivity.kt` | `AppToastHost()` next to `SportAlertHost()` |
| `DetailScreen.kt`, `DownloadUi.kt`, `Header.kt`, `HomeScreen.kt`, `LiveTab.kt`, `SettingsHub.kt`, `SportTab.kt`, `ListImportApply.kt`, `PrivateCats.kt` | 20 `Toast.makeText(...).show()` calls became `AppToast.show(...)` (text and length unchanged) |
| `Visuals.kt` | `EmptyState`: three dashed ghost posters with the icon in the middle one instead of the green glow circle |

## Not in this package
- `PlayerGuide.kt` and `PlayerLive.kt` keep the system toast (protected player files).
- Error state "large text on the left, error code in grey": needs the error screens listed first, own task.
- Loading spinner: already the accent spinner.

## Interpretations (tell the maintainer)
- A toast shown while a dialog is open can be hidden behind the dialog (the dialog is its own window). The old system toast was above it. Look at "Download started" and the like.
- A new toast replaces the one still showing (no queue).
- Text longer than 160 characters is cut with "…" and the pill has two lines at most.

## Risks
- Visible change on every message. No type check here; CI and Android Studio will show a compile error.

## Device test steps
1. Home: press Back once: "Press back once more to exit" appears as a glass pill at the bottom, centred, and fades after about 2 s.
2. Live TV: add a channel to a list (menu key): "Added: …" as a pill.
3. Detail > download an episode: the "Download started" pill is visible (also when a dialog just closed).
4. Settings > Import list with a file: the result message stays about 3.5 s.
5. Favorites, "My list", "Continue watching" while empty: three dashed poster outlines with the icon in the middle, title and text below.
6. Player: a toast from the player still shows (system toast, unchanged).

## Test results
- JVM: `AppToastLogicTest` run here with kotlinc 2.0.21 and JUnit 4: 2/2 passed.
- Syntax check of all changed files with kotlinc: 162 messages before and after, no new error.
- `.claude/scripts/ui-check.sh`: exit 0, baseline lowered.
- Not built, not device tested.
