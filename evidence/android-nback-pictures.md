# N-back · Pictures · 1 back

Date: 2026-12-09.

## Scope and implementation

- Added Games → N-back · Pictures · 1 back. Compare the current picture with the immediately preceding picture, not the first picture. Fixed 1-back; no automatic increase to 2-back or higher.
- Reference checked: <https://memory.game/games/nback-pictures-1/>. Reference describes one-at-a-time items and no time limit. This implementation chooses a 12-question session with six same and six different comparisons, randomly ordered.
- Explicit Start, unscored warm-up picture, large 80 dp Same/Different buttons, gentle answer feedback, explicit Next, final score and Play again. Self-paced; no background timer or automatic answer submission.
- Reuses all ten existing optimized offline WebP assets and shared picture renderer; 112 dp images. No new image downloads or runtime dependency.
- StateFlow/ViewModel retains session over rotation; scoped coroutine saves off the main thread, propagates cancellation, and guards repeated taps. Save failures allow retrying the same answer with its original latency.
- Each scored response records accuracy/latency in Room and queues patient-owned telemetry under supported MEMORY domain and local `game_mode=NBACK_PICTURES_1`. Independent fixed-level state avoids changing other games' adaptive difficulty. Backend does not currently receive separate mode metadata; no distinct web mode reporting is claimed. No Room migration needed.

## Validation

- `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL in 28s**, 55 tasks, 21 executed / 34 up-to-date.
- **24 JVM tests passed**, zero failures/errors: 4 N-back + 4 picture-sequence + 5 word-list + 6 game-model + 5 reminder-time.
- New tests cover unscored warm-up/invalid indices, immediate-previous comparison, balanced valid sequences over 100 seeds and reproducibility.
- Editor diagnostics: no errors on new screen and ViewModel. Existing Gradle deprecation warnings remain. No Detekt/ktlint tasks configured; used existing project lint and tests.
- [Tests](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint](../android/app/build/reports/lint-results-debug.html), [APK](../android/app/build/outputs/apk/debug/app-debug.apk). Generated outputs can change with later builds.

## Device delivery

- USB-connected Redmi M2006C3LII: `adb install -r` returned **Success**, preserving app data.
- `adb shell am start -W -n com.sih26003.smriti/.MainActivity`: **Status ok**, COLD launch, TotalTime 5031 ms; process present and MainActivity reported resumed.
- No synthetic responses submitted. Full gameplay, offline restart, rotation, accessibility and live backend delivery remain manually unverified.
