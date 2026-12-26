# T-381 - Genre detection counts only what TMDB answered

## Problem

`Classifier.run` added every batch to the counter, also when the requests had failed. A failed request stores nothing, so the next start began far lower. Seen on a phone with 48,744 movies and series: about 40,000 on the counter, about 13,500 at a later start. The most likely cause is that the network was cut or TMDB answered 429 while the counter ran on; which of the two is not confirmed.

The slim index was written only every 2,400 titles and at the end of a pass, which is lost when the system ends the app.

## Change

- `MetaRepo.httpGet` counts TMDB requests without a usable answer (I/O error, 429, 5xx) and notes a refused key (401).
- A batch with such a failure counts only its finished titles; the others are retried after 5 s, doubled each time, at most 6 attempts. A refused key ends the pass.
- A failed second search for a title ending in a year no longer stores "not found".
- The index is written every 500 finished titles (at most once a minute) and in `onStop`, one writer at a time, never before it was read, and not after it could only be read in part for lack of memory.

No new text, no format change, no new dependency.

## Not changed

Batch size, pauses, the wait while something plays or keys are pressed, and the 30-day expiry (T-226, needs approval).

## Tests

`ClassifierLogicTest`. Device: B-440 in `docs/BEHAVIOUR-REGISTER.md`.

Emulator, 241 test titles, TMDB not reachable: before the change the pass reported its end after 241 failed requests with 0 titles stored; after it the counter stayed at 0. With a made-up key the pass stops.
