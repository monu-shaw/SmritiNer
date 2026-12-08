# Android logout / change patient — 2026-12-09

## Understand / Plan

Add a logout option as the last section of Caregiver so another patient can pair on the same tablet. Preserve queued offline telemetry without allowing it to upload under a different patient. No backend logout or cloud data deletion is involved; pairing is a local patient association, not a caregiver web authentication session.

## Build

- [Caregiver screen](../android/app/src/main/java/com/sih26003/smriti/MainActivity.kt): final 80dp Log out / Change patient button, confirmation, progress/error state, and explanation of local cleanup versus retained unsent records. Successful removal of the profile returns the existing app gate to Patient Setup for a six-character alphanumeric code or demo mode.
- [PatientSync.logout](../android/app/src/main/java/com/sih26003/smriti/data/PatientSync.kt): serializes with pairing and in-flight sync, clears patient profile, sessions/adaptive state, reminders/logs/alerts, game configs and family cards. Deletes files only from the app-owned family_photos and quiz_photos directories, cancels regular/snoozed alarms and notifications, and preserves cloud data. Photo cleanup failures are reported while the old profile is still available for retry (already-deleted files cannot be rolled back).
- [DAO](../android/app/src/main/java/com/sih26003/smriti/data/local/TelemetryDao.kt): outbox records are retained with their original patientId; pending count includes only the current paired patient. Re-pairing the same patient immediately requests a sync; another patient's batch query cannot select these events. Retained outbox payloads are not exposed on the new patient's caregiver screen.
- [Scheduler](../android/app/src/main/java/com/sih26003/smriti/data/alarm/ReminderAlarmScheduler.kt) re-reads current reminders inside a Room transaction before reconciling. [Receivers](../android/app/src/main/java/com/sih26003/smriti/data/alarm/AlarmReceiver.kt) recheck reminder existence and serialize alert publication with logout cleanup. Late manual reminder completions ignore removed/disabled reminder IDs.
- No new Room schema version, credential changes or web edits were needed. Unpaired periodic WorkManager runs safely do nothing; existing connected sync remains available after the next pairing.

## Test / Review

`source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL in 12s**, 55 tasks. Eleven existing JVM tests cover games and alarm timing; they do not constitute a logout integration test. Editor diagnostics report no Android errors. [APK](../android/app/build/outputs/apk/debug/app-debug.apk), [test report](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint report](../android/app/build/reports/lint-results-debug.html).

Reviewed patient-owned outbox filtering, serialization with bundle pulls, alarm cancellation, photo cleanup scope, profile-driven navigation reset, and confirmation messaging. No real-patient logout was executed for testing because that would remove the phone's local patient data. Switching between two real patient codes, queued-record restoration on re-pairing, and logout during background sync remain runtime checks.

## Document / Ship / Automate

Updated [Android README](../android/README.md), [evidence index](README.md), and [stage status](stage-status.md). A debug APK is built locally; installation and runtime logout are not performed in this task. Existing periodic/event sync handles patient-owned queued events after pairing. CI/logout integration automation remains pending.
