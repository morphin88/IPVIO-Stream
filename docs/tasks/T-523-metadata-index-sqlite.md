# T-523 – Plan (P14): metadata index in SQLite

**Status: plan only, nothing implemented. Needs the maintainer's approval** (storage format, CLAUDE.md sections 5 and 6).

## Problem (audit; not measured)
The stored metadata (`files/meta3`: one file per title and the slim index `_slim.idx`, `Meta.kt`) is read into memory as a whole;
the work grows with the number of titles with metadata.

## Idea
An SQLite table next to the existing files: key, the slim fields as columns, the full answer as before. The old files stay readable;
they are copied over in the background and only removed in a later version.

## Steps
1. Measure load time and memory of the index on the stick with a large library.
2. If it matters: ADR with format and migration, then implementation behind a test-build switch, comparison tests.

## Risks
Loss of metadata only costs new TMDB requests (no user data), but a broken migration would make every start slow. Backup content
must not change.

## Question to the maintainer
Approve step 1 only?
