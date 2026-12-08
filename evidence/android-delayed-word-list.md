# Word list · Delayed — 2026-12-09

## Understand / Plan

User requested an offline Android word-recognition game: n=1–6 target words, each 4–8 alphabetic letters, a three-second gap, then n+2 choices. Exactly correct selection raises n by one; an incorrect selection lowers it, clamped to 1–6. Reference inspected: [Memory.game](https://memory.game/games/wordlist-delayed/). Its study/ready/multi-select/check interaction informed the flow; this implementation uses the user's three-second blank pause rather than the reference site's intervening task. No source code or assets were copied.

## Build

- [Round model](../android/app/src/main/java/com/sih26003/smriti/ui/games/DelayedWordList.kt): bundled 48-word vocabulary; unique targets plus exactly two distractors; shuffled choices; set-equality scoring; immediate ±1 difficulty changes bounded to 1–6.
- [ViewModel](../android/app/src/main/java/com/sih26003/smriti/ui/games/DelayedWordListViewModel.kt): loading → memorize → 3-second gap → recall → feedback → next round. Study time is self-paced via I'm ready. Selection is capped at n and Check is enabled only for exactly n choices. Progress, choices, countdown and pending save state survive Activity recreation through the ViewModel. The lifecycle-aware countdown pauses in the background; process-death restoration of an unfinished round is not implemented.
- [Screen](../android/app/src/main/java/com/sih26003/smriti/ui/games/DelayedWordListScreen.kt): added to Games; scrollable wrapping layout, 26sp+ word choices, 72dp-minimum choices and 80dp-minimum main actions, selection semantics and polite encouraging feedback. Original words are absent from the rendered recall UI until feedback. No network, image or TTS dependency.
- [Repository](../android/app/src/main/java/com/sih26003/smriti/data/local/SmritiRepository.kt): each checked round atomically records correctness/latency and the next level. Difficulty persists under local adaptive key WORDLIST_DELAYED, independently of MEMORY's existing two-up/one-down staircase. Session telemetry uploads through the supported MEMORY domain; the existing backend does not store a distinct word-list mode or its independent difficulty. This mode does not send adaptive-parameter updates that could overwrite the other Memory game's difficulty. Logout already clears its local adaptive state. No Room migration/backend change needed.

## Test / Review

- `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL in 16s**, 55 tasks. No Android editor errors.
- [Five new tests](../android/app/src/test/java/com/sih26003/smriti/ui/games/DelayedWordListTest.kt): vocabulary character/length/uniqueness constraints; all levels across 30 deterministic seeds; exact-set grading rejecting missing/extra/wrong words; one-correct-up/one-wrong-down bounds; invalid starting-level clamping and three-second gap constant.
- Total: 16 JVM tests (5 word list + 5 alarm + 6 existing game tests), zero failures/errors. [Test report](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint report](../android/app/build/reports/lint-results-debug.html), [APK](../android/app/build/outputs/apk/debug/app-debug.apk).
- Reviewed duplicate-submit guard, failed-save retry feedback, offline vocabulary, separate difficulty namespace and existing sync-domain compatibility. Runtime countdown/rotation, screen-reader and phone/tablet visual checks are not performed; tests do not establish those behaviors end-to-end.

## Document / Ship / Automate

Evidence index/status and Android README updated. Local debug APK is built, not installed in this task. Existing event/periodic WorkManager uploads supported Memory telemetry when connected. No CI or device UI test automation added.
