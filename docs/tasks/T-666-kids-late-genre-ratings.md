# T-666 Kids titles recognised late wait for their age rating until the next start

## Problem
With the Kids hub on, a title whose genre is detected after the age ratings have started stays out of the hub until the
loading runs again. Named as a known follow-up when T-661 was merged (pull request #587).

## Cause
`SmartCatFetch.ages` takes its titles once, from what the genre detection (`Classifier`) knows at that moment. The detection runs
beside the loading and was never waited for. Before T-661 the ratings came after all list pages, which gave it more time.

## Change
- `PassSignal` (in `ClassifierLogic.kt`): lets others wait until the newest pass has ended, also when a new one replaces it.
- `Classifier.awaitDetection()`: returns when the detection of the current list has ended or given up; the daily metadata
  refresh after it is not waited for.
- `SmartCatFetch.restart`, Kids hub on: after the remaining list pages, wait for the detection, then ask the ratings once more.
  Only titles without a fresh rating are asked. A stopped list loading (no connection, key refused) skips this.

## Risks
- Visible effect (CLAUDE.md section 6, needs the maintainer's approval): more kids titles appear in the same start, and the
  line "n of m age ratings have been requested" starts a second time.
- The late titles are asked when the detection ends, not one by one while it runs.
- A title whose rating request keeps failing can end the second pass too (the give-up rule is unchanged); titles sorted after it
  then wait for the next loading.

## Test results
- `testDebugUnitTest`: all passed (new `PassSignalTest`); `assembleDebug` succeeded. Not device tested.

## Status
Done in code. Device test open.
