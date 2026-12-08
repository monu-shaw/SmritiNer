# Manual game speech and circular Listen control

Date: 2026-12-09.

- Removed automatic TTS prompt/feedback announcement from the shared screen for Memory, Attention, Daily routine, Patterns and Identify Family. The other three games have no TTS calls and remain silent.
- Speech starts only in the Listen button click callback, guarded by offline voice readiness, nonblank text and RESUMED lifecycle. No queued auto-play while an engine initializes.
- Changing question/feedback stops an existing utterance without starting another; speech also stops on pause and shuts down when the screen is disposed.
- Replaced the wide rounded text button with a true circular 72 dp button, 36 dp vector speaker icon and accessible name `Listen`. Icon uses theme tint; no bitmap/new dependency. Existing offline-voice-unavailable explanation retained.
- Native reminder alarm automatic speech and Repeat Voice controls intentionally unchanged: request concerns games.
- Kotlin specialist guidance informed lifecycle-managed engine cleanup and click-only speech.
- Validation: `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug` — **BUILD SUCCESSFUL in 20s**; 24 JVM tests pass, zero failures/errors; no editor errors on changed screen. Existing Gradle deprecation warnings remain. No Detekt/ktlint tasks configured.
- Static search confirms only one game `speak()` call remains, inside the explicit replay callback. Audible behavior and button appearance have not been manually verified on device; current tests do not exercise TTS audio or Compose interactions.
- USB `adb install -r android/app/build/outputs/apk/debug/app-debug.apk` returned **Success** on the connected phone, preserving app data. No patient switching or generated game responses were part of this update. Manual audio/UI verification remains pending.
