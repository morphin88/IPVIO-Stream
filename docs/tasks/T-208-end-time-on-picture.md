# T-208 – End time on the picture (own settings, own corner)

## Goal

The end time ("Endet um hh:mm") can be shown on the picture while the controls are hidden, not only in the control bar. It has its own switch, corner, opacity, size and background box, separate from the clock. Clock and end time can be on together; in the same corner they are stacked in one column (clock first).

Decisions from the maintainer: separate settings for the clock and the end time (switch, corner, opacity, size, background); default corner of the end time: bottom right.

## Changes

- `Store.kt`: new keys `endov_on` (default off), `endov_pos` (default 2 = bottom right), `endov_opacity` (70), `endov_size` (1), `endov_bg` (true), `endov_bg_op` (40); setters `setEndOverlay`, `setEndOverlayBg`.
- `ClockLayoutLogic.kt` (new, no Android imports): `rightSide`, `stacked`.
- `PlayerControls.kt`: `OverlayText` shared by the clock and the end time; `POverlays` replaces `PClock` and places both.
- `PlayerScreen.kt`: `Panel.ENDOV`, menu entry 14 "Endzeit im Bild" (opens the panel), call of `POverlays` when controls are hidden.
- `SettingsHub.kt`: "Endzeit im Bild" toggle and its rows under the clock settings.
- `SettingsResetLogic.kt`: the six new keys are reset with the player settings.
- Test: `app/src/test/java/com/ipvio/stream/ClockLayoutLogicTest.kt`.
- `docs/BEHAVIOUR-REGISTER.md` (B-201), `CHANGELOG.md`.

## Not changed

- Existing keys and the existing "Endzeit anzeigen" switch (`show_end`), which still controls the line in the control bar.
- Clock keys and defaults (`clock_*`).
- Backup JSON keys: the clock keys are not in `Backup.kt` either, so the new keys are not added there.
- Player core, playlist sources, EPG.

## Acceptance criteria

1. With controls hidden and the end-time switch on, the end time shows in the chosen corner. With the switch off, nothing changes.
2. Clock and end time work independently; in the same corner they stack without overlapping.
3. Existing users: no end time on the picture until they switch it on. The control-bar line is unchanged.
4. Opacity, size and background of the end time change only the end time.

## Risks

- Not compiled: Gradle and Android SDK are not available here. Only the logic test file is new Kotlin without Android imports.
- Legibility at 20 % opacity and on bright video: device test needed.
- New German UI labels ("Endzeit im Bild", "Endzeit: Ort", "Endzeit: Größe" …) are literal strings in the same style as the clock settings. They still need translations in the dictionaries (see `docs/tasks/TRANSLATION-QUEUE.md`); **open**.
- "Endet um" is the existing German text of the control bar, kept as it is.

## Test results

- Not run: Gradle build, JVM tests (`ClockLayoutLogicTest`), device tests.
- Syntax: brace count of the changed files is balanced (checked by counting, not by a compiler).
- `behaviour-check.sh`: see the report of the session.

## Status

Implemented on `claude/awesome-curie-fy6z4q`. Not compiled, not device tested.

## Device test steps (maintainer)

1. Settings > Playback > Clock: "Endzeit im Bild" is off by default. Switch it on: the settings rows for place, opacity, size and background appear.
2. Play a movie, hide the controls: "Endet um hh:mm" shows in the bottom-right corner, over the picture.
3. In the player menu, "Endzeit im Bild" opens the same settings. Change the place to "Oben links": the text moves.
4. Clock on, end time on, both bottom right: one column, clock above the end time.
5. Clock on top right, end time bottom right: two separate texts.
6. Turn the end time's background off: only the figures remain; the clock is not changed.
7. Set the end time's opacity to 20 %: it is faint; the clock keeps its own opacity.
8. Show the controls: the line "Endet um …" in the bottom bar still appears when "Endzeit anzeigen" is on; no second copy appears over the picture.
9. Change the playback speed to 2x: the end time moves earlier.
10. Reset the player settings: all six new settings go back to their defaults.
