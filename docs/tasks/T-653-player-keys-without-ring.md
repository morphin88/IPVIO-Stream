# T-653: Player keys: filled, without the ring

Status: implemented, **not device tested**.

- Goal and approval (maintainer, 26 Dec 2026): the marked key in the player is only filled white; the ring around it goes.
- Scope: the round keys of the player (`PDiscButton`). "Outline only" keeps the ring, else its cursor would be invisible.
- Affected files: `PlayerControls.kt` (protected area, approved by this request), `DESIGN.md` section 3.
- Test steps (Fire TV): film, series and Live TV player: walk all keys with the cursor in the focus looks "White", "Accent colour"
  and "Outline only"; the cursor is always visible, also on Play / Pause.
- Website: no page change.
