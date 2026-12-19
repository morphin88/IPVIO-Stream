# T-343 Choose content: TV button row wraps instead of squeezing a button

- **Status:** code done, not compiled, not device tested.
- **Goal:** on a TV, the button "Auf dem Handy wählen" on the Choose content screen (step 1 and step 2) had its label broken letter by letter, because the TV button row was a single `Row` and the last button got the leftover width.
- **Affected files:** `app/src/main/java/com/ipvio/stream/ContentChoiceScreen.kt` (`ChoiceButtonRow` uses `FlowRow` on every size class; the touch-only branch is gone). Register `docs/BEHAVIOUR-REGISTER.md` B-229 (expected text), `docs/TESTING.md` T210, `CHANGELOG.md`.
- **Acceptance criteria:** on a TV every button shows its full label on one line; the row wraps to a second line when there is no room; phone and tablet look as before (they already used `FlowRow`).
- **Risks:** visible layout change on TV (buttons can move to a second line). Focus order follows the layout; D-pad focus across lines to be checked on device.
- **Not done:** no German label changed (UI strings are protected, CLAUDE.md section 5). "Alles laden" looks white only because it has focus.
- **Tests:** no JVM test (Compose layout). `.claude/scripts/behaviour-check.sh`: 1193 markers, 0 missing. Gradle not run.
- **Device test steps (maintainer):** 1. TV: add a playlist with "Choose content before loading" on. 2. Step 1: all buttons read in full, "Auf dem Handy wählen" on one line; D-pad reaches every button, Down moves to the language tiles. 3. "Weiter" to step 2: the row with "Laden", "Alle auswählen", … and the counter text wraps without overlap. 4. Phone and tablet: the content choice looks as before.
