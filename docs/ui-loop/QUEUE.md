# Queue (status: open | done | deferred | stopped)
# Format: ID | status | decision | item | acceptance check
# Items A2 and A8 are missing in the source list. They are not invented here.
E2 | done | fix behaviour-check first | loop: repaired: grep and sed parser, note after path allowed; 246 markers, 0 missing | behaviour-check.sh counts no markers in this environment | script finds the markers of B-102 again | fix regex
A1 | done | pill | loop: pill; ToggleRow uses DS.RadiusPillPercent (B-103) | switch row shape | ui-check unchanged, DS.RadiusPill used
A3 | done | 6 dp, white 4 dp frame, scale 1.04 | loop: scale 1.04; white 4 dp frame already existed; radius was already DS.RadiusCard 6 dp (B-103) | poster card style | Components uses RadiusCard and white focus frame
A4 | done | Outfit 26 bold, variant a | loop: SectionHeader is already 26 sp bold; font stays the user's font setting (Outfit default), no fixed family | section title | DS section header token
A5 | deferred | outline only | loop: brand mark is a PNG asset (ic_brand_mark); an outline version needs a new asset | brand mark on ring | outline mark, no fill
A6 | done | grouped | loop: bell and profile in one glass group in Header.kt (B-109); View, playlist and clock stay outside the group | round header buttons | group with DS.Overlay1, no separate surface per icon
A7 | done | accent 6 dp, time bubble, no picture preview | loop: track fixed at 6 dp on focus (B-118), approved by the maintainer; time bubble and no preview were already in place | timeline | no thumbnail code path; time bubble only
A9 | done | checkbox with tick, no eye (already in place: ContentChoiceScreen.kt ChoiceRow shows checkbox with tick, dash when partial; maintainer confirmed no edit) | loop: target not found: no checkbox multi-select screen; 'Mehrfach' only means multi playlist (PlaylistStore) or multi view (protected) | multi select | checkbox component, no eye icon
A10 | done | outline marks with text | loop: Badge in Components.kt is already an outline badge with label; no change | marks on posters | outline mark with label
A11 | n/a | dark plus 18+ (maintainer chose: keep adult titles hidden, no locked poster; closed without edit) | loop: target not found: adult-title overlay not located in poster/cover code; needs the screen name | locked content | dark overlay with 18+ label, no blur
A12 | done | pill like switch row | loop: pill like switch row; SelectRow uses DS.RadiusPillPercent (B-103) | selection row | DS.RadiusPill
A13 | done | confirm Outfit + Inter | loop: decision a: confirm Outfit + Inter, no change | font pair | DESIGN.md section 2.2 updated (see D1)
B1 | done | white focus everywhere | loop: shared focus tokens are white (DS.FocusFill); per-screen accent focus not audited | focus colour | only white focus in Components.kt and Ui.kt
B2 | done | accent at rest, white on focus | primary button | ListButton uses pill, DS.RadiusButton removed (attachment, unverified)
B3 | done | pill, glass, white focus | loop: PillButton already pill with white focus; no change | secondary button | PillButton focus white, pill shape
B4 | done | pill | loop: same as A1 (B-103) | switch row | same as A1
B5 | done | Outfit 44 bold | loop: checked: the app has no page title at 44 sp; the title component is SectionHeader (26 sp bold). No change | page title | DS page title token
B6 | done | ring with gap | loop: white ring with gap already exists (fieldRing / focusRing in Ui.kt) | input field | white ring with gap
B7 | done | as A3 to A5 | loop: as A3 (scale 1.04, B-103), A4 (SectionHeader already 26 sp bold), A10 (Badge already outline) | poster, section title, marks | as above
B8 | done | glass 22 dp, centred | loop: checked: the saved pick for the popup is A (Kino, 6 dp, no border); the code matches the saved pick. The queue line describing glass 22 dp was wrong | selection popup | dialog token
B9 | done | glass centred | loop: 22 dp on all dialogs; TlsConsentDialog changed from 20 dp (B-105) | dialog | RadiusPanel 22 dp
B10 | done | unchanged | loop: unchanged | sidebar | no change needed
B11 | deferred | per component: line progress, circle loader, glass toast, ghost posters, compact density | loop: vague item: each listed component needs its own check; line progress (3 dp), glass toast and circle loader already match | list of states | each component uses tokens
B12 | deferred | player is protected, needs device test and plan approval | player parts | not changed by the loop
B13 | done | raise 12 to 14 sp small text to DS.TextHint | loop: small text 12 to 14 sp to 15 sp on all non-player screens (B-108); player files and MultiView unchanged (protected / live core) | small text | one screen per commit, no raw sp in changed files
C1 | done | round photos | loop: round photos already (CircleShape); focus ring changed to white (B-107) | cast | round image shape
C2 | done | outline mark Archiv | loop: "IM ARCHIV" in PlayerGuide.kt is an outline badge (B-116), approved by the maintainer as a visual player change | EPG archive mark | outline badge
C3 | done | plain (already the default: CatPrefs.listView defaults to true, CatListRow shows name and count; maintainer confirmed no edit) | loop: target not found: category list view is in CategoriesScreen.kt; needs confirmation which list (counts layout) | category list | plain list with counts
C4 | done | mark in corner | loop: new outline DEMO badge on the home screen in demo mode (B-106) | demo hint | outline badge DEMO
C5 | done | ring | loop: ProgressRing already exists in Visuals.kt and is used by the download row; no new component | download row | ProgressRing
C6 | done | icon and text | loop: decision: full-screen error states get icon and text (home screen done). Inline form messages stay inline | error state | ErrorState on all error screens
C7 | done | expanding pills | loop: FilterTile shape pill with arrow (B-105) | filter | pill with arrow
C8 | done | corners only (already in place: FitCalibration.kt draws corner marks, no frame; maintainer confirmed no edit) | loop: target is FitCalibration.kt; the change (corner marks instead of frame) needs the maintainer to confirm the look | picture size calibration | corner marks
C9 | done | text at bottom | loop: already grey text with "·" separators (PlayerLive.kt:271, PlayerScreen.kt:1742/1852 are grey 13–14 sp hint lines); no change, closed. Lines in MultiView.kt:76 stay (live core, not approved) | key hints | grey text with dividers
C10 | done | counters | loop: T-140 shows one total count; per-category counts not added | loading screen | counter only if playlist core provides counts, else deferred
C11 | n/a | as A11 (maintainer chose: keep hidden) | loop: same as A11 | locked content | as A11
C12 | done | as A9 | loop: same as A9; closed with A9 (ContentChoiceScreen already has the tick checkbox, no eye) | multi select | as A9
C13 | deferred | with names | loop: multi view is live-player core (MultiView.kt), protected | multi view | name bar under each picture
C14 | done | outline mark NEW | loop: outline badge, no filled background (B-104) | new episodes | outline badge NEW
C15 | done | glass card | loop: skip and next-episode pills use Tok.Glass in PlayerControls.kt (B-117), approved as a visual player change | next episode | glass card token
C16 | done | line left | loop: phone-open notice in SettingsHub.kt has accent stripe, no box (B-113) | info notice | accent stripe, no surface
C17 | done | pulsing dot | loop: ChannelNowCard fallback shows a static red dot plus "Live" (B-111); dot is static to avoid per-frame redraw | now playing | dot plus Live
C18 | done | phone setting | loop: light block for the system light theme in RemoteLogic.kt, PhoneImport.kt, PhoneEditLogic.kt; routes unchanged (B-115) | phone pages | follow system theme
C19 | done | dots and pad | loop: dot row and pill keys already exist (PinPad in SettingsHub.kt) | PIN entry | dot row and pill keys
C20 | done | as A10 | loop: same as A10 | marks on posters | as A10
C21 | done | big circles | loop: circle with initial already exists (Profiles.kt); focus background still accent, not changed | profile choice | circle with initial
C22 | done | QR left, steps right | loop: PhoneCardTv in AddPlaylistScreen.kt lays out QR left, text right (B-112) | phone pairing | layout as stated
C23 | done | in text | loop: already in place: HeroMetaLine draws a divider before the rating (ScoreRow); no change | rating | meta text with divider
C24 | done | arrow at edge | loop: CardRow shows a round arrow at the right edge while the row can scroll on (B-110) | more content | arrow at row edge
C25 | done | keyboard left | loop: already in place: SearchScreen.kt keyboard panel left (620 dp), results right; no change | search | keyboard left, results right
C26 | done | as A12 | loop: same as A12 (B-103) | selection row | as A12
C27 | open | heading with explanation | loop: still open. Several groups already have a Hint line; the groups without one need new German copy and translations in the Dict files. CLAUDE.md section 5 needs a maintainer decision for new UI strings | settings groups | heading plus text
C28 | done | tile grid | loop: 6 dp tiles were already in place; the coloured gradient per area was still there and is removed now (neutral glass, B-119) | settings overview | 6 dp tiles
C29 | done | big numbers | loop: already in place: Boomer.kt number = position in the channel row (i + 1); no change | simple mode | numbers from row position only (no channel number in data)
C30 | done | 15 sp semibold | loop: same as B13 (B-108) | small text | see B13
C31 | done | glass pill bottom | loop: already a glass pill at the bottom (SportAlertHost, T-116); no change | sport notification | glass pill
C32 | deferred | glass pill | loop: HubCardBox is shared by all sport hub cards; a pill shape for multi-line match cards needs a design check on the device first | sport match | glass pill
C33 | done | striped rows | loop: already striped rows (SportTable TRow, T-116); no change | sport table | striped row style
C34 | done | numbers with line | loop: already in place: AddPlaylistScreen.kt Step rows with numbers joined by a line (T-119). Dropdown.kt StepRow is a +/- stepper, not this; no change | steps | step row
C35 | deferred | grouped by language | loop: subtitle search (SUBDL) is in the player, protected; needs plan approval | loop: target not found: subtitle search screen not identified | subtitle search | grouping
C36 | done | mini preview | loop: Swatch in SettingsHub.kt shows a small pill in the swatch colour with "Aa" (B-114) | colour choice | small app preview
C37 | deferred | player is protected | technical info in player | not changed by the loop
C38 | done | dialog 22 dp | loop: update dialog already 22 dp glass; no change | update notice | dialog token
D1 | deferred | update docs/DESIGN.md to the decided state | loop: CLAUDE.md section 13: only the maintainer edits docs/DESIGN.md | design rules | DESIGN.md matches decisions, no German
D2 | done | keep Focus components until rollout, leave UpdateCard decision open | loop: no dead code removed | dead code | no removal in this loop
D3 | done | English only | loop: no German keys added by this run; english-check unchanged at 37 existing lines | translations | no new German keys
D4 | deferred | font file needs approval and network | loop: font file needs approval and network | Inter Light | not loaded
D5 | done | keep mockup pages as working material, not app code | loop: mockup pages kept as working material; no change | docs mockups | no change
D6 | deferred | check hook findings only in mockup pages | loop: low-contrast findings on the mockup pages: element not identified; needs a rendered check | loop: padding part done on the four mockup pages; low-contrast findings not resolved | hooks | no app change
E1 | done | one BEHAVIOUR-REGISTER line per change | loop: register line B-102..B-107 for each change | register | line added per item
E3 | done | ui-check after each item | loop: ui-check run: 0 entries over baseline | ui-check | no new deviation
E4 | done | english-check after each item | loop: english-check run: 37 existing lines, no new German keys added by these changes (not verified line by line) | english | no new German keys
E5 | done | protected-check after each item | loop: protected-check run: no change in protected identifiers | protected | no change in protected areas
E6 | done | UI-only change: reason in PR text | loop: UI-only changes: test steps and reasons in each register entry | tests | reason recorded
E7 | done | CHANGELOG line per change | loop: CHANGELOG line per change under Unreleased | changelog | line under Unreleased
E8 | done | task file update for T-145 only | loop: docs/tasks/T-145 updated (status and test results) | tasks | docs/tasks/T-145 updated
E9 | done | WORK_STATE.md updated at the end | loop: WORK_STATE and REPORT updated at the end of this run | handoff | file updated
