You are working on the IPVIO Stream redesign on branch ui/loop-redesign-r1-7. Read CLAUDE.md and docs/DESIGN.md first.

Rules:
- Work only on the item given below. Keep unrelated code untouched.
- Decide every open question yourself, using docs/DESIGN.md. Write the decision into the item's line in QUEUE.md and into the commit message.
- Never change protected areas (CLAUDE.md section 5): PlayerScreen.kt and the player parts, SharedPreferences names and keys, backup keys, manifest components, phone-remote routes.
- Never add German text in code, comments or docs. Use the English column of the dictionaries.
- Use DS / Look tokens and shared components. No new Color(0x...) or raw RoundedCornerShape numbers outside Ui.kt, Look.kt and Brand.kt.
- Focus is white, scale 1.04, 160 ms, no shadow.
- Add one line to docs/BEHAVIOUR-REGISTER.md for the change and one line to CHANGELOG.md under Unreleased.
- Do not build, do not commit, do not push. The driver commits.
- When finished, reply with: item ID, files changed, decision taken, acceptance check result. If the item cannot be done safely, reply with status deferred and the reason.
