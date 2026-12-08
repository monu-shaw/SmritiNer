# Android patient app

[Documentation home](../README.md) · [Games](../games.md) · [Operations](../operations.md)

## Stack and build

Application ID: `com.sih26003.smriti`. Kotlin/Compose/Material 3, Room, WorkManager, Android TextToSpeech and AlarmManager. Min SDK 26; compile/target SDK 36. Current pins: AGP 9.0.1, Kotlin plugin 2.2.10, Room 2.7.1, WorkManager 2.10.1; see [version catalog](../../android/gradle/libs.versions.toml).

Dependency wiring is manual through Application and ViewModel factories; networking uses HttpURLConnection on coroutine IO dispatchers. Planned Hilt/Ktor/Retrofit/Vico/Bhashini integrations should not be assumed implemented.

```bash
source android/dev-env.sh
gradle -p android assembleDebug testDebugUnitTest lintDebug
```

The [environment helper](../../android/dev-env.sh) uses this checkout's local JDK 21, SDK and Gradle installations; it does not install tools on a fresh clone. Java source compatibility is 17. Install SDK Platform 36 and an AGP-compatible toolchain on a new machine. Do not assume a Gradle wrapper exists.

Output: [debug APK](../../android/app/build/outputs/apk/debug/app-debug.apk), generated only after building.

## Backend configuration

[Build configuration](../../android/app/build.gradle.kts) resolves BASE_URL from Gradle `-PBASE_URL`, then android/local.properties, then the checked-in fallback `http://192.168.42.232:3000`. It is build-time configuration: rebuild and reinstall after changing it.

Physical phones need the host's reachable LAN address. Standard emulator localhost is `http://10.0.2.2:3000`; USB reverse can use `http://127.0.0.1:3000`. See [USB setup](../operations.md). HTTP is enabled for local development; use HTTPS for deployment.

## Patient workflow

1. On first launch, enter the six-character alphanumeric pairing code and tap Connect Tablet, or explicitly select Offline Demo Mode.
2. Real pairing posts the code and caches the bundle/photos before committing the profile. It cannot first complete offline.
3. Home offers everyday actions; Games contains all eight modes; Reminders includes permission access; Caregiver shows a local summary.
4. Answers and reminder completions persist locally. Connected WorkManager jobs upload the patient-owned queue.
5. Caregiver → final Log out / Change patient section clears the local profile/cache/history and cancels old alarms, returning to setup.

Logout does not delete cloud history. Pending outbox rows retain their original patient ID and upload only when the same patient is paired again; they are never assigned to the next patient. No export/retention workflow for permanently abandoned pending records is implemented.

Back from subpages returns toward Home. An unresolved alarm requires Done or Snooze instead of dismissing through Back. System Home remains available: this is not kiosk/device-owner enforcement. Do not assume the Caregiver screen is a PIN-protected security boundary.

## Local storage

[Room database](../../android/app/src/main/java/com/sih26003/smriti/data/local/AppDatabase.kt): `smriti-local.db`, version **4**, explicit 1→2→3→4 migrations.

| Table | Purpose |
| --- | --- |
| patient_profile | Identity, pairing credential, language and sync timestamp |
| game_configs / family_cards | Cached rounds, family metadata and local photo paths |
| game_sessions / adaptive_state | Scores, latency, played level and adaptive state |
| reminders / reminder_logs | Schedules and completions |
| reminder_alerts | Durable ringing/snooze state |
| sync_outbox | Stable UUID-keyed pending patient telemetry |

See [entities](../../android/app/src/main/java/com/sih26003/smriti/data/local/Entities.kt). Family photos use internal `family_photos/`; active quizzes use private `quiz_photos/` snapshots to avoid sync deleting an active photo. App backups are disabled, but Room is not configured as an encrypted database.

The ten picture-game images are bundled WebP, max dimension 256 px, in [drawable-nodpi](../../android/app/src/main/res/drawable-nodpi). [Asset importer](../../android/import-sequence-assets.py) uses Pillow and heif-thumbnailer, including AVIF originals mislabeled as JPG, and leaves its input unchanged. The original root assets directory is currently absent; restore the original files there before running the importer. It is not needed to build/play the already bundled games.

## Offline alarms and speech

[Scheduler](../../android/app/src/main/java/com/sih26003/smriti/data/alarm/ReminderAlarmScheduler.kt) reconciles active reminders after sync/startup, boot after unlock, app update, time/time-zone and exact-access changes. Days use Monday=1 through Sunday=7; times are device-local.

Exact access enables setExactAndAllowWhileIdle; without it scheduling falls back to inexact alarms. Reminders → Offline reminder access exposes applicable exact/notification/full-screen settings. Android version, channel settings and OEM restrictions can prevent timely full-screen delivery; no unconditional delivery guarantee is made.

The alarm screen has a category/title, large message, automatic offline TTS, Repeat Voice, Done / Taken and ten-minute Snooze. Completion is stored locally; snooze persists without moving the normal recurrence. Keep notifications enabled and check OEM background/autostart restrictions.

Game TTS is different: the four cognitive games and Identify Family have a **72 dp circular Listen speaker button**. Only tapping it starts speech; new prompts/feedback do not auto-speak. No offline voice means readable questions with speech unavailable. The other three games have no TTS. Large controls and wrapping/scrolling layouts exist, but audible speech, TalkBack and multiple-device checks remain pending.

## Source map

- [MainActivity](../../android/app/src/main/java/com/sih26003/smriti/MainActivity.kt): navigation, setup/Home/Caregiver and game routing.
- [SmritiApplication](../../android/app/src/main/java/com/sih26003/smriti/SmritiApplication.kt): Room, repositories, migrations and worker setup.
- [SmritiViewModel](../../android/app/src/main/java/com/sih26003/smriti/ui/SmritiViewModel.kt): profile/UI flows and factories.
- [PatientSync](../../android/app/src/main/java/com/sih26003/smriti/data/PatientSync.kt): pairing, upload, bundles/media and logout.
- [Repository](../../android/app/src/main/java/com/sih26003/smriti/data/local/SmritiRepository.kt): local transactional telemetry.
- [Worker](../../android/app/src/main/java/com/sih26003/smriti/data/OutboxSyncWorker.kt): connected scheduling and retry.
- [Games](../../android/app/src/main/java/com/sih26003/smriti/ui/games): quiz, word list, picture sequence and N-back.
- [Alarm activity](../../android/app/src/main/java/com/sih26003/smriti/ui/reminders/ReminderAlarmActivity.kt): offline alert actions.

[Architecture](../architecture.md) covers synchronization; [validation](../validation.md) distinguishes checks from unverified journeys.
