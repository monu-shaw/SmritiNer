# Android pairing and offline sync — 2026-12-09

## Understand / Plan

Implemented against [OpenAPI](../web/openapi.yaml) and inspected backend-generated rounds/family-card option shapes. Preserve local data during Room v1 → v2 migration; isolate pre-pairing/demo telemetry from real patients. Commit a paired profile only after the bundle and valid photo files are cached. No backend or database changes were needed.

## Build

- [Room entities and migration](../android/app/src/main/java/com/sih26003/smriti/data/local/AppDatabase.kt): patient profile, game configuration, family-card tables; reminder day masks; patient-owned outbox rows.
- [PatientSync](../android/app/src/main/java/com/sih26003/smriti/data/PatientSync.kt): pairing, transactional authoritative bundle replacement, staged photo downloads, acknowledged outbox deletion, stable UUID retries, and pull independent of queued uploads.
- [Worker](../android/app/src/main/java/com/sih26003/smriti/data/OutboxSyncWorker.kt): connected-network startup/event jobs and 15-minute periodic refresh with retries.
- [Alarms](../android/app/src/main/java/com/sih26003/smriti/data/ReminderAlarms.kt): reschedule changed/deleted reminders, weekday handling, reboot/time changes, notifications, exact scheduling when permitted and inexact fallback.
- [Compose UI](../android/app/src/main/java/com/sih26003/smriti/MainActivity.kt): large setup controls, cached dynamic activities and family-face questions, background downsampled photo decoding. Performance skill influenced off-main-thread I/O/JSON/decoding and keyed lazy items, without adding collection stability annotations. No performance benchmark was performed.

## Test / Review

- `source android/dev-env.sh && gradle -p android assembleDebug`: passed during implementation.
- `gradle -p android -PBASE_URL=http://127.0.0.1:3000 assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL**, 51 tasks; unit tests **NO-SOURCE**. Lint report: [HTML](../android/app/build/reports/lint-results-debug.html).
- Editor diagnostics: no errors found for Android project.
- Host backend connectivity: HTTP 307 from `http://127.0.0.1:3000` (root redirect; not evidence of successful patient API operations).
- USB device: M2006C3LII detected and authorized. `adb install -r` returned **Success**, preserving existing app data. `am start -W` returned **Status: ok**, **LaunchState: COLD**, activity `com.sih26003.smriti/.MainActivity`, total startup time 6495 ms. Subsequent PID check confirmed the app process remained alive; sampled AndroidRuntime error logs contained no startup crash. USB reverse port 3000 was configured; this debug APK uses `http://127.0.0.1:3000`.
- Reviewed retry/idempotency, snapshot-only deletion, profile commit ordering, failed photo cleanup, canceled/disabled alarm handling, and migration data preservation. Old unowned outbox events are retained locally rather than attributed to the newly paired patient.
- Not yet verified end-to-end: a real pairing code, offline photo/game restart, server retry/duplicate behavior, alarms during idle/reboot. Generated round objects have no strict per-domain schema; supported option/answer, target, sequence, and grid shapes are rendered, with bundled-game fallback otherwise.

## Document / Ship / Automate

Updated [Android README](../android/README.md) with emulator/LAN/USB configuration and repeatable commands. Local debug delivery to the authorized USB phone is complete; production deployment is not part of this task. Recurring connected sync is automated in WorkManager. CI and automated integration tests remain pending.
