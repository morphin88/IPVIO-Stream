# T-520 – Plan (P2): one added title must not replace the whole list

**Status: plan only, nothing implemented. Needs the maintainer's approval** (CLAUDE.md sections 5 and 6: playlist core).
Depends on T-519 (done).

## Problem (checked in the code on `dev`, not measured)
`PlaylistStore.adopt` and `syncRefs` call `appendItems`, which builds `fresh + base` as a new list. Every job keyed on the list
identity then starts again (`LaunchedOnList`, the channel index, Live TV genres, the sport channels, the guide scan, Home), although
only one movie or series joined and the live channels did not change.

## Idea
- Keep the live list object stable while only movies or series are added.
- Keep titles that joined later in a small map of their own, read by the look-ups that need them.
- Two signals instead of one: "live channels changed" and "titles changed"; move the jobs to the one they need.

## Steps
1. Inventory every reader of `PlaylistStore.channels` and what it needs (live, titles, both).
2. Publish a stable live list derived from the shown list (same object while its content is the same); move live-only jobs to it.
3. Only then the separate map for adopted titles, with tests for order ("new" is read from the end of the list, adopted titles stand
   in front) and for favorites, history and resume rows.

## Risks
A reader that is missed does not see an adopted title (favorites or "Continue watching" row stays empty). Sublist, several playlists
and private categories filter the same list and have to be covered by tests.

## Effort
Step 2 is small and gives most of the gain; step 3 is a larger change.

## Question to the maintainer
Approve steps 1 and 2? Step 3 after the numbers of step 2.
