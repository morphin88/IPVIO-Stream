# T-521 – Plan (P3, P11): do not rebuild all of Home for new genre progress

**Status: plan only, nothing implemented. Needs the maintainer's approval** (larger change to Home).

## Problem (checked in the code on `dev`, not measured)
`HomeScreen` takes a new `Classifier.version` into its cache key (at most every 45 s, in a quiet moment). `buildHome` then builds
all rows again, and in the database mode `HomeDb` and the browse facets read the metadata of all titles again.

## Idea
- A stable base part (history, favorites, provider rows, newest) keyed on the list and the settings only.
- Small parts that depend on the metadata (Top lists, genre rows, trending), each with its own key.
- One shared, incrementally filled metadata cache for Home and the browse pages.

## Steps
1. Measure with the existing `StartPerf` and `Diag` lines how long `buildHome` and `HomeDb.lists` take on the stick.
2. Split `buildHome` into pure parts with a comparison test (old and new give the same rows).
3. Give the parts their own keys; then the shared cache.

## Risks
Rows that depend on each other (deduplication between rows) can change order or content; focus memory on Home depends on stable rows.

## Question to the maintainer
Approve step 1 and 2 (no visible change)? Steps 3 after the measurement.
