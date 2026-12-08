# Offline reminder alarms — 2026-12-09

## Understand / Plan

Replace notification-only reminder delivery with exact offline alarms and a supported full-screen notification Activity. Preserve caregiver-owned Room reminders and all earlier migrations. Use local wall-clock times and ISO weekdays (Monday=1, Sunday=7). Persist snoozes and unresolved occurrences independently of synced rows. No web/backend or live database change.

Platform references: [exact alarms](https://developer.android.com/develop/background-work/services/alarms), [time-sensitive notifications](https://developer.android.com/develop/ui/views/notifications/time-sensitive), [full-screen access](https://developer.android.com/about/versions/14/behavior-changes-14).

## Build

- [ReminderAlarmScheduler](../android/app/src/main/java/com/sih26003/smriti/data/alarm/ReminderAlarmScheduler.kt): `setExactAndAllowWhileIdle` with permission checks and an explicit inexact idle-capable fallback. Stable regular/snooze identities; bundle reconciliation, startup, permission return, boot, package replacement, clock/timezone changes restore schedules. Disable/delete cancels pending alerts and snoozes. Legacy PendingIntents are cancelled on upgrade.
- [AlarmReceiver and BootReceiver](../android/app/src/main/java/com/sih26003/smriti/data/alarm/AlarmReceiver.kt): local Room lookup and occurrence persistence, duplicate/stale-schedule guards, next recurrence scheduling, ten-second bounded partial wake locks, no network dependency. Boot restores unresolved ringing notifications and persisted snoozes (overdue snoozes fire shortly after restoration).
- [ReminderNotifications](../android/app/src/main/java/com/sih26003/smriti/data/alarm/ReminderNotifications.kt): high-importance alarm-category notification, system alarm sound, explicit immutable full-screen Activity intent, notification/full-screen access checks. A new channel avoids inheriting the old ordinary-notification channel configuration. Ringing is bounded to five minutes. Android decides whether to launch over the lock screen or show a heads-up notification.
- [ReminderAlarmActivity](../android/app/src/main/java/com/sih26003/smriti/ui/reminders/ReminderAlarmActivity.kt): non-exported, show-when-locked/turn-screen-on Activity without bypassing the secure lock. Scrollable high-contrast Compose UI: category/title, 32sp message, offline TTS plus Repeat Voice, and 80dp-minimum Done/Snooze controls. Uses an installed non-network TTS voice, English fallback, or readable text/ringtone if no voice exists. Sound stops for speech and releases on stop/disposal. Home/background retains a silent notification to reopen the unresolved alert. Screen-awake time is bounded to five minutes.
- [ReminderAlarmActions](../android/app/src/main/java/com/sih26003/smriti/data/alarm/ReminderAlarmActions.kt): Done records the occurrence UUID in Room logs/outbox and marks the alert handled in one transaction. Repeated/stale actions do not create duplicate logs or cancel newer alerts. Snooze persists a ten-minute deadline and uses a separate PendingIntent; the normal recurring schedule stays intact.
- [ReminderPermissions](../android/app/src/main/java/com/sih26003/smriti/ui/reminders/ReminderPermissions.kt): Reminders screen offers exact-alarm, notification and lock-screen access buttons with refreshed status on resume. No automatic broad battery exemption or device-policy changes.
- [Room migration](../android/app/src/main/java/com/sih26003/smriti/data/local/AppDatabase.kt): v3 → v4 adds reminder locale and the `reminder_alerts` table; earlier versions upgrade through the existing chain. Bundle ingestion saves locale for offline voice selection.
- Back behavior: subpages return toward Home; game Back releases quiz photos. The setup gate remains open. Active alarm Back explains Done/Snooze rather than closing; system Home is still available. Back at Patient Home keeps normal Android exit behavior.

## Test / Review

- `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug`: **BUILD SUCCESSFUL**, 55 tasks. Notification compatibility API/constant compile/lint errors found during development were fixed.
- 11 JVM tests pass: existing six game tests and [five reminder tests](../android/app/src/test/java/com/sih26003/smriti/data/alarm/ReminderTimesTest.kt) covering before/at due time, Monday/Sunday and weekly rollover, disabled/invalid/empty schedules, DST spring-forward and deterministic occurrence UUIDs. [Test report](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint report](../android/app/build/reports/lint-results-debug.html).
- Editor diagnostics: no Android errors. Existing target/dependency-version lint warnings remain; no lint errors.
- USB M2006C3LII: `adb install -r` returned **Success**, preserving existing app data. `am start -W` returned **Status: ok**, cold launch 5571ms. A subsequent PID check confirmed the app remained alive and MainActivity was resumed; sampled AndroidRuntime/SmritiAlarm error logs showed no crash.
- Device `dumpsys alarm` confirmed a `RTC_WAKEUP` operation targeting `.data.alarm.AlarmReceiver`, `window=0`, equal earliest/latest trigger, `flags=0x5`: native exact idle-capable scheduling is registered on the phone.
- UI hierarchy inspection showed the system lock screen, so subpage Back interaction was not verified on-device. No device unlock, actual patient completion, artificial medication alert or reminder time mutation was performed for testing.
- Not yet verified end-to-end: actual locked-screen audio/full-screen delivery, ten-minute snooze firing, reboot/Doze delivery, and Android 14+ special-access settings. Force-stopping the app prevents alarms until reopening; Room restoration requires the first device unlock after reboot. OEM battery/autostart restrictions and denied permissions may delay/suppress alerts. No claim of unconditional delivery is made.

## Document / Ship / Automate

Updated [Android README](../android/README.md) and [stage status](stage-status.md). Local debug delivery to the authorized phone is complete. Boot/system receivers restore alarms, and existing WorkManager jobs upload completion outbox events when connected. CI and additional runtime/lock-screen regression tests remain pending.
