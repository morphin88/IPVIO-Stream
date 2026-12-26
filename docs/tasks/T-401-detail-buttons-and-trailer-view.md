# T-401: Detail page button colours and one trailer view (feedback F5)

Status: implemented, checks run here, **not device tested**.

## Goal

From the first device test (`docs/redesign/FEEDBACK-1.md`, task F5, approved by the maintainer): button colours by role; a
trailer view that only "Stop trailer" or Back ends; "Play in app" showing the same picture as the automatic trailer.

## Causes

- **Jump back and unwanted playback:** the automatic trailer ran only while no key was pressed (T-349). Moving to "Stop
  trailer" stopped it, the row was laid out again, the cursor was on "Play" and the OK meant for "Stop trailer" started
  the film.
- **Black picture of "Play in app" (suspected, not reproduced):** the button opened `TrailerDialog`, a WebView inside
  Compose in a window of its own. T-032 found that a WebView inside Compose stays black on TV devices (sound only on
  Fire TV and Shield), which is why the automatic trailer puts a plain Android WebView under the Compose view. Size,
  autoplay settings and the page were otherwise the same; the dialog page had YouTube's controls.
- **Sound:** both players switch the sound on once the player reports "playing"; there is no sound setting. An asked
  trailer now behaves exactly like the automatic one.

## Changes

- `TrailerViewLogic.kt` (new, `TrailerViewLogicTest`): keys, cursor, guard after closing, when the trailer runs.
- `TrailerView.kt` (new): the two buttons over a running trailer; also the look of the two buttons of the start page.
- `PageTrailer.kt` (new): the asked trailer of a page without an automatic one (Discover).
- `DetailScreen.kt`: one way to start and stop; the page stays composed and hidden under the trailer view.
- `TrailerPreview.kt`: diagnostics of the removed window (WebView version, decoders, load errors).
- `TrailerDialog.kt` removed.
- `HomeScreen.kt`: cursor starts on "Stop trailer"; a held key acts once; OK ignored for 0.6 s after stopping.
- `KeyLook.kt`, `HomeParts.kt`, `Ui.kt`: roles main, title (black), action. `SportMatch.kt`: reminder and score overlay
  stay blue. `Dropdown.kt`: the Trailer menu entries are blue keys.

## Decisions

- Cursor when the trailer appears: stays on "Play" if it was there, otherwise "Stop trailer" (start page: "Stop trailer").
- After the end the cursor is on "Trailer"; "Resume trailer" starts at once.
- Start page: Up and Down bring the page back as before; the trailer keeps playing behind it, so browsing is not blocked.
- The series page changed only through the shared parts (F6 reworks it).

## Impeccable

Audit of the changed code and pictures (contrast on bright and dark, focus, touch targets, mirrored layout, weak device):
no open finding in the code. Known limit: the hidden page is still read by a screen reader.

## Test results

- `testDebugUnitTest` (3300 tests, 0 failures, 2 skipped), `assembleDebug`, `behaviour-check` (0 missing), `ui-check`, `focus-check`,
  `untranslated-check`, `protected-check` against `origin/dev`: passed.
- Pictures (throwaway copy, trailer "playing" reported to the real player code, the video replaced by a plain colour):
  movie page at rest and with focus, the trailer view with the cursor on both buttons over a dark and a bright picture,
  weak device, phone in landscape (page), series page with trailer view.
- **Not pictured:** start page and Discover trailer view, cinema view. **Not run:** real video and sound, remote, touch.

## Device test steps

B-397, B-400, B-471, B-472 in `docs/BEHAVIOUR-REGISTER.md`.
