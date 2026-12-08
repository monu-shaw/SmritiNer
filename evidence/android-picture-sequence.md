# Picture sequence · Forward

Date: 2026-12-09. Scope: Android offline picture-sequence game and USB debug delivery.

## Implementation and decisions

- Added Games → **Picture sequence · Forward**. Matches the reference's one-at-a-time presentation followed by tapping pictures in the same order: <https://memory.game/games/pictures-forward/>.
- Starts at length 2 on first use, increases one after a completely correct ordered answer, decreases one after a wrong answer, clamps to 2–6. Subsequent visits resume the independently saved level.
- Two seconds per displayed picture; foreground-only timer pauses when not RESUMED. ViewModel retains round/index over rotation. Start and Next are explicit, recall has no time limit, Undo permits correcting accidental taps before Check.
- Each round uses n distinct pictures and two distractors. Original sequence is absent from recall until feedback on a wrong answer. Gentle feedback, no harsh sound.
- Images: 112 dp presentation, 80 dp choices inside 112 dp touch buttons, 48 dp ordered-answer thumbnails. Scrolling wrapping layout supports narrower screens and large text.
- All 10 originals from [assets](../assets) imported as correctly encoded WebP resources into [drawable-nodpi](../android/app/src/main/res/drawable-nodpi). Four misleading JPG filenames actually contain AVIF; converted before bundling for Android 10 compatibility.
- Original input bytes: **9,580,024**. Bundled image bytes: **83,820** (about 99.1% smaller), maximum dimension 256 px. Originals unchanged. No network image fetching or full-resolution bitmap decoding in play. Reproducible [import script](../android/import-sequence-assets.py) uses Pillow and heif-thumbnailer; no new runtime dependency.
- Results and latency stored in Room and patient-owned outbox, using the backend-supported MEMORY domain plus local `game_mode=PICTURES_FORWARD` metadata. Independent adaptive-state key; no changes to original MEMORY staircase. Backend transport currently only sends supported session fields, so separate picture-mode reporting on web is not claimed.

## Verification

- Command: `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug`.
- Final run: **BUILD SUCCESSFUL in 25s**, 55 tasks (16 executed, 39 up-to-date).
- **20 tests, 0 failures/errors:** 4 picture-sequence, 5 delayed-word-list, 6 game-model, 5 reminder-time tests. New tests cover all levels across 30 seeds, distinct asset IDs, distractor membership, exact order/partial/extra answer grading and difficulty bounds.
- [Test report](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint report](../android/app/build/reports/lint-results-debug.html), [debug APK](../android/app/build/outputs/apk/debug/app-debug.apk). Generated outputs may be replaced by later builds.
- Editor diagnostics on new screen/ViewModel: no errors. Existing Gradle deprecation / SDK-tool metadata warnings remain; lint success does not mean zero warnings.
- No Detekt or ktlint tasks are configured; used project lint and JVM tests, without adding new lint infrastructure.

## Device verification

- Connected Redmi M2006C3LII detected with ADB. `adb install -r android/app/build/outputs/apk/debug/app-debug.apk` returned **Success**, preserving app data.
- `adb shell am start -W -n com.sih26003.smriti/.MainActivity`: **Status ok**, COLD launch, TotalTime 5168 ms. Process present; dumpsys reported MainActivity as resumed.
- Sampled crash buffer contained no Smriti crash (an unrelated historical permission-controller crash was present).
- No patient data reset, logout, or synthetic answer submission was part of this check. Full game playthrough, rotation/background timing, TalkBack, tablet layout and offline reboot are not yet manually verified.
