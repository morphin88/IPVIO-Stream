# T-377 Discover as a guided flow (welcome, one question per screen, centred results, never twice)

Status: **done in code, not compiled with Gradle, not device tested.** Branch `claude/discover-redesign` (from `dev`).

## Goal

The maintainer (21 Dec 2026, with two screenshots): the Discover screen "looks really bad". All four picker rows on one screen, left-aligned, were hard to read and to use. Wanted:

1. Everything centred.
2. A short intro screen first ("feed your profile with what you like, and step by step you get better titles from your playlist"), then a button to continue.
3. The choice as an interactive flow: genre, mood, time, type, one at a time, not all on one screen.
4. A stronger result screen, with a button that plays the trailer in the app.
5. A title must not be shown twice. Today it sometimes is, and sometimes Discover loops between only two titles.

The work used the Impeccable skill (redesign inside the existing visual world, `docs/DESIGN.md`; mode Operate) and the `ui-system` rules.

## Cause of the two-title loop

"More like this" on title A asks for the titles similar to A, without A (`sessionIds += seed.id` only inside that request). The result B becomes the shown title. "More like this" on B asks for the titles similar to B, and A is one of them again. With one similar title in the playlist each way, the screen jumped A, B, A, B. Titles shown earlier in the visit were not excluded either, so "Next" and a new choice could repeat them, and two language versions of one title (different TMDB matches) could both show.

## Design

- **Welcome** (`DiscoverWelcome`): seven posters of well-rated playlist titles (one per main genre first, fading to the edges, ghost outlines until loaded, private categories and adult titles left out), the title "What shall we watch today?", one line, the accent pill "Let's go" (focused) and "Same as last time" with the four stored answers, then the learning line with the three actions as outline marks. Shown on every open of the area (the session is cleared when the area is left).
- **Questions** (`DiscoverQuestion`): a step rail (DESIGN.md 4.3 steps), the question as a 46 px heading, the answers as large chips (B-429 chip, 230 px minimum, 2 dp accent line when chosen). The one motion: the new question slides 36 px and fades up in 260 ms, ease-out, no overshoot; instant with reduced motion (`Look.motion == 0`). The old question disappears at once (hard cut, DESIGN.md 3).
- **Results** (`DiscoverResults`, `DiscoverHero`): the backdrop without the left reading shade; an even shade from top to bottom (`DiscoverFlowLogic.RESULT_SHADE`). The title block has a fixed height with the text at the bottom, so the buttons never move. The buttons are the Home banner buttons (`HeroButton`, Play is the accent pill, B-134). The "Trailer" button shows only when TMDB has a valid trailer key and opens `TrailerDialog` (in the app; it falls back to `openTrailer` outside the app). The dot under the shown title's poster replaces the line "The actions apply to the large title above." The explanation is a line after a sparkle instead of the side stripe.
- **Header**: centred "Discover" and the four answers; "Change choice" on the left on the results; "My profile" and "Settings" on the right, hidden while a question is open.
- **"My profile"** is a centred column of at most 1000 px.

Not changed: the first-run intro and setup step (T-275g, B-361), the no-key and off states, the engine (`DiscoverLogic`), stored keys and files.

## Never twice

`DiscoverSession.shownIds`, `shownKeys`, `shownTitles` hold every title shown in the visit. Each request adds them to the exclusions; `DiscoverFlowLogic.distinctTitles` drops a second title with the same title key (language tag, brackets and punctuation ignored) and any already shown by name. "Next" and "Not interested" draw only from titles not shown yet. A new choice that finds nothing new starts the round over (`startOver`) with a line saying so; "More like this" never starts over, so it ends with "No similar titles in your playlist" instead of looping.

## Files

- `DiscoverFlowLogic.kt` (new, pure): Back targets, step rail, title keys, never twice, start over, welcome picks, shade stops, texts.
- `DiscoverFlow.kt` (new): welcome, question, step rail, chip.
- `DiscoverScreen.kt`: session (shown sets, `forward`, `startedOver`), centred header, flow routing and Back, results, `Shown` exclusions in `discoverCompute` and `discoverNext`, centred profile column. Removed: `DiscoverPicker`, `PickerStep`, `Notice` (no longer used), the action hint line.
- `DiscoverScreenLogic.kt`: `Stage.WELCOME`; `startStage` returns it with the picker on.
- `Visuals.kt`: `ghostOutline` is internal (welcome placeholders).
- `DictT377.kt` (new, 12 rows, 16 languages), `Lang.kt` (registers it).
- Tests: `DiscoverFlowLogicTest.kt` (new), `DiscoverScreenLogicTest.kt` (start stage).
- Docs: `BEHAVIOUR-REGISTER.md` (B-430 new; B-360, B-429 and the ghost outline marker updated), `TESTING.md` (T240), `CHANGELOG.md`, this file, `WORK_STATE.md`.

## Acceptance criteria

- Opening Discover with the picker on shows the welcome screen; "Let's go" leads through four questions; Back walks back; the results follow the last answer.
- Everything on the welcome, question and result screens is centred.
- The result screen has a working in-app "Trailer" button for titles with a trailer.
- No title repeats within one visit; "More like this" cannot alternate between two titles.
- No German text in the other languages; ui-check, behaviour-check, protected-check and english-check pass.

## Checks

- JVM: `DiscoverFlowLogicTest` and `DiscoverScreenLogicTest` compiled with kotlinc 2.0.21 (with stubs for `Kind` and `Item`) and run with JUnit 4.13.2: **31 of 31 passed.**
- Type check: `DiscoverFlow.kt` and `DiscoverScreen.kt` compiled (frontend) against Compose Multiplatform 1.7.0 desktop jars, with stubs for the app's own components copied from their real signatures. It found one error (missing `@OptIn(ExperimentalLayoutApi::class)` on the welcome `FlowRow`), fixed. The Compose compiler plugin and the Android build did not run.
- `ui-check.sh`: 0 over baseline. `behaviour-check.sh`: 1349 markers, 0 missing. `protected-check.sh origin/dev`: no change. `untranslated-check.py`: 0. `english-check.sh origin/dev`: only German translation keys in code (CODE, as in every `*Logic.kt` with texts). `focus-check.py`: 1 finding in `SettingsTabs.kt`, present before this change.
- Not run: Gradle, Android Lint, device.

## Risks

- Not compiled with the real Compose version (BOM 2026.12.00, Kotlin 2.5.0). CI's `build.yml` compiles it on a pull request.
- Focus after a question changes: `focusSoon(300)` on `ContentFocus.req`, which is on the chosen chip of the only question on screen. To check on a device.
- Contrast of the centred text over very bright pictures: calculated (picture dimmed 0.2, shade 0.58 behind the description), not measured.
- Translations by the assistant, not reviewed by native speakers.

## Device test steps

See B-430 in `docs/BEHAVIOUR-REGISTER.md` (15 steps), plus B-360 steps 5 to 9 and B-429.
