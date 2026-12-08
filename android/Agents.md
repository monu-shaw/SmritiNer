# AGENTS.md — Smriti NER (SIH26003)

## Project Delivery Workflow
For each app milestone, engage all eight stages: **Understand, Plan, Build, Test, Review, Document, Ship, Automate**. Keep a current evidence pack in the repository-root `evidence/` folder. Update its stage status and link concrete artifacts or command output as work proceeds; mark blocked or pending stages honestly. Do not report a stage complete without recorded evidence. The evidence pack is the shared record across the Android and future web apps.

## Project Overview
Offline-first Android tablet application built with **Kotlin** and **Jetpack Compose** for elderly dementia patients in North Eastern India (NER).
Core pillars:
1. **Adaptive Cognitive Games** across 4 domains: `MEMORY`, `ATTENTION`, `ROUTINE`, and `PATTERN`.
2. **Offline Memory-Assist Reminders** for medicines, hydration, daily activities, and medical appointments.
3. **Multilingual NER Voice & Visuals** (Assamese, Manipuri, Khasi, Mizo, Bengali, English) with bundled offline audio prompts and Bhashini API online enhancement.
4. **Offline-First Storage & Sync** using Room (SQLite) + WorkManager outbox sync to Supabase/PostgreSQL.
5. **Caregiver Analytics Mode** (PIN-protected in-app dashboard + cloud sync) plotting longitudinal Domain Cognitive Index (DCI) trends and 15% decline alerts.

## Tech Stack & Libraries
- **Language:** Kotlin 2.x (Coroutines, StateFlow)
- **UI:** Jetpack Compose (Material 3 + Material3 Adaptive for tablet landscape layouts)
- **DI:** Hilt (`@HiltAndroidApp`, `@HiltViewModel`)
- **Local DB:** Room (SQLite) with `Flow` queries and KSP annotation processing
- **Background Work:** WorkManager (`OutboxSyncWorker`) + `AlarmManager` (`setExactAndAllowWhileIdle`)
- **Networking:** Ktor Client or Retrofit + Kotlinx Serialization (Supabase REST/PostgREST)
- **Charts:** Vico (Compose native line charts for Caregiver Dashboard)
- **Audio:** Android `TextToSpeech` + `MediaPlayer` for offline `res/raw` NER audio prompts

## Build, Lint & Test Commands
Always verify changes compile and pass unit tests before finishing a task:
- Compile debug APK: `./gradlew assembleDebug`
- Run unit tests: `./gradlew testDebugUnitTest`
- Run specific test class: `./gradlew testDebugUnitTest --tests "com.sih26003.smriti.*"`
- Lint check: `./gradlew lintDebug`

## Directory Structure
```text
app/src/main/java/com/sih26003/smriti/
├── core/
│   ├── adaptive/        # AdaptiveDifficultyEngine (2-Up/1-Down staircase + Elo)
│   ├── audio/           # MultilingualVoiceManager (offline res/raw + TTS fallback)
│   └── theme/           # DementiaAccessibleTheme (high contrast, 24sp+ typography)
├── data/
│   ├── local/
│   │   ├── entity/      # GameSessionEntity, DomainScoreEntity, ReminderEntity, SyncOutboxEntity
│   │   ├── dao/         # TelemetryDao, ReminderDao, OutboxDao
│   │   ├── seed/        # DemoBaselineSeeder (14-day realistic patient history)
│   │   └── AppDatabase.kt
│   ├── remote/          # SupabaseApiService
│   ├── sync/            # OutboxSyncWorker (WorkManager)
│   └── alarm/           # ReminderAlarmScheduler, AlarmReceiver
├── domain/
│   └── model/           # CognitiveDomain, DifficultyLevel, AlertStatus
└── ui/
    ├── patient/
    │   ├── home/        # Tablet landscape two-pane Patient Home
    │   ├── games/       # MemoryGame, AttentionGame, RoutineGame, PatternGame
    │   └── reminders/   # Full-screen Medicine / Hydration alarm screen
    └── caregiver/       # PIN-gated CaregiverDashboardScreen (Vico charts + decline banner)
