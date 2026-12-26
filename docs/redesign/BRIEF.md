# IPVIO: full UI/UX redesign

> **Superseded as a design reference (December 2026):** the redesign is finished; [docs/DESIGN.md](../DESIGN.md) is the binding result.

> **Correction by the maintainer, 21 Dec 2026 (takes precedence):** keep the existing layouts and structure. Redesign the elements only, chosen one by one in `elements.html`. See `STATUS.md`.

## Goal

Redesign the entire UI of IPVIO, my native Kotlin IPTV app, so it has its own recognizable visual identity and feels like a professionally designed premium product. The redesign covers two equally finished experiences: TV and small screens (phones, with tablets in between). I choose the visual direction myself from rendered alternatives. You act as design director: you propose, build, and tell me honestly when a choice of mine is weak.

Write all messages to me and all documents in German. Keep code, identifiers and commit messages in the language the repo already uses.

## Context

- **TV:** operated with a remote. D-pad navigation, viewing distance of about 3 metres, limited hardware.
- **Phone and tablet:** the app must also work properly on small screens, by touch, in portrait and landscape. Check in the code how far this is supported today. Where a mobile layout is missing, creating it is part of this redesign.
- **One app, two layouts:** share design tokens, ViewModels and logic, but give each form factor its own layout and navigation where needed. Never just shrink the TV layout. Choose the layout by device type and available window size, not by fixed device models. If TV and phone goals conflict in a shared component, split the UI component rather than compromise the TV version.
- Performance on the TV matters as much as looks. Avoid expensive effects such as live blur, large animated shadows or heavy overdraw in scrolling lists.
- **The design starts from zero.** Nothing about the current look is a given: not colors, typography, shapes, components, layouts or navigation patterns. The same goes for the look of VesperTV, which served as a technical model for the code, and for any earlier redesign attempts, design documents or mockups in the repo. Do not continue, extend or imitate them. I choose every element anew in Phase 2.
- **The working code stays.** The earlier technical refactor is finished and is not part of this project: do not continue it. Start a new branch, `redesign`, from the current, complete state of the app. If the branches show that finished work is missing from the default branch, ask me at STOP 1 which state is current.
- The repo is public. Never put real playlist URLs, credentials or tokens into code, sample data, screenshots or documents. Use invented channels, titles and artwork placeholders.

## What must not break

The redesign changes presentation only. Features, business logic, ViewModels, repositories, data models, API and database access, authentication, permissions, background work, playback and all navigation destinations keep working as they do now.

- If a design improvement needs a change outside the UI layer, describe the change and its risk, and wait for my approval.
- Do not add or remove features beyond the section "Included in this redesign". Making existing features usable on small screens is not a new feature. Collect feature ideas and existing bugs in a separate list instead of acting on them.

## Included in this redesign

These items touch the same screens, so they are done together with the redesign. They are approved in principle; the details are settled at the STOP points.

**Functional changes**

1. **Sports Hub:** redesign it from the ground up, using the data the app already has.
2. **Home screen:** the user can arrange it freely: show, hide and reorder sections, with a sensible default and a reset. It must work by remote and by touch, and the arrangement must be saved.
3. **Boomer mode:** rework it as a genuinely simpler mode: fewer choices, larger text and targets, clear wording, and an obvious way in and out.
4. **Playlist import:** the user can load channels, movies and series separately and exclude unwanted countries. Show progress, results and understandable errors. Determine from the real data structure how countries can be recognized, and handle entries without a recognizable country visibly instead of dropping them silently. Existing playlists and settings must survive the update.

For each of these four, propose the behavior, the affected non-UI code and the risks at STOP 1. Implement them in Phase 5, in separate commits from the purely visual work.

**Technical groundwork**

5. **Texts:** move hard-coded UI texts into string resources. Keep the current languages; do not add translations.
6. **Images and lists:** load logos and artwork at display size, cache them, use placeholders and fallbacks, and keep long lists smooth on the TV. Measure before and after where possible.
7. **Accessibility:** scalable text, sufficient contrast, screen reader labels and a logical focus order.
8. **Screenshot tests:** cover the main screens and components for TV and phone. Use what the project already has, or propose one suitable library.
9. **App icon, Android TV banner and splash screen:** align them with the new identity. Show me alternatives in the gallery during Phase 2.

Not part of this project: picture-in-picture, casting, and sync between devices.

## How we work

Work through the phases in order. At each point marked **STOP**, end your turn and wait for my answer. Between those points, work independently and do not ask about details you can settle from the code or with a sensible default; name the default you chose.

Keep all documents in `docs/redesign/`. Maintain `docs/redesign/STATUS.md` with the current phase, what is done, open decisions and the next step, and update it at the end of every work block. I work in several sessions with usage limits, so a new session must be able to continue from that file alone. At the start of a session, read it first and resume there.

Work on the `redesign` branch and commit in small steps. Do not merge or push without asking me.

## Sessions, models and effort

You manage this yourself. I explicitly want you to delegate work to subagents, each starting with a fresh context and the model and effort level from this table. Do not ask me for permission each time.

| Work | Model | Effort |
|---|---|---|
| Main session: planning, talking to me, STOP points, accepting results | Opus | high |
| Phase 1: reading and inventorying the code | Sonnet | medium |
| Phase 1: UX problems and proposals for the functional changes | Opus | high |
| Phase 2: design directions and component variants | Opus | high |
| Phase 3: design review, by an agent that did not create the designs | Opus | xhigh |
| Phase 4: design system and pilot screen | Opus | high |
| Phase 5: standard screens | Sonnet | high |
| Phase 5: Sports Hub, home screen, Boomer mode, playlist import, player | Opus | high |
| Simple mechanical work, such as moving texts into resources | Sonnet | low |
| Phase 6: final check, by an agent that did not build the screens | Opus | xhigh |

- **Setup:** before Phase 1, create matching project agents in `.claude/agents/` with model and effort set in their frontmatter. If they only become available after a restart, tell me once, or set model and effort directly when starting a subagent. Use the newest version of each model available on my plan. Do not use models that are billed separately.
- **One work package per agent:** for example one screen. Give it everything it needs: the goal, the files to read (`STATUS.md`, `DESIGN_SYSTEM.md`, the relevant part of `INVENTORY.md`), the rules on protected behavior, the Impeccable commands to run, and what to report back.
- **One at a time:** agents that change code never run in parallel. This avoids conflicts and protects my usage limit.
- **Check the result:** the main session reviews the changes, build and tests before accepting a package. If Sonnet fails twice on the same problem, hand it to Opus.
- **Decisions stay with me:** subagents never answer a STOP point or approve anything in my name. They return open questions to the main session, which asks me.
- **Keep the main session lean:** if it becomes long, bring `STATUS.md` fully up to date at the next clean point and continue with fresh subagents. If a new main session makes more sense, tell me and give me the exact line to paste.
- **Usage limit:** commit and update `STATUS.md` after every package, so that nothing is lost if the limit interrupts the work. Note the next package, its model and its effort there.
- **If you cannot set a model or effort level:** say so once, name the `/model` or effort setting I should choose, and continue with what is available.

## Using the Impeccable skill

The Impeccable skill is installed. **Running its commands is your job, not mine.** I will not remember them and will not remind you. Run each one yourself, unprompted, at the points below, by invoking the skill with the command and its target (for example `/impeccable audit home screen`).

- Keep a checklist of these commands per phase and per screen in `STATUS.md`: done, or skipped with the reason. Check it at the start of every session and catch up on anything missing.
- A phase or screen is not finished while a command listed for it is open. Commands described as "where", "when" or "if" may be skipped with a reason.
- At every STOP, tell me in one or two lines which commands you ran and what they changed.
- If the skill is missing, tell me at once how to install it. If you cannot start a command yourself, read the skill's instructions for it and carry them out directly. Only if that also fails, stop and give me the exact line to copy.
- When a command needs answers from me, ask me in plain German without expecting me to know the command.

If the skill's instructions conflict with this prompt, this prompt wins, especially on protected behavior and STOP points.

- **Phase 1, after the inventory:** `init` to create `PRODUCT.md`, with `## Platform` set to `android`. Record there that TV with a remote and phones by touch are equally important, since general Android and Material conventions do not cover TV use. Do not run `document` yet: it would record the old look as the standard.
- **Phase 2:** `shape` before each larger screen concept. Use `bolder`, `quieter`, `typeset`, `layout` and `colorize` to sharpen variants that are too similar or too generic. `live` works on `gallery.html` when I want to try variants of a single element; offer it to me when I seem undecided.
- **Phase 3:** `critique` on the three assembled gallery screens, as input for your own review.
- **Phase 4:** `document` after the pilot is approved, to write `DESIGN.md` from the new system. Keep it consistent with `DESIGN_SYSTEM.md`, which remains the binding specification.
- **Phase 5, per screen:** `audit`, fix the relevant findings, then `polish`. Add `adapt` for the phone layout, `harden` for error and edge cases, `onboard` for first run and empty states, `clarify` for unclear wording, and `animate` sparingly, only where it stays smooth on the TV.
- **Phase 6:** `audit` and `optimize` across the whole app, then a final `critique`.

Do not use `overdrive`; its effects are too expensive for TV hardware. The detector and live mode only work on web pages, so use them on the gallery, never as proof that the Android app is correct. Run only commands that serve the current step.

---

## Phase 1: Understand the app (no production code changes)

Read the actual implementation, not just file names. Determine:

- UI technology: Compose, Compose for TV, XML Views or a mix.
- Every screen and state, including rarely seen ones: settings, dialogs, onboarding, player overlays, loading, empty and error states, and special modes such as Boomer mode.
- The components in use, where they are used, and where the same thing is solved in several different ways.
- Current design foundations, documented only to know what will be replaced, not as a model: colors, typography, spacing, shapes, motion, focus behavior.
- Small-screen readiness: manifest entries (touchscreen and leanback requirements, launcher activities, orientation locks), fixed sizes, actions reachable only by D-pad or remote keys, and screens that break on a phone.
- What can be verified here: does the project build, which tests exist, is an emulator or device available?

Write `INVENTORY.md`, containing:

1. A table of screens: purpose, main elements, states, source file, UI problems, current state on TV and on phone.
2. A table of components: purpose, where used, source file, dependencies, variants found.
3. The ten most important UX problems, ordered by impact.
4. A checklist of existing behavior per screen, to be used later for regression checks.

Group identical elements instead of documenting each instance. List only what exists in the app.

**STOP 1:** Give me a short summary, the ten problems, and any questions that affect the design. Include your proposals for the four functional changes.

## Phase 2: Choose the design

Everything I choose from must be visible, not just described. Build the previews as one self-contained HTML file, `docs/redesign/gallery.html`, so I can open it without building the app. Show TV layouts at 16:9 and phone layouts in portrait at about 360 to 412 dp wide, side by side, with realistic invented content. Make the TV focus state visible and operable with the arrow keys, and the phone previews operable by click and touch. The gallery page itself must also be readable on a phone.

### Step 2a: Overall direction

Show four complete directions, A to D, each applied to the same two screens: the home screen and the channel or program list, each as TV and phone version. They must differ in concept: layout, density, typography, use of imagery, focus treatment, color world and mood. None may be a variation of the current look. Four versions that differ only in color or corner radius are not acceptable. For each, give a name, the idea in one sentence, its main strength and its main weakness. Then state which one you would choose and why.

**STOP 2:** I choose a direction or a combination.

### Step 2b: Components

Within the chosen direction, show four clearly different variants, A to D, for each component category that shapes the look of this app. Derive the list from the inventory. Likely candidates:

- color palette and typography
- main navigation (TV and phone may use different patterns, for example a side rail on TV and a bottom bar on the phone)
- channel, movie and series cards
- list rows and program guide
- buttons and actions
- player controls and overlays (remote on TV; touch, portrait and fullscreen landscape on the phone)
- dialogs, side panels and menus
- search and input fields
- loading, empty and error states
- playlist import and content selection
- home screen editing
- app icon, TV banner and splash screen

Show every variant in a real screen context with its default, focused, selected and disabled states where they apply, plus the pressed state for touch. Show TV and phone versions wherever they differ. Add a name, a one-line rationale, its best use, and any drawback or accessibility concern.

For minor elements such as dividers, badges or checkboxes, do not ask me. Derive them from the choices I have made.

Present two or three categories at a time and let me choose before you show the next ones. I may also combine variants or ask for a fifth.

Record each choice in `SELECTIONS.md`: category, chosen variant, my comments, open points.

**STOP 3:** after each group.

## Phase 3: Design review

Before building anything, judge my choices as an independent, critical design director. Assemble the selections into three complete screens in the gallery, each for TV and phone, and evaluate them there, because problems show up in combination.

Look at coherence, hierarchy, competing elements, too much or too little variety, focus visibility from across the room, legibility, accessibility, navigation with a remote, one-handed touch use, whether TV and phone clearly belong to the same product, and rendering cost on a TV.

Give me:

- The weaknesses, most serious first. For each: what is wrong, where it shows, and what you recommend instead, shown visually if it changes the look.
- A 1 to 10 rating for coherence, hierarchy, premium feel, remote usability, touch usability, accessibility and character, with one sentence of reasoning each. Do not round up to be polite.
- What works well and should stay.

If you find no serious weakness, say so. Do not invent criticism.

**STOP 4:** I decide on your recommendations and approve the final design.

## Phase 4: Build the design system

Write `DESIGN_SYSTEM.md` and implement it in code:

- **Tokens:** color, typography, spacing, shape, elevation, borders, motion and interaction states, defined centrally.
- **Groundwork:** string resources, image loading and the screenshot test setup, so that every later screen uses them from the start.
- **Components:** reusable components with controlled variants. Create only what the inventory shows is needed.
- **Adaptive rules:** window size classes, and how navigation, grids, lists, type sizes, spacing and dialogs change between phone, tablet and TV.
- **Usage rules:** when each variant is used and when it is not.

On variety: components should not all look the same. A primary action may dominate, a secondary one recede, a destructive one warn. Each difference must follow from purpose, importance or context, and the usage rules must state it.

Add a gallery screen with all components and states, available only in debug builds and not reachable from the production navigation. Then redesign **one** representative screen completely with the new system as a pilot, for both TV and phone.

**STOP 5:** Show me the gallery and the pilot screen, with screenshots if you can take them, otherwise with build instructions for my TV and phone. Continue only when I approve.

## Phase 5: Redesign all screens

Work screen by screen, most used first. Improve layout, hierarchy, navigation and states, not just styling. Finish each screen for TV and small screens before moving to the next. Screens may differ in composition while clearly belonging together.

After every screen:

1. Build the app, run the available tests, and add or update the screenshot tests for this screen.
2. Check the screen against its behavior checklist from `INVENTORY.md`.
3. Check D-pad operation: every element reachable, no focus traps, sensible initial focus, focus restored when going back.
4. Check small screens: portrait and landscape, nothing cut off or overlapping, touch targets at least 48 dp, every action reachable without a remote, no hidden content behind system bars or the keyboard, state kept on rotation, playback continuing where it does today.
5. Run the Impeccable commands for this screen: `audit`, fix the findings, `polish`, plus the others that apply. Rebuild and retest if they changed code.
6. Compare it with `DESIGN_SYSTEM.md`.
7. Commit and update `STATUS.md`.

If something breaks, fix it before starting the next screen. If two attempts fail, stop and explain the problem to me.

## Phase 6: Final check

Review all screens, states and navigation paths, supported themes, and TV, tablet and phone sizes in both orientations, text contrast, font scaling and scrolling performance. Remove UI code that the redesign has made unused, once you have confirmed nothing refers to it.

Write `FINAL_REPORT.md`: what changed, the status of all nine items from "Included in this redesign", deviations from the design system, test results, open issues, and a short checklist for my own test on the TV and on a phone.

---

## Honesty about results

Report as verified only what you actually built, ran or saw. If something could only be checked by reading the code, or needs my TV or phone, say so plainly.

## Start

Set up the agents, check that the Impeccable skill is available, create the command checklist in `STATUS.md`, then begin with Phase 1 and stop at STOP 1.
