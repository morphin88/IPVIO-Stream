# T-231 – Player buttons zoom inside their focus node (focus audit B5, rest of T-229)

Goal: the round player buttons and the skip pill zoom like every other component since T-229. The focus search then sees
their real size, while the look stays the same. Branch `claude/wonderful-tesla-y5i03c` (PR #341, after T-225 to T-230).
Maintainer approval for the protected area (player, CLAUDE.md section 5): 11 Dec 2026.

## Changes

| Component | Change | File |
|---|---|---|
| `PRoundButton` (round control buttons of the player bar: "Channel list", "TV guide", "Play" / "Pause", seek, menu and the rest) | `graphicsLayer { scaleX = sc; scaleY = sc }` replaced by `focusZoom { sc }` in the same place of the chain | `PlayerControls.kt` |
| `PSkipPill` (skip pill: "Skip intro", recap, credits, "Next episode") | same | `PlayerControls.kt` |
| `focus-check.py` | the two `KNOWN_OPEN` entries removed: the check now fails on any zoom before a focus node, the player included | `.claude/scripts/focus-check.py` |

`PlayerScreen.kt` and the player logic are not touched. No text, no protected name, no stored value changed.
Zoom factor, animation, colours and focus look are unchanged: `focusZoom` draws everything after it (clip, background,
border, focus overlay) zoomed about the centre, exactly as the layer did.

## Acceptance criteria

- The focused player button and the skip pill look as before (same zoom, same white surface).
- Up from the control bar to the skip pill, and Left / Right along the bar, move by the real button size.
- `focus-check.py`: 0 findings, 0 known open.

## Risks

- Low. The same change runs in 38 components since T-229. The player bar has no scrolling parent, so the
  bring-into-view part of `focusZoom` changes nothing there.

## Checks

- Ran: kotlinc syntax check of `PlayerControls.kt` (0 syntax errors); `focus-check.py` 0 findings, 0 known open;
  behaviour-check; `FocusZoomLogicTest` (unchanged, covers the zoomed rectangle).
- No new JVM test: the change is in Compose drawing and focus search, which a JVM test without Android cannot reach.
  The script check (TESTING T75) guards it. Device steps: `docs/BEHAVIOUR-REGISTER.md` B-251.
- Not run: Gradle build, device.
- Status: done, not device tested.
