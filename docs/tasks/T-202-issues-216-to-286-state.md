# T-202 – Open issues #216 to #286: state check (10 Dec 2026), no code change in this task

Done in one pass at the maintainer's request ("go through everything alone, recap at the end"). Rules kept: no comment, no label, no close, no pull request. Code changes of this pass have their own tasks (T-200 #218, T-201 #286; earlier in the session T-184 to T-199).

**Important finding:** earlier sessions already worked many of these issues on their own branches `claude/issue-N` (see `docs/tasks/WORK_STATE.md`, "HANDOFF 2026-12-09"). They are **not merged into `dev`**. Duplicates with this session are listed below; the maintainer decides which version to take.

| Issue | State | Where | Note |
|---|---|---|---|
| #210 fixed start channel | **two implementations** | `claude/issue-210` (T-164, B-156) and this branch (T-198, B-192) | same file names (`StartChannelLogic.kt`, its test) clash on merge; take one |
| #211 Arabic texts | an earlier session wrote "already on dev (ar-SA requested), no change"; this branch adds a region fallback (T-199, B-193) | this branch | the region fallback is a different, additional step |
| #216 guide category order | fixed, not compiled | `claude/issue-216` c75ee24 (T-165, B-157) | nothing redone |
| #217 playlist re-read at start | analysis, needs the diagnostics log | `claude/issue-217` (T-166) | candidate causes A (mode "every start" by design), B (stored list never used), C (database mode) |
| #219 "Recently added" row | analysis, decision A/B/C needed | `claude/issue-219` (T-167) | |
| #221 guide preview | implemented (T-168, B-173) on `dev` | `dev` | |
| #223 subtitle list | download counts on `dev` (CHANGELOG); the smaller text is **not checked** | `dev` | |
| #231 archive day column | fixed (T-154, B-154) on `dev` | `dev` | |
| #246 manual guide per channel | this branch (T-187, T-188) | also `claude/issue-246` | not compared |
| #248 phone layout | plan: clarify what it means (T-177) | `claude/issue-248` | the issue body is empty ("null"); needs the reporter |
| #250 hidden series | fixed (T-153, B-146) | `dev` / `claude/fix-250-series-continue-watching` | |
| #284 untranslated labels | one label fixed (T-181, B-182); the test that "catches" them is not built | `dev` | |

## Not done in this pass, with the reason

- **#220 (65 titles in Categories, 619 in Settings):** The categories page shows the number of **cards** (titles merged by name, language and quality) in the database mode (`CatCounts`); Settings counts **entries**. A drop from 619 to 65 is far more than quality merging explains, so it is **unexplained**. Needs: playlist type, device, the category name, the diagnostics line "memory: heap … budget …", and whether the playlist runs in the database mode. Related: #194 (large lists). Not changed: counting and database code are protected storage/cache areas.
- **#224 return to the movie or series page after playback ends:** `PlayerScreen.onEnded` only plays the next episode (when "next episode" is on); for a movie, or the last episode, nothing happens, so the player stays on its last frame. A fix is a few lines (leave the player when nothing follows), but it changes what every user sees at the end of a film (no more last frame, credits, "next episode" cards) and touches the protected player. **Decision needed**: always, or a switch (default off)? Not changed.
- **#225 search button on Categories:** previously skipped on purpose (WORK_STATE, 7 Dec): needs wiring through `MainActivity` and the pill row focus; the screen is `CategoriesScreen.kt`. Not changed.
- **#240 configurable remote shortcuts:** a large feature with a long list of open questions (actions, defaults, conflicts, backup). Plan first; touches the player's key handling. Suggested first slice: the long-press OK "last channel" action of #239 is a separate issue. No plan written yet; **decision needed** on the action list.
- **#279 automatic Drive backup, #280 Drive as recording target, #281 download of archived programs:** wishes marked "not decided" in the issues themselves. All three need decisions (interval, Wi-Fi rule, retry, whether recordings stay local, provider terms for archive downloads) and touch backup/storage formats (CLAUDE.md sections 5 and 6). Nothing built. They share a foundation (WorkManager upload to the `drive.file` scope, `DriveSync.kt`), so one plan for #279 and #280 would cover the common part.
- **#283 narrower sidebar:** the sidebar already has a narrow form: Settings > View > Sidebar > "Immer mit Text" **off** shows icons only (`Ui.kt`: collapsed 92 dp, open 250 dp). The reporter's screenshot is not readable here, so whether the wide form is meant is **unverified**. Possible follow-up: a narrower open width (a design value) or a note in the reply. No change.
- **#285 Watch Next row and two aspect modes:** the reporter offers a pull request. Watch Next (Android TV `TvContract` / `androidx.tvprovider`) is a new dependency and a manifest change: needs approval (CLAUDE.md section 6). The aspect modes (16:9, original size) are small but in the protected player; adding them at the end of the list keeps saved settings valid. **Decision needed**: accept the offered pull request (the maintainer's reply on #255 shows the process: rebase on `dev`, one topic per PR, no version bump).
- **#190 write back to Trakt:** skipped by the maintainer's decision.
- **#182:** duplicate of #99 (Arabic and keyboard); both are done in code, waiting for feedback.

## Next step (needs the maintainer)
Decisions: which `issue-N` branches to merge, #210 (two versions), #224 (always or switch), #285 (accept the pull request), #279 to #281 (priority and plan), #240 (action list). The list of translations needed before a release is in the tasks of this pass (T-198, T-201 add new German texts).
